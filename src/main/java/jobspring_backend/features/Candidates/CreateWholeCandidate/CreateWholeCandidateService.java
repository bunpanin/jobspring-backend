package jobspring_backend.features.Candidates.CreateWholeCandidate;

import jobspring_backend.features.Candidates.CreateWholeCandidate.dto.requests.CreateWholeCandidateRequest;
import jobspring_backend.features.Candidates.CreateWholeCandidate.dto.responses.CreateWholeCandidateResponse;

public interface CreateWholeCandidateService {

    CreateWholeCandidateResponse save(Long candidateId, CreateWholeCandidateRequest request);
}
