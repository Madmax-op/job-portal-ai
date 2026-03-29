package com.jobportal.resume.api;

import com.jobportal.resume.api.dto.CandidateMatchResponse;
import com.jobportal.resume.api.dto.ResumeUploadResponse;
import com.jobportal.resume.domain.Resume;
import com.jobportal.resume.service.CandidateMatchingService;
import com.jobportal.resume.service.ResumeService;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/resumes")
@CrossOrigin(origins = {"http://localhost", "http://localhost:80", "http://localhost:3000", "http://127.0.0.1:3000", "http://frontend:80"}, allowCredentials = "true")
public class ResumeController {

    private final ResumeService resumeService;
    private final CandidateMatchingService candidateMatchingService;

    public ResumeController(ResumeService resumeService, CandidateMatchingService candidateMatchingService) {
        this.resumeService = resumeService;
        this.candidateMatchingService = candidateMatchingService;
    }

    /**
     * Rank all stored resumes against a job (recruiter/admin). Job is loaded from job-service.
     */
    @GetMapping("/jobs/{jobId}/candidates")
    public ResponseEntity<List<CandidateMatchResponse>> candidatesForJob(
            @PathVariable int jobId, HttpServletRequest request) {
        String auth = request.getHeader(HttpHeaders.AUTHORIZATION);
        return candidateMatchingService
                .getRankedCandidatesForJob(jobId, auth)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/upload")
    public ResponseEntity<ResumeUploadResponse> upload(@RequestParam("file") MultipartFile file, Authentication auth) {
        ResumeUploadResponse resp = new ResumeUploadResponse();
        try {
            if (file == null || file.isEmpty()) {
                resp.setMessage("Please select a file to upload");
                resp.setSuccess(false);
                return ResponseEntity.badRequest().body(resp);
            }

            String contentType = file.getContentType();
            if (contentType == null || (!contentType.equals("application/pdf")
                    && !contentType.equals("application/vnd.openxmlformats-officedocument.wordprocessingml.document"))) {
                resp.setMessage("Only PDF and DOCX files are supported");
                resp.setSuccess(false);
                return ResponseEntity.badRequest().body(resp);
            }

            String username = auth.getName();
            Resume resume = resumeService.uploadAndParse(username, file);

            resp.setResumeId(resume.getId());
            resp.setFileName(resume.getFileName());
            resp.setParsedText(resume.getParsedText());
            resp.setAiSummary(resume.getAiSummary());
            resp.setExtractedSkills(resume.getExtractedSkills());
            resp.setExperience(resume.getExperience());
            resp.setEducation(resume.getEducation());
            resp.setMessage("Resume parsed and saved successfully");
            resp.setSuccess(true);
            return ResponseEntity.ok(resp);
        } catch (Exception e) {
            resp.setMessage("Error processing resume: " + e.getMessage());
            resp.setSuccess(false);
            return ResponseEntity.internalServerError().body(resp);
        }
    }

    @GetMapping("/my")
    public List<Resume> myResumes(Authentication auth) {
        return resumeService.listForUser(auth.getName());
    }

    @GetMapping("/my-summary")
    public ResponseEntity<ResumeUploadResponse> myLatestSummary(Authentication auth) {
        ResumeUploadResponse resp = new ResumeUploadResponse();
        try {
            String username = auth.getName();
            Resume latest = resumeService.latestForUser(username);
            if (latest == null) {
                resp.setMessage("No resume uploaded yet");
                resp.setSuccess(false);
                return ResponseEntity.ok(resp);
            }

            resp.setResumeId(latest.getId());
            resp.setFileName(latest.getFileName());
            resp.setParsedText(latest.getParsedText());
            resp.setAiSummary(latest.getAiSummary());
            resp.setExtractedSkills(latest.getExtractedSkills());
            resp.setExperience(latest.getExperience());
            resp.setEducation(latest.getEducation());
            resp.setMessage("Resume summary retrieved successfully");
            resp.setSuccess(true);
            return ResponseEntity.ok(resp);
        } catch (Exception e) {
            resp.setMessage("Error retrieving resume summary: " + e.getMessage());
            resp.setSuccess(false);
            return ResponseEntity.internalServerError().body(resp);
        }
    }
}

