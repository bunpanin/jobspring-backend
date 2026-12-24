package jobspring_backend.features.Companys.Company;

import jakarta.validation.Valid;
import jobspring_backend.features.Companys.Company.dto.requests.CreateCompanyRequest;
import jobspring_backend.features.Companys.Company.dto.requests.UpdateCompanyRequest;
import jobspring_backend.features.Companys.Company.dto.responses.CompanyResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/Company")
@RequiredArgsConstructor
public class CompanyController {

    private final CompanyService service;

    @PostMapping
    public ResponseEntity<CompanyResponse> create(@Valid @RequestBody CreateCompanyRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request));
    }

    @PostMapping("/multiple")
    public ResponseEntity<List<CompanyResponse>> createMultiple(
        @Valid @RequestBody List<CreateCompanyRequest> requests
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createMultiple(requests));
    }

    @GetMapping
    public ResponseEntity<List<CompanyResponse>> getAll() {
        return ResponseEntity.ok(service.getAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<CompanyResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(service.getById(id));
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<List<CompanyResponse>> getByUserId(@PathVariable String userId) {
        return ResponseEntity.ok(service.getByUserId(userId));
    }

    @PutMapping("/{id}")
    public ResponseEntity<CompanyResponse> update(
        @PathVariable Long id,
        @Valid @RequestBody UpdateCompanyRequest request
    ) {
        return ResponseEntity.ok(service.update(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
