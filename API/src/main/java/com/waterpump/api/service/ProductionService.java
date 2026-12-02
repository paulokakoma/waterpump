package com.waterpump.api.service;
import com.waterpump.api.common.exception.ApiException; import com.waterpump.api.domain.entity.*; import com.waterpump.api.domain.enums.Enums.ProductionBatchStatus; import com.waterpump.api.dto.production.ProductionDtos.*; import com.waterpump.api.repository.*;
import org.springframework.stereotype.Service; import java.time.Instant; import java.util.*; import java.util.UUID;
@Service
public class ProductionService {
  private final ProductionBatchRepository repo; private final CurrentUserService current; private final AuditService audit;
  public ProductionService(ProductionBatchRepository repo, CurrentUserService current, AuditService audit){this.repo=repo; this.current=current; this.audit=audit;}
  private Company company(){ return current.requireCompany(); }
  public BatchResponse create(BatchRequest r){ ProductionBatch b=ProductionBatch.builder().company(company()).code(r.code()).status(r.status()==null?ProductionBatchStatus.PLANNED:r.status()).startedAt(r.startedAt()==null?Instant.now():r.startedAt()).completedAt(r.completedAt()).producedQty(r.producedQty()).rejectedQty(r.rejectedQty()).notes(r.notes()).build(); b=repo.save(b); audit.log(company(),"PRODUCTION_CREATE","ProductionBatch",b.getId(),null,to(b),null); return to(b); }
  public List<BatchResponse> list(){ return repo.findByCompanyIdOrderByCreatedAtDesc(company().getId()).stream().map(this::to).toList(); }
  public BatchResponse get(UUID id){ ProductionBatch b=repo.findById(id).orElseThrow(()->ApiException.notFound("Batch not found")); if(!b.getCompany().getId().equals(company().getId())) throw ApiException.forbidden("Not in company"); return to(b); }
  public BatchResponse update(UUID id, BatchRequest r){ ProductionBatch b=repo.findById(id).orElseThrow(()->ApiException.notFound("Batch not found")); if(!b.getCompany().getId().equals(company().getId())) throw ApiException.forbidden("Not in company"); b.setCode(r.code()); if(r.status()!=null)b.setStatus(r.status()); if(r.startedAt()!=null)b.setStartedAt(r.startedAt()); b.setCompletedAt(r.completedAt()); b.setProducedQty(r.producedQty()); b.setRejectedQty(r.rejectedQty()); var before=to(b); b.setNotes(r.notes()); b=repo.save(b); audit.log(company(),"PRODUCTION_UPDATE","ProductionBatch",b.getId(),before,to(b),null); return to(b); }
  private BatchResponse to(ProductionBatch b){ return new BatchResponse(b.getId(), b.getCode(), b.getStatus(), b.getStartedAt(), b.getCompletedAt(), b.getProducedQty(), b.getRejectedQty(), b.getNotes()); }
}
