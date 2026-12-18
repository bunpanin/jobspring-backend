package jobspring_backend.features.Candidates.JobLevel.dto.respone;

import java.time.LocalDate;

public record JobLevelResponse(
        Long jobLevelId,
        String name,
        LocalDate createdDate,
        Boolean isDeleted

) {
}
