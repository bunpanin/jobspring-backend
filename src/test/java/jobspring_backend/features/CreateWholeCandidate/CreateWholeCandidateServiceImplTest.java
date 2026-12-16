package jobspring_backend.features.CreateWholeCandidate;

import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import jobspring_backend.features.Candidates.Achievement.AchievementService;
import jobspring_backend.features.Candidates.Achievement.dto.requests.CreateAchievementRequest;
import jobspring_backend.features.Candidates.Candidate.CandidateService;
import jobspring_backend.features.Candidates.Candidate.CandidateRepository;
import jobspring_backend.features.Candidates.Candidate.CandidateServiceImpl;
import jobspring_backend.features.Candidates.Candidate.entity.Candidate;
import jobspring_backend.features.Candidates.Candidate.dto.requests.UpdateCandidateRequest;
import jobspring_backend.features.Candidates.Candidate.dto.responses.CandidateResponse;
import jobspring_backend.features.Candidates.CreateWholeCandidate.CreateWholeCandidateService;
import jobspring_backend.features.Candidates.CreateWholeCandidate.CreateWholeCandidateServiceImpl;
import jobspring_backend.features.Candidates.CreateWholeCandidate.dto.requests.CreateWholeCandidateRequest;
import jobspring_backend.features.Candidates.CreateWholeCandidate.dto.responses.CreateWholeCandidateResponse;
import jobspring_backend.features.Candidates.Education.EducationService;
import jobspring_backend.features.Candidates.Education.dto.requests.CreateEducationRequest;
import jobspring_backend.features.Candidates.JobLevel.JobLevelRepository;
import jobspring_backend.features.Candidates.JobLevel.entity.JobLevel;
import jobspring_backend.features.Candidates.Language.LanguageService;
import jobspring_backend.features.Candidates.Language.dto.requests.CreateCandidateLanguageRequest;
import jobspring_backend.features.Candidates.Reference.ReferenceService;
import jobspring_backend.features.Candidates.Reference.dto.requests.CreateReferenceRequest;
import jobspring_backend.features.Candidates.WorkExperience.WorkExperienceService;
import jobspring_backend.features.Candidates.WorkExperience.dto.requests.CreateWorkExperienceRequest;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.AnnotationTransactionAttributeSource;
import org.springframework.transaction.interceptor.TransactionInterceptor;
import org.springframework.transaction.support.AbstractPlatformTransactionManager;
import org.springframework.transaction.support.DefaultTransactionStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class CreateWholeCandidateServiceImplTest {

    private static final ValidatorFactory VALIDATORS = Validation.buildDefaultValidatorFactory();

    @AfterAll
    static void closeValidators() {
        VALIDATORS.close();
    }

    @Test
    void updatesOnlyProvidedProfileFieldsAndPreservesAllOmittedFields() {
        Fixture fixture = new Fixture();
        CandidateRepository repository = mock(CandidateRepository.class);
        Candidate existing = Candidate.builder().candidateId(7L).userId("panin")
            .gender("male").contactNumber("012345678").dateOfBirth(LocalDate.of(2000, 1, 1))
            .jobTitle("Developer").jobLevel(JobLevel.builder().jobLevelId(3L).name("Senior Level").status(true).build())
            .industry("Information Technology").address("Existing address").city("Existing city").country("Cambodia")
            .githubUsername("existing-github").linkedinUsername("existing-linkedin")
            .portfolio("https://existing.example.com").description("Existing description").build();
        when(repository.findByCandidateIdAndIsDeletedFalse(7L)).thenReturn(Optional.of(existing));
        CandidateService candidateService = new CandidateServiceImpl(repository, fixture.levels);
        CreateWholeCandidateServiceImpl service = new CreateWholeCandidateServiceImpl(
            candidateService, fixture.levels, fixture.educations, fixture.experiences, fixture.languages,
            fixture.achievements, fixture.references, VALIDATORS.getValidator());
        CreateWholeCandidateRequest request = new CreateWholeCandidateRequest(
            null, "Finance", null, null, null, null, null, null, "Updated description", null, null, null, null, null);

        CreateWholeCandidateResponse result = service.save(7L, request);

        assertEquals(7L, result.candidate().candidateId());
        assertEquals("panin", result.candidate().userId());
        assertEquals("Finance", result.candidate().industry());
        assertEquals("Updated description", result.candidate().description());
        assertEquals("Existing address", result.candidate().address());
        assertEquals("Existing city", result.candidate().city());
        assertEquals("Cambodia", result.candidate().country());
        assertEquals("existing-github", result.candidate().githubUsername());
        assertEquals("existing-linkedin", result.candidate().linkedinUsername());
        assertEquals("https://existing.example.com", result.candidate().portfolio());
        assertEquals(3L, result.candidate().jobLevelId());
        assertEquals("male", result.candidate().gender());
        assertEquals("012345678", result.candidate().contactNumber());
        assertEquals(LocalDate.of(2000, 1, 1), result.candidate().dateOfBirth());
        assertEquals("Developer", result.candidate().jobTitle());
        verify(repository, never()).save(any());
        verifyNoInteractions(fixture.educations, fixture.experiences, fixture.languages, fixture.achievements, fixture.references);
    }

    @Test
    void createsChildrenWithoutChangingAnyProfileFieldsWhenOnlyAListIsProvided() {
        Fixture fixture = new Fixture();
        when(fixture.languages.createMultiple(anyList())).thenReturn(List.of());
        CreateWholeCandidateRequest request = new CreateWholeCandidateRequest(
            null, null, null, null, null, null, null, null, null, null, null,
            List.of(new CreateCandidateLanguageRequest(null, "English", 1L)), null, null);

        fixture.service.save(7L, request);

        verify(fixture.candidates).update(7L, new UpdateCandidateRequest(
            null, null, null, null, null, null, null, null, null, null, null, null, null));
        verify(fixture.candidates, never()).create(any());
        verify(fixture.languages).createMultiple(List.of(new CreateCandidateLanguageRequest(7L, "English", 1L)));
        verifyNoInteractions(fixture.levels, fixture.educations, fixture.experiences, fixture.achievements, fixture.references);
    }

    @Test
    void rejectsAMissingCandidateWithoutCreatingAProfileOrChildRecords() {
        Fixture fixture = new Fixture();
        when(fixture.candidates.update(eq(99L), any())).thenThrow(
            new ResponseStatusException(HttpStatus.NOT_FOUND, "Candidate not found with ID: 99"));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
            () -> fixture.service.save(99L, fixture.fullRequest()));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verify(fixture.candidates, never()).create(any());
        verifyNoInteractions(fixture.educations, fixture.experiences, fixture.languages, fixture.achievements, fixture.references);
    }

    @Test
    void updatesTheExistingCandidateFromTheFlatJsonFieldsAndSkipsEmptyLists() {
        Fixture fixture = new Fixture();

        CreateWholeCandidateResponse result = fixture.service.save(7L, fixture.request(null, null, null, null, null));

        ArgumentCaptor<UpdateCandidateRequest> captor = ArgumentCaptor.forClass(UpdateCandidateRequest.class);
        verify(fixture.candidates).update(eq(7L), captor.capture());
        verify(fixture.candidates, never()).create(any());
        assertEquals(3L, captor.getValue().jobLevelId());
        assertEquals("Information Technology", captor.getValue().industry());
        assertEquals("Phnom Penh", captor.getValue().address());
        assertEquals("Phnom Penh", captor.getValue().city());
        assertEquals("Cambodia", captor.getValue().country());
        assertEquals("panin-dev", captor.getValue().githubUsername());
        assertEquals("panin", captor.getValue().linkedinUsername());
        assertEquals("https://example.com", captor.getValue().portfolio());
        assertEquals("Backend developer", captor.getValue().description());
        assertEquals(7L, result.candidate().candidateId());
        assertEquals(List.of(), result.educations());
        assertEquals(List.of(), result.workExperiences());
        assertEquals(List.of(), result.languages());
        assertEquals(List.of(), result.achievements());
        assertEquals(List.of(), result.references());
        verifyNoInteractions(fixture.educations, fixture.experiences, fixture.languages, fixture.achievements, fixture.references);
    }

    @Test
    void reusesAllExistingChildDtosWithTheExistingCandidateIdAndDefaultCreator() {
        Fixture fixture = new Fixture();
        when(fixture.educations.createMultiple(anyList())).thenReturn(List.of());
        when(fixture.experiences.createMultiple(anyList())).thenReturn(List.of());
        when(fixture.languages.createMultiple(anyList())).thenReturn(List.of());
        when(fixture.achievements.createMultiple(anyList())).thenReturn(List.of());
        when(fixture.references.createMultiple(anyList())).thenReturn(List.of());

        fixture.service.save(7L, fixture.fullRequest());

        verify(fixture.educations).createMultiple(argThat(rows -> rows.size() == 1
            && rows.getFirst().candidateId().equals(7L)
            && rows.getFirst().institution().equals("University")
            && rows.getFirst().educationLevelId().equals(2L)
            && rows.getFirst().createdBy().equals("panin")));
        verify(fixture.experiences).createMultiple(argThat(rows -> rows.size() == 1
            && rows.getFirst().candidateId().equals(7L)
            && rows.getFirst().jobTitle().equals("Developer")
            && rows.getFirst().startDate().equals(LocalDate.of(2024, 1, 1))
            && rows.getFirst().createdBy().equals("panin")));
        verify(fixture.languages).createMultiple(argThat(rows -> rows.size() == 1
            && rows.getFirst().candidateId().equals(7L)
            && rows.getFirst().languageName().equals("English")
            && rows.getFirst().languageLevelId().equals(1L)));
        verify(fixture.achievements).createMultiple(argThat(rows -> rows.size() == 1
            && rows.getFirst().candidateId().equals(7L)
            && rows.getFirst().title().equals("Certificate")
            && rows.getFirst().createdBy().equals("panin")));
        verify(fixture.references).createMultiple(argThat(rows -> rows.size() == 1
            && rows.getFirst().candidateId().equals(7L)
            && rows.getFirst().fullName().equals("Manager")
            && rows.getFirst().createdBy().equals("panin")));
    }

    @Test
    void rejectsAnUnknownJobLevelBeforeUpdatingTheCandidate() {
        Fixture fixture = new Fixture();
        when(fixture.levels.findAllByStatusTrue()).thenReturn(List.of());

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
            () -> fixture.service.save(7L, fixture.request(null, null, null, null, null)));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verify(fixture.candidates, never()).create(any());
    }

    @Test
    void validatesExistingChildConstraintsAfterAssigningTheExistingCandidateId() {
        Fixture fixture = new Fixture();
        CreateEducationRequest invalid = new CreateEducationRequest(null, " ", 2L,
            null, null, null, null, null, false, false, null);

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
            () -> fixture.service.save(7L, fixture.request(List.of(invalid), null, null, null, null)));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        assertTrue(exception.getReason().contains("Institution is required"));
        verifyNoInteractions(fixture.educations, fixture.experiences, fixture.languages, fixture.achievements, fixture.references);
    }

    @Test
    void rejectsNullListEntriesAndAnInvalidCandidateId() {
        Fixture fixture = new Fixture();
        CreateWholeCandidateRequest nullEntry = fixture.request(Arrays.asList((CreateEducationRequest) null), null, null, null, null);

        ResponseStatusException nullException = assertThrows(ResponseStatusException.class,
            () -> fixture.service.save(7L, nullEntry));
        ResponseStatusException userException = assertThrows(ResponseStatusException.class,
            () -> fixture.service.save(0L, fixture.request(null, null, null, null, null)));

        assertEquals(HttpStatus.BAD_REQUEST, nullException.getStatusCode());
        assertEquals(HttpStatus.BAD_REQUEST, userException.getStatusCode());
        verify(fixture.candidates, never()).create(any());
    }

    @Test
    void rollsBackTheOuterTransactionWhenSavingAChildFails() {
        Fixture fixture = new Fixture();
        RecordingTransactions transactions = new RecordingTransactions();
        TransactionInterceptor interceptor = new TransactionInterceptor();
        interceptor.setTransactionManager(transactions);
        interceptor.setTransactionAttributeSource(new AnnotationTransactionAttributeSource());
        ProxyFactory proxy = new ProxyFactory(fixture.service);
        proxy.setInterfaces(CreateWholeCandidateService.class);
        proxy.addAdvice(interceptor);
        CreateWholeCandidateService service = (CreateWholeCandidateService) proxy.getProxy();
        when(fixture.educations.createMultiple(anyList())).thenReturn(List.of());
        when(fixture.experiences.createMultiple(anyList())).thenReturn(List.of());
        when(fixture.languages.createMultiple(anyList())).thenReturn(List.of());
        when(fixture.achievements.createMultiple(anyList())).thenReturn(List.of());
        when(fixture.references.createMultiple(anyList())).thenThrow(new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid reference"));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
            () -> service.save(7L, fixture.fullRequest()));

        assertEquals("Invalid reference", exception.getReason());
        assertEquals(0, transactions.commits);
        assertEquals(1, transactions.rollbacks);
    }

    private static class Fixture {
        final CandidateService candidates = mock(CandidateService.class);
        final JobLevelRepository levels = mock(JobLevelRepository.class);
        final EducationService educations = mock(EducationService.class);
        final WorkExperienceService experiences = mock(WorkExperienceService.class);
        final LanguageService languages = mock(LanguageService.class);
        final AchievementService achievements = mock(AchievementService.class);
        final ReferenceService references = mock(ReferenceService.class);
        final CreateWholeCandidateServiceImpl service = new CreateWholeCandidateServiceImpl(
            candidates, levels, educations, experiences, languages, achievements, references, VALIDATORS.getValidator());

        Fixture() {
            when(levels.findAllByStatusTrue()).thenReturn(List.of(JobLevel.builder()
                .jobLevelId(3L).name("Senior Level").status(true).build()));
            when(candidates.update(eq(7L), any())).thenReturn(new CandidateResponse(
                7L, "panin", null, null, null, null, 3L, "Senior Level", "Information Technology",
                "Phnom Penh", "Phnom Penh", "Cambodia", "panin-dev", "panin", "https://example.com",
                "Backend developer", false, LocalDate.of(2026, 12, 16)));
        }

        CreateWholeCandidateRequest request(List<CreateEducationRequest> education,
                List<CreateWorkExperienceRequest> work, List<CreateCandidateLanguageRequest> language,
                List<CreateAchievementRequest> achievement, List<CreateReferenceRequest> reference) {
            return new CreateWholeCandidateRequest("Senior Level", "Information Technology", "Phnom Penh",
                "Phnom Penh", "Cambodia", "panin-dev", "panin", "https://example.com", "Backend developer",
                education, work, language, achievement, reference);
        }

        CreateWholeCandidateRequest fullRequest() {
            return request(
                List.of(new CreateEducationRequest(999L, "University", 2L, "Computer Science", "Phnom Penh",
                    "Cambodia", LocalDate.of(2020, 1, 1), LocalDate.of(2024, 1, 1), false, false, null)),
                List.of(new CreateWorkExperienceRequest(null, "Developer", 3L, "Company", null, "Phnom Penh",
                    "Cambodia", null, LocalDate.of(2024, 1, 1), null, true, "Build APIs")),
                List.of(new CreateCandidateLanguageRequest(null, "English", 1L)),
                List.of(new CreateAchievementRequest(null, "Certificate", LocalDate.of(2025, 1, 1), "Passed", null)),
                List.of(new CreateReferenceRequest(null, "Manager", "Lead", "Company", "012345678", null, null)));
        }
    }

    private static class RecordingTransactions extends AbstractPlatformTransactionManager {
        int commits;
        int rollbacks;

        @Override
        protected Object doGetTransaction() { return new Object(); }

        @Override
        protected void doBegin(Object transaction, TransactionDefinition definition) { }

        @Override
        protected void doCommit(DefaultTransactionStatus status) { commits++; }

        @Override
        protected void doRollback(DefaultTransactionStatus status) { rollbacks++; }
    }
}
