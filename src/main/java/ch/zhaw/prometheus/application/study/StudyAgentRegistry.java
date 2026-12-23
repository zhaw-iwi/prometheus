package ch.zhaw.prometheus.application.study;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.*;

/** Single-process ownership index. Agent IDs are new and never rebound to an ordinary agent. */
@Component
public class StudyAgentRegistry {
    private final Set<UUID> privateAgents=ConcurrentHashMap.newKeySet();
    public StudyAgentRegistry(StudyAttemptRepository attempts,StudyArenaCaseRepository arena){privateAgents.addAll(attempts.agentIds());privateAgents.addAll(arena.agentIds());}
    public boolean contains(UUID id){return privateAgents.contains(id);}
    void forget(UUID id){privateAgents.remove(id);}
    public Set<UUID> ids(){return Set.copyOf(privateAgents);}
    // InnoDB can take conflicting gap locks when several new graphs insert their
    // policies and transitions. Serialize only graph provisioning through commit.
    private final ReentrantLock creation=new ReentrantLock(true);
    void beginCreation(){
        if(!TransactionSynchronizationManager.isActualTransactionActive()||!TransactionSynchronizationManager.isSynchronizationActive())
            throw new IllegalStateException("Agent creation requires a transaction");
        if(creation.isHeldByCurrentThread())return;
        creation.lock();
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization(){
            @Override public void afterCompletion(int status){creation.unlock();}
        });
    }
    void provision(UUID id){
        if(!TransactionSynchronizationManager.isActualTransactionActive())throw new IllegalStateException("Ownership requires the provisioning transaction");
        // Deny before commit/publication, including concurrent ordinary requests.
        privateAgents.add(id);
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization(){
            @Override public void afterCompletion(int status){if(status==STATUS_ROLLED_BACK)privateAgents.remove(id);}
        });
    }
}
