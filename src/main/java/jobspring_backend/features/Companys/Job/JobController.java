package jobspring_backend.features.Companys.Job;

import jakarta.validation.Valid;
import jobspring_backend.features.Companys.Job.dto.requests.CreateJobRequest;
import jobspring_backend.features.Companys.Job.dto.requests.UpdateJobRequest;
import jobspring_backend.features.Companys.Job.dto.responses.JobResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/Job")
@RequiredArgsConstructor
public class JobController {

    private final JobService service;

    @PostMapping
    public ResponseEntity<JobResponse> create(@Valid @RequestBody CreateJobRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request));
    }

    @PostMapping("/multiple")
    public ResponseEntity<List<JobResponse>> createMultiple(
        @Valid @RequestBody List<CreateJobRequest> requests
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createMultiple(requests));
    }

    @GetMapping
    public ResponseEntity<List<JobResponse>> getAll() {
        return ResponseEntity.ok(service.getAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<JobResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(service.getById(id));
    }

    @GetMapping("/company/{companyId}")
    public ResponseEntity<List<JobResponse>> getByCompanyId(@PathVariable Long companyId) {
        return ResponseEntity.ok(service.getByCompanyId(companyId));
    }

    @PutMapping("/{id}")
    public ResponseEntity<JobResponse> update(
        @PathVariable Long id,
        @Valid @RequestBody UpdateJobRequest request
    ) {
        return ResponseEntity.ok(service.update(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
