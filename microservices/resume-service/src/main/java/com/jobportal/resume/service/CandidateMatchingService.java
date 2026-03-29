package com.jobportal.resume.service;

import com.jobportal.resume.api.dto.CandidateMatchResponse;
import com.jobportal.resume.api.dto.JobPostDto;
import com.jobportal.resume.client.AuthEmailClient;
import com.jobportal.resume.client.JobServiceClient;
import com.jobportal.resume.domain.JobResumeMatch;
import com.jobportal.resume.domain.Resume;
import com.jobportal.resume.repo.JobResumeMatchRepository;
import com.jobportal.resume.repo.ResumeRepository;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;

@Service
public class CandidateMatchingService {

    private static final Logger log = LoggerFactory.getLogger(CandidateMatchingService.class);

    private final ResumeRepository resumes;
    private final JobServiceClient jobServiceClient;
    private final MockAiService mockAiService;
    private final JobResumeMatchRepository jobResumeMatchRepo;
    private final AuthEmailClient authEmailClient;

    public CandidateMatchingService(
            ResumeRepository resumes,
            JobServiceClient jobServiceClient,
            MockAiService mockAiService,
            JobResumeMatchRepository jobResumeMatchRepo,
            AuthEmailClient authEmailClient
    ) {
        this.resumes = resumes;
        this.jobServiceClient = jobServiceClient;
        this.mockAiService = mockAiService;
        this.jobResumeMatchRepo = jobResumeMatchRepo;
        this.authEmailClient = authEmailClient;
    }

    public Optional<List<CandidateMatchResponse>> getRankedCandidatesForJob(int jobId, String authorizationHeader) {
        JobPostDto job;
        try {
            job = jobServiceClient.getJob(jobId, authorizationHeader);
        } catch (HttpClientErrorException e) {
            log.warn("Could not load job {} from job-service: {}", jobId, e.getStatusCode());
            return Optional.empty();
        }
        if (job == null || job.getPostId() == null) {
            return Optional.empty();
        }

        // Empty string when no tech — do not use a placeholder; scoring treats empty as neutral (see MockAiService).
        String jobTechStack =
                job.getPostTechStack() == null || job.getPostTechStack().isEmpty()
                        ? ""
                        : String.join(", ", job.getPostTechStack());

        try {
            List<Resume> allResumes = resumes.findAll();

            List<JobResumeMatch> matches =
                    allResumes.stream()
                            .map(resume -> calculateMatchScore(jobId, job, jobTechStack, resume))
                            .collect(Collectors.toList());

            matches.forEach(
                    match ->
                            jobResumeMatchRepo
                                    .findByJobPostIdAndResumeId(jobId, match.getResume().getId())
                                    .ifPresentOrElse(
                                            existing -> {
                                                existing.setMatchScore(match.getMatchScore());
                                                existing.setMatchReason(match.getMatchReason());
                                                jobResumeMatchRepo.save(existing);
                                            },
                                            () -> jobResumeMatchRepo.save(match)
                                    ));

            List<String> usernames =
                    matches.stream().map(m -> m.getResume().getUsername()).distinct().collect(Collectors.toList());
            Map<String, String> emails = authEmailClient.resolveEmails(usernames, authorizationHeader);

            List<CandidateMatchResponse> ranked =
                    matches.stream()
                            .sorted(Comparator.comparingDouble(JobResumeMatch::getMatchScore).reversed())
                            .map(m -> convertToCandidateResponse(m, emails))
                            .collect(Collectors.toList());

            return Optional.of(ranked);
        } catch (Exception e) {
            log.error("Error getting ranked candidates for job {}: ", jobId, e);
            return Optional.of(List.of());
        }
    }

    private JobResumeMatch calculateMatchScore(int jobId, JobPostDto job, String jobTechStack, Resume resume) {
        try {
            String candidateTextForMatch = buildCandidateMatchText(resume);
            MockAiService.MatchResult matchResult =
                    mockAiService.calculateMatchScore(
                            safe(job.getPostProfile()),
                            safe(job.getPostDesc()),
                            jobTechStack,
                            job.getReqExperience(),
                            candidateTextForMatch,
                            safe(resume.getExperience()));

            JobResumeMatch match = new JobResumeMatch();
            match.setJobPostId(jobId);
            match.setResume(resume);
            match.setMatchScore(matchResult.getScore());
            match.setMatchReason(matchResult.getReason());
            return match;
        } catch (Exception e) {
            log.error("Error calculating match score: ", e);
            return createFallbackMatch(jobId, resume);
        }
    }

    private JobResumeMatch createFallbackMatch(int jobId, Resume resume) {
        JobResumeMatch match = new JobResumeMatch();
        match.setJobPostId(jobId);
        match.setResume(resume);
        match.setMatchScore(0.5);
        match.setMatchReason("Basic match analysis completed");
        return match;
    }

    private CandidateMatchResponse convertToCandidateResponse(JobResumeMatch match, Map<String, String> emails) {
        Resume resume = match.getResume();
        String username = resume.getUsername();
        String email = emails.getOrDefault(username, "");
        return new CandidateMatchResponse(
                resume.getId(),
                username,
                email,
                resume.getAiSummary(),
                resume.getExtractedSkills(),
                match.getMatchScore(),
                match.getMatchReason(),
                resume.getFileName()
        );
    }

    private static String safe(String s) {
        return s == null ? "" : s;
    }

    /**
     * Skills alone often miss backend keywords (e.g. Spring in body but not in extracted line). Include summary
     * and a slice of parsed text so overlap with the job description improves.
     */
    private static String buildCandidateMatchText(Resume resume) {
        String skills = safe(resume.getExtractedSkills());
        String summary = safe(resume.getAiSummary());
        String parsed = safe(resume.getParsedText());
        if (parsed.length() > 6000) {
            parsed = parsed.substring(0, 6000);
        }
        return String.join(" ", skills, summary, parsed).trim();
    }
}
