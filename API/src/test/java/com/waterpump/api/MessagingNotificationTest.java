package com.waterpump.api;
import com.fasterxml.jackson.databind.*; import org.junit.jupiter.api.*; import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest; import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType; import org.springframework.test.context.ActiveProfiles; import org.springframework.test.web.servlet.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*; import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest @AutoConfigureMockMvc @ActiveProfiles("test") @TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class MessagingNotificationTest {
  @Autowired MockMvc mvc; ObjectMapper om=new ObjectMapper().findAndRegisterModules();
  static String token, customerId, productId, orderId, notifId;
  String b(){return "Bearer "+token;} JsonNode j(MvcResult r)throws Exception{return om.readTree(r.getResponse().getContentAsString());}

  @Test @Order(1) void setup() throws Exception {
    MvcResult r=mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("{\"username\":\"admin\",\"password\":\"admin123\"}")).andExpect(status().isOk()).andReturn();
    token=j(r).has("accessToken")?j(r).get("accessToken").asText():j(r).get("token").asText();
    r=mvc.perform(post("/api/customers").header("Authorization",b()).contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"C Msg\",\"phone\":\"244900000\",\"active\":true}")).andExpect(status().isOk()).andReturn();
    customerId=j(r).get("id").asText();
    r=mvc.perform(post("/api/products").header("Authorization",b()).contentType(MediaType.APPLICATION_JSON).content("{\"sku\":\"MSG-1\",\"name\":\"Agua\",\"unitPrice\":100,\"stockQuantity\":10,\"minStock\":1,\"reservedQuantity\":0,\"active\":true,\"returnableContainer\":true}")).andExpect(status().isOk()).andReturn();
    productId=j(r).get("id").asText();
    mvc.perform(post("/api/inventory/movements").header("Authorization",b()).contentType(MediaType.APPLICATION_JSON).content("{\"productId\":\""+productId+"\",\"type\":\"IN\",\"quantity\":10,\"reason\":\"seed\"}")).andExpect(status().isOk());
  }

  @Test @Order(2) void orderCreatesNotificationAndOutbox() throws Exception {
    MvcResult r=mvc.perform(post("/api/orders").header("Authorization",b()).contentType(MediaType.APPLICATION_JSON)
      .content("{\"customerId\":\""+customerId+"\",\"source\":\"COUNTER\",\"items\":[{\"productId\":\""+productId+"\",\"quantity\":1,\"unitPrice\":100}]}"))
      .andExpect(status().isOk()).andReturn();
    orderId=j(r).get("id").asText();
    MvcResult n=mvc.perform(get("/api/notifications").header("Authorization",b())).andExpect(status().isOk()).andExpect(jsonPath("$[0].type").exists()).andReturn();
    Assertions.assertTrue(j(n).size() > 0, "expected notifications");
    notifId=j(n).get(0).get("id").asText();
    mvc.perform(get("/api/notifications/outbox").header("Authorization",b())).andExpect(status().isOk()).andExpect(jsonPath("$[0].channel").value("WHATSAPP"));
  }

  @Test @Order(3) void markReadAndSend() throws Exception {
    mvc.perform(post("/api/notifications/"+notifId+"/read").header("Authorization",b())).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("READ"));
    mvc.perform(post("/api/notifications/send").header("Authorization",b()).contentType(MediaType.APPLICATION_JSON)
      .content("{\"customerId\":\""+customerId+"\",\"phone\":\"244900000\",\"body\":\"Ola\",\"referenceType\":\"Customer\",\"referenceId\":\""+customerId+"\"}"))
      .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PENDING"));
  }

  @Test @Order(4) void whatsappInboundWebhookCreatesNotification() throws Exception {
    String payload="{\"entry\":[{\"changes\":[{\"value\":{\"messages\":[{\"from\":\"244900000\",\"id\":\"wamid.TEST1\",\"type\":\"text\",\"text\":{\"body\":\"Preciso de agua\"}}]}}]}]}";
    mvc.perform(post("/api/whatsapp/webhook").contentType(MediaType.APPLICATION_JSON).content(payload))
      .andExpect(status().isOk()).andExpect(jsonPath("$.received").value(true));
    mvc.perform(get("/api/notifications").header("Authorization",b())).andExpect(status().isOk()).andExpect(jsonPath("$[?(@.type=='WHATSAPP_INBOUND')]").exists());
    mvc.perform(get("/api/whatsapp/messages").header("Authorization",b())).andExpect(status().isOk()).andExpect(jsonPath("$[0].direction").exists());
  }
}
