package jobspring_backend.features.Candidate;

import jobspring_backend.features.Candidates.Achievement.AchievementService;
import jobspring_backend.features.Candidates.Achievement.dto.responses.AchievementResponse;
import jobspring_backend.features.Candidates.Candidate.CandidateController;
import jobspring_backend.features.Candidates.Candidate.CandidateRepository;
import jobspring_backend.features.Candidates.Candidate.CandidateServiceImpl;
import jobspring_backend.features.Candidates.Candidate.entity.Candidate;
import jobspring_backend.features.Candidates.Education.EducationService;
import jobspring_backend.features.Candidates.Education.dto.responses.EducationResponse;
import jobspring_backend.features.Candidates.JobLevel.JobLevelRepository;
import jobspring_backend.features.Candidates.JobLevel.entity.JobLevel;
import jobspring_backend.features.Candidates.Language.LanguageService;
import jobspring_backend.features.Candidates.Language.dto.responses.CandidateLanguageResponse;
import jobspring_backend.features.Candidates.Reference.ReferenceService;
import jobspring_backend.features.Candidates.Reference.dto.responses.ReferenceResponse;
import jobspring_backend.features.Candidates.Skill.SkillService;
import jobspring_backend.features.Candidates.Skill.dto.responses.SkillResponse;
import jobspring_backend.features.Candidates.WorkExperience.WorkExperienceService;
import jobspring_backend.features.Candidates.WorkExperience.dto.responses.WorkExperienceResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class CandidateGetByIdTest {

    @Mock private CandidateRepository candidates;
    @Mock private JobLevelRepository jobLevels;
    @Mock private EducationService educations;
    @Mock private WorkExperienceService workExperiences;
    @Mock private LanguageService languages;
    @Mock private AchievementService achievements;
    @Mock private ReferenceService references;
    @Mock private SkillService skills;
    @InjectMocks private CandidateServiceImpl service;

    private AutoCloseable mocks;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mocks = MockitoAnnotations.openMocks(this);
        mvc = MockMvcBuilders.standaloneSetup(new CandidateController(service)).build();
    }

    @AfterEach
    void tearDown() throws Exception {
        mocks.close();
    }

    @Test
    void returnsTheProfileAndAllSixListsForTheRequestedCandidate() throws Exception {
        LocalDate date = LocalDate.of(2025, 1, 1);
        when(candidates.findByCandidateIdAndIsDeletedFalse(7L)).thenReturn(Optional.of(candidate()));
        when(educations.getByCandidateId(7L)).thenReturn(List.of(new EducationResponse(
            11L, 7L, "University", 2L, "Bachelor", 3L, "Computer Science", "Phnom Penh",
            "Cambodia", date, null, true, "panin", date)));
        when(workExperiences.getByCandidateId(7L)).thenReturn(List.of(new WorkExperienceResponse(
            12L, 7L, "Backend Developer", 3L, "Senior Level", "Example Company", 1L, "Full-time",
            "Phnom Penh", "Cambodia", date, null, true, "Build APIs", "panin", date)));
        when(languages.getByCandidateId(7L)).thenReturn(List.of(
            new CandidateLanguageResponse(7L, 13L, "English", "Advanced")));
        when(achievements.getByCandidateId(7L)).thenReturn(List.of(new AchievementResponse(
            14L, 7L, "Java Certificate", date, "Certification", "panin", date)));
        when(references.getByCandidateId(7L)).thenReturn(List.of(new ReferenceResponse(
            15L, 7L, "Example Manager", "Lead", "Example Company", "012345678",
            "manager@example.com", "panin", date)));
        when(skills.getByCandidateId(7L)).thenReturn(List.of(
            new SkillResponse(16L, "Java", 7L, "Backend development", date)));

        mvc.perform(get("/api/v1/candidates/7"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.candidateId").value(7))
            .andExpect(jsonPath("$.userId").value("panin"))
            .andExpect(jsonPath("$.jobLevelName").value("Senior Level"))
            .andExpect(jsonPath("$.industry").value("Information Technology"))
            .andExpect(jsonPath("$.address").value("Toul Kork"))
            .andExpect(jsonPath("$.city").value("Phnom Penh"))
            .andExpect(jsonPath("$.description").value("Backend developer"))
            .andExpect(jsonPath("$.educations.length()").value(1))
            .andExpect(jsonPath("$.educations[0].institution").value("University"))
            .andExpect(jsonPath("$.workExperiences.length()").value(1))
            .andExpect(jsonPath("$.workExperiences[0].jobTitle").value("Backend Developer"))
            .andExpect(jsonPath("$.languages.length()").value(1))
            .andExpect(jsonPath("$.languages[0].languageName").value("English"))
            .andExpect(jsonPath("$.achievements.length()").value(1))
            .andExpect(jsonPath("$.achievements[0].title").value("Java Certificate"))
            .andExpect(jsonPath("$.references.length()").value(1))
            .andExpect(jsonPath("$.references[0].fullName").value("Example Manager"))
            .andExpect(jsonPath("$.skills.length()").value(1))
            .andExpect(jsonPath("$.skills[0].skillName").value("Java"));
    }

    @Test
    void returnsEmptyArraysWhenTheCandidateHasNoRelatedRecords() throws Exception {
        when(candidates.findByCandidateIdAndIsDeletedFalse(7L)).thenReturn(Optional.of(candidate()));
        when(educations.getByCandidateId(7L)).thenReturn(List.of());
        when(workExperiences.getByCandidateId(7L)).thenReturn(List.of());
        when(languages.getByCandidateId(7L)).thenReturn(List.of());
        when(achievements.getByCandidateId(7L)).thenReturn(List.of());
        when(references.getByCandidateId(7L)).thenReturn(List.of());
        when(skills.getByCandidateId(7L)).thenReturn(List.of());

        mvc.perform(get("/api/v1/candidates/7"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.educations").isArray()).andExpect(jsonPath("$.educations").isEmpty())
            .andExpect(jsonPath("$.workExperiences").isArray()).andExpect(jsonPath("$.workExperiences").isEmpty())
            .andExpect(jsonPath("$.languages").isArray()).andExpect(jsonPath("$.languages").isEmpty())
            .andExpect(jsonPath("$.achievements").isArray()).andExpect(jsonPath("$.achievements").isEmpty())
            .andExpect(jsonPath("$.references").isArray()).andExpect(jsonPath("$.references").isEmpty())
            .andExpect(jsonPath("$.skills").isArray()).andExpect(jsonPath("$.skills").isEmpty());
    }

    @Test
    void returnsNotFoundWithoutLoadingRelatedRecordsForAMissingCandidate() throws Exception {
        when(candidates.findByCandidateIdAndIsDeletedFalse(99L)).thenReturn(Optional.empty());

        mvc.perform(get("/api/v1/candidates/99")).andExpect(status().isNotFound());

        verifyNoInteractions(educations, workExperiences, languages, achievements, references, skills);
    }

    @Test
    void listingCandidatesDoesNotLoadOrIncludeTheDetailLists() throws Exception {
        when(candidates.findAllByIsDeletedFalse()).thenReturn(List.of(candidate()));

        mvc.perform(get("/api/v1/candidates"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].candidateId").value(7))
            .andExpect(jsonPath("$[0].educations").doesNotHaveJsonPath())
            .andExpect(jsonPath("$[0].workExperiences").doesNotHaveJsonPath())
            .andExpect(jsonPath("$[0].languages").doesNotHaveJsonPath())
            .andExpect(jsonPath("$[0].achievements").doesNotHaveJsonPath())
            .andExpect(jsonPath("$[0].references").doesNotHaveJsonPath())
            .andExpect(jsonPath("$[0].skills").doesNotHaveJsonPath());

        verifyNoInteractions(educations, workExperiences, languages, achievements, references, skills);
    }

    private Candidate candidate() {
        return Candidate.builder().candidateId(7L).userId("panin")
            .jobLevel(JobLevel.builder().jobLevelId(3L).name("Senior Level").status(true).build())
            .industry("Information Technology").address("Toul Kork").city("Phnom Penh")
            .description("Backend developer").build();
    }
}
