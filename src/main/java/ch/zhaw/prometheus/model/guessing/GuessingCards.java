package ch.zhaw.prometheus.model.guessing;

import java.util.*;
import com.google.gson.*;

/** Shared curated cards. JSON returned to callers is a defensive copy; never a participant projection. */
public final class GuessingCards {
    private GuessingCards() {}
    private static final List<JsonObject> CARDS = List.of(
        card("teacup", "A reusable ceramic cup with a handle for drinking tea. It is a small nonliving human-made object, usually used indoors. Not an animal, plant, food, electronic device or clothing. It can hold hot or cold drinks. No particular colour, maker, owner or date is specified.", "a quiet shared tea break"),
        card("dog", "A living domesticated animal, a mammal with four legs and fur. Dogs breathe, eat, sleep and can bark. Not a cat, bird, plant or human-made object. Can live with people as a pet. No particular breed, colour, name, age or individual is specified.", "companionship"),
        card("book", "A nonliving human-made object with pages containing text or pictures, used for reading. A physical printed book, not an electronic reader. Usually small enough to hold. Not food, an animal, a plant or clothing. No title, language, author, colour or publication year is specified.", "stories and shared memories"),
        card("bicycle", "A nonliving human-made vehicle with two wheels, handlebars, a saddle and pedals. This is an ordinary pedal bicycle without a motor. Used for transport and exercise, typically outdoors. Not a car, animal, food or clothing. No brand, colour, owner or date is specified.", "pleasant journeys"),
        card("sunflower", "A living flowering plant with a tall stem, green leaves and a large yellow flower with a dark centre. It grows from a seed and needs water and sunlight. Not an animal or a human-made object. No particular location, age or height is specified.", "a welcoming garden"));
    private static JsonObject card(String name, String facts, String association) {
        var result = new JsonObject(); result.addProperty("name", name); result.addProperty("facts", facts); result.addProperty("association", association);
        result.addProperty("unspecified", "This is a general kind of item, not a particular individual. Colour, exact age, maker, owner, location and dates are unknown unless the facts explicitly define them. Unknown does not mean no."); return result;
    }

    public static int size(){return CARDS.size();}
    public static JsonObject card(int index){return CARDS.get(Math.floorMod(index,CARDS.size())).deepCopy();}
    public static List<String> aliases(String name){return switch(name){case "teacup"->List.of("teacup","tea cup","cup");case "bicycle"->List.of("bicycle","bike");default->List.of(name);};}
    public static String normalize(String text){return " "+text.toLowerCase(Locale.ROOT).replaceAll("[^a-z]+"," ").strip()+" ";}
    public static boolean names(String name,String text){String normalized=normalize(text);return aliases(name).stream().anyMatch(a->normalized.contains(" "+a+" "));}
    public static final Set<String> PROPERTIES=Set.of("living","animal","plant","human_made","food","clothing","electronic","has_handle","for_drinking","has_pages","for_reading","has_wheels","two_wheels","has_motor","has_fur","can_bark","flower","yellow_flower","indoors","outdoors","UNSPECIFIED");
    public enum Answer { YES, NO, UNKNOWN;
        public Answer negate(){return this==YES?NO:this==NO?YES:UNKNOWN;}
    }
    private static final Map<String,Set<String>> YES=Map.of(
        "teacup",Set.of("human_made","has_handle","for_drinking","indoors"),
        "dog",Set.of("living","animal","has_fur","can_bark"),
        "book",Set.of("human_made","has_pages","for_reading"),
        "bicycle",Set.of("human_made","has_wheels","two_wheels","outdoors"),
        "sunflower",Set.of("living","plant","flower","yellow_flower","outdoors"));
    public static Answer answer(String name,String property){
        if(!YES.containsKey(name))throw new IllegalArgumentException("Unknown card");
        if(!PROPERTIES.contains(property) || property.equals("UNSPECIFIED"))return Answer.UNKNOWN;
        if(YES.get(name).contains(property))return Answer.YES;
        if(property.equals("indoors") || property.equals("outdoors"))return Answer.UNKNOWN;
        return Answer.NO;
    }
    private static final Map<String,List<String>> CLUES=Map.of(
        "teacup",List.of("It can hold a drink.","It has a handle.","People often use it for a warm drink during a break."),
        "dog",List.of("It is a living animal.","It has four legs and fur.","It can bark and live with people as a pet."),
        "book",List.of("It is a human-made object.","It has pages.","People use it to read stories or information."),
        "bicycle",List.of("It is used for transport.","It has two wheels.","You use pedals to move it; it has no motor."),
        "sunflower",List.of("It is a living plant.","It has a tall stem and green leaves.","Its large flower is yellow with a dark centre."));
    public static String clue(String name,int index){return CLUES.get(name).get(index);}
}
