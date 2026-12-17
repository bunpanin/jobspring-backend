package jobspring_backend.features.CreateWholeCandidate;

import jobspring_backend.features.Candidates.CreateWholeCandidate.CreateWholeCandidateController;
import jobspring_backend.features.Candidates.CreateWholeCandidate.CreateWholeCandidateService;
import jobspring_backend.features.Candidates.CreateWholeCandidate.dto.requests.CreateWholeCandidateRequest;
import jobspring_backend.features.Candidates.CreateWholeCandidate.dto.responses.CreateWholeCandidateResponse;
import jobspring_backend.features.Candidates.SocialMedia.dto.responses.SocialMediaResponse;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class CreateWholeCandidateControllerTest {

    private static final String JSON = """
        {
          "industry": "Information Technology",
          "address": "Toul Kork",
          "city": "Phnom Penh",
          "description": "Backend developer",
          "educations": [],
          "workExperiences": [],
          "languages": [],
          "achievements": [],
          "references": [],
          "socialMedia": []
        }
        """;

    @Test
    void acceptsTheSuppliedFlatJsonForAnExistingCandidateAndReturnsOk() throws Exception {
        CreateWholeCandidateService service = mock(CreateWholeCandidateService.class);
        MockMvc mvc = MockMvcBuilders.standaloneSetup(new CreateWholeCandidateController(service)).build();
        when(service.save(eq(7L), any())).thenReturn(new CreateWholeCandidateResponse(
            null, List.of(), List.of(), List.of(), List.of(), List.of(), List.of()));

        mvc.perform(post("/api/v1/CreateWholeCandidate/7")
                .contentType(MediaType.APPLICATION_JSON).content(JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.educations").isEmpty())
            .andExpect(jsonPath("$.workExperiences").isEmpty())
            .andExpect(jsonPath("$.languages").isEmpty())
            .andExpect(jsonPath("$.achievements").isEmpty())
            .andExpect(jsonPath("$.references").isEmpty())
            .andExpect(jsonPath("$.socialMedia").isEmpty());

        ArgumentCaptor<CreateWholeCandidateRequest> request = ArgumentCaptor.forClass(CreateWholeCandidateRequest.class);
        verify(service).save(eq(7L), request.capture());
        assertEquals("Information Technology", request.getValue().industry());
        assertEquals("Toul Kork", request.getValue().address());
        assertEquals("Phnom Penh", request.getValue().city());
        assertEquals("Backend developer", request.getValue().description());
        assertTrue(request.getValue().educations().isEmpty());
        assertTrue(request.getValue().socialMedia().isEmpty());
    }

    @Test
    void acceptsExistingNestedDtosWithoutCandidateIds() throws Exception {
        CreateWholeCandidateService service = mock(CreateWholeCandidateService.class);
        MockMvc mvc = MockMvcBuilders.standaloneSetup(new CreateWholeCandidateController(service)).build();
        when(service.save(eq(7L), any())).thenReturn(new CreateWholeCandidateResponse(
            null, List.of(), List.of(), List.of(), List.of(), List.of(), List.of()));
        String json = JSON
            .replace("\"educations\": []", "\"educations\": [{\"institution\": \"University\", \"educationLevelId\": 2}]")
            .replace("\"workExperiences\": []", "\"workExperiences\": [{\"jobTitle\": \"Developer\", \"startDate\": \"2024-01-01\"}]")
            .replace("\"languages\": []", "\"languages\": [{\"languageName\": \"English\", \"languageLevelId\": 1}]")
            .replace("\"achievements\": []", "\"achievements\": [{\"title\": \"Certificate\", \"achievementDate\": \"2025-01-01\"}]")
            .replace("\"references\": []", "\"references\": [{\"fullName\": \"Manager\", \"email\": \"manager@example.com\"}]");

        mvc.perform(post("/api/v1/CreateWholeCandidate/7")
                .contentType(MediaType.APPLICATION_JSON).content(json))
            .andExpect(status().isOk());

        ArgumentCaptor<CreateWholeCandidateRequest> request = ArgumentCaptor.forClass(CreateWholeCandidateRequest.class);
        verify(service).save(eq(7L), request.capture());
        assertEquals("University", request.getValue().educations().getFirst().institution());
        assertEquals("Developer", request.getValue().workExperiences().getFirst().jobTitle());
        assertEquals("2024-01-01", request.getValue().workExperiences().getFirst().startDate().toString());
        assertEquals("English", request.getValue().languages().getFirst().languageName());
        assertEquals("Certificate", request.getValue().achievements().getFirst().title());
        assertEquals("Manager", request.getValue().references().getFirst().fullName());
    }

    @Test
    void acceptsOnlyChildRecordsForAnExistingCandidate() throws Exception {
        CreateWholeCandidateService service = mock(CreateWholeCandidateService.class);
        MockMvc mvc = MockMvcBuilders.standaloneSetup(new CreateWholeCandidateController(service)).build();
        when(service.save(eq(7L), any())).thenReturn(new CreateWholeCandidateResponse(
            null, List.of(), List.of(), List.of(), List.of(), List.of(), List.of()));

        mvc.perform(post("/api/v1/CreateWholeCandidate/7")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"languages\":[{\"languageName\":\"English\",\"languageLevelId\":1}]}"))
            .andExpect(status().isOk());

        ArgumentCaptor<CreateWholeCandidateRequest> request = ArgumentCaptor.forClass(CreateWholeCandidateRequest.class);
        verify(service).save(eq(7L), request.capture());
        assertEquals(1, request.getValue().languages().size());
        assertEquals("English", request.getValue().languages().getFirst().languageName());
        assertTrue(request.getValue().educations().isEmpty());
        assertTrue(request.getValue().socialMedia().isEmpty());
        assertEquals(null, request.getValue().industry());
    }

    @Test
    void acceptsSocialMediaWithoutCandidateIdsAndReturnsSavedRecords() throws Exception {
        CreateWholeCandidateService service = mock(CreateWholeCandidateService.class);
        MockMvc mvc = MockMvcBuilders.standaloneSetup(new CreateWholeCandidateController(service)).build();
        when(service.save(eq(7L), any())).thenReturn(new CreateWholeCandidateResponse(
            null, List.of(), List.of(), List.of(), List.of(), List.of(),
            List.of(new SocialMediaResponse(31L, 7L, "GitHub", "https://github.com/panin-dev", LocalDate.of(2026, 12, 17)))
        ));

        mvc.perform(post("/api/v1/CreateWholeCandidate/7")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"socialMedia\":[{\"socialMediaName\":\"GitHub\",\"socialMediaLink\":\"https://github.com/panin-dev\"}]}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.socialMedia[0].candidateId").value(7))
            .andExpect(jsonPath("$.socialMedia[0].socialMediaName").value("GitHub"))
            .andExpect(jsonPath("$.socialMedia[0].socialMediaLink").value("https://github.com/panin-dev"))
            .andExpect(jsonPath("$.socialMedia[0].createdBy").doesNotExist());

        ArgumentCaptor<CreateWholeCandidateRequest> request = ArgumentCaptor.forClass(CreateWholeCandidateRequest.class);
        verify(service).save(eq(7L), request.capture());
        assertEquals("GitHub", request.getValue().socialMedia().getFirst().socialMediaName());
        assertEquals("https://github.com/panin-dev", request.getValue().socialMedia().getFirst().socialMediaLink());
        assertEquals(null, request.getValue().socialMedia().getFirst().candidateId());
    }

    @Test
    void rejectsNullSocialMediaEntriesBeforeCallingTheService() throws Exception {
        CreateWholeCandidateService service = mock(CreateWholeCandidateService.class);
        MockMvc mvc = MockMvcBuilders.standaloneSetup(new CreateWholeCandidateController(service)).build();

        mvc.perform(post("/api/v1/CreateWholeCandidate/7")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"socialMedia\":[null]}"))
            .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

    @Test
    void rejectsANonNumericCandidateId() throws Exception {
        CreateWholeCandidateService service = mock(CreateWholeCandidateService.class);
        MockMvc mvc = MockMvcBuilders.standaloneSetup(new CreateWholeCandidateController(service)).build();

        mvc.perform(post("/api/v1/CreateWholeCandidate/panin")
                .contentType(MediaType.APPLICATION_JSON).content(JSON))
            .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

    @Test
    void rejectsNullChildEntriesBeforeCallingTheService() throws Exception {
        CreateWholeCandidateService service = mock(CreateWholeCandidateService.class);
        MockMvc mvc = MockMvcBuilders.standaloneSetup(new CreateWholeCandidateController(service)).build();

        mvc.perform(post("/api/v1/CreateWholeCandidate/7")
                .contentType(MediaType.APPLICATION_JSON)
                .content(JSON.replace("\"educations\": []", "\"educations\": [null]")))
            .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }
}
