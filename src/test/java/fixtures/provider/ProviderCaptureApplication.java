package fixtures.provider;

import java.lang.reflect.*;
import java.nio.file.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.context.annotation.*;
import ch.zhaw.prometheus.spi.LanguageModelGateway;
import ch.zhaw.prometheus.spi.SpeechSynthesisGateway;
import ch.zhaw.prometheus.spi.live.LiveSessionGateway;
import ch.zhaw.prometheus.logging.LatencyTrace;
import com.google.gson.*;

/** Local acceptance only. Synthetic provider evidence never enters production logs. */
public final class ProviderCaptureApplication {
    public static void main(String[] args) {
        new org.springframework.boot.SpringApplication(ch.zhaw.prometheus.PrometheusApplication.class, Capture.class).run(args);
    }
    @Configuration(proxyBeanMethods = false)
    static class Capture {
        @Bean static BeanPostProcessor providerRecorder() {
            int maxRequests = Integer.parseInt(System.getenv().getOrDefault("PROMETHEUS_PROVIDER_MAX_REQUESTS", "60"));
            long maxTokens = Long.parseLong(System.getenv().getOrDefault("PROMETHEUS_PROVIDER_MAX_TOKENS", "1000000"));
            int maxSessions = Integer.parseInt(System.getenv().getOrDefault("PROMETHEUS_PROVIDER_MAX_SESSIONS", "1"));
            return recorder(Path.of(System.getenv("PROMETHEUS_PROVIDER_ARTIFACT")), maxRequests, maxTokens, maxSessions,
                    Integer.parseInt(System.getenv().getOrDefault("PROMETHEUS_PROVIDER_MAX_SPEECH_CALLS", "12")));
        }
        static BeanPostProcessor recorder(Path output, int maxRequests, long maxTokens, int maxSessions) {
            return recorder(output, maxRequests, maxTokens, maxSessions, 12);
        }
        static BeanPostProcessor recorder(Path output, int maxRequests, long maxTokens, int maxSessions, int maxSpeechCalls) {
            var count = new AtomicInteger();
            var sessions = new AtomicInteger(); var tokens = new AtomicLong();
            var speechCalls = new AtomicInteger(); var speechCharacters = new AtomicInteger();
            boolean studyBounded = "true".equals(System.getenv("PROMETHEUS_PROVIDER_STUDY_BOUNDED"));
            long started = System.nanoTime();
            return new BeanPostProcessor() {
                @Override public Object postProcessAfterInitialization(Object bean, String name) {
                    if (bean instanceof ch.zhaw.prometheus.spi.LiveTranscriptionSessionClient) {
                        var proxy = new org.springframework.aop.framework.ProxyFactory(bean);
                        proxy.setProxyTargetClass(true);
                        proxy.addAdvice((org.aopalliance.intercept.MethodInterceptor) invocation -> {
                            if (invocation.getMethod().getName().equals("createSession") && sessions.incrementAndGet() > maxSessions)
                                throw new IllegalStateException("Provider session budget exhausted");
                            return invocation.proceed();
                        });
                        return proxy.getProxy();
                    }
                    if (bean instanceof SpeechSynthesisGateway) return Proxy.newProxyInstance(bean.getClass().getClassLoader(),
                            new Class<?>[]{SpeechSynthesisGateway.class}, (proxy, method, args) -> {
                                if (!method.getName().equals("synthesize")) return method.invoke(bean, args);
                                int call = speechCalls.incrementAndGet(), characters = speechCharacters.addAndGet(((String) args[0]).length());
                                if (call > maxSpeechCalls || characters > 6000) throw new IllegalStateException("Output Speech journey budget exhausted");
                                var record = new JsonObject(); record.addProperty("call", call); record.addProperty("characters", ((String) args[0]).length());
                                record.addProperty("cumulativeCharacters", characters); record.addProperty("voice", (String) args[1]);
                                try { return method.invoke(bean, args); }
                                catch (InvocationTargetException failure) { record.addProperty("failureType", failure.getCause().getClass().getSimpleName()); throw failure.getCause(); }
                                finally { synchronized (speechCalls) { Files.writeString(output.resolveSibling("speech-provider.jsonl"),
                                        record + System.lineSeparator(), StandardOpenOption.CREATE, StandardOpenOption.APPEND); } }
                            });
                    if (bean instanceof LiveSessionGateway) return Proxy.newProxyInstance(bean.getClass().getClassLoader(),
                            new Class<?>[]{LiveSessionGateway.class}, (proxy, method, args) -> {
                                if (method.getName().equals("create") && sessions.incrementAndGet() > maxSessions)
                                    throw new IllegalStateException("Provider session budget exhausted");
                                try { return method.invoke(bean, args); }
                                catch (InvocationTargetException failure) { throw failure.getCause(); }
                            });
                    if (!(bean instanceof LanguageModelGateway)) return bean;
                    return Proxy.newProxyInstance(bean.getClass().getClassLoader(), new Class<?>[]{LanguageModelGateway.class}, (proxy, method, args) -> {
                        boolean inference = java.util.Set.of("infer", "complete", "decide", "extract", "summarise", "summariseOffline").contains(method.getName());
                        // Reserve conservative UTF-8 input bytes and the capped output before billing.
                        if (inference && studyBounded && (System.nanoTime()-started > java.time.Duration.ofMinutes(10).toNanos()
                                || tokens.get()+new Gson().toJson(args).getBytes(java.nio.charset.StandardCharsets.UTF_8).length+2048 > maxTokens))
                            throw new IllegalStateException("Study provider time/token reservation exhausted");
                        if (inference && (count.incrementAndGet() > maxRequests || tokens.get() >= maxTokens))
                            throw new IllegalStateException("Provider journey request/token budget exhausted");
                        if (inference && new Gson().toJson(args).getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 80000)
                            throw new IllegalStateException("Provider request input budget exhausted");
                        var record = new JsonObject();
                        try (var trace = inference ? new LatencyTrace(null, ignored -> {}) : null) {
                            try {
                                Object result = method.invoke(bean, args);
                                if (inference) record.add("result", new Gson().toJsonTree(result));
                                return result;
                            } catch (InvocationTargetException failure) {
                                record.addProperty("failureType", failure.getCause().getClass().getSimpleName());
                                String message=failure.getCause().getMessage();
                                if(message!=null && message.matches("Inference provider returned HTTP [0-9]{3}.*"))
                                    record.addProperty("failureStatus",message.substring(0,"Inference provider returned HTTP 000".length()));
                                throw failure.getCause();
                            } finally {
                                if (inference) {
                                    record.addProperty("method", method.getName()); record.add("request", new Gson().toJsonTree(args));
                                    var timing = JsonParser.parseString(new String(java.util.Base64.getDecoder().decode(LatencyTrace.responseHeader()), java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
                                    record.add("timing", timing);
                                    long used=0;
                                    for (var item : timing.getAsJsonArray("spans")) {
                                        var span = item.getAsJsonObject();
                                        for (String key : java.util.List.of("promptTokens", "completionTokens"))
                                            if (span.has(key)) used+=span.get(key).getAsLong();
                                    }
                                    if(studyBounded && used==0)used=new Gson().toJson(args).getBytes(java.nio.charset.StandardCharsets.UTF_8).length+2048;
                                    tokens.addAndGet(used);
                                    record.addProperty("cumulativeTokens", tokens.get());
                                    synchronized (count) { Files.writeString(output, record + System.lineSeparator(), StandardOpenOption.CREATE, StandardOpenOption.APPEND); }
                                }
                            }
                        }
                    });
                }
            };
        }
    }
}
