package com.intellihire.resume.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.intellihire.candidate.entity.CandidateProfile;
import com.intellihire.candidate.entity.CandidateSkill;
import com.intellihire.candidate.entity.ProficiencyLevel;
import com.intellihire.candidate.entity.SkillSource;
import com.intellihire.candidate.repository.CandidateProfileRepository;
import com.intellihire.candidate.repository.CandidateSkillRepository;
import com.intellihire.candidate.service.CandidateProfileService;
import com.intellihire.config.StorageProperties;
import com.intellihire.exception.BusinessException;
import com.intellihire.exception.ResourceNotFoundException;
import com.intellihire.resume.dto.*;
import com.intellihire.resume.entity.ParseStatus;
import com.intellihire.resume.entity.Resume;
import com.intellihire.resume.entity.ResumeExtraction;
import com.intellihire.resume.repository.ResumeExtractionRepository;
import com.intellihire.resume.repository.ResumeRepository;
import com.intellihire.skill.entity.Skill;
import com.intellihire.skill.service.SkillTaxonomyService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.UUID;

@Service
public class ResumeService {

    private static final Logger log = LoggerFactory.getLogger(ResumeService.class);

    private final ResumeRepository resumeRepository;
    private final ResumeExtractionRepository extractionRepository;
    private final CandidateProfileService candidateProfileService;
    private final CandidateProfileRepository candidateProfileRepository;
    private final CandidateSkillRepository candidateSkillRepository;
    private final SkillTaxonomyService skillTaxonomyService;
    private final ResumeFileValidator fileValidator;
    private final ResumeTextExtractor textExtractor;
    private final ResumeInformationExtractor infoExtractor;
    private final StorageProperties storageProperties;
    private final ObjectMapper objectMapper;

    public ResumeService(
            ResumeRepository resumeRepository,
            ResumeExtractionRepository extractionRepository,
            CandidateProfileService candidateProfileService,
            CandidateProfileRepository candidateProfileRepository,
            CandidateSkillRepository candidateSkillRepository,
            SkillTaxonomyService skillTaxonomyService,
            ResumeFileValidator fileValidator,
            ResumeTextExtractor textExtractor,
            ResumeInformationExtractor infoExtractor,
            StorageProperties storageProperties,
            ObjectMapper objectMapper
    ) {
        this.resumeRepository = resumeRepository;
        this.extractionRepository = extractionRepository;
        this.candidateProfileService = candidateProfileService;
        this.candidateProfileRepository = candidateProfileRepository;
        this.candidateSkillRepository = candidateSkillRepository;
        this.skillTaxonomyService = skillTaxonomyService;
        this.fileValidator = fileValidator;
        this.textExtractor = textExtractor;
        this.infoExtractor = infoExtractor;
        this.storageProperties = storageProperties;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public ResumeExtractionResponse uploadAndParse(Long userId, MultipartFile file) {
        ResumeFileValidator.ValidatedResumeFile validated = fileValidator.validate(file);
        String rawText = textExtractor.extractText(validated.bytes(), validated.extension());
        ExtractedResumeData extractedData = infoExtractor.extract(rawText);

        CandidateProfile profile = candidateProfileService.getOrCreateProfileEntity(userId);
        List<Resume> existing = resumeRepository.findByCandidateIdOrderByVersionNumberDesc(profile.getId());
        int nextVersion = existing.isEmpty() ? 1 : existing.get(0).getVersionNumber() + 1;
        for (Resume r : existing) {
            if (r.isActive()) {
                r.setActive(false);
                resumeRepository.save(r);
            }
        }

        Path storedPath = storePrivately(profile.getId(), validated.sanitizedFileName(), validated.bytes());
        Resume resume = new Resume(
                profile,
                validated.sanitizedFileName(),
                storedPath.toString(),
                validated.mimeType(),
                validated.bytes().length,
                validated.sha256Hash(),
                nextVersion
        );
        resume.setParseStatus(ParseStatus.PARSED);
        Resume savedResume = resumeRepository.save(resume);

        ResumeExtraction extraction = new ResumeExtraction(
                savedResume,
                rawText,
                toJson(extractedData)
        );
        ResumeExtraction savedExtraction = extractionRepository.save(extraction);

        return toExtractionResponse(savedResume, savedExtraction, extractedData, null);
    }

    @Transactional(readOnly = true)
    public List<ResumeSummaryResponse> listMyResumes(Long userId) {
        CandidateProfile profile = candidateProfileService.getOrCreateProfileEntity(userId);
        return resumeRepository.findByCandidateIdOrderByVersionNumberDesc(profile.getId())
                .stream()
                .map(ResumeSummaryResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public ResumeExtractionResponse getExtraction(Long userId, Long resumeId) {
        CandidateProfile profile = candidateProfileService.getOrCreateProfileEntity(userId);
        Resume resume = resumeRepository.findByIdAndCandidateId(resumeId, profile.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Resume", resumeId));
        ResumeExtraction extraction = extractionRepository.findByResumeId(resume.getId())
                .orElseThrow(() -> new ResourceNotFoundException("ResumeExtraction for resume", resumeId));

        ExtractedResumeData extracted = fromJson(extraction.getExtractedJson(), ExtractedResumeData.class);
        ConfirmExtractionRequest corrected = extraction.getCorrectedJson() != null
                ? fromJson(extraction.getCorrectedJson(), ConfirmExtractionRequest.class)
                : null;
        return toExtractionResponse(resume, extraction, extracted, corrected);
    }

    @Transactional
    public ResumeExtractionResponse confirmAndApplyExtraction(
            Long userId,
            Long resumeId,
            ConfirmExtractionRequest request
    ) {
        CandidateProfile profile = candidateProfileService.getOrCreateProfileEntity(userId);
        Resume resume = resumeRepository.findByIdAndCandidateId(resumeId, profile.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Resume", resumeId));
        ResumeExtraction extraction = extractionRepository.findByResumeId(resume.getId())
                .orElseThrow(() -> new ResourceNotFoundException("ResumeExtraction for resume", resumeId));

        extraction.setCorrectedJson(toJson(request));
        extraction.setVerifiedByCandidate(true);
        extractionRepository.save(extraction);

        // Apply verified skills, experience, and education to candidate profile
        for (String skillName : request.confirmedSkills()) {
            if (skillName == null || skillName.isBlank()) continue;
            Skill skill = skillTaxonomyService.resolveOrCreate(skillName);
            boolean alreadyExists = candidateSkillRepository
                    .findByCandidateIdAndSkillId(profile.getId(), skill.getId())
                    .isPresent();
            if (!alreadyExists) {
                CandidateSkill cs = new CandidateSkill(
                        profile,
                        skill,
                        ProficiencyLevel.INTERMEDIATE,
                        null,
                        SkillSource.VERIFIED,
                        BigDecimal.valueOf(1.0)
                );
                profile.getSkills().add(cs);
            }
        }

        if (request.experienceYears() != null) {
            profile.setTotalExperienceYears(request.experienceYears());
        }
        if (request.highestEducation() != null) {
            profile.setHighestEducation(request.highestEducation());
        }
        candidateProfileService.recalculateCompleteness(profile);
        candidateProfileRepository.save(profile);

        ExtractedResumeData extracted = fromJson(extraction.getExtractedJson(), ExtractedResumeData.class);
        return toExtractionResponse(resume, extraction, extracted, request);
    }

    @Transactional
    public void activateResume(Long userId, Long resumeId) {
        CandidateProfile profile = candidateProfileService.getOrCreateProfileEntity(userId);
        Resume target = resumeRepository.findByIdAndCandidateId(resumeId, profile.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Resume", resumeId));
        List<Resume> all = resumeRepository.findByCandidateIdOrderByVersionNumberDesc(profile.getId());
        for (Resume r : all) {
            r.setActive(r.getId().equals(target.getId()));
        }
        resumeRepository.saveAll(all);
    }

    @Transactional
    public void deleteResume(Long userId, Long resumeId) {
        CandidateProfile profile = candidateProfileService.getOrCreateProfileEntity(userId);
        Resume target = resumeRepository.findByIdAndCandidateId(resumeId, profile.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Resume", resumeId));
        try {
            Files.deleteIfExists(Paths.get(target.getStoredPath()));
        } catch (IOException ex) {
            log.warn("Could not delete stored resume file {}: {}", target.getStoredPath(), ex.getMessage());
        }
        resumeRepository.delete(target);
    }

    private Path storePrivately(Long candidateId, String sanitizedName, byte[] bytes) {
        try {
            Path baseDir = Paths.get(storageProperties.resumeDir()).toAbsolutePath().normalize();
            Path candidateDir = baseDir.resolve(String.valueOf(candidateId)).normalize();
            if (!candidateDir.startsWith(baseDir)) {
                throw new BusinessException("Invalid storage path");
            }
            Files.createDirectories(candidateDir);
            String uniqueName = UUID.randomUUID() + "_" + sanitizedName;
            Path target = candidateDir.resolve(uniqueName).normalize();
            Files.write(target, bytes);
            return target;
        } catch (IOException ex) {
            throw new BusinessException("Failed to store resume securely");
        }
    }

    private ResumeExtractionResponse toExtractionResponse(
            Resume resume,
            ResumeExtraction extraction,
            ExtractedResumeData extractedData,
            ConfirmExtractionRequest correctedData
    ) {
        String raw = extraction.getRawText() == null ? "" : extraction.getRawText();
        String preview = raw.length() > 1500 ? raw.substring(0, 1500) + "..." : raw;
        return new ResumeExtractionResponse(
                resume.getId(),
                resume.getFileName(),
                resume.getParseStatus(),
                extraction.isVerifiedByCandidate(),
                preview,
                extractedData,
                correctedData
        );
    }

    private String toJson(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Failed to serialize extraction data", ex);
        }
    }

    private <T> T fromJson(String json, Class<T> clazz) {
        try {
            String normalized = json;
            if (normalized != null && normalized.startsWith("\"")) {
                normalized = objectMapper.readValue(normalized, String.class);
            }
            return objectMapper.readValue(normalized, clazz);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Failed to deserialize extraction data", ex);
        }
    }
}
