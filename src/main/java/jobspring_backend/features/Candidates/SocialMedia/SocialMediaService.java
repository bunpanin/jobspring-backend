package jobspring_backend.features.Candidates.SocialMedia;

import jobspring_backend.features.Candidates.SocialMedia.dto.requests.CreateSocialMediaRequest;
import jobspring_backend.features.Candidates.SocialMedia.dto.requests.UpdateSocialMediaRequest;
import jobspring_backend.features.Candidates.SocialMedia.dto.responses.SocialMediaResponse;

import java.util.List;

public interface SocialMediaService {

    SocialMediaResponse create(CreateSocialMediaRequest request);
    List<SocialMediaResponse> createMultiple(List<CreateSocialMediaRequest> requests);
    List<SocialMediaResponse> getAll();
    SocialMediaResponse getById(Long id);
    List<SocialMediaResponse> getByCandidateId(Long candidateId);
    SocialMediaResponse update(Long id, UpdateSocialMediaRequest request);
    void delete(Long id);
}
