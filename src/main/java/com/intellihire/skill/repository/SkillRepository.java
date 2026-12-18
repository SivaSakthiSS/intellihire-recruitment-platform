package com.intellihire.skill.repository;

import com.intellihire.skill.entity.Skill;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SkillRepository extends JpaRepository<Skill, Long> {
    Optional<Skill> findByCanonicalNameIgnoreCase(String canonicalName);
    List<Skill> findByActiveTrueOrderByCanonicalNameAsc();
}
