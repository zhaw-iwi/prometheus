package ch.zhaw.prometheus.application.study;

import static org.junit.jupiter.api.Assertions.*;
import ch.zhaw.prometheus.model.guessing.GuessingCards;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ArenaResidentTest {
    @ParameterizedTest @ValueSource(strings={"L1","L2","L3"})
    void allBudgetsAndCardsHaveAnIndependentPublicSolution(String level){
        for(int limit=3;limit<=10;limit++)for(int cost=0;cost<=1;cost++)for(int n=0;n<GuessingCards.size();n++){
            String name=GuessingCards.card(n).get("name").getAsString();
            var state=ArenaResident.State.initial(level,"C1","C1");
            int used=0,questions=0,clues=0;
            for(int step=0;step<15;step++){
                var action=ArenaResident.next(state);String reply;
                assertEquals(ArenaResident.Kind.TEXT,action.kind());
                if(step==0)reply="Each question uses one of "+limit+" turns. A thumbs down requests a clue.";
                else if(step==1){
                    assertEquals("A clue please",action.value());clues++;used+=cost;
                    reply="Clue: "+GuessingCards.clue(name,0);
                }else if(used==limit-1){
                    String guess=action.value().substring(8,action.value().length()-1);
                    assertTrue(GuessingCards.aliases(name).contains(guess),name+" "+action);
                    reply="Correct! This round has ended.";used++;
                }else{
                    assertTrue(action.value().endsWith("?"));questions++;used++;reply="No.";
                }
                state=ArenaResident.observe(state,action,new ArenaResident.Observation(reply+" "+used+" of "+limit+" turns used.",null));
                if(ArenaResident.next(state).kind()==ArenaResident.Kind.FINISH)break;
            }
            assertEquals(limit,used);assertEquals(1,clues);assertEquals(limit-cost-1,questions);
            assertEquals("RESIDENT_FINISHED",ArenaResident.next(state).value());
        }
    }
    @ParameterizedTest @ValueSource(strings={"THUMBS_UP","THUMBS_DOWN","OPEN_PALM"})
    void signComesFromDeliveredRulesAndOnlyOneMatchingEdgeIsSent(String sign){
        var state=ArenaResident.State.initial("L3","S1","S1");
        var actions=new ArrayList<ArenaResident.Action>();
        for(int i=0;i<14;i++){
            var action=ArenaResident.next(state);if(action.kind()==ArenaResident.Kind.FINISH)break;
            String text=i==0?"A "+sign.toLowerCase(Locale.ROOT).replace('_',' ')+" requests a clue.":i==4?"Clue: It has pages.":"";
            actions.add(action);state=ArenaResident.observe(state,action,new ArenaResident.Observation(text,i==4?"RENDERED":null));
        }
        assertEquals(List.of("TEXT","RELEASE","SIGN","RELEASE","SIGN","HOLD","TEXT","TEXT"),actions.stream().map(a->a.kind().name()).toList());
        assertNotEquals(sign,actions.get(2).value());assertEquals(sign,actions.get(4).value());assertEquals(sign,actions.get(5).value());
        assertEquals("Continue typing",actions.get(6).value());assertEquals("Does it have a handle?",actions.get(7).value());
        assertTrue(state.acknowledged());
    }
    @Test void noHiddenMappingAndNoInfiniteLoopWhenTheBudgetIsMissing(){
        var state=ArenaResident.State.initial("L2","S1","S1");
        state=ArenaResident.observe(state,ArenaResident.next(state),new ArenaResident.Observation("You can type.",null));
        assertEquals("NO_PUBLIC_SIGN",state.branch());assertEquals("Continue typing",ArenaResident.next(state).value());
        var limit=ArenaResident.State.initial("L1","C2","C2");
        for(int n=0;n<28;n++)limit=ArenaResident.observe(limit,ArenaResident.next(limit),new ArenaResident.Observation("Unknown",null));
        assertEquals("RESIDENT_BOUND",ArenaResident.next(limit).value());
        assertThrows(IllegalArgumentException.class,()->ArenaResident.State.initial("L1","S1","S1"));
    }
}
