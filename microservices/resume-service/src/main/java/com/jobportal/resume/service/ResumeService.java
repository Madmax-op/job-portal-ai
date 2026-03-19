package com.jobportal.resume.service;

import com.jobportal.resume.domain.Resume;
import com.jobportal.resume.repo.ResumeRepository;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.apache.tika.exception.TikaException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class ResumeService {
    private final ResumeRepository resumes;
    private final ResumeParser parser;
    private final Path baseDir;

    public ResumeService(
            ResumeRepository resumes,
            ResumeParser parser,
            @Value("${resume.storage.base-dir}") String baseDir
    ) {
        this.resumes = resumes;
        this.parser = parser;
        this.baseDir = Paths.get(baseDir);
    }

    public Resume uploadAndParse(String username, MultipartFile file) throws IOException, TikaException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("File must not be empty");
        }

        Files.createDirectories(baseDir);

        String originalFilename = file.getOriginalFilename();
        String extension = extractExtension(originalFilename);
        String uniqueName = UUID.randomUUID().toString() + extension;
        Path destination = baseDir.resolve(uniqueName);
        Files.copy(file.getInputStream(), destination);

        ParsedResume parsed = parser.parse(destination.toFile());

        Resume resume = new Resume();
        resume.setUsername(username);
        resume.setFileName(originalFilename != null ? originalFilename : uniqueName);
        resume.setFilePath(destination.toString());
        resume.setParsedText(parsed.getText());
        resume.setAiSummary(parsed.getSummary());
        resume.setExtractedSkills(parsed.getSkills());
        resume.setExperience(parsed.getExperience());
        resume.setEducation(parsed.getEducation());
        resume.setUploadedAt(Instant.now());
        resume.setLastUpdated(Instant.now());

        return resumes.save(resume);
    }

    public List<Resume> listForUser(String username) {
        return resumes.findByUsernameOrderByUploadedAtDesc(username);
    }

    public Resume latestForUser(String username) {
        return resumes.findFirstByUsernameOrderByUploadedAtDesc(username).orElse(null);
    }

    private String extractExtension(String filename) {
        if (filename == null) {
            return "";
        }
        int idx = filename.lastIndexOf('.');
        return idx == -1 ? "" : filename.substring(idx);
    }
}

