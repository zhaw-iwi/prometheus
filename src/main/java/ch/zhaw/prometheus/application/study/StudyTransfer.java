package ch.zhaw.prometheus.application.study;

import java.util.*;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.*;

/** Comparison uses only the first measured submission and a matched first acceptance. */
final class StudyTransfer {
    private StudyTransfer(){}
    static ObjectNode compare(List<JsonNode> records,JsonNode freeze,JsonNode session,JsonNode arena,JsonNode history){
        var result=JsonNodeFactory.instance.objectNode();
        var matches=result.putArray("encounters");
        var overlap=result.putArray("rehearsedOperations");
        var used=new TreeSet<String>();
        for(var c:history.path("commitments"))c.path("firstObservation").fieldNames().forEachRemaining(used::add);
        used.forEach(overlap::add);
        var first=history.path("commitments").path(0);
        result.set("firstAcceptanceId",first.path("acceptanceId"));
        result.set("finalAcceptanceId",history.path("finalAcceptanceId"));
        var measured=arena.path(0);
        if(!measured.isObject())return result.put("status","NO_ENTRY");
        if(measured.path("ordinal").asInt()!=1||!measured.path("primaryFreezeId").equals(freeze.path("id"))
                ||!measured.path("acceptanceId").equals(history.path("finalAcceptanceId"))
                ||!measured.path("postLockId").equals(session.path("postLockId"))||!first.hasNonNull("acceptanceId"))
            return result.put("status","UNMATCHED");
        result.set("measuredEntryId",measured.path("entryId"));
        var changed=result.putArray("changedTerms");
        var terms=freeze.at("/data/configuration/accepted/agreement/activity");
        for(String key:StudyHistory.TERMS)if(!first.path("terms").path(key).equals(terms.path(key)))changed.add(key);
        if(!session.path("compareFirst").asBoolean())return result.put("status","DECLINED");
        JsonNode baseline=measured;
        if(!changed.isEmpty()){
            var privateEntry=records.stream().filter(r->"ARENA_COMPARISON".equals(r.path("kind").asText())).findFirst();
            if(privateEntry.isEmpty())return result.put("status","NOT_RUN");
            var entry=privateEntry.get().path("data");
            if(!session.path("compareFirst").asBoolean()||!entry.path("acceptanceId").equals(first.path("acceptanceId"))
                    ||!entry.at("/specification/activity").equals(first.path("terms"))
                    ||!entry.path("predecessorId").equals(measured.path("entryId")))
                return result.put("status","UNMATCHED");
            for(String key:List.of("level","settingsHash","challengePack","rubricVersion","primaryFreezeId","postLockId"))
                if(!entry.hasNonNull(key)||!entry.path(key).equals(measured.path(key)))return result.put("status","UNMATCHED");
            var seeds=seeds(records,entry);
            if(seeds.size()!=ArenaResident.rounds(entry.path("level").asText()).size()||!seeds.equals(seeds(records,measured)))return result.put("status","UNMATCHED");
            baseline=ArenaScoring.score(privateEntry.get(),records,false);
            result.set("privateScore",baseline);
        }
        for(int i=0;i<measured.path("encounters").size();i++){
            var before=baseline.path("encounters").path(i);var after=measured.path("encounters").path(i);
            boolean complete="COMPLETE".equals(before.path("status").asText())&&"COMPLETE".equals(after.path("status").asText());
            int delta=after.path("earned").asInt()-before.path("earned").asInt();
            var row=matches.addObject();row.set("id",after.path("id"));
            row.set("first",before.path("earned"));row.set("last",after.path("earned"));
            row.put("outcome",!complete?"INDETERMINATE":delta>0?"IMPROVED":delta<0?"WORSENED":"UNCHANGED");
        }
        return result.put("status",changed.isEmpty()?"REUSED":"PAIRED");
    }
    private static Map<String,Integer> seeds(List<JsonNode> records,JsonNode entry){
        var seeds=new TreeMap<String,Integer>();
        for(var r:records)if("ARENA_CASE".equals(r.path("kind").asText())&&r.at("/data/entryId").equals(entry.path("entryId"))){
            var seed=r.at("/data/seed");
            String name=r.at("/data/case/caseName").asText();
            if(!seed.isIntegralNumber()||seeds.getOrDefault(name,seed.asInt())!=seed.asInt())return Map.of();
            seeds.put(name,seed.asInt());
        }
        return seeds;
    }
}
