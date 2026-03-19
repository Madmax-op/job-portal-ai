package com.jobportal.job.api;

import com.jobportal.job.domain.JobPost;
import com.jobportal.job.service.JobPostService;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/jobs")
public class JobController {
    private final JobPostService jobPostService;

    public JobController(JobPostService jobPostService) {
        this.jobPostService = jobPostService;
    }

    // GET /api/jobs/all
    @GetMapping("/all")
    public List<JobPost> list() {
        return jobPostService.list();
    }

    // GET /api/jobs/post/{postId}
    @GetMapping("/post/{postId}")
    public JobPost get(@PathVariable int postId) {
        return jobPostService.get(postId);
    }

    // POST /api/jobs/post
    @PostMapping("/post")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyAuthority('ADMIN','RECRUITER')")
    public JobPost create(@RequestBody JobPost job) {
        return jobPostService.create(job);
    }

    // PUT /api/jobs/post/{postId}
    @PutMapping("/post/{postId}")
    @PreAuthorize("hasAnyAuthority('ADMIN','RECRUITER')")
    public JobPost update(@PathVariable int postId, @RequestBody JobPost job) {
        return jobPostService.update(postId, job);
    }

    // DELETE /api/jobs/post/{postId}
    @DeleteMapping("/post/{postId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAuthority('ADMIN')")
    public void delete(@PathVariable int postId) {
        jobPostService.delete(postId);
    }
}

