package com.waterpump.api.service;

import com.waterpump.api.common.exception.ApiException;
import com.waterpump.api.domain.entity.*;
import com.waterpump.api.dto.device.DeviceDtos.*;
import com.waterpump.api.repository.DeviceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;
import java.util.UUID;

@Service
public class DeviceService {
  private final DeviceRepository repo; private final CurrentUserService current; private final AuditService audit;
  public DeviceService(DeviceRepository repo, CurrentUserService current, AuditService audit){ this.repo=repo; this.current=current; this.audit=audit; }
  private Company company(){ return current.requireCompany(); }

  @Transactional
  public DeviceResponse create(DeviceRequest r){
    repo.findByCompanyIdAndCode(company().getId(), r.code()).ifPresent(d -> { throw ApiException.conflict("Device code already exists"); });
    Device d = Device.builder().company(company()).code(r.code()).name(r.name()).deviceType(r.deviceType()).fingerprint(r.fingerprint()).active(r.active()==null||r.active()).build();
    d = repo.save(d); audit.log(company(),"DEVICE_CREATE","Device",d.getId(),null,to(d),null); return to(d);
  }
  @Transactional(readOnly=true)
  public List<DeviceResponse> list(){ return repo.findByCompanyIdOrderByCreatedAtDesc(company().getId()).stream().map(this::to).toList(); }
  @Transactional(readOnly=true)
  public DeviceResponse get(UUID id){ Device d=repo.findById(id).orElseThrow(() -> ApiException.notFound("Device not found")); if(!d.getCompany().getId().equals(company().getId())) throw ApiException.forbidden("Not in company"); return to(d); }
  @Transactional
  public DeviceResponse update(UUID id, DeviceRequest r){
    Device d=repo.findById(id).orElseThrow(() -> ApiException.notFound("Device not found"));
    if(!d.getCompany().getId().equals(company().getId())) throw ApiException.forbidden("Not in company");
    d.setCode(r.code()); d.setName(r.name()); d.setDeviceType(r.deviceType()); d.setFingerprint(r.fingerprint()); if(r.active()!=null) d.setActive(r.active());
    d=repo.save(d); audit.log(company(),"DEVICE_UPDATE","Device",d.getId(),null,to(d),null); return to(d);
  }
  private DeviceResponse to(Device d){ return new DeviceResponse(d.getId(), d.getCode(), d.getName(), d.getDeviceType(), d.getFingerprint(), d.isActive(), d.getLastSeenAt()); }
}
