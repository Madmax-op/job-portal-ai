package com.jobportal.job.service;

import com.jobportal.job.domain.JobPost;
import com.jobportal.job.repo.JobPostRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class JobPostService {
    private final JobPostRepository jobs;

    public JobPostService(JobPostRepository jobs) {
        this.jobs = jobs;
    }

    @Transactional(readOnly = true)
    public List<JobPost> list() {
        return jobs.findAll();
    }

    @Transactional(readOnly = true)
    public JobPost get(int postId) {
        return jobs.findById(postId).orElseThrow(() -> new NotFoundException("Job not found: " + postId));
    }

    @Transactional
    public JobPost create(JobPost job) {
        job.setPostId(null);
        return jobs.save(job);
    }

    @Transactional
    public JobPost update(int postId, JobPost changes) {
        JobPost existing = get(postId);
        existing.setPostProfile(changes.getPostProfile());
        existing.setPostDesc(changes.getPostDesc());
        existing.setReqExperience(changes.getReqExperience());
        existing.setPostTechStack(changes.getPostTechStack());
        return jobs.save(existing);
    }

    @Transactional
    public void delete(int postId) {
        if (!jobs.existsById(postId)) {
            throw new NotFoundException("Job not found: " + postId);
        }
        jobs.deleteById(postId);
    }
}

