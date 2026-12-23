package ch.zhaw.prometheus.application.study;

import java.util.*;
import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.node.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import static ch.zhaw.prometheus.application.study.StudySessions.failure;

/** Scoped scorecards and opt-in publication; all review/publication changes retain append-only history. */
@Service
public class StudyArenaResults {
    public record Review(UUID requestId,String criterionId,String basisHash,String decision,String rationale,List<UUID> evidenceIds){}
    public record Ranking(UUID requestId,boolean optIn){}
    public record Exposure(UUID requestId,UUID entryId,String surface){}
    private final StudySessions sessions;private final StudyAttemptRepository attempts;private final StudyArenaEntryRepository entries;
    private final StudyRecordRepository records;private final StudyRecorder recorder;private final ObjectMapper json;
    public StudyArenaResults(StudySessions sessions,StudyAttemptRepository attempts,StudyArenaEntryRepository entries,StudyRecordRepository records,StudyRecorder recorder,ObjectMapper json){
        this.sessions=sessions;this.attempts=attempts;this.entries=entries;this.records=records;this.recorder=recorder;this.json=json;
    }
    List<JsonNode> evidence(UUID attempt){return records.findByAttemptIdOrderByAppendOrder(attempt).stream().map(r->{var node=json.createObjectNode();node.put("id",r.id.toString());node.put("kind",r.kind);node.put("serverRecordedAt",r.recordedAt.toString());node.set("data",recorder.parse(r.payload));return (JsonNode)node;}).toList();}
    @Transactional public ArrayNode results(String token){var attempt=sessions.require(token,true);StudyArenaAccess.requireLocked(attempt);return calculate(attempt.id,true);}
    void recordResults(UUID attempt){calculate(attempt,true);}
    private ArrayNode calculate(UUID attempt,boolean persist){
        var source=evidence(attempt);var results=ArenaScoring.replay(source);
        for(var result:results){String id=result.path("entryId").asText();var score=(ObjectNode)result;
            if(persist){String hash=StudyResearchContract.hash(score);appendSame(attempt,"arena-score:"+hash,"ARENA_SCORE",score.deepCopy());}
            score.put("rankingOptIn",ranking(source,id));score.put("pseudonym",pseudonym(id));
        }return results;
    }
    @Transactional public JsonNode review(UUID entryId,Review request){
        var entry=entries.findById(entryId).orElseThrow(()->failure(HttpStatus.NOT_FOUND,"Unknown entry"));
        var attempt=attempts.lockById(entry.attemptId).orElseThrow();StudyArenaAccess.requireLocked(attempt);
        if(request==null||request.requestId()==null||request.criterionId()==null||request.basisHash()==null||!Set.of("PASS","FAIL").contains(Objects.toString(request.decision(),""))
            ||request.rationale()==null||request.rationale().isBlank()||request.rationale().length()>2000||request.evidenceIds()==null||request.evidenceIds().isEmpty())throw failure(HttpStatus.BAD_REQUEST,"Supply a decision, rationale and captured evidence");
        var data=json.valueToTree(request);((ObjectNode)data).put("entryId",entryId.toString());String key="arena-review:"+request.requestId();
        var prior=records.findByAttemptIdAndRecordKey(attempt.id,key);if(prior.isPresent()){var original=(ObjectNode)recorder.parse(prior.get().payload);original.remove("historyOrdinal");if(!original.equals(data))throw failure(HttpStatus.CONFLICT,"Review identity reused");return calculate(attempt.id,true);}
        JsonNode criterion=null;for(var score:ArenaScoring.replay(evidence(attempt.id),false))if(score.path("entryId").asText().equals(entryId.toString()))for(var encounter:score.path("encounters"))for(var c:encounter.path("criteria"))
            if((encounter.path("id").asText()+"."+c.path("id").asText()).equals(request.criterionId()))criterion=c;
        if(criterion==null||!criterion.path("reviewable").asBoolean()||!criterion.path("status").asText().equals("PENDING_REVIEW")||!criterion.path("basisHash").asText().equals(request.basisHash()))throw failure(HttpStatus.CONFLICT,"Only the current reviewable judgment may be resolved");
        var allowed=new HashSet<String>();criterion.path("evidenceIds").forEach(id->allowed.add(id.asText()));
        if(request.evidenceIds().stream().anyMatch(id->!allowed.contains(id.toString())))throw failure(HttpStatus.BAD_REQUEST,"Use evidence linked to this criterion");
        ((ObjectNode)data).put("historyOrdinal",records.countByAttemptIdAndKind(attempt.id,"ARENA_REVIEW")+1);
        recorder.append(attempt.id,key,"ARENA_REVIEW",data);return calculate(attempt.id,true);
    }
    @Transactional public ArrayNode ranking(String token,UUID entryId,Ranking request){
        var attempt=sessions.require(token,true);StudyArenaAccess.requireLocked(attempt);owned(attempt,entryId);
        if(request==null||request.requestId()==null)throw failure(HttpStatus.BAD_REQUEST,"Publication identity required");
        JsonNode score=find(calculate(attempt.id,true),entryId);if(request.optIn()&&!score.path("status").asText().equals("COMPLETE"))throw failure(HttpStatus.CONFLICT,"Only a complete resolved scorecard can join the rankings");
        var data=json.valueToTree(request);((ObjectNode)data).put("entryId",entryId.toString());String key="arena-ranking:"+request.requestId();
        var prior=records.findByAttemptIdAndRecordKey(attempt.id,key);((ObjectNode)data).put("historyOrdinal",prior.isPresent()?recorder.parse(prior.get().payload).path("historyOrdinal").asLong():records.countByAttemptIdAndKind(attempt.id,"ARENA_RANKING")+1);
        appendSame(attempt.id,key,"ARENA_RANKING",data);return calculate(attempt.id,false);
    }
    @Transactional public void exposed(String token,Exposure request){
        var attempt=sessions.require(token,true);StudyArenaAccess.requireLocked(attempt);
        if(request==null||request.requestId()==null||!Set.of("RESULTS","REPLAY","BOARD").contains(Objects.toString(request.surface(),"")))throw failure(HttpStatus.BAD_REQUEST,"Invalid feedback exposure");
        owned(attempt,request.entryId());appendSame(attempt.id,"arena-exposure:"+request.requestId(),"ARENA_FEEDBACK",json.valueToTree(request));
    }
    @Transactional(readOnly=true) public ObjectNode board(String token,UUID entryId,String encounter){
        var attempt=sessions.require(token,false);StudyArenaAccess.requireLocked(attempt);var selected=owned(attempt,entryId);
        if(!ArenaScoring.ENCOUNTERS.contains(encounter))throw failure(HttpStatus.BAD_REQUEST,"Choose an encounter");
        var rows=new ArrayList<ObjectNode>();
        for(var candidate:entries.findAll()){
            if(!candidate.level.equals(selected.level)||candidate.ordinal!=selected.ordinal||!candidate.challengePack.equals(selected.challengePack)||!candidate.rubricVersion.equals(selected.rubricVersion)||!candidate.settingsHash.equals(selected.settingsHash))continue;
            var person=attempts.findById(candidate.attemptId).orElseThrow();if(person.stage!=StudyAttempt.Stage.COMPLETE||person.mode!=attempt.mode||!Objects.equals(person.cohortId,attempt.cohortId))continue;
            var data=evidence(person.id);if(!ranking(data,candidate.id.toString()))continue;var score=find(ArenaScoring.replay(data),candidate.id);if(!score.path("status").asText().equals("COMPLETE"))continue;
            var row=json.createObjectNode();row.put("pseudonym",pseudonym(candidate.id.toString()));row.set("encounters",score.path("encounters").deepCopy());
            // A board publishes points only, never transcripts, private evidence identifiers or specifications.
            for(var card:row.path("encounters")){var c=(ObjectNode)card;c.remove(List.of("criteria","caseIds"));}
            for(var card:score.path("encounters"))if(card.path("id").asText().equals(encounter))row.put("earned",card.path("earned").asInt());rows.add(row);
        }
        rows.sort(Comparator.comparingInt((ObjectNode row)->row.path("earned").asInt()).reversed().thenComparing(row->row.path("pseudonym").asText()));
        int rank=0,last=-1;for(int n=0;n<rows.size();n++){var row=rows.get(n);int points=row.path("earned").asInt();if(points!=last)rank=n+1;row.put("rank",rank);last=points;}
        var result=json.createObjectNode();result.put("level",selected.level);result.put("encounter",encounter);result.put("entryKind",selected.ordinal==1?"FIRST":"EXPLORATORY");result.put("settingsHash",selected.settingsHash);result.set("rows",json.valueToTree(rows));return result;
    }
    private StudyArenaEntry owned(StudyAttempt attempt,UUID id){var entry=entries.findById(id).orElseThrow(()->failure(HttpStatus.NOT_FOUND,"Unknown entry"));if(entry.ordinal==0||!entry.attemptId.equals(attempt.id))throw failure(HttpStatus.NOT_FOUND,"Unknown entry");return entry;}
    private void appendSame(UUID attempt,String key,String kind,JsonNode data){var prior=records.findByAttemptIdAndRecordKey(attempt,key);if(prior.isPresent()&&!recorder.parse(prior.get().payload).equals(data))throw failure(HttpStatus.CONFLICT,"Evidence identity reused");if(prior.isEmpty())recorder.append(attempt,key,kind,data);}
    static JsonNode find(ArrayNode scores,UUID id){for(var score:scores)if(score.path("entryId").asText().equals(id.toString()))return score;throw failure(HttpStatus.NOT_FOUND,"Unknown scorecard");}
    private static boolean ranking(List<JsonNode> records,String entry){boolean selected=false;long ordinal=-1;for(var r:records)if(r.path("kind").asText().equals("ARENA_RANKING")&&r.at("/data/entryId").asText().equals(entry)&&r.at("/data/historyOrdinal").asLong()>ordinal){ordinal=r.at("/data/historyOrdinal").asLong();selected=r.at("/data/optIn").asBoolean();}return selected;}
    private static String pseudonym(String id){return "Player "+id.substring(0,8);}
}
