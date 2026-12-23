package jobspring_backend.features.Candidates.ExtractCvV2;

import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;

public interface ExtractCvV2Service {
    Map<String, Object> extractPdf(MultipartFile file) throws IOException;
}
