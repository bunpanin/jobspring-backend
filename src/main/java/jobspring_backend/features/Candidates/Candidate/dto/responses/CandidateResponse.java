package jobspring_backend.features.Candidates.Candidate.dto.responses;

import com.fasterxml.jackson.annotation.JsonInclude;
import jobspring_backend.features.Candidates.Achievement.dto.responses.AchievementResponse;
import jobspring_backend.features.Candidates.Education.dto.responses.EducationResponse;
import jobspring_backend.features.Candidates.Language.dto.responses.CandidateLanguageResponse;
import jobspring_backend.features.Candidates.Reference.dto.responses.ReferenceResponse;
import jobspring_backend.features.Candidates.Skill.dto.responses.SkillResponse;
import jobspring_backend.features.Candidates.SocialMedia.dto.responses.SocialMediaResponse;
import jobspring_backend.features.Candidates.SocialMedia.entity.SocialMedia;
import jobspring_backend.features.Candidates.WorkExperience.dto.responses.WorkExperienceResponse;

import java.time.LocalDate;
import java.util.List;

public record CandidateResponse(

        Long candidateId,
        String userId,
        String gender,
        String contactNumber,
        LocalDate dateOfBirth,
        String industry,
        String address,
        String city,
        String country,
        String description,
        boolean isDeleted,
        LocalDate createdAt,
        @JsonInclude(JsonInclude.Include.NON_NULL) List<EducationResponse> educations,
        @JsonInclude(JsonInclude.Include.NON_NULL) List<WorkExperienceResponse> workExperiences,
        @JsonInclude(JsonInclude.Include.NON_NULL) List<CandidateLanguageResponse> languages,
        @JsonInclude(JsonInclude.Include.NON_NULL) List<AchievementResponse> achievements,
        @JsonInclude(JsonInclude.Include.NON_NULL) List<ReferenceResponse> references,
        @JsonInclude(JsonInclude.Include.NON_NULL) List<SkillResponse> skills,
        @JsonInclude(JsonInclude.Include.NON_NULL) List<SocialMediaResponse> socialMedias

) {
}
