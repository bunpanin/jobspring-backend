package jobspring_backend.features.Candidates.ExtractCvV2;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.client.RestClientException;

import java.io.IOException;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/ExtractCv-v2")
@RequiredArgsConstructor
@Slf4j
public class ExtractCvV2Controller {

    private final ExtractCvV2Service service;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, Object>> extractPdf(@RequestParam("file") MultipartFile file) {
        try {
            Map<String, Object> data = service.extractPdf(file);
            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "PDF vision extraction successful",
                "data", data
            ));
        } catch (IllegalArgumentException exception) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", exception.getMessage()
            ));
        } catch (RestClientException | IllegalStateException exception) {
            log.error("Ollama vision extraction failed", exception);
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(Map.of(
                "success", false,
                "message", "Ollama vision extraction failed"
            ));
        } catch (IOException exception) {
            return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY).body(Map.of(
                "success", false,
                "message", "Unable to read PDF; check that the file is valid and not password protected"
            ));
        }
    }
}
