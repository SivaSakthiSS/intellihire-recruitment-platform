package com.intellihire.resume.service;

import com.intellihire.candidate.entity.EducationLevel;
import com.intellihire.resume.dto.ExtractedResumeData;
import com.intellihire.resume.dto.ExtractedResumeData.ExtractedSkill;
import com.intellihire.skill.entity.Skill;
import com.intellihire.skill.entity.SkillSynonym;
import com.intellihire.skill.repository.SkillRepository;
import com.intellihire.skill.repository.SkillSynonymRepository;
import opennlp.tools.tokenize.SimpleTokenizer;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class ResumeInformationExtractor {

    private static final Pattern EXPERIENCE_PATTERN = Pattern.compile(
            "(\\d{1,2}(?:\\.\\d)?)\\s*\\+?\\s*(?:years?|yrs?)\\s*(?:of)?\\s*(?:experience|exp)?",
            Pattern.CASE_INSENSITIVE
    );

    private static final Pattern CERTIFICATION_LINE_PATTERN = Pattern.compile(
            "(?im)^.*\\b(certified|certification|certificate|aws certified|oracle certified|azure)\\b.*$"
    );

    private final SkillRepository skillRepository;
    private final SkillSynonymRepository skillSynonymRepository;

    public ResumeInformationExtractor(
            SkillRepository skillRepository,
            SkillSynonymRepository skillSynonymRepository
    ) {
        this.skillRepository = skillRepository;
        this.skillSynonymRepository = skillSynonymRepository;
    }

    @Transactional(readOnly = true)
    public ExtractedResumeData extract(String rawText) {
        String[] tokens = SimpleTokenizer.INSTANCE.tokenize(rawText);
        String normalizedText = " " + rawText.toLowerCase(Locale.ROOT).replaceAll("[\\r\\n]+", " ") + " ";

        Map<Long, ExtractedSkill> matchedSkills = new LinkedHashMap<>();

        List<Skill> activeSkills = skillRepository.findByActiveTrueOrderByCanonicalNameAsc();
        for (Skill skill : activeSkills) {
            if (containsTerm(normalizedText, skill.getCanonicalName())) {
                matchedSkills.putIfAbsent(
                        skill.getId(),
                        new ExtractedSkill(skill.getId(), skill.getCanonicalName(), skill.getCategory(),
                                skill.getCanonicalName(), 0.96)
                );
            }
        }

        List<SkillSynonym> synonyms = skillSynonymRepository.findAllActiveWithSkill();
        for (SkillSynonym syn : synonyms) {
            Skill skill = syn.getSkill();
            if (!matchedSkills.containsKey(skill.getId()) && containsTerm(normalizedText, syn.getSynonym())) {
                matchedSkills.put(
                        skill.getId(),
                        new ExtractedSkill(skill.getId(), skill.getCanonicalName(), skill.getCategory(),
                                syn.getSynonym(), 0.88)
                );
            }
        }

        BigDecimal experience = extractExperienceYears(rawText);
        EducationLevel education = extractEducationLevel(normalizedText);
        List<String> certifications = extractCertificationLines(rawText);

        return new ExtractedResumeData(
                List.copyOf(matchedSkills.values()),
                experience,
                education,
                certifications,
                tokens.length
        );
    }

    private boolean containsTerm(String normalizedLowerText, String term) {
        if (term == null || term.isBlank()) {
            return false;
        }
        String escaped = Pattern.quote(term.toLowerCase(Locale.ROOT).trim());
        Pattern boundary = Pattern.compile("(?<![a-z0-9_])" + escaped + "(?![a-z0-9_])");
        return boundary.matcher(normalizedLowerText).find();
    }

    private BigDecimal extractExperienceYears(String text) {
        Matcher matcher = EXPERIENCE_PATTERN.matcher(text);
        double maxYears = 0.0;
        while (matcher.find()) {
            try {
                double val = Double.parseDouble(matcher.group(1));
                if (val > maxYears && val <= 50.0) {
                    maxYears = val;
                }
            } catch (NumberFormatException ignored) {
                // Skip non-numeric capture
            }
        }
        return maxYears > 0.0 ? BigDecimal.valueOf(maxYears) : null;
    }

    private EducationLevel extractEducationLevel(String normalizedText) {
        if (normalizedText.contains("ph.d") || normalizedText.contains("phd") || normalizedText.contains("doctorate")) {
            return EducationLevel.PHD;
        }
        if (normalizedText.contains("master") || normalizedText.contains("m.tech")
                || normalizedText.contains("m.sc") || normalizedText.contains("mca") || normalizedText.contains("mba")) {
            return EducationLevel.MASTERS;
        }
        if (normalizedText.contains("bachelor") || normalizedText.contains("b.tech")
                || normalizedText.contains("b.e") || normalizedText.contains("b.sc") || normalizedText.contains("bca")) {
            return EducationLevel.BACHELORS;
        }
        if (normalizedText.contains("diploma")) {
            return EducationLevel.DIPLOMA;
        }
        if (normalizedText.contains("high school") || normalizedText.contains("12th")) {
            return EducationLevel.HIGH_SCHOOL;
        }
        return null;
    }

    private List<String> extractCertificationLines(String text) {
        List<String> lines = new ArrayList<>();
        Matcher matcher = CERTIFICATION_LINE_PATTERN.matcher(text);
        while (matcher.find() && lines.size() < 10) {
            String line = matcher.group().trim();
            if (line.length() <= 180) {
                lines.add(line);
            }
        }
        return lines;
    }
}
