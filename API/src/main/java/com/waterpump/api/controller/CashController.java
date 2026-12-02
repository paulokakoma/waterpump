package com.waterpump.api.controller;
import com.waterpump.api.dto.cash.CashDtos.*; import com.waterpump.api.service.CashService; import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*; import java.util.*; import java.util.UUID;
@RestController @RequestMapping("/api/cash")
public class CashController {
  private final CashService svc; public CashController(CashService svc){this.svc=svc;}
  @PreAuthorize("hasAnyAuthority('*','cash.write','cash.read')")
  @PostMapping("/registers") public CashRegisterResponse createRegister(@Valid @RequestBody CashRegisterRequest r){ return svc.createRegister(r); }
  @PreAuthorize("hasAnyAuthority('*','cash.read','cash.write')")
  @GetMapping("/registers") public List<CashRegisterResponse> registers(){ return svc.listRegisters(); }
  @PreAuthorize("hasAnyAuthority('*','cash.read','cash.write')")
  @GetMapping("/denominations") public List<DenominationResponse> denominations(){ return svc.listDenominations(); }
  @PreAuthorize("hasAnyAuthority('*','cash.session.open','cash.write')")
  @PostMapping("/sessions/open") public SessionResponse open(@Valid @RequestBody OpenSessionRequest r){ return svc.openSession(r); }
  @PreAuthorize("hasAnyAuthority('*','cash.movement.write','cash.write')")
  @PostMapping("/sessions/{id}/movements") public MovementResponse movement(@PathVariable UUID id, @Valid @RequestBody MovementRequest r){ return svc.addMovement(id,r); }
  @PreAuthorize("hasAnyAuthority('*','cash.session.close','cash.write')")
  @PostMapping("/sessions/{id}/close") public SessionResponse close(@PathVariable UUID id, @Valid @RequestBody CloseSessionRequest r){ return svc.closeSession(id,r); }
  @PreAuthorize("hasAnyAuthority('*','cash.read','cash.write')")
  @GetMapping("/sessions/{id}") public SessionResponse get(@PathVariable UUID id){ return svc.getSession(id); }
  @PreAuthorize("hasAnyAuthority('*','cash.read','cash.write')")
  @GetMapping("/sessions") public List<SessionResponse> sessions(){ return svc.listSessions(); }
  @PreAuthorize("hasAnyAuthority('*','cash.write','cash.read')")
  @PostMapping("/transfers") public TransferResponse transfer(@Valid @RequestBody TransferRequest r){ return svc.transfer(r); }
  @PreAuthorize("hasAnyAuthority('*','cash.read','cash.write')")
  @GetMapping("/transfers") public List<TransferResponse> transfers(){ return svc.listTransfers(); }
  @PreAuthorize("hasAnyAuthority('*','cash.read','cash.write')")
  @GetMapping("/safe-summary") public java.util.Map<String,Object> safeSummary(){ return svc.safeSummary(); }
  @PreAuthorize("hasAnyAuthority('*','cash.read','cash.write')")
  @GetMapping("/ledger") public java.util.List<java.util.Map<String,Object>> ledger(@RequestParam(required=false) UUID registerId, @RequestParam(required=false) UUID sessionId){ return svc.listLedger(registerId, sessionId); }
  @PreAuthorize("hasAnyAuthority('*','cash.session.close','cash.write')")
  @PostMapping("/sessions/{id}/submit-reconciliation") public SessionResponse submitRecon(@PathVariable UUID id, @RequestBody(required=false) ApproveRequest r){ return svc.submitReconciliation(id, r); }
  @PreAuthorize("hasAnyAuthority('*','cash.session.close','cash.write')")
  @PostMapping("/sessions/{id}/approve") public SessionResponse approve(@PathVariable UUID id, @RequestBody(required=false) ApproveRequest r){ return svc.approveSession(id, r); }
  @PreAuthorize("hasAnyAuthority('*','cash.session.close','cash.write')")
  @PostMapping("/sessions/{id}/reconcile") public SessionResponse reconcile(@PathVariable UUID id, @RequestBody(required=false) ApproveRequest r){ return svc.reconcileSession(id, r); }
}
