package jobspring_backend.features.Cv;

import io.minio.GetObjectArgs;
import io.minio.GetObjectResponse;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.errors.ErrorResponseException;
import io.minio.errors.MinioException;
import io.minio.messages.ErrorResponse;
import jobspring_backend.features.Candidates.Cv.CvFileStorage;
import jobspring_backend.features.Candidates.Cv.LocalCvFileStorage;
import jobspring_backend.features.Candidates.Cv.MinioCvFileStorage;
import jobspring_backend.features.Candidates.Cv.StoredCvFile;
import okhttp3.Headers;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class MinioCvFileStorageTest {

    private static final String BUCKET = "jobspring-files";
    private static final String KEY = "cvs/550e8400-e29b-41d4-a716-446655440000.pdf";

    @TempDir
    Path directory;

    @Test
    void uploadStoresExactBytesInConfiguredBucketWithUniqueKeys() throws Exception {
        MinioClient client = mock(MinioClient.class);
        Map<String, byte[]> objects = new HashMap<>();
        when(client.putObject(any(PutObjectArgs.class))).thenAnswer(invocation -> {
            PutObjectArgs args = invocation.getArgument(0);
            assertEquals(BUCKET, args.bucket());
            assertEquals("application/pdf", args.contentType().toString());
            assertEquals(11L, args.objectSize());
            objects.put(args.object(), args.stream().readAllBytes());
            return null;
        });
        MinioCvFileStorage storage = storage(client);
        MockMultipartFile file = new MockMultipartFile(
            "file", "../../Dara CV.pdf", "application/pdf", "pdf-content".getBytes(StandardCharsets.UTF_8)
        );

        StoredCvFile first = storage.store(file);
        StoredCvFile second = storage.store(file);

        assertNotEquals(first.storedFileName(), second.storedFileName());
        assertTrue(first.storedFileName().matches("cvs/[0-9a-f-]{36}\\.pdf"));
        assertArrayEquals("pdf-content".getBytes(StandardCharsets.UTF_8), objects.get(first.storedFileName()));
        assertArrayEquals("pdf-content".getBytes(StandardCharsets.UTF_8), objects.get(second.storedFileName()));
        try (var files = Files.list(directory)) {
            assertFalse(files.findAny().isPresent());
        }
    }

    @Test
    void uploadClosesTheInputStreamWhenMinioFails() throws Exception {
        MinioClient client = mock(MinioClient.class);
        when(client.putObject(any(PutObjectArgs.class))).thenThrow(new MinioException("offline"));
        TrackingStream input = new TrackingStream("pdf-content");
        MockMultipartFile file = new MockMultipartFile("file", "cv.pdf", "application/pdf", new byte[]{1}) {
            @Override
            public InputStream getInputStream() {
                return input;
            }
        };

        ResponseStatusException error = assertThrows(ResponseStatusException.class, () -> storage(client).store(file));

        assertEquals(HttpStatus.BAD_GATEWAY, error.getStatusCode());
        assertTrue(input.closed);
        assertFalse(Files.exists(directory.resolve("cv.pdf")));
    }

    @Test
    void loadStreamsTheMinioObjectAndClosingResourceClosesResponse() throws Exception {
        MinioClient client = mock(MinioClient.class);
        TrackingStream input = new TrackingStream("pdf-content");
        when(client.getObject(any(GetObjectArgs.class))).thenAnswer(invocation -> {
            GetObjectArgs args = invocation.getArgument(0);
            assertEquals(BUCKET, args.bucket());
            assertEquals(KEY, args.object());
            return new GetObjectResponse(new Headers.Builder().build(), BUCKET, null, KEY, input);
        });

        Resource resource = storage(client).load(KEY);

        assertFalse(input.closed);
        try (InputStream stream = resource.getInputStream()) {
            assertEquals("pdf-content", new String(stream.readAllBytes(), StandardCharsets.UTF_8));
        }
        assertTrue(input.closed);
    }

    @Test
    void loadReadsExistingLocalFilesWithoutCallingMinio() throws Exception {
        MinioClient client = mock(MinioClient.class);
        Files.writeString(directory.resolve("legacy.pdf"), "old-pdf");

        Resource resource = storage(client).load("legacy.pdf");

        assertEquals("old-pdf", resource.getContentAsString(StandardCharsets.UTF_8));
        verifyNoInteractions(client);
    }

    @Test
    void missingMinioObjectReturnsNotFoundEvenIfLocalFileExists() throws Exception {
        MinioClient client = mock(MinioClient.class);
        when(client.getObject(any(GetObjectArgs.class))).thenThrow(minioError("NoSuchKey"));
        Files.createDirectories(directory.resolve("cvs"));
        Files.writeString(directory.resolve(KEY), "must-not-be-returned");

        ResponseStatusException error = assertThrows(ResponseStatusException.class, () -> storage(client).load(KEY));

        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
    }

    @Test
    void accessDeniedReturnsStorageErrorRatherThanNotFound() throws Exception {
        MinioClient client = mock(MinioClient.class);
        when(client.getObject(any(GetObjectArgs.class))).thenThrow(minioError("AccessDenied"));

        ResponseStatusException error = assertThrows(ResponseStatusException.class, () -> storage(client).load(KEY));

        assertEquals(HttpStatus.BAD_GATEWAY, error.getStatusCode());
    }

    @Test
    void unavailableMinioReturnsStorageError() throws Exception {
        MinioClient client = mock(MinioClient.class);
        when(client.getObject(any(GetObjectArgs.class))).thenThrow(new MinioException("offline"));

        ResponseStatusException error = assertThrows(ResponseStatusException.class, () -> storage(client).load(KEY));

        assertEquals(HttpStatus.BAD_GATEWAY, error.getStatusCode());
    }

    @Test
    void malformedKeysCannotEscapeToLocalStorage() {
        MinioClient client = mock(MinioClient.class);
        MinioCvFileStorage storage = storage(client);
        for (String invalid : new String[]{"../secret.pdf", "cvs/../secret.pdf", "/tmp/secret.pdf", "", "  "}) {
            ResponseStatusException error = assertThrows(ResponseStatusException.class, () -> storage.load(invalid));
            assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        }
        verifyNoInteractions(client);
    }

    @Test
    void springSelectsMinioForCvServiceWithoutContactingExternalServices() {
        MinioClient client = mock(MinioClient.class);
        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext()) {
            context.getEnvironment().getPropertySources().addFirst(new MapPropertySource("test", Map.of(
                "minio.bucket", BUCKET,
                "app.cv.storage-directory", directory.toString()
            )));
            context.registerBean(MinioClient.class, () -> client);
            context.register(LocalCvFileStorage.class, MinioCvFileStorage.class);
            context.refresh();

            assertInstanceOf(MinioCvFileStorage.class, context.getBean(CvFileStorage.class));
            verifyNoInteractions(client);
        }
    }

    private MinioCvFileStorage storage(MinioClient client) {
        return new MinioCvFileStorage(client, BUCKET, new LocalCvFileStorage(directory.toString()));
    }

    private ErrorResponseException minioError(String code) {
        return new ErrorResponseException(
            new ErrorResponse(code, "Storage error", BUCKET, KEY, "/" + BUCKET + "/" + KEY, "request", "host"),
            null,
            null
        );
    }

    private static class TrackingStream extends ByteArrayInputStream {
        private boolean closed;

        TrackingStream(String text) {
            super(text.getBytes(StandardCharsets.UTF_8));
        }

        @Override
        public void close() throws IOException {
            closed = true;
            super.close();
        }
    }
}
