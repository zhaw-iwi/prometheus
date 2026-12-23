package ch.zhaw.prometheus.application.study;

import java.net.http.HttpHeaders;
import java.util.UUID;
import javax.sql.DataSource;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import com.zaxxer.hikari.HikariDataSource;
import ch.zhaw.prometheus.spi.OpenAILanguageModelGateway;

/** Aggregate process counters for the dedicated synthetic host. No event or participant identities. */
@Component
@ConditionalOnProperty(name="prometheus.study.qualification",havingValue="true")
public final class StudyQualification implements OpenAILanguageModelGateway.UsageObserver {
    private final UUID boot=UUID.randomUUID();
    private final HikariDataSource pool;
    private final StudyAdmission admission;
    private long calls,finished,failures,missing,inputTokens,outputTokens;
    private Long requestsLimit,tokensLimit,requestsLeft,tokensLeft;

    public StudyQualification(DataSource source,StudyAdmission admission){
        this.pool=(HikariDataSource)source;
        this.admission=admission;
    }

    @Override public synchronized void beforeSend(int inputBytes){
        if(inputBytes>80000)throw new IllegalStateException("Synthetic provider input limit exceeded");
        calls++;
    }
    private static Long limit(HttpHeaders headers,String field){
        if(headers==null)return null;
        return headers.firstValue("x-ratelimit-"+field).filter(s->s.matches("[0-9]{1,18}")).map(Long::valueOf).orElse(null);
    }
    @Override public synchronized void completed(boolean success,Integer input,Integer output,HttpHeaders headers){
        finished++;
        if(!success)failures++;
        if(input==null||output==null)missing++;
        if(input!=null)inputTokens+=input;
        if(output!=null)outputTokens+=output;
        requestsLimit=limit(headers,"limit-requests");
        tokensLimit=limit(headers,"limit-tokens");
        requestsLeft=limit(headers,"remaining-requests");
        tokensLeft=limit(headers,"remaining-tokens");
    }

    public record Snapshot(UUID boot,String materials,StudyAdmission.Status admission,int active,int waiting,int maximum,
                           long calls,long finished,long failures,long missing,long inputTokens,long outputTokens,
                           Long requestsLimit,Long tokensLimit,Long requestsLeft,Long tokensLeft){}

    public synchronized Snapshot snapshot(){
        var metrics=pool.getHikariPoolMXBean();
        return new Snapshot(boot,StudyMaterials.VERSION,admission.status(),metrics.getActiveConnections(),
                metrics.getThreadsAwaitingConnection(),pool.getMaximumPoolSize(),calls,finished,failures,missing,
                inputTokens,outputTokens,requestsLimit,tokensLimit,requestsLeft,tokensLeft);
    }
}
