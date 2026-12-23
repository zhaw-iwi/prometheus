package ch.zhaw.prometheus.application.study;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import ch.zhaw.prometheus.spi.LanguageModelGateway;

@SpringBootTest(properties={"prometheus.runtime.tick.enabled=false","prometheus.study.dedicated-web=true",
        "prometheus.admin.token=study-test-admin"})
@AutoConfigureMockMvc
class StudyCockpitBoundaryTest {
    @Autowired MockMvc http;
    @MockitoBean LanguageModelGateway gateway;
    @Test void dedicatedHostServesSharedViewsButKeepsGenericRoutesClosed() throws Exception {
        http.perform(get("/")).andExpect(status().isFound()).andExpect(header().string("Location","/hri-study/index.html"));
        for(String path:List.of("/hri-study/index.html","/hri-study/study-header.js","/hri-study/privacy.html","/valerian/components/views.js","/valerian/components/templates.js",
                "/valerian/embodiment/view.js","/valerian/embodiment/robot.js","/valerian/embodiment/view.css"))
            http.perform(get(path)).andExpect(status().isOk());
        for(String path:List.of("/valerian/index.html","/valerian/script.js","/agent","/demo/agent-types",
                "/agent/82828282-8282-4282-8282-828282828282"))
            http.perform(get(path)).andExpect(status().isNotFound());
        http.perform(post("/demo/session").contentType("application/json").content("{}"))
                .andExpect(status().isNotFound());
        http.perform(get("/hri-study/privacy.html")).andExpect(content().string(
                org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("rankings"))));
        http.perform(post("/api/study/start")).andExpect(status().isUnauthorized());
        http.perform(get("/api/study/page")).andExpect(status().isUnauthorized());
        http.perform(get("/admin/study/attempts?mode=SYNTHETIC")).andExpect(status().isUnauthorized());
    }
}
