package fixtures.gptlive;

import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.web.bind.annotation.*;
import com.google.gson.*;
import ch.zhaw.prometheus.model.policy.PromptMessage;
import ch.zhaw.prometheus.spi.*;
import ch.zhaw.prometheus.spi.live.LiveSessionGateway;

/** Test classpath only: real application/controller/runtime, synthetic providers. */
@TestConfiguration(proxyBeanMethods = false)
public class LiveSmokeConfiguration {
    @Bean @Primary public Provider offlineLiveGateway() { return new Provider(); }
    @Bean @Primary public LiveTranscriptionSessionClient offlineTranscriptionClient(
            OpenAIProperties properties, LiveTranscriptionProviderPayloadBuilder builder) {
        return new LiveTranscriptionSessionClient(properties, builder) {
            @Override public LiveTranscriptionSessionInfo createSession(ch.zhaw.prometheus.application.LiveTranscriptionSettings settings) {
                return new LiveTranscriptionSessionInfo("offline-transcription", MODEL, "https://transcription.invalid/offer");
            }
        };
    }
    @Bean @Primary public LanguageModelGateway offlineLanguageGateway(Provider provider) {
        return new LanguageModelGateway() {
            public String infer(InferenceRequest request) {
                try (var activity = ch.zhaw.prometheus.logging.ActivityTrace.stage("thinking")) {
                provider.inferences.add(request);
                if(provider.studyDelayMillis>0)try{Thread.sleep(provider.studyDelayMillis);}catch(InterruptedException interrupted){Thread.currentThread().interrupt();throw new IllegalStateException(interrupted);}
                var gate = provider.inferenceGate;
                if (gate != null) {
                    try { gate.get(25, TimeUnit.SECONDS); }
                    catch (Exception failure) { throw new IllegalStateException("Synthetic inference failure"); }
                }
                ch.zhaw.prometheus.logging.ActivityTrace.inference(request.requestId(), request.purpose().name(), "fixture-model", "low", 10, 5, 1);
                String prompt = request.messages().stream().map(PromptMessage::getContent).reduce("", (a, b) -> a + "\n" + b);
                if (!provider.studyScript.isEmpty() && prompt.contains("PRIVATE_"))
                    throw new AssertionError("A private study marker entered a fixture provider request");
                if (prompt.contains("CARE_GAME_INPUT:")) {
                    String turn=request.messages().getLast().getContent();
                    if(provider.studyScript.containsKey(turn))return provider.studyScript.get(turn);
                    throw new IllegalStateException("Unscripted care game input");
                }
                if (prompt.contains("You are the Coordination Assistant in an English text-based research study.")) {
                    for(var message:request.messages()){
                        String content=message.getContent();int at=content.lastIndexOf("\n{\"currentUserTurn\":");
                        if(at>=0){var turn=JsonParser.parseString(content.substring(at+1)).getAsJsonObject().get("currentUserTurn").getAsString();
                            if(provider.studyScript.containsKey(turn))return provider.studyScript.get(turn);}
                    }
                    if(!provider.studyScript.isEmpty())throw new IllegalStateException("Unscripted study inference");
                    return provider.studyReply;
                }
                if (provider.directReply != null && request.purpose() != InferencePurpose.DECISION && prompt.contains("DIRECT OUTPUT REQUESTS")) return provider.directReply;
                var data = responseCheckData(request);
                if (data != null) {
                    var result = new JsonObject();
                    for (var field : List.of("responseId", "revision", "segmentId")) result.add(field, data.get(field));
                    String captured = data.get("capturedSpeech").getAsString();
                    result.addProperty("verdict", captured.equals("First fixture observation.") ? "MATCH"
                            : captured.equals("Incorrect fixture observation.") ? "AMBIGUOUS" : "UNRELATED");
                    return result.toString();
                }
                if (request.purpose() == InferencePurpose.EXTRACTION && prompt.contains("Supported trigger fields:")) return """
                        {"operation":"ACTIVATE","task":{"goal":"React to agreed facial feedback","maxActions":5,"rules":[
                         {"eventType":"obs.emotion.face","field":"valence","operator":"lt","value":-0.25,
                          "action":"Offer another brief observation","effect":"ACT","minConfidence":0.6,"samples":1,"cooldownSeconds":3},
                         {"eventType":"obs.emotion.face","field":"valence","operator":"gt","value":0.25,
                          "action":"Finish the agreed task","effect":"COMPLETE","minConfidence":0.6,"samples":1,"cooldownSeconds":3}]},
                         "reply":{"speech":"First fixture observation."}}
                        """;
                if (request.purpose() == InferencePurpose.EXTRACTION && prompt.contains("Supported sensor fields:")
                        && provider.coordinationProposal != null) return provider.coordinationProposal;
                if (request.purpose() == InferencePurpose.EXTRACTION && prompt.contains("Supported sensor fields:")) return """
                        {"operation":"PROPOSE_AND_START","agreement":{"goal":"Offer one fixture observation",
                         "humanRole":"Listen and judge usefulness","agentRole":"Offer one observation",
                         "success":"The visitor finds it useful","questions":[],"checks":[],"dialogueLimit":1,"reactions":null},
                         "reply":{"speech":"First fixture observation."}}
                        """;
                if (request.output() == InferenceRequest.Output.BOOLEAN)
                    return Boolean.toString(prompt.contains("Return true if the person is clearly ready to start a round"));
                if (request.output() == InferenceRequest.Output.TEXT) return "Ready for the next interaction.";
                if (provider.coordinationProposal != null && request.purpose() == InferencePurpose.BEHAVIOUR
                        && prompt.contains("Accepted coordination roles and constraints") && prompt.contains("Offer one welcome"))
                    return "{\"speech\":\"Welcome to the lab.\",\"nonVerbal\":{\"gesture\":\"ACKNOWLEDGE\"}}";
                if (prompt.contains("Produce the current embodiment")) return """
                        {"nonVerbal":{"gesture":"ACKNOWLEDGE","facialExpression":{"type":"attentive","intensity":0.4},
                        "gaze":{"direction":"toward_user","focus":"person"},"motion":{"stillness":0.8,"energy":0.2}},
                        "motion":{"handSign":"paper"},"display":{"text":"Ready"}}
                        """;
                if (prompt.contains("The output must omit speech completely")) return "{\"nonVerbal\":{\"gesture\":\"NONE\"}}";
                return "{\"speech\":\"Ready for the next interaction.\",\"nonVerbal\":{\"gesture\":\"NONE\"}}";
            }
            }
            public String complete(List<PromptMessage> messages) { return "Ready for the next interaction."; }
            public boolean decide(List<PromptMessage> messages) {
                return messages.stream().anyMatch(message -> message.getContent().contains("Return true if the person is clearly ready to start a round"));
            }
            public JsonElement extract(List<PromptMessage> messages) { return new JsonObject(); }
            public JsonElement summarise(List<PromptMessage> messages) { return new JsonObject(); }
            public String summariseOffline(List<PromptMessage> messages) { return "Synthetic summary"; }
        };
    }
    private static JsonObject responseCheckData(InferenceRequest request) {
        if (request.purpose() != InferencePurpose.EXTRACTION || request.output() != InferenceRequest.Output.JSON_OBJECT) return null;
        try {
            var data = JsonParser.parseString(request.messages().getLast().getContent()).getAsJsonObject();
            return data.keySet().containsAll(Set.of("responseId", "revision", "segmentId", "confirmedTaskFacts", "capturedSpeech"))
                    ? data : null;
        } catch (JsonParseException | IllegalStateException notResponseData) { return null; }
    }
    @Bean @Primary public SpeechSynthesisGateway offlineSpeechGateway(Provider provider) {
        return new SpeechSynthesisGateway() {
            public SpeechAudio synthesize(String text, String voice, double speed) { return synthesize(text, voice, speed, SpeechAudioFormat.MP3); }
            public SpeechAudio synthesize(String text, String voice, double speed, SpeechAudioFormat format) {
                provider.tts.incrementAndGet();
                provider.speech.add(new Synthesized(text, voice, speed, format.wireValue()));
                int lead = text.equals("First fixture observation.") ? 18000 : 0; // 750ms: real TTS may begin with silence.
                byte[] pcm = new byte[48000 + lead * 2]; // One second of observable tone, not proof of physical speakers.
                for (int i = lead; i < pcm.length / 2; i++) {
                    short sample = (short) (6000 * Math.sin(2 * Math.PI * 440 * i / 24000));
                    pcm[i * 2] = (byte) sample; pcm[i * 2 + 1] = (byte) (sample >> 8);
                }
                return new SpeechAudio(pcm, format.contentType());
            }
        };
    }
    public record Synthesized(String text, String voice, double speed, String format) {}
    public static final class Provider implements LiveSessionGateway, AutoCloseable {
        public volatile String studyReply="{\"operation\":\"KEEP\",\"agreement\":null,\"reply\":{\"speech\":\"Tell me about your activity.\"}}";
        public volatile String gameReply="{\"kind\":\"QUESTION\",\"words\":\"Is it used indoors?\"}";
        public volatile CompletableFuture<Void> inferenceGate;
        public volatile Map<String,String> studyScript=Map.of();
        public volatile int studyDelayMillis;
        public volatile String coordinationProposal;
        public volatile String directReply;
        public final List<Synthesized> speech = new CopyOnWriteArrayList<>();
        public final Map<String, Call> calls = new ConcurrentHashMap<>();
        public final AtomicInteger tts = new AtomicInteger();
        public final List<InferenceRequest> inferences = new CopyOnWriteArrayList<>();
        private final ScheduledExecutorService audio = Executors.newSingleThreadScheduledExecutor(work -> {
            var thread = new Thread(work, "synthetic-live-audio"); thread.setDaemon(true); return thread;
        });
        public volatile String latest;
        public Session create(Request request) {
            String id = "fixture_" + UUID.randomUUID(); var call = new Call(); call.request = request; call.ttsBefore = tts.get(); calls.put(id, call); latest = id;
            return new Session(id, "v=0 synthetic-answer");
        }
        public Connection attach(String id, Consumer<JsonObject> receive, Runnable disconnected) {
            Call call = calls.get(id); call.receive = receive;
            var started = new JsonObject(); started.addProperty("type", "session.started"); receive.accept(started);
            return new Connection() {
                public boolean isOpen() { return !call.closed; }
                public void close() { call.closed = true; }
                public void send(JsonObject event) {
                    call.sent.add(event.deepCopy()); String type = event.get("type").getAsString();
                    var ack = new JsonObject(); ack.addProperty("type", type.equals("session.close") ? "session.closed"
                        : type.endsWith(".append") ? type + "ed" : type + "d");
                    if (event.has("event_id")) ack.add("client_event_id", event.get("event_id"));
                    if (type.equals("session.thinking.append")) {
                        // The bridge splits large facts and packs small compatible updates.
                        String content = event.get("content").getAsString().replaceAll("Context part \\d+/\\d+:\\n", "");
                        int activity = content.indexOf("CURRENT ACTIVITY DATA");
                        call.activity = activity >= 0 ? content.substring(activity) : call.activity + content;
                        if (call.activity.length() > 8192) call.activity = call.activity.substring(call.activity.length() - 8192);
                    }
                    if (type.equals(call.heldType) && call.ackGate != null && !call.ackGate.isDone()) {
                        call.ackWaiting = true;
                        try { call.ackGate.get(12, TimeUnit.SECONDS); }
                        catch (Exception failure) { throw new IllegalStateException("Synthetic ACK hold failed", failure); }
                        finally { call.ackWaiting = false; }
                    }
                    receive.accept(ack);
                    if (type.equals("session.commentary.append")) {
                        String spoken = event.get("content").getAsString().endsWith("First fixture observation.")
                                || call.activity.contains("Task accepted. Perform the agreed initial verbal action") && call.activity.contains("React to agreed facial feedback")
                                || call.activity.contains("Coordination stage: FINISHING")
                                ? "First fixture observation." : call.activity.contains("Confirmed RPS phase: INTRO")
                                ? "Show one hand. One, two, three." : "The round is ready.";
                        String candidate = call.rejectFirst.compareAndSet(true, false) ? "Incorrect fixture observation." : spoken;
                        audio.schedule(() -> speak(id, "ASSISTANT", candidate, null), 50, TimeUnit.MILLISECONDS);
                    }
                }
            };
        }
        public void hangup(String id) { calls.get(id).closed = true; }
        public void speak(String id, String speaker, String text, String receipt) {
            Call call = calls.get(id); if (call == null || call.closed) throw new IllegalArgumentException("Synthetic call unavailable");
            int sequence = call.sequence.incrementAndGet(); long offset = sequence * 5000L;
            String prefix = "USER".equals(speaker) ? "input" : "output";
            {
                // Model the new utterance's PCM lead-in before its caption. Otherwise an
                // intentional idle interval appears as lost coverage inside the new speech.
                var lead = new JsonObject(); lead.addProperty("type", "session." + prefix + "_audio." + (prefix.equals("input") ? "append" : "delta"));
                lead.addProperty(prefix.equals("input") ? "audio" : "delta", Base64.getEncoder().encodeToString(new byte[4800]));
                lead.addProperty("start_ms", offset - 100); lead.addProperty("end_ms", offset);
                call.receive.accept(lead);
            }
            var transcript = new JsonObject(); transcript.addProperty("type", "session." + prefix + "_transcript.delta");
            transcript.addProperty("event_id", receipt == null ? "fixture_receipt_" + sequence : receipt);
            transcript.addProperty("delta", text); transcript.addProperty("start_ms", offset); transcript.addProperty("end_ms", offset + 500);
            call.captions.add(transcript.deepCopy());
            call.receive.accept(transcript);
            if (prefix.equals("output")) {
                // Cover the spoken media interval too, not only its lead-in and trailing silence.
                byte[] voiced = new byte[24000]; java.util.Arrays.fill(voiced, (byte)64);
                var speech = new JsonObject(); speech.addProperty("type", "session.output_audio.delta");
                speech.addProperty("delta", Base64.getEncoder().encodeToString(voiced));
                speech.addProperty("start_ms", offset); speech.addProperty("end_ms", offset + 500);
                call.receive.accept(speech);
            }
            // Supply measured quiet for the longest supported assistant assembly window.
            // Stopping synthetic PCM at one second would test a coverage gap, not completion.
            for (int i = 1; i <= 30; i++) {
                int chunk = i;
                audio.schedule(() -> {
                    if (call.closed) return;
                    var event = new JsonObject(); event.addProperty("type", "session." + prefix + "_audio." + (prefix.equals("input") ? "append" : "delta"));
                    event.addProperty(prefix.equals("input") ? "audio" : "delta", Base64.getEncoder().encodeToString(new byte[4800]));
                    event.addProperty("start_ms", offset + 500 + (chunk - 1) * 100); event.addProperty("end_ms", offset + 500 + chunk * 100);
                    call.receive.accept(event);
                }, i * 100L, TimeUnit.MILLISECONDS);
            }
        }
        public void close() { audio.shutdownNow(); }
        public static final class Call {
            public volatile CompletableFuture<Void> ackGate;
            public volatile String heldType;
            public volatile boolean ackWaiting;
            public int ttsBefore;
            public volatile Consumer<JsonObject> receive;
            public volatile boolean closed;
            public Request request;
            public volatile String activity = "";
            public final java.util.concurrent.atomic.AtomicBoolean rejectFirst = new java.util.concurrent.atomic.AtomicBoolean();
            public final List<JsonObject> sent = new CopyOnWriteArrayList<>();
            public final List<JsonObject> captions = new CopyOnWriteArrayList<>();
            final AtomicInteger sequence = new AtomicInteger();
        }
    }
    @RestController
    public static final class FixtureApi {
        private final Provider provider;
        private final com.zaxxer.hikari.HikariDataSource pool;
        FixtureApi(Provider provider, com.zaxxer.hikari.HikariDataSource pool) { this.provider = provider; this.pool = pool; }
        @org.springframework.beans.factory.annotation.Autowired
        private ch.zhaw.prometheus.application.study.StudyArena studyArena;
        // Isolated fixture boundary until the post transaction schedules the work itself.
        @PostMapping("/__live-fixture/study-evaluate")
        public Object evaluate(@org.springframework.web.bind.annotation.RequestHeader("X-Prometheus-Study-Token") String token){
            return studyArena.enter(token,java.util.UUID.randomUUID());
        }
        public record StudyReply(String response) {}
        public record StudyScript(Map<String,String> replies,int delayMillis){}
        @PostMapping("/__live-fixture/study-script") public Map<String,Boolean> script(@RequestBody StudyScript script){
            if(script.replies()==null||script.replies().size()>100||script.delayMillis()<0||script.delayMillis()>2000)throw new IllegalArgumentException();
            script.replies().forEach((key,value)->{if(key.length()>2000||value.length()>4096)throw new IllegalArgumentException();JsonParser.parseString(value).getAsJsonObject();});
            provider.studyScript=Map.copyOf(script.replies());provider.studyDelayMillis=script.delayMillis();return Map.of("accepted",true);
        }
        @GetMapping("/__live-fixture/capacity") public Map<String,Object> capacity()throws Exception{
            long questions;
            try(var connection=pool.getConnection();var statement=connection.createStatement();var result=statement.executeQuery("SHOW GLOBAL STATUS LIKE 'Questions'")){result.next();questions=result.getLong(2);}
            var os=(com.sun.management.OperatingSystemMXBean)java.lang.management.ManagementFactory.getOperatingSystemMXBean();
            var runtime=Runtime.getRuntime();var values=new LinkedHashMap<String,Object>();
            values.put("questions",questions);values.put("pool",pool());values.put("processCpuNanos",os.getProcessCpuTime());
            values.put("heapUsed",runtime.totalMemory()-runtime.freeMemory());values.put("heapCommitted",runtime.totalMemory());
            values.put("threads",java.lang.management.ManagementFactory.getThreadMXBean().getThreadCount());
            values.put("providerCalls",provider.inferences.size());return values;
        }
        @PostMapping("/__live-fixture/game-reply") public Map<String,Boolean> gameReply(@RequestBody StudyReply reply) {
            if(reply.response()==null || reply.response().length()>4096) throw new IllegalArgumentException("Invalid game fixture");
            JsonParser.parseString(reply.response()).getAsJsonObject();provider.gameReply=reply.response();return Map.of("accepted",true);
        }
        @PostMapping("/__live-fixture/study-reply") public Map<String,Boolean> studyReply(@RequestBody StudyReply reply) {
            if (reply.response()==null || reply.response().length()>4096) throw new IllegalArgumentException("Invalid study fixture");
            JsonParser.parseString(reply.response()).getAsJsonObject(); provider.studyReply=reply.response(); return Map.of("accepted",true);
        }
        @PostMapping("/__live-fixture/coordination-proposal") public void coordinationProposal(@RequestBody String proposal) {
            provider.coordinationProposal = proposal;
        }
        @DeleteMapping("/__live-fixture/coordination-proposal") public void clearCoordinationProposal() {
            provider.coordinationProposal = null;
        }
        @PostMapping("/__live-fixture/direct-command") public void directCommand(@RequestBody String reply) { provider.directReply = reply; }
        @DeleteMapping("/__live-fixture/direct-command") public void clearDirectCommand() { provider.directReply = null; }
        @GetMapping("/__live-fixture/speech") public List<Synthesized> speech() { return List.copyOf(provider.speech); }
        @PostMapping("/__live-fixture/ack/{id}/{action}") public Map<String, Boolean> ack(
                @PathVariable String id, @PathVariable String action, @RequestBody(required = false) Map<String, String> body) {
            var call = provider.calls.get(id);
            if (action.equals("hold")) {
                call.heldType = body.getOrDefault("type", "session.thinking.append");
                call.ackGate = new CompletableFuture<>();
            } else if (action.equals("release")) {
                if (call.ackGate != null) call.ackGate.complete(null);
            } else throw new IllegalArgumentException("Unknown ACK control");
            return Map.of("accepted", true);
        }
        @GetMapping("/__live-fixture/ack/{id}") public Map<String, Boolean> ackState(@PathVariable String id) {
            return Map.of("waiting", provider.calls.get(id).ackWaiting);
        }
        @GetMapping("/__live-fixture/inference") public Map<String, Object> inference() {
            return Map.of("count", provider.inferences.size(), "held", provider.inferenceGate != null && !provider.inferenceGate.isDone());
        }
        @PostMapping("/__live-fixture/inference/{action}") public Map<String, Boolean> inference(@PathVariable String action) {
            switch (action) {
                case "hold" -> provider.inferenceGate = new CompletableFuture<>();
                case "release" -> provider.inferenceGate.complete(null);
                case "fail" -> provider.inferenceGate.completeExceptionally(new IllegalStateException("Synthetic failure"));
                case "clear" -> { if (provider.inferenceGate != null) provider.inferenceGate.complete(null); provider.inferenceGate = null; }
                default -> throw new IllegalArgumentException("Unknown fixture control");
            }
            return Map.of("accepted", true);
        }
        @PostMapping("/__live-fixture/usage/{id}") public Map<String, Boolean> usage(@PathVariable String id) {
            var event = new JsonObject(); event.addProperty("type", "session.usage.updated");
            var usage = new JsonObject(); usage.addProperty("seconds", 12.5); event.add("usage", usage);
            var context = new JsonObject(); context.addProperty("usage_ratio", .4); event.add("context_window", context);
            provider.calls.get(id).receive.accept(event); return Map.of("accepted", true);
        }
        @GetMapping("/__live-fixture/pool") public Map<String, Integer> pool() {
            var metrics = pool.getHikariPoolMXBean();
            return Map.of("active", metrics.getActiveConnections(), "waiting", metrics.getThreadsAwaitingConnection(),
                    "maximum", pool.getMaximumPoolSize());
        }
        public record Speech(String speaker, String text, String receipt) {}
        @PostMapping("/__live-fixture/event/{id}") public void event(@PathVariable String id, @RequestBody String event) {
            provider.calls.get(id).receive.accept(com.google.gson.JsonParser.parseString(event).getAsJsonObject());
        }
        @PostMapping("/__live-fixture/reject-first/{id}") public Map<String, Boolean> rejectFirst(@PathVariable String id) {
            provider.calls.get(id).rejectFirst.set(true); return Map.of("accepted", true);
        }
        @PostMapping("/__live-fixture/speak/{id}") public Map<String, Boolean> speak(@PathVariable String id, @RequestBody Speech speech) {
            provider.speak(id, speech.speaker(), speech.text(), speech.receipt()); return Map.of("accepted", true);
        }
        @GetMapping("/__live-fixture/latest") public Map<String, Object> latest() {
            var call = provider.latest == null ? null : provider.calls.get(provider.latest);
            return Map.of("providerId", provider.latest == null ? "" : provider.latest, "ttsCalls", provider.tts.get() - (call == null ? 0 : call.ttsBefore),
                "commands", call == null ? List.of() : call.sent.stream().map(JsonObject::toString).toList(),
                "captions", call == null ? List.of() : call.captions.stream().map(JsonObject::toString).toList(),
                "instructions", call == null ? "" : call.request.instructions(),
                "behaviourContext", provider.inferences.stream().filter(r -> r.purpose() == InferencePurpose.BEHAVIOUR)
                    .reduce((a, b) -> b).map(r -> r.messages().toString()).orElse(""),
                "input", call == null ? "" : call.request.input().toString());
        }
    }
}
