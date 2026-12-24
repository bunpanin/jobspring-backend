package jobspring_backend.features.Companys.Company;

import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import jobspring_backend.features.Companys.Company.entity.Company;
import jobspring_backend.features.Companys.Company.dto.requests.CreateCompanyRequest;
import jobspring_backend.features.Companys.Company.dto.requests.UpdateCompanyRequest;
import jobspring_backend.features.Companys.Company.dto.responses.CompanyResponse;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

class CompanyServiceImplTest {

    private static final ValidatorFactory VALIDATION = Validation.buildDefaultValidatorFactory();

    @AfterAll
    static void closeValidation() {
        VALIDATION.close();
    }

    @Test
    void createNormalizesProfileAndReturnsSavedCompany() {
        CompanyRepository repository = mock(CompanyRepository.class);
        when(repository.save(any(Company.class))).thenAnswer(invocation -> {
            Company company = invocation.getArgument(0);
            company.setCompanyId(7L);
            company.prePersist();
            return company;
        });

        CompanyResponse response = service(repository).create(create(" Example Technology ", " employer-7 "));

        assertEquals(7L, response.companyId());
        assertEquals("Example Technology", response.companyName());
        assertEquals("employer-7", response.userId());
        assertEquals("IT", response.industry());
        assertEquals("A software company", response.description());
        assertEquals("logos/example.png", response.logoObjectKey());
        assertEquals(2018, response.foundedYear());
        assertNotNull(response.createdAt());
    }

    @Test
    void invalidCreateIsRejectedBeforeSaving() {
        CompanyRepository repository = mock(CompanyRepository.class);
        CompanyServiceImpl service = service(repository);
        badRequest(() -> service.create(null));
        badRequest(() -> service.create(create(" ", "employer-7")));
        badRequest(() -> service.create(create("Company", " ")));
        verifyNoInteractions(repository);
    }

    @Test
    void invalidBatchIsRejectedBeforeAnyWrites() {
        CompanyRepository repository = mock(CompanyRepository.class);
        CompanyServiceImpl service = service(repository);
        badRequest(() -> service.createMultiple(null));
        badRequest(() -> service.createMultiple(List.of()));
        badRequest(() -> service.createMultiple(List.of(create("Valid", "user-1"), create(" ", "user-2"))));
        List<CreateCompanyRequest> requests = new ArrayList<>();
        requests.add(null);
        badRequest(() -> service.createMultiple(requests));
        verifyNoInteractions(repository);
    }

    @Test
    void createMultipleReturnsAllCompaniesInRequestOrder() {
        CompanyRepository repository = mock(CompanyRepository.class);
        when(repository.saveAll(anyList())).thenAnswer(invocation -> {
            List<Company> companies = invocation.getArgument(0);
            for (int i = 0; i < companies.size(); i++) {
                companies.get(i).setCompanyId((long) i + 1);
                companies.get(i).prePersist();
            }
            return companies;
        });

        List<CompanyResponse> response = service(repository).createMultiple(List.of(
            create("First", "user-1"), create("Second", "user-2")
        ));

        assertEquals(List.of("First", "Second"), response.stream().map(CompanyResponse::companyName).toList());
        assertEquals(List.of("user-1", "user-2"), response.stream().map(CompanyResponse::userId).toList());
    }

    @Test
    void getAllMapsActiveCompaniesInRepositoryOrder() {
        CompanyRepository repository = mock(CompanyRepository.class);
        when(repository.findAllByIsDeletedFalseOrderByCompanyIdDesc()).thenReturn(List.of(company(2L), company(1L)));

        assertEquals(List.of(2L, 1L), service(repository).getAll().stream().map(CompanyResponse::companyId).toList());
    }

    @Test
    void getByIdReturnsCompanyAndMissingIdReturns404() {
        CompanyRepository repository = mock(CompanyRepository.class);
        when(repository.findByCompanyIdAndIsDeletedFalse(1L)).thenReturn(Optional.of(company(1L)));
        CompanyServiceImpl service = service(repository);

        assertEquals(1L, service.getById(1L).companyId());
        assertEquals(HttpStatus.NOT_FOUND, assertThrows(ResponseStatusException.class, () -> service.getById(9L)).getStatusCode());
    }

    @Test
    void getByUserIdTrimsTheIdentifierAndReturnsAList() {
        CompanyRepository repository = mock(CompanyRepository.class);
        when(repository.findAllByUserIdAndIsDeletedFalseOrderByCompanyIdDesc("employer-7"))
            .thenReturn(List.of(company(2L), company(1L)));
        CompanyServiceImpl service = service(repository);

        assertEquals(List.of(2L, 1L), service.getByUserId(" employer-7 ").stream().map(CompanyResponse::companyId).toList());
        assertTrue(service.getByUserId("unknown-user").isEmpty());
        badRequest(() -> service.getByUserId(" "));
        badRequest(() -> service.getByUserId(null));
    }

    @Test
    void updateReplacesProfilePreservingOwnerAndCreationTime() {
        CompanyRepository repository = mock(CompanyRepository.class);
        Company company = company(1L);
        when(repository.findByCompanyIdAndIsDeletedFalse(1L)).thenReturn(Optional.of(company));

        CompanyResponse response = service(repository).update(1L, update(" Updated Company "));

        assertEquals("Updated Company", response.companyName());
        assertEquals("employer-7", response.userId());
        assertEquals(LocalDateTime.of(2026, 1, 1, 9, 0), response.createdAt());
        assertNotNull(response.updatedAt());
        assertNull(company.getIndustry());
        assertNull(company.getLogoObjectKey());
        assertNull(company.getFoundedYear());
    }

    @Test
    void invalidUpdateDoesNotMutateTheManagedCompany() {
        CompanyRepository repository = mock(CompanyRepository.class);
        Company company = company(1L);
        when(repository.findByCompanyIdAndIsDeletedFalse(1L)).thenReturn(Optional.of(company));

        badRequest(() -> service(repository).update(1L, update(" ")));

        assertEquals("Original Company", company.getCompanyName());
        assertEquals("logos/original.png", company.getLogoObjectKey());
    }

    @Test
    void deleteMarksTheCompanyDeletedWithoutRemovingItsRow() {
        CompanyRepository repository = mock(CompanyRepository.class);
        Company company = company(1L);
        when(repository.findByCompanyIdAndIsDeletedFalse(1L)).thenReturn(Optional.of(company));

        service(repository).delete(1L);

        assertTrue(company.isDeleted());
        verify(repository, never()).delete(any(Company.class));
    }

    @Test
    void invalidIdsReturn400AndUnknownUpdatesAndDeletesReturn404() {
        CompanyServiceImpl service = service(mock(CompanyRepository.class));
        badRequest(() -> service.getById(null));
        badRequest(() -> service.getById(0L));
        assertEquals(HttpStatus.NOT_FOUND, assertThrows(ResponseStatusException.class,
            () -> service.update(9L, update("Company"))).getStatusCode());
        assertEquals(HttpStatus.NOT_FOUND, assertThrows(ResponseStatusException.class,
            () -> service.delete(9L)).getStatusCode());
    }

    private CompanyServiceImpl service(CompanyRepository repository) {
        return new CompanyServiceImpl(repository, VALIDATION.getValidator());
    }

    private void badRequest(Runnable action) {
        assertEquals(HttpStatus.BAD_REQUEST, assertThrows(ResponseStatusException.class, action::run).getStatusCode());
    }

    private CreateCompanyRequest create(String name, String userId) {
        return new CreateCompanyRequest(name, userId, " IT ", " A software company ", "hr@example.com",
            "012345678", " https://example.com ", " Toul Kork ", " Phnom Penh ", " Cambodia ",
            " logos/example.png ", " 51-200 ", 2018);
    }

    private UpdateCompanyRequest update(String name) {
        return new UpdateCompanyRequest(name, null, null, null, null, null, null, null, null, null, null, null);
    }

    private Company company(Long id) {
        return Company.builder().companyId(id).companyName("Original Company").userId("employer-7")
            .industry("IT").logoObjectKey("logos/original.png").foundedYear(2018)
            .createdAt(LocalDateTime.of(2026, 1, 1, 9, 0)).isDeleted(false).build();
    }
}
