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
class PostgresRedisIntegrationTest {

  @Container
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
      .withDatabaseName("waterpump").withUsername("waterpump").withPassword("waterpump");

  @Container
  static GenericContainer<?> redis = new GenericContainer<>("redis:7-alpine").withExposedPorts(6379);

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
    r.add("app.cash.strict-separation", () -> "false");
    r.add("app.jwt.secret", () -> "test-secret-key-that-is-long-enough-for-jwt-hmac-sha-256-123456");
  }

  @Autowired MockMvc mvc;
  private final ObjectMapper om = new ObjectMapper().findAndRegisterModules();
  static String token;
  static String productId;
  static String customerId;
  static String orderId;
  static String registerId;
  static String sessionId;

  private String bearer() { return "Bearer " + token; }
  private JsonNode body(MvcResult r) throws Exception { return om.readTree(r.getResponse().getContentAsString()); }

  @Test @Order(1)
  void loginAndSeededEndpoints() throws Exception {
    MvcResult r = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
        .content("{\"username\":\"admin\",\"password\":\"admin123\"}")).andExpect(status().isOk()).andReturn();
    token = body(r).get("token").asText();
    mvc.perform(get("/api/products").header("Authorization", bearer())).andExpect(status().isOk());
  }

  @Test @Order(2)
  void stockReservationOrderFlow() throws Exception {
    MvcResult c = mvc.perform(post("/api/products").header("Authorization", bearer()).contentType(MediaType.APPLICATION_JSON)
        .content("{\"sku\":\"TC-20L\",\"name\":\"TC 20L\",\"unitPrice\":500,\"active\":true,\"minStockQuantity\":1}"))
        .andExpect(status().isOk()).andReturn();
    productId = body(c).get("id").asText();
    mvc.perform(post("/api/inventory/movements").header("Authorization", bearer()).contentType(MediaType.APPLICATION_JSON)
        .content("{\"productId\":\""+productId+"\",\"type\":\"IN\",\"quantity\":10}"))
        .andExpect(status().isOk()).andExpect(jsonPath("$.balanceAfter").value(10));

    MvcResult cust = mvc.perform(post("/api/customers").header("Authorization", bearer()).contentType(MediaType.APPLICATION_JSON)
        .content("{\"name\":\"TC Cliente\",\"phone\":\"911\"}")).andExpect(status().isOk()).andReturn();
    customerId = body(cust).get("id").asText();

    MvcResult ord = mvc.perform(post("/api/orders").header("Authorization", bearer()).contentType(MediaType.APPLICATION_JSON)
        .content("{\"customerId\":\""+customerId+"\",\"source\":\"COUNTER\",\"items\":[{\"productId\":\""+productId+"\",\"quantity\":3}]}"))
        .andExpect(status().isOk()).andReturn();
    orderId = body(ord).get("id").asText();

    mvc.perform(get("/api/inventory/stock").header("Authorization", bearer()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[?(@.productId=='"+productId+"')].reservedQuantity").value(org.hamcrest.Matchers.hasItem(3)));

    mvc.perform(patch("/api/orders/"+orderId+"/status").header("Authorization", bearer()).contentType(MediaType.APPLICATION_JSON)
        .content("{\"status\":\"DELIVERED\"}")).andExpect(status().isOk());

    mvc.perform(get("/api/inventory/stock").header("Authorization", bearer()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[?(@.productId=='"+productId+"')].stockQuantity").value(org.hamcrest.Matchers.hasItem(7)));
  }

  @Test @Order(3)
  void cashSafeVaultTransferAndSummary() throws Exception {
    MvcResult regs = mvc.perform(get("/api/cash/registers").header("Authorization", bearer())).andExpect(status().isOk()).andReturn();
    registerId = body(regs).get(0).get("id").asText();

    MvcResult safe = mvc.perform(post("/api/cash/registers").header("Authorization", bearer()).contentType(MediaType.APPLICATION_JSON)
        .content("{\"code\":\"SAFE-01\",\"name\":\"Cofre\",\"location\":\"Back\",\"active\":true,\"registerType\":\"SAFE\"}"))
        .andExpect(status().isOk()).andReturn();
    String safeRegId = body(safe).get("id").asText();

    MvcResult open1 = mvc.perform(post("/api/cash/sessions/open").header("Authorization", bearer()).contentType(MediaType.APPLICATION_JSON)
        .content("{\"cashRegisterId\":\""+registerId+"\",\"openingAmount\":1000,\"openingCounts\":[{\"denominationId\":\""+getAnyDenom()+"\",\"quantity\":1}]}"))
        .andExpect(status().isOk()).andReturn();
    sessionId = body(open1).get("id").asText();

    MvcResult openSafe = mvc.perform(post("/api/cash/sessions/open").header("Authorization", bearer()).contentType(MediaType.APPLICATION_JSON)
        .content("{\"cashRegisterId\":\""+safeRegId+"\",\"openingAmount\":0,\"openingCounts\":[{\"denominationId\":\""+getAnyDenom()+"\",\"quantity\":0}]}"))
        .andExpect(status().isOk()).andReturn();
    String safeSessionId = body(openSafe).get("id").asText();

    mvc.perform(post("/api/cash/transfers").header("Authorization", bearer()).contentType(MediaType.APPLICATION_JSON)
        .content("{\"fromSessionId\":\""+sessionId+"\",\"toSessionId\":\""+safeSessionId+"\",\"amount\":200,\"reason\":\"vault drop\",\"transferType\":\"VAULT_DROP\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.transferType").value("VAULT_DROP"));

    mvc.perform(get("/api/cash/safe-summary").header("Authorization", bearer()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.items").isArray());
  }

  @Test @Order(4)
  void syncIdempotencyConflictAndContainerCustody() throws Exception {
    // sync conflict/idempotency
    String opId = UUID.randomUUID().toString();
    String deviceId = UUID.randomUUID().toString();
    String event = "{\"deviceId\":\""+deviceId+"\",\"operationId\":\""+opId+"\",\"operationType\":\"UPSERT\",\"aggregateType\":\"CUSTOMER\",\"aggregateId\":\""+customerId+"\",\"occurredAtLocal\":\"2026-01-01T10:00:00Z\",\"payload\":\"{\\\"id\\\":\\\""+customerId+"\\\",\\\"name\\\":\\\"TC Cliente Sync\\\"}\",\"version\":2}";
    mvc.perform(post("/api/sync/push").header("Authorization", bearer()).contentType(MediaType.APPLICATION_JSON)
        .content("{\"events\":["+event+"]}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.results[0].status").value("CONFIRMED"));
    mvc.perform(post("/api/sync/push").header("Authorization", bearer()).contentType(MediaType.APPLICATION_JSON)
        .content("{\"events\":["+event+"]}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.results[0].resultMessage").value("duplicate-ignored"));

    String opId2 = UUID.randomUUID().toString();
    String oldEvent = "{\"deviceId\":\""+deviceId+"\",\"operationId\":\""+opId2+"\",\"operationType\":\"UPSERT\",\"aggregateType\":\"CUSTOMER\",\"aggregateId\":\""+customerId+"\",\"occurredAtLocal\":\"2026-01-01T09:00:00Z\",\"payload\":\"{\\\"id\\\":\\\""+customerId+"\\\",\\\"name\\\":\\\"Old\\\"}\",\"version\":1}";
    mvc.perform(post("/api/sync/push").header("Authorization", bearer()).contentType(MediaType.APPLICATION_JSON)
        .content("{\"events\":["+oldEvent+"]}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.results[0].status").value("CONFLICT"));

    // container real unit lifecycle with delivery
    MvcResult cont = mvc.perform(post("/api/containers").header("Authorization", bearer()).contentType(MediaType.APPLICATION_JSON)
        .content("{\"code\":\"G20-001\",\"status\":\"AVAILABLE\"}"))
        .andExpect(status().isOk()).andReturn();
    String containerId = body(cont).get("id").asText();

    MvcResult del = mvc.perform(post("/api/deliveries").header("Authorization", bearer()).contentType(MediaType.APPLICATION_JSON)
        .content("{\"orderId\":\""+orderId+"\",\"status\":\"DELIVERED\",\"notes\":\"delivered\",\"outContainerIds\":[\""+containerId+"\"],\"returnedContainerIds\":[\""+containerId+"\"]}"))
        .andExpect(status().isOk()).andReturn();
    String deliveryId = body(del).get("id").asText();
    assertThat(deliveryId).isNotBlank();

    mvc.perform(get("/api/containers/movements?containerId="+containerId).header("Authorization", bearer()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].containerId").value(containerId));
  }

  @Test @Order(5)
  void whatsappWebhookSignatureAndRbacFailures() throws Exception {
    mvc.perform(get("/api/whatsapp/webhook?hub.mode=subscribe&hub.verify_token=bad&hub.challenge=abc"))
        .andExpect(status().isOk());
    mvc.perform(get("/api/cash/registers")).andExpect(status().is4xxClientError());
    mvc.perform(post("/api/cash/transfers").header("Authorization", bearer()).contentType(MediaType.APPLICATION_JSON)
        .content("{\"fromSessionId\":\""+UUID.randomUUID()+"\",\"toSessionId\":\""+UUID.randomUUID()+"\",\"amount\":10,\"reason\":\"x\"}"))
        .andExpect(status().is4xxClientError());
  }

  @Test @Order(6)
  void productionExpenseReportAndFailures() throws Exception {
    // production
    mvc.perform(post("/api/production/batches").header("Authorization", bearer()).contentType(MediaType.APPLICATION_JSON)
        .content("{\"code\":\"BATCH-001\",\"status\":\"PLANNED\",\"producedQty\":100,\"rejectedQty\":2}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value("BATCH-001"));
    mvc.perform(get("/api/production/batches").header("Authorization", bearer())).andExpect(status().isOk());

    // expense
    mvc.perform(post("/api/expenses").header("Authorization", bearer()).contentType(MediaType.APPLICATION_JSON)
        .content("{\"category\":\"FUEL\",\"description\":\"Diesel\",\"amount\":5000,\"paymentMethod\":\"CASH\"}"))
        .andExpect(status().isOk());
    mvc.perform(get("/api/expenses").header("Authorization", bearer())).andExpect(status().isOk());

    // reports
    mvc.perform(get("/api/reports/dashboard").header("Authorization", bearer()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.customers").exists());

    // failure: bad request
    mvc.perform(post("/api/expenses").header("Authorization", bearer()).contentType(MediaType.APPLICATION_JSON)
        .content("{\"category\":\"\",\"description\":\"\",\"amount\":0}"))
        .andExpect(status().is4xxClientError());
  }

  @Test @Order(7)
  void cashReconcileFlowAndInvalidClose() throws Exception {
    // close session from test 3 and approve/reconcile
    String closeBody = "{\"closingNotes\":\"ok\",\"closingCounts\":[{\"denominationId\":\""+getAnyDenom()+"\",\"quantity\":1}]}";
    mvc.perform(post("/api/cash/sessions/"+sessionId+"/close").header("Authorization", bearer()).contentType(MediaType.APPLICATION_JSON)
        .content(closeBody)).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CLOSED"));

    mvc.perform(post("/api/cash/sessions/"+sessionId+"/approve").header("Authorization", bearer()).contentType(MediaType.APPLICATION_JSON)
        .content("{\"notes\":\"approved\"}"))
        .andExpect(status().isOk()).andExpect(jsonPath("$.reconciliationStatus").value("APPROVED"));

    mvc.perform(post("/api/cash/sessions/"+sessionId+"/reconcile").header("Authorization", bearer()).contentType(MediaType.APPLICATION_JSON)
        .content("{\"notes\":\"reconciled\"}"))
        .andExpect(status().isOk()).andExpect(jsonPath("$.reconciliationStatus").value("RECONCILED"));

    // failure: reconcile again
    mvc.perform(post("/api/cash/sessions/"+sessionId+"/reconcile").header("Authorization", bearer()).contentType(MediaType.APPLICATION_JSON)
        .content("{\"notes\":\"again\"}"))
        .andExpect(status().is4xxClientError());
  }

  private String getAnyDenom() throws Exception {
    MvcResult r = mvc.perform(get("/api/cash/denominations").header("Authorization", bearer())).andExpect(status().isOk()).andReturn();
    return body(r).get(0).get("id").asText();
  }
}
