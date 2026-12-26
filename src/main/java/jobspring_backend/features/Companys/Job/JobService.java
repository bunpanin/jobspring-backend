package jobspring_backend.features.Companys.Job;

import jobspring_backend.features.Companys.Job.dto.requests.CreateJobRequest;
import jobspring_backend.features.Companys.Job.dto.requests.UpdateJobRequest;
import jobspring_backend.features.Companys.Job.dto.responses.JobResponse;

import java.util.List;

public interface JobService {

    JobResponse create(CreateJobRequest request);
    List<JobResponse> createMultiple(List<CreateJobRequest> requests);
    List<JobResponse> getAll();
    JobResponse getById(Long id);
    List<JobResponse> getByCompanyId(Long companyId);
    JobResponse update(Long id, UpdateJobRequest request);
    void delete(Long id);
}
