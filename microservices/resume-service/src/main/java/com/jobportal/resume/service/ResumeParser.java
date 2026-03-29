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
        if (text == null) {
            text = "";
        }

        ParsedResume parsed = new ParsedResume();
        parsed.setText(text);
        return ResumeSectionExtractor.enrich(parsed);
    }
}

