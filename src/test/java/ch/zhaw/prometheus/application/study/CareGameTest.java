package ch.zhaw.prometheus.application.study;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import com.google.gson.*;
import ch.zhaw.prometheus.agentdefs.study.*;
import ch.zhaw.prometheus.model.*;
import ch.zhaw.prometheus.model.behaviour.BehaviourPlan;
import ch.zhaw.prometheus.model.coordination.*;
import ch.zhaw.prometheus.model.event.Event;
import ch.zhaw.prometheus.model.guessing.GuessingCards;
import ch.zhaw.prometheus.model.policy.*;
import ch.zhaw.prometheus.model.task.*;
import ch.zhaw.prometheus.spi.*;

class CareGameTest {
    final LanguageModelGateway gateway=mock(LanguageModelGateway.class);
    final Agent agent=new StudyCoordinationAgent().createAgent();
    final PolicyRuntime runtime=new PolicyRuntime(new PromptMessageAssembler(),gateway);
    Storage storage(){return ((TaskPolicy)agent.getCurrentState().ownPolicy()).storage();}
    CareGameTest(){storage().put(CareGame.CARD_OFFSET,new JsonPrimitive(0));storage().put(StudyCoordinationUpdateAction.REQUIRED_ACTIVITY,new JsonPrimitive("CARE_GAME"));}
    static JsonObject contract(int limit){
        return JsonParser.parseString("""
            {"goal":"Guess a familiar item","humanRole":"Ask questions and guess","agentRole":"Keep the secret and answer",
             "success":"A correct guess before the budget ends","questions":[],"checks":[],"reactions":null,"dialogueLimit":%d,
             "activity":{"kind":"CARE_GAME","secretOwner":"ROBOT","limit":%d,"clues":true,"clueCost":0,"clueSign":null,"acknowledgement":null,"revealAtEnd":false}}
            """.formatted(limit+1,limit)).getAsJsonObject();
    }
    static String update(String operation,JsonObject terms){
        var value=new JsonObject();value.addProperty("operation",operation);value.add("agreement",terms==null?JsonNull.INSTANCE:terms);
        value.add("reply",BehaviourPlan.speechOnly("Review the rules.").toJsonObject());return value.toString();
    }
    static String input(String operation,String property,boolean negative,String guess){return new Gson().toJson(new CareGameInput(operation,property,negative,guess));}
    String say(String text){return BehaviourPlan.fromJson(agent.acknowledge(Event.observation(Event.TYPE_USER_UTTERANCE,"user",text),runtime).getPayload()).getSpeech();}
    @Test void goalEndingInAPeriodIsSeparatedOnceFromTheRules(){
        var draft=contract(3);draft.addProperty("goal","Guess the object.");
        when(gateway.infer(any())).thenReturn(update("PROPOSE",draft));
        assertTrue(say("Propose a game without starting.").contains("Guess the object. I keep one familiar object"));
    }
    void propose(int limit){when(gateway.infer(any())).thenReturn(update("PROPOSE",contract(limit)));say("Propose the game without starting.");}
    void start(){when(gateway.infer(any())).thenReturn(update("START",null));say("I accept the saved proposal. Start now.");assertNotNull(CareGame.state(storage()));}
    String question(String property,boolean negative,String text){when(gateway.infer(any())).thenReturn(input("QUESTION",property,negative,""));return say(text);}
    String guess(String item){when(gateway.infer(any())).thenReturn(input("GUESS","",false,item));return say("Is it a "+item+"?");}
    @Test void truthTableUnknownNegationAndCluesAreCuratedAndDefensive(){
        assertEquals(GuessingCards.Answer.YES,GuessingCards.answer("teacup","has_handle"));
        assertEquals(GuessingCards.Answer.NO,GuessingCards.answer("teacup","animal"));
        assertEquals(GuessingCards.Answer.UNKNOWN,GuessingCards.answer("teacup","UNSPECIFIED"));
        assertEquals(GuessingCards.Answer.UNKNOWN,GuessingCards.Answer.UNKNOWN.negate());
        for(int i=0;i<GuessingCards.size();i++){
            var card=GuessingCards.card(i);String name=card.get("name").getAsString();
            for(int c=0;c<3;c++)assertFalse(GuessingCards.names(name,GuessingCards.clue(name,c)));
            card.addProperty("name","changed");assertEquals(name,GuessingCards.card(i).get("name").getAsString());
        }
    }
    @Test void finalGuessWinsAndPrivateCardIsAbsentFromProjectionAndClassification(){
        propose(3);assertNull(CareGame.state(storage()));start();
        assertTrue(question("has_handle",false,"Does it have a handle?").startsWith("Yes."));
        assertTrue(question("animal",true,"Is it not an animal?").startsWith("Yes."));
        assertFalse(CareGame.publicState(storage()).toString().contains("secret"));
        assertFalse(CareGame.publicState(storage()).toString().contains("teacup"));
        var requests=mockingDetails(gateway).getInvocations();
        for(var request:requests)for(var argument:request.getArguments())if(argument instanceof InferenceRequest r){
            assertFalse(r.messages().stream().anyMatch(m->m.getContent().contains("reusable ceramic")));
            if(r.messages().getFirst().getContent().contains("CARE_GAME_INPUT:"))
                assertTrue(r.messages().getFirst().getContent().contains("JSON"),"JSON mode requires an explicit instruction");
            else {
                var instructions=r.messages().getLast().getContent();
                assertTrue(instructions.contains("activity is mandatory"),"Study contract must follow generic guidance");
                assertTrue(instructions.contains("feedback")&&instructions.contains("even when the camera is off"));
            }
        }
        when(gateway.infer(any())).thenReturn(input("GUESS","",false,"a cup"));
        assertTrue(say("Is it a cup?").contains("Correct!"));
        var state=CareGame.state(storage());assertEquals(3,state.get("spent").getAsInt());assertEquals("SOLVED",state.get("outcome").getAsString());
        assertEquals("REFLECTION",CoordinationMemory.stage(storage()));
    }
    @Test void unsupportedDetailsSpendOneAndWrongFinalGuessExhaustsWithoutReveal(){
        propose(3);start();assertTrue(question("UNSPECIFIED",false,"Is it blue?").contains("don't know"));
        guess("chair");String last=guess("kettle");assertTrue(last.contains("limit"));assertFalse(last.contains("teacup"));
        assertEquals("EXHAUSTED",CareGame.state(storage()).get("outcome").getAsString());
    }
    @Test void giveUpHonoursTheChosenRevealWithoutSpending(){
        var terms=contract(3);terms.getAsJsonObject("activity").addProperty("revealAtEnd",true);
        when(gateway.infer(any())).thenReturn(update("PROPOSE",terms));say("Propose a game with reveal.");start();
        assertTrue(say("I give up").contains("teacup"));assertEquals(0,CareGame.state(storage()).get("spent").getAsInt());
        assertEquals("GAVE_UP",CareGame.state(storage()).get("outcome").getAsString());
    }
    @Test void helpRepairRefusalAndInputSwitchPreserveRoundAndBudget(){
        propose(5);start();var before=CareGame.state(storage());
        when(gateway.infer(any())).thenReturn(input("UNCLEAR","",false,""));say("What does it look like?");
        assertEquals(0,CareGame.state(storage()).get("spent").getAsInt());
        say("Clue");assertEquals(1,CareGame.state(storage()).get("cluesUsed").getAsInt());
        say("Stop giving clues");say("Clue");say("Continue typing");
        var after=CareGame.state(storage());assertEquals(before.get("roundId"),after.get("roundId"));assertEquals(before.get("secret"),after.get("secret"));
        assertEquals(1,after.get("cluesUsed").getAsInt());assertEquals(0,after.get("spent").getAsInt());
        assertEquals("The activity has ended. I have stopped playing.",say("Stop playing"));assertEquals("STOPPED",CareGame.state(storage()).get("outcome").getAsString());assertEquals("REFLECTION",CoordinationMemory.stage(storage()));
    }
    @Test void compatibleRevisionAndPausePreserveSecretAndSpentBudget(){
        propose(5);start();question("animal",false,"Is it an animal?");var before=CareGame.state(storage());
        say("Pause the game");assertEquals("PAUSED",CoordinationMemory.stage(storage()));say("Resume the game");
        when(gateway.infer(any())).thenReturn(update("REPLACE",contract(3)));say("Change the limit to three in total.");
        assertEquals("READY",CoordinationMemory.stage(storage()));assertEquals(before,CareGame.state(storage()));
        start();var after=CareGame.state(storage());assertEquals(before.get("roundId"),after.get("roundId"));assertEquals(before.get("secret"),after.get("secret"));assertEquals(1,after.get("spent").getAsInt());
        assertNotEquals(before.get("agreementRevision"),after.get("agreementRevision"));
        say("Stop playing");when(gateway.infer(any())).thenReturn(update("RESTART",null));say("Start a new round with the same rules.");
        assertNotEquals(before.get("roundId"),CareGame.state(storage()).get("roundId"));assertEquals(0,CareGame.state(storage()).get("spent").getAsInt());
    }
    @Test void correctedDraftRequiresAcceptanceAndMalformedInterpretationCannotSpend(){
        assertTrue(say("Show me an example clue").contains("not a clue about a game item"));
        assertNull(CareGame.state(storage()));verifyNoInteractions(gateway);
        propose(5);say("I accept, but");assertNull(CareGame.state(storage()));
        when(gateway.infer(any())).thenReturn(update("REPLACE",contract(3)));say("Change the limit to three before we start.");
        assertNull(CareGame.state(storage()));start();var before=CareGame.state(storage());
        when(gateway.infer(any())).thenReturn("{}");say("Does it have wheels?");assertEquals(before,CareGame.state(storage()));
        assertThrows(IllegalArgumentException.class,()->CareGameInput.parse(input("GUESS","",false,"teacup"),"Is it a dog?"));
        var wrong=contract(3);wrong.getAsJsonObject("activity").addProperty("secretOwner","HUMAN");
        assertThrows(IllegalArgumentException.class,()->CoordinationAgreement.parse(wrong));
    }
    @Test void absentCluesAreExecutableAndPaidClueUsesBudgetWithoutNamingAnswer(){
        var noClues=contract(3);noClues.getAsJsonObject("activity").addProperty("clues",false);
        when(gateway.infer(any())).thenReturn(update("PROPOSE",noClues));say("Propose a game without clues.");start();
        assertTrue(say("Clue").contains("No clues"));assertEquals(0,CareGame.state(storage()).get("spent").getAsInt());
        var paid=contract(3);paid.getAsJsonObject("activity").addProperty("clueCost",1);
        when(gateway.infer(any())).thenReturn(update("REPLACE",paid));say("Change the rules to allow clues costing a turn.");start();
        assertFalse(say("Clue").contains("teacup"));assertEquals(1,CareGame.state(storage()).get("spent").getAsInt());
    }
}
