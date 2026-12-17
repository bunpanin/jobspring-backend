package jobspring_backend.features.Candidates.SocialMedia.entity;

import jakarta.persistence.*;
import jobspring_backend.features.Candidates.Candidate.entity.Candidate;
import lombok.*;

import java.time.LocalDate;

@Entity
@Table(name = "SocialMedia")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SocialMedia {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "social_media_id")
    private Long socialMediaId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "candidate_id", nullable = false)
    private Candidate candidate;

    @Column(name = "social_media_name", length = 100, nullable = false)
    private String socialMediaName;

    @Column(name = "social_media_link", length = 2048)
    private String socialMediaLink;

    @Column(name = "created_date", nullable = false, updatable = false)
    private LocalDate createdDate;

    @Column(name = "is_deleted", nullable = false)
    private Boolean isDeleted;

    @PrePersist
    public void prePersist() {
        createdDate = LocalDate.now();
        isDeleted = false;
    }
}
