package jobspring_backend.features.Company.Job;

import jobspring_backend.features.Company.Job.dto.requests.CreateJobRequest;
import jobspring_backend.features.Company.Job.dto.requests.UpdateJobRequest;
import jobspring_backend.features.Company.Job.dto.responses.JobResponse;

import java.util.List;

public interface JobService {

    JobResponse create(CreateJobRequest request);
    List<JobResponse> createMultiple(List<CreateJobRequest> requests);
    List<JobResponse> getAll();
    JobResponse getById(Long id);
    JobResponse update(Long id, UpdateJobRequest request);
    void delete(Long id);
}
