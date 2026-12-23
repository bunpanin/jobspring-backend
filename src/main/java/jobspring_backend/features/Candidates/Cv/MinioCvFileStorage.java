package jobspring_backend.features.Candidates.Cv;

import io.minio.GetObjectArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.errors.ErrorResponseException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Primary;
import org.springframework.core.io.InputStreamResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.InputStream;
import java.util.UUID;

@Component
@Primary
public class MinioCvFileStorage implements CvFileStorage {

    private final MinioClient minioClient;
    private final String bucket;
    private final LocalCvFileStorage localStorage;

    public MinioCvFileStorage(
        MinioClient minioClient,
        @Value("${minio.bucket}") String bucket,
        LocalCvFileStorage localStorage
    ) {
        this.minioClient = minioClient;
        this.bucket = bucket;
        this.localStorage = localStorage;
    }

    @Override
    public StoredCvFile store(MultipartFile file) {
        String objectKey = "cvs/" + UUID.randomUUID() + ".pdf";

        try (InputStream inputStream = file.getInputStream()) {
            minioClient.putObject(
                PutObjectArgs.builder()
                    .bucket(bucket)
                    .object(objectKey)
                    .stream(inputStream, file.getSize(), -1L)
                    .contentType("application/pdf")
                    .build()
            );
            return new StoredCvFile(objectKey);
        } catch (Exception exception) {
            throw new ResponseStatusException(
                HttpStatus.BAD_GATEWAY,
                "Could not store CV file in MinIO",
                exception
            );
        }
    }

    @Override
    public Resource load(String storedFileName) {
        if (storedFileName == null || storedFileName.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid CV file path");
        }

        // Previously uploaded CVs have bare local filenames; new uploads have a cvs/ prefix.
        if (!storedFileName.startsWith("cvs/")) {
            return localStorage.load(storedFileName);
        }
        if (!storedFileName.matches("cvs/[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}\\.pdf")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid CV file path");
        }

        try {
            return new InputStreamResource(minioClient.getObject(
                GetObjectArgs.builder()
                    .bucket(bucket)
                    .object(storedFileName)
                    .build()
            ));
        } catch (ErrorResponseException exception) {
            if ("NoSuchKey".equals(exception.errorResponse().code())) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "CV file not found", exception);
            }
            throw readFailure(exception);
        } catch (Exception exception) {
            throw readFailure(exception);
        }
    }

    private ResponseStatusException readFailure(Exception exception) {
        return new ResponseStatusException(
            HttpStatus.BAD_GATEWAY,
            "Could not read CV file from MinIO",
            exception
        );
    }
}
