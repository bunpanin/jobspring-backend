package jobspring_backend.features.Candidates.ExtractCv;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClientException;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequiredArgsConstructor
@Slf4j
@RequestMapping("/api/v1")

public class ExtractCvController {
    private final ExtractCvService extractCvService;

    @PostMapping(value = "/extract-edf", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, Object>> extractPdf(
            @RequestParam("file") MultipartFile file) {

        Map<String, Object> response = new HashMap<>();

        try {
            Map<String, Object> data = extractCvService.extractPdf(file);

            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "message", "PDF and AI extraction successful",
                    "data", data
            ));

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "message", e.getMessage()
            ));

        } catch (RestClientException | IllegalStateException e) {

            log.error("Ollama extraction failed", e);

            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(
                    Map.of(
                            "success", false,
                            "message", "Ollama extraction failed",
                            "error", e.getMessage() == null
                                    ? "Unknown error"
                                    : e.getMessage()
                    )
            );
        } catch (IOException e) {
            return ResponseEntity.status(
                    HttpStatus.UNPROCESSABLE_ENTITY
            ).body(Map.of(
                    "success", false,
                    "message", "Unable to read PDF"
            ));
        }
    }
}
