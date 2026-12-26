package jobspring_backend.features.Companys.Job;

import jobspring_backend.features.Companys.Job.entity.Job;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface JobRepository extends JpaRepository<Job, Long> {

    List<Job> findAllByIsDeletedFalseOrderByJobIdDesc();
    Optional<Job> findByJobIdAndIsDeletedFalse(Long jobId);
    List<Job> findAllByCompany_CompanyIdAndIsDeletedFalseOrderByJobIdDesc(Long companyId);
}
