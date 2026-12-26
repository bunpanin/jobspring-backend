package jobspring_backend.features.Companys.Job;

import jakarta.validation.Validator;
import jobspring_backend.features.Companys.Company.CompanyRepository;
import jobspring_backend.features.Companys.Company.entity.Company;
import jobspring_backend.features.Companys.Job.dto.requests.CreateJobRequest;
import jobspring_backend.features.Companys.Job.dto.requests.UpdateJobRequest;
import jobspring_backend.features.Companys.Job.dto.responses.JobResponse;
import jobspring_backend.features.Companys.Job.entity.Job;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class JobServiceImpl implements JobService {

    private final JobRepository jobRepository;
    private final CompanyRepository companyRepository;
    private final Validator validator;

    @Override
    public JobResponse create(CreateJobRequest request) {
        return mapToResponse(jobRepository.save(buildJob(request)));
    }

    @Override
    public List<JobResponse> createMultiple(List<CreateJobRequest> requests) {
        if (requests == null || requests.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Job entries are required");
        }
        List<Job> jobs = requests.stream().map(this::buildJob).toList();
        return jobRepository.saveAll(jobs).stream().map(this::mapToResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<JobResponse> getAll() {
        return jobRepository.findAllByIsDeletedFalseOrderByJobIdDesc()
            .stream().map(this::mapToResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public JobResponse getById(Long id) {
        return mapToResponse(findJob(id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<JobResponse> getByCompanyId(Long companyId) {
        findCompany(companyId);
        return jobRepository.findAllByCompany_CompanyIdAndIsDeletedFalseOrderByJobIdDesc(companyId)
            .stream().map(this::mapToResponse).toList();
    }

    @Override
    public JobResponse update(Long id, UpdateJobRequest request) {
        Job job = findJob(id);
        validateRequest(request);
        validateSalaryRange(request.salaryMin(), request.salaryMax());

        job.setJobTitle(request.jobTitle().trim());
        job.setIndustry(normalizeOptional(request.industry()));
        job.setEmploymentType(normalizeOptional(request.employmentType()));
        job.setWorkMode(normalizeOptional(request.workMode()));
        job.setContactNumber(request.contactNumber().trim());
        job.setEmail(request.email().trim());
        job.setProvince(normalizeOptional(request.province()));
        job.setKhan(normalizeOptional(request.khan()));
        job.setDateline(request.dateline());
        job.setLocation(normalizeOptional(request.location()));
        job.setLatitude(request.latitude());
        job.setLongitude(request.longitude());
        job.setSalaryType(request.salaryType().trim());
        job.setSalaryMin(request.salaryMin());
        job.setSalaryMax(request.salaryMax());
        job.setCurrency(request.currency().trim().toUpperCase(Locale.ROOT));
        job.setSalaryVisible(request.salaryVisible());
        job.setAdditionalBenefits(normalizeBenefits(request.additionalBenefits()));
        job.setDescription(request.description().trim());
        job.setRequirements(request.requirements().trim());
        job.setUpdatedAt(LocalDateTime.now());
        return mapToResponse(job);
    }

    @Override
    public void delete(Long id) {
        Job job = findJob(id);
        job.setDeleted(true);
    }

    private Job buildJob(CreateJobRequest request) {
        validateRequest(request);
        validateSalaryRange(request.salaryMin(), request.salaryMax());

        return Job.builder()
            .company(findCompany(request.companyId()))
            .createdBy(request.createdBy())
            .jobTitle(request.jobTitle().trim())
            .industry(normalizeOptional(request.industry()))
            .employmentType(normalizeOptional(request.employmentType()))
            .workMode(normalizeOptional(request.workMode()))
            .contactNumber(request.contactNumber().trim())
            .email(request.email().trim())
            .province(normalizeOptional(request.province()))
            .khan(normalizeOptional(request.khan()))
            .dateline(request.dateline())
            .location(normalizeOptional(request.location()))
            .latitude(request.latitude())
            .longitude(request.longitude())
            .salaryType(request.salaryType().trim())
            .salaryMin(request.salaryMin())
            .salaryMax(request.salaryMax())
            .currency(request.currency().trim().toUpperCase(Locale.ROOT))
            .salaryVisible(request.salaryVisible())
            .additionalBenefits(normalizeBenefits(request.additionalBenefits()))
            .description(request.description().trim())
            .requirements(request.requirements().trim())
            .isDeleted(false)
            .build();
    }

    private void validateRequest(Object request) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Job request is required");
        }
        var violations = validator.validate(request);
        if (!violations.isEmpty()) {
            String message = violations.stream()
                .map(violation -> violation.getPropertyPath() + ": " + violation.getMessage())
                .sorted().collect(Collectors.joining("; "));
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
        }
    }

    private void validateSalaryRange(BigDecimal salaryMin, BigDecimal salaryMax) {
        if (salaryMax.compareTo(salaryMin) < 0) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Maximum salary cannot be lower than minimum salary"
            );
        }
    }

    private String normalizeOptional(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private List<String> normalizeBenefits(List<String> benefits) {
        if (benefits == null) {
            return new ArrayList<>();
        }
        return benefits.stream().map(String::trim).collect(Collectors.toCollection(ArrayList::new));
    }

    private Job findJob(Long id) {
        if (id == null || id <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Job ID must be positive");
        }
        return jobRepository.findByJobIdAndIsDeletedFalse(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Job not found with ID: " + id));
    }

    private Company findCompany(Long companyId) {
        if (companyId == null || companyId <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Company ID must be positive");
        }
        return companyRepository.findByCompanyIdAndIsDeletedFalse(companyId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Company not found with ID: " + companyId
            ));
    }

    private JobResponse mapToResponse(Job job) {
        return new JobResponse(
            job.getJobId(),
            job.getJobTitle(),
            job.getIndustry(),
            job.getEmploymentType(),
            job.getWorkMode(),
            job.getContactNumber(),
            job.getEmail(),
            job.getProvince(),
            job.getKhan(),
            job.getDateline(),
            job.getLocation(),
            job.getLatitude(),
            job.getLongitude(),
            job.getSalaryType(),
            job.getSalaryMin(),
            job.getSalaryMax(),
            job.getCurrency(),
            job.getSalaryVisible(),
            List.copyOf(job.getAdditionalBenefits()),
            job.getDescription(),
            job.getRequirements(),
            job.getCreatedAt(),
            job.getUpdatedAt(),
            job.getCreatedBy(),
            job.getCompany() == null ? null : job.getCompany().getCompanyId()
        );
    }
}
