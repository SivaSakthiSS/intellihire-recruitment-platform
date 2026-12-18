package com.intellihire.job.service;

import com.intellihire.resume.dto.ExtractedResumeData;
import com.intellihire.resume.service.ResumeInformationExtractor;
import org.springframework.stereotype.Service;

@Service
public class JobRequirementExtractor {

    private final ResumeInformationExtractor informationExtractor;

    public JobRequirementExtractor(ResumeInformationExtractor informationExtractor) {
        this.informationExtractor = informationExtractor;
    }

    public ExtractedResumeData extractFromDescription(String title, String description) {
        String combined = (title != null ? title + "\n" : "") + (description != null ? description : "");
        return informationExtractor.extract(combined);
    }
}
