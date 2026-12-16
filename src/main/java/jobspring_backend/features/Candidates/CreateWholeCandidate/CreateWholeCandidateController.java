package jobspring_backend.features.Candidates.CreateWholeCandidate;

import jakarta.validation.Valid;
import jobspring_backend.features.Candidates.CreateWholeCandidate.dto.requests.CreateWholeCandidateRequest;
import jobspring_backend.features.Candidates.CreateWholeCandidate.dto.responses.CreateWholeCandidateResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/CreateWholeCandidate")
@RequiredArgsConstructor
public class CreateWholeCandidateController {

    private final CreateWholeCandidateService service;

    @PostMapping("/{candidateId}")
    public ResponseEntity<CreateWholeCandidateResponse> save(
            @PathVariable Long candidateId, @Valid @RequestBody CreateWholeCandidateRequest request) {
        return ResponseEntity.ok(service.save(candidateId, request));
    }
}
