package com.jobportal.resume.repo;

import com.jobportal.resume.domain.Resume;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ResumeRepository extends JpaRepository<Resume, Long> {
    List<Resume> findByUsernameOrderByUploadedAtDesc(String username);
    Optional<Resume> findFirstByUsernameOrderByUploadedAtDesc(String username);
}

