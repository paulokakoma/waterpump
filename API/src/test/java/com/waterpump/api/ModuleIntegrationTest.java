package com.waterpump.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class ModuleIntegrationTest {

  @Autowired MockMvc mvc;
  private final ObjectMapper om = new ObjectMapper().findAndRegisterModules();

  static String token;
  static String productId;
  static String customerId;
  static String orderId;
  static String saleId;
  static String sessionId;
  static String registerId;

  private String bearer() { return "Bearer " + token; }

  private JsonNode body(MvcResult r) throws Exception { return om.readTree(r.getResponse().getContentAsString()); }
  private String firstDenom() throws Exception {
    MvcResult r = mvc.perform(get("/api/cash/denominations").header("Authorization", bearer())).andExpect(status().isOk()).andReturn();
    return body(r).get(0).get("id").asText();
  }

  @Test @Order(1)
  void login() throws Exception {
    MvcResult r = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
        .content("{\"username\":\"admin\",\"password\":\"admin123\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.token").exists())
        .andReturn();
    token = body(r).get("token").asText();
    assertThat(token).isNotBlank();
  }

  @Test @Order(2)
  void productsCrudAndStock() throws Exception {
    MvcResult c = mvc.perform(post("/api/products").header("Authorization", bearer()).contentType(MediaType.APPLICATION_JSON)
        .content("{\"sku\":\"AGUA-5L\",\"name\":\"Galao 5L\",\"unitPrice\":200,\"active\":true,\"minStockQuantity\":5}"))
        .andExpect(status().isOk()).andReturn();
    productId = body(c).get("id").asText();

    mvc.perform(get("/api/products").header("Authorization", bearer()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[?(@.id=='"+productId+"')]").exists());

    mvc.perform(post("/api/inventory/movements").header("Authorization", bearer()).contentType(MediaType.APPLICATION_JSON)
        .content("{\"productId\":\""+productId+"\",\"type\":\"IN\",\"quantity\":20,\"reason\":\"seed\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.balanceAfter").value(20));

    mvc.perform(get("/api/inventory/stock").header("Authorization", bearer()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[?(@.productId=='"+productId+"')].stockQuantity").exists());
  }

  @Test @Order(3)
  void customerOrderSalePaymentFlow() throws Exception {
    MvcResult cust = mvc.perform(post("/api/customers").header("Authorization", bearer()).contentType(MediaType.APPLICATION_JSON)
        .content("{\"name\":\"Cliente Teste\",\"phone\":\"900000000\"}"))
        .andExpect(status().isOk()).andReturn();
    customerId = body(cust).get("id").asText();

    MvcResult ord = mvc.perform(post("/api/orders").header("Authorization", bearer()).contentType(MediaType.APPLICATION_JSON)
        .content("{\"customerId\":\""+customerId+"\",\"source\":\"COUNTER\",\"items\":[{\"productId\":\""+productId+"\",\"quantity\":2}]}"))
        .andExpect(status().isOk()).andReturn();
    orderId = body(ord).get("id").asText();
    assertThat(body(ord).get("totalAmount").asDouble()).isGreaterThan(0);

    mvc.perform(get("/api/orders/"+orderId).header("Authorization", bearer()))
        .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(orderId));

    MvcResult sale = mvc.perform(post("/api/sales").header("Authorization", bearer()).contentType(MediaType.APPLICATION_JSON)
        .content("{\"customerId\":\""+customerId+"\",\"orderId\":\""+orderId+"\",\"source\":\"COUNTER\",\"items\":[{\"productId\":\""+productId+"\",\"quantity\":2}]}"))
        .andExpect(status().isOk()).andReturn();
    saleId = body(sale).get("id").asText();

    mvc.perform(post("/api/payments").header("Authorization", bearer()).contentType(MediaType.APPLICATION_JSON)
        .content("{\"saleId\":\""+saleId+"\",\"customerId\":\""+customerId+"\",\"method\":\"CASH\",\"status\":\"CONFIRMED\",\"amount\":400}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("CONFIRMED"));
  }

  @Test @Order(4)
  void cashSessionTransferApprove() throws Exception {
    MvcResult regs = mvc.perform(get("/api/cash/registers").header("Authorization", bearer()))
        .andExpect(status().isOk()).andReturn();
    JsonNode arr = body(regs);
    registerId = arr.get(0).get("id").asText();

    // create second register
    MvcResult r2 = mvc.perform(post("/api/cash/registers").header("Authorization", bearer()).contentType(MediaType.APPLICATION_JSON)
        .content("{\"code\":\"CAIXA-02\",\"name\":\"Caixa 2\",\"location\":\"Sala\"}"))
        .andExpect(status().isOk()).andReturn();
    String reg2 = body(r2).get("id").asText();

    MvcResult s1 = mvc.perform(post("/api/cash/sessions/open").header("Authorization", bearer()).contentType(MediaType.APPLICATION_JSON)
        .content("{\"cashRegisterId\":\""+registerId+"\",\"openingAmount\":1000,\"openingCounts\":[{\"denominationId\":\""+firstDenom()+"\",\"quantity\":1}]}"))
        .andExpect(status().isOk()).andReturn();
    sessionId = body(s1).get("id").asText();

    MvcResult s2 = mvc.perform(post("/api/cash/sessions/open").header("Authorization", bearer()).contentType(MediaType.APPLICATION_JSON)
        .content("{\"cashRegisterId\":\""+reg2+"\",\"openingAmount\":500,\"openingCounts\":[{\"denominationId\":\""+firstDenom()+"\",\"quantity\":1}]}"))
        .andExpect(status().isOk()).andReturn();
    String session2 = body(s2).get("id").asText();

    mvc.perform(post("/api/cash/transfers").header("Authorization", bearer()).contentType(MediaType.APPLICATION_JSON)
        .content("{\"fromSessionId\":\""+sessionId+"\",\"toSessionId\":\""+session2+"\",\"amount\":100,\"reason\":\"troco\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("APPROVED"));

    mvc.perform(post("/api/cash/sessions/"+sessionId+"/close").header("Authorization", bearer()).contentType(MediaType.APPLICATION_JSON)
        .content("{\"closingNotes\":\"fecho\",\"closingCounts\":[{\"denominationId\":\""+firstDenom()+"\",\"quantity\":1}]}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("CLOSED"));

    mvc.perform(post("/api/cash/sessions/"+sessionId+"/approve").header("Authorization", bearer()).contentType(MediaType.APPLICATION_JSON)
        .content("{\"notes\":\"ok\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.reconciliationStatus").value("APPROVED"));
  }

  @Test @Order(5)
  void syncIsIdempotentAndConflicts() throws Exception {
    String opId = UUID.randomUUID().toString();
    String deviceId = UUID.randomUUID().toString();
    String payload = "{\"deviceId\":\""+deviceId+"\",\"operationId\":\""+opId+"\",\"operationType\":\"UPSERT\",\"aggregateType\":\"PRODUCT\",\"aggregateId\":\""+productId+"\",\"occurredAtLocal\":\"2026-01-01T10:00:00Z\",\"payload\":\"{\\\"id\\\":\\\""+productId+"\\\",\\\"name\\\":\\\"Galao 5L Sync\\\"}\",\"version\":2}";
    mvc.perform(post("/api/sync/push").header("Authorization", bearer()).contentType(MediaType.APPLICATION_JSON)
        .content("{\"events\":["+payload+"]}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.results[0].status").value("CONFIRMED"));

    mvc.perform(post("/api/sync/push").header("Authorization", bearer()).contentType(MediaType.APPLICATION_JSON)
        .content("{\"events\":["+payload+"]}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.results[0].resultMessage").value("duplicate-ignored"));

    String opId2 = UUID.randomUUID().toString();
    String oldPayload = "{\"deviceId\":\""+deviceId+"\",\"operationId\":\""+opId2+"\",\"operationType\":\"UPSERT\",\"aggregateType\":\"PRODUCT\",\"aggregateId\":\""+productId+"\",\"occurredAtLocal\":\"2026-01-01T09:00:00Z\",\"payload\":\"{\\\"id\\\":\\\""+productId+"\\\",\\\"name\\\":\\\"Old\\\"}\",\"version\":1}";
    mvc.perform(post("/api/sync/push").header("Authorization", bearer()).contentType(MediaType.APPLICATION_JSON)
        .content("{\"events\":["+oldPayload+"]}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.results[0].status").value("CONFLICT"));
  }

  @Test @Order(6)
  void whatsappAndAudit() throws Exception {
    mvc.perform(post("/api/whatsapp/messages").header("Authorization", bearer()).contentType(MediaType.APPLICATION_JSON)
        .content("{\"phone\":\"+244900000001\",\"direction\":\"OUTBOUND\",\"body\":\"ola\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").exists());

    mvc.perform(get("/api/whatsapp/webhook?hub.mode=subscribe&hub.verify_token=x&hub.challenge=abc"))
        .andExpect(status().isOk());

    mvc.perform(get("/api/audit/logs").header("Authorization", bearer()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].action").exists());
  }

  @Test @Order(7)
  void rbacAndFailureScenarios() throws Exception {
    // no token
    mvc.perform(get("/api/products")).andExpect(status().is4xxClientError());

    // invalid login
    mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
        .content("{\"username\":\"admin\",\"password\":\"wrong\"}"))
        .andExpect(status().is4xxClientError());

    // invalid payload
    mvc.perform(post("/api/products").header("Authorization", bearer()).contentType(MediaType.APPLICATION_JSON)
        .content("{\"sku\":\"\",\"name\":\"\",\"unitPrice\":-1}"))
        .andExpect(status().is4xxClientError());

    // insufficient stock reserve on order
    mvc.perform(post("/api/orders").header("Authorization", bearer()).contentType(MediaType.APPLICATION_JSON)
        .content("{\"customerId\":\""+customerId+"\",\"source\":\"COUNTER\",\"items\":[{\"productId\":\""+productId+"\",\"quantity\":99999}]}"))
        .andExpect(status().is4xxClientError());

    // sync conflict is covered in test 5; ensure audit readable
    mvc.perform(get("/api/audit/logs").header("Authorization", bearer())).andExpect(status().isOk());
  }
}
