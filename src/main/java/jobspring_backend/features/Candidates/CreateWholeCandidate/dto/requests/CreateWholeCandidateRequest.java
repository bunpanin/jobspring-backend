package jobspring_backend.features.Candidates.CreateWholeCandidate.dto.requests;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jobspring_backend.features.Candidates.Education.dto.requests.CreateEducationRequest;
import jobspring_backend.features.Candidates.WorkExperience.dto.requests.CreateWorkExperienceRequest;
import jobspring_backend.features.Candidates.Language.dto.requests.CreateCandidateLanguageRequest;
import jobspring_backend.features.Candidates.Achievement.dto.requests.CreateAchievementRequest;
import jobspring_backend.features.Candidates.Reference.dto.requests.CreateReferenceRequest;

import java.util.List;

public record CreateWholeCandidateRequest(
    @Size(max = 100) String jobLevelName,
    String industry,
    String address,
    String city,
    String country,
    String githubUsername,
    String linkedinUsername,
    String portfolio,
    String description,
    List<@NotNull CreateEducationRequest> educations,
    List<@NotNull CreateWorkExperienceRequest> workExperiences,
    List<@NotNull CreateCandidateLanguageRequest> languages,
    List<@NotNull CreateAchievementRequest> achievements,
    List<@NotNull CreateReferenceRequest> references
) {
    public CreateWholeCandidateRequest {
        educations = educations == null ? List.of() : educations;
        workExperiences = workExperiences == null ? List.of() : workExperiences;
        languages = languages == null ? List.of() : languages;
        achievements = achievements == null ? List.of() : achievements;
        references = references == null ? List.of() : references;
    }
}
