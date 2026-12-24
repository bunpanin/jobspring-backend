package jobspring_backend.features.Companys.Company;

import jakarta.validation.Validator;
import jobspring_backend.features.Companys.Company.entity.Company;
import jobspring_backend.features.Companys.Company.dto.requests.CreateCompanyRequest;
import jobspring_backend.features.Companys.Company.dto.requests.UpdateCompanyRequest;
import jobspring_backend.features.Companys.Company.dto.responses.CompanyResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class CompanyServiceImpl implements CompanyService {

    private final CompanyRepository companyRepository;
    private final Validator validator;

    @Override
    public CompanyResponse create(CreateCompanyRequest request) {
        return mapToResponse(companyRepository.save(buildCompany(request)));
    }

    @Override
    public List<CompanyResponse> createMultiple(List<CreateCompanyRequest> requests) {
        if (requests == null || requests.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Company entries are required");
        }
        List<Company> companies = requests.stream().map(this::buildCompany).toList();
        return companyRepository.saveAll(companies).stream().map(this::mapToResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<CompanyResponse> getAll() {
        return companyRepository.findAllByIsDeletedFalseOrderByCompanyIdDesc()
            .stream().map(this::mapToResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public CompanyResponse getById(Long id) {
        return mapToResponse(findCompany(id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<CompanyResponse> getByUserId(String userId) {
        if (userId == null || userId.isBlank() || userId.trim().length() > 255) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A valid user ID is required");
        }
        return companyRepository.findAllByUserIdAndIsDeletedFalseOrderByCompanyIdDesc(userId.trim())
            .stream().map(this::mapToResponse).toList();
    }

    @Override
    public CompanyResponse update(Long id, UpdateCompanyRequest request) {
        Company company = findCompany(id);
        validateRequest(request);

        company.setCompanyName(request.companyName().trim());
        company.setIndustry(normalizeOptional(request.industry()));
        company.setDescription(normalizeOptional(request.description()));
        company.setContactEmail(normalizeOptional(request.contactEmail()));
        company.setContactNumber(normalizeOptional(request.contactNumber()));
        company.setWebsite(normalizeOptional(request.website()));
        company.setAddress(normalizeOptional(request.address()));
        company.setCity(normalizeOptional(request.city()));
        company.setCountry(normalizeOptional(request.country()));
        company.setLogoObjectKey(normalizeOptional(request.logoObjectKey()));
        company.setCompanySize(normalizeOptional(request.companySize()));
        company.setFoundedYear(request.foundedYear());
        company.setUpdatedAt(LocalDateTime.now());
        return mapToResponse(company);
    }

    @Override
    public void delete(Long id) {
        Company company = findCompany(id);
        company.setDeleted(true);
    }

    private Company buildCompany(CreateCompanyRequest request) {
        validateRequest(request);
        return Company.builder()
            .companyName(request.companyName().trim())
            .userId(request.userId().trim())
            .industry(normalizeOptional(request.industry()))
            .description(normalizeOptional(request.description()))
            .contactEmail(normalizeOptional(request.contactEmail()))
            .contactNumber(normalizeOptional(request.contactNumber()))
            .website(normalizeOptional(request.website()))
            .address(normalizeOptional(request.address()))
            .city(normalizeOptional(request.city()))
            .country(normalizeOptional(request.country()))
            .logoObjectKey(normalizeOptional(request.logoObjectKey()))
            .companySize(normalizeOptional(request.companySize()))
            .foundedYear(request.foundedYear())
            .isDeleted(false)
            .build();
    }

    private void validateRequest(Object request) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Company request is required");
        }
        var violations = validator.validate(request);
        if (!violations.isEmpty()) {
            String message = violations.stream()
                .map(violation -> violation.getPropertyPath() + ": " + violation.getMessage())
                .sorted().collect(Collectors.joining("; "));
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
        }
    }

    private String normalizeOptional(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private Company findCompany(Long id) {
        if (id == null || id <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Company ID must be positive");
        }
        return companyRepository.findByCompanyIdAndIsDeletedFalse(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Company not found with ID: " + id));
    }

    private CompanyResponse mapToResponse(Company company) {
        return new CompanyResponse(
            company.getCompanyId(),
            company.getCompanyName(),
            company.getUserId(),
            company.getIndustry(),
            company.getDescription(),
            company.getContactEmail(),
            company.getContactNumber(),
            company.getWebsite(),
            company.getAddress(),
            company.getCity(),
            company.getCountry(),
            company.getLogoObjectKey(),
            company.getCompanySize(),
            company.getFoundedYear(),
            company.getCreatedAt(),
            company.getUpdatedAt()
        );
    }
}
