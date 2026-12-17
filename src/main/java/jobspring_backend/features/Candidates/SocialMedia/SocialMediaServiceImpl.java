package jobspring_backend.features.Candidates.SocialMedia;

import jobspring_backend.features.Candidates.Candidate.CandidateRepository;
import jobspring_backend.features.Candidates.Candidate.entity.Candidate;
import jobspring_backend.features.Candidates.SocialMedia.dto.requests.CreateSocialMediaRequest;
import jobspring_backend.features.Candidates.SocialMedia.dto.requests.UpdateSocialMediaRequest;
import jobspring_backend.features.Candidates.SocialMedia.dto.responses.SocialMediaResponse;
import jobspring_backend.features.Candidates.SocialMedia.entity.SocialMedia;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class SocialMediaServiceImpl implements SocialMediaService {

    private final SocialMediaRepository socialMediaRepository;
    private final CandidateRepository candidateRepository;

    @Override
    public SocialMediaResponse create(CreateSocialMediaRequest request) {
        SocialMedia socialMedia = buildSocialMedia(request);
        return mapToResponse(socialMediaRepository.save(socialMedia));
    }

    @Override
    public List<SocialMediaResponse> createMultiple(List<CreateSocialMediaRequest> requests) {
        if (requests == null || requests.isEmpty()) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Social media entries are required"
            );
        }

        List<SocialMedia> socialMedia = requests.stream()
            .map(this::buildSocialMedia)
            .toList();

        return socialMediaRepository.saveAll(socialMedia)
            .stream()
            .map(this::mapToResponse)
            .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<SocialMediaResponse> getAll() {
        return socialMediaRepository
            .findAllByIsDeletedFalseOrderBySocialMediaIdDesc()
            .stream()
            .map(this::mapToResponse)
            .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public SocialMediaResponse getById(Long id) {
        return mapToResponse(findSocialMedia(id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<SocialMediaResponse> getByCandidateId(Long candidateId) {
        findCandidate(candidateId);
        return socialMediaRepository
            .findAllByCandidate_CandidateIdAndIsDeletedFalseOrderBySocialMediaIdDesc(candidateId)
            .stream()
            .map(this::mapToResponse)
            .toList();
    }

    @Override
    public SocialMediaResponse update(Long id, UpdateSocialMediaRequest request) {
        SocialMedia socialMedia = findSocialMedia(id);

        if (request == null) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Social media request is required"
            );
        }

        String socialMediaName = validateSocialMediaName(request.socialMediaName());
        String socialMediaLink = request.socialMediaLink() == null
            ? socialMedia.getSocialMediaLink()
            : normalizeSocialMediaLink(request.socialMediaLink());
        socialMedia.setSocialMediaName(socialMediaName);
        socialMedia.setSocialMediaLink(socialMediaLink);

        return mapToResponse(socialMedia);
    }

    @Override
    public void delete(Long id) {
        SocialMedia socialMedia = findSocialMedia(id);
        socialMedia.setIsDeleted(true);
    }

    private SocialMedia buildSocialMedia(CreateSocialMediaRequest request) {
        if (request == null || request.candidateId() == null) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Candidate ID is required"
            );
        }

        String socialMediaName = validateSocialMediaName(request.socialMediaName());
        String socialMediaLink = normalizeSocialMediaLink(request.socialMediaLink());
        Candidate candidate = findCandidate(request.candidateId());

        return SocialMedia.builder()
            .candidate(candidate)
            .socialMediaName(socialMediaName)
            .socialMediaLink(socialMediaLink)
            .isDeleted(false)
            .build();
    }

    private String validateSocialMediaName(String socialMediaName) {
        if (socialMediaName == null || socialMediaName.isBlank()) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Social media name is required"
            );
        }

        if (socialMediaName.length() > 100) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Social media name cannot exceed 100 characters"
            );
        }

        return socialMediaName.trim();
    }

    private String normalizeSocialMediaLink(String socialMediaLink) {
        if (socialMediaLink == null) {
            return null;
        }

        if (socialMediaLink.length() > 2048) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Social media link cannot exceed 2048 characters"
            );
        }

        String trimmed = socialMediaLink.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private SocialMedia findSocialMedia(Long id) {
        return socialMediaRepository
            .findBySocialMediaIdAndIsDeletedFalse(id)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Social media not found with ID: " + id
            ));
    }

    private Candidate findCandidate(Long candidateId) {
        return candidateRepository
            .findByCandidateIdAndIsDeletedFalse(candidateId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Candidate not found with ID: " + candidateId
            ));
    }

    private SocialMediaResponse mapToResponse(SocialMedia socialMedia) {
        return new SocialMediaResponse(
            socialMedia.getSocialMediaId(),
            socialMedia.getCandidate().getCandidateId(),
            socialMedia.getSocialMediaName(),
            socialMedia.getSocialMediaLink(),
            socialMedia.getCreatedDate()
        );
    }
}
