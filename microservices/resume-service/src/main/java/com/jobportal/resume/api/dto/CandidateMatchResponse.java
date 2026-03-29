package com.jobportal.resume.api.dto;

public class CandidateMatchResponse {
    private Long resumeId;
    private String candidateName;
    private String candidateEmail;
    private String aiSummary;
    private String extractedSkills;
    private Double matchScore;
    private String matchReason;
    private String resumeFileName;

    public CandidateMatchResponse() {}

    public CandidateMatchResponse(
            Long resumeId,
            String candidateName,
            String candidateEmail,
            String aiSummary,
            String extractedSkills,
            Double matchScore,
            String matchReason,
            String resumeFileName
    ) {
        this.resumeId = resumeId;
        this.candidateName = candidateName;
        this.candidateEmail = candidateEmail;
        this.aiSummary = aiSummary;
        this.extractedSkills = extractedSkills;
        this.matchScore = matchScore;
        this.matchReason = matchReason;
        this.resumeFileName = resumeFileName;
    }

    public Long getResumeId() {
        return resumeId;
    }

    public void setResumeId(Long resumeId) {
        this.resumeId = resumeId;
    }

    public String getCandidateName() {
        return candidateName;
    }

    public void setCandidateName(String candidateName) {
        this.candidateName = candidateName;
    }

    public String getCandidateEmail() {
        return candidateEmail;
    }

    public void setCandidateEmail(String candidateEmail) {
        this.candidateEmail = candidateEmail;
    }

    public String getAiSummary() {
        return aiSummary;
    }

    public void setAiSummary(String aiSummary) {
        this.aiSummary = aiSummary;
    }

    public String getExtractedSkills() {
        return extractedSkills;
    }

    public void setExtractedSkills(String extractedSkills) {
        this.extractedSkills = extractedSkills;
    }

    public Double getMatchScore() {
        return matchScore;
    }

    public void setMatchScore(Double matchScore) {
        this.matchScore = matchScore;
    }

    public String getMatchReason() {
        return matchReason;
    }

    public void setMatchReason(String matchReason) {
        this.matchReason = matchReason;
    }

    public String getResumeFileName() {
        return resumeFileName;
    }

    public void setResumeFileName(String resumeFileName) {
        this.resumeFileName = resumeFileName;
    }
}
