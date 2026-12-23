package ch.zhaw.prometheus.application.study;

import java.util.*;
import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.node.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import static ch.zhaw.prometheus.application.study.StudySessions.failure;

/** Scoped scorecards and opt-in publication; all review changes retain append-only history. */
@Service
public class StudyArenaResults {
    public record Review(UUID requestId,String criterionId,String basisHash,String decision,String rationale,String reviewer,List<UUID> evidenceIds){}
    public record Exposure(UUID requestId,UUID entryId,String surface){}
    private final StudySessions sessions;private final StudyAttemptRepository attempts;private final StudyArenaEntryRepository entries;
    private final StudyRecordRepository records;private final StudyRecorder recorder;private final ObjectMapper json;
    public StudyArenaResults(StudySessions sessions,StudyAttemptRepository attempts,StudyArenaEntryRepository entries,StudyRecordRepository records,StudyRecorder recorder,ObjectMapper json){
        this.sessions=sessions;this.attempts=attempts;this.entries=entries;this.records=records;this.recorder=recorder;this.json=json;
    }
    List<JsonNode> evidence(UUID attempt){return records.findByAttemptIdOrderByAppendOrder(attempt).stream().map(r->{var node=json.createObjectNode();node.put("id",r.id.toString());node.put("kind",r.kind);node.put("serverRecordedAt",r.recordedAt.toString());node.set("data",recorder.parse(r.payload));return (JsonNode)node;}).toList();}
    @Transactional public ArrayNode results(String token){
        var attempt=sessions.require(token,true);StudyArenaAccess.requireLocked(attempt);
        var scores=calculate(attempt.id,false);
        for(var score:scores)for(var round:score.path("encounters"))for(var c:round.path("criteria")){
            if(c.path("reviewed").asBoolean())((ObjectNode)c).put("reason","The study team reviewed this exchange.");
        }
        return scores;
    }
    void recordResults(UUID attempt){calculate(attempt,true);}
    private ArrayNode calculate(UUID attempt,boolean persist){
        var source=evidence(attempt);var results=ArenaScoring.replay(source);
        for(var result:results){var score=(ObjectNode)result;
            if(persist){String hash=StudyResearchContract.hash(score);appendSame(attempt,"arena-score:"+hash,"ARENA_SCORE",score.deepCopy());}
        }return results;
    }
    @Transactional public JsonNode review(UUID entryId,Review request){
        var entry=entries.findById(entryId).orElseThrow(()->failure(HttpStatus.NOT_FOUND,"Unknown entry"));
        var attempt=attempts.lockById(entry.attemptId).orElseThrow();StudyArenaAccess.requireLocked(attempt);
        if(request==null||request.requestId()==null||request.criterionId()==null||request.basisHash()==null||!Set.of("PASS","FAIL").contains(Objects.toString(request.decision(),""))
            ||request.reviewer()==null||!request.reviewer().matches("[A-Za-z0-9_-]{2,32}")
            ||request.rationale()==null||request.rationale().isBlank()||request.rationale().length()>2000||request.evidenceIds()==null||request.evidenceIds().isEmpty())throw failure(HttpStatus.BAD_REQUEST,"Supply a decision, rationale and captured evidence");
        var data=json.valueToTree(request);((ObjectNode)data).put("entryId",entryId.toString());String key="arena-review:"+request.requestId();
        var prior=records.findByAttemptIdAndRecordKey(attempt.id,key);if(prior.isPresent()){var original=(ObjectNode)recorder.parse(prior.get().payload);original.remove("historyOrdinal");if(!original.equals(data))throw failure(HttpStatus.CONFLICT,"Review identity reused");return calculate(attempt.id,false);}
        JsonNode criterion=null;for(var score:ArenaScoring.replay(evidence(attempt.id),false))if(score.path("entryId").asText().equals(entryId.toString()))for(var encounter:score.path("encounters"))for(var c:encounter.path("criteria"))
            if((encounter.path("id").asText()+"."+c.path("id").asText()).equals(request.criterionId()))criterion=c;
        if(criterion==null||!criterion.path("reviewable").asBoolean()||!criterion.path("status").asText().equals("PENDING_REVIEW")||!criterion.path("basisHash").asText().equals(request.basisHash()))throw failure(HttpStatus.CONFLICT,"Only the current reviewable judgment may be resolved");
        var allowed=new HashSet<String>();criterion.path("evidenceIds").forEach(id->allowed.add(id.asText()));
        if(request.evidenceIds().stream().anyMatch(id->!allowed.contains(id.toString())))throw failure(HttpStatus.BAD_REQUEST,"Use evidence linked to this criterion");
        ((ObjectNode)data).put("historyOrdinal",records.countByAttemptIdAndKind(attempt.id,"ARENA_REVIEW")+1);
        recorder.append(attempt.id,key,"ARENA_REVIEW",data);return calculate(attempt.id,true);
    }
    @Transactional public void exposed(String token,Exposure request){
        var attempt=sessions.require(token,true);StudyArenaAccess.requireLocked(attempt);
        if(request==null||request.requestId()==null||!Set.of("RESULTS","REPLAY").contains(Objects.toString(request.surface(),"")))throw failure(HttpStatus.BAD_REQUEST,"Invalid feedback exposure");
        owned(attempt,request.entryId());appendSame(attempt.id,"arena-exposure:"+request.requestId(),"ARENA_FEEDBACK",json.valueToTree(request));
    }
    private StudyArenaEntry owned(StudyAttempt attempt,UUID id){var entry=entries.findById(id).orElseThrow(()->failure(HttpStatus.NOT_FOUND,"Unknown entry"));if(entry.ordinal==0||!entry.attemptId.equals(attempt.id))throw failure(HttpStatus.NOT_FOUND,"Unknown entry");return entry;}
    private void appendSame(UUID attempt,String key,String kind,JsonNode data){var prior=records.findByAttemptIdAndRecordKey(attempt,key);if(prior.isPresent()&&!recorder.parse(prior.get().payload).equals(data))throw failure(HttpStatus.CONFLICT,"Evidence identity reused");if(prior.isEmpty())recorder.append(attempt,key,kind,data);}
}
