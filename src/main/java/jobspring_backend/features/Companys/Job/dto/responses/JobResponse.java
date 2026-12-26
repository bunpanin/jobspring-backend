package jobspring_backend.features.Companys.Job.dto.responses;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record JobResponse(
    Long jobId,
    String jobTitle,
    String industry,
    String employmentType,
    String workMode,
    String contactNumber,
    String email,
    String province,
    String khan,
    LocalDate dateline,
    String location,
    BigDecimal latitude,
    BigDecimal longitude,
    String salaryType,
    BigDecimal salaryMin,
    BigDecimal salaryMax,
    String currency,
    Boolean salaryVisible,
    List<String> additionalBenefits,
    String description,
    String requirements,
    LocalDateTime createdAt,
    LocalDateTime updatedAt,
    Long createdBy,
    Long companyId
) {
}
