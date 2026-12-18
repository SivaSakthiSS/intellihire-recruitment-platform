package com.intellihire.matching.service;

import com.intellihire.job.entity.Job;
import com.intellihire.job.entity.JobSkill;
import com.intellihire.matching.dto.AnonymizedCandidateInput;
import org.springframework.stereotype.Component;

import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Simple keyword-overlap baseline used for Stage 6 research comparison against TF-IDF and Hybrid matching.
 */
@Component
public class KeywordBaselineMatcher {

    public double score(AnonymizedCandidateInput candidate, Job job) {
        if (job.getSkills().isEmpty()) {
            return 0.0;
        }
        String candidateCorpus = candidate.toCombinedProfessionalText().toLowerCase(Locale.ROOT);
        Set<String> candidateSkillNames = candidate.skills().stream()
                .map(s -> s.canonicalName().toLowerCase(Locale.ROOT))
                .collect(Collectors.toSet());

        int matched = 0;
        for (JobSkill js : job.getSkills()) {
            String name = js.getSkill().getCanonicalName().toLowerCase(Locale.ROOT);
            if (candidateSkillNames.contains(name) || candidateCorpus.contains(name)) {
                matched++;
            }
        }
        return (matched * 100.0) / job.getSkills().size();
    }
}
