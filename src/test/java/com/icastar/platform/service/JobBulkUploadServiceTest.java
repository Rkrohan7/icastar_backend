package com.icastar.platform.service;

import com.icastar.platform.dto.superadmin.BulkUploadResponseDto;
import com.icastar.platform.entity.Job;
import com.icastar.platform.entity.User;
import com.icastar.platform.repository.JobRepository;
import com.icastar.platform.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class JobBulkUploadServiceTest {

    private JobRepository jobRepository;
    private UserRepository userRepository;
    private JobBulkUploadService service;
    private User recruiter;

    @BeforeEach
    void setUp() {
        jobRepository = mock(JobRepository.class);
        userRepository = mock(UserRepository.class);
        service = new JobBulkUploadService(jobRepository, userRepository);

        recruiter = new User();
        recruiter.setId(123L);
        recruiter.setRole(User.UserRole.RECRUITER);
        when(userRepository.findById(123L)).thenReturn(Optional.of(recruiter));
    }

    @Test
    void processPersistsImportedJobsAsActive() {
        MockMultipartFile file = csvFile(futureDeadlineRow());
        AtomicReference<Job> savedJob = new AtomicReference<>();
        doAnswer(invocation -> {
            Iterable<?> jobs = invocation.getArgument(0);
            Object job = jobs.iterator().next();
            if (job instanceof Job importedJob) {
                savedJob.set(importedJob);
            }
            return null;
        }).when(jobRepository).saveAll(any());

        BulkUploadResponseDto response = service.process(file);

        assertEquals(1, response.getSuccessCount());
        assertEquals(0, response.getFailureCount());
        verify(jobRepository).saveAll(any());
        assertNotNull(savedJob.get());
        assertEquals(Job.JobStatus.ACTIVE, savedJob.get().getStatus());
        assertEquals(Boolean.TRUE, savedJob.get().getIsActive());
        assertNotNull(savedJob.get().getPublishedAt());
    }

    @Test
    void processRejectsExpiredDeadlineSoImportedJobCannotBeInvisible() {
        String expiredRow = String.join(",", Arrays.asList(
                "Expired job", "Description", "", "FULL_TIME", "", "", "false",
                "", "", "", "", LocalDate.now().minusDays(1).toString(), "", "123"));

        BulkUploadResponseDto response = service.process(csvFile(expiredRow));

        assertEquals(0, response.getSuccessCount());
        assertEquals(1, response.getFailureCount());
        verifyNoInteractions(jobRepository);
    }

    private MockMultipartFile csvFile(String row) {
        String csv = "title,description,requirements,jobType,experienceLevel,location,isRemote,"
                + "budgetMin,budgetMax,currency,skillsRequired,applicationDeadline,startDate,recruiterId\n"
                + row;
        return new MockMultipartFile(
                "file", "jobs.csv", "text/csv", csv.getBytes(StandardCharsets.UTF_8));
    }

    private String futureDeadlineRow() {
        return String.join(",", Arrays.asList(
                "Active job", "Description", "", "FULL_TIME", "", "", "false",
                "", "", "", "", LocalDate.now().plusDays(7).toString(), "", "123"));
    }
}
