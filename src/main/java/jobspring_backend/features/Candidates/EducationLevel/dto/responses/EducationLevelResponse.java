package jobspring_backend.features.Candidates.EducationLevel.dto.responses;

import java.time.LocalDate;

public record EducationLevelResponse(
    Long educationLevelId,
    String name,
    LocalDate createdDate,
    boolean isDeleted
) {
}
