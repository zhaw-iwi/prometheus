package ch.zhaw.prometheus.controllers;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import ch.zhaw.prometheus.application.study.*;

@RestController
public class StudyController {
    public static final String TOKEN_HEADER="X-Prometheus-Study-Token";
    private final StudySessions sessions;
    private final StudyTurns turns;
    private final StudyEvidence evidence;
    private final StudyProcedure procedure;
    private final String adminToken;
    private final StudyOperations operations;
    private final StudyCohorts cohorts;
    private final StudyErasure erasure;
    public record Invite(StudyAttempt.Mode mode, String scenario, UUID predecessor,boolean foundation) {}
    public record Consent(String version) {}
    public record Finish(String reason) {}
    public StudyController(StudySessions sessions, StudyTurns turns, StudyEvidence evidence, StudyProcedure procedure,StudyOperations operations,StudyCohorts cohorts,StudyErasure erasure,@Value("${prometheus.admin.token:}") String adminToken) {
        this.sessions=sessions; this.turns=turns; this.evidence=evidence; this.procedure=procedure;this.adminToken=adminToken;
        this.operations=operations;this.cohorts=cohorts;this.erasure=erasure;
    }
    @GetMapping("/admin/study/cohorts")
    public java.util.List<StudyCohorts.View> cohorts(@RequestHeader(name=AdminAccessCodeController.ADMIN_TOKEN_HEADER,required=false) String token,
            @RequestParam StudyAttempt.Mode mode) {
        admin(token); return cohorts.list(mode);
    }
    @PutMapping("/admin/study/cohorts/{id}")
    public StudyCohorts.View cohort(@RequestHeader(name=AdminAccessCodeController.ADMIN_TOKEN_HEADER,required=false) String token,
            @PathVariable UUID id,@RequestBody StudyCohorts.Definition definition) {
        admin(token); return cohorts.create(id,definition);
    }
    @DeleteMapping("/admin/study/cohorts/{id}")
    public ResponseEntity<Void> deleteCohort(@RequestHeader(name=AdminAccessCodeController.ADMIN_TOKEN_HEADER,required=false) String token,@PathVariable UUID id) {
        admin(token); erasure.cohort(id); return ResponseEntity.noContent().build();
    }
    @DeleteMapping("/admin/study/attempts/{id}")
    public ResponseEntity<Void> deleteSession(@RequestHeader(name=AdminAccessCodeController.ADMIN_TOKEN_HEADER,required=false) String token,@PathVariable UUID id) {
        admin(token); erasure.session(id); return ResponseEntity.noContent().build();
    }
    @PostMapping("/admin/study/attempts")
    public StudySessions.Invitation invite(@RequestHeader(name=AdminAccessCodeController.ADMIN_TOKEN_HEADER,required=false) String token,
            @RequestBody Invite request) {
        admin(token); return sessions.invite(request.mode(),request.scenario(),request.predecessor(),request.foundation());
    }
    @GetMapping("/admin/study/attempts")
    public StudyOperations.Listing list(@RequestHeader(name=AdminAccessCodeController.ADMIN_TOKEN_HEADER,required=false) String token,
            @RequestParam StudyAttempt.Mode mode,@RequestParam(defaultValue="0")int page,@RequestParam(defaultValue="50")int size,@RequestParam(required=false)UUID cohortId){admin(token);return operations.list(mode,page,size,cohortId);}
    @PostMapping("/admin/study/batches")
    public StudyOperations.BatchResult provision(@RequestHeader(name=AdminAccessCodeController.ADMIN_TOKEN_HEADER,required=false)String token,@RequestBody StudyOperations.BatchRequest request){admin(token);return operations.provision(request);}
    @PostMapping("/admin/study/attempts/{id}/assistance")
    public ResponseEntity<Void> assist(@RequestHeader(name=AdminAccessCodeController.ADMIN_TOKEN_HEADER,required=false)String token,@PathVariable UUID id,@RequestBody StudyOperations.Assistance note){admin(token);operations.assist(id,note);return ResponseEntity.noContent().build();}
    @GetMapping("/admin/study/export")
    public com.fasterxml.jackson.databind.JsonNode dataset(@RequestHeader(name=AdminAccessCodeController.ADMIN_TOKEN_HEADER,required=false)String token,@RequestParam StudyAttempt.Mode mode,@RequestParam(required=false)UUID cohortId,@RequestParam(required=false)StudyAttempt.WorkflowCondition workflowCondition){admin(token);return operations.dataset(mode,cohortId,workflowCondition);}
    @GetMapping(value="/admin/study/assessments.csv",produces="text/csv")
    public String csv(@RequestHeader(name=AdminAccessCodeController.ADMIN_TOKEN_HEADER,required=false)String token,@RequestParam StudyAttempt.Mode mode,@RequestParam(required=false)UUID cohortId,@RequestParam(required=false)StudyAttempt.WorkflowCondition workflowCondition){admin(token);return StudyOperations.csv(operations.dataset(mode,cohortId,workflowCondition));}
    @GetMapping("/admin/study/attempts/{id}")
    public StudySessions.View inspect(@RequestHeader(name=AdminAccessCodeController.ADMIN_TOKEN_HEADER,required=false) String token,
            @PathVariable UUID id) { admin(token); return sessions.inspect(id); }
    @PostMapping("/admin/study/attempts/{id}/revoke")
    public StudySessions.View revoke(@RequestHeader(name=AdminAccessCodeController.ADMIN_TOKEN_HEADER,required=false) String token,
            @PathVariable UUID id) { admin(token); return sessions.revoke(id); }
    @GetMapping("/admin/study/attempts/{id}/export")
    public com.fasterxml.jackson.databind.JsonNode export(@RequestHeader(name=AdminAccessCodeController.ADMIN_TOKEN_HEADER,required=false) String token,
            @PathVariable UUID id) { admin(token); return evidence.export(id); }
    @GetMapping("/api/study/session")
    public StudySessions.View get(@RequestHeader(name=TOKEN_HEADER,required=false) String token) { return sessions.get(token); }
    @GetMapping("/api/study/page")
    public StudySessions.Page page(@RequestHeader(name=TOKEN_HEADER,required=false) String token) { return sessions.page(token); }
    @PostMapping("/api/study/presence")
    public StudyAdmission.Status presence(@RequestHeader(name=TOKEN_HEADER,required=false)String token){return sessions.presence(token);}
    @GetMapping("/api/study/activity")
    public StudyProcedure.Activity activity(@RequestHeader(name=TOKEN_HEADER,required=false) String token) { return procedure.view(token); }
    @PostMapping("/api/study/predictions")
    public StudyProcedure.Activity prediction(@RequestHeader(name=TOKEN_HEADER,required=false) String token,@RequestBody Map<String,String> answer) { return procedure.predict(token,answer); }
    @GetMapping(path="/api/study/stream",produces=MediaType.TEXT_EVENT_STREAM_VALUE)
    public org.springframework.web.servlet.mvc.method.annotation.SseEmitter stream(@RequestHeader(name=TOKEN_HEADER,required=false) String token,
            @RequestHeader(name="Last-Event-ID",required=false) String cursor) { return sessions.stream(token,cursor); }
    @PostMapping("/api/study/finish")
    public StudySessions.View finish(@RequestHeader(name=TOKEN_HEADER,required=false) String token,
            @RequestBody Finish request) { return sessions.finish(token,request.reason()); }
    @PostMapping(value="/api/study/finish",params="page=true")
    public StudySessions.Page finishPage(@RequestHeader(name=TOKEN_HEADER,required=false) String token,
            @RequestBody Finish request) { return sessions.finishPage(token,request.reason()); }
    @PostMapping("/api/study/complete")
    public StudySessions.View complete(@RequestHeader(name=TOKEN_HEADER,required=false) String token){return sessions.complete(token);}
    @PostMapping("/api/study/consent")
    public StudySessions.View consent(@RequestHeader(name=TOKEN_HEADER,required=false) String token,
            @RequestBody Consent consent) { return sessions.consent(token,consent.version()); }
    @PostMapping("/api/study/forms/{kind}")
    public StudySessions.View form(@RequestHeader(name=TOKEN_HEADER,required=false) String token,
            @PathVariable String kind, @RequestBody Map<String,String> answers) { return sessions.form(token,kind,answers); }
    @PostMapping("/api/study/withdraw")
    public StudySessions.View withdraw(@RequestHeader(name=TOKEN_HEADER,required=false) String token) { return sessions.withdraw(token); }
    @PostMapping("/api/study/turns")
    public StudyTurns.View submit(@RequestHeader(name=TOKEN_HEADER,required=false) String token,
            @RequestBody StudyTurns.Request request) { return turns.submit(token,request); }
    @PostMapping("/api/study/scene")
    public StudyTurns.View scene(@RequestHeader(name=TOKEN_HEADER,required=false) String token,@RequestBody StudyTurns.SceneRequest request) { return turns.scene(token,request); }
    @PostMapping("/api/study/vision")
    public StudyTurns.View vision(@RequestHeader(name=TOKEN_HEADER,required=false) String token,@RequestBody StudyTurns.VisionRequest request) { return turns.vision(token,request); }
    @PostMapping("/api/study/sign")
    public StudyTurns.View sign(@RequestHeader(name=TOKEN_HEADER,required=false) String token,@RequestBody StudyTurns.SignRequest request) { return turns.sign(token,request); }
    @GetMapping("/api/study/turns/{requestId}")
    public StudyTurns.View lookup(@RequestHeader(name=TOKEN_HEADER,required=false) String token,
            @PathVariable UUID requestId) { return turns.lookup(token,requestId); }
    @GetMapping("/api/study/conversation")
    public StudyTurns.Conversation conversation(@RequestHeader(name=TOKEN_HEADER,required=false) String token) { return turns.conversation(token); }
    @PostMapping("/api/study/turns/{requestId}/cancel")
    public StudyTurns.View cancel(@RequestHeader(name=TOKEN_HEADER,required=false) String token,
            @PathVariable UUID requestId) { return turns.cancel(token,requestId); }
    @PostMapping("/api/study/display")
    public ResponseEntity<Void> display(@RequestHeader(name=TOKEN_HEADER,required=false) String token,
            @RequestBody StudyEvidence.Display receipt) { evidence.display(token,receipt); return ResponseEntity.noContent().build(); }
    @GetMapping("/api/study/events")
    public List<com.fasterxml.jackson.databind.JsonNode> events(@RequestHeader(name=TOKEN_HEADER,required=false) String token) {
        return evidence.participantEvents(token);
    }
    @PostMapping("/api/study/navigation")
    public ResponseEntity<Void> navigation(@RequestHeader(name=TOKEN_HEADER,required=false) String token,
            @RequestBody StudyEvidence.Navigation event) { evidence.navigation(token,event); return ResponseEntity.noContent().build(); }
    @PostMapping("/api/study/client-events")
    public ResponseEntity<Void> client(@RequestHeader(name=TOKEN_HEADER,required=false) String token,
            @RequestBody StudyEvidence.ClientEvent event) { evidence.client(token,event); return ResponseEntity.noContent().build(); }
    private void admin(String token) {
        if (token==null || adminToken.isBlank() || !MessageDigest.isEqual(token.getBytes(StandardCharsets.UTF_8),adminToken.getBytes(StandardCharsets.UTF_8)))
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
    }
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Void> invalid() { return ResponseEntity.badRequest().build(); }
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<?> rejected(ResponseStatusException failure) {
        if(failure instanceof StudySubmissionConflict conflict) return ResponseEntity.status(409).body(Map.of(
                "code",conflict.reason.name(),"message",Objects.requireNonNull(conflict.getReason())));
        // Only our bounded, participant-facing admission/limit messages are exposed.
        return failure.getStatusCode().value()==429
                ? ResponseEntity.status(429).body(Map.of("message",Objects.requireNonNullElse(failure.getReason(),"Study capacity reached."),"code",Objects.requireNonNullElse(failure.getReason(),"").startsWith("This interaction")?"INTERACTION_LIMIT":"CAPACITY"))
                : ResponseEntity.status(failure.getStatusCode()).build();
    }
}
