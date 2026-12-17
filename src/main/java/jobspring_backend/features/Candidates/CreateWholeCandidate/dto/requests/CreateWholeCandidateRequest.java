package jobspring_backend.features.Candidates.CreateWholeCandidate.dto.requests;

import jakarta.validation.constraints.NotNull;
import jobspring_backend.features.Candidates.Education.dto.requests.CreateEducationRequest;
import jobspring_backend.features.Candidates.WorkExperience.dto.requests.CreateWorkExperienceRequest;
import jobspring_backend.features.Candidates.Language.dto.requests.CreateCandidateLanguageRequest;
import jobspring_backend.features.Candidates.Achievement.dto.requests.CreateAchievementRequest;
import jobspring_backend.features.Candidates.Reference.dto.requests.CreateReferenceRequest;
import jobspring_backend.features.Candidates.SocialMedia.dto.requests.CreateSocialMediaRequest;

import java.util.List;

public record CreateWholeCandidateRequest(
    String industry,
    String address,
    String city,
    String description,
    List<@NotNull CreateEducationRequest> educations,
    List<@NotNull CreateWorkExperienceRequest> workExperiences,
    List<@NotNull CreateCandidateLanguageRequest> languages,
    List<@NotNull CreateAchievementRequest> achievements,
    List<@NotNull CreateReferenceRequest> references,
    List<@NotNull CreateSocialMediaRequest> socialMedia
) {
    public CreateWholeCandidateRequest {
        educations = educations == null ? List.of() : educations;
        workExperiences = workExperiences == null ? List.of() : workExperiences;
        languages = languages == null ? List.of() : languages;
        achievements = achievements == null ? List.of() : achievements;
        references = references == null ? List.of() : references;
        socialMedia = socialMedia == null ? List.of() : socialMedia;
    }
}
