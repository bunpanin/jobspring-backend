package jobspring_backend.features.Company.entity;

import jobspring_backend.features.Companys.Company.entity.Company;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class CompanyTest {

    @Test
    void newCompanyGetsCreationTimestampAndStartsUndeleted() {
        Company company = Company.builder()
            .companyName("JobSpring Technology")
            .userId("employer-7")
            .build();
        LocalDateTime before = LocalDateTime.now();

        company.prePersist();

        assertNotNull(company.getCreatedAt());
        assertFalse(company.getCreatedAt().isBefore(before));
        assertFalse(company.getCreatedAt().isAfter(LocalDateTime.now()));
        assertFalse(company.isDeleted());
        assertNull(company.getUpdatedAt());
    }

    @Test
    void updateRefreshesTimestampWithoutChangingCreationTimeOrSoftDeletion() {
        LocalDateTime createdAt = LocalDateTime.of(2026, 1, 1, 9, 0);
        Company company = Company.builder()
            .companyName("JobSpring Technology")
            .userId("employer-7")
            .createdAt(createdAt)
            .updatedAt(createdAt)
            .isDeleted(true)
            .build();
        LocalDateTime before = LocalDateTime.now();

        company.preUpdate();

        assertEquals(createdAt, company.getCreatedAt());
        assertTrue(company.isDeleted());
        assertFalse(company.getUpdatedAt().isBefore(before));
        assertFalse(company.getUpdatedAt().isAfter(LocalDateTime.now()));
    }
}
