package jobspring_backend.features.CreateWholeCandidate;

import jobspring_backend.features.Candidates.CreateWholeCandidate.CreateWholeCandidateController;
import jobspring_backend.features.Candidates.CreateWholeCandidate.CreateWholeCandidateService;
import jobspring_backend.features.Candidates.CreateWholeCandidate.dto.requests.CreateWholeCandidateRequest;
import jobspring_backend.features.Candidates.CreateWholeCandidate.dto.responses.CreateWholeCandidateResponse;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class CreateWholeCandidateControllerTest {

    private static final String JSON = """
        {
          "jobLevelName": "Senior Level",
          "industry": "Information Technology",
          "address": "Phnom Penh",
          "city": "Phnom Penh",
          "country": "Cambodia",
          "githubUsername": "panin-dev",
          "linkedinUsername": "panin",
          "portfolio": "https://example.com",
          "description": "Backend developer",
          "educations": [],
          "workExperiences": [],
          "languages": [],
          "achievements": [],
          "references": []
        }
        """;

    @Test
    void acceptsTheSuppliedFlatJsonForAnExistingCandidateAndReturnsOk() throws Exception {
        CreateWholeCandidateService service = mock(CreateWholeCandidateService.class);
        MockMvc mvc = MockMvcBuilders.standaloneSetup(new CreateWholeCandidateController(service)).build();
        when(service.save(eq(7L), any())).thenReturn(new CreateWholeCandidateResponse(
            null, List.of(), List.of(), List.of(), List.of(), List.of()));

        mvc.perform(post("/api/v1/CreateWholeCandidate/7")
                .contentType(MediaType.APPLICATION_JSON).content(JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.educations").isEmpty())
            .andExpect(jsonPath("$.workExperiences").isEmpty())
            .andExpect(jsonPath("$.languages").isEmpty())
            .andExpect(jsonPath("$.achievements").isEmpty())
            .andExpect(jsonPath("$.references").isEmpty());

        ArgumentCaptor<CreateWholeCandidateRequest> request = ArgumentCaptor.forClass(CreateWholeCandidateRequest.class);
        verify(service).save(eq(7L), request.capture());
        assertEquals("Senior Level", request.getValue().jobLevelName());
        assertEquals("https://example.com", request.getValue().portfolio());
        assertTrue(request.getValue().educations().isEmpty());
    }

    @Test
    void acceptsExistingNestedDtosWithoutCandidateIds() throws Exception {
        CreateWholeCandidateService service = mock(CreateWholeCandidateService.class);
        MockMvc mvc = MockMvcBuilders.standaloneSetup(new CreateWholeCandidateController(service)).build();
        when(service.save(eq(7L), any())).thenReturn(new CreateWholeCandidateResponse(
            null, List.of(), List.of(), List.of(), List.of(), List.of()));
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
            null, List.of(), List.of(), List.of(), List.of(), List.of()));

        mvc.perform(post("/api/v1/CreateWholeCandidate/7")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"languages\":[{\"languageName\":\"English\",\"languageLevelId\":1}]}"))
            .andExpect(status().isOk());

        ArgumentCaptor<CreateWholeCandidateRequest> request = ArgumentCaptor.forClass(CreateWholeCandidateRequest.class);
        verify(service).save(eq(7L), request.capture());
        assertEquals(1, request.getValue().languages().size());
        assertEquals("English", request.getValue().languages().getFirst().languageName());
        assertTrue(request.getValue().educations().isEmpty());
        assertEquals(null, request.getValue().industry());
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
