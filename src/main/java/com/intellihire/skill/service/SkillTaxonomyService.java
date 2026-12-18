package com.intellihire.skill.service;

import com.intellihire.skill.entity.Skill;
import com.intellihire.skill.entity.SkillSynonym;
import com.intellihire.skill.repository.SkillRepository;
import com.intellihire.skill.repository.SkillSynonymRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class SkillTaxonomyService {

    private final SkillRepository skillRepository;
    private final SkillSynonymRepository skillSynonymRepository;

    public SkillTaxonomyService(
            SkillRepository skillRepository,
            SkillSynonymRepository skillSynonymRepository
    ) {
        this.skillRepository = skillRepository;
        this.skillSynonymRepository = skillSynonymRepository;
    }

    @Transactional(readOnly = true)
    public Optional<Skill> resolveExisting(String rawName) {
        String trimmed = rawName.trim();
        return skillRepository.findByCanonicalNameIgnoreCase(trimmed)
                .or(() -> skillSynonymRepository.findBySynonymIgnoreCase(trimmed).map(SkillSynonym::getSkill));
    }

    @Transactional
    public Skill resolveOrCreate(String rawName) {
        String trimmed = rawName.trim();
        return resolveExisting(trimmed)
                .orElseGet(() -> skillRepository.save(new Skill(trimmed, "Technical", null)));
    }
}
