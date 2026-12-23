package ch.zhaw.prometheus.application.study;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import java.net.http.HttpHeaders;
import java.util.*;
import com.zaxxer.hikari.*;
import org.junit.jupiter.api.Test;

class StudyQualificationTest {
    @Test void onlyCountsBoundedCallsAndToleratesMissingUsage(){
        var pool=mock(HikariDataSource.class);
        when(pool.getHikariPoolMXBean()).thenReturn(mock(HikariPoolMXBean.class));
        var meter=new StudyQualification(pool,new StudyAdmission(4,120));
        assertThrows(IllegalStateException.class,()->meter.beforeSend(80001));
        meter.beforeSend(80000);
        meter.completed(true,17,9,HttpHeaders.of(Map.of("X-RateLimit-Limit-Requests",List.of("300"),
                "x-ratelimit-remaining-tokens",List.of("unknown")),(key,value)->true));
        var first=meter.snapshot();
        assertEquals(1,first.calls());assertEquals(300,first.requestsLimit());assertNull(first.tokensLeft());
        meter.beforeSend(100);meter.completed(false,null,null,null);
        var last=meter.snapshot();
        assertEquals(first.boot(),last.boot());assertEquals(2,last.finished());assertEquals(1,last.missing());
        assertEquals(1,last.failures());assertEquals(17,last.inputTokens());assertEquals(9,last.outputTokens());
    }
}
