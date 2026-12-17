package jobspring_backend.features.Candidates.SocialMedia;

import jakarta.validation.Valid;
import jobspring_backend.features.Candidates.SocialMedia.dto.requests.CreateSocialMediaRequest;
import jobspring_backend.features.Candidates.SocialMedia.dto.requests.UpdateSocialMediaRequest;
import jobspring_backend.features.Candidates.SocialMedia.dto.responses.SocialMediaResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/SocialMedia")
@RequiredArgsConstructor
public class SocialMediaController {

    private final SocialMediaService service;

    @PostMapping
    public ResponseEntity<SocialMediaResponse> create(
        @Valid @RequestBody CreateSocialMediaRequest request
    ) {
        return ResponseEntity
            .status(HttpStatus.CREATED)
            .body(service.create(request));
    }

    @PostMapping("/multiple")
    public ResponseEntity<List<SocialMediaResponse>> createMultiple(
        @Valid @RequestBody List<CreateSocialMediaRequest> requests
    ) {
        return ResponseEntity
            .status(HttpStatus.CREATED)
            .body(service.createMultiple(requests));
    }

    @GetMapping
    public ResponseEntity<List<SocialMediaResponse>> getAll() {
        return ResponseEntity.ok(service.getAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<SocialMediaResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(service.getById(id));
    }

    @GetMapping("/candidate/{candidateId}")
    public ResponseEntity<List<SocialMediaResponse>> getByCandidateId(
        @PathVariable Long candidateId
    ) {
        return ResponseEntity.ok(service.getByCandidateId(candidateId));
    }

    @PutMapping("/{id}")
    public ResponseEntity<SocialMediaResponse> update(
        @PathVariable Long id,
        @Valid @RequestBody UpdateSocialMediaRequest request
    ) {
        return ResponseEntity.ok(service.update(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
