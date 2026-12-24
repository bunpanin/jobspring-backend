package jobspring_backend.features.Companys.Company;

import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import jobspring_backend.features.Companys.Company.entity.Company;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.SpringValidatorAdapter;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class CompanyControllerTest {

    private static final ValidatorFactory VALIDATION = Validation.buildDefaultValidatorFactory();
    private static final String BODY = """
        {"companyName":"Example Technology","userId":"employer-7","industry":"IT",
         "description":"Build software","contactEmail":"hr@example.com","contactNumber":"012345678",
         "website":"https://example.com","address":"Toul Kork","city":"Phnom Penh","country":"Cambodia",
         "logoObjectKey":"logos/example.png","companySize":"51-200","foundedYear":2018}
        """;

    @AfterAll
    static void closeValidation() {
        VALIDATION.close();
    }

    @Test
    void crudRoundTripPreservesUserAndExcludesDeletedCompanies() throws Exception {
        MockMvc mvc = mvc();
        mvc.perform(post("/api/v1/Company").contentType(MediaType.APPLICATION_JSON).content(BODY))
            .andExpect(status().isCreated()).andExpect(jsonPath("companyId").value(1))
            .andExpect(jsonPath("userId").value("employer-7"));
        mvc.perform(get("/api/v1/Company")).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/api/v1/Company/1")).andExpect(status().isOk()).andExpect(jsonPath("companyName").value("Example Technology"));
        mvc.perform(get("/api/v1/Company/user/employer-7")).andExpect(status().isOk()).andExpect(jsonPath("$[0].companyId").value(1));
        mvc.perform(put("/api/v1/Company/1").contentType(MediaType.APPLICATION_JSON).content("{\"companyName\":\"New Company\"}"))
            .andExpect(status().isOk()).andExpect(jsonPath("companyName").value("New Company"))
            .andExpect(jsonPath("userId").value("employer-7"));
        mvc.perform(delete("/api/v1/Company/1")).andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/Company/1")).andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/Company")).andExpect(status().isOk()).andExpect(content().json("[]"));
        mvc.perform(get("/api/v1/Company/user/employer-7")).andExpect(status().isOk()).andExpect(content().json("[]"));
        mvc.perform(delete("/api/v1/Company/1")).andExpect(status().isNotFound());
        mvc.perform(put("/api/v1/Company/1").contentType(MediaType.APPLICATION_JSON).content("{\"companyName\":\"New Company\"}"))
            .andExpect(status().isNotFound());
    }

    @Test
    void batchCreationAcceptsArraysAndRejectsInvalidEntries() throws Exception {
        MockMvc mvc = mvc();
        mvc.perform(post("/api/v1/Company/multiple").contentType(MediaType.APPLICATION_JSON)
                .content("[" + BODY + "," + BODY.replace("employer-7", "employer-8") + "]"))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.length()").value(2));
        mvc.perform(get("/api/v1/Company/user/employer-8"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
        for (String body : List.of("[]", "[null]", "[{}]")) {
            mvc.perform(post("/api/v1/Company/multiple").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());
        }
    }

    @Test
    void invalidPayloadsReturn400AndOptionalFieldsCanBeOmitted() throws Exception {
        MockMvc mvc = mvc();
        for (String body : List.of("{}", "{\"companyName\":\"Company\"}",
                BODY.replace("hr@example.com", "not-an-email"), BODY.replace("2018", "-1"),
                BODY.replace("Example Technology", "x".repeat(151)))) {
            mvc.perform(post("/api/v1/Company").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());
        }
        mvc.perform(post("/api/v1/Company").contentType(MediaType.APPLICATION_JSON)
                .content("{\"companyName\":\"Minimal Company\",\"userId\":\"employer-7\"}"))
            .andExpect(status().isCreated());
        mvc.perform(get("/api/v1/Company/user/unknown-user"))
            .andExpect(status().isOk()).andExpect(content().json("[]"));
    }

    private MockMvc mvc() {
        CompanyRepository repository = mock(CompanyRepository.class);
        Map<Long, Company> rows = new HashMap<>();
        when(repository.save(any(Company.class))).thenAnswer(invocation -> {
            Company company = invocation.getArgument(0);
            company.setCompanyId((long) rows.size() + 1);
            company.prePersist();
            rows.put(company.getCompanyId(), company);
            return company;
        });
        when(repository.saveAll(anyList())).thenAnswer(invocation -> {
            List<Company> companies = invocation.getArgument(0);
            List<Company> saved = new ArrayList<>();
            for (Company company : companies) saved.add(repository.save(company));
            return saved;
        });
        when(repository.findByCompanyIdAndIsDeletedFalse(anyLong())).thenAnswer(invocation ->
            Optional.ofNullable(rows.get(invocation.<Long>getArgument(0))).filter(company -> !company.isDeleted()));
        when(repository.findAllByIsDeletedFalseOrderByCompanyIdDesc()).thenAnswer(invocation -> rows.values().stream()
            .filter(company -> !company.isDeleted()).sorted(Comparator.comparing(Company::getCompanyId).reversed()).toList());
        when(repository.findAllByUserIdAndIsDeletedFalseOrderByCompanyIdDesc(anyString())).thenAnswer(invocation -> rows.values().stream()
            .filter(company -> !company.isDeleted() && company.getUserId().equals(invocation.<String>getArgument(0)))
            .sorted(Comparator.comparing(Company::getCompanyId).reversed()).toList());
        return MockMvcBuilders.standaloneSetup(new CompanyController(new CompanyServiceImpl(repository, VALIDATION.getValidator())))
            .setValidator(new SpringValidatorAdapter(VALIDATION.getValidator())).build();
    }
}
