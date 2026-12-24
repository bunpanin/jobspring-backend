package jobspring_backend.features.Companys.Company.dto.requests;

import jakarta.validation.constraints.*;

public record CreateCompanyRequest(
    @NotBlank(message = "Company name is required")
    @Size(max = 150)
    String companyName,

    @NotBlank(message = "User ID is required")
    @Size(max = 255)
    String userId,

    @Size(max = 100)
    String industry,

    String description,

    @Email(message = "Contact email must be valid")
    @Size(max = 254)
    String contactEmail,

    @Size(max = 30)
    String contactNumber,

    @Size(max = 500)
    String website,

    @Size(max = 255)
    String address,

    @Size(max = 100)
    String city,

    @Size(max = 100)
    String country,

    @Size(max = 1024)
    String logoObjectKey,

    @Size(max = 50)
    String companySize,

    @Positive(message = "Founded year must be greater than zero")
    Integer foundedYear
) {
}
