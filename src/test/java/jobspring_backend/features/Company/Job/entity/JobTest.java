package jobspring_backend.features.Company.Job.entity;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import jobspring_backend.features.Companys.Job.entity.Job;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

class JobTest {

    private static final ValidatorFactory FACTORY = Validation.buildDefaultValidatorFactory();
    private static final Validator VALIDATOR = FACTORY.getValidator();

    @AfterAll
    static void closeValidator() {
        FACTORY.close();
    }

    @Test
    void missingRequiredInputsAreReportedIncludingSalaryVisibility() {
        Set<String> missing = invalidFields(new Job());

        assertEquals(Set.of(
            "jobTitle", "contactNumber", "email", "dateline", "salaryType",
            "salaryMin", "salaryMax", "currency", "salaryVisible", "description", "requirements"
        ), missing);
    }

    @Test
    void validJobAllowsHiddenSalaryAndMissingOptionalLocationFields() {
        Job job = validJob();

        assertTrue(VALIDATOR.validate(job).isEmpty());
        assertNull(job.getLatitude());
        assertNull(job.getLongitude());
        assertNotNull(job.getAdditionalBenefits());
        assertTrue(job.getAdditionalBenefits().isEmpty());
    }

    @Test
    void invalidEmailIsRejected() {
        Job job = validJob();
        job.setEmail("invalid-address");

        assertEquals(Set.of("email"), invalidFields(job));
    }

    @Test
    void negativeSalaryAndOutOfRangeCoordinatesAreRejected() {
        Job job = validJob();
        job.setSalaryMin(new BigDecimal("-0.01"));
        job.setSalaryMax(new BigDecimal("-1.00"));
        job.setLatitude(new BigDecimal("90.0000001"));
        job.setLongitude(new BigDecimal("-180.0000001"));

        assertEquals(Set.of("salaryMin", "salaryMax", "latitude", "longitude"), invalidFields(job));
    }

    @Test
    void zeroSalaryAndCoordinateBoundariesAreAccepted() {
        Job job = validJob();
        job.setSalaryMin(BigDecimal.ZERO);
        job.setSalaryMax(BigDecimal.ZERO);
        job.setLatitude(new BigDecimal("-90"));
        job.setLongitude(new BigDecimal("180"));

        assertTrue(VALIDATOR.validate(job).isEmpty());
    }

    private Set<String> invalidFields(Job job) {
        return VALIDATOR.validate(job).stream()
            .map(violation -> violation.getPropertyPath().toString())
            .collect(Collectors.toSet());
    }

    private Job validJob() {
        return Job.builder()
            .jobTitle("Backend Developer")
            .contactNumber("012345678")
            .email("careers@example.com")
            .dateline(LocalDate.of(2027, 1, 31))
            .salaryType("MONTHLY")
            .salaryMin(new BigDecimal("800.00"))
            .salaryMax(new BigDecimal("1500.00"))
            .currency("USD")
            .salaryVisible(false)
            .description("Develop Spring Boot APIs")
            .requirements("Experience with Java and PostgreSQL")
            .build();
    }
}
