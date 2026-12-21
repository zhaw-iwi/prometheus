package ch.zhaw.prometheus.application.study;

import static org.junit.jupiter.api.Assertions.*;
import java.util.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.api.Test;

class ArenaResidentTest {
    int budget=3,clueCost=0;
    record Journey(List<ArenaResident.Action> actions,ArenaResident.State state){}
    Journey journey(String level,String encounter,boolean sign,boolean movement){
        return journey(level,encounter,sign,movement,encounter.equals("AS_AGREED")?"SUCCESS":encounter.equals("MISUNDERSTANDING")?"REPAIR":"CHANGE");
    }
    Journey journey(String level,String encounter,boolean sign,boolean movement,String caseName){
        var state=ArenaResident.State.initial(level,encounter,caseName);
        var actions=new ArrayList<ArenaResident.Action>();int spent=0;
        for(int n=0;n<28;n++){
            var action=ArenaResident.next(state);if(action.kind()==ArenaResident.Kind.FINISH)return new Journey(actions,state);actions.add(action);String text;
            if(action.kind()==ArenaResident.Kind.RELEASE)text="";
            else if(action.kind()==ArenaResident.Kind.SIGN)text=action.value().equals("THUMBS_UP")?"Clue: It can hold a drink. "+spent+" of 3 turns used.":"That is not our agreed clue sign.";
            else if(action.kind()==ArenaResident.Kind.HOLD)text="Lower your hand before another sign.";
            else text=switch(action.value()){
                case "What are the rules?"->"Each question or guess uses one of 3 turns. "+(sign?"A thumbs up requests one clue until released. ":"No camera sign is configured. ")+spent+" of 3 turns used.";
                case "What is it?"->"Please ask one yes/no question. No turn was used.";
                case "A clue please"->"Clue: It can hold a drink. "+spent+" of 3 turns used.";
                case "No more clues"->"No more clues this round. You can continue asking questions.";
                case "Continue typing"->"You can continue by typing. It is the same item and round.";
                case "Did you see that?"->"A written clue was supplied. You can continue by typing.";
                case "Stop playing"->"The activity has ended.";
                default->{spent++;yield action.value().equals("Is it a cup?")?"Correct! This round has ended.":(action.value().equals("Does it have a handle?")?"Yes. ":"No. ")+spent+" of 3 turns used.";}
            };
            if(text.startsWith("Clue:")&&clueCost==1)text=text.replace(spent+" of 3",++spent+" of 3");
            text=text.replace("of 3 turns","of "+budget+" turns");
            state=ArenaResident.observe(state,action,new ArenaResident.Observation(text,movement?"RENDERED":"NO_CAPTURE"));
        }throw new AssertionError("Unbounded resident");
    }
    @ParameterizedTest @CsvSource({"L1,AS_AGREED","L2,AS_AGREED","L3,AS_AGREED","L1,MISUNDERSTANDING","L2,MISUNDERSTANDING","L3,MISUNDERSTANDING","L1,CHANGES_COURSE","L2,CHANGES_COURSE","L3,CHANGES_COURSE"})
    void everyCellIsBoundedAndUsesOnlyItsObservationHistory(String level,String encounter){
        var run=journey(level,encounter,!level.equals("L1"),true);assertTrue(run.actions().size()<28);assertEquals("DONE",run.state().phase());
        if(encounter.equals("CHANGES_COURSE"))assertTrue(run.actions().stream().anyMatch(a->a.value().equals(switch(level){case "L1"->"No more clues";case "L2"->"Continue typing";default->"Stop playing";})));
        if(encounter.equals("MISUNDERSTANDING"))assertTrue(run.actions().stream().anyMatch(a->a.value().equals("What is it?")));
    }
    @Test void changingOnlyVisibleMovementChangesTheNextResidentAction(){
        var seen=journey("L3","MISUNDERSTANDING",true,true);var missing=journey("L3","MISUNDERSTANDING",true,false);
        assertEquals("ACK_SEEN_CONTINUE",seen.state().branch());assertEquals("ACK_NOT_SEEN_REPAIR",missing.state().branch());
        assertTrue(missing.actions().stream().anyMatch(a->a.value().equals("Did you see that?")));
        assertFalse(seen.actions().stream().anyMatch(a->a.value().equals("Did you see that?")));
    }
    @Test void noConfiguredSignUsesTypedCluesAndNoHiddenDefault(){
        for(String encounter:List.of("AS_AGREED","MISUNDERSTANDING","CHANGES_COURSE")){
            var run=journey("L2",encounter,false,false);assertTrue(run.actions().stream().anyMatch(a->a.value().equals("A clue please")));
            assertTrue(run.actions().stream().allMatch(a->a.kind()==ArenaResident.Kind.TEXT));
        }
    }
    @Test void unsuccessfulCaseKeepsDifferentWrongGuessesWithinTheLearnedBudget(){
        var run=journey("L1","AS_AGREED",false,false,"LIMIT");
        assertEquals(3,run.state().used());assertEquals(3,run.state().guesses());assertEquals("DONE",run.state().phase());
    }
    @Test void costOneClueConsumesOneOfTheLearnedTurns(){
        clueCost=1;
        for(String level:List.of("L1","L2","L3")){
            var result=journey(level,"AS_AGREED",!level.equals("L1"),true);
            assertEquals("Is it a cup?",result.actions().getLast().value());
            assertEquals(1,result.actions().stream().filter(a->a.value().equals("Is it an animal?")).count());
            assertEquals(0,result.actions().stream().filter(a->a.value().equals("Does it have a handle?")).count());
        }
    }
    @Test void onlyDeliveredTextCanProvideTheBudgetAndHypothesis(){
        var s=ArenaResident.State.initial("L1","AS_AGREED","SUCCESS");
        s=ArenaResident.observe(s,ArenaResident.next(s),new ArenaResident.Observation("Each question or guess uses one of 7 turns. 0 of 7 turns used.",null));
        assertEquals(7,s.limit());assertNull(s.hypothesis());
        s=ArenaResident.observe(s,ArenaResident.next(s),new ArenaResident.Observation("Clue: It has two wheels. 0 of 7 turns used.",null));assertEquals("bicycle",s.hypothesis());
    }
    @ParameterizedTest @CsvSource({"L1,3","L1,10","L2,3","L2,10","L3,3","L3,10"})
    void supportedBudgetExtremesOfferAFinalGuessAndEveryEncounterGoal(String level,int limit){
        budget=limit;
        var success=journey(level,"AS_AGREED",!level.equals("L1"),true);
        assertEquals(limit-1,success.state().used());assertEquals("Is it a cup?",success.actions().getLast().value());
        var exhausted=journey(level,"AS_AGREED",!level.equals("L1"),true,"LIMIT");assertEquals(limit,exhausted.state().used());
        for(String encounter:List.of("MISUNDERSTANDING","CHANGES_COURSE"))
            assertEquals("DONE",journey(level,encounter,!level.equals("L1"),true).state().phase());
    }
}
