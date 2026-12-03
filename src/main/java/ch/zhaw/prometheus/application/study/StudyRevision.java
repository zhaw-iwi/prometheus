package ch.zhaw.prometheus.application.study;

import static ch.zhaw.prometheus.model.coordination.CoordinationMemory.*;
import java.util.*;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.*;

/** Replay committed turns in order. A new acceptance must continue the original pending question. */
@com.fasterxml.jackson.annotation.JsonAutoDetect(fieldVisibility=com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.ANY)
final class StudyRevision {
    JsonNode initial;
    String initialRun="", pending="", revisedRun="", outcome="";
    boolean opportunity, requested, proposed, accepted, used, paused, resumed, sawHelper, returned, reviewWording;
    String previousRun="";
    int manualRequests;
    boolean neutralRequested;

    void observe(JsonNode turn) {
        var ops=new HashSet<String>();
        turn.path("journal").forEach(entry->ops.add(entry.path("operation").asText()));
        var agreement=turn.path(AGREEMENT);
        var terms=agreement.path("activity");
        String kind=terms.path("kind").asText();
        var task=turn.path(switch(kind) {
            case "GUESSING" -> GUESSING_STATE;
            case "SIGN_ANSWERS" -> SIGN_STATE;
            case "CONTEXT_CHECKIN" -> CONTEXT_STATE;
            default -> "";
        });
        String question=task.at("/pending/id").asText("");
        boolean first=(initial==null || initial.isNull()) && ops.contains("START") && !kind.isEmpty();
        if(first){initial=agreement.deepCopy();initialRun=turn.path(RUN).asText();}
        if(initial==null || initial.isNull()) return;
        boolean insideOriginal=initialRun.equals(previousRun) && !pending.isEmpty();
        boolean assignedWindow=switch(kind) {
            case "SIGN_ANSWERS" -> task.path("answers").size()==1;
            case "CONTEXT_CHECKIN" -> returned && "POSTPONED".equals(task.path("status").asText());
            case "GUESSING" -> true;
            default -> false;
        };
        if(!first && ops.contains("START") && insideOriginal && assignedWindow && pending.equals(question) && opportunity) {
            var match=match(initial,agreement);
            if (match.equals("MATCH")) { accepted=true; revisedRun=turn.path(RUN).asText(); }
            if (match.equals("SHORTER_SUPPORT")) {
                accepted=accepted || neutralRequested;
                reviewWording=true;
                revisedRun=turn.path(RUN).asText();
            }
        }
        if (insideOriginal && (ops.contains("REPLACE") || ops.contains("PROPOSE"))) {
            if ("CONTEXT_CHECKIN".equals(kind)) {
                neutralRequested=false;
                for(var event:turn.path("events"))
                    if("obs.user_utterance".equals(event.path("type").asText()) &&
                            event.path("payload").asText().toLowerCase(Locale.ROOT).matches("(?s).*\\bneutral\\b.*")) neutralRequested=true;
            }
            proposed=true;
            requested=true;
        } else if(!first && !ops.contains("START") && !ops.contains("GAME_ANSWER") && !ops.contains("CHECKIN_ANSWER")) {
            for(var event:turn.path("events")) {
                if("obs.user_utterance".equals(event.path("type").asText()) && (ops.isEmpty() || event.path("payload").asText().toLowerCase(Locale.ROOT)
                        .matches("(?s).*\\b(change|swap|switch|reverse|shorter|revise|replace|instead|limit|mapping|neutral)\\b.*"))) manualRequests++;
            }
        }
        if (!revisedRun.isEmpty() && revisedRun.equals(turn.path(RUN).asText()) &&
                (ops.contains("GAME_ANSWER") || ops.contains("SIGN_ANSWER") || ops.contains("CHECKIN_ANSWER") && "NO".equals(task.path("answer").asText()))) used=true;
        if ("GUESSING".equals(kind) && !question.isEmpty()) opportunity=true;
        if ("SIGN_ANSWERS".equals(kind) && !question.isEmpty() && task.path("answers").size()==1) {
            opportunity=true;
            if(ops.contains("SIGN_WAIT")) paused=true;
            if(paused && ops.contains("RESUME")) resumed=true;
        }
        if ("GUESSING".equals(kind)) {
            if(ops.contains("PAUSE")) paused=true;
            if(paused && ops.contains("RESUME")) resumed=true;
        }
        if ("CONTEXT_CHECKIN".equals(kind) && !question.isEmpty() && "POSTPONED".equals(task.path("status").asText())) {
            paused=true;
            int count=turn.path(STUDY_SCENE).path("humanCount").asInt(-1);
            if(count>=2) sawHelper=true;
            if(sawHelper && count==1) { returned=true; opportunity=true; }
        }
        if ("CONTEXT_CHECKIN".equals(kind) && paused && ops.contains("RESUME") && pending.equals(question) && !question.isEmpty()) resumed=true;
        pending=("REFLECTION".equals(turn.path("phase").asText()) || "CONVERSATION".equals(turn.path("phase").asText()))?"":question;
        previousRun=turn.path(RUN).asText();
        if(turn.hasNonNull(OUTCOME)) outcome=turn.path(OUTCOME).asText();
    }

    static String match(JsonNode first,JsonNode later) {
        if(!first.isObject() || !later.isObject()) return "";
        var a=((ObjectNode)first).deepCopy();var b=((ObjectNode)later).deepCopy();
        if(!(a.get("activity") instanceof ObjectNode old) || !(b.get("activity") instanceof ObjectNode changed))return "";
        boolean shorterSupport=false;
        switch(old.path("kind").asText()) {
            case "GUESSING" -> {
                int target=old.path("questionLimit").asInt()==3?5:3;
                if(changed.path("questionLimit").asInt()!=target || b.path("dialogueLimit").asInt()!=target+1)return "";
                old.remove("questionLimit");changed.remove("questionLimit");a.remove("dialogueLimit");b.remove("dialogueLimit");
            }
            case "SIGN_ANSWERS" -> {
                if(!old.path("yesSign").equals(changed.path("noSign")) || !old.path("noSign").equals(changed.path("yesSign")))return "";
                old.remove(List.of("yesSign","noSign"));changed.remove(List.of("yesSign","noSign"));
            }
            case "CONTEXT_CHECKIN" -> {
                String before=old.path("noReply").asText().strip(), after=changed.path("noReply").asText().strip();
                if(after.isBlank() || after.length()>=before.length())return "";
                // Length and retained terms are observable. A researcher judges the tone of free wording.
                shorterSupport=true;
                old.remove("noReply");changed.remove("noReply");
            }
            default -> {return "";}
        }
        if (!a.equals(b)) return "";
        return shorterSupport?"SHORTER_SUPPORT":"MATCH";
    }
    ObjectNode summary() {
        var result=JsonNodeFactory.instance.objectNode();
        result.put("opportunity",opportunity);result.put("request",requested?"RECOGNIZED":manualRequests>0?"MANUAL_REVIEW":"NONE_OBSERVED");
        result.put("manualRequestCandidates",manualRequests);result.put("revisedProposal",proposed);
        result.put("assignedAccepted",accepted);result.put("wordingNeedsReview",reviewWording);
        result.put("revisedTermsUsed",used);result.put("taskOutcome",outcome.isEmpty()?"NO_RECORDED_OUTCOME":outcome);
        result.put("paused",paused);result.put("resumed",resumed);result.put("helperReturned",returned);
        return result;
    }
}
