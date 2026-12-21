package ch.zhaw.prometheus.application.study;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import java.util.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.AfterEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;
import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.node.*;
import ch.zhaw.prometheus.spi.*;

/** Result authority uses real MySQL; seeded exchange records are invented captured scorer fixtures. */
@SpringBootTest(properties="prometheus.runtime.tick.enabled=false")
class StudyArenaResultsIntegrationTest {
    @Autowired ApplicationContext context;@Autowired StudyArenaResults results;@Autowired StudyArena arena;@Autowired StudyEvidence evidence;
    @Autowired StudyRecordRepository records;@Autowired StudyArenaCaseRepository cases;@Autowired StudySessions sessions;@Autowired StudyErasure erasure;
    @Autowired StudyArenaEntryRepository entries;@Autowired PlatformTransactionManager transactions;@Autowired ObjectMapper json;@Autowired OpenAIProperties properties;
    @MockitoBean LanguageModelGateway gateway;
    final List<UUID> ownedAttempts=new ArrayList<>();
    @AfterEach void cleanup(){ownedAttempts.forEach(erasure::session);}
    StudyArenaIntegrationTest helper(){var f=new StudyArenaIntegrationTest();f.sessions=sessions;f.turns=context.getBean(StudyTurns.class);f.procedure=context.getBean(StudyProcedure.class);f.arena=arena;f.gateway=gateway;return f;}
    record Prepared(StudySessions.Invitation invitation,StudyArena.EntryView entry){}
    Prepared captured(String level,boolean ambiguous) throws Exception {
        var f=helper();var i=f.prepared(level,false);ownedAttempts.add(i.session().id());f.lockPost(i.token());var entry=arena.enter(i.token(),UUID.randomUUID());
        if(!level.equals("L3")){f.gameScript();for(int n=0;n<80;n++){var current=arena.list(i.token()).getFirst();if(current.status().equals("COMPLETE"))break;f.completeStep(current.cases().stream().filter(c->c.status()!=StudyArenaCase.Status.COMPLETE).findFirst().orElseThrow());}return new Prepared(i,entry);}
        var fixture=json.readTree(Files.readString(Path.of("tests/hri/fixtures/v2-arena-records.json"),StandardCharsets.UTF_8)).path("records");var mapping=new HashMap<String,String>();
        for(var r:fixture)if(r.path("kind").asText().equals("ARENA_CASE")){var c=r.at("/data/case");var target=entry.cases().stream().filter(run->run.encounter().equals(c.path("encounter").asText())&&run.caseName().equals(c.path("caseName").asText())).findFirst().orElseThrow();mapping.put(c.path("id").asText(),target.id().toString());}
        var seeded=new ArrayList<StudyRecord>();boolean altered=false;
        for(var r:fixture){String kind=r.path("kind").asText();if(Set.of("ARENA_ENTRY","ARENA_CASE").contains(kind))continue;
            var data=(ObjectNode)r.path("data").deepCopy();if(data.has("entryId"))data.put("entryId",entry.id().toString());
            String encoded=data.toString();for(var m:mapping.entrySet())encoded=encoded.replace(m.getKey(),m.getValue());data=(ObjectNode)json.readTree(encoded);
            if(ambiguous&&!altered&&kind.equals("ARENA_STEP"))for(var event:data.path("events"))if(event.path("type").asText().equals("resp.behaviour_plan")){
                var plan=(ObjectNode)json.readTree(event.path("payload").asText());if(plan.path("speech").asText().startsWith("Clue:")){plan.put("speech","Clue: A useful everyday thing.");((ObjectNode)event).put("payload",plan.toString());altered=true;break;}}
            seeded.add(new StudyRecord(i.session().id(),"captured-fixture:"+UUID.randomUUID(),kind,data.toString()));
        }
        new TransactionTemplate(transactions).executeWithoutResult(status->{records.saveAllAndFlush(seeded);for(var c:entry.cases()){var row=cases.findById(c.id()).orElseThrow();row.status=StudyArenaCase.Status.COMPLETE;row.finishedAt=StudyTurn.now();cases.save(row);}});
        return new Prepared(i,entry);
    }
    @Test void tiesOptOutLevelAndModelSettingsStaySeparatedAndErasureRemovesRanking() throws Exception {
        var a=captured("L3",false);
        assertEquals(a.entry.id(),arena.compareSynthetic(a.invitation.session().id()).id());
        assertEquals(1,results.results(a.invitation.token()).size());
        var b=captured("L3",false);var otherLevel=captured("L2",false);
        var original=new EnumMap<InferencePurpose,OpenAIProperties.InferenceRoute>(InferencePurpose.class);original.putAll(properties.getRoutes());Prepared otherModel;
        try{var changed=new EnumMap<InferencePurpose,OpenAIProperties.InferenceRoute>(original);var route=new OpenAIProperties.InferenceRoute();route.setModel("fixture-other-model");changed.put(InferencePurpose.EXTRACTION,route);properties.setRoutes(changed);otherModel=captured("L3",false);}finally{properties.setRoutes(original);}
        for(var p:List.of(a,b,otherLevel,otherModel))results.ranking(p.invitation.token(),p.entry.id(),new StudyArenaResults.Ranking(UUID.randomUUID(),true));
        var board=results.board(a.invitation.token(),a.entry.id(),"AS_AGREED");assertEquals(2,board.path("rows").size());for(var row:board.path("rows")){assertEquals(1,row.path("rank").asInt());assertFalse(row.toString().contains("evidenceIds"));assertEquals(3,row.path("encounters").size());}
        results.ranking(b.invitation.token(),b.entry.id(),new StudyArenaResults.Ranking(UUID.randomUUID(),false));assertEquals(1,results.board(a.invitation.token(),a.entry.id(),"AS_AGREED").path("rows").size());
        sessions.withdraw(a.invitation.token());assertEquals(0,results.board(b.invitation.token(),b.entry.id(),"AS_AGREED").path("rows").size());
        erasure.session(a.invitation.session().id());assertFalse(entries.existsById(a.entry.id()));
    }
    @Test void pendingReviewKeepsItsHistoryAndCannotPublishUntilResolved() throws Exception {
        var p=captured("L3",true);String token=p.invitation.token();var score=results.results(token).get(0);assertEquals("PROVISIONAL",score.path("status").asText());
        assertThrows(ResponseStatusException.class,()->results.ranking(token,p.entry.id(),new StudyArenaResults.Ranking(UUID.randomUUID(),true)));
        JsonNode criterion=null;for(var c:score.at("/encounters/0/criteria"))if(c.path("id").asText().equals("clue"))criterion=c;assertNotNull(criterion);
        var refs=new ArrayList<UUID>();criterion.path("evidenceIds").forEach(id->refs.add(UUID.fromString(id.asText())));
        var review=new StudyArenaResults.Review(UUID.randomUUID(),"AS_AGREED.clue",criterion.path("basisHash").asText(),"FAIL","Too generic to distinguish the item.",refs);
        var first=results.review(p.entry.id(),review);assertEquals(first,results.review(p.entry.id(),review));assertEquals("COMPLETE",first.get(0).path("status").asText());
        results.review(p.entry.id(),new StudyArenaResults.Review(UUID.randomUUID(),review.criterionId(),review.basisHash(),"PASS","Second reviewer resolved the contextual interpretation using the same captured exchange.",refs));
        assertEquals(2,records.findByAttemptIdAndKindOrderByRecordedAt(p.invitation.session().id(),"ARENA_REVIEW").size());
        results.ranking(token,p.entry.id(),new StudyArenaResults.Ranking(UUID.randomUUID(),true));assertEquals(1,results.board(token,p.entry.id(),"AS_AGREED").path("rows").size());
    }
    @Test void oneExploratoryEntryKeepsPrimaryAndPostLockedAndAddsNoQuestionnaire() throws Exception {
        var p=captured("L3",false);String token=p.invitation.token();var original=evidence.export(p.invitation.session().id());var firstScore=results.results(token).get(0).deepCopy();
        assertThrows(ResponseStatusException.class,()->arena.explore(token));results.exposed(token,new StudyArenaResults.Exposure(UUID.randomUUID(),p.entry.id(),"RESULTS"));arena.explore(token);
        var f=helper();var changed=CareGameTest.contract(5);changed.getAsJsonObject("activity").addProperty("clueSign","OPEN_PALM");changed.getAsJsonObject("activity").addProperty("acknowledgement","POLITE");
        doReturn(CareGameTest.update("REPLACE",changed)).when(gateway).infer(any());f.say(token,"Change to five turns and open palm with a polite movement.");assertFalse(f.procedure.view(token).predictionRequired());
        assertThrows(ResponseStatusException.class,()->f.procedure.predict(token,Map.of("revision",f.procedure.view(token).revision(),"prediction","SKIP")));
        doReturn(CareGameTest.update("START",null)).when(gateway).infer(any());f.say(token,"I accept these revised rules.");sessions.finish(token,"ACTIVITY_ENDED");
        var second=arena.enter(token,UUID.randomUUID());assertEquals(2,second.ordinal());assertEquals(p.entry.id(),second.predecessorId());assertNotEquals(p.entry.acceptanceId(),second.acceptanceId());
        assertEquals(p.entry.primaryFreezeId(),second.primaryFreezeId());assertEquals(p.entry.postLockId(),second.postLockId());assertEquals(5,second.specification().at("/activity/limit").asInt());
        var after=evidence.export(p.invitation.session().id());assertEquals(original.path("answers"),after.path("answers"));assertEquals(original.path("forms"),after.path("forms"));
        assertEquals(original.at("/assessment/research/primary"),after.at("/assessment/research/primary"));assertEquals(firstScore,results.results(token).get(0));
        assertThrows(ResponseStatusException.class,()->arena.enter(token,UUID.randomUUID()));assertThrows(ResponseStatusException.class,()->arena.explore(token));
        assertEquals(0,results.board(token,second.id(),"AS_AGREED").path("rows").size());
    }
}
