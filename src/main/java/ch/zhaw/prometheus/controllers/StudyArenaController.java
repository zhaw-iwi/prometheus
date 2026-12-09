package ch.zhaw.prometheus.controllers;

import ch.zhaw.prometheus.application.study.StudyArenaAccess;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/study/arena")
public class StudyArenaController {
    private final StudyArenaAccess access;
    public StudyArenaController(StudyArenaAccess access){this.access=access;}
    @GetMapping("/eligibility")
    public StudyArenaAccess.Eligibility eligibility(@RequestHeader(name=StudyController.TOKEN_HEADER,required=false)String token){
        return access.eligibility(token);
    }
}
