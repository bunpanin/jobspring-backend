package jobspring_backend.features.Candidates.CreateWholeCandidate.dto.responses;

import jobspring_backend.features.Candidates.Candidate.dto.responses.CandidateResponse;
import jobspring_backend.features.Candidates.Education.dto.responses.EducationResponse;
import jobspring_backend.features.Candidates.WorkExperience.dto.responses.WorkExperienceResponse;
import jobspring_backend.features.Candidates.Language.dto.responses.CandidateLanguageResponse;
import jobspring_backend.features.Candidates.Achievement.dto.responses.AchievementResponse;
import jobspring_backend.features.Candidates.Reference.dto.responses.ReferenceResponse;
import jobspring_backend.features.Candidates.SocialMedia.dto.responses.SocialMediaResponse;

import java.util.List;

public record CreateWholeCandidateResponse(
    CandidateResponse candidate,
    List<EducationResponse> educations,
    List<WorkExperienceResponse> workExperiences,
    List<CandidateLanguageResponse> languages,
    List<AchievementResponse> achievements,
    List<ReferenceResponse> references,
    List<SocialMediaResponse> socialMedia
) {
}
