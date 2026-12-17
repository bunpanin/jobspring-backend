package jobspring_backend.features.Candidates.SocialMedia;

import jobspring_backend.features.Candidates.SocialMedia.entity.SocialMedia;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SocialMediaRepository extends JpaRepository<SocialMedia, Long> {

    List<SocialMedia> findAllByIsDeletedFalseOrderBySocialMediaIdDesc();
    Optional<SocialMedia> findBySocialMediaIdAndIsDeletedFalse(Long socialMediaId);
    List<SocialMedia> findAllByCandidate_CandidateIdAndIsDeletedFalseOrderBySocialMediaIdDesc(
        Long candidateId
    );
}
