package com.intellihire.config;

import com.intellihire.candidate.entity.CandidateProfile;
import com.intellihire.candidate.entity.CandidateSkill;
import com.intellihire.candidate.entity.EducationLevel;
import com.intellihire.candidate.entity.ProficiencyLevel;
import com.intellihire.candidate.entity.SkillSource;
import com.intellihire.candidate.repository.CandidateProfileRepository;
import com.intellihire.company.entity.Company;
import com.intellihire.company.entity.VerificationStatus;
import com.intellihire.company.repository.CompanyRepository;
import com.intellihire.job.entity.EmploymentType;
import com.intellihire.job.entity.Job;
import com.intellihire.job.entity.JobSkill;
import com.intellihire.job.entity.JobStatus;
import com.intellihire.job.entity.SkillRequirementType;
import com.intellihire.job.repository.JobRepository;
import com.intellihire.recruiter.entity.RecruiterProfile;
import com.intellihire.recruiter.repository.RecruiterProfileRepository;
import com.intellihire.skill.repository.SkillRepository;
import com.intellihire.user.entity.Role;
import com.intellihire.user.entity.RoleName;
import com.intellihire.user.entity.User;
import com.intellihire.user.repository.RoleRepository;
import com.intellihire.user.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Optional demo data seeder enabled only when `intellihire.seed.enabled=true`.
 * Never enabled in production by default.
 */
@Component
@ConditionalOnProperty(name = "intellihire.seed.enabled", havingValue = "true")
public class DemoDataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final CandidateProfileRepository candidateRepository;
    private final RecruiterProfileRepository recruiterRepository;
    private final CompanyRepository companyRepository;
    private final JobRepository jobRepository;
    private final SkillRepository skillRepository;

    public DemoDataSeeder(
            UserRepository userRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder,
            CandidateProfileRepository candidateRepository,
            RecruiterProfileRepository recruiterRepository,
            CompanyRepository companyRepository,
            JobRepository jobRepository,
            SkillRepository skillRepository
    ) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.candidateRepository = candidateRepository;
        this.recruiterRepository = recruiterRepository;
        this.companyRepository = companyRepository;
        this.jobRepository = jobRepository;
        this.skillRepository = skillRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.count() > 0) {
            return;
        }

        Role candRole = roleRepository.findByName(RoleName.ROLE_CANDIDATE).orElse(null);
        Role recRole = roleRepository.findByName(RoleName.ROLE_RECRUITER).orElse(null);
        Role adminRole = roleRepository.findByName(RoleName.ROLE_ADMIN).orElse(null);
        if (candRole == null || recRole == null || adminRole == null) {
            return;
        }

        String demoPass = passwordEncoder.encode("DemoPass123");

        User admin = new User("admin.demo@intellihire.local", demoPass, "Demo Admin");
        admin.addRole(adminRole);
        userRepository.save(admin);

        User recUser = new User("recruiter.demo@intellihire.local", demoPass, "Demo Recruiter");
        recUser.addRole(recRole);
        recUser = userRepository.save(recUser);

        Company company = new Company(
                "Aether Cloud Systems",
                "Enterprise Software",
                "https://example.com",
                "Bengaluru, IN",
                "Cloud-native enterprise software engineering."
        );
        company.setVerificationStatus(VerificationStatus.VERIFIED);
        company.setVerifiedAt(Instant.now());
        company = companyRepository.save(company);

        RecruiterProfile rp = new RecruiterProfile(recUser);
        rp.setCompany(company);
        rp.setJobTitle("Lead Technical Recruiter");
        rp = recruiterRepository.save(rp);

        Job job = new Job(
                company,
                rp,
                "Java Spring Boot Backend Engineer",
                "Design and build RESTful Web Services using Java Programming, Spring Boot Framework, Hibernate ORM, and MySQL."
        );
        job.setEmploymentType(EmploymentType.FULL_TIME);
        job.setLocation("Bengaluru, IN");
        job.setRemoteAllowed(true);
        job.setMinExperienceYears(new BigDecimal("2.0"));
        job.setRequiredEducation(EducationLevel.BACHELORS);
        job.setStatus(JobStatus.PUBLISHED);
        job.setPublishedAt(Instant.now());

        skillRepository.findByCanonicalNameIgnoreCase("Java Programming").ifPresent(s ->
                job.getSkills().add(new JobSkill(job, s, SkillRequirementType.REQUIRED, new BigDecimal("2.0"), BigDecimal.ONE)));
        skillRepository.findByCanonicalNameIgnoreCase("Spring Boot Framework").ifPresent(s ->
                job.getSkills().add(new JobSkill(job, s, SkillRequirementType.REQUIRED, new BigDecimal("1.0"), BigDecimal.ONE)));
        skillRepository.findByCanonicalNameIgnoreCase("MySQL").ifPresent(s ->
                job.getSkills().add(new JobSkill(job, s, SkillRequirementType.PREFERRED, null, BigDecimal.ONE)));
        jobRepository.save(job);

        User candUser = new User("candidate.demo@intellihire.local", demoPass, "Demo Candidate");
        candUser.addRole(candRole);
        candUser = userRepository.save(candUser);

        CandidateProfile cp = new CandidateProfile(candUser);
        cp.setHeadline("Java & Spring Boot Developer");
        cp.setSummary("Backend engineer experienced in Java Programming, Spring Boot Framework, and REST APIs.");
        cp.setTotalExperienceYears(new BigDecimal("2.5"));
        cp.setHighestEducation(EducationLevel.BACHELORS);
        cp.setLocation("Bengaluru, IN");
        cp.setCompletenessScore(85);
        cp = candidateRepository.save(cp);

        final CandidateProfile savedCp = cp;
        skillRepository.findByCanonicalNameIgnoreCase("Java Programming").ifPresent(s ->
                savedCp.getSkills().add(new CandidateSkill(savedCp, s, ProficiencyLevel.ADVANCED,
                        new BigDecimal("2.5"), SkillSource.MANUAL, null)));
        candidateRepository.save(savedCp);

        log.info("Demo seed data initialized (accounts: admin.demo@intellihire.local, recruiter.demo@intellihire.local, candidate.demo@intellihire.local)");
    }
}
