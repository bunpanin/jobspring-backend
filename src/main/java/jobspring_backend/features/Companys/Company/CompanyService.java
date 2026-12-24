package jobspring_backend.features.Companys.Company;

import jobspring_backend.features.Companys.Company.dto.requests.CreateCompanyRequest;
import jobspring_backend.features.Companys.Company.dto.requests.UpdateCompanyRequest;
import jobspring_backend.features.Companys.Company.dto.responses.CompanyResponse;

import java.util.List;

public interface CompanyService {

    CompanyResponse create(CreateCompanyRequest request);
    List<CompanyResponse> createMultiple(List<CreateCompanyRequest> requests);
    List<CompanyResponse> getAll();
    CompanyResponse getById(Long id);
    List<CompanyResponse> getByUserId(String userId);
    CompanyResponse update(Long id, UpdateCompanyRequest request);
    void delete(Long id);
}
