package jobspring_backend.features.Candidates.SocialMedia.dto.responses;

import java.time.LocalDate;

public record SocialMediaResponse(
    Long socialMediaId,
    Long candidateId,
    String socialMediaName,
    String socialMediaLink,
    LocalDate createdDate
) {
}
