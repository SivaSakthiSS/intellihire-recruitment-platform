package com.intellihire.skill.repository;

import com.intellihire.skill.entity.SkillSynonym;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface SkillSynonymRepository extends JpaRepository<SkillSynonym, Long> {
    Optional<SkillSynonym> findBySynonymIgnoreCase(String synonym);

    @Query("SELECT ss FROM SkillSynonym ss JOIN FETCH ss.skill WHERE ss.skill.active = true")
    List<SkillSynonym> findAllActiveWithSkill();
}
