package ch.zhaw.prometheus.agentdefs.study;

import java.time.Instant;
import java.util.*;
import com.google.gson.*;
import ch.zhaw.prometheus.model.Storage;
import ch.zhaw.prometheus.model.behaviour.BehaviourPlan;
import ch.zhaw.prometheus.model.coordination.CoordinationMemory;
import ch.zhaw.prometheus.model.event.*;
import ch.zhaw.prometheus.model.task.TaskMemory;

/** A released camera edge authorizes at most one contribution under its captured context. */
public final class StudySigns {
    public static final String EVENT="obs.study.sign", KEY="study.clueSign";
    public static final Set<String> SIGNS=Set.of("THUMBS_UP","THUMBS_DOWN","OPEN_PALM");
    private StudySigns() {}
    public static JsonObject scope(Storage storage) {
        var game=CareGame.state(storage);boolean playing=CareGame.unfinished(game);
        if(playing && (!TaskMemory.active(storage) || storage.containsKey(CoordinationMemory.DRAFT)))return null;
        if(playing && ("L1".equals(TaskMemory.text(storage,StudyCoordinationUpdateAction.LEVEL,"L1"))
                || CareGame.terms(storage).clueSign()==null || game.get("declinedClues").getAsBoolean()
                || game.has("typedOnly")&&game.get("typedOnly").getAsBoolean()))return null;
        var scope=new JsonObject();scope.addProperty("mode",playing?"CLUE":"DEMONSTRATE");
        scope.addProperty("revision",playing?game.get("agreementRevision").getAsString():TaskMemory.text(storage,TaskMemory.REVISION,"0"));
        scope.add("round",playing?game.get("roundId").deepCopy():JsonNull.INSTANCE);
        String context=scope.toString();scope.addProperty("context",context);
        var gate=gate(storage);
        scope.add("captureId",context.equals(text(gate,"context"))&&gate.has("captureId")?gate.get("captureId").deepCopy():JsonNull.INSTANCE);
        return scope;
    }
    private static String text(JsonObject value,String key){return value.has(key)&&!value.get(key).isJsonNull()?value.get(key).getAsString():"";}
    private static JsonObject gate(Storage storage){return storage.containsKey(KEY)?storage.get(KEY).getAsJsonObject().deepCopy():new JsonObject();}
    public static void release(Storage storage,JsonObject observation){
        var scope=scope(storage);if(scope==null || !text(scope,"context").equals(text(observation,"signContext")))return;
        if(!observation.has("handPresent") || observation.get("handPresent").isJsonNull() || observation.get("handPresent").getAsBoolean()
                || !observation.has("neutralFrames") || observation.get("neutralFrames").isJsonNull() || observation.get("neutralFrames").getAsInt()<2)return;
        var game=CareGame.state(storage);
        if("CLUE".equals(text(scope,"mode")) && !ObservationEvidence.observed(observation).isAfter(Instant.parse(text(game,"acceptedAt"))))return;
        var gate=gate(storage);
        if(!text(gate,"context").equals(text(scope,"context"))){gate.remove("captureId");gate.add("context",scope.get("context"));}
        if(!gate.has("captureId")){
            gate.addProperty("captureId",UUID.randomUUID().toString());gate.add("releasedAt",observation.get("ts").deepCopy());
            storage.put(KEY,gate);
        }
    }
    public static String rejection(Storage storage,JsonObject payload,Instant now){
        try{
            boolean arena=arenaSource(storage,payload);
            if(!(storage.containsKey(StudyVision.ARENA_CASE)?arena:StudyVision.camera(payload)) || payload.get("confidence").getAsDouble()<.65
                    || payload.get("stabilityFrames").getAsInt()<3)return "wrong_source";
            if(!ObservationEvidence.fresh(ObservationEvidence.observed(payload),now,15,2))return "stale_sign";
            var scope=scope(storage);if(scope==null || scope.get("captureId").isJsonNull())return "release_required";
            for(String field:List.of("mode","revision","round","captureId"))
                if(!Objects.equals(scope.get(field),payload.get(field)))return "wrong_"+field;
            UUID.fromString(payload.get("observationId").getAsString());
            var gate=gate(storage);
            if(gate.has("consumed")){
                var seen=gate.getAsJsonArray("consumed");if(seen.size()>=256)return "sign_limit";
                for(var id:seen)if(id.equals(payload.get("observationId")))return "duplicate_sign";
            }
            if(!SIGNS.contains(payload.get("sign").getAsString()))return "unknown_sign";
            if(!ObservationEvidence.observed(payload).isAfter(Instant.parse(text(gate(storage),"releasedAt"))))return "before_release";
            return null;
        }catch(RuntimeException invalid){return "invalid_sign";}
    }
    public static void observe(Storage storage,Event event,Instant now){
        if(!EVENT.equals(event.getType()))return;
        var payload=JsonParser.parseString(event.getPayload()).getAsJsonObject();
        if(!(storage.containsKey(StudyVision.ARENA_CASE)?"arena-resident".equals(event.getActor())&&arenaSource(storage,payload):"study-camera".equals(event.getActor())))return;
        String rejected=rejection(storage,payload,now);
        if(rejected!=null){storage.put(TaskMemory.REPLY,BehaviourPlan.speechOnly("That camera sign was not applied. Lower your hand, then try again or type your request.").toJsonObject());return;}
        var gate=gate(storage);gate.remove("captureId");gate.add("lastObservation",payload.deepCopy());
        if(!gate.has("consumed"))gate.add("consumed",new JsonArray());gate.getAsJsonArray("consumed").add(payload.get("observationId"));storage.put(KEY,gate);
        String sign=payload.get("sign").getAsString();BehaviourPlan reply;
        if("DEMONSTRATE".equals(payload.get("mode").getAsString())){
            reply=BehaviourPlan.speechOnly("The browser recognised "+sign.toLowerCase(Locale.ROOT).replace('_',' ')+". This was a demonstration; no game turn or clue was used. We can agree whether to use this sign for a clue.");
            CoordinationMemory.record(storage,"SIGN_DEMONSTRATION",CoordinationMemory.stage(storage),event,now);
        }else if(!sign.equals(CareGame.terms(storage).clueSign())){
            reply=BehaviourPlan.speechOnly("That is not our agreed clue sign. Lower your hand and try the agreed sign, or request a clue by typing. No turn or clue was used.");
            CoordinationMemory.record(storage,"SIGN_UNMAPPED","EXECUTION",event,now);
        }else{
            int before=CareGame.state(storage).get("cluesUsed").getAsInt();
            reply=CareGame.respond(storage,new CareGameInput("CLUE","",false,""),event);
            if(CareGame.state(storage).get("cluesUsed").getAsInt()>before && CareGame.terms(storage).acknowledgement()!=null)
                movement(reply,CareGame.terms(storage).acknowledgement());
            CoordinationMemory.record(storage,"SIGN_CLUE","EXECUTION",event,now);
        }
        storage.put(TaskMemory.REPLY,reply.toJsonObject());
    }
    private static boolean arenaSource(Storage storage,JsonObject payload){
        return storage.containsKey(StudyVision.ARENA_CASE)&&payload.has("simulation")&&payload.get("simulation").getAsBoolean()
                && "study.arena.resident".equals(text(payload,"source"))
                && TaskMemory.text(storage,StudyVision.ARENA_CASE,"").equals(text(payload,"arenaCase"));
    }
    public static BehaviourPlan movement(BehaviourPlan plan,String gesture){
        if(!Set.of("ACKNOWLEDGE","POLITE").contains(gesture))throw new IllegalArgumentException("Unsupported movement");
        var nv=new JsonObject();nv.addProperty("gesture",gesture);var motion=new JsonObject();motion.addProperty("energy",.55);motion.addProperty("stillness",.6);nv.add("motion",motion);
        plan.setNonVerbal(nv);return plan;
    }
}
