package ch.zhaw.prometheus.application.study;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {"prometheus.study.sensing=camera", "prometheus.study.collection-enabled=true","prometheus.study.collection-mode=PILOT",
        "prometheus.study.max-active=4", "prometheus.study.information-version=participant-fixture",
        "prometheus.study.information-text=Please tick “I have read the participant information and agree to participate.”",
        "prometheus.runtime.tick.enabled=false", "prometheus.admin.token=local-test-operator"})
@AutoConfigureMockMvc
class StudyHumanInvitationsIntegrationTest {
    @Autowired MockMvc http;
    @Autowired ObjectMapper mapper;
    @Autowired StudySessions sessions;
    @Autowired StudyAttemptRepository attempts;
    private static final String LABEL = "I have read the participant information and agree to participate.";

    @Test
    void issuedInvitationPreservesItsFrozenInformationExactly() throws Exception {
        var invitation = sessions.invite(StudyAttempt.Mode.PILOT, null, null);
        var attempt = attempts.findById(invitation.session().id()).orElseThrow();
        String damaged = "Please tick \uFFFD\uFFFD\uFFFD" + LABEL + "\uFFFD\uFFFD\uFFFD The helper decides separately.";
        attempt.informationText = damaged;
        attempts.saveAndFlush(attempt);

        http.perform(get("/api/study/page").header("X-Prometheus-Study-Token", invitation.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.information").value(damaged));
        assertEquals(damaged, attempts.findById(attempt.id).orElseThrow().informationText);
    }

    @Test void pilotAuthorityDoesNotOpenMain() {
        assertEquals(false,sessions.invitationsOpen(StudyAttempt.Mode.MAIN));
        org.junit.jupiter.api.Assertions.assertThrows(org.springframework.web.server.ResponseStatusException.class,
                ()->sessions.invite(StudyAttempt.Mode.MAIN,null,null));
    }

    @ParameterizedTest
    @ValueSource(strings = {"PILOT"})
    void operatorCanIssueBalancedCodesThatStartAtExplicitConsent(String mode) throws Exception {
        String admin = "X-Prometheus-Admin-Token";
        http.perform(get("/admin/study/attempts").param("mode", mode).header(admin, "local-test-operator"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.invitationsOpen").value(true));
        String request = mapper.writeValueAsString(new StudyOperations.BatchRequest(UUID.randomUUID(), StudyAttempt.Mode.valueOf(mode), 3));
        var response = http.perform(post("/admin/study/batches").header(admin, "local-test-operator")
                        .contentType("application/json").content(request)).andExpect(status().isOk()).andReturn().getResponse();
        var scenarios = new HashSet<String>();
        for (var invitation : mapper.readTree(response.getContentAsByteArray()).required("invitations")) {
            var session = invitation.required("session");
            scenarios.add(session.required("scenario").asText());
            assertEquals(mode, session.required("mode").asText());
            String token = invitation.required("token").asText();
            http.perform(get("/api/study/page").header("X-Prometheus-Study-Token", token))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.session.stage").value("INFORMATION"))
                    .andExpect(jsonPath("$.workflow.steps[0].label").value("Explore"))
                    .andExpect(jsonPath("$.workflow.steps[4].label").value("Reflect"))
                    .andExpect(jsonPath("$.information").value("Please tick “" + LABEL + "”"))
                    .andExpect(jsonPath("$.camera").value(true));
            http.perform(post("/api/study/consent").header("X-Prometheus-Study-Token", token)
                            .contentType("application/json").content("{\"version\":\"participant-fixture\",\"finalEvaluation\":true}"))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.stage").value("PRE"));
        }
        assertEquals(Set.of("L1", "L2", "L3"), scenarios);
    }
}
