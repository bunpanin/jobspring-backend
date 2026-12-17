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
import jobspring_backend.features.Candidates.Skill.SkillService;
import jobspring_backend.features.Candidates.SocialMedia.SocialMediaService;
import jobspring_backend.features.Candidates.SocialMedia.dto.requests.CreateSocialMediaRequest;
import jobspring_backend.features.Candidates.SocialMedia.dto.responses.SocialMediaResponse;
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
        CandidateService candidateService = new CandidateServiceImpl(repository, fixture.levels,
            fixture.educations, fixture.experiences, fixture.languages, fixture.achievements,
            fixture.references, mock(SkillService.class));
        CreateWholeCandidateServiceImpl service = new CreateWholeCandidateServiceImpl(
            candidateService, fixture.educations, fixture.experiences, fixture.languages,
            fixture.achievements, fixture.references, fixture.socialMedia, VALIDATORS.getValidator());
        CreateWholeCandidateRequest request = new CreateWholeCandidateRequest(
            "Finance", null, null, "Updated description", null, null, null, null, null, null);

        CreateWholeCandidateResponse result = service.save(7L, request);

        assertEquals(7L, result.candidate().candidateId());
        assertEquals("panin", result.candidate().userId());
        assertEquals("Finance", result.candidate().industry());
        assertEquals("Updated description", result.candidate().description());
        assertEquals("Existing address", result.candidate().address());
        assertEquals("Existing city", result.candidate().city());
        assertEquals("Cambodia", result.candidate().country());
        assertEquals("existing-github", existing.getGithubUsername());
        assertEquals("existing-linkedin", existing.getLinkedinUsername());
        assertEquals("https://existing.example.com", existing.getPortfolio());
        assertEquals(3L, existing.getJobLevel().getJobLevelId());
        assertEquals("male", result.candidate().gender());
        assertEquals("012345678", result.candidate().contactNumber());
        assertEquals(LocalDate.of(2000, 1, 1), result.candidate().dateOfBirth());
        assertEquals("Developer", existing.getJobTitle());
        verify(repository, never()).save(any());
        verifyNoInteractions(fixture.educations, fixture.experiences, fixture.languages, fixture.achievements, fixture.references, fixture.socialMedia);
    }

    @Test
    void createsChildrenWithoutChangingAnyProfileFieldsWhenOnlyAListIsProvided() {
        Fixture fixture = new Fixture();
        when(fixture.languages.createMultiple(anyList())).thenReturn(List.of());
        CreateWholeCandidateRequest request = new CreateWholeCandidateRequest(
            null, null, null, null, null, null,
            List.of(new CreateCandidateLanguageRequest(null, "English", 1L)), null, null, null);

        fixture.service.save(7L, request);

        verify(fixture.candidates).update(7L, new UpdateCandidateRequest(
            null, null, null, null, null, null, null, null, null, null, null, null, null));
        verify(fixture.candidates, never()).create(any());
        verify(fixture.languages).createMultiple(List.of(new CreateCandidateLanguageRequest(7L, "English", 1L)));
        verifyNoInteractions(fixture.levels, fixture.educations, fixture.experiences, fixture.achievements, fixture.references, fixture.socialMedia);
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
        verifyNoInteractions(fixture.educations, fixture.experiences, fixture.languages, fixture.achievements, fixture.references, fixture.socialMedia);
    }

    @Test
    void updatesTheExistingCandidateFromTheFlatJsonFieldsAndSkipsEmptyLists() {
        Fixture fixture = new Fixture();

        CreateWholeCandidateResponse result = fixture.service.save(7L, fixture.request(null, null, null, null, null));

        ArgumentCaptor<UpdateCandidateRequest> captor = ArgumentCaptor.forClass(UpdateCandidateRequest.class);
        verify(fixture.candidates).update(eq(7L), captor.capture());
        verify(fixture.candidates, never()).create(any());
        assertNull(captor.getValue().jobLevelId());
        assertEquals("Information Technology", captor.getValue().industry());
        assertEquals("Phnom Penh", captor.getValue().address());
        assertEquals("Phnom Penh", captor.getValue().city());
        assertNull(captor.getValue().country());
        assertNull(captor.getValue().githubUsername());
        assertNull(captor.getValue().linkedinUsername());
        assertNull(captor.getValue().portfolio());
        assertEquals("Backend developer", captor.getValue().description());
        assertEquals(7L, result.candidate().candidateId());
        assertEquals(List.of(), result.educations());
        assertEquals(List.of(), result.workExperiences());
        assertEquals(List.of(), result.languages());
        assertEquals(List.of(), result.achievements());
        assertEquals(List.of(), result.references());
        assertEquals(List.of(), result.socialMedia());
        verifyNoInteractions(fixture.educations, fixture.experiences, fixture.languages, fixture.achievements, fixture.references, fixture.socialMedia);
    }

    @Test
    void reusesAllExistingChildDtosWithTheExistingCandidateIdAndDefaultCreator() {
        Fixture fixture = new Fixture();
        when(fixture.educations.createMultiple(anyList())).thenReturn(List.of());
        when(fixture.experiences.createMultiple(anyList())).thenReturn(List.of());
        when(fixture.languages.createMultiple(anyList())).thenReturn(List.of());
        when(fixture.achievements.createMultiple(anyList())).thenReturn(List.of());
        when(fixture.references.createMultiple(anyList())).thenReturn(List.of());
        when(fixture.socialMedia.createMultiple(anyList())).thenReturn(List.of());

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
        verify(fixture.socialMedia).createMultiple(List.of(
            new CreateSocialMediaRequest(7L, "GitHub", "https://github.com/panin-dev")
        ));
    }

    @Test
    void rejectsAnIndustryExceedingTheExistingCandidateDtoLimit() {
        Fixture fixture = new Fixture();
        CreateWholeCandidateRequest request = new CreateWholeCandidateRequest(
            "a".repeat(51), null, null, null, null, null, null, null, null, null);

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
            () -> fixture.service.save(7L, request));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verify(fixture.candidates, never()).update(anyLong(), any());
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
        verifyNoInteractions(fixture.educations, fixture.experiences, fixture.languages, fixture.achievements, fixture.references, fixture.socialMedia);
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

    @Test
    void createsSocialMediaUsingThePathCandidateIdAndReturnsSavedRecords() {
        Fixture fixture = new Fixture();
        List<SocialMediaResponse> saved = List.of(
            new SocialMediaResponse(31L, 7L, "GitHub", "https://github.com/panin-dev", LocalDate.of(2026, 12, 17)),
            new SocialMediaResponse(32L, 7L, "LinkedIn", "https://linkedin.com/in/panin", LocalDate.of(2026, 12, 17))
        );
        when(fixture.socialMedia.createMultiple(anyList())).thenReturn(saved);
        CreateWholeCandidateRequest request = fixture.socialMediaRequest(List.of(
            new CreateSocialMediaRequest(999L, "GitHub", "https://github.com/panin-dev"),
            new CreateSocialMediaRequest(null, "LinkedIn", "https://linkedin.com/in/panin")
        ));

        CreateWholeCandidateResponse result = fixture.service.save(7L, request);

        verify(fixture.socialMedia).createMultiple(List.of(
            new CreateSocialMediaRequest(7L, "GitHub", "https://github.com/panin-dev"),
            new CreateSocialMediaRequest(7L, "LinkedIn", "https://linkedin.com/in/panin")
        ));
        assertEquals(saved, result.socialMedia());
        assertEquals(7L, result.candidate().candidateId());
        verifyNoInteractions(fixture.educations, fixture.experiences, fixture.languages,
            fixture.achievements, fixture.references);
    }

    @Test
    void skipsAnExplicitlyEmptySocialMediaList() {
        Fixture fixture = new Fixture();

        CreateWholeCandidateResponse result = fixture.service.save(7L, fixture.socialMediaRequest(List.of()));

        assertEquals(List.of(), result.socialMedia());
        verifyNoInteractions(fixture.socialMedia);
    }

    @Test
    void validatesSocialMediaNamesBeforeSavingAnyChildren() {
        for (String name : Arrays.asList(null, "", "   ", "a".repeat(101))) {
            Fixture fixture = new Fixture();
            CreateWholeCandidateRequest request = fixture.socialMediaRequest(List.of(
                new CreateSocialMediaRequest(null, name, null)
            ));

            ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> fixture.service.save(7L, request));

            assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
            verifyNoInteractions(fixture.educations, fixture.experiences, fixture.languages,
                fixture.achievements, fixture.references, fixture.socialMedia);
        }
    }

    @Test
    void rejectsNullSocialMediaEntriesBeforeUpdatingTheCandidate() {
        Fixture fixture = new Fixture();
        CreateWholeCandidateRequest request = fixture.socialMediaRequest(
            Arrays.asList((CreateSocialMediaRequest) null)
        );

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
            () -> fixture.service.save(7L, request));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verify(fixture.candidates, never()).update(anyLong(), any());
        verifyNoInteractions(fixture.socialMedia);
    }

    @Test
    void rollsBackTheOuterTransactionWhenSavingSocialMediaFails() {
        Fixture fixture = new Fixture();
        RecordingTransactions transactions = new RecordingTransactions();
        TransactionInterceptor interceptor = new TransactionInterceptor();
        interceptor.setTransactionManager(transactions);
        interceptor.setTransactionAttributeSource(new AnnotationTransactionAttributeSource());
        ProxyFactory proxy = new ProxyFactory(fixture.service);
        proxy.setInterfaces(CreateWholeCandidateService.class);
        proxy.addAdvice(interceptor);
        CreateWholeCandidateService service = (CreateWholeCandidateService) proxy.getProxy();
        when(fixture.socialMedia.createMultiple(anyList())).thenThrow(
            new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid social media")
        );

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
            () -> service.save(7L, fixture.socialMediaRequest(List.of(
                new CreateSocialMediaRequest(null, "GitHub", null)
            ))));

        assertEquals("Invalid social media", exception.getReason());
        assertEquals(0, transactions.commits);
        assertEquals(1, transactions.rollbacks);
    }

    @Test
    void validatesSocialMediaLinkLengthBeforeSavingChildren() {
        Fixture fixture = new Fixture();
        CreateWholeCandidateRequest request = fixture.socialMediaRequest(List.of(
            new CreateSocialMediaRequest(null, "GitHub", "a".repeat(2049))
        ));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
            () -> fixture.service.save(7L, request));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verifyNoInteractions(fixture.educations, fixture.experiences, fixture.languages,
            fixture.achievements, fixture.references, fixture.socialMedia);
    }

    private static class Fixture {
        final CandidateService candidates = mock(CandidateService.class);
        final JobLevelRepository levels = mock(JobLevelRepository.class);
        final EducationService educations = mock(EducationService.class);
        final WorkExperienceService experiences = mock(WorkExperienceService.class);
        final LanguageService languages = mock(LanguageService.class);
        final AchievementService achievements = mock(AchievementService.class);
        final ReferenceService references = mock(ReferenceService.class);
        final SocialMediaService socialMedia = mock(SocialMediaService.class);
        final CreateWholeCandidateServiceImpl service = new CreateWholeCandidateServiceImpl(
            candidates, educations, experiences, languages, achievements, references, socialMedia, VALIDATORS.getValidator());

        Fixture() {
            when(candidates.update(eq(7L), any())).thenReturn(new CandidateResponse(
                7L, "panin", null, null, null, "Information Technology",
                "Phnom Penh", "Phnom Penh", "Cambodia", "Backend developer",
                false, LocalDate.of(2026, 12, 16),
                null, null, null, null, null, null));
        }

        CreateWholeCandidateRequest request(List<CreateEducationRequest> education,
                List<CreateWorkExperienceRequest> work, List<CreateCandidateLanguageRequest> language,
                List<CreateAchievementRequest> achievement, List<CreateReferenceRequest> reference) {
            return new CreateWholeCandidateRequest("Information Technology", "Phnom Penh", "Phnom Penh",
                "Backend developer", education, work, language, achievement, reference, null);
        }

        CreateWholeCandidateRequest socialMediaRequest(List<CreateSocialMediaRequest> socialMedia) {
            return new CreateWholeCandidateRequest(
                null, null, null, null, null, null, null, null, null, socialMedia
            );
        }

        CreateWholeCandidateRequest fullRequest() {
            return new CreateWholeCandidateRequest(
                "Information Technology", "Phnom Penh", "Phnom Penh", "Backend developer",
                List.of(new CreateEducationRequest(999L, "University", 2L, "Computer Science", "Phnom Penh",
                    "Cambodia", LocalDate.of(2020, 1, 1), LocalDate.of(2024, 1, 1), false, false, null)),
                List.of(new CreateWorkExperienceRequest(null, "Developer", 3L, "Company", null, "Phnom Penh",
                    "Cambodia", null, LocalDate.of(2024, 1, 1), null, true, "Build APIs")),
                List.of(new CreateCandidateLanguageRequest(null, "English", 1L)),
                List.of(new CreateAchievementRequest(null, "Certificate", LocalDate.of(2025, 1, 1), "Passed", null)),
                List.of(new CreateReferenceRequest(null, "Manager", "Lead", "Company", "012345678", null, null)),
                List.of(new CreateSocialMediaRequest(999L, "GitHub", "https://github.com/panin-dev")));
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
