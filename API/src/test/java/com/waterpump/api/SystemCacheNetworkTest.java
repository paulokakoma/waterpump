package com.waterpump.api;
import com.fasterxml.jackson.databind.*; import org.junit.jupiter.api.*; import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest; import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType; import org.springframework.test.context.ActiveProfiles; import org.springframework.test.web.servlet.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*; import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest @AutoConfigureMockMvc @ActiveProfiles("test")
class SystemCacheNetworkTest {
  @Autowired MockMvc mvc; ObjectMapper om=new ObjectMapper().findAndRegisterModules();
  String token(){ try { MvcResult r=mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("{\"username\":\"admin\",\"password\":\"admin123\"}")).andExpect(status().isOk()).andReturn(); JsonNode j=om.readTree(r.getResponse().getContentAsString()); return "Bearer "+(j.has("accessToken")?j.get("accessToken").asText():j.get("token").asText()); } catch(Exception e){ throw new RuntimeException(e);} }

  @Test void systemStatusEndpoint() throws Exception {
    mvc.perform(get("/api/system/status")).andExpect(status().isOk())
      .andExpect(jsonPath("$.mode").exists())
      .andExpect(jsonPath("$.redis").exists());
  }

  @Test void networkDetectedReportsModeAndSync() throws Exception {
    String b=token();
    mvc.perform(post("/api/settings/network-detected").header("Authorization",b).contentType(MediaType.APPLICATION_JSON)
      .content("{\"eventType\":\"CONNECTED\",\"networkType\":\"WIFI\",\"pendingSyncEvents\":[]}"))
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.syncTriggered").exists())
      .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Mode=")));
  }
}
