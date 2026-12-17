package jobspring_backend.features.Candidates.SocialMedia.dto.requests;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateSocialMediaRequest(
    @NotNull(message = "Candidate ID is required")
    Long candidateId,

    @NotBlank(message = "Social media name is required")
    @Size(max = 100, message = "Social media name cannot exceed 100 characters")
    String socialMediaName,

    @Size(max = 2048, message = "Social media link cannot exceed 2048 characters")
    String socialMediaLink
) {
}
