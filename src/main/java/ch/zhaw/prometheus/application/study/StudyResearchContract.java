package ch.zhaw.prometheus.application.study;

import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.HexFormat;
import java.util.List;
import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.node.ObjectNode;

/** Versioned evidence rules shipped with every assigned task, before any participant interaction. */
public final class StudyResearchContract {
    public static final String VERSION="care-fulfilment-v1", EXECUTOR="care-game-v1";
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
        var levels=value.putObject("requiredByLevel");
        for(String level:List.of("L1","L2","L3"))levels.put(level,StudyFulfilment.requirements(level));
        value.put("common","K1 K2 K3 K4 K5 K6 K7");
        value.put("decision","All configured requirements and linked final checks must pass. A decisive failure takes precedence over missing evidence.");
        value.put("comparison","Only a separate opt-in authorises private first-version execution. Never substitute it for final performance.");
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
