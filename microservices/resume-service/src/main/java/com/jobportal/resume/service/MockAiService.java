package com.jobportal.resume.service;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Heuristic job–resume scoring (not a real ML/embedding model). Combines keyword overlap between job text
 * and candidate resume text, tech-stack checks, and simple experience signals. Suitable for demos; replace
 * with Spring AI or an external API for production-quality matching.
 */
@Service
public class MockAiService {

    private static final Logger log = LoggerFactory.getLogger(MockAiService.class);

    private static final Pattern YEARS_PATTERN = Pattern.compile("(\\d+)\\s*\\+?\\s*years?", Pattern.CASE_INSENSITIVE);
    private static final Set<String> STOP =
            Set.of(
                    "the", "a", "an", "and", "or", "for", "to", "of", "in", "on", "at", "with", "by", "from", "as",
                    "is", "are", "was", "were", "be", "been", "being", "have", "has", "had", "do", "does", "did",
                    "will", "would", "could", "should", "may", "might", "must", "can", "this", "that", "these",
                    "those", "our", "your", "their", "all", "any", "each", "per", "not", "no", "but", "if", "so",
                    "we", "you", "they", "he", "she", "it", "who", "what", "which", "than", "then", "also", "into",
                    "about", "over", "such", "other", "more", "most", "some", "very", "just", "only", "both");

    /**
     * @param candidateSkills resume extracted skills plus summary and parsed-text slice (see {@link CandidateMatchingService})
     */
    public MatchResult calculateMatchScore(
            String jobProfile,
            String jobDescription,
            String jobTechStack,
            Integer reqExperienceYears,
            String candidateSkills,
            String candidateExperience) {
        log.debug("Heuristic match score for job profile: {}", jobProfile);

        double score =
                calculateSimpleMatchScore(
                        jobProfile,
                        jobDescription,
                        jobTechStack,
                        reqExperienceYears,
                        candidateSkills,
                        candidateExperience);
        String reason = generateMatchReason(score, jobProfile, candidateSkills, jobTechStack);

        return new MatchResult(score, reason);
    }

    private double calculateSimpleMatchScore(
            String jobProfile,
            String jobDescription,
            String jobTechStack,
            Integer reqExperienceYears,
            String candidateSkills,
            String candidateExperience) {

        String jp = jobProfile != null ? jobProfile : "";
        String jd = jobDescription != null ? jobDescription : "";
        String jt = jobTechStack != null ? jobTechStack : "";
        String cs = candidateSkills != null ? candidateSkills : "";
        String ce = candidateExperience != null ? candidateExperience : "";

        String jobCorpus = (jp + " " + jd + " " + jt).toLowerCase(Locale.ROOT);
        String candCorpus = (cs + " " + ce).toLowerCase(Locale.ROOT);

        Set<String> jobTokens = tokenize(jobCorpus);
        Set<String> candTokens = tokenize(candCorpus);

        // Jaccard on word sets misses when the same term appears in prose but not as a tokenizer token; add coverage.
        double jacc = jaccard(jobTokens, candTokens);
        double coverage = tokenCoverageInCandidate(jobCorpus, candCorpus);
        double textOverlap = Math.max(jacc, coverage);

        double techScore = techStackOverlap(jt, cs);

        double expScore = experienceAlignment(reqExperienceYears, jd + " " + jp, ce);

        // Weighted blend: description/skill wording match + tech list + years/seniority
        double raw = 0.45 * textOverlap + 0.45 * techScore + 0.10 * expScore;
        return Math.min(1.0, Math.max(0.0, raw));
    }

    /** Share of job tokens (length ≥ 3) that appear as substrings in the candidate text (helps backend/Java/Spring in body). */
    private static double tokenCoverageInCandidate(String jobCorpus, String candCorpus) {
        Set<String> jobTokens = tokenize(jobCorpus);
        if (jobTokens.isEmpty() || candCorpus == null || candCorpus.isBlank()) {
            return 0.0;
        }
        String c = candCorpus.toLowerCase(Locale.ROOT);
        int meaningful = 0;
        int hits = 0;
        for (String tok : jobTokens) {
            if (tok.length() < 3) {
                continue;
            }
            meaningful++;
            if (c.contains(tok)) {
                hits++;
            }
        }
        if (meaningful == 0) {
            return 0.0;
        }
        return (double) hits / meaningful;
    }

    private static Set<String> tokenize(String text) {
        return Arrays.stream(text.split("[^a-z0-9+#.]+"))
                .map(String::trim)
                .filter(s -> s.length() >= 2)
                .filter(s -> !STOP.contains(s))
                .collect(Collectors.toCollection(HashSet::new));
    }

    private static double jaccard(Set<String> a, Set<String> b) {
        if (a.isEmpty() || b.isEmpty()) {
            return 0.0;
        }
        long inter = a.stream().filter(b::contains).count();
        if (inter == 0) {
            return 0.0;
        }
        long union = a.size() + b.size() - inter;
        return union <= 0 ? 0.0 : (double) inter / union;
    }

    /**
     * How well comma-separated job tech lines up with candidate skills (substring / token overlap).
     */
    private static double techStackOverlap(String jobTechStack, String candidateSkills) {
        if (jobTechStack == null || jobTechStack.isBlank()) {
            return 0.5;
        }
        String norm = jobTechStack.trim().toLowerCase(Locale.ROOT);
        if (norm.equals("not specified") || norm.equals("n/a") || norm.equals("na")) {
            return 0.5;
        }
        String csLower = candidateSkills == null ? "" : candidateSkills.toLowerCase(Locale.ROOT);
        String[] techs =
                Arrays.stream(jobTechStack.split(","))
                        .map(String::trim)
                        .filter(s -> !s.isEmpty())
                        .toArray(String[]::new);
        if (techs.length == 0) {
            return 0.5;
        }
        int hits = 0;
        for (String tech : techs) {
            if (techMatchesCandidate(tech, csLower)) {
                hits++;
            }
        }
        return (double) hits / techs.length;
    }

    /** Full phrase, or majority of words for multi-word techs (e.g. "Spring Boot" vs "Spring Boot, Kafka"). */
    private static boolean techMatchesCandidate(String tech, String csLower) {
        String t = tech.toLowerCase(Locale.ROOT).trim();
        if (t.length() < 2) {
            return false;
        }
        if (csLower.contains(t)) {
            return true;
        }
        String[] words = t.split("\\s+");
        if (words.length <= 1) {
            return tokenize(csLower).stream().anyMatch(w -> w.contains(t) || t.contains(w));
        }
        int ok = 0;
        for (String w : words) {
            if (w.length() >= 2 && csLower.contains(w)) {
                ok++;
            }
        }
        return ok >= (words.length + 1) / 2;
    }

    private static double experienceAlignment(Integer reqYears, String jobText, String candidateExperience) {
        String jt = jobText != null ? jobText.toLowerCase(Locale.ROOT) : "";
        String ce = candidateExperience != null ? candidateExperience.toLowerCase(Locale.ROOT) : "";

        boolean jobWantsSenior = jt.contains("senior") || jt.contains("lead") || jt.contains("principal");
        boolean candLooksSenior = ce.contains("senior") || ce.contains("lead") || ce.contains("5+") || ce.contains("10+");

        int candYears = extractMinYears(ce);
        int jobYears = reqYears != null && reqYears > 0 ? reqYears : extractMinYears(jt);

        double score = 0.5;
        if (jobWantsSenior && candLooksSenior) {
            score += 0.25;
        }
        if (jobYears > 0 && candYears > 0) {
            int diff = Math.abs(candYears - jobYears);
            if (diff == 0) {
                score += 0.25;
            } else if (diff <= 2) {
                score += 0.15;
            } else if (diff <= 4) {
                score += 0.05;
            }
        }
        return Math.min(1.0, score);
    }

    private static int extractMinYears(String text) {
        if (text == null || text.isEmpty()) {
            return 0;
        }
        int best = 0;
        Matcher m = YEARS_PATTERN.matcher(text);
        while (m.find()) {
            try {
                int y = Integer.parseInt(m.group(1));
                best = Math.max(best, y);
            } catch (NumberFormatException ignored) {
                // skip
            }
        }
        return best;
    }

    private String generateMatchReason(double score, String jobProfile, String candidateSkills, String jobTechStack) {
        String profile = jobProfile == null ? "" : jobProfile;
        String skills = candidateSkills == null ? "" : candidateSkills;
        String tech = jobTechStack == null ? "" : jobTechStack;

        if (score >= 0.78) {
            return "Strong match: job description and required skills align closely with this resume ("
                    + shortHint(profile, tech, skills)
                    + ").";
        }
        if (score >= 0.55) {
            return "Good match: several keywords and technologies overlap; review profile fit ("
                    + shortHint(profile, tech, skills)
                    + ").";
        }
        if (score >= 0.35) {
            return "Partial match: some overlap with the role; consider screening for gaps vs. "
                    + shortHint(profile, tech, skills)
                    + ".";
        }
        return "Weak match: limited overlap between this job (" + trim(profile, 80) + ") and the candidate's stated skills.";
    }

    private static String shortHint(String profile, String tech, String skills) {
        String p = trim(profile, 40);
        String t = trim(tech, 40);
        if (!t.isEmpty()) {
            return "stack: " + t;
        }
        if (!p.isEmpty()) {
            return "role: " + p;
        }
        return "skills: " + trim(skills, 40);
    }

    private static String trim(String s, int max) {
        if (s == null) {
            return "";
        }
        String one = s.replaceAll("\\s+", " ").trim();
        if (one.length() <= max) {
            return one;
        }
        return one.substring(0, max).trim() + "...";
    }

    public static class MatchResult {
        private final double score;
        private final String reason;

        public MatchResult(double score, String reason) {
            this.score = score;
            this.reason = reason;
        }

        public double getScore() {
            return score;
        }

        public String getReason() {
            return reason;
        }
    }
}
