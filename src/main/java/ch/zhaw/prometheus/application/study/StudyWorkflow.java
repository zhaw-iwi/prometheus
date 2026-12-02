package ch.zhaw.prometheus.application.study;

import ch.zhaw.prometheus.agentdefs.study.StudyContext;
import ch.zhaw.prometheus.agentdefs.study.StudyGuessing;
import ch.zhaw.prometheus.agentdefs.study.StudySigns;
import ch.zhaw.prometheus.model.Storage;
import ch.zhaw.prometheus.model.coordination.CoordinationMemory;
import ch.zhaw.prometheus.model.coordination.CoordinationSupport;
import java.util.Locale;

/** Participant-facing projection of committed robot state. The study assignment is not an input. */
public record StudyWorkflow(String stage,String status,String fact,boolean discussChange) {
    static StudyWorkflow read(String scenario,Storage storage,boolean sceneApplied,boolean pendingDelivery) {
        if (scenario.equals("context") && (!sceneApplied || StudyContext.count(storage)!=1))
            return new StudyWorkflow(null,"PRIVATE","Wait for a current one-person view.",false);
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
        var terms=agreement.activity();
        if ("signs".equals(scenario) && StudySigns.state(storage)!=null) {
            var signs=StudySigns.state(storage);
            String yes=terms.get("yesSign").getAsString().toLowerCase(Locale.ROOT).replace('_','-');
            return prefix+"Question "+signs.get("questions").getAsInt()+" of "+terms.getAsJsonArray("questions").size()+". "+yes+" means yes.";
        }
        if ("guess".equals(scenario) && StudyGuessing.state(storage)!=null)
            return prefix+"Questions used: "+StudyGuessing.state(storage).get("questions").getAsInt()+" of "+terms.get("questionLimit").getAsInt()+".";
        var checkin=StudyContext.state(storage);
        if (checkin!=null && checkin.has("pending")) return prefix+"The same check-in question is open.";
        return prefix+"Waiting for the agreed starting conditions.";
    }
}
