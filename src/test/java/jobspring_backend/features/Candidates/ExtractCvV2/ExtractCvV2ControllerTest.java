package jobspring_backend.features.Candidates.ExtractCvV2;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.client.ResourceAccessException;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ExtractCvV2ControllerTest {
    @Test
    void acceptsMultipartPdfAndReturnsTheStructuredResultEnvelope() throws Exception {
        ExtractCvV2Service service = mock(ExtractCvV2Service.class);
        when(service.extractPdf(any())).thenReturn(Map.of(
            "fileName", "cv.pdf", "totalPages", 2, "model", "Ollama",
            "aiData", new ObjectMapper().readTree("{\"personalInformation\":{\"full_name\":\"Panin\"}}")
        ));
        mvc(service).perform(multipart("/api/v1/ExtractCv-v2").file(file()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success").value(true))
            .andExpect(jsonPath("$.data.fileName").value("cv.pdf"))
            .andExpect(jsonPath("$.data.totalPages").value(2))
            .andExpect(jsonPath("$.data.aiData.personalInformation.full_name").value("Panin"))
            .andExpect(jsonPath("$.data.extractedText").doesNotExist());
        verify(service).extractPdf(any());
    }

    @Test
    void rejectsRequestsWithoutTheFilePart() throws Exception {
        ExtractCvV2Service service = mock(ExtractCvV2Service.class);
        mvc(service).perform(multipart("/api/v1/ExtractCv-v2"))
            .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    @Test
    void mapsInvalidPdfInputToBadRequest() throws Exception {
        ExtractCvV2Service service = mock(ExtractCvV2Service.class);
        when(service.extractPdf(any())).thenThrow(new IllegalArgumentException("Invalid PDF file"));
        mvc(service).perform(multipart("/api/v1/ExtractCv-v2").file(file()))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void mapsUnreadablePdfToUnprocessableEntity() throws Exception {
        ExtractCvV2Service service = mock(ExtractCvV2Service.class);
        when(service.extractPdf(any())).thenThrow(new IOException("Unreadable PDF"));
        mvc(service).perform(multipart("/api/v1/ExtractCv-v2").file(file()))
            .andExpect(status().isUnprocessableEntity())
            .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void mapsOllamaTransportFailureToBadGateway() throws Exception {
        ExtractCvV2Service service = mock(ExtractCvV2Service.class);
        when(service.extractPdf(any())).thenThrow(new ResourceAccessException("Connection refused"));
        mvc(service).perform(multipart("/api/v1/ExtractCv-v2").file(file()))
            .andExpect(status().isBadGateway())
            .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void mapsInvalidAiDataToBadGateway() throws Exception {
        ExtractCvV2Service service = mock(ExtractCvV2Service.class);
        when(service.extractPdf(any())).thenThrow(new IllegalStateException("Invalid AI response structure"));
        mvc(service).perform(multipart("/api/v1/ExtractCv-v2").file(file()))
            .andExpect(status().isBadGateway())
            .andExpect(jsonPath("$.success").value(false));
    }

    private MockMvc mvc(ExtractCvV2Service service) {
        return MockMvcBuilders.standaloneSetup(new ExtractCvV2Controller(service)).build();
    }
    private MockMultipartFile file() {
        return new MockMultipartFile("file", "cv.pdf", "application/pdf", new byte[]{1, 2, 3});
    }
}
