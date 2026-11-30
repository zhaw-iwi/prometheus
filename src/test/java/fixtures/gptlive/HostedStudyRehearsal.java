package fixtures.gptlive;

import ch.zhaw.prometheus.PrometheusApplication;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

/** Explicit rehearsal entry point. These classes are outside the release JAR. */
@RestController
@RequestMapping("/admin/study/rehearsal")
public class HostedStudyRehearsal {
    public static void main(String[] args) {
        new SpringApplication(PrometheusApplication.class, LiveSmokeConfiguration.class, HostedStudyRehearsal.class)
                .run("--prometheus.study.dedicated-web=true", "--prometheus.study.collection-enabled=false");
    }

    private final LiveSmokeConfiguration.FixtureApi fixture;
    private final String adminToken;

    public HostedStudyRehearsal(LiveSmokeConfiguration.FixtureApi fixture, @Value("${prometheus.admin.token}") String adminToken) {
        this.fixture = fixture;
        this.adminToken = adminToken;
    }

    private void authenticate(String token) {
        if (adminToken.isBlank() || token == null || !MessageDigest.isEqual(adminToken.getBytes(StandardCharsets.UTF_8), token.getBytes(StandardCharsets.UTF_8))) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
    }

    @PostMapping("/study-script")
    public Map<String,Boolean> script(@RequestHeader(name="X-Prometheus-Admin-Token", required=false) String token,
                                      @RequestBody LiveSmokeConfiguration.FixtureApi.StudyScript script) {
        authenticate(token);
        return fixture.script(script);
    }

    @GetMapping("/capacity")
    public Map<String,Object> capacity(@RequestHeader(name="X-Prometheus-Admin-Token", required=false) String token) throws Exception {
        authenticate(token);
        return fixture.capacity();
    }
}
