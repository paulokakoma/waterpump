package com.waterpump.api.service;

import com.waterpump.api.common.exception.ApiException;
import com.waterpump.api.domain.entity.*;
import com.waterpump.api.dto.settings.SettingsDtos.*;
import com.waterpump.api.repository.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.*;

@Service
public class BackupService {
  private final BackupRecordRepository repo;
  private final CurrentUserService current;
  private final AuditService audit;
  private final ObjectMapper mapper;
  private final ProductRepository products;
  private final CustomerRepository customers;
  private final OrderRepository orders;
  private final SaleRepository sales;
  private final PaymentRepository payments;
  private final DeliveryRepository deliveries;
  private final ExpenseRepository expenses;
  private final CashSessionRepository cashSessions;
  private final ContainerRepository containers;
  private final DeviceRepository devices;

  public BackupService(BackupRecordRepository repo, CurrentUserService current, AuditService audit, org.springframework.beans.factory.ObjectProvider<ObjectMapper> mapperProvider,
                       ProductRepository products, CustomerRepository customers, OrderRepository orders, SaleRepository sales,
                       PaymentRepository payments, DeliveryRepository deliveries, ExpenseRepository expenses,
                       CashSessionRepository cashSessions, ContainerRepository containers, DeviceRepository devices) {
    this.repo = repo; this.current = current; this.audit = audit; ObjectMapper m = mapperProvider.getIfAvailable(); this.mapper = m==null?new ObjectMapper().findAndRegisterModules():m;
    this.products = products; this.customers = customers; this.orders = orders; this.sales = sales; this.payments = payments;
    this.deliveries = deliveries; this.expenses = expenses; this.cashSessions = cashSessions; this.containers = containers; this.devices = devices;
  }

  private Company company() { return current.requireCompany(); }

  @Transactional
  public BackupRecordResponse createBackup(String triggerType, UUID deviceId) {
    AppUser user = current.safeUser();
    Company c = company();
    Device device = deviceId == null ? null : devices.findById(deviceId).orElse(null);
    try {
      Map<String, Object> snapshot = new LinkedHashMap<>();
      snapshot.put("generatedAt", Instant.now().toString());
      snapshot.put("companyId", c.getId().toString());
      snapshot.put("products", products.findByCompanyIdAndActiveTrue(c.getId()).size());
      snapshot.put("customers", customers.findByCompanyId(c.getId()).size());
      snapshot.put("orders", orders.findByCompanyIdOrderByCreatedAtDesc(c.getId()).size());
      snapshot.put("sales", sales.findByCompanyIdOrderBySoldAtDesc(c.getId()).size());
      snapshot.put("payments", payments.findByCompanyIdOrderByPaidAtDesc(c.getId()).size());
      snapshot.put("deliveries", deliveries.findByCompanyIdOrderByCreatedAtDesc(c.getId()).size());
      snapshot.put("expenses", expenses.findByCompanyIdOrderByIncurredAtDesc(c.getId()).size());
      snapshot.put("cashSessions", cashSessions.count());
      snapshot.put("containers", containers.findByCompanyIdOrderByCreatedAtDesc(c.getId()).size());
      snapshot.put("devices", devices.findByCompanyIdOrderByCreatedAtDesc(c.getId()).size());
      String json = mapper.writeValueAsString(snapshot);
      String checksum = sha256(json);
      BackupRecord b = BackupRecord.builder().company(c).user(user).device(device).triggerType(triggerType == null ? "MANUAL" : triggerType)
          .status("SUCCESS").snapshotJson(json).checksum(checksum).sizeBytes((long) json.getBytes(StandardCharsets.UTF_8).length).message("Backup created").build();
      b = repo.save(b);
      audit.log(c, "BACKUP_CREATE", "BackupRecord", b.getId(), null, Map.of("status", b.getStatus(), "trigger", b.getTriggerType()), null);
      return to(b);
    } catch (Exception ex) {
      BackupRecord b = BackupRecord.builder().company(c).user(user).device(device).triggerType(triggerType == null ? "MANUAL" : triggerType)
          .status("FAILED").message(ex.getMessage()).build();
      b = repo.save(b);
      audit.log(c, "BACKUP_FAIL", "BackupRecord", b.getId(), null, Map.of("status", "FAILED", "error", String.valueOf(ex.getMessage())), null);
      return to(b);
    }
  }

  @Transactional(readOnly = true)
  public List<BackupRecordResponse> list() {
    return repo.findByCompanyIdOrderByCreatedAtDesc(company().getId()).stream().limit(100).map(this::to).toList();
  }

  @Transactional(readOnly = true)
  public BackupRecordResponse get(UUID id) {
    BackupRecord b = repo.findById(id).orElseThrow(() -> ApiException.notFound("Backup not found"));
    if (!b.getCompany().getId().equals(company().getId())) throw ApiException.forbidden("Not in company");
    return to(b);
  }

  private BackupRecordResponse to(BackupRecord b) {
    return new BackupRecordResponse(b.getId(), b.getUser() == null ? null : b.getUser().getId(), b.getTriggerType(), b.getStatus(), b.getChecksum(), b.getSizeBytes(), b.getMessage(), b.getCreatedAt());
  }

  private String sha256(String s) throws Exception {
    MessageDigest md = MessageDigest.getInstance("SHA-256");
    byte[] d = md.digest(s.getBytes(StandardCharsets.UTF_8));
    StringBuilder sb = new StringBuilder();
    for (byte b : d) sb.append(String.format("%02x", b));
    return sb.toString();
  }
}
