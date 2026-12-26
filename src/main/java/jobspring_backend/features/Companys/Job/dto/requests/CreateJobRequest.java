package jobspring_backend.features.Companys.Job.dto.requests;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record CreateJobRequest(
    @NotBlank(message = "Job title is required")
    @Size(max = 200)
    String jobTitle,

    @Size(max = 100)
    String industry,

    @Size(max = 50)
    String employmentType,

    @Size(max = 50)
    String workMode,

    @NotBlank(message = "Contact number is required")
    @Size(max = 30)
    String contactNumber,

    @NotBlank(message = "Email is required")
    @Email(message = "Email must be valid")
    @Size(max = 254)
    String email,

    @Size(max = 100)
    String province,

    @Size(max = 100)
    String khan,

    @NotNull(message = "Dateline is required")
    LocalDate dateline,

    @Size(max = 1000)
    String location,

    @DecimalMin(value = "-90", message = "Latitude must be at least -90")
    @DecimalMax(value = "90", message = "Latitude must not exceed 90")
    BigDecimal latitude,

    @DecimalMin(value = "-180", message = "Longitude must be at least -180")
    @DecimalMax(value = "180", message = "Longitude must not exceed 180")
    BigDecimal longitude,

    @NotBlank(message = "Salary type is required")
    @Size(max = 50)
    String salaryType,

    @NotNull(message = "Minimum salary is required")
    @DecimalMin(value = "0.00", message = "Minimum salary cannot be negative")
    @Digits(integer = 13, fraction = 2, message = "Minimum salary must fit 13 integer digits and 2 decimal places")
    BigDecimal salaryMin,

    @NotNull(message = "Maximum salary is required")
    @DecimalMin(value = "0.00", message = "Maximum salary cannot be negative")
    @Digits(integer = 13, fraction = 2, message = "Maximum salary must fit 13 integer digits and 2 decimal places")
    BigDecimal salaryMax,

    @NotBlank(message = "Currency is required")
    @Size(max = 10)
    String currency,

    @NotNull(message = "Salary visibility is required")
    Boolean salaryVisible,

    List<@NotBlank @Size(max = 255) String> additionalBenefits,

    @NotBlank(message = "Description is required")
    String description,

    @NotBlank(message = "Requirements are required")
    String requirements,

    Long createdBy,

    @NotNull(message = "Company ID is required")
    @Positive(message = "Company ID must be positive")
    Long companyId
) {
}
