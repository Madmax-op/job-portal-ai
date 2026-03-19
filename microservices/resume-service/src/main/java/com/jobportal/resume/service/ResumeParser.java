package com.jobportal.resume.service;

import java.io.File;
import java.io.IOException;
import org.apache.tika.Tika;
import org.apache.tika.exception.TikaException;
import org.springframework.stereotype.Component;

/**
 * Low-level parser that uses Apache Tika only.
 * An AI enrichment component can later decorate ParsedResume with richer fields.
 */
@Component
public class ResumeParser {
    private final Tika tika = new Tika();

    public ParsedResume parse(File file) throws IOException, TikaException {
        String text = tika.parseToString(file);

        ParsedResume parsed = new ParsedResume();
        parsed.setText(text);

        // Minimal, placeholder extraction logic (kept simple for now).
        // Later, an AI service can fill summary/skills/experience/education properly.
        parsed.setSummary(null);
        parsed.setSkills(null);
        parsed.setExperience(null);
        parsed.setEducation(null);

        return parsed;
    }
}

