package jobspring_backend.features.Company.Job;

import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import jobspring_backend.features.Companys.Company.CompanyRepository;
import jobspring_backend.features.Companys.Company.entity.Company;
import jobspring_backend.features.Companys.Job.JobRepository;
import jobspring_backend.features.Companys.Job.JobServiceImpl;
import jobspring_backend.features.Companys.Job.dto.requests.CreateJobRequest;
import jobspring_backend.features.Companys.Job.dto.requests.UpdateJobRequest;
import jobspring_backend.features.Companys.Job.dto.responses.JobResponse;
import jobspring_backend.features.Companys.Job.entity.Job;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

class JobServiceImplTest {

    private static final ValidatorFactory VALIDATION = Validation.buildDefaultValidatorFactory();

    @AfterAll
    static void closeValidation() {
        VALIDATION.close();
    }

    @Test
    void createNormalizesFieldsAndReturnsTheSavedJob() {
        JobRepository repository = mock(JobRepository.class);
        when(repository.save(any(Job.class))).thenAnswer(invocation -> {
            Job job = invocation.getArgument(0);
            job.setJobId(42L);
            job.prePersist();
            return job;
        });

        JobResponse result = service(repository).create(create(" Backend Developer ", "800", "1500", List.of(" Insurance ")));

        assertEquals(42L, result.jobId());
        assertEquals(7L, result.createdBy());
        assertEquals(1L, result.companyId());
        assertEquals("Backend Developer", result.jobTitle());
        assertEquals("IT", result.industry());
        assertEquals("MONTHLY", result.salaryType());
        assertEquals("USD", result.currency());
        assertEquals(new BigDecimal("800"), result.salaryMin());
        assertEquals(LocalDate.of(2027, 1, 31), result.dateline());
        assertEquals(false, result.salaryVisible());
        assertEquals(List.of("Insurance"), result.additionalBenefits());
        assertNotNull(result.createdAt());
    }

    @Test
    void missingAndInvalidRequestsAreRejectedBeforeSaving() {
        JobRepository repository = mock(JobRepository.class);
        JobServiceImpl service = service(repository);

        assertBadRequest(() -> service.create(null));
        assertBadRequest(() -> service.create(create(" ", "800", "1500", List.of())));
        assertBadRequest(() -> service.create(create("Developer", "1500", "800", List.of())));
        verifyNoInteractions(repository);
    }

    @Test
    void createMultipleValidatesEveryJobBeforeSavingAny() {
        JobRepository repository = mock(JobRepository.class);
        JobServiceImpl service = service(repository);

        assertBadRequest(() -> service.createMultiple(List.of()));
        assertBadRequest(() -> service.createMultiple(null));
        assertBadRequest(() -> service.createMultiple(List.of(
            create("Valid", "800", "1500", List.of()), create("Invalid", "2000", "1000", List.of())
        )));
        List<CreateJobRequest> withNull = new ArrayList<>();
        withNull.add(null);
        assertBadRequest(() -> service.createMultiple(withNull));
        verifyNoInteractions(repository);
    }

    @Test
    void createMultipleReturnsAllSavedJobsInRequestOrder() {
        JobRepository repository = mock(JobRepository.class);
        when(repository.saveAll(anyList())).thenAnswer(invocation -> {
            List<Job> jobs = invocation.getArgument(0);
            for (int i = 0; i < jobs.size(); i++) {
                jobs.get(i).setJobId((long) i + 1);
                jobs.get(i).prePersist();
            }
            return jobs;
        });

        List<JobResponse> result = service(repository).createMultiple(List.of(
            create("Java", "0", "0", null), create("React", "800", "1500", List.of("Insurance"))
        ));

        assertEquals(List.of("Java", "React"), result.stream().map(JobResponse::jobTitle).toList());
        assertEquals(List.of(1L, 2L), result.stream().map(JobResponse::jobId).toList());
        assertEquals(List.of(), result.get(0).additionalBenefits());
    }

    @Test
    void getAllMapsTheActiveJobsReturnedByTheRepository() {
        JobRepository repository = mock(JobRepository.class);
        when(repository.findAllByIsDeletedFalseOrderByJobIdDesc()).thenReturn(List.of(job(2L), job(1L)));

        List<JobResponse> result = service(repository).getAll();

        assertEquals(List.of(2L, 1L), result.stream().map(JobResponse::jobId).toList());
    }

    @Test
    void getByIdReturnsAnActiveJobAndMissingJobsReturn404() {
        JobRepository repository = mock(JobRepository.class);
        when(repository.findByJobIdAndIsDeletedFalse(1L)).thenReturn(Optional.of(job(1L)));
        JobServiceImpl service = service(repository);

        assertEquals(1L, service.getById(1L).jobId());
        ResponseStatusException error = assertThrows(ResponseStatusException.class, () -> service.getById(99L));
        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
    }

    @Test
    void updateReplacesAllFieldsAndClearsOmittedOptionalValues() {
        JobRepository repository = mock(JobRepository.class);
        Job job = job(1L);
        when(repository.findByJobIdAndIsDeletedFalse(1L)).thenReturn(Optional.of(job));

        JobResponse result = service(repository).update(1L, update(" New title ", "900", "1600"));

        assertEquals("New title", result.jobTitle());
        assertEquals(new BigDecimal("900"), job.getSalaryMin());
        assertEquals(true, job.getSalaryVisible());
        assertNull(job.getIndustry());
        assertNull(job.getLatitude());
        assertNull(job.getLocation());
        assertEquals(List.of(), job.getAdditionalBenefits());
        assertEquals(job.getCreatedAt(), result.createdAt());
        assertNotNull(result.updatedAt());
        assertEquals(7L, result.createdBy());
        assertEquals(1L, result.companyId());
    }

    @Test
    void invalidUpdateDoesNotChangeTheManagedEntity() {
        JobRepository repository = mock(JobRepository.class);
        Job job = job(1L);
        when(repository.findByJobIdAndIsDeletedFalse(1L)).thenReturn(Optional.of(job));

        assertBadRequest(() -> service(repository).update(1L, update("Changed", "2000", "1000")));

        assertEquals("Old title", job.getJobTitle());
        assertEquals(new BigDecimal("800"), job.getSalaryMin());
        assertEquals(List.of("Old benefit"), job.getAdditionalBenefits());
    }

    @Test
    void deleteMarksTheJobDeletedWithoutRemovingTheDatabaseRecord() {
        JobRepository repository = mock(JobRepository.class);
        Job job = job(1L);
        when(repository.findByJobIdAndIsDeletedFalse(1L)).thenReturn(Optional.of(job));

        service(repository).delete(1L);

        assertTrue(job.isDeleted());
        verify(repository, never()).delete(any(Job.class));
    }

    @Test
    void invalidIdsAreRejectedAndUnknownUpdatesAndDeletesReturn404() {
        JobServiceImpl service = service(mock(JobRepository.class));
        assertBadRequest(() -> service.getById(null));
        assertBadRequest(() -> service.getById(0L));
        assertEquals(HttpStatus.NOT_FOUND, assertThrows(ResponseStatusException.class,
            () -> service.update(99L, update("Title", "800", "1500"))).getStatusCode());
        assertEquals(HttpStatus.NOT_FOUND, assertThrows(ResponseStatusException.class,
            () -> service.delete(99L)).getStatusCode());
    }

    @Test
    void getByCompanyIdChecksTheCompanyAndMapsItsActiveJobs() {
        JobRepository jobs = mock(JobRepository.class);
        CompanyRepository companies = mock(CompanyRepository.class);
        when(companies.findByCompanyIdAndIsDeletedFalse(1L))
            .thenReturn(Optional.of(Company.builder().companyId(1L).build()));
        when(companies.findByCompanyIdAndIsDeletedFalse(2L))
            .thenReturn(Optional.of(Company.builder().companyId(2L).build()));
        when(jobs.findAllByCompany_CompanyIdAndIsDeletedFalseOrderByJobIdDesc(1L))
            .thenReturn(List.of(job(2L), job(1L)));
        JobServiceImpl service = new JobServiceImpl(jobs, companies, VALIDATION.getValidator());

        List<JobResponse> result = service.getByCompanyId(1L);

        assertEquals(List.of(2L, 1L), result.stream().map(JobResponse::jobId).toList());
        assertTrue(result.stream().allMatch(response -> response.companyId().equals(1L)));
        assertTrue(service.getByCompanyId(2L).isEmpty());
        assertBadRequest(() -> service.getByCompanyId(null));
        assertBadRequest(() -> service.getByCompanyId(0L));
        assertEquals(HttpStatus.NOT_FOUND, assertThrows(ResponseStatusException.class,
            () -> service.getByCompanyId(99L)).getStatusCode());
    }

    @Test
    void missingCompanyPreventsSingleAndBatchWrites() {
        JobRepository jobs = mock(JobRepository.class);
        CompanyRepository companies = mock(CompanyRepository.class);
        when(companies.findByCompanyIdAndIsDeletedFalse(1L))
            .thenReturn(Optional.of(Company.builder().companyId(1L).build()));
        JobServiceImpl service = new JobServiceImpl(jobs, companies, VALIDATION.getValidator());

        assertEquals(HttpStatus.NOT_FOUND, assertThrows(ResponseStatusException.class,
            () -> service.create(create("Java", "800", "1500", List.of(), 99L))).getStatusCode());
        assertEquals(HttpStatus.NOT_FOUND, assertThrows(ResponseStatusException.class,
            () -> service.createMultiple(List.of(
                create("Java", "800", "1500", List.of(), 1L),
                create("React", "800", "1500", List.of(), 99L)
            ))).getStatusCode());
        verifyNoInteractions(jobs);
    }

    @Test
    void legacyJobsWithoutACompanyRemainReadable() {
        JobRepository jobs = mock(JobRepository.class);
        Job legacy = job(1L);
        legacy.setCompany(null);
        when(jobs.findByJobIdAndIsDeletedFalse(1L)).thenReturn(Optional.of(legacy));

        assertNull(service(jobs).getById(1L).companyId());
    }

    private JobServiceImpl service(JobRepository repository) {
        CompanyRepository companies = mock(CompanyRepository.class);
        when(companies.findByCompanyIdAndIsDeletedFalse(1L))
            .thenReturn(Optional.of(Company.builder().companyId(1L).isDeleted(false).build()));
        return new JobServiceImpl(repository, companies, VALIDATION.getValidator());
    }

    private void assertBadRequest(Runnable action) {
        assertEquals(HttpStatus.BAD_REQUEST, assertThrows(ResponseStatusException.class, action::run).getStatusCode());
    }

    private CreateJobRequest create(String title, String min, String max, List<String> benefits) {
        return create(title, min, max, benefits, 1L);
    }

    private CreateJobRequest create(String title, String min, String max, List<String> benefits, Long companyId) {
        return new CreateJobRequest(title, " IT ", " FULL_TIME ", " ONSITE ", "012345678",
            "careers@example.com", " Phnom Penh ", " Toul Kork ", LocalDate.of(2027, 1, 31),
            " Office ", new BigDecimal("11.5564"), new BigDecimal("104.9282"), " MONTHLY ",
            new BigDecimal(min), new BigDecimal(max), " USD ", false, benefits,
            " Build APIs ", " Java experience ", 7L, companyId);
    }

    private UpdateJobRequest update(String title, String min, String max) {
        return new UpdateJobRequest(title, null, null, null, "098765432", "hr@example.com",
            null, null, LocalDate.of(2027, 2, 28), null, null, null, "MONTHLY",
            new BigDecimal(min), new BigDecimal(max), "USD", true, null, "New description", "New requirements");
    }

    private Job job(Long id) {
        Job job = Job.builder().jobId(id).company(Company.builder().companyId(1L).build()).createdBy(7L).jobTitle("Old title").industry("IT")
            .contactNumber("012345678").email("hr@example.com").dateline(LocalDate.of(2027, 1, 31))
            .location("Old location").latitude(new BigDecimal("11.5")).longitude(new BigDecimal("104.9"))
            .salaryType("MONTHLY").salaryMin(new BigDecimal("800")).salaryMax(new BigDecimal("1500"))
            .currency("USD").salaryVisible(false).additionalBenefits(new ArrayList<>(List.of("Old benefit")))
            .description("Old description").requirements("Old requirements").build();
        job.prePersist();
        return job;
    }
}
