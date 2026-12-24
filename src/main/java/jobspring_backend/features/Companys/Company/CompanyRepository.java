package jobspring_backend.features.Companys.Company;

import jobspring_backend.features.Companys.Company.entity.Company;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CompanyRepository extends JpaRepository<Company, Long> {

    List<Company> findAllByIsDeletedFalseOrderByCompanyIdDesc();
    Optional<Company> findByCompanyIdAndIsDeletedFalse(Long companyId);
    List<Company> findAllByUserIdAndIsDeletedFalseOrderByCompanyIdDesc(String userId);
}
