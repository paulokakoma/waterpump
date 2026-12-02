package com.waterpump.api.service;
import com.waterpump.api.common.exception.ApiException;
import com.waterpump.api.domain.entity.*;
import com.waterpump.api.domain.enums.Enums.*;
import com.waterpump.api.dto.cash.CashDtos.*;
import com.waterpump.api.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal; import java.time.Instant; import java.util.*; import java.util.UUID;

@Service
public class CashService {
  private final CashRegisterRepository registerRepo; private final CashSessionRepository sessionRepo; private final CashMovementRepository movementRepo;
  private final CashDenominationRepository denomRepo; private final CashCountLineRepository countRepo; private final CashTransferRepository transferRepo; private final DeviceRepository deviceRepo; private final AppUserRepository userRepo; private final CurrentUserService current;
  private final CashLedgerEntryRepository ledgerRepo; private final AuditService audit; private final RealtimeService realtime;
  @org.springframework.beans.factory.annotation.Value("${app.cash.strict-separation:true}") private boolean strictSeparation;
  public CashService(CashRegisterRepository registerRepo, CashSessionRepository sessionRepo, CashMovementRepository movementRepo, CashDenominationRepository denomRepo, CashCountLineRepository countRepo, CashTransferRepository transferRepo, DeviceRepository deviceRepo, AppUserRepository userRepo, CurrentUserService current, CashLedgerEntryRepository ledgerRepo, AuditService audit, RealtimeService realtime){
    this.registerRepo=registerRepo; this.sessionRepo=sessionRepo; this.movementRepo=movementRepo; this.denomRepo=denomRepo; this.countRepo=countRepo; this.transferRepo=transferRepo; this.deviceRepo=deviceRepo; this.userRepo=userRepo; this.current=current; this.ledgerRepo=ledgerRepo; this.audit=audit; this.realtime=realtime;
  }
  private Company company(){ return current.requireCompany(); }

  private void ledger(CashSession s, CashRegister reg, CashMovement mv, CashTransfer tr, String type, BigDecimal amount, BigDecimal bal, String desc, String refType, String refId){
    ledgerRepo.save(CashLedgerEntry.builder().company(company()).session(s).register(reg).movement(mv).transfer(tr).entryType(type).amount(amount).balanceAfter(bal).occurredAt(Instant.now()).description(desc).referenceType(refType).referenceId(refId).actorUser(current.safeUser()).build());
  }
  private BigDecimal sessionBalance(UUID sessionId){
    BigDecimal b=BigDecimal.ZERO; for(CashMovement mv: movementRepo.findBySessionIdOrderByOccurredAtAsc(sessionId)) b=b.add(signedAmount(mv.getType(), mv.getAmount())); return b;
  }

  private AppUser currentUser(){ return current.requireUser(); }

  public CashRegisterResponse createRegister(CashRegisterRequest r){
    Device dev = r.deviceId()==null?null:deviceRepo.findById(r.deviceId()).orElse(null);
    AppUser resp = r.responsibleUserId()==null?null:userRepo.findById(r.responsibleUserId()).orElse(null);
    String type = (r.registerType()==null||r.registerType().isBlank())?"CASHIER":r.registerType().toUpperCase();
    var cr=CashRegister.builder().company(company()).code(r.code()).name(r.name()).location(r.location()).active(r.active()==null||r.active()).registerType(type).device(dev).responsibleUser(resp).build();
    return toRegister(registerRepo.save(cr));
  }
  private void validateCounts(List<CountLineRequest> counts, String label){
    if(counts==null || counts.isEmpty()) throw ApiException.badRequest(label+" counts required");
    for(CountLineRequest c: counts){ if(c.quantity()==null || c.quantity()<0) throw ApiException.badRequest("Invalid count quantity"); }
  }
  public List<CashRegisterResponse> listRegisters(){ return registerRepo.findAll().stream().map(this::toRegister).toList(); }
  public List<DenominationResponse> listDenominations(){ return denomRepo.findAll().stream().filter(CashDenomination::isActive).sorted(Comparator.comparing(CashDenomination::getValue).reversed()).map(d->new DenominationResponse(d.getId(), d.getValue(), d.getLabel(), d.isActive())).toList(); }

  @Transactional
  public SessionResponse openSession(OpenSessionRequest r){
    CashRegister reg = registerRepo.findById(r.cashRegisterId()).orElseThrow(() -> ApiException.notFound("Cash register not found"));
    if(!reg.isActive()) throw ApiException.badRequest("Cash register inactive");
    sessionRepo.findFirstByCashRegisterIdAndStatus(reg.getId(), CashSessionStatus.OPEN).ifPresent(s -> { throw ApiException.conflict("Cash register already has an open session"); });
    AppUser u=currentUser();
    Device dev = r.deviceId()!=null?deviceRepo.findById(r.deviceId()).orElse(null):reg.getDevice();
    CashSession s = CashSession.builder().cashRegister(reg).operator(u).openedBy(u).status(CashSessionStatus.OPEN).openedAt(Instant.now()).openingAmount(r.openingAmount()).device(dev).build();
    s = sessionRepo.save(s);
    movementRepo.save(CashMovement.builder().session(s).createdBy(u).type(CashMovementType.OPENING_FUND).amount(r.openingAmount()).occurredAt(s.getOpenedAt()).reason("Fundo inicial").build());
    validateCounts(r.openingCounts(), "Opening");
    saveCounts(s, r.openingCounts(), CashCountType.OPEN);
    audit.log(company(),"CASH_SESSION_OPEN","CashSession",s.getId(),null,java.util.Map.of("registerId",reg.getId().toString(),"openingAmount",r.openingAmount()),null);
    var resp=getSession(s.getId()); realtime.publish("cash","CASH_OPEN",resp); return resp;
  }

  @Transactional
  public MovementResponse addMovement(UUID sessionId, MovementRequest r){
    CashSession s = sessionRepo.findById(sessionId).orElseThrow(() -> ApiException.notFound("Session not found"));
    if (s.getStatus() != CashSessionStatus.OPEN) throw ApiException.badRequest("Session is closed");
    if(s.getCashRegister()!=null && s.getCashRegister().getDevice()!=null && !s.getCashRegister().getDevice().isActive()) throw ApiException.forbidden("Register device is inactive");
    if(s.getOperator()!=null && !s.getOperator().getId().equals(current.requireUser().getId())) throw ApiException.forbidden("Only session operator can add movement");
    if(r.type()==CashMovementType.OPENING_FUND) throw ApiException.badRequest("OPENING_FUND not allowed as manual movement");
    if((r.type()==CashMovementType.CASH_EXPENSE || r.type()==CashMovementType.WITHDRAWAL_OUT) && (r.reason()==null || r.reason().isBlank())) throw ApiException.badRequest("Reason required for outgoing movement");
    CashMovement m = CashMovement.builder().session(s).createdBy(currentUser()).type(r.type()).amount(r.amount()).occurredAt(r.occurredAt()!=null?r.occurredAt():Instant.now()).reason(r.reason()).referenceType(r.referenceType()).referenceId(r.referenceId()).build();
    m = movementRepo.save(m);
    BigDecimal bal = sessionBalance(s.getId());
    ledger(s, s.getCashRegister(), m, null, m.getType().name(), m.getAmount(), bal, m.getReason(), m.getReferenceType(), m.getReferenceId()==null?null:m.getReferenceId().toString());
    audit.log(company(),"CASH_MOVEMENT_ADD","CashMovement",m.getId(),null,java.util.Map.of("sessionId",s.getId().toString(),"type",m.getType().name(),"amount",m.getAmount()),null);
    return new MovementResponse(m.getId(), m.getType(), m.getAmount(), m.getOccurredAt(), m.getReason(), m.getReferenceType(), m.getReferenceId());
  }

  @Transactional
  public SessionResponse closeSession(UUID sessionId, CloseSessionRequest r){
    CashSession s = sessionRepo.findById(sessionId).orElseThrow(() -> ApiException.notFound("Session not found"));
    if (s.getStatus() != CashSessionStatus.OPEN) throw ApiException.badRequest("Session is closed");
    if(s.getCashRegister()!=null && s.getCashRegister().getDevice()!=null && !s.getCashRegister().getDevice().isActive()) throw ApiException.forbidden("Register device is inactive");
    if(s.getOperator()!=null && !s.getOperator().getId().equals(current.requireUser().getId())) throw ApiException.forbidden("Only session operator can close session");
    List<CashMovement> moves = movementRepo.findBySessionIdOrderByOccurredAtAsc(sessionId);
    BigDecimal expected = BigDecimal.ZERO;
    for (CashMovement m : moves) expected = expected.add(signedAmount(m.getType(), m.getAmount()));
    validateCounts(r.closingCounts(), "Closing");
    saveCounts(s, r.closingCounts(), CashCountType.CLOSE);
    BigDecimal counted = countRepo.findBySessionIdAndCountType(sessionId, CashCountType.CLOSE).stream().map(CashCountLine::getLineTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
    BigDecimal diff = counted.subtract(expected);
    if(diff.abs().compareTo(new BigDecimal("10000")) > 0 && (r.closingNotes()==null || r.closingNotes().isBlank())) throw ApiException.badRequest("Closing notes required for large difference");
    s.setExpectedAmount(expected); s.setCountedAmount(counted); s.setDifferenceAmount(counted.subtract(expected)); s.setStatus(CashSessionStatus.CLOSED); s.setClosedAt(Instant.now()); s.setClosedBy(currentUser()); s.setClosingNotes(r.closingNotes()); s.setReconciliationStatus("PENDING_APPROVAL");
    sessionRepo.save(s);
    audit.log(company(),"CASH_SESSION_CLOSE","CashSession",s.getId(),null,java.util.Map.of("expected",s.getExpectedAmount(),"counted",s.getCountedAmount(),"difference",s.getDifferenceAmount()),null);
    var resp=getSession(sessionId); realtime.publish("cash","CASH_CLOSE",resp); return resp;
  }

  public SessionResponse getSession(UUID id){
    CashSession s = sessionRepo.findById(id).orElseThrow(() -> ApiException.notFound("Session not found"));
    List<MovementResponse> moves = movementRepo.findBySessionIdOrderByOccurredAtAsc(id).stream().map(m->new MovementResponse(m.getId(), m.getType(), m.getAmount(), m.getOccurredAt(), m.getReason(), m.getReferenceType(), m.getReferenceId())).toList();
    List<CountLineResponse> counts = countRepo.findBySessionIdAndCountType(id, CashCountType.CLOSE).stream().map(l->new CountLineResponse(l.getDenomination().getId(), l.getDenomination().getLabel(), l.getDenomination().getValue(), l.getQuantity(), l.getLineTotal())).toList();
    return new SessionResponse(s.getId(), s.getCashRegister().getId(), s.getCashRegister().getName(), s.getOperator().getId(), s.getStatus(), s.getOpenedAt(), s.getClosedAt(), s.getOpeningAmount(), s.getExpectedAmount(), s.getCountedAmount(), s.getDifferenceAmount(), s.getClosingNotes(), moves, counts, s.getReconciliationStatus(), s.getApprovedBy()==null?null:s.getApprovedBy().getId(), s.getApprovedAt());
  }

  public List<SessionResponse> listSessions(){ return sessionRepo.findAll().stream().sorted(Comparator.comparing(CashSession::getOpenedAt).reversed()).map(s->getSession(s.getId())).toList(); }

  private void saveCounts(CashSession s, List<CountLineRequest> reqs, CashCountType type){
    if (reqs == null) return;
    for (CountLineRequest r : reqs){
      CashDenomination d = denomRepo.findById(r.denominationId()).orElseThrow(() -> ApiException.notFound("Denomination not found"));
      BigDecimal lt = d.getValue().multiply(BigDecimal.valueOf(r.quantity()));
      countRepo.save(CashCountLine.builder().session(s).denomination(d).countType(type).quantity(r.quantity()).lineTotal(lt).build());
    }
  }
  private BigDecimal signedAmount(CashMovementType t, BigDecimal amount){
    return switch(t){ case OPENING_FUND, CASH_SALE, CASH_DEBT_PAYMENT, CASH_IN, REINFORCEMENT_IN, TRANSFER_IN -> amount; case CASH_EXPENSE, WITHDRAWAL_OUT, TRANSFER_OUT -> amount.negate(); };
  }
  @Transactional
  public TransferResponse transfer(TransferRequest r){
    if(r.fromSessionId()==null || r.toSessionId()==null) throw ApiException.badRequest("fromSessionId and toSessionId required");
    if(r.fromSessionId().equals(r.toSessionId())) throw ApiException.badRequest("Sessions must differ");
    CashSession from=sessionRepo.findById(r.fromSessionId()).orElseThrow(() -> ApiException.notFound("From session not found"));
    CashSession to=sessionRepo.findById(r.toSessionId()).orElseThrow(() -> ApiException.notFound("To session not found"));
    if(from.getStatus()!=CashSessionStatus.OPEN || to.getStatus()!=CashSessionStatus.OPEN) throw ApiException.badRequest("Both sessions must be OPEN");
    BigDecimal amount=r.amount();
    String ttype = (r.transferType()==null||r.transferType().isBlank())?"TRANSFER":r.transferType().toUpperCase();
    if("VAULT_DROP".equals(ttype) && !"SAFE".equalsIgnoreCase(String.valueOf(to.getCashRegister().getRegisterType())) && !"VAULT".equalsIgnoreCase(String.valueOf(to.getCashRegister().getRegisterType())))
      throw ApiException.badRequest("VAULT_DROP requires SAFE/VAULT destination");
    BigDecimal fromBalance = sessionBalance(from.getId());
    if(amount.compareTo(fromBalance) > 0) throw ApiException.conflict("Insufficient session balance for transfer");
    CashTransfer t=CashTransfer.builder().company(company()).fromSession(from).toSession(to).amount(amount).status("APPROVED").reason(r.reason()).createdBy(currentUser()).approvedBy(currentUser()).occurredAt(Instant.now()).approvedAt(Instant.now()).transferType(ttype).reference(r.reference()).build();
    t=transferRepo.save(t);
    movementRepo.save(CashMovement.builder().session(from).createdBy(currentUser()).type(CashMovementType.TRANSFER_OUT).amount(amount).occurredAt(t.getOccurredAt()).reason((r.reason()==null?"Transferência":r.reason())+" -> "+to.getCashRegister().getName()).referenceType("CASH_TRANSFER").referenceId(t.getId()).build());
    movementRepo.save(CashMovement.builder().session(to).createdBy(currentUser()).type(CashMovementType.TRANSFER_IN).amount(amount).occurredAt(t.getOccurredAt()).reason((r.reason()==null?"Transferência":r.reason())+" <- "+from.getCashRegister().getName()).referenceType("CASH_TRANSFER").referenceId(t.getId()).build());
    audit.log(company(),"CASH_TRANSFER","CashTransfer",t.getId(),null,java.util.Map.of("from",from.getId().toString(),"to",to.getId().toString(),"amount",amount),null);
    return toTransfer(t);
  }

  @Transactional
  public SessionResponse submitReconciliation(UUID sessionId, ApproveRequest r){
    CashSession s=sessionRepo.findById(sessionId).orElseThrow(() -> ApiException.notFound("Session not found"));
    if(s.getStatus()!=CashSessionStatus.CLOSED) throw ApiException.badRequest("Session must be closed before submission");
    if("RECONCILED".equals(s.getReconciliationStatus())) throw ApiException.badRequest("Session already reconciled");
    s.setReconciliationStatus("SUBMITTED");
    s.setClosingNotes((s.getClosingNotes()==null?"":s.getClosingNotes()+"\n")+"SUBMITTED: "+(r==null?"":r.notes()));
    var saved=sessionRepo.save(s);
    ledger(saved, saved.getCashRegister(), null, null, "SUBMIT_RECONCILIATION", saved.getDifferenceAmount()==null?BigDecimal.ZERO:saved.getDifferenceAmount(), sessionBalance(saved.getId()), "Reconciliation submitted", "CASH_SESSION", saved.getId().toString());
    audit.log(company(),"CASH_SESSION_SUBMIT","CashSession",saved.getId(),null,getSession(saved.getId()),null);
    return getSession(saved.getId());
  }

  @Transactional
  public SessionResponse approveSession(UUID sessionId, ApproveRequest r){
    CashSession s=sessionRepo.findById(sessionId).orElseThrow(() -> ApiException.notFound("Session not found"));
    if(s.getStatus()!=CashSessionStatus.CLOSED) throw ApiException.badRequest("Session must be closed before approval");
    if(!"SUBMITTED".equals(s.getReconciliationStatus()) && !"PENDING_APPROVAL".equals(s.getReconciliationStatus())) throw ApiException.badRequest("Session must be submitted before approval");
    AppUser actor = current.requireUser();
    if(strictSeparation && s.getOperator()!=null && s.getOperator().getId().equals(actor.getId())) throw ApiException.forbidden("Operator cannot approve own session");
    if(s.getDifferenceAmount()!=null && s.getDifferenceAmount().abs().compareTo(new BigDecimal("0.01"))>0 && (r==null || r.notes()==null || r.notes().isBlank())) throw ApiException.badRequest("Approval notes required when there is difference");
    s.setReconciliationStatus("APPROVED");
    s.setApprovedBy(actor);
    s.setApprovedAt(Instant.now());
    s.setApprovalNotes(r==null?null:r.notes());
    var saved=sessionRepo.save(s);
    ledger(saved, saved.getCashRegister(), null, null, "APPROVE", saved.getDifferenceAmount()==null?BigDecimal.ZERO:saved.getDifferenceAmount(), sessionBalance(saved.getId()), "Session approved", "CASH_SESSION", saved.getId().toString());
    audit.log(company(),"CASH_SESSION_APPROVE","CashSession",saved.getId(),null,java.util.Map.of("status","APPROVED"),null);
    return getSession(saved.getId());
  }

  public List<TransferResponse> listTransfers(){
    return transferRepo.findByCompanyIdOrderByOccurredAtDesc(company().getId()).stream().map(this::toTransfer).toList();
  }

  private TransferResponse toTransfer(CashTransfer t){
    return new TransferResponse(t.getId(), t.getFromSession()==null?null:t.getFromSession().getId(), t.getToSession()==null?null:t.getToSession().getId(), t.getAmount(), t.getStatus(), t.getReason(), t.getOccurredAt(), t.getApprovedAt(), t.getTransferType(), t.getReference());
  }

  private CashRegisterResponse toRegister(CashRegister r){ return new CashRegisterResponse(r.getId(), r.getCode(), r.getName(), r.getLocation(), r.isActive(), r.getRegisterType(), r.getDevice()==null?null:r.getDevice().getId(), r.getResponsibleUser()==null?null:r.getResponsibleUser().getId()); }


  @Transactional
  public SessionResponse reconcileSession(UUID sessionId, ApproveRequest r){
    CashSession s=sessionRepo.findById(sessionId).orElseThrow(() -> ApiException.notFound("Session not found"));
    if(s.getStatus()!=CashSessionStatus.CLOSED) throw ApiException.badRequest("Session must be closed before reconciliation");
    if(!"APPROVED".equals(s.getReconciliationStatus())) throw ApiException.badRequest("Session must be approved before reconciliation");
    if(strictSeparation && s.getApprovedBy()!=null && s.getApprovedBy().getId().equals(current.requireUser().getId())) throw ApiException.forbidden("Approver cannot reconcile same session");
    s.setReconciliationStatus("RECONCILED");
    s.setClosingNotes((s.getClosingNotes()==null?"":s.getClosingNotes()+"\n")+"RECONCILED: "+(r==null?"":r.notes()));
    var saved=sessionRepo.save(s);
    ledger(saved, saved.getCashRegister(), null, null, "RECONCILE", saved.getDifferenceAmount()==null?BigDecimal.ZERO:saved.getDifferenceAmount(), sessionBalance(saved.getId()), "Session reconciled", "CASH_SESSION", saved.getId().toString());
    audit.log(company(),"CASH_SESSION_RECONCILE","CashSession",saved.getId(),null,getSession(saved.getId()),null);
    realtime.publish("cash","SESSION_RECONCILED",getSession(saved.getId()));
    return getSession(saved.getId());
  }
  @Transactional(readOnly=true)
  public java.util.List<java.util.Map<String,Object>> listLedger(UUID registerId, UUID sessionId){
    List<CashLedgerEntry> list = sessionId!=null ? ledgerRepo.findBySessionIdOrderByOccurredAtDesc(sessionId)
        : registerId!=null ? ledgerRepo.findByRegisterIdOrderByOccurredAtDesc(registerId)
        : ledgerRepo.findByCompanyIdOrderByOccurredAtDesc(company().getId());
    return list.stream().limit(500).map(e -> {
      java.util.Map<String,Object> m = new java.util.LinkedHashMap<>();
      m.put("id", e.getId()); m.put("entryType", e.getEntryType()); m.put("amount", e.getAmount()); m.put("balanceAfter", e.getBalanceAfter());
      m.put("occurredAt", e.getOccurredAt()); m.put("description", e.getDescription());
      m.put("registerId", e.getRegister()==null?null:e.getRegister().getId()); m.put("sessionId", e.getSession()==null?null:e.getSession().getId());
      m.put("referenceType", e.getReferenceType()); m.put("referenceId", e.getReferenceId());
      return m;
    }).toList();
  }

  @Transactional(readOnly=true)
  public java.util.Map<String,Object> safeSummary(){
    var registers = registerRepo.findAll().stream().filter(r -> "SAFE".equalsIgnoreCase(String.valueOf(r.getRegisterType())) || "VAULT".equalsIgnoreCase(String.valueOf(r.getRegisterType()))).toList();
    java.util.List<java.util.Map<String,Object>> items = new java.util.ArrayList<>();
    for(CashRegister r: registers){
      var sessions = sessionRepo.findByCashRegisterIdOrderByOpenedAtDesc(r.getId());
      BigDecimal balance = BigDecimal.ZERO;
      for(CashSession ss: sessions){
        for(CashMovement mv: movementRepo.findBySessionIdOrderByOccurredAtAsc(ss.getId())){
          balance = balance.add(signedAmount(mv.getType(), mv.getAmount()));
        }
      }
      java.util.Map<String,Object> row = new java.util.LinkedHashMap<>();
      row.put("registerId", r.getId()); row.put("code", r.getCode()); row.put("name", r.getName()); row.put("registerType", r.getRegisterType()); row.put("balance", balance);
      items.add(row);
    }
    return java.util.Map.of("items", items);
  }
}
