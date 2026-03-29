package com.jobportal.resume.service;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Heuristic section splitter for common résumé layouts (no ML). Works line-by-line on Tika output.
 */
public final class ResumeSectionExtractor {

    private static final int SUMMARY_MAX_CHARS = 720;
    private static final int EXPERIENCE_MAX_CHARS = 3500;
    private static final int EDUCATION_MAX_CHARS = 2500;
    private static final int MAX_SKILL_TOKEN_LEN = 50;
    private static final Pattern EMAIL = Pattern.compile("[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}");
    private static final Pattern URL = Pattern.compile("https?://\\S+");
    private static final Pattern PHONE = Pattern.compile("[+]?[(]?[0-9]{2,4}[)]?[-\\s0-9]{6,}");

    /** Fallback when no “Skills” section is detected: scan full text for common tech terms. */
    private static final Pattern KNOWN_TECH = Pattern.compile(
            "(?i)\\b(?:spring boot|spring security|spring data|spring cloud|spring mvc|spring framework|"
                    + "node\\.js|express\\.js|next\\.js|vue\\.js|ci/cd|ci\\s*/\\s*cd|c\\+\\+|\\.net|asp\\.net|"
                    + "postgresql|mysql|mongodb|redis|elasticsearch|kafka|rabbitmq|"
                    + "docker|kubernetes|jenkins|terraform|ansible|nginx|linux|bash|git|github|gitlab|"
                    + "hibernate|jpa|graphql|oauth2?|jwt|aws|azure|gcp|microsoft azure|google cloud|"
                    + "typescript|javascript|java|kotlin|python|go|rust|php|ruby|swift|scala|"
                    + "react|angular|svelte|html5?|css3?|tailwind|bootstrap|sass|scss|"
                    + "django|flask|fastapi|microservices|machine learning|deep learning|tensorflow|pytorch|"
                    + "maven|gradle|intellij|vscode|eclipse|junit|mockito|rest api|openapi|swagger)\\b");

    private enum Block {
        NONE,
        SUMMARY,
        SKILLS,
        EXPERIENCE,
        EDUCATION,
        SKIP
    }

    private ResumeSectionExtractor() {}

    public static ParsedResume enrich(ParsedResume parsed) {
        String text = parsed.getText();
        if (text == null || text.isBlank()) {
            parsed.setSummary("No readable text could be extracted from this file.");
            parsed.setSkills(null);
            parsed.setExperience(null);
            parsed.setEducation(null);
            return parsed;
        }

        List<String> scanLines = List.of(text.split("\\R"));
        SectionBuffers buf = scanBlocks(scanLines);

        String summaryBody = collapseSpaces(buf.summary);
        String skillsRaw = normalizeMultiline(buf.skills);
        String experienceBody = normalizeMultiline(buf.experience);
        String educationBody = normalizeMultiline(buf.education);

        parsed.setSummary(buildShortSummary(summaryBody, text));
        String skills = extractSkillsList(skillsRaw);
        if (skills == null || skills.isBlank()) {
            skills = inferSkillsFromFullText(text);
        }
        parsed.setSkills(skills);
        parsed.setExperience(truncate(experienceBody, EXPERIENCE_MAX_CHARS));
        parsed.setEducation(truncate(educationBody, EDUCATION_MAX_CHARS));
        return parsed;
    }

    private static final class SectionBuffers {
        final StringBuilder summary = new StringBuilder();
        final StringBuilder skills = new StringBuilder();
        final StringBuilder experience = new StringBuilder();
        final StringBuilder education = new StringBuilder();
    }

    private static SectionBuffers scanBlocks(List<String> lines) {
        SectionBuffers m = new SectionBuffers();
        Block current = Block.NONE;

        for (String raw : lines) {
            String line = raw.stripTrailing();
            Block header = classifyHeaderLine(line);
            if (header != null && header != Block.NONE) {
                current = header == Block.SKIP ? Block.NONE : header;
                continue;
            }
            if (current == Block.NONE || current == Block.SKIP) {
                continue;
            }
            StringBuilder sb = switch (current) {
                case SUMMARY -> m.summary;
                case SKILLS -> m.skills;
                case EXPERIENCE -> m.experience;
                case EDUCATION -> m.education;
                default -> null;
            };
            appendLine(sb, line.strip(), current);
        }
        return m;
    }

    private static void appendLine(StringBuilder sb, String line, Block block) {
        if (sb == null) {
            return;
        }
        if (line.isBlank()) {
            if (!sb.isEmpty() && block != Block.SUMMARY) {
                sb.append('\n');
            }
            return;
        }
        if (!sb.isEmpty()) {
            sb.append(block == Block.SUMMARY ? ' ' : '\n');
        }
        sb.append(line);
    }

    static Block classifyHeaderLine(String line) {
        String s = line.strip().replaceAll("^[*_]+|[*_]+$", "");
        s = s.strip();
        if (s.length() > 85 || s.length() < 2) {
            return null;
        }
        int words = s.split("\\s+").length;
        if (s.chars().filter(Character::isLetter).count() > 55 && words > 14) {
            return null;
        }

        String base = s.replaceFirst("^\\d+[.)]\\s*", "");
        String n = normalizeHeading(base);
        if (n.isEmpty()) {
            return null;
        }

        if (matchesSummary(n)) {
            return Block.SUMMARY;
        }
        if (matchesSkills(n)) {
            return Block.SKILLS;
        }
        if (matchesExperience(n)) {
            return Block.EXPERIENCE;
        }
        if (matchesProjects(n)) {
            return Block.SKIP;
        }
        if (matchesEducation(n)) {
            return Block.EDUCATION;
        }
        if (matchesNoiseHeading(n)) {
            return Block.SKIP;
        }
        return null;
    }

    private static String normalizeHeading(String s) {
        String t = s.replaceFirst("^[-–—•*\\s]+", "");
        t = t.replaceFirst(":+$", "").strip().toLowerCase(Locale.ROOT);
        return t.replaceAll("\\s+", " ");
    }

    private static boolean matchesSummary(String n) {
        return n.equals("summary")
                || n.equals("professional summary")
                || n.equals("profile")
                || n.equals("about me")
                || n.equals("objective")
                || n.equals("career objective")
                || n.matches("professional profile.*")
                || (n.contains("summary") && n.length() <= 42);
    }

    private static boolean matchesSkills(String n) {
        return n.equals("skills")
                || n.equals("technical skills")
                || n.equals("core competencies")
                || n.equals("key skills")
                || n.equals("skills & expertise")
                || n.equals("expertise")
                || ((n.contains("skill") || n.contains("competenc")) && n.length() <= 48)
                || (n.contains("technologies") && n.length() <= 42);
    }

    private static boolean matchesExperience(String n) {
        return n.equals("experience")
                || n.equals("work experience")
                || n.equals("professional experience")
                || n.equals("employment")
                || n.equals("employment history")
                || n.equals("career history")
                || n.equals("internships")
                || n.equals("internship")
                || (n.contains("experience") && n.length() <= 48);
    }

    private static boolean matchesProjects(String n) {
        return n.equals("projects")
                || n.equals("project")
                || n.equals("personal projects")
                || n.equals("key projects")
                || (n.contains("project") && !n.contains("experience") && n.length() <= 38);
    }

    private static boolean matchesEducation(String n) {
        return n.equals("education")
                || n.equals("academic background")
                || n.equals("academics")
                || n.equals("qualifications")
                || n.equals("academic")
                || (n.contains("education") && n.length() <= 48);
    }

    private static boolean matchesNoiseHeading(String n) {
        return n.contains("certification")
                || n.contains("reference")
                || n.contains("award")
                || n.contains("achievement")
                || n.contains("language")
                || n.contains("hobbies")
                || n.contains("declaration")
                || n.contains("publication");
    }

    private static String collapseSpaces(StringBuilder sb) {
        if (sb == null || sb.isEmpty()) {
            return "";
        }
        return sb.toString().replaceAll("\\s+", " ").trim();
    }

    private static String normalizeMultiline(StringBuilder sb) {
        if (sb == null || sb.isEmpty()) {
            return "";
        }
        return sb.toString().lines().map(String::strip).filter(l -> !l.isEmpty()).collect(Collectors.joining("\n")).trim();
    }

    static String buildShortSummary(String summarySection, String fullText) {
        String body = summarySection;
        if (body == null || body.isBlank()) {
            body = fallbackProseFromTop(fullText);
        }
        body = body.replaceAll("\\s+", " ").trim();
        if (body.isBlank()) {
            return "No summary section found. Add a “Professional Summary” heading or keep contact details at the top.";
        }
        List<String> sentences = splitSentences(body);
        StringBuilder out = new StringBuilder();
        for (String sent : sentences) {
            if (out.length() + sent.length() > SUMMARY_MAX_CHARS && !out.isEmpty()) {
                break;
            }
            if (!out.isEmpty()) {
                out.append(' ');
            }
            out.append(sent);
            if (out.length() >= SUMMARY_MAX_CHARS - 30) {
                break;
            }
            if (out.toString().split("\\s+").length > 95) {
                break;
            }
        }
        String result = out.toString().trim();
        if (result.length() > SUMMARY_MAX_CHARS) {
            result = result.substring(0, SUMMARY_MAX_CHARS - 1) + "…";
        }
        return result;
    }

    private static String fallbackProseFromTop(String fullText) {
        List<String> lines = List.of(fullText.split("\\R"));
        StringBuilder acc = new StringBuilder();
        int skipped = 0;
        for (String raw : lines) {
            String line = raw.strip();
            if (line.isBlank()) {
                if (!acc.isEmpty()) {
                    break;
                }
                continue;
            }
            if (skipped < 22 && isLikelyContactOrNoise(line)) {
                skipped++;
                continue;
            }
            if (classifyHeaderLine(line) != null) {
                break;
            }
            if (!acc.isEmpty()) {
                acc.append(' ');
            }
            acc.append(line);
            if (acc.length() > 400) {
                break;
            }
        }
        return acc.toString();
    }

    private static boolean isLikelyContactOrNoise(String line) {
        if (EMAIL.matcher(line).find() || URL.matcher(line).find() || PHONE.matcher(line).find()) {
            return true;
        }
        if (line.length() < 60 && line.split("\\s+").length <= 5 && !line.contains(".") && !line.contains(",")) {
            long letters = line.chars().filter(Character::isLetter).count();
            return letters >= 4 && !line.contains("@");
        }
        return false;
    }

    private static List<String> splitSentences(String text) {
        String[] rough = text.split("(?<=[.!?])\\s+");
        List<String> list = new ArrayList<>();
        for (String r : rough) {
            String s = r.strip();
            if (!s.isEmpty()) {
                list.add(s);
            }
        }
        if (list.isEmpty()) {
            list.add(text);
        }
        return list;
    }

    private static String inferSkillsFromFullText(String text) {
        Matcher m = KNOWN_TECH.matcher(text);
        Set<String> labels = new LinkedHashSet<>();
        Set<String> keys = new HashSet<>();
        int n = 0;
        while (m.find() && n < 36) {
            String raw = m.group().strip();
            String key = raw.toLowerCase(Locale.ROOT);
            if (keys.add(key)) {
                labels.add(raw);
                n++;
            }
        }
        if (labels.isEmpty()) {
            return null;
        }
        return String.join(", ", labels);
    }

    static String extractSkillsList(String skillsBlock) {
        if (skillsBlock == null || skillsBlock.isBlank()) {
            return null;
        }
        Set<String> seen = new LinkedHashSet<>();
        for (String line : skillsBlock.split("\\R")) {
            String l = line.replaceFirst("^[-–—•*]\\s*", "").strip();
            if (l.isEmpty()) {
                continue;
            }
            if (l.contains(",")) {
                for (String part : l.split(",")) {
                    addSkillToken(part, seen);
                }
            } else if (l.contains(";")) {
                for (String part : l.split(";")) {
                    addSkillToken(part, seen);
                }
            } else {
                addSkillToken(l, seen);
            }
        }
        if (seen.isEmpty()) {
            return null;
        }
        return String.join(", ", seen);
    }

    private static void addSkillToken(String raw, Set<String> seen) {
        String t = raw.strip();
        if (t.length() < 2 || t.length() > MAX_SKILL_TOKEN_LEN) {
            return;
        }
        if (t.matches("^\\d+$")) {
            return;
        }
        if (t.split("\\s+").length > 8) {
            return;
        }
        seen.add(t.replaceAll("\\s+", " "));
    }

    private static String truncate(String s, int max) {
        if (s == null || s.isBlank()) {
            return null;
        }
        String norm = s.replaceAll("[ \\t]+", " ");
        if (norm.length() <= max) {
            return norm.trim();
        }
        return norm.substring(0, max - 1).trim() + "…";
    }
}
