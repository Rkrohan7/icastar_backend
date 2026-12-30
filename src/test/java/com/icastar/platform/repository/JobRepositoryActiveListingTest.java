package com.icastar.platform.repository;

import com.icastar.platform.entity.Job;
import com.icastar.platform.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;

@DataJpaTest
@ActiveProfiles("test")
class JobRepositoryActiveListingTest {

    @Autowired
    private JobRepository jobRepository;

    @Autowired
    private UserRepository userRepository;

    private User recruiter;

    @BeforeEach
    void setUp() {
        jobRepository.deleteAll();
        userRepository.deleteAll();

        recruiter = new User();
        recruiter.setEmail("jobs-recruiter@example.com");
        recruiter.setMobile("9876543210");
        recruiter.setRole(User.UserRole.RECRUITER);
        recruiter.setStatus(User.UserStatus.ACTIVE);
        recruiter.setAccountStatus(User.AccountStatus.ACTIVE);
        recruiter.setCreatedAt(LocalDateTime.now());
        recruiter = userRepository.save(recruiter);

        jobRepository.save(job("Visible active job", Job.JobStatus.ACTIVE, LocalDate.now(), true, null));
        jobRepository.save(job("Expired active job", Job.JobStatus.ACTIVE, LocalDate.now().minusDays(1), true, null));
        jobRepository.save(job("Draft job", Job.JobStatus.DRAFT, null, true, null));
        jobRepository.save(job("Closed job", Job.JobStatus.CLOSED, null, true, null));
        jobRepository.save(job("Inactive row", Job.JobStatus.ACTIVE, null, false, null));
        jobRepository.save(job("Deleted row", Job.JobStatus.ACTIVE, null, true, LocalDateTime.now()));
    }

    @Test
    void activePageAndTotalExcludeDraftClosedExpiredInactiveAndDeletedJobs() {
        LocalDate today = LocalDate.now();

        Page<Job> result = jobRepository.findJobsWithFilters(
                null, null, null, Job.JobStatus.ACTIVE, true, today,
                null, null, null, null, null, null, PageRequest.of(0, 12));

        assertEquals(1, result.getTotalElements());
        assertEquals(1, result.getTotalPages());
        assertEquals("Visible active job", result.getContent().get(0).getTitle());
    }

    private Job job(
            String title, Job.JobStatus status, LocalDate deadline, boolean isActive, LocalDateTime deletedAt) {
        Job job = new Job();
        job.setRecruiter(recruiter);
        job.setTitle(title);
        job.setStatus(status);
        job.setApplicationDeadline(deadline);
        job.setIsActive(isActive);
        job.setDeletedAt(deletedAt);
        job.setCreatedAt(LocalDateTime.now());
        job.setUpdatedAt(LocalDateTime.now());
        return job;
    }
}
