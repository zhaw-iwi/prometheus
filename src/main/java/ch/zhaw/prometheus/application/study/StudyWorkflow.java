package ch.zhaw.prometheus.application.study;

import ch.zhaw.prometheus.model.Storage;
import ch.zhaw.prometheus.model.coordination.CoordinationMemory;
import ch.zhaw.prometheus.model.coordination.CoordinationSupport;

/** Participant-facing projection of committed robot state. The study assignment is not an input. */
public record StudyWorkflow(String stage,String status,String fact,boolean discussChange) {
    static StudyWorkflow read(String scenario,Storage storage,boolean sceneApplied,boolean pendingDelivery) {
        if (pendingDelivery) return new StudyWorkflow(null,"PENDING","Checking the saved result of a submission.",false);
        String phase=CoordinationMemory.stage(storage);
        return switch (phase) {
            case "CONVERSATION" -> new StudyWorkflow("Explore",phase,"Ask what the robot can do, or describe an activity.",false);
            case "COORDINATION" -> new StudyWorkflow("Develop",phase,"Clarify the open terms of your proposal.",false);
            case "PREPARATION" -> new StudyWorkflow("Agree",phase,"Still to demonstrate: "+CoordinationSupport.remainingPreparation(storage)+".",false);
            case "READY" -> new StudyWorkflow("Agree",phase,"Your proposal is ready for review.",false);
            case "EXECUTION","PAUSED" -> new StudyWorkflow("Try",phase,execution(scenario,storage,phase.equals("PAUSED")),true);
            case "REFLECTION" -> new StudyWorkflow("Reflect",phase,"Discuss how the activity ended and what you would change.",false);
            case "FINISHING" -> new StudyWorkflow(null,phase,"Waiting for the activity to finish.",false);
            default -> new StudyWorkflow(null,phase,"Check the saved result before continuing.",false);
        };
    }
    private static String execution(String scenario,Storage storage,boolean paused) {
        String prefix=paused?"Paused. ":"";
        var agreement=CoordinationMemory.agreement(storage,CoordinationMemory.AGREEMENT);
        if (agreement==null || agreement.activity()==null) return prefix+"Review the saved terms.";
        var game=ch.zhaw.prometheus.agentdefs.study.CareGame.state(storage);
        return prefix+(game==null?"Review the agreed rules.":ch.zhaw.prometheus.agentdefs.study.CareGame.remaining(game,ch.zhaw.prometheus.agentdefs.study.CareGame.terms(storage)));
    }
}
