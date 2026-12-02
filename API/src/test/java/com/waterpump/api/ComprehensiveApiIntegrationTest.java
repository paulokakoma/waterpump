package com.waterpump.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@Testcontainers
@SpringBootTest
@AutoConfigureMockMvc
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class ComprehensiveApiIntegrationTest {

  @Container static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
      .withDatabaseName("waterpump").withUsername("waterpump").withPassword("waterpump");
  @Container static GenericContainer<?> redis = new GenericContainer<>("redis:7-alpine").withExposedPorts(6379);

  @DynamicPropertySource
  static void props(DynamicPropertyRegistry r) {
    r.add("spring.datasource.url", postgres::getJdbcUrl);
    r.add("spring.datasource.username", postgres::getUsername);
    r.add("spring.datasource.password", postgres::getPassword);
    r.add("spring.datasource.driver-class-name", () -> "org.postgresql.Driver");
    r.add("spring.jpa.hibernate.ddl-auto", () -> "validate");
    r.add("spring.flyway.enabled", () -> "true");
    r.add("spring.data.redis.host", redis::getHost);
    r.add("spring.data.redis.port", () -> redis.getMappedPort(6379));
    r.add("spring.cache.type", () -> "redis");
    r.add("app.jwt.secret", () -> "test-secret-key-that-is-long-enough-for-jwt-hmac-sha-256-123456");
    r.add("app.whatsapp.verify-token", () -> "verify-me");
    r.add("app.cash.strict-separation", () -> "false");
  }

  @Autowired MockMvc mvc;
  private final ObjectMapper om = new ObjectMapper().findAndRegisterModules();
  static String token;
  static String productId, customerId, orderId, saleId, sessionId, session2Id, containerId, deliveryId;

  String bearer(){ return "Bearer "+token; }
  JsonNode body(MvcResult r) throws Exception { return om.readTree(r.getResponse().getContentAsString()); }
  String denom() throws Exception { return body(mvc.perform(get("/api/cash/denominations").header("Authorization",bearer())).andExpect(status().isOk()).andReturn()).get(0).get("id").asText(); }

  @Test @Order(1) void auth() throws Exception {
    mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("{\"username\":\"admin\",\"password\":\"bad\"}")).andExpect(status().isUnauthorized());
    MvcResult r = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("{\"username\":\"admin\",\"password\":\"admin123\"}")).andExpect(status().isOk()).andReturn();
    token = body(r).get("token").asText(); assertThat(token).isNotBlank();
    mvc.perform(get("/api/products")).andExpect(status().is4xxClientError());
  }

  @Test @Order(2) void productsAndInventory() throws Exception {
    mvc.perform(post("/api/products").header("Authorization",bearer()).contentType(MediaType.APPLICATION_JSON).content("{\"sku\":\"\",\"name\":\"\",\"unitPrice\":-1}")).andExpect(status().is4xxClientError());
    MvcResult c = mvc.perform(post("/api/products").header("Authorization",bearer()).contentType(MediaType.APPLICATION_JSON)
        .content("{\"sku\":\"P1\",\"name\":\"Garrafa 20L\",\"unitPrice\":500,\"active\":true,\"minStockQuantity\":1}")).andExpect(status().isOk()).andReturn();
    productId = body(c).get("id").asText();
    mvc.perform(get("/api/products").header("Authorization",bearer())).andExpect(status().isOk()).andExpect(jsonPath("$[0].id").exists());
    mvc.perform(post("/api/inventory/movements").header("Authorization",bearer()).contentType(MediaType.APPLICATION_JSON)
        .content("{\"productId\":\""+productId+"\",\"type\":\"IN\",\"quantity\":10}")).andExpect(status().isOk()).andExpect(jsonPath("$.balanceAfter").value(10));
    mvc.perform(post("/api/inventory/movements").header("Authorization",bearer()).contentType(MediaType.APPLICATION_JSON)
        .content("{\"productId\":\""+productId+"\",\"type\":\"OUT\",\"quantity\":999}")).andExpect(status().is4xxClientError());
    mvc.perform(get("/api/inventory/stock").header("Authorization",bearer())).andExpect(status().isOk()).andExpect(jsonPath("$[?(@.productId=='"+productId+"')].availableQuantity").exists());
  }

  @Test @Order(3) void customersOrdersSalesPayments() throws Exception {
    MvcResult cust = mvc.perform(post("/api/customers").header("Authorization",bearer()).contentType(MediaType.APPLICATION_JSON)
        .content("{\"name\":\"Cliente A\",\"phone\":\"900\"}")).andExpect(status().isOk()).andReturn();
    customerId = body(cust).get("id").asText();
    mvc.perform(get("/api/customers").header("Authorization",bearer())).andExpect(status().isOk());
    MvcResult ord = mvc.perform(post("/api/orders").header("Authorization",bearer()).contentType(MediaType.APPLICATION_JSON)
        .content("{\"customerId\":\""+customerId+"\",\"source\":\"COUNTER\",\"items\":[{\"productId\":\""+productId+"\",\"quantity\":2}]}")).andExpect(status().isOk()).andReturn();
    orderId = body(ord).get("id").asText();
    mvc.perform(post("/api/orders").header("Authorization",bearer()).contentType(MediaType.APPLICATION_JSON)
        .content("{\"customerId\":\""+customerId+"\",\"source\":\"COUNTER\",\"items\":[{\"productId\":\""+productId+"\",\"quantity\":9999}]}")).andExpect(status().is4xxClientError());
    MvcResult sale = mvc.perform(post("/api/sales").header("Authorization",bearer()).contentType(MediaType.APPLICATION_JSON)
        .content("{\"customerId\":\""+customerId+"\",\"orderId\":\""+orderId+"\",\"source\":\"COUNTER\",\"items\":[{\"productId\":\""+productId+"\",\"quantity\":2}]}")).andExpect(status().isOk()).andReturn();
    saleId = body(sale).get("id").asText();
    mvc.perform(post("/api/payments").header("Authorization",bearer()).contentType(MediaType.APPLICATION_JSON)
        .content("{\"saleId\":\""+saleId+"\",\"customerId\":\""+customerId+"\",\"method\":\"CASH\",\"status\":\"CONFIRMED\",\"amount\":1000}")).andExpect(status().isOk());
    mvc.perform(get("/api/payments").header("Authorization",bearer())).andExpect(status().isOk());
  }

  @Test @Order(4) void cashSafeVaultReconcile() throws Exception {
    MvcResult reg = mvc.perform(get("/api/cash/registers").header("Authorization",bearer())).andExpect(status().isOk()).andReturn();
    String reg1 = body(reg).get(0).get("id").asText();
    MvcResult safe = mvc.perform(post("/api/cash/registers").header("Authorization",bearer()).contentType(MediaType.APPLICATION_JSON)
        .content("{\"code\":\"SAFE-A\",\"name\":\"Cofre A\",\"registerType\":\"SAFE\",\"active\":true}")).andExpect(status().isOk()).andReturn();
    String safeReg = body(safe).get("id").asText();
    MvcResult s1 = mvc.perform(post("/api/cash/sessions/open").header("Authorization",bearer()).contentType(MediaType.APPLICATION_JSON)
        .content("{\"cashRegisterId\":\""+reg1+"\",\"openingAmount\":1000,\"openingCounts\":[{\"denominationId\":\""+denom()+"\",\"quantity\":1}]}")).andExpect(status().isOk()).andReturn();
    sessionId = body(s1).get("id").asText();
    MvcResult s2 = mvc.perform(post("/api/cash/sessions/open").header("Authorization",bearer()).contentType(MediaType.APPLICATION_JSON)
        .content("{\"cashRegisterId\":\""+safeReg+"\",\"openingAmount\":0,\"openingCounts\":[{\"denominationId\":\""+denom()+"\",\"quantity\":0}]}")).andExpect(status().isOk()).andReturn();
    session2Id = body(s2).get("id").asText();
    mvc.perform(post("/api/cash/transfers").header("Authorization",bearer()).contentType(MediaType.APPLICATION_JSON)
        .content("{\"fromSessionId\":\""+sessionId+"\",\"toSessionId\":\""+session2Id+"\",\"amount\":100,\"transferType\":\"VAULT_DROP\",\"reason\":\"drop\"}")).andExpect(status().isOk());
    mvc.perform(post("/api/cash/transfers").header("Authorization",bearer()).contentType(MediaType.APPLICATION_JSON)
        .content("{\"fromSessionId\":\""+sessionId+"\",\"toSessionId\":\""+session2Id+"\",\"amount\":999999,\"reason\":\"too much\"}")).andExpect(status().is4xxClientError());
    mvc.perform(get("/api/cash/safe-summary").header("Authorization",bearer())).andExpect(status().isOk()).andExpect(jsonPath("$.items").isArray());
    mvc.perform(get("/api/cash/ledger").header("Authorization","Bearer bad")).andExpect(status().is4xxClientError()); // cash ledger requires auth
    mvc.perform(get("/api/cash/ledger?sessionId="+sessionId).header("Authorization",bearer())).andExpect(status().isOk());
    mvc.perform(post("/api/cash/sessions/"+sessionId+"/close").header("Authorization",bearer()).contentType(MediaType.APPLICATION_JSON)
        .content("{\"closingNotes\":\"ok\",\"closingCounts\":[{\"denominationId\":\""+denom()+"\",\"quantity\":1}]}")).andExpect(status().isOk());
    mvc.perform(post("/api/cash/sessions/"+sessionId+"/submit-reconciliation").header("Authorization",bearer()).contentType(MediaType.APPLICATION_JSON).content("{\"notes\":\"sub\"}")).andExpect(status().isOk());
    mvc.perform(post("/api/cash/sessions/"+sessionId+"/approve").header("Authorization",bearer()).contentType(MediaType.APPLICATION_JSON).content("{\"notes\":\"ok\"}")).andExpect(status().isOk());
    mvc.perform(post("/api/cash/sessions/"+sessionId+"/reconcile").header("Authorization",bearer()).contentType(MediaType.APPLICATION_JSON).content("{\"notes\":\"done\"}")).andExpect(status().isOk());
    mvc.perform(get("/api/cash/ledger?sessionId="+sessionId).header("Authorization",bearer())).andExpect(status().isOk()).andExpect(jsonPath("$[0].entryType").exists());
    mvc.perform(post("/api/cash/sessions/"+sessionId+"/reconcile").header("Authorization",bearer()).contentType(MediaType.APPLICATION_JSON).content("{\"notes\":\"again\"}")).andExpect(status().is4xxClientError());
  }

  @Test @Order(5) void containersDeliveryAndLifecycle() throws Exception {
    MvcResult cont = mvc.perform(post("/api/containers").header("Authorization",bearer()).contentType(MediaType.APPLICATION_JSON)
        .content("{\"code\":\"C-001\",\"status\":\"AVAILABLE\"}")).andExpect(status().isOk()).andReturn();
    containerId = body(cont).get("id").asText();
    mvc.perform(post("/api/containers").header("Authorization",bearer()).contentType(MediaType.APPLICATION_JSON)
        .content("{\"code\":\"C-001\",\"status\":\"AVAILABLE\"}")).andExpect(status().is4xxClientError());
    // invalid lifecycle: OUT without customer
    mvc.perform(post("/api/containers/movements").header("Authorization",bearer()).contentType(MediaType.APPLICATION_JSON)
        .content("{\"containerId\":\""+containerId+"\",\"status\":\"OUT\"}")).andExpect(status().is4xxClientError());
    MvcResult del = mvc.perform(post("/api/deliveries").header("Authorization",bearer()).contentType(MediaType.APPLICATION_JSON)
        .content("{\"orderId\":\""+orderId+"\",\"status\":\"DELIVERED\",\"notes\":\"ok\",\"outContainerIds\":[\""+containerId+"\"],\"returnedContainerIds\":[\""+containerId+"\"]}"))
        .andExpect(status().isOk()).andReturn();
    deliveryId = body(del).get("id").asText();
    mvc.perform(get("/api/containers/movements?containerId="+containerId).header("Authorization",bearer())).andExpect(status().isOk()).andExpect(jsonPath("$[0].containerId").value(containerId));
    mvc.perform(get("/api/deliveries").header("Authorization",bearer())).andExpect(status().isOk());
    // damaged cannot go OUT
    mvc.perform(post("/api/containers/movements").header("Authorization",bearer()).contentType(MediaType.APPLICATION_JSON)
        .content("{\"containerId\":\""+containerId+"\",\"status\":\"DAMAGED\"}")).andExpect(status().isOk());
    mvc.perform(post("/api/containers/movements").header("Authorization",bearer()).contentType(MediaType.APPLICATION_JSON)
        .content("{\"containerId\":\""+containerId+"\",\"status\":\"OUT\",\"customerId\":\""+customerId+"\"}")).andExpect(status().is4xxClientError());
  }

  @Test @Order(6) void syncProductionExpenseReportsWhatsappAudit() throws Exception {
    mvc.perform(get("/actuator/health")).andExpect(status().isOk());
    mvc.perform(post("/api/devices").header("Authorization",bearer()).contentType(MediaType.APPLICATION_JSON)
        .content("{\"code\":\"POS-1\",\"name\":\"POS 1\",\"deviceType\":\"WINDOWS\",\"active\":true}")).andExpect(status().isOk());
    mvc.perform(get("/api/devices").header("Authorization",bearer())).andExpect(status().isOk()).andExpect(jsonPath("$[0].code").exists());
    String opId = UUID.randomUUID().toString();
    String dev = UUID.randomUUID().toString();
    String ev = "{\"deviceId\":\""+dev+"\",\"operationId\":\""+opId+"\",\"operationType\":\"UPSERT\",\"aggregateType\":\"CUSTOMER\",\"aggregateId\":\""+customerId+"\",\"occurredAtLocal\":\"2026-01-01T10:00:00Z\",\"payload\":\"{\\\"id\\\":\\\""+customerId+"\\\",\\\"name\\\":\\\"Cliente Sync\\\"}\",\"version\":2}";
    mvc.perform(post("/api/sync/push").header("Authorization",bearer()).contentType(MediaType.APPLICATION_JSON).content("{\"events\":["+ev+"]}")).andExpect(status().isOk()).andExpect(jsonPath("$.results[0].status").value("CONFIRMED"));
    mvc.perform(post("/api/sync/push").header("Authorization",bearer()).contentType(MediaType.APPLICATION_JSON).content("{\"events\":["+ev+"]}")).andExpect(status().isOk()).andExpect(jsonPath("$.results[0].resultMessage").value("duplicate-ignored"));
    String evOld = "{\"deviceId\":\""+dev+"\",\"operationId\":\""+UUID.randomUUID()+"\",\"operationType\":\"UPSERT\",\"aggregateType\":\"CUSTOMER\",\"aggregateId\":\""+customerId+"\",\"occurredAtLocal\":\"2026-01-01T09:00:00Z\",\"payload\":\"{\\\"id\\\":\\\""+customerId+"\\\",\\\"name\\\":\\\"Old\\\"}\",\"version\":1}";
    mvc.perform(post("/api/sync/push").header("Authorization",bearer()).contentType(MediaType.APPLICATION_JSON).content("{\"events\":["+evOld+"]}")).andExpect(status().isOk()).andExpect(jsonPath("$.results[0].status").value("CONFLICT"));
    // invalid sync payload should not 500
    String badEv = "{\"deviceId\":\""+dev+"\",\"operationId\":\""+UUID.randomUUID()+"\",\"operationType\":\"UPSERT\",\"aggregateType\":\"CUSTOMER\",\"aggregateId\":\""+customerId+"\",\"occurredAtLocal\":\"2026-01-01T10:00:00Z\",\"payload\":\"not-json\",\"version\":3}";
    mvc.perform(post("/api/sync/push").header("Authorization",bearer()).contentType(MediaType.APPLICATION_JSON).content("{\"events\":["+badEv+"]}")).andExpect(status().isOk());

    mvc.perform(post("/api/production/batches").header("Authorization",bearer()).contentType(MediaType.APPLICATION_JSON)
        .content("{\"code\":\"B1\",\"status\":\"PLANNED\",\"producedQty\":10,\"rejectedQty\":0}")).andExpect(status().isOk());
    mvc.perform(get("/api/production/batches").header("Authorization",bearer())).andExpect(status().isOk());
    mvc.perform(post("/api/expenses").header("Authorization",bearer()).contentType(MediaType.APPLICATION_JSON)
        .content("{\"category\":\"FUEL\",\"description\":\"Diesel\",\"amount\":100,\"paymentMethod\":\"CASH\"}")).andExpect(status().isOk());
    mvc.perform(post("/api/expenses").header("Authorization",bearer()).contentType(MediaType.APPLICATION_JSON)
        .content("{\"category\":\"\",\"description\":\"\",\"amount\":0}")).andExpect(status().is4xxClientError());
    mvc.perform(get("/api/reports/dashboard").header("Authorization",bearer())).andExpect(status().isOk()).andExpect(jsonPath("$.customers").exists());

    mvc.perform(get("/api/whatsapp/webhook?hub.mode=subscribe&hub.verify_token=verify-me&hub.challenge=ok")).andExpect(status().isOk()).andExpect(content().string("ok"));
    mvc.perform(get("/api/whatsapp/webhook?hub.mode=subscribe&hub.verify_token=bad&hub.challenge=ok")).andExpect(status().is4xxClientError());
    mvc.perform(post("/api/whatsapp/messages").header("Authorization",bearer()).contentType(MediaType.APPLICATION_JSON)
        .content("{\"phone\":\"+244900\",\"direction\":\"OUTBOUND\",\"body\":\"ola\"}")).andExpect(status().isOk());
    mvc.perform(get("/api/whatsapp/messages").header("Authorization",bearer())).andExpect(status().isOk());

    mvc.perform(get("/api/audit/logs").header("Authorization",bearer())).andExpect(status().isOk()).andExpect(jsonPath("$[0].action").exists());
  }
  @Test @Order(7) void settingsBackupAndNetworkDetected() throws Exception {
    // settings defaults by role (admin -> MANAGEMENT)
    mvc.perform(get("/api/settings/me").header("Authorization",bearer()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.roleScope").value("MANAGEMENT"))
        .andExpect(jsonPath("$.preferences.dashboardAutoRefreshSec").exists())
        .andExpect(jsonPath("$.preferences.showFinancialAlerts").exists())
        .andExpect(jsonPath("$.syncOnNetwork").value(true))
        .andExpect(jsonPath("$.backupOnNetwork").value(true));

    // update management preferences
    mvc.perform(put("/api/settings/me").header("Authorization",bearer()).contentType(MediaType.APPLICATION_JSON)
        .content("{\"roleScope\":\"MANAGEMENT\",\"preferences\":{\"language\":\"pt-AO\",\"dashboardAutoRefreshSec\":30,\"showFinancialAlerts\":true,\"defaultReportRangeDays\":14,\"approvalThresholdAmount\":70000},\"syncOnNetwork\":true,\"backupOnNetwork\":true}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.roleScope").value("MANAGEMENT"))
        .andExpect(jsonPath("$.preferences.dashboardAutoRefreshSec").value(30))
        .andExpect(jsonPath("$.preferences.defaultReportRangeDays").value(14));

    // manual backup
    MvcResult bkp = mvc.perform(post("/api/backups").header("Authorization",bearer()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("SUCCESS"))
        .andExpect(jsonPath("$.checksum").exists())
        .andReturn();
    String backupId = body(bkp).get("id").asText();
    mvc.perform(get("/api/backups/"+backupId).header("Authorization",bearer())).andExpect(status().isOk()).andExpect(jsonPath("$.id").value(backupId));
    mvc.perform(get("/api/backups").header("Authorization",bearer())).andExpect(status().isOk()).andExpect(jsonPath("$[0].id").exists());

    // network detected: auto-sync pending events on server + backup
    MvcResult devRes = mvc.perform(post("/api/devices").header("Authorization",bearer()).contentType(MediaType.APPLICATION_JSON)
        .content("{\"code\":\"NET-DEV-1\",\"name\":\"Network Device\",\"deviceType\":\"ANDROID\",\"active\":true}")).andExpect(status().isOk()).andReturn();
    String netDeviceId = body(devRes).get("id").asText();
    String opNet = UUID.randomUUID().toString();
    String netBody = "{\"eventType\":\"CONNECTED\",\"networkType\":\"WIFI\",\"deviceId\":\""+netDeviceId+"\",\"pendingSyncEvents\":[{\"deviceId\":\""+netDeviceId+"\",\"operationId\":\""+opNet+"\",\"operationType\":\"UPSERT\",\"aggregateType\":\"CUSTOMER\",\"aggregateId\":\""+customerId+"\",\"occurredAtLocal\":\"2026-01-01T10:00:00Z\",\"payload\":\"{\\\"id\\\":\\\""+customerId+"\\\",\\\"name\\\":\\\"Cliente Net\\\"}\",\"version\":99}]}";
    mvc.perform(post("/api/settings/network-detected").header("Authorization",bearer()).contentType(MediaType.APPLICATION_JSON).content(netBody))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.syncTriggered").value(true))
        .andExpect(jsonPath("$.backupTriggered").value(true))
        .andExpect(jsonPath("$.backupStatus").value("SUCCESS"))
        .andExpect(jsonPath("$.syncStatus").value("SYNCED"))
        .andExpect(jsonPath("$.syncResult.received").value(1))
        .andExpect(jsonPath("$.syncResult.confirmed").value(1))
        .andExpect(jsonPath("$.pendingServerEvents").isArray());

    // delivery preferences
    mvc.perform(put("/api/settings/me").header("Authorization",bearer()).contentType(MediaType.APPLICATION_JSON)
        .content("{\"roleScope\":\"DELIVERY\",\"preferences\":{\"showRouteMap\":true,\"confirmDeliveryWithSignature\":true,\"deliveryProofPhotoRequired\":true,\"routeOptimization\":false},\"syncOnNetwork\":false,\"backupOnNetwork\":false}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.roleScope").value("DELIVERY"))
        .andExpect(jsonPath("$.preferences.confirmDeliveryWithSignature").value(true))
        .andExpect(jsonPath("$.preferences.deliveryProofPhotoRequired").value(true));
    mvc.perform(post("/api/settings/network-detected").header("Authorization",bearer()).contentType(MediaType.APPLICATION_JSON)
        .content("{\"eventType\":\"CONNECTED\",\"networkType\":\"MOBILE\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.syncTriggered").value(false))
        .andExpect(jsonPath("$.backupTriggered").value(false))
        .andExpect(jsonPath("$.syncStatus").value("DISABLED"));

    // RBAC: unauthenticated cannot access settings
    mvc.perform(get("/api/settings/me")).andExpect(status().is4xxClientError());
  }


}
