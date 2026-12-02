package ch.zhaw.prometheus.agentdefs.core;

import java.time.Instant;
import ch.zhaw.prometheus.model.Storage;
import ch.zhaw.prometheus.model.coordination.CoordinationMemory;
import ch.zhaw.prometheus.model.event.EventHistory;
import ch.zhaw.prometheus.model.policy.ExternalSpeech;

/** Coordination-only natural commands; short assent still needs a recent completed invitation. */
public final class CoordinationAcceptance {
    static final long INVITATION_SECONDS = 120;
    private CoordinationAcceptance() {}
    public static boolean assent(String text) {
        if (text.contains("?") || text.stripLeading().matches("[\"'“‘].*")) return false;
        return CoreTaskVoice.assent(text) || CoreTaskVoice.normalize(text).matches("ready|bereit|ich bin bereit");
    }
    static String invitation(Storage storage, EventHistory events, ExternalSpeech owner, Instant now) {
        if (!storage.containsKey(CoreTaskVoice.INVITATION)) return null;
        try {
            var at = Instant.parse(storage.get(CoreTaskVoice.INVITATION).getAsString());
            if (at.isAfter(now) || !now.isBefore(at.plusSeconds(INVITATION_SECONDS))) return null;
            return CoreTaskVoice.prompt(storage, events, owner, CoordinationMemory.DRAFT);
        } catch (RuntimeException invalid) { return null; }
    }
    public static boolean explicit(String text) {
        if (text.contains("?") || text.stripLeading().matches("[\"'“‘].*")) return false;
        return CoreTaskVoice.normalize(text).matches("(yes |okay |ok )?(please )?"
                + "((lets|let) start( it| the task| the saved proposal)?( now)?|start( it| the task| the saved proposal)?( now)?|"
                + "run (it|the task|the saved proposal)|i accept( the (current|saved) proposal)?)"
                + "|(those (conditions|terms) (sound right|work for me) )?(let us|lets) (start|begin)( now)?"
                + "|i (accept|agree to) (this|the) (revised )?proposal start (it )?now"
                + "|(ja )?(bitte )?(jetzt )?(starten|starten wir|lass uns starten|los gehts)( jetzt)?");
    }
    static boolean incomplete(String text) {
        return CoreTaskVoice.normalize(text).matches("(yes |okay |ok )?(i accept|accept) the( current| saved)?");
    }
    static boolean uncertainStart(String text) {
        return text.contains("?") || text.stripLeading().matches("[\"'“‘].*")
                || CoreTaskVoice.normalize(text).matches(".*\\b(not|dont|never|tomorrow|later|after|until|if|when|nicht|morgen|später|wenn|sobald)\\b.*");
    }
    static boolean withholdsStart(String text) {
        return CoreTaskVoice.normalize(text).matches(".*\\b(dont|do not|never)(?: \\w+){0,3} (start|begin|activate|run|restart)\\b.*"
                + "|.*\\bnicht (starten|beginnen|anfangen)\\b.*");
    }
}
