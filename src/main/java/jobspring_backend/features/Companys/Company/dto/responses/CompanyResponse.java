package jobspring_backend.features.Companys.Company.dto.responses;

import java.time.LocalDateTime;

public record CompanyResponse(
    Long companyId,
    String companyName,
    String userId,
    String industry,
    String description,
    String contactEmail,
    String contactNumber,
    String website,
    String address,
    String city,
    String country,
    String logoObjectKey,
    String companySize,
    Integer foundedYear,
    LocalDateTime createdAt,
    LocalDateTime updatedAt
) {
}
