package jobspring_backend.features.Company.Job;

import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import jobspring_backend.features.Companys.Company.CompanyRepository;
import jobspring_backend.features.Companys.Company.entity.Company;
import jobspring_backend.features.Companys.Job.JobController;
import jobspring_backend.features.Companys.Job.JobRepository;
import jobspring_backend.features.Companys.Job.JobServiceImpl;
import jobspring_backend.features.Companys.Job.entity.Job;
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

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class JobControllerTest {

    private static final ValidatorFactory VALIDATION = Validation.buildDefaultValidatorFactory();
    private static final String BODY = """
        {
          "companyId":1, "jobTitle":"Backend Developer", "industry":"IT", "employmentType":"FULL_TIME",
          "workMode":"ONSITE", "contactNumber":"012345678", "email":"careers@example.com",
          "province":"Phnom Penh", "khan":"Toul Kork", "dateline":"2027-01-31",
          "location":"Office", "latitude":"11.5564", "longitude":null,
          "salaryType":"MONTHLY", "salaryMin":"800.00", "salaryMax":"1500.00",
          "currency":"USD", "salaryVisible":false, "additionalBenefits":["Insurance", "Lunch"],
          "description":"Develop REST APIs", "requirements":"Experience with Java"
        }
        """;

    @AfterAll
    static void closeValidation() {
        VALIDATION.close();
    }

    @Test
    void crudRoundTripUsesExistingPathAndHidesSoftDeletedJobs() throws Exception {
        MockMvc mvc = mvc();

        mvc.perform(post("/api/v1/Job").contentType(MediaType.APPLICATION_JSON).content(BODY))
            .andExpect(status().isCreated()).andExpect(jsonPath("jobId").value(1))
            .andExpect(jsonPath("salaryVisible").value(false)).andExpect(jsonPath("companyId").value(1))
            .andExpect(jsonPath("salaryMin").value(800.0))
            .andExpect(jsonPath("dateline").value("2027-01-31"))
            .andExpect(jsonPath("additionalBenefits[1]").value("Lunch"));
        mvc.perform(get("/api/v1/Job")).andExpect(status().isOk()).andExpect(jsonPath("$[0].jobId").value(1));
        mvc.perform(get("/api/v1/Job/1")).andExpect(status().isOk()).andExpect(jsonPath("jobTitle").value("Backend Developer"));
        mvc.perform(put("/api/v1/Job/1").contentType(MediaType.APPLICATION_JSON)
                .content(BODY.replace("Backend Developer", "Senior Java Developer")))
            .andExpect(status().isOk()).andExpect(jsonPath("jobTitle").value("Senior Java Developer"));
        mvc.perform(delete("/api/v1/Job/1")).andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/Job/1")).andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/Job")).andExpect(status().isOk()).andExpect(content().json("[]"));
        mvc.perform(put("/api/v1/Job/1").contentType(MediaType.APPLICATION_JSON).content(BODY))
            .andExpect(status().isNotFound());
        mvc.perform(delete("/api/v1/Job/1")).andExpect(status().isNotFound());
    }

    @Test
    void createMultipleAcceptsAnArrayAndRejectsInvalidEntries() throws Exception {
        MockMvc mvc = mvc();
        mvc.perform(post("/api/v1/Job/multiple").contentType(MediaType.APPLICATION_JSON)
                .content("[" + BODY + "," + BODY + "]"))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.length()").value(2));
        for (String body : List.of("[]", "[null]", "[{}]")) {
            mvc.perform(post("/api/v1/Job/multiple").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());
        }
    }

    @Test
    void validationRejectsMissingRequiredValuesAndWrongDatesAndSalaryRanges() throws Exception {
        MockMvc mvc = mvc();
        for (String body : List.of("{}", BODY.replace("\"salaryVisible\":false,", ""),
                BODY.replace("careers@example.com", "invalid-email"),
                BODY.replace("2027-01-31", "not-a-date"),
                BODY.replace("\"800.00\"", "\"2000.00\""))) {
            mvc.perform(post("/api/v1/Job").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());
        }
    }

    @Test
    void salariesThatDoNotFitTheDatabaseColumnAreRejectedBeforeSaving() throws Exception {
        MockMvc mvc = mvc();
        for (String body : List.of(
                BODY.replace("\"1500.00\"", "\"10000000000000.00\""),
                BODY.replace("\"800.00\"", "\"800.001\""))) {
            mvc.perform(post("/api/v1/Job").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());
        }
    }

    @Test
    void createdByIsSavedReturnedAndPreservedDuringUpdate() throws Exception {
        MockMvc mvc = mvc();
        String withCreator = BODY.replace("\"jobTitle\":", "\"createdBy\":7,\"jobTitle\":");

        mvc.perform(post("/api/v1/Job").contentType(MediaType.APPLICATION_JSON).content(withCreator))
            .andExpect(status().isCreated()).andExpect(jsonPath("createdBy").value(7));
        mvc.perform(get("/api/v1/Job/1"))
            .andExpect(status().isOk()).andExpect(jsonPath("createdBy").value(7));
        mvc.perform(put("/api/v1/Job/1").contentType(MediaType.APPLICATION_JSON).content(BODY))
            .andExpect(status().isOk()).andExpect(jsonPath("createdBy").value(7));
    }

    @Test
    void bulkCreationKeepsEachJobsCreator() throws Exception {
        MockMvc mvc = mvc();
        String first = BODY.replace("\"jobTitle\":", "\"createdBy\":7,\"jobTitle\":");
        String second = BODY.replace("\"jobTitle\":", "\"createdBy\":8,\"jobTitle\":");

        mvc.perform(post("/api/v1/Job/multiple").contentType(MediaType.APPLICATION_JSON)
                .content("[" + first + "," + second + "]"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$[0].createdBy").value(7))
            .andExpect(jsonPath("$[1].createdBy").value(8));
    }

    @Test
    void getByCompanyIdFiltersJobsAndExcludesDeletedJobs() throws Exception {
        MockMvc mvc = mvc();
        mvc.perform(post("/api/v1/Job").contentType(MediaType.APPLICATION_JSON).content(BODY))
            .andExpect(status().isCreated());
        mvc.perform(post("/api/v1/Job").contentType(MediaType.APPLICATION_JSON)
                .content(BODY.replace("\"companyId\":1", "\"companyId\":2")))
            .andExpect(status().isCreated());
        mvc.perform(post("/api/v1/Job").contentType(MediaType.APPLICATION_JSON).content(BODY))
            .andExpect(status().isCreated());

        mvc.perform(get("/api/v1/Job/company/1"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2))
            .andExpect(jsonPath("$[0].jobId").value(3)).andExpect(jsonPath("$[1].jobId").value(1));
        mvc.perform(delete("/api/v1/Job/3")).andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/Job/company/1"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1))
            .andExpect(jsonPath("$[0].companyId").value(1));
        mvc.perform(get("/api/v1/Job/company/2"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1))
            .andExpect(jsonPath("$[0].jobId").value(2));
        mvc.perform(get("/api/v1/Job/company/3"))
            .andExpect(status().isOk()).andExpect(content().json("[]"));
        mvc.perform(get("/api/v1/Job/company/99")).andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/Job/company/0")).andExpect(status().isBadRequest());
    }

    @Test
    void jobCreationRequiresAnActiveCompanyAndInvalidBatchWritesNothing() throws Exception {
        MockMvc mvc = mvc();
        mvc.perform(post("/api/v1/Job").contentType(MediaType.APPLICATION_JSON)
                .content(BODY.replace("\"companyId\":1,", "")))
            .andExpect(status().isBadRequest());
        mvc.perform(post("/api/v1/Job").contentType(MediaType.APPLICATION_JSON)
                .content(BODY.replace("\"companyId\":1", "\"companyId\":0")))
            .andExpect(status().isBadRequest());
        mvc.perform(post("/api/v1/Job").contentType(MediaType.APPLICATION_JSON)
                .content(BODY.replace("\"companyId\":1", "\"companyId\":99")))
            .andExpect(status().isNotFound());
        mvc.perform(post("/api/v1/Job/multiple").contentType(MediaType.APPLICATION_JSON)
                .content("[" + BODY + "," + BODY.replace("\"companyId\":1", "\"companyId\":99") + "]"))
            .andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/Job")).andExpect(status().isOk()).andExpect(content().json("[]"));
    }

    private MockMvc mvc() {
        JobRepository repository = mock(JobRepository.class);
        CompanyRepository companies = mock(CompanyRepository.class);
        for (long id : new long[]{1L, 2L, 3L}) {
            when(companies.findByCompanyIdAndIsDeletedFalse(id))
                .thenReturn(Optional.of(Company.builder().companyId(id).isDeleted(false).build()));
        }
        Map<Long, Job> rows = new HashMap<>();
        when(repository.save(any(Job.class))).thenAnswer(invocation -> {
            Job job = invocation.getArgument(0);
            job.setJobId((long) rows.size() + 1);
            job.prePersist();
            rows.put(job.getJobId(), job);
            return job;
        });
        when(repository.saveAll(anyList())).thenAnswer(invocation -> {
            List<Job> jobs = invocation.getArgument(0);
            List<Job> saved = new ArrayList<>();
            for (Job job : jobs) saved.add(repository.save(job));
            return saved;
        });
        when(repository.findByJobIdAndIsDeletedFalse(anyLong())).thenAnswer(invocation ->
            Optional.ofNullable(rows.get(invocation.<Long>getArgument(0))).filter(job -> !job.isDeleted()));
        when(repository.findAllByIsDeletedFalseOrderByJobIdDesc()).thenAnswer(invocation -> rows.values().stream()
            .filter(job -> !job.isDeleted()).sorted(Comparator.comparing(Job::getJobId).reversed()).toList());
        when(repository.findAllByCompany_CompanyIdAndIsDeletedFalseOrderByJobIdDesc(anyLong()))
            .thenAnswer(invocation -> rows.values().stream()
                .filter(job -> !job.isDeleted() && job.getCompany() != null
                    && job.getCompany().getCompanyId().equals(invocation.<Long>getArgument(0)))
                .sorted(Comparator.comparing(Job::getJobId).reversed()).toList());
        return MockMvcBuilders.standaloneSetup(new JobController(new JobServiceImpl(repository, companies, VALIDATION.getValidator())))
            .setValidator(new SpringValidatorAdapter(VALIDATION.getValidator())).build();
    }
}
