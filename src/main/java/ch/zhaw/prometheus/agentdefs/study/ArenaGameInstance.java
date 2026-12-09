package ch.zhaw.prometheus.agentdefs.study;

import java.util.UUID;
import com.google.gson.*;
import ch.zhaw.prometheus.agentdefs.*;
import ch.zhaw.prometheus.model.coordination.*;
import ch.zhaw.prometheus.model.task.*;

/** Installs already accepted frozen terms into a fresh private executor, without inventing a new participant acceptance. */
public final class ArenaGameInstance {
    private ArenaGameInstance(){}
    public static AgentCreationResult create(StudyCoordinationAgent definition,AgentCreationContext creation,
            JsonObject agreement,long revision,String level,UUID caseId,int seed){
        var accepted=CoordinationAgreement.parse(agreement);var terms=CareGameContract.parse(accepted.activity());
        var agent=definition.createAgent();var storage=((TaskPolicy)agent.getCurrentState().ownPolicy()).storage();
        storage.put(StudyCoordinationUpdateAction.REQUIRED_ACTIVITY,new JsonPrimitive("CARE_GAME"));
        storage.put(StudyCoordinationUpdateAction.LEVEL,new JsonPrimitive(level));storage.put(StudyVision.ARENA_CASE,new JsonPrimitive(caseId.toString()));
        storage.put(CoordinationMemory.AGREEMENT,accepted.json());storage.put(CoordinationMemory.RUN,new JsonPrimitive(UUID.randomUUID().toString()));
        storage.put(TaskMemory.REVISION,new JsonPrimitive(Math.max(0,revision-1)));storage.put(CareGame.CARD_OFFSET,new JsonPrimitive(seed));
        CoordinationMemory.phase(storage,"RUNNING");storage.put(TaskMemory.REPLY,CareGame.activate(storage,CareGame.start(storage,terms,false)).toJsonObject());
        CoordinationMemory.revise(storage);
        return new AgentCreationResult(agent,agent.start(creation.runtime()));
    }
}
