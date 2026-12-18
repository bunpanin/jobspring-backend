package jobspring_backend.features.Education;

import jobspring_backend.features.Candidates.Education.EducationController;
import jobspring_backend.features.Candidates.Education.EducationService;
import jobspring_backend.features.Candidates.Education.dto.requests.CreateEducationRequest;
import jobspring_backend.features.Candidates.Education.dto.responses.EducationResponse;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class EducationControllerTest {

    private static final String REQUEST = """
        {
          "candidateId": 7,
          "institution": "Royal University of Phnom Penh",
          "educationLevelId": 3,
          "majorName": "Computer Science",
          "city": "Phnom Penh",
          "country": "Cambodia",
          "startDate": "2022-01-01",
          "endDate": "2026-01-01",
          "isCurrent": false
        }
        """;

    @Test
    void createAcceptsEducationWithoutACreatorAndOmitsItFromTheResponse() throws Exception {
        EducationService service = mock(EducationService.class);
        when(service.create(any())).thenReturn(response());

        mvc(service).perform(post("/api/v1/educations")
                .contentType(MediaType.APPLICATION_JSON).content(REQUEST))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.candidateId").value(7))
            .andExpect(jsonPath("$.institution").value("Royal University of Phnom Penh"))
            .andExpect(jsonPath("$.createdBy").doesNotExist())
            .andExpect(jsonPath("$.createdDate").value("2026-12-18"));

        ArgumentCaptor<CreateEducationRequest> request = ArgumentCaptor.forClass(CreateEducationRequest.class);
        verify(service).create(request.capture());
        assertEquals(7L, request.getValue().candidateId());
        assertEquals("Computer Science", request.getValue().majorName());
    }

    @Test
    void batchCreationReturnsEducationWithoutCreatorFields() throws Exception {
        EducationService service = mock(EducationService.class);
        when(service.createMultiple(anyList())).thenReturn(List.of(response()));

        mvc(service).perform(post("/api/v1/educations/multiple")
                .contentType(MediaType.APPLICATION_JSON).content("[" + REQUEST + "]"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$[0].createdBy").doesNotExist())
            .andExpect(jsonPath("$[0].majorName").value("Computer Science"));
    }

    @Test
    void getAndUpdateReturnEducationWithoutCreatorFields() throws Exception {
        EducationService service = mock(EducationService.class);
        when(service.getById(41L)).thenReturn(response());
        when(service.update(eq(41L), any())).thenReturn(response());
        MockMvc mvc = mvc(service);

        mvc.perform(get("/api/v1/educations/41"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.createdBy").doesNotExist())
            .andExpect(jsonPath("$.educationId").value(41));
        mvc.perform(put("/api/v1/educations/41")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"institution\":\"Royal University of Phnom Penh\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.createdBy").doesNotExist())
            .andExpect(jsonPath("$.educationId").value(41));
    }

    private MockMvc mvc(EducationService service) {
        return MockMvcBuilders.standaloneSetup(new EducationController(service)).build();
    }

    private EducationResponse response() {
        return new EducationResponse(
            41L, 7L, "Royal University of Phnom Penh", 3L, "Bachelor", 11L, "Computer Science",
            "Phnom Penh", "Cambodia", LocalDate.of(2022, 1, 1), LocalDate.of(2026, 1, 1),
            false, LocalDate.of(2026, 12, 18)
        );
    }
}
