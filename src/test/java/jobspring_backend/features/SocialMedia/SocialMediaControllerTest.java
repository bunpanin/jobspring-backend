package jobspring_backend.features.SocialMedia;

import jobspring_backend.features.Candidates.Candidate.CandidateRepository;
import jobspring_backend.features.Candidates.SocialMedia.SocialMediaController;
import jobspring_backend.features.Candidates.SocialMedia.SocialMediaRepository;
import jobspring_backend.features.Candidates.SocialMedia.SocialMediaService;
import jobspring_backend.features.Candidates.SocialMedia.SocialMediaServiceImpl;
import jobspring_backend.features.Candidates.SocialMedia.dto.requests.CreateSocialMediaRequest;
import jobspring_backend.features.Candidates.SocialMedia.dto.requests.UpdateSocialMediaRequest;
import jobspring_backend.features.Candidates.SocialMedia.dto.responses.SocialMediaResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class SocialMediaControllerTest {

    @Test
    void createAcceptsTheRequestAndReturnsCreated() throws Exception {
        SocialMediaService service = mock(SocialMediaService.class);
        when(service.create(any())).thenReturn(response());

        mvc(service).perform(post("/api/v1/SocialMedia")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"candidateId":7,"socialMediaName":"GitHub","socialMediaLink":"https://github.com/panin-dev"}
                    """))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.socialMediaId").value(31))
            .andExpect(jsonPath("$.candidateId").value(7))
            .andExpect(jsonPath("$.socialMediaLink").value("https://github.com/panin-dev"))
            .andExpect(jsonPath("$.createdBy").doesNotExist())
            .andExpect(jsonPath("$.socialMediaName").value("GitHub"));

        verify(service).create(new CreateSocialMediaRequest(7L, "GitHub", "https://github.com/panin-dev"));
    }

    @Test
    void createRejectsAnInvalidRequestBeforeCallingTheService() throws Exception {
        SocialMediaService service = mock(SocialMediaService.class);

        mvc(service).perform(post("/api/v1/SocialMedia")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"socialMediaName\":\"   \"}"))
            .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

    @Test
    void createMultipleAcceptsAnArrayAndReturnsCreated() throws Exception {
        SocialMediaService service = mock(SocialMediaService.class);
        when(service.createMultiple(anyList())).thenReturn(List.of(response()));

        mvc(service).perform(post("/api/v1/SocialMedia/multiple")
                .contentType(MediaType.APPLICATION_JSON)
                .content("[{\"candidateId\":7,\"socialMediaName\":\"GitHub\",\"socialMediaLink\":\"https://github.com/panin-dev\"}]"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$[0].createdBy").doesNotExist())
            .andExpect(jsonPath("$[0].socialMediaLink").value("https://github.com/panin-dev"))
            .andExpect(jsonPath("$[0].socialMediaName").value("GitHub"));

        verify(service).createMultiple(List.of(new CreateSocialMediaRequest(7L, "GitHub", "https://github.com/panin-dev")));
    }

    @Test
    void invalidBatchEntriesReturnBadRequestWithoutSaving() throws Exception {
        SocialMediaRepository repository = mock(SocialMediaRepository.class);
        SocialMediaService service = new SocialMediaServiceImpl(repository, mock(CandidateRepository.class));
        MockMvc mvc = mvc(service);

        for (String body : List.of("[]", "[null]", "[{\"candidateId\":7,\"socialMediaName\":\" \"}]",
                "[{\"socialMediaName\":\"GitHub\"}]",
                "[{\"candidateId\":7,\"socialMediaName\":\"" + "a".repeat(101) + "\"}]")) {
            mvc.perform(post("/api/v1/SocialMedia/multiple")
                    .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());
        }
        verifyNoInteractions(repository);
    }

    @Test
    void getAllReturnsAJsonArray() throws Exception {
        SocialMediaService service = mock(SocialMediaService.class);
        when(service.getAll()).thenReturn(List.of(response()));

        mvc(service).perform(get("/api/v1/SocialMedia"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].socialMediaId").value(31));
    }

    @Test
    void getByIdReturnsTheMatchingRecord() throws Exception {
        SocialMediaService service = mock(SocialMediaService.class);
        when(service.getById(31L)).thenReturn(response());

        mvc(service).perform(get("/api/v1/SocialMedia/31"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.createdBy").doesNotExist())
            .andExpect(jsonPath("$.socialMediaId").value(31));
    }

    @Test
    void getByCandidateIdUsesTheCandidateRoute() throws Exception {
        SocialMediaService service = mock(SocialMediaService.class);
        when(service.getByCandidateId(7L)).thenReturn(List.of(response()));

        mvc(service).perform(get("/api/v1/SocialMedia/candidate/7"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].candidateId").value(7));
    }

    @Test
    void deleteReturnsNoContent() throws Exception {
        SocialMediaService service = mock(SocialMediaService.class);

        mvc(service).perform(delete("/api/v1/SocialMedia/31"))
            .andExpect(status().isNoContent())
            .andExpect(content().string(""));

        verify(service).delete(31L);
    }

    @Test
    void updateAcceptsPutAndReturnsTheUpdatedRecord() throws Exception {
        SocialMediaService service = mock(SocialMediaService.class);
        when(service.update(eq(31L), any())).thenReturn(new SocialMediaResponse(
            31L, 7L, "LinkedIn", "https://linkedin.com/in/panin", LocalDate.of(2026, 12, 17)
        ));

        mvc(service).perform(put("/api/v1/SocialMedia/31")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"socialMediaName\":\"LinkedIn\",\"socialMediaLink\":\"https://linkedin.com/in/panin\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.socialMediaId").value(31))
            .andExpect(jsonPath("$.socialMediaName").value("LinkedIn"))
            .andExpect(jsonPath("$.socialMediaLink").value("https://linkedin.com/in/panin"));

        verify(service).update(31L, new UpdateSocialMediaRequest("LinkedIn", "https://linkedin.com/in/panin"));
    }

    @Test
    void updateRejectsInvalidNamesBeforeCallingTheService() throws Exception {
        SocialMediaService service = mock(SocialMediaService.class);
        MockMvc mvc = mvc(service);

        for (String body : List.of("{}", "{\"socialMediaName\":null}",
                "{\"socialMediaName\":\" \"}",
                "{\"socialMediaName\":\"" + "a".repeat(101) + "\"}")) {
            mvc.perform(put("/api/v1/SocialMedia/31")
                    .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());
        }
        verifyNoInteractions(service);
    }

    @Test
    void updateReturnsNotFoundForAMissingOrDeletedRecord() throws Exception {
        SocialMediaService service = new SocialMediaServiceImpl(
            mock(SocialMediaRepository.class), mock(CandidateRepository.class)
        );

        mvc(service).perform(put("/api/v1/SocialMedia/99")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"socialMediaName\":\"LinkedIn\"}"))
            .andExpect(status().isNotFound());
    }

    @Test
    void rejectsOversizedLinksBeforeCallingTheService() throws Exception {
        SocialMediaService service = mock(SocialMediaService.class);
        MockMvc mvc = mvc(service);
        String body = "{\"candidateId\":7,\"socialMediaName\":\"GitHub\",\"socialMediaLink\":\""
            + "a".repeat(2049) + "\"}";

        mvc.perform(post("/api/v1/SocialMedia").contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isBadRequest());
        mvc.perform(put("/api/v1/SocialMedia/31").contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

    private MockMvc mvc(SocialMediaService service) {
        return MockMvcBuilders.standaloneSetup(new SocialMediaController(service)).build();
    }

    private SocialMediaResponse response() {
        return new SocialMediaResponse(31L, 7L, "GitHub", "https://github.com/panin-dev", LocalDate.of(2026, 12, 17));
    }
}
