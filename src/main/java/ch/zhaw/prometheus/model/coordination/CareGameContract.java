package ch.zhaw.prometheus.model.coordination;

import java.util.*;
import com.google.gson.*;

/** Executable negotiated terms. Omitted optional capabilities remain visible, not silently filled in. */
public record CareGameContract(String kind,String secretOwner,int limit,boolean clues,int clueCost,
        String clueSign,String acknowledgement,boolean revealAtEnd) {
    public static final Set<String> SIGNS=Set.of("THUMBS_UP","THUMBS_DOWN","OPEN_PALM");
    public static final Set<String> MOVEMENTS=Set.of("ACKNOWLEDGE","POLITE");
    public static CareGameContract parse(JsonObject value){
        try {
            CoordinationAgreement.exact(value,Set.of("kind","secretOwner","limit","clues","clueCost","clueSign","acknowledgement","revealAtEnd"));
            if(!"CARE_GAME".equals(value.get("kind").getAsString()) || !"ROBOT".equals(value.get("secretOwner").getAsString()))throw new IllegalArgumentException();
            int limit=integer(value,"limit"),cost=integer(value,"clueCost");
            boolean clues=bool(value,"clues"),reveal=bool(value,"revealAtEnd");
            String sign=optional(value,"clueSign"),movement=optional(value,"acknowledgement");
            if(limit<3 || limit>10 || cost<0 || cost>1 || !clues && (cost!=0 || sign!=null || movement!=null)
                    || sign!=null && !SIGNS.contains(sign) || movement!=null && (!MOVEMENTS.contains(movement) || sign==null))throw new IllegalArgumentException();
            return new CareGameContract("CARE_GAME","ROBOT",limit,clues,cost,sign,movement,reveal);
        }catch(RuntimeException invalid){throw new IllegalArgumentException("Invalid care-game terms");}
    }
    private static int integer(JsonObject value,String key){
        var p=value.getAsJsonPrimitive(key);if(!p.isNumber())throw new IllegalArgumentException();return p.getAsBigDecimal().intValueExact();
    }
    private static boolean bool(JsonObject value,String key){
        var p=value.getAsJsonPrimitive(key);if(!p.isBoolean())throw new IllegalArgumentException();return p.getAsBoolean();
    }
    private static String optional(JsonObject value,String key){
        if(value.get(key).isJsonNull())return null;var p=value.getAsJsonPrimitive(key);
        if(!p.isString())throw new IllegalArgumentException();return p.getAsString();
    }
    public JsonObject json(){
        return new GsonBuilder().serializeNulls().create().toJsonTree(this).getAsJsonObject();
    }
    public String review(){
        return "I keep one familiar object secret; you ask yes/no questions and guess by typing. "
                +"Each question or guess uses one of "+limit+" turns. An unsupported detail gets an unknown answer and still uses a turn. "
                +(clues?"You may request up to three different written clues; each costs "+clueCost+" turn(s). ":"No clues are configured. ")
                +(clueSign==null?"No camera sign is configured. ":"A "+clueSign.toLowerCase(Locale.ROOT).replace('_',' ')+" requests one clue until released. ")
                +(acknowledgement==null?"No acknowledgement movement is configured. ":"The digital robot's "+acknowledgement.toLowerCase(Locale.ROOT)+" movement accompanies the sign's clue. ")
                +"A correct final guess wins; otherwise the limit ends the round. You may decline clues, keep typing, pause or stop. "
                +(revealAtEnd?"I reveal the answer after exhaustion or giving up. ":"I do not reveal the answer after exhaustion or giving up. ")
                +"A stop ends play immediately. Help and corrections do not use turns.";
    }
}
