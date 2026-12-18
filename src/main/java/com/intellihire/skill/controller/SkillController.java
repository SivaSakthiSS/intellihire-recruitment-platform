package com.intellihire.skill.controller;

import com.intellihire.common.ApiResponse;
import com.intellihire.skill.entity.Skill;
import com.intellihire.skill.repository.SkillRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/skills")
public class SkillController {

    private final SkillRepository skillRepository;

    public SkillController(SkillRepository skillRepository) {
        this.skillRepository = skillRepository;
    }

    public record SkillSummary(Long id, String canonicalName, String category) {
        public static SkillSummary from(Skill s) {
            return new SkillSummary(s.getId(), s.getCanonicalName(), s.getCategory());
        }
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<SkillSummary>>> listActiveSkills() {
        List<SkillSummary> skills = skillRepository.findByActiveTrueOrderByCanonicalNameAsc()
                .stream()
                .map(SkillSummary::from)
                .toList();
        return ResponseEntity.ok(ApiResponse.ok(skills));
    }
}
