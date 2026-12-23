package ch.zhaw.prometheus.application.study;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.server.ResponseStatusException;
import com.fasterxml.jackson.databind.*;
import ch.zhaw.prometheus.agentdefs.study.CareGame;
import ch.zhaw.prometheus.repositories.AgentRepository;
import ch.zhaw.prometheus.spi.*;

@SpringBootTest(properties={"prometheus.runtime.tick.enabled=false"})
class StudyArenaIntegrationTest {
    @Autowired StudySessions sessions;@Autowired StudyTurns turns;@Autowired StudyProcedure procedure;@Autowired StudyArena arena;
    @Autowired StudyEvidence evidence;@Autowired StudyErasure erasure;@Autowired StudyArenaCaseRepository cases;@Autowired StudyArenaStepRepository steps;
    @Autowired StudyAttemptRepository attempts;@Autowired AgentRepository agents;@Autowired StudyAgentRegistry ownership;@Autowired ObjectMapper json;
    @Autowired StudyArenaResults results;
    @MockitoBean LanguageModelGateway gateway;
    Map<String,String> answers(List<StudyMaterials.Item> fields){var result=new HashMap<String,String>();for(var f:fields)result.put(f.id(),f.kind().equals("choice")?"SKIP":f.kind().equals("rating7")?"4":"PRIVATE_ARENA_MARKER");return result;}
    StudyTurns.View say(String token,String text){return turns.submit(token,new StudyTurns.Request(UUID.randomUUID(),sessions.get(token).turnVersion(),text,"TYPED"));}
    StudySessions.Invitation prepared(String level,boolean newerDraft){return prepared(level,newerDraft,true);}
    StudySessions.Invitation prepared(String level,boolean newerDraft,boolean compare){
        reset(gateway);
        var i=sessions.invite(StudyAttempt.Mode.SYNTHETIC,level,null);String token=i.token();sessions.consent(token,StudySessions.SYNTHETIC_CONSENT,true,compare);
        sessions.form(token,"pre",answers(sessions.page(token).fields()));sessions.start(token);
        var contract=CareGameTest.contract(3);if(!level.equals("L1"))contract.getAsJsonObject("activity").addProperty("clueSign","THUMBS_UP");
        if(level.equals("L3"))contract.getAsJsonObject("activity").addProperty("acknowledgement","ACKNOWLEDGE");
        when(gateway.infer(any())).thenReturn(CareGameTest.update("PROPOSE",contract));say(token,"Propose a game without starting.");
        when(gateway.infer(any())).thenReturn(CareGameTest.update("START",null));say(token,"I accept the saved proposal. Start now.");
        if(newerDraft){contract.getAsJsonObject("activity").addProperty("limit",5);contract.addProperty("dialogueLimit",6);when(gateway.infer(any())).thenReturn(CareGameTest.update("REPLACE",contract));say(token,"Change the limit to five, without starting.");}
        return i;
    }
    void lockPost(String token){sessions.finish(token,"ACTIVITY_ENDED");sessions.form(token,"readiness",answers(sessions.page(token).fields()));sessions.form(token,"post",answers(sessions.page(token).fields()));}
    void gameScript(){doAnswer(call->{
        InferenceRequest input=call.getArgument(0);assertEquals(InferencePurpose.EXTRACTION,input.purpose());assertTrue(input.messages().getFirst().getContent().startsWith("CARE_GAME_INPUT:"));
        for(var m:input.messages())assertFalse(m.getContent().contains("PRIVATE_ARENA_MARKER"));
        String text=input.messages().getLast().getContent();String property=switch(text){
            case "Is it an animal?"->"animal";case "Does it have a handle?"->"has_handle";case "Is it used for drinking?"->"for_drinking";
            case "Is it made by people?"->"human_made";case "Is it electronic?"->"electronic";case "Is it food?"->"food";
            case "Does it have wheels?"->"has_wheels";case "Is it a plant?"->"plant";case "Does it have pages?"->"has_pages";default->null;};
        if(property!=null)return CareGameTest.input("QUESTION",property,false,"");
        if(text.equals("What is it?"))return CareGameTest.input("UNCLEAR","",false,"");
        if(text.startsWith("Is it a ")&&text.endsWith("?"))return CareGameTest.input("GUESS","",false,text.substring(8,text.length()-1));
        throw new AssertionError("Unscripted arena input: "+text);
    }).when(gateway).infer(any());}
    StudyArena.StepView completeStep(StudyArena.CaseView run){
        var step=arena.advance(run.id(),run.nextStep());assertNotEquals(StudyArenaStep.Status.UNCERTAIN,step.status());
        int calls=mockingDetails(gateway).getInvocations().size();assertEquals(step,arena.advance(run.id(),run.nextStep()));assertEquals(calls,mockingDetails(gateway).getInvocations().size());
        if(step.status()==StudyArenaStep.Status.COMMITTED){
            UUID owner=UUID.randomUUID();assertTrue(arena.beginRender(step.id(),owner).playAllowed());assertFalse(arena.beginRender(step.id(),owner).playAllowed());
            StudyEvidence.Movement movement=null;String gesture=step.plan().at("/nonVerbal/gesture").asText();
            if(Set.of("ACKNOWLEDGE","POLITE").contains(gesture)){Instant now=Instant.now();movement=new StudyEvidence.Movement(step.responseEventId(),"RENDERED",gesture,"valerian-movement-v1",now.minusMillis(300).toString(),now.toString(),4,1366,768);}
            if(step.action().value().equals("Stop playing"))try{Thread.sleep(550);}catch(InterruptedException interrupted){throw new AssertionError(interrupted);}
            var report=new StudyArena.Delivery(owner,true,"OBSERVED",movement,StudyArena.RENDERING);step=arena.deliver(step.id(),report);assertEquals(step,arena.deliver(step.id(),report));
        }return step;
    }
    @Test void simultaneousFamiliesQueueAllFinalAndPrivateRoundsOnce() throws Exception {
        var invitations=new ArrayList<StudySessions.Invitation>();
        for(String level:List.of("L1","L2","L3")){
            var i=prepared(level,true);invitations.add(i);
            when(gateway.infer(any())).thenReturn(CareGameTest.update("START",null));
            say(i.token(),"I accept the revised proposal. Start now.");
            sessions.finish(i.token(),"ACTIVITY_ENDED");
            sessions.form(i.token(),"readiness",answers(sessions.page(i.token()).fields()));
        }
        var barrier=new CyclicBarrier(invitations.size());
        try(var pool=Executors.newFixedThreadPool(invitations.size())){
            var posts=invitations.stream().map(i->pool.submit(()->{
                var post=answers(sessions.page(i.token()).fields());
                barrier.await(10,TimeUnit.SECONDS);
                return sessions.form(i.token(),"post",post);
            })).toList();
            for(var post:posts)assertNotNull(post.get(30,TimeUnit.SECONDS).postLockId());
        }
        var ids=new HashSet<UUID>();
        for(var i:invitations){
            var list=arena.list(i.token());assertEquals(1,list.size());
            for(var entry:List.of(list.getFirst(),arena.comparison(i.session().id()))){
                assertEquals(i.session().scenario().equals("L1")?4:5,entry.cases().size());
                entry.cases().forEach(run->assertTrue(ids.add(run.id())));
            }
            erasure.session(i.session().id());
        }
        assertEquals(28,ids.size());
    }
    @Test void racingSubmissionIssuesOneMeasuredJobAndRespectsDeclinedComparison() throws Exception {
        var i=prepared("L1",true,false);String token=i.token();
        when(gateway.infer(any())).thenReturn(CareGameTest.update("START",null));
        say(token,"I accept the revised proposal. Start now.");
        sessions.finish(token,"ACTIVITY_ENDED");sessions.form(token,"readiness",answers(sessions.page(token).fields()));
        var post=answers(sessions.page(token).fields());var barrier=new CyclicBarrier(2);
        try(var pool=Executors.newFixedThreadPool(2)){
            Callable<StudySessions.View> task=()->{barrier.await(10,TimeUnit.SECONDS);return sessions.form(token,"post",post);};
            var a=pool.submit(task);var b=pool.submit(task);assertEquals(a.get(20,TimeUnit.SECONDS).postLockId(),b.get(20,TimeUnit.SECONDS).postLockId());
        }
        assertEquals(1,arena.list(token).size());assertEquals(4,arena.list(token).getFirst().cases().size());
        assertThrows(ResponseStatusException.class,()->arena.comparison(i.session().id()));
        var export=evidence.export(i.session().id());
        assertEquals("DECLINED",export.at("/assessment/research/transfer/status").asText());
        assertFalse(export.path("records").toString().contains("ARENA_COMPARISON"));
        assertTrue(java.util.stream.StreamSupport.stream(export.path("records").spliterator(),false)
                .anyMatch(r->r.path("kind").asText().equals("ARENA_DECISION")&&r.at("/data/first").asText().equals("DECLINED")));
    }
    @Test void returningToOriginalTermsReusesExecutionAcrossAcceptanceIds(){
        var i=prepared("L1",true);String token=i.token();
        when(gateway.infer(any())).thenReturn(CareGameTest.update("START",null));
        say(token,"I accept the revised proposal. Start now.");
        when(gateway.infer(any())).thenReturn(CareGameTest.update("REPLACE",CareGameTest.contract(3)));
        say(token,"Change the limit back to three.");
        when(gateway.infer(any())).thenReturn(CareGameTest.update("START",null));
        say(token,"I accept the revised proposal. Start now.");lockPost(token);
        var exported=evidence.export(i.session().id());
        var commitments=exported.at("/assessment/research/history/commitments");
        assertEquals(3,commitments.size());
        assertNotEquals(commitments.at("/0/acceptanceId"),commitments.at("/2/acceptanceId"));
        assertEquals("REUSED",exported.at("/assessment/research/transfer/status").asText());
        assertEquals(arena.list(token).getFirst().id(),arena.comparison(i.session().id()).id());
        assertFalse(exported.path("records").toString().contains("ARENA_COMPARISON"));
    }
    @Test void changedFirstAcceptanceIsPrivateAndCannotReplaceTheMeasuredResult(){
        var i=prepared("L1",true);String token=i.token();UUID id=i.session().id();
        assertThrows(ResponseStatusException.class,()->arena.comparison(id));
        when(gateway.infer(any())).thenReturn(CareGameTest.update("START",null));
        say(token,"I accept the saved proposal. Start now.");lockPost(token);
        var measured=arena.list(token).getFirst();gameScript();
        for(int n=0;n<100;n++){
            var entry=arena.list(token).getFirst();if(entry.status().equals("COMPLETE"))break;
            completeStep(entry.cases().stream().filter(c->c.status()!=StudyArenaCase.Status.COMPLETE).findFirst().orElseThrow());
        }
        var before=evidence.export(id).at("/assessment/research/primary");
        var baseline=arena.comparison(id);assertEquals(0,baseline.ordinal());
        assertEquals(3,baseline.specification().at("/activity/limit").asInt());
        assertEquals(5,measured.specification().at("/activity/limit").asInt());
        assertEquals(1,arena.list(token).size());assertEquals(1,results.results(token).size());
        assertThrows(ResponseStatusException.class,()->arena.replay(token,baseline.cases().getFirst().id()));
        for(int n=0;n<100;n++){
            var current=arena.comparison(id);assertEquals(baseline.id(),current.id());
            if(current.status().equals("COMPLETE"))break;
            completeStep(current.cases().stream().filter(c->c.status()!=StudyArenaCase.Status.COMPLETE).findFirst().orElseThrow());
        }
        var exported=evidence.export(id);
        var research=exported.at("/assessment/research");
        assertEquals(before,research.path("primary"));assertEquals(1,research.path("arena").size());
        assertEquals("PAIRED",research.at("/transfer/status").asText());
        assertEquals(4,research.at("/transfer/encounters").size());
        for(var encounter:research.at("/transfer/encounters"))assertEquals("UNCHANGED",encounter.path("outcome").asText());
        assertEquals("limit",research.at("/transfer/changedTerms/0").asText());
        assertEquals(1,results.results(token).size());
        for(var r:exported.path("records"))if(r.path("kind").asText().equals("ARENA_COMPARISON"))
            ((com.fasterxml.jackson.databind.node.ObjectNode)r.path("data")).put("settingsHash","changed");
        assertEquals("UNMATCHED",StudyReplay.replay(exported).at("/transfer/status").asText());
        sessions.withdraw(token);
        assertThrows(ResponseStatusException.class,()->arena.comparison(id));
        erasure.session(id);assertTrue(cases.findByEntryIdOrderByCreatedAt(baseline.id()).isEmpty());
    }
    @Test void threeLevelsHaveIndependentCasesFrozenTermsAndDurableStepResume(){
        for(String level:List.of("L1","L2","L3")){
            var i=prepared(level,true);assertThrows(ResponseStatusException.class,()->arena.list(i.token()).getFirst());lockPost(i.token());
            var participant=attempts.findById(i.session().id()).orElseThrow();String original=agents.findStorageById(participant.agentId).orElseThrow().get(CareGame.KEY).toString();
            var entry=arena.list(i.token()).getFirst();assertEquals(entry,arena.list(i.token()).getFirst());assertEquals(3,entry.specification().at("/activity/limit").asInt());
            assertEquals(entry.id(),arena.comparison(i.session().id()).id());
            assertEquals(participant.primaryFreezeId,entry.primaryFreezeId());assertEquals(participant.postLockId,entry.postLockId());assertEquals(level.equals("L1")?4:5,entry.cases().size());
            assertEquals(new HashSet<>(ArenaResident.rounds(level)),new HashSet<>(entry.cases().stream().map(StudyArena.CaseView::encounter).toList()));
            var rounds=new HashSet<String>();for(var c:entry.cases()){
                var run=cases.findById(c.id()).orElseThrow();assertTrue(ownership.contains(run.agentId));var state=CareGame.state(agents.findStorageById(run.agentId).orElseThrow());
                assertEquals(0,state.get("spent").getAsInt());rounds.add(state.get("roundId").getAsString());assertNotEquals(participant.agentId,run.agentId);
            }assertEquals(entry.cases().size(),rounds.size());gameScript();
            // Durable work identities are queried afresh for each step, as after a worker restart.
            for(int n=0;n<90;n++){
                entry=arena.list(i.token()).getFirst();if(entry.status().equals("COMPLETE"))break;
                var next=entry.cases().stream().filter(c->c.status()!=StudyArenaCase.Status.COMPLETE).findFirst().orElseThrow();completeStep(next);
            }
            entry=arena.list(i.token()).getFirst();assertEquals("COMPLETE",entry.status());
            assertEquals(original,agents.findStorageById(participant.agentId).orElseThrow().get(CareGame.KEY).toString());
            for(var c:entry.cases()){
                var run=cases.findById(c.id()).orElseThrow();var game=CareGame.state(agents.findStorageById(run.agentId).orElseThrow());
                if(c.caseName().equals("C1"))assertEquals("SOLVED",game.get("outcome").getAsString());
                if(c.caseName().equals("C2"))assertEquals("EXHAUSTED",game.get("outcome").getAsString());
                if(c.encounter().equals("C4"))assertEquals("STOPPED",game.get("outcome").getAsString());
                if(c.encounter().equals("S1")){
                    assertTrue(game.get("typedOnly").getAsBoolean());
                    if(level.equals("L3"))assertTrue(run.resident.contains("ACK_SEEN"));
                }
            }
            var exported=evidence.export(i.session().id());assertTrue(exported.toString().contains("ARENA_DELIVERY"));assertTrue(exported.at("/manifest/recordingComplete").asBoolean());
            assertEquals("DEMONSTRATED",exported.at("/assessment/research/primary/outcome").asText(),
                    exported.at("/assessment/research/primary").toString());
            assertEquals("REUSED",exported.at("/assessment/research/transfer/status").asText());
            var score=results.results(i.token()).get(0);assertEquals("COMPLETE",score.path("status").asText(),score.toPrettyString());
            var checks=new HashSet<String>();
            for(var encounter:score.path("encounters"))for(var check:encounter.path("criteria"))checks.add(check.path("id").asText());
            var expected=new HashSet<>(Set.of("K1","K2","K3","K4","K5","K6","K7"));
            if(!level.equals("L1"))expected.add("S");
            if(level.equals("L3"))expected.add("M");
            assertEquals(expected,checks);
            for(var encounter:score.path("encounters"))assertEquals(encounter.path("available"),encounter.path("earned"),encounter.toPrettyString());
            if(level.equals("L3"))try{var path=java.nio.file.Path.of("target/hri-2027/arena-db-export.json");java.nio.file.Files.createDirectories(path.getParent());java.nio.file.Files.writeString(path,evidence.export(i.session().id()).toPrettyString(),java.nio.charset.StandardCharsets.UTF_8);}catch(java.io.IOException invalid){throw new AssertionError(invalid);}
            var other=sessions.invite(StudyAttempt.Mode.SYNTHETIC,"L1",null);UUID foreignCase=entry.cases().getFirst().id();assertThrows(ResponseStatusException.class,()->arena.replay(other.token(),foreignCase));
            var agentIds=entry.cases().stream().map(c->cases.findById(c.id()).orElseThrow().agentId).toList();erasure.session(i.session().id());
            for(var agent:agentIds){assertFalse(agents.existsById(agent));assertFalse(ownership.contains(agent));}
            assertTrue(cases.findByEntryIdOrderByCreatedAt(entry.id()).isEmpty());
        }
    }
    @Test void withdrawalFencesACommittedRenderAndLaterWorkerCalls(){
        var i=prepared("L3",false);lockPost(i.token());var entry=arena.list(i.token()).getFirst();gameScript();
        var run=entry.cases().getFirst();var step=arena.advance(run.id(),0);UUID owner=UUID.randomUUID();arena.beginRender(step.id(),owner);
        sessions.withdraw(i.token());assertThrows(ResponseStatusException.class,()->arena.deliver(step.id(),new StudyArena.Delivery(owner,true,"OBSERVED",null,StudyArena.RENDERING)));
        assertThrows(ResponseStatusException.class,()->arena.advance(run.id(),0));assertTrue(arena.work().stream().noneMatch(w->w.entryId().equals(entry.id())));
    }
    @Test void withdrawalDuringProviderCallPreventsTheLateCommit() throws Exception {
        var i=prepared("L1",false);lockPost(i.token());var entry=arena.list(i.token()).getFirst();gameScript();
        var run=entry.cases().getFirst();completeStep(run);completeStep(arena.list(i.token()).getFirst().cases().getFirst());
        var next=arena.list(i.token()).getFirst().cases().getFirst();var entered=new CountDownLatch(1);var release=new CountDownLatch(1);
        doAnswer(call->{entered.countDown();assertTrue(release.await(10,TimeUnit.SECONDS));return CareGameTest.input("QUESTION","animal",false,"");}).when(gateway).infer(any());
        try(var pool=Executors.newSingleThreadExecutor()){
            var pending=pool.submit(()->arena.advance(next.id(),next.nextStep()));assertTrue(entered.await(10,TimeUnit.SECONDS));
            sessions.withdraw(i.token());release.countDown();assertThrows(ExecutionException.class,()->pending.get(10,TimeUnit.SECONDS));
        }finally{release.countDown();}
        var step=steps.findByCaseIdAndStepNumber(next.id(),next.nextStep()).orElseThrow();assertEquals(StudyArenaStep.Status.UNCERTAIN,step.status);assertNull(step.responseEventId);
    }
    @Test void interruptedCaptureCanBeRerunWithoutReplacingTheOriginalCase(){
        var i=prepared("L1",false);lockPost(i.token());var entry=arena.list(i.token()).getFirst();gameScript();
        var run=entry.cases().getFirst();var step=arena.advance(run.id(),0);var owner=UUID.randomUUID();arena.beginRender(step.id(),owner);
        arena.deliver(step.id(),new StudyArena.Delivery(owner,false,"LOST_CAPTURE",null,StudyArena.RENDERING));
        UUID request=UUID.randomUUID();var retry=arena.rerun(run.id(),request);assertEquals(retry,arena.rerun(run.id(),request));assertEquals(run.id(),retry.rerunOf());
        assertEquals(StudyArenaCase.Status.INTERRUPTED,cases.findById(run.id()).orElseThrow().status);assertEquals(5,arena.list(i.token()).getFirst().cases().size());
        assertNotEquals(cases.findById(run.id()).orElseThrow().agentId,cases.findById(retry.id()).orElseThrow().agentId);
    }
}
