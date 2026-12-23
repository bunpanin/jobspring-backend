package jobspring_backend.features.Cv;

import io.minio.GetObjectArgs;
import io.minio.GetObjectResponse;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import jobspring_backend.features.Candidates.Candidate.CandidateRepository;
import jobspring_backend.features.Candidates.Candidate.entity.Candidate;
import jobspring_backend.features.Candidates.Cv.CvController;
import jobspring_backend.features.Candidates.Cv.CvRepository;
import jobspring_backend.features.Candidates.Cv.CvServiceImpl;
import jobspring_backend.features.Candidates.Cv.LocalCvFileStorage;
import jobspring_backend.features.Candidates.Cv.MinioCvFileStorage;
import jobspring_backend.features.Candidates.Cv.entity.Cv;
import okhttp3.Headers;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class MinioCvFlowTest {

    @TempDir
    Path directory;

    @Test
    void existingEndpointsUploadToMinioAndStreamTheSavedCvForViewAndDownload() throws Exception {
        MinioClient client = mock(MinioClient.class);
        CvRepository cvs = mock(CvRepository.class);
        CandidateRepository candidates = mock(CandidateRepository.class);
        Map<String, byte[]> objects = new HashMap<>();
        AtomicReference<Cv> saved = new AtomicReference<>();
        byte[] pdf = "%PDF-1.7 test CV".getBytes(StandardCharsets.UTF_8);

        when(candidates.findByCandidateIdAndIsDeletedFalse(7L))
            .thenReturn(Optional.of(Candidate.builder().candidateId(7L).build()));
        when(client.putObject(any(PutObjectArgs.class))).thenAnswer(invocation -> {
            PutObjectArgs args = invocation.getArgument(0);
            objects.put(args.object(), args.stream().readAllBytes());
            return null;
        });
        when(client.getObject(any(GetObjectArgs.class))).thenAnswer(invocation -> {
            GetObjectArgs args = invocation.getArgument(0);
            return new GetObjectResponse(new Headers.Builder().build(), "jobspring-files", null,
                args.object(), new ByteArrayInputStream(objects.get(args.object())));
        });
        when(cvs.save(any(Cv.class))).thenAnswer(invocation -> {
            Cv cv = invocation.getArgument(0);
            cv.setCvId(21L);
            cv.setCreatedDate(LocalDate.of(2026, 12, 23));
            saved.set(cv);
            return cv;
        });
        MockMvc mvc = MockMvcBuilders.standaloneSetup(new CvController(new CvServiceImpl(
            cvs, candidates, new MinioCvFileStorage(client, "jobspring-files",
                new LocalCvFileStorage(directory.toString()))
        ))).build();

        mvc.perform(multipart("/api/v1/cvs")
                .file(new MockMultipartFile("file", "Maya CV.pdf", "application/pdf", pdf))
                .param("candidateId", "7"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("originalFileName").value("Maya CV.pdf"))
            .andExpect(jsonPath("candidateId").value(7));

        Cv cv = saved.get();
        assertNotNull(cv);
        assertEquals(7L, cv.getCandidate().getCandidateId());
        assertTrue(cv.getStoredFileName().startsWith("cvs/"));
        assertArrayEquals(pdf, objects.get(cv.getStoredFileName()));
        when(cvs.findByCvIdAndIsDeletedFalse(21L)).thenReturn(Optional.of(cv));
        when(cvs.findByViewAndIsDeletedFalse(cv.getView())).thenReturn(Optional.of(cv));

        mvc.perform(get("/api/v1/cvs/21/download"))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_PDF))
            .andExpect(content().bytes(pdf))
            .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION,
                org.hamcrest.Matchers.startsWith("attachment")));

        mvc.perform(get("/api/v1/cvs/" + cv.getView() + "/view"))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_PDF))
            .andExpect(content().bytes(pdf))
            .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION,
                org.hamcrest.Matchers.startsWith("inline")));
    }
}
