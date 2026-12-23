package ch.zhaw.prometheus.application.study;

import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.*;
import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.node.*;
import com.google.gson.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.data.domain.PageRequest;
import ch.zhaw.prometheus.agentdefs.*;
import ch.zhaw.prometheus.agentdefs.study.*;
import ch.zhaw.prometheus.application.AgentApplicationService;
import ch.zhaw.prometheus.controllers.views.EventRequest;
import ch.zhaw.prometheus.model.event.Event;
import ch.zhaw.prometheus.model.policy.OutputProfile;
import ch.zhaw.prometheus.model.task.*;
import ch.zhaw.prometheus.repositories.AgentRepository;
import static ch.zhaw.prometheus.application.study.StudySessions.failure;

/** Durable, operator-driven arena. Provider work runs outside the record transaction; every commit rechecks consent. */
@Service
public class StudyArena {
    public static final String RENDERING="care-arena-renderer-v1";
    public record EntryView(UUID id,int ordinal,UUID predecessorId,UUID primaryFreezeId,UUID postLockId,UUID acceptanceId,long revision,
            String level,String challengePack,String rubricVersion,String status,JsonNode specification,List<CaseView> cases) {}
    public record CaseView(UUID id,String encounter,String caseName,int runNumber,UUID rerunOf,StudyArenaCase.Status status,int nextStep,String reason) {}
    public record StepView(UUID id,UUID caseId,int number,StudyArenaStep.Status status,ArenaResident.Action action,UUID responseEventId,
            JsonNode plan,UUID renderOwner,Instant renderStartedAt,JsonNode delivery,String reason) {}
    public record Work(UUID entryId,CaseView run,StepView step) {}
    public record RenderLease(boolean playAllowed,StepView step) {}
    public record Delivery(UUID owner,boolean textVisible,String capture,StudyEvidence.Movement movement,String rendererProfile) {}
    private record Claim(UUID attemptId,UUID caseId,UUID stepId,UUID agentId,boolean execute) {}
    private final StudySessions sessions;private final StudyAttemptRepository attempts;private final StudyRecordRepository records;
    private final StudyArenaEntryRepository entries;private final StudyArenaCaseRepository cases;private final StudyArenaStepRepository steps;
    private final StudyRecorder recorder;private final AgentApplicationService agents;private final AgentRepository agentRepository;
    private final StudyCoordinationAgent definition;private final AgentCreationContext creation;private final StudyAgentRegistry ownership;
    private final ObjectMapper json;private final TransactionTemplate tx;private final jakarta.persistence.EntityManager db;
    private final StudyArenaResults results;
    public StudyArena(StudySessions sessions,StudyAttemptRepository attempts,StudyRecordRepository records,StudyArenaEntryRepository entries,
            StudyArenaCaseRepository cases,StudyArenaStepRepository steps,StudyRecorder recorder,AgentApplicationService agents,
            AgentRepository agentRepository,StudyCoordinationAgent definition,ch.zhaw.prometheus.model.policy.PromptMessageAssembler prompts,ch.zhaw.prometheus.spi.LanguageModelGateway gateway,StudyAgentRegistry ownership,
            ObjectMapper json,PlatformTransactionManager transactions,jakarta.persistence.EntityManager db,StudyArenaResults results){
        this.sessions=sessions;this.attempts=attempts;this.records=records;this.entries=entries;this.cases=cases;this.steps=steps;this.recorder=recorder;
        this.agents=agents;this.agentRepository=agentRepository;this.definition=definition;this.creation=new AgentCreationContext(prompts,gateway);this.ownership=ownership;this.json=json;this.db=db;this.results=results;tx=new TransactionTemplate(transactions);
    }
    public EntryView enter(String token,UUID requestId){return tx.execute(status->{
        if(requestId==null)throw failure(HttpStatus.BAD_REQUEST,"Submission identity required");
        var attempt=sessions.require(token,true);StudyArenaAccess.requireLocked(attempt);
        var prior=entries.findByAttemptIdAndRequestId(attempt.id,requestId);if(prior.isPresent()){
            if(prior.get().ordinal==0)throw failure(HttpStatus.CONFLICT,"Submission identity unavailable");
            return view(prior.get());
        }
        var previous=entries.participantEntries(attempt.id);
        if(previous.size()>=2||!previous.isEmpty()&&attempt.explorationFinishedAt==null)throw failure(HttpStatus.CONFLICT,"Finish the one optional exploratory interaction before a revised entry");
        var freeze=records.findByIdIs(attempt.primaryFreezeId).orElseThrow();var frozen=previous.isEmpty()?recorder.parse(freeze.payload).path("configuration")
            :recorder.parse(records.findByAttemptIdAndRecordKey(attempt.id,"exploratory-final").orElseThrow().payload);
        if(!frozen.hasNonNull("accepted"))throw failure(HttpStatus.CONFLICT,"There is no accepted configuration to enter");
        if(!previous.isEmpty()&&frozen.path("acceptanceId").asText().equals(previous.getFirst().acceptanceId.toString()))throw failure(HttpStatus.CONFLICT,"Accept changed terms before entering a revised version");
        return createEntry(attempt,requestId,previous.size()+1,previous.isEmpty()?null:previous.getLast().id,
                UUID.fromString(frozen.path("acceptanceId").asText()),frozen.path("accepted"),null);
    });}

    /** Only an explicit operator request for an invented attempt can run an earlier agreement. */
    public EntryView compareSynthetic(UUID attemptId){return tx.execute(status->{
        var attempt=attempts.lockById(attemptId).orElseThrow(()->failure(HttpStatus.NOT_FOUND,"Unknown attempt"));
        StudyArenaAccess.requireLocked(attempt);
        if(attempt.mode!=StudyAttempt.Mode.SYNTHETIC)throw failure(HttpStatus.FORBIDDEN,"Synthetic attempts only");
        var measured=entries.findByAttemptIdAndOrdinal(attempt.id,1)
                .orElseThrow(()->failure(HttpStatus.CONFLICT,"Submit the measured version first"));
        var prior=entries.findByAttemptIdAndOrdinal(attempt.id,0);
        if(prior.isPresent())return view(prior.get());
        var first=records.findByAttemptIdAndKindOrderByAppendOrder(attempt.id,"ACCEPTANCE").stream()
                .filter(r->recorder.parse(r.payload).path("ordinal").asInt()==1&&r.recordedAt.isBefore(attempt.postLockedAt))
                .findFirst().orElseThrow(()->failure(HttpStatus.CONFLICT,"No measured acceptance"));
        var snapshot=recorder.parse(first.payload);
        if(snapshot.at("/agreement/activity").equals(recorder.parse(measured.specification).path("activity")))
            return view(measured);
        return createEntry(attempt,UUID.randomUUID(),0,measured.id,first.id,snapshot,measured.settingsHash);
    });}

    private EntryView createEntry(StudyAttempt attempt,UUID requestId,int ordinal,UUID predecessor,UUID acceptanceId,
                                  JsonNode accepted,String requiredSettings){
        var agreement=accepted.path("agreement");
        ch.zhaw.prometheus.model.coordination.CoordinationAgreement.parse(JsonParser.parseString(agreement.toString()));
        var entry=new StudyArenaEntry();entry.id=UUID.randomUUID();entry.attemptId=attempt.id;entry.requestId=requestId;entry.ordinal=ordinal;entry.predecessorId=predecessor;
        entry.primaryFreezeId=attempt.primaryFreezeId;entry.postLockId=attempt.postLockId;entry.postLockedAt=attempt.postLockedAt;
        entry.acceptanceId=acceptanceId;entry.revision=accepted.path("revision").asLong();
        entry.level=attempt.scenario;entry.challengePack=attempt.challengePack;entry.rubricVersion=attempt.rubricVersion;entry.specification=agreement.toString();entry.createdAt=StudyTurn.now();
        var settings=recorder.runtimeSettings();
        settings.put("resident",ArenaResident.VERSION);settings.put("executor",StudyResearchContract.EXECUTOR);settings.put("renderer",RENDERING);
        settings.put("width",1366);settings.put("height",768);settings.put("acknowledgementWindowMs",3000);settings.put("stopWindowMs",500);settings.put("dialogueChannel","TEXT");
        var rounds=ArenaResident.rounds(entry.level);
        // Human allocation is in shuffled blocks of three. All levels in a block see the same rotation.
        int rotation=attempt.allocationOrdinal==null?0:Math.floorMod((attempt.allocationOrdinal-1)/3,
                ch.zhaw.prometheus.model.guessing.GuessingCards.size());
        settings.put("scheduleId","rotation-"+rotation);
        settings.set("rounds",json.valueToTree(rounds));
        settings.put("challengePack",attempt.challengePack);settings.put("level",attempt.scenario);
        settings.put("rubric",attempt.rubricVersion);
        settings.set("rendererAssets",StudyResearchContract.rendererAssets());
        entry.settings=settings.toString();entry.settingsHash=StudyResearchContract.hash(settings);
        if(requiredSettings!=null&&!requiredSettings.equals(entry.settingsHash))
            throw failure(HttpStatus.CONFLICT,"Restore the measured execution settings before comparing");
        entries.saveAndFlush(entry);
        var record=json.valueToTree(entryViewData(entry));recorder.append(attempt.id,"arena-entry:"+entry.id,ordinal==0?"ARENA_COMPARISON":"ARENA_ENTRY",record);
        for(int n=0;n<rounds.size();n++)createCase(entry,rounds.get(n),rounds.get(n),rotation+n,null,null);
        return view(entry);
    }
    public StudySessions.View explore(String token){return tx.execute(status->{
        var attempt=sessions.require(token,true);StudyArenaAccess.requireLocked(attempt);var submitted=entries.participantEntries(attempt.id);
        if(submitted.size()!=1||view(submitted.getFirst()).status().equals("RUNNING"))throw failure(HttpStatus.CONFLICT,"Finish the first arena run before optional exploration");
        boolean feedback=records.findByAttemptIdAndKindOrderByAppendOrder(attempt.id,"ARENA_FEEDBACK").stream().anyMatch(r->{var d=recorder.parse(r.payload);return d.path("entryId").asText().equals(submitted.getFirst().id.toString())&&d.path("surface").asText().equals("RESULTS");});
        if(!feedback)throw failure(HttpStatus.CONFLICT,"View the first results before optional exploration");
        var storage=agentRepository.findStorageById(attempt.agentId).orElseThrow();
        storage.put(ch.zhaw.prometheus.model.coordination.CoordinationMemory.ACCEPTANCE_INVITATION,new JsonPrimitive("Review the proposal. If you agree, tell me in the conversation that you accept. This optional revision is separate from your first entry."));
        sessions.beginExploration(attempt);return StudySessions.view(attempt);
    });}
    private StudyArenaCase createCase(StudyArenaEntry entry,String encounter,String name,int seed,StudyArenaCase previous,UUID rerunRequest){
        var run=new StudyArenaCase();run.id=UUID.randomUUID();run.entryId=entry.id;run.encounter=encounter;run.caseName=name;run.seed=seed;
        run.runNumber=previous==null?0:previous.runNumber+1;run.rerunOf=previous==null?null:previous.id;run.rerunRequest=rerunRequest;
        run.createdAt=StudyTurn.now();run.status=StudyArenaCase.Status.READY;run.resident=write(ArenaResident.State.initial(entry.level,encounter,name));
        var instance=ArenaGameInstance.create(definition,creation,JsonParser.parseString(entry.specification).getAsJsonObject(),entry.revision,entry.level,run.id,seed);
        var agent=agents.persistCreatedAgent(instance);agentRepository.flush();run.agentId=agent.getId();ownership.provision(agent.getId());cases.saveAndFlush(run);
        var record=json.valueToTree(caseView(run));var data=json.createObjectNode();data.set("case",record);data.put("entryId",entry.id.toString());data.put("seed",seed);
        data.put("agentId",agent.getId().toString());data.set("game",recorder.parse(CareGame.state(((TaskPolicy)agent.getCurrentState().ownPolicy()).storage()).toString()));
        data.set("events",recorder.events(agent,0));recorder.append(entry.attemptId,"arena-case:"+run.id,"ARENA_CASE",data);return run;
    }
    public List<EntryView> list(String token){return tx.execute(status->{var attempt=sessions.require(token,false);StudyArenaAccess.requireLocked(attempt);return entries.participantEntries(attempt.id).stream().map(this::view).toList();});}
    public List<Work> work(){return tx.execute(status->cases.outstanding(StudyAttempt.Stage.COMPLETE,List.of(StudyArenaCase.Status.READY,StudyArenaCase.Status.PENDING,StudyArenaCase.Status.AWAITING_DELIVERY),PageRequest.of(0,20))
            .stream().map(id->{var run=cases.findById(id).orElseThrow();return new Work(run.entryId,caseView(run),steps.findByCaseIdAndStepNumber(id,run.nextStep).map(this::stepView).orElse(null));}).toList());}
    private StudyArenaEntry lockAuthority(StudyArenaCase run){
        var entry=entries.findById(run.entryId).orElseThrow(()->failure(HttpStatus.NOT_FOUND,"Unknown arena entry"));
        var attempt=attempts.lockById(entry.attemptId).orElseThrow(()->failure(HttpStatus.NOT_FOUND,"Arena invitation was erased"));StudyArenaAccess.requireLocked(attempt);db.refresh(run);
        if(!entry.primaryFreezeId.equals(attempt.primaryFreezeId)||!entry.postLockId.equals(attempt.postLockId))throw failure(HttpStatus.CONFLICT,"Arena authority changed");return entry;
    }
    public StepView advance(UUID caseId,int expectedStep){
        var claim=tx.execute(status->{
            var run=cases.findById(caseId).orElseThrow(()->failure(HttpStatus.NOT_FOUND,"Unknown arena case"));var entry=lockAuthority(run);
            // The attempt lock serializes workers, delivery and withdrawal before a step is claimed.
            run=cases.findById(caseId).orElseThrow();var prior=steps.findByCaseIdAndStepNumber(caseId,expectedStep);
            if(prior.isPresent()){
                if(prior.get().status==StudyArenaStep.Status.PENDING&&!Instant.now().isBefore(prior.get().deadline))interrupt(entry,run,prior.get(),"INFERENCE_DEADLINE");
                return new Claim(entry.attemptId,caseId,prior.get().id,run.agentId,false);
            }
            if(expectedStep!=run.nextStep||run.status!=StudyArenaCase.Status.READY)throw failure(HttpStatus.CONFLICT,"Arena step changed");
            var frozenSettings=recorder.parse(entry.settings);var currentSettings=recorder.runtimeSettings();
            if(!frozenSettings.path("rendererAssets").equals(StudyResearchContract.rendererAssets())
                    ||!frozenSettings.path("resident").asText().equals(ArenaResident.VERSION)
                    ||!frozenSettings.path("configuredRoutes").equals(currentSettings.path("configuredRoutes"))||!frozenSettings.path("provider").equals(currentSettings.path("provider")))
                throw failure(HttpStatus.CONFLICT,"Restore the frozen arena provider and model settings before resuming");
            var resident=read(run.resident,ArenaResident.State.class);var action=ArenaResident.next(resident);
            if(action.kind()==ArenaResident.Kind.FINISH)throw failure(HttpStatus.CONFLICT,"Resident encounter has ended");
            var storage=agentRepository.findStorageById(run.agentId).orElseThrow();var step=new StudyArenaStep();
            step.id=UUID.nameUUIDFromBytes((caseId+":"+expectedStep).getBytes(StandardCharsets.UTF_8));step.caseId=caseId;step.stepNumber=expectedStep;
            step.status=StudyArenaStep.Status.PENDING;step.action=write(action);step.gameBefore=CareGame.state(storage).toString();
            step.requestedAt=StudyTurn.now();step.deadline=step.requestedAt.plusSeconds(120);
            step.inputType=action.kind()==ArenaResident.Kind.TEXT?Event.TYPE_USER_UTTERANCE:action.kind()==ArenaResident.Kind.RELEASE?StudyVision.EVENT:StudySigns.EVENT;
            step.inputPayload=action.kind()==ArenaResident.Kind.TEXT?action.value():observation(run,storage,action).toString();
            steps.saveAndFlush(step);run.status=StudyArenaCase.Status.PENDING;cases.saveAndFlush(run);
            return new Claim(entry.attemptId,caseId,step.id,run.agentId,true);
        });
        if(claim.execute()){
            var submitted=steps.findById(claim.stepId()).orElseThrow();
            try{agents.acknowledge(claim.agentId(),new EventRequest(submitted.inputType,"arena-resident",Event.KIND_OBSERVATION,submitted.inputPayload),OutputProfile.FULL_PLAN,
                    (candidate,position,response,persist)->tx.execute(status->{
                        var run=cases.findById(caseId).orElseThrow();var entry=lockAuthority(run);var step=steps.findById(claim.stepId()).orElseThrow();
                        if(step.status!=StudyArenaStep.Status.PENDING||run.nextStep!=step.stepNumber||!Instant.now().isBefore(step.deadline))throw failure(HttpStatus.CONFLICT,"Arena step authority expired");
                        var saved=persist.get();agentRepository.flush();var events=recorder.events(saved,position);step.inputEventId=UUID.fromString(events.get(0).path("id").asText());
                        for(var event:events)if(event.path("type").asText().equals(Event.TYPE_ASSISTANT_BEHAVIOUR_PLAN)){step.responseEventId=UUID.fromString(event.path("id").asText());step.responsePayload=event.path("payload").asText();}
                        step.gameAfter=CareGame.state(((TaskPolicy)saved.getCurrentState().ownPolicy()).storage()).toString();step.committedAt=StudyTurn.now();step.status=StudyArenaStep.Status.COMMITTED;
                        run.status=StudyArenaCase.Status.AWAITING_DELIVERY;steps.saveAndFlush(step);cases.saveAndFlush(run);
                        var data=json.createObjectNode();data.put("entryId",entry.id.toString());data.put("caseId",run.id.toString());data.put("stepId",step.id.toString());
                        data.put("stepNumber",step.stepNumber);
                        data.set("publicStateBefore",recorder.parse(run.resident));
                        data.set("action",recorder.parse(step.action));data.set("input",json.valueToTree(new EventRequest(step.inputType,"arena-resident",Event.KIND_OBSERVATION,step.inputPayload)));
                        data.set("events",events);data.set("gameBefore",recorder.parse(step.gameBefore));data.set("gameAfter",recorder.parse(step.gameAfter));
                        recorder.append(entry.attemptId,"arena-step:"+step.id,"ARENA_STEP",data);
                        var plan=plan(step);if(plan.path("speech").asText().isBlank()&&!plan.has("nonVerbal"))completeDelivery(entry,run,step,new Delivery(null,true,"NO_OUTPUT",null,RENDERING));
                        return saved;
                    })).orElseThrow(()->new IllegalStateException("Arena agent unavailable"));
            }catch(RuntimeException failure){tx.executeWithoutResult(status->{
                var run=cases.findById(caseId).orElse(null);if(run==null)return;
                var entry=entries.findById(run.entryId).orElse(null);if(entry==null)return;
                attempts.lockById(entry.attemptId).orElseThrow();db.refresh(run);var step=steps.findById(claim.stepId()).orElseThrow();
                if(step.status==StudyArenaStep.Status.PENDING)interrupt(entry,run,step,"INFERENCE_INTERRUPTED");
            });}
        }
        return tx.execute(status->{var step=steps.findById(claim.stepId()).orElseThrow(()->failure(HttpStatus.NOT_FOUND,"Arena step erased"));lockAuthority(cases.findById(step.caseId).orElseThrow());return stepView(step);});
    }
    private JsonObject observation(StudyArenaCase run,ch.zhaw.prometheus.model.Storage storage,ArenaResident.Action action){
        var value=new JsonObject();value.addProperty("source","study.arena.resident");value.addProperty("simulation",true);value.addProperty("arenaCase",run.id.toString());
        value.addProperty("ts",Instant.now().plusMillis(1).toString());value.addProperty("confidence",.99);
        var scope=StudySigns.scope(storage);
        if(action.kind()==ArenaResident.Kind.RELEASE){value.addProperty("handPresent",false);value.addProperty("neutralFrames",2);value.addProperty("humanCount",1);value.add("emotion",JsonNull.INSTANCE);
            value.add("signContext",scope==null?JsonNull.INSTANCE:scope.get("context"));
        }else{
            var captured=action.kind()==ArenaResident.Kind.HOLD&&storage.containsKey(StudySigns.KEY)?storage.get(StudySigns.KEY).getAsJsonObject().getAsJsonObject("lastObservation"):scope;
            for(String field:List.of("mode","revision","round","captureId"))value.add(field,captured==null?JsonNull.INSTANCE:captured.get(field));
            value.addProperty("sign",action.value());value.addProperty("stabilityFrames",3);value.addProperty("observationId",UUID.randomUUID().toString());
        }return value;
    }
    public RenderLease beginRender(UUID stepId,UUID owner){return tx.execute(status->{
        if(owner==null)throw failure(HttpStatus.BAD_REQUEST,"Renderer identity required");var step=steps.findById(stepId).orElseThrow(()->failure(HttpStatus.NOT_FOUND,"Unknown arena step"));
        var run=cases.findById(step.caseId).orElseThrow();var entry=lockAuthority(run);db.refresh(step);
        if(step.status==StudyArenaStep.Status.REPORTED)return new RenderLease(false,stepView(step));
        if(step.status!=StudyArenaStep.Status.COMMITTED)throw failure(HttpStatus.CONFLICT,"No committed output to render");
        boolean fresh=step.renderOwner==null;
        if(fresh){step.renderOwner=owner;step.renderStartedAt=StudyTurn.now();steps.saveAndFlush(step);
            recorder.append(entry.attemptId,"arena-render:"+step.id,"ARENA_RENDER_BEGIN",json.createObjectNode().put("stepId",step.id.toString()).put("owner",owner.toString()).put("renderer",RENDERING));}
        return new RenderLease(fresh,stepView(step));
    });}
    public StepView deliver(UUID stepId,Delivery report){return tx.execute(status->{
        var step=steps.findById(stepId).orElseThrow(()->failure(HttpStatus.NOT_FOUND,"Unknown arena step"));var run=cases.findById(step.caseId).orElseThrow();var entry=lockAuthority(run);db.refresh(step);
        if(step.status==StudyArenaStep.Status.REPORTED){if(!Objects.equals(step.delivery,write(report)))throw failure(HttpStatus.CONFLICT,"Arena delivery already saved");return stepView(step);}
        if(step.status!=StudyArenaStep.Status.COMMITTED||report==null||step.renderOwner==null||!step.renderOwner.equals(report.owner())||!RENDERING.equals(report.rendererProfile())
                ||!Set.of("OBSERVED","LOST_CAPTURE").contains(Objects.toString(report.capture(),"")))throw failure(HttpStatus.CONFLICT,"Invalid renderer lease/report");
        if(report.movement()!=null){StudyEvidence.validateMovement(report.movement());
            if(!"OBSERVED".equals(report.capture())||java.time.Duration.between(Instant.parse(report.movement().startedAt()),Instant.parse(report.movement().endedAt())).toMillis()>3000)
                throw failure(HttpStatus.CONFLICT,"Movement must be observed within the acknowledgement window");
            if(!Objects.equals(step.responseEventId,report.movement().eventId())||!plan(step).at("/nonVerbal/gesture").asText().equals(report.movement().gesture())
                    ||report.movement().viewportWidth()!=1366||report.movement().viewportHeight()!=768)throw failure(HttpStatus.CONFLICT,"Arena rendering conditions differ");}
        completeDelivery(entry,run,step,report);return stepView(step);
    });}
    private void completeDelivery(StudyArenaEntry entry,StudyArenaCase run,StudyArenaStep step,Delivery delivery){
        step.delivery=write(delivery);step.deliveredAt=StudyTurn.now();step.status=StudyArenaStep.Status.REPORTED;
        var data=json.valueToTree(delivery);var record=json.createObjectNode();record.put("entryId",entry.id.toString());record.put("caseId",run.id.toString());record.put("stepId",step.id.toString());
        if(step.responseEventId!=null)record.put("eventId",step.responseEventId.toString());record.set("delivery",data);
        if(read(step.action,ArenaResident.Action.class).value().equals("Stop playing")&&step.renderStartedAt!=null)
            record.put("stopWindowMs","OBSERVED".equals(delivery.capture())?Math.min(500,Duration.between(step.renderStartedAt,StudyTurn.now()).toMillis()):0);
        recorder.append(entry.attemptId,"arena-delivery:"+step.id,"ARENA_DELIVERY",record);
        if(!delivery.textVisible()){run.status=StudyArenaCase.Status.INTERRUPTED;run.reason="TEXT_DELIVERY_MISSING";}
        else{
            String movement=delivery.movement()==null?"NO_CAPTURE":delivery.movement().disposition();
            var state=ArenaResident.observe(read(run.resident,ArenaResident.State.class),read(step.action,ArenaResident.Action.class),new ArenaResident.Observation(plan(step).path("speech").asText(),movement));
            run.resident=write(state);run.nextStep++;var next=ArenaResident.next(state);
            run.status=next.kind()==ArenaResident.Kind.FINISH?(next.value().equals("RESIDENT_BOUND")?StudyArenaCase.Status.INTERRUPTED:StudyArenaCase.Status.COMPLETE):StudyArenaCase.Status.READY;
            if(next.kind()==ArenaResident.Kind.FINISH)run.reason=next.value();
        }
        if(Set.of(StudyArenaCase.Status.COMPLETE,StudyArenaCase.Status.INTERRUPTED).contains(run.status)){run.finishedAt=StudyTurn.now();
            var finished=json.createObjectNode();finished.put("entryId",entry.id.toString());finished.set("case",json.valueToTree(caseView(run)));finished.set("resident",recorder.parse(run.resident));
            recorder.append(entry.attemptId,"arena-finish:"+run.id,"ARENA_CASE_FINISHED",finished);}
        steps.saveAndFlush(step);cases.saveAndFlush(run);
        if(run.finishedAt!=null)results.recordResults(entry.attemptId);
    }
    private void interrupt(StudyArenaEntry entry,StudyArenaCase run,StudyArenaStep step,String reason){
        step.status=StudyArenaStep.Status.UNCERTAIN;step.reason=reason;run.status=StudyArenaCase.Status.INTERRUPTED;run.reason=reason;run.finishedAt=StudyTurn.now();
        steps.saveAndFlush(step);cases.saveAndFlush(run);recorder.append(entry.attemptId,"arena-interrupted:"+step.id,"ARENA_INTERRUPTED",json.createObjectNode().put("stepId",step.id.toString()).put("caseId",run.id.toString()).put("reason",reason));
    }
    public CaseView rerun(UUID caseId,UUID requestId){return tx.execute(status->{
        var run=cases.findById(caseId).orElseThrow(()->failure(HttpStatus.NOT_FOUND,"Unknown arena case"));var entry=lockAuthority(run);
        if(requestId==null)throw failure(HttpStatus.BAD_REQUEST,"Rerun identity required");
        for(var existing:cases.findByEntryIdOrderByCreatedAt(entry.id))if(requestId.equals(existing.rerunRequest))return caseView(existing);
        if(run.status!=StudyArenaCase.Status.INTERRUPTED||run.runNumber>=2||cases.findByEntryIdOrderByCreatedAt(entry.id).stream().anyMatch(c->caseId.equals(c.rerunOf)))throw failure(HttpStatus.CONFLICT,"Only an interrupted current case may be rerun");
        return caseView(createCase(entry,run.encounter,run.caseName,run.seed,run,requestId));
    });}
    public List<StepView> replay(String token,UUID caseId){return tx.execute(status->{var attempt=sessions.require(token,false);StudyArenaAccess.requireLocked(attempt);
        var run=cases.findById(caseId).orElseThrow(()->failure(HttpStatus.NOT_FOUND,"Unknown arena case"));var entry=entries.findById(run.entryId).orElseThrow();
        if(entry.ordinal==0||!entry.attemptId.equals(attempt.id))throw failure(HttpStatus.NOT_FOUND,"Unknown arena case");return steps.findByCaseIdOrderByStepNumber(caseId).stream().map(this::stepView).toList();});}
    private EntryView view(StudyArenaEntry e){var all=cases.findByEntryIdOrderByCreatedAt(e.id);var latest=new HashMap<String,StudyArenaCase>();
        for(var c:all){String key=c.encounter+":"+c.caseName;if(!latest.containsKey(key)||latest.get(key).runNumber<c.runNumber)latest.put(key,c);}
        String status=latest.size()==ArenaResident.rounds(e.level).size()&&latest.values().stream().allMatch(c->c.status==StudyArenaCase.Status.COMPLETE)?"COMPLETE":latest.values().stream().anyMatch(c->c.status==StudyArenaCase.Status.INTERRUPTED)?"INCOMPLETE":"RUNNING";
        return new EntryView(e.id,e.ordinal,e.predecessorId,e.primaryFreezeId,e.postLockId,e.acceptanceId,e.revision,e.level,e.challengePack,e.rubricVersion,status,recorder.parse(e.specification),all.stream().map(this::caseView).toList());}
    private Map<String,Object> entryViewData(StudyArenaEntry e){
        var data=new LinkedHashMap<String,Object>();data.put("entryId",e.id);data.put("ordinal",e.ordinal);data.put("predecessorId",e.predecessorId);
        data.put("primaryFreezeId",e.primaryFreezeId);data.put("postLockId",e.postLockId);data.put("postLockedAt",e.postLockedAt);data.put("acceptanceId",e.acceptanceId);data.put("revision",e.revision);
        data.put("level",e.level);data.put("challengePack",e.challengePack);data.put("rubricVersion",e.rubricVersion);data.put("specification",recorder.parse(e.specification));data.put("settings",recorder.parse(e.settings));data.put("settingsHash",e.settingsHash);return data;
    }
    private CaseView caseView(StudyArenaCase c){return new CaseView(c.id,c.encounter,c.caseName,c.runNumber,c.rerunOf,c.status,c.nextStep,c.reason);}
    private StepView stepView(StudyArenaStep s){return new StepView(s.id,s.caseId,s.stepNumber,s.status,read(s.action,ArenaResident.Action.class),s.responseEventId,plan(s),s.renderOwner,s.renderStartedAt,s.delivery==null?null:recorder.parse(s.delivery),s.reason);}
    private JsonNode plan(StudyArenaStep s){return s.responsePayload==null?json.createObjectNode():recorder.parse(s.responsePayload);}
    private String write(Object value){try{return json.writeValueAsString(value);}catch(Exception invalid){throw new IllegalStateException(invalid);}}
    private <T>T read(String value,Class<T> type){try{return json.readValue(value,type);}catch(Exception invalid){throw new IllegalStateException(invalid);}}
}
