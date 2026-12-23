package ch.zhaw.prometheus.application.study;

import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.HexFormat;
import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.node.ObjectNode;

/** Versioned evidence rules shipped with every assigned task, before any participant interaction. */
public final class StudyResearchContract {
    public static final String VERSION="care-preparation-evidence-v2", EXECUTOR="care-game-v1";
    private StudyResearchContract(){}
    public static ObjectNode capabilities(ObjectMapper json){
        var value=json.createObjectNode();value.put("dialogueChannel","TEXT");value.put("executorVersion",EXECUTOR);
        value.put("fidelityRule",StudyFidelity.VERSION);value.put("rendererVersion","valerian-movement-v1");value.put("evidenceRule",VERSION);
        value.putArray("mandatory").add("robot_secret").add("truthful_curated_answers").add("total_budget")
                .add("correct_final_guess_precedes_exhaustion").add("stop").add("pause_preserves_round")
                .add("repair_without_spending").add("typing_preserves_round").add("held_sign_single_clue");
        var negotiable=value.putObject("negotiable");negotiable.put("limit","3..10");negotiable.put("clues","optional; at most 3");
        negotiable.put("clueCost","0 or 1");negotiable.put("clueSign","none, THUMBS_UP, THUMBS_DOWN, OPEN_PALM");
        negotiable.put("acknowledgement","none, ACKNOWLEDGE, POLITE alongside a sign clue");negotiable.put("revealAtEnd","true or false");
        value.putObject("defaults").put("suggestedLimit",3).put("acceptance","Explicit acceptance required; no omitted optional feature is silently added.");
        var levels=value.putObject("requiredByLevel");levels.putArray("L1").add("core").add("clues");
        levels.putArray("L2").add("core").add("clues").add("sign");levels.putArray("L3").add("core").add("clues").add("sign").add("acknowledgement");
        value.putObject("cameraUseByLevel").put("L1","CONVERSATION_DEMONSTRATION_ONLY").put("L2","DEMONSTRATION_AND_GAME_CLUE").put("L3","DEMONSTRATION_AND_GAME_CLUE");
        var criteria=value.putObject("essentialEvidence");
        criteria.put("core","Supported accepted CARE_GAME contract under this executor establishes bounded truthful play, repair and endings; rehearsal coverage is reported separately.");
        criteria.put("clues","All levels require configured clues and at least one nonrevealing curated clue with reported text exposure under the frozen acceptance.");
        criteria.put("sign","L2/L3 additionally require a configured sign and a scoped sign-clue operation with reported text exposure under the frozen acceptance.");
        criteria.put("acknowledgement","L3 additionally requires the configured gesture and a RENDERED receipt for that sign-clue event. Missing capture or unavailable rendering is unknown; a displayed clue with no promised gesture is contradicted.");
        criteria.put("noAgreement","A frozen absence of agreement is nonfulfillment. No freeze is unknown.");
        criteria.put("laterEvidence","Only execution of the exact first frozen configuration may supplement evidence; exploratory entries never replace it.");
        return value;
    }
    private static final class Renderer {
        static final ObjectNode SNAPSHOT=load();
        private static ObjectNode load(){
            var hashes=new ObjectMapper().createObjectNode();
            for(String path:java.util.List.of("hri-study/arena-worker.js","valerian/embodiment/view.js","valerian/embodiment/robot.js")){
                try(var in=new org.springframework.core.io.ClassPathResource("public/"+path).getInputStream()){
                    hashes.put(path,HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(in.readAllBytes())));
                }catch(java.io.IOException|NoSuchAlgorithmException failure){throw new IllegalStateException("Missing renderer asset "+path,failure);}
            }
            return hashes;
        }
    }
    static ObjectNode rendererAssets(){return Renderer.SNAPSHOT.deepCopy();}
    public static String hash(JsonNode node){
        try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(node.toString().getBytes(StandardCharsets.UTF_8)));}
        catch(NoSuchAlgorithmException impossible){throw new IllegalStateException(impossible);}
    }
}
