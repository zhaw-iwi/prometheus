package ch.zhaw.prometheus.controllers;

import ch.zhaw.prometheus.application.study.*;
import java.util.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.bind.annotation.*;

@RestController
public class StudyArenaController {
    public record Submission(UUID requestId) {}
    public record Advance(int expectedStep) {}
    public record Render(UUID owner) {}
    private final StudyArenaAccess access;
    private final StudyArena arena;
    private final String adminToken;
    public StudyArenaController(StudyArenaAccess access,StudyArena arena,@Value("${prometheus.admin.token:}")String adminToken){this.access=access;this.arena=arena;this.adminToken=adminToken;}
    @GetMapping("/api/study/arena/eligibility")
    public StudyArenaAccess.Eligibility eligibility(@RequestHeader(name=StudyController.TOKEN_HEADER,required=false)String token){
        return access.eligibility(token);
    }
    @PostMapping("/api/study/arena/entries")
    public StudyArena.EntryView enter(@RequestHeader(name=StudyController.TOKEN_HEADER,required=false)String token,@RequestBody Submission request){return arena.enter(token,request.requestId());}
    @GetMapping("/api/study/arena/entries")
    public List<StudyArena.EntryView> entries(@RequestHeader(name=StudyController.TOKEN_HEADER,required=false)String token){return arena.list(token);}
    @GetMapping("/api/study/arena/cases/{caseId}/replay")
    public List<StudyArena.StepView> replay(@RequestHeader(name=StudyController.TOKEN_HEADER,required=false)String token,@PathVariable UUID caseId){return arena.replay(token,caseId);}
    @GetMapping("/admin/study/arena/work")
    public List<StudyArena.Work> work(@RequestHeader(name=AdminAccessCodeController.ADMIN_TOKEN_HEADER,required=false)String token){admin(token);return arena.work();}
    @PostMapping("/admin/study/arena/cases/{caseId}/advance")
    public StudyArena.StepView advance(@RequestHeader(name=AdminAccessCodeController.ADMIN_TOKEN_HEADER,required=false)String token,@PathVariable UUID caseId,@RequestBody Advance request){admin(token);return arena.advance(caseId,request.expectedStep());}
    @PostMapping("/admin/study/arena/cases/{caseId}/rerun")
    public StudyArena.CaseView rerun(@RequestHeader(name=AdminAccessCodeController.ADMIN_TOKEN_HEADER,required=false)String token,@PathVariable UUID caseId,@RequestBody Submission request){admin(token);return arena.rerun(caseId,request.requestId());}
    @PostMapping("/admin/study/arena/steps/{stepId}/render")
    public StudyArena.RenderLease render(@RequestHeader(name=AdminAccessCodeController.ADMIN_TOKEN_HEADER,required=false)String token,@PathVariable UUID stepId,@RequestBody Render request){admin(token);return arena.beginRender(stepId,request.owner());}
    @PostMapping("/admin/study/arena/steps/{stepId}/delivery")
    public StudyArena.StepView delivery(@RequestHeader(name=AdminAccessCodeController.ADMIN_TOKEN_HEADER,required=false)String token,@PathVariable UUID stepId,@RequestBody StudyArena.Delivery report){admin(token);return arena.deliver(stepId,report);}
    private void admin(String token){if(token==null||adminToken.isBlank()||!MessageDigest.isEqual(token.getBytes(StandardCharsets.UTF_8),adminToken.getBytes(StandardCharsets.UTF_8)))throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);}
}
