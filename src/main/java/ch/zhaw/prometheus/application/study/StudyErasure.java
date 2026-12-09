package ch.zhaw.prometheus.application.study;

import java.util.*;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.*;
import ch.zhaw.prometheus.logging.AgentBehaviourBroadcaster;
import ch.zhaw.prometheus.repositories.AgentRepository;

/** A logical participant session includes all replacement attempts. */
@Service
public class StudyErasure {
    private final StudyCohortRepository cohorts;
    private final StudyAttemptRepository attempts;
    private final StudyBatchRepository batches;
    private final EntityManager db;
    private final AgentRepository agents;
    private final StudyAdmission admission;
    private final StudyAgentRegistry ownership;
    private final AgentBehaviourBroadcaster streams;

    public StudyErasure(StudyCohortRepository cohorts,StudyAttemptRepository attempts,StudyBatchRepository batches,
                        EntityManager db,AgentRepository agents,StudyAdmission admission,
                        StudyAgentRegistry ownership,AgentBehaviourBroadcaster streams) {
        this.cohorts=cohorts;this.attempts=attempts;this.batches=batches;this.db=db;
        this.agents=agents;this.admission=admission;this.ownership=ownership;this.streams=streams;
    }

    @Transactional
    public void session(UUID attemptId) {
        var membership=attempts.membership(attemptId).orElse(null);
        if(membership==null)return;
        if(membership.getCohort()!=null && cohorts.lock(membership.getCohort()).isEmpty())return;
        var root=attempts.lockRoot(membership.getParticipant()).orElse(null);
        if(root==null)return;
        for(UUID batchId:batches.containing(root.id.toString())) {
            var batch=batches.lock(batchId).orElseThrow();
            batch.attemptIds=String.join(",",Arrays.stream(batch.attemptIds.split(","))
                    .filter(id->!id.equals(root.id.toString())).toList());
        }
        eraseFamily(membership.getParticipant());
    }

    @Transactional
    public void cohort(UUID cohortId) {
        var cohort=cohorts.lock(cohortId).orElse(null);
        if(cohort==null)return;
        for(UUID id:attempts.cohortRoots(cohortId)) {
            var root=attempts.lockById(id).orElseThrow();
            eraseFamily(root.participantId==null?root.id:root.participantId);
        }
        batches.deleteByCohortId(cohortId);
        db.createQuery("delete from StudyAllocation a where a.id like :prefix")
                .setParameter("prefix","workflow:"+cohortId+":%").executeUpdate();
        cohorts.delete(cohort);
    }

    private void eraseFamily(UUID participant) {
        // Participant writes (including late inference results) must lock the attempt before they can commit.
        var family=attempts.lockFamily(participant);
        var ids=family.stream().map(a->a.id).toList();
        var arenaAgents=db.createQuery("select c.agentId from StudyArenaCase c, StudyArenaEntry e where c.entryId=e.id and e.attemptId in :ids",UUID.class).setParameter("ids",ids).getResultList();
        db.createQuery("delete from StudyArenaStep s where s.caseId in (select c.id from StudyArenaCase c, StudyArenaEntry e where c.entryId=e.id and e.attemptId in :ids)").setParameter("ids",ids).executeUpdate();
        db.createQuery("delete from StudyArenaCase c where c.entryId in (select e.id from StudyArenaEntry e where e.attemptId in :ids)").setParameter("ids",ids).executeUpdate();
        db.createQuery("delete from StudyArenaEntry e where e.attemptId in :ids").setParameter("ids",ids).executeUpdate();
        arenaAgents.forEach(agents::deleteById);
        db.createQuery("delete from StudyTurn t where t.attemptId in :ids").setParameter("ids",ids).executeUpdate();
        db.createQuery("delete from StudyForm f where f.attemptId in :ids").setParameter("ids",ids).executeUpdate();
        db.createQuery("delete from StudyRecord r where r.attemptId in :ids").setParameter("ids",ids).executeUpdate();
        for(var attempt:family) {
            if(attempt.agentId!=null)agents.deleteById(attempt.agentId);
            attempts.delete(attempt);
        }
        db.flush();
        var agentIds=new ArrayList<>(family.stream().map(a->a.agentId).filter(Objects::nonNull).toList());agentIds.addAll(arenaAgents);
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization(){
            @Override public void afterCommit(){
                ids.forEach(admission::release);
                for(var agentId:agentIds){streams.closeStreams(agentId);ownership.forget(agentId);}
            }
        });
    }
}
