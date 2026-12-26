package jobspring_backend.features.Companys.Job.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import jobspring_backend.features.Companys.Company.entity.Company;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "jobs")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Job {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "job_id")
    private Long jobId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "company_id")
    private Company company;

    @Column(name = "created_by", length = 100)
    private Long createdBy;

    @NotBlank(message = "Job title is required")
    @Size(max = 200)
    @Column(name = "job_title", nullable = false, length = 200)
    private String jobTitle;

    @Size(max = 100)
    @Column(length = 100)
    private String industry;

    @Size(max = 50)
    @Column(name = "employment_type", length = 50)
    private String employmentType;

    @Size(max = 50)
    @Column(name = "work_mode", length = 50)
    private String workMode;

    @NotBlank(message = "Contact number is required")
    @Size(max = 30)
    @Column(name = "contact_number", nullable = false, length = 30)
    private String contactNumber;

    @NotBlank(message = "Email is required")
    @Email(message = "Email must be valid")
    @Size(max = 254)
    @Column(nullable = false, length = 254)
    private String email;

    @Size(max = 100)
    @Column(length = 100)
    private String province;

    @Size(max = 100)
    @Column(length = 100)
    private String khan;

    @NotNull(message = "Dateline is required")
    @Column(nullable = false)
    private LocalDate dateline;

    @Size(max = 1000)
    @Column(length = 1000)
    private String location;

    @DecimalMin(value = "-90", message = "Latitude must be at least -90")
    @DecimalMax(value = "90", message = "Latitude must not exceed 90")
    @Column(precision = 10, scale = 7)
    private BigDecimal latitude;

    @DecimalMin(value = "-180", message = "Longitude must be at least -180")
    @DecimalMax(value = "180", message = "Longitude must not exceed 180")
    @Column(precision = 10, scale = 7)
    private BigDecimal longitude;

    @NotBlank(message = "Salary type is required")
    @Size(max = 50)
    @Column(name = "salary_type", nullable = false, length = 50)
    private String salaryType;

    @NotNull(message = "Minimum salary is required")
    @DecimalMin(value = "0.00", message = "Minimum salary cannot be negative")
    @Digits(integer = 13, fraction = 2)
    @Column(name = "salary_min", nullable = false, precision = 15, scale = 2)
    private BigDecimal salaryMin;

    @NotNull(message = "Maximum salary is required")
    @DecimalMin(value = "0.00", message = "Maximum salary cannot be negative")
    @Digits(integer = 13, fraction = 2)
    @Column(name = "salary_max", nullable = false, precision = 15, scale = 2)
    private BigDecimal salaryMax;

    @NotBlank(message = "Currency is required")
    @Size(max = 10)
    @Column(nullable = false, length = 10)
    private String currency;

    @NotNull(message = "Salary visibility is required")
    @Column(name = "salary_visible", nullable = false)
    private Boolean salaryVisible;

    @ElementCollection
    @CollectionTable(name = "job_additional_benefits", joinColumns = @JoinColumn(name = "job_id"))
    @OrderColumn(name = "benefit_order")
    @Column(name = "benefit", nullable = false, length = 255)
    @Builder.Default
    private List<@NotBlank @Size(max = 255) String> additionalBenefits = new ArrayList<>();

    @NotBlank(message = "Description is required")
    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    @NotBlank(message = "Requirements are required")
    @Column(nullable = false, columnDefinition = "TEXT")
    private String requirements;

    @Column(name = "is_deleted", nullable = false)
    private boolean isDeleted;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    public void prePersist() {
        createdAt = LocalDateTime.now();
        isDeleted = false;
    }

    @PreUpdate
    public void preUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
