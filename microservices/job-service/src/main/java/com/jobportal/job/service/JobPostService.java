package com.jobportal.job.service;

import com.jobportal.job.domain.JobPost;
import com.jobportal.job.repo.JobPostRepository;
import java.util.List;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class JobPostService {
    private final JobPostRepository jobs;

    public JobPostService(JobPostRepository jobs) {
        this.jobs = jobs;
    }

    @Transactional(readOnly = true)
    // Do not cache full list: empty DB was cached and hid jobs added later; list is small.
    public List<JobPost> list() {
        return jobs.findAll();
    }

    @Transactional(readOnly = true)
    @Cacheable(cacheNames = "job_posts", key = "#postId")
    public JobPost get(int postId) {
        return jobs.findById(postId).orElseThrow(() -> new NotFoundException("Job not found: " + postId));
    }

    @Transactional
    @CacheEvict(cacheNames = {"job_listings"}, allEntries = true)
    public JobPost create(JobPost job) {
        job.setPostId(null);
        return jobs.save(job);
    }

    @Transactional
    @CacheEvict(cacheNames = {"job_listings", "job_posts"}, allEntries = true)
    public JobPost update(int postId, JobPost changes) {
        JobPost existing = get(postId);
        existing.setPostProfile(changes.getPostProfile());
        existing.setPostDesc(changes.getPostDesc());
        existing.setReqExperience(changes.getReqExperience());
        existing.setPostTechStack(changes.getPostTechStack());
        return jobs.save(existing);
    }

    @Transactional
    @CacheEvict(cacheNames = {"job_listings", "job_posts"}, allEntries = true)
    public void delete(int postId) {
        if (!jobs.existsById(postId)) {
            throw new NotFoundException("Job not found: " + postId);
        }
        jobs.deleteById(postId);
    }
}

