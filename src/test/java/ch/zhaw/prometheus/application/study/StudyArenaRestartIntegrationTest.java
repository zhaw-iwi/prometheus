package ch.zhaw.prometheus.application.study;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.support.GenericApplicationContext;
import ch.zhaw.prometheus.PrometheusApplication;
import ch.zhaw.prometheus.spi.LanguageModelGateway;

/** Closes the complete application context and reconstructs its services from the owned MySQL database. */
class StudyArenaRestartIntegrationTest {
    ConfigurableApplicationContext open(LanguageModelGateway gateway){return new SpringApplicationBuilder(PrometheusApplication.class).web(WebApplicationType.NONE)
        .initializers(context->((GenericApplicationContext)context).registerBean("arenaRestartGateway",LanguageModelGateway.class,()->gateway,definition->definition.setPrimary(true))).run();}
    StudyArenaIntegrationTest fixture(ConfigurableApplicationContext context,LanguageModelGateway gateway){
        var f=new StudyArenaIntegrationTest();f.sessions=context.getBean(StudySessions.class);f.turns=context.getBean(StudyTurns.class);
        f.procedure=context.getBean(StudyProcedure.class);f.arena=context.getBean(StudyArena.class);f.gateway=gateway;return f;
    }
    @Test void committedStepAndRenderLeaseSurviveApplicationRestart(){
        assertTrue(Objects.toString(System.getenv("SPRING_DATASOURCE_URL"),"").matches("jdbc:mysql://(localhost|127\\.0\\.0\\.1):[0-9]+/prometheus_gptlive_[a-z0-9]+"));
        var gateway=mock(LanguageModelGateway.class);String token;UUID stepId,eventId,caseId,agentId,owner=UUID.randomUUID();int next;
        try(var first=open(gateway)){
            var f=fixture(first,gateway);var i=f.prepared("L1",false);token=i.token();f.lockPost(token);var entry=f.arena.enter(token,UUID.randomUUID());f.gameScript();
            assertEquals(entry.id(),f.arena.compareSynthetic(i.session().id()).id());
            var run=entry.cases().getFirst();f.completeStep(run);run=f.arena.list(token).getFirst().cases().getFirst();next=run.nextStep();caseId=run.id();
            var step=f.arena.advance(caseId,next);stepId=step.id();eventId=step.responseEventId();assertTrue(f.arena.beginRender(stepId,owner).playAllowed());
            agentId=first.getBean(StudyArenaCaseRepository.class).findById(caseId).orElseThrow().agentId;
        }
        try(var second=open(gateway)){
            var f=fixture(second,gateway);f.gameScript();int calls=mockingDetails(gateway).getInvocations().size();var restored=f.arena.advance(caseId,next);
            assertEquals(stepId,restored.id());assertEquals(eventId,restored.responseEventId());assertEquals(calls,mockingDetails(gateway).getInvocations().size());
            assertTrue(second.getBean(StudyAgentRegistry.class).contains(agentId));assertFalse(f.arena.beginRender(stepId,owner).playAllowed());
            f.arena.deliver(stepId,new StudyArena.Delivery(owner,true,"LOST_CAPTURE",null,StudyArena.RENDERING));
            for(int n=0;n<80;n++){var entry=f.arena.list(token).getFirst();if(entry.status().equals("COMPLETE"))break;f.completeStep(entry.cases().stream().filter(c->c.status()!=StudyArenaCase.Status.COMPLETE).findFirst().orElseThrow());}
            assertEquals("COMPLETE",f.arena.list(token).getFirst().status());
            assertEquals(StudyArenaStep.Status.REPORTED,second.getBean(StudyArenaStepRepository.class).findByCaseIdAndStepNumber(caseId,0).orElseThrow().status);
        }
    }
}
