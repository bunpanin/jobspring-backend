package jobspring_backend.features.SocialMedia;

import jobspring_backend.features.Candidates.Candidate.CandidateRepository;
import jobspring_backend.features.Candidates.Candidate.entity.Candidate;
import jobspring_backend.features.Candidates.SocialMedia.SocialMediaRepository;
import jobspring_backend.features.Candidates.SocialMedia.SocialMediaServiceImpl;
import jobspring_backend.features.Candidates.SocialMedia.dto.requests.CreateSocialMediaRequest;
import jobspring_backend.features.Candidates.SocialMedia.dto.requests.UpdateSocialMediaRequest;
import jobspring_backend.features.Candidates.SocialMedia.dto.responses.SocialMediaResponse;
import jobspring_backend.features.Candidates.SocialMedia.entity.SocialMedia;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class SocialMediaServiceImplTest {

    @Test
    void createTrimsNameAndStoresAnActiveSocialMediaForTheCandidate() {
        Fixture fixture = new Fixture();
        fixture.stubCandidate(7L);
        when(fixture.repository.save(any(SocialMedia.class))).thenAnswer(invocation -> {
            SocialMedia socialMedia = invocation.getArgument(0);
            assertEquals(7L, socialMedia.getCandidate().getCandidateId());
            assertEquals("GitHub", socialMedia.getSocialMediaName());
            assertEquals("https://github.com/panin-dev", socialMedia.getSocialMediaLink());
            assertFalse(socialMedia.getIsDeleted());
            socialMedia.prePersist();
            socialMedia.setSocialMediaId(31L);
            return socialMedia;
        });

        SocialMediaResponse result = fixture.service.create(
            new CreateSocialMediaRequest(7L, " GitHub ", " https://github.com/panin-dev ")
        );

        assertEquals(31L, result.socialMediaId());
        assertEquals(7L, result.candidateId());
        assertEquals("GitHub", result.socialMediaName());
        assertEquals("https://github.com/panin-dev", result.socialMediaLink());
        assertEquals(LocalDate.now(), result.createdDate());
    }

    @Test
    void createRejectsMissingOrDeletedCandidate() {
        Fixture fixture = new Fixture();

        assertStatus(HttpStatus.NOT_FOUND, () -> fixture.service.create(
            new CreateSocialMediaRequest(99L, "GitHub", null)
        ));
        verifyNoInteractions(fixture.repository);
    }

    @Test
    void createRejectsInvalidNamesBeforeSaving() {
        Fixture fixture = new Fixture();
        for (String name : Arrays.asList(null, "", "   ", "a".repeat(101))) {
            assertStatus(HttpStatus.BAD_REQUEST, () -> fixture.service.create(
                new CreateSocialMediaRequest(7L, name, null)
            ));
        }
        verifyNoInteractions(fixture.repository);
    }

    @Test
    void createRejectsMissingCandidateIdOrRequest() {
        Fixture fixture = new Fixture();

        assertStatus(HttpStatus.BAD_REQUEST, () -> fixture.service.create(null));
        assertStatus(HttpStatus.BAD_REQUEST, () -> fixture.service.create(
            new CreateSocialMediaRequest(null, "GitHub", null)
        ));
    }

    @Test
    void createMultipleStoresEveryEntryWithItsOwnCandidate() {
        Fixture fixture = new Fixture();
        fixture.stubCandidate(7L);
        fixture.stubCandidate(8L);
        when(fixture.repository.saveAll(any())).thenAnswer(invocation -> invocation.getArgument(0));

        List<SocialMediaResponse> result = fixture.service.createMultiple(List.of(
            new CreateSocialMediaRequest(7L, " GitHub ", "https://github.com/panin-dev"),
            new CreateSocialMediaRequest(8L, " LinkedIn ", "https://linkedin.com/in/panin")
        ));

        assertEquals(2, result.size());
        assertEquals("GitHub", result.get(0).socialMediaName());
        assertEquals(7L, result.get(0).candidateId());
        assertEquals("LinkedIn", result.get(1).socialMediaName());
        assertEquals(8L, result.get(1).candidateId());
        assertEquals("https://github.com/panin-dev", result.get(0).socialMediaLink());
        assertEquals("https://linkedin.com/in/panin", result.get(1).socialMediaLink());
    }

    @Test
    void createMultipleRejectsMissingEmptyOrNullEntries() {
        Fixture fixture = new Fixture();

        assertStatus(HttpStatus.BAD_REQUEST, () -> fixture.service.createMultiple(null));
        assertStatus(HttpStatus.BAD_REQUEST, () -> fixture.service.createMultiple(List.of()));
        assertStatus(HttpStatus.BAD_REQUEST, () -> fixture.service.createMultiple(
            Arrays.asList((CreateSocialMediaRequest) null)
        ));
        verifyNoInteractions(fixture.repository);
    }

    @Test
    void createMultipleValidatesTheEntireBatchBeforeSaving() {
        Fixture fixture = new Fixture();
        fixture.stubCandidate(7L);

        assertStatus(HttpStatus.NOT_FOUND, () -> fixture.service.createMultiple(List.of(
            new CreateSocialMediaRequest(7L, "GitHub", null),
            new CreateSocialMediaRequest(99L, "LinkedIn", null)
        )));
        verifyNoInteractions(fixture.repository);
    }

    @Test
    void getAllReturnsMappedActiveRecords() {
        Fixture fixture = new Fixture();
        when(fixture.repository.findAllByIsDeletedFalseOrderBySocialMediaIdDesc())
            .thenReturn(List.of(fixture.entry(32L, "LinkedIn"), fixture.entry(31L, "GitHub")));

        List<SocialMediaResponse> result = fixture.service.getAll();

        assertEquals(List.of(32L, 31L), result.stream().map(SocialMediaResponse::socialMediaId).toList());
        assertEquals(List.of("LinkedIn", "GitHub"), result.stream().map(SocialMediaResponse::socialMediaName).toList());
    }

    @Test
    void getByIdReturnsTheMatchingRecord() {
        Fixture fixture = new Fixture();
        when(fixture.repository.findBySocialMediaIdAndIsDeletedFalse(31L))
            .thenReturn(Optional.of(fixture.entry(31L, "GitHub")));

        SocialMediaResponse result = fixture.service.getById(31L);

        assertEquals(31L, result.socialMediaId());
        assertEquals(7L, result.candidateId());
        assertEquals("GitHub", result.socialMediaName());
        assertEquals(LocalDate.of(2026, 12, 17), result.createdDate());
        assertEquals("https://example.com/profile", result.socialMediaLink());
    }

    @Test
    void getByIdRejectsMissingOrDeletedRecords() {
        Fixture fixture = new Fixture();
        assertStatus(HttpStatus.NOT_FOUND, () -> fixture.service.getById(99L));
    }

    @Test
    void getByCandidateIdReturnsOnlyThatCandidatesRecords() {
        Fixture fixture = new Fixture();
        fixture.stubCandidate(7L);
        when(fixture.repository.findAllByCandidate_CandidateIdAndIsDeletedFalseOrderBySocialMediaIdDesc(7L))
            .thenReturn(List.of(fixture.entry(31L, "GitHub")));

        List<SocialMediaResponse> result = fixture.service.getByCandidateId(7L);

        assertEquals(1, result.size());
        assertEquals(7L, result.getFirst().candidateId());
        assertEquals("GitHub", result.getFirst().socialMediaName());
    }

    @Test
    void getByCandidateIdReturnsAnEmptyListForACandidateWithoutSocialMedia() {
        Fixture fixture = new Fixture();
        fixture.stubCandidate(7L);
        assertTrue(fixture.service.getByCandidateId(7L).isEmpty());
    }

    @Test
    void getByCandidateIdRejectsMissingOrDeletedCandidates() {
        Fixture fixture = new Fixture();
        assertStatus(HttpStatus.NOT_FOUND, () -> fixture.service.getByCandidateId(99L));
        verifyNoInteractions(fixture.repository);
    }

    @Test
    void deleteMarksTheRecordDeletedWithoutRemovingIt() {
        Fixture fixture = new Fixture();
        SocialMedia entry = fixture.entry(31L, "GitHub");
        when(fixture.repository.findBySocialMediaIdAndIsDeletedFalse(31L))
            .thenReturn(Optional.of(entry));

        fixture.service.delete(31L);

        assertTrue(entry.getIsDeleted());
        assertEquals("GitHub", entry.getSocialMediaName());
        verify(fixture.repository, never()).delete(any(SocialMedia.class));
        verify(fixture.repository, never()).deleteById(any());
    }

    @Test
    void deleteRejectsMissingOrAlreadyDeletedRecords() {
        Fixture fixture = new Fixture();
        assertStatus(HttpStatus.NOT_FOUND, () -> fixture.service.delete(99L));
    }

    @Test
    void updateTrimsNameAndPreservesCandidateAndCreationDetails() {
        Fixture fixture = new Fixture();
        SocialMedia entry = fixture.entry(31L, "GitHub");
        when(fixture.repository.findBySocialMediaIdAndIsDeletedFalse(31L))
            .thenReturn(Optional.of(entry));

        SocialMediaResponse result = fixture.service.update(31L, new UpdateSocialMediaRequest(
            " LinkedIn ", " https://linkedin.com/in/panin "
        ));

        assertEquals("LinkedIn", entry.getSocialMediaName());
        assertEquals("LinkedIn", result.socialMediaName());
        assertEquals("https://linkedin.com/in/panin", entry.getSocialMediaLink());
        assertEquals("https://linkedin.com/in/panin", result.socialMediaLink());
        assertEquals(31L, result.socialMediaId());
        assertEquals(7L, result.candidateId());
        assertEquals(LocalDate.of(2026, 12, 17), result.createdDate());
        assertFalse(entry.getIsDeleted());
    }

    @Test
    void updateRejectsInvalidNamesWithoutChangingTheRecord() {
        Fixture fixture = new Fixture();
        SocialMedia entry = fixture.entry(31L, "GitHub");
        when(fixture.repository.findBySocialMediaIdAndIsDeletedFalse(31L))
            .thenReturn(Optional.of(entry));

        for (String name : Arrays.asList(null, "", "   ", "a".repeat(101))) {
            assertStatus(HttpStatus.BAD_REQUEST, () -> fixture.service.update(
                31L, new UpdateSocialMediaRequest(name, null)
            ));
            assertEquals("GitHub", entry.getSocialMediaName());
        }
        assertStatus(HttpStatus.BAD_REQUEST, () -> fixture.service.update(31L, null));
    }

    @Test
    void updateRejectsMissingOrDeletedRecords() {
        Fixture fixture = new Fixture();
        assertStatus(HttpStatus.NOT_FOUND, () -> fixture.service.update(
            99L, new UpdateSocialMediaRequest("LinkedIn", null)
        ));
    }

    @Test
    void updateAcceptsANameAtTheLengthLimit() {
        Fixture fixture = new Fixture();
        when(fixture.repository.findBySocialMediaIdAndIsDeletedFalse(31L))
            .thenReturn(Optional.of(fixture.entry(31L, "GitHub")));

        SocialMediaResponse result = fixture.service.update(31L, new UpdateSocialMediaRequest("a".repeat(100), null));

        assertEquals("a".repeat(100), result.socialMediaName());
    }

    @Test
    void createAcceptsAnOmittedLink() {
        Fixture fixture = new Fixture();
        fixture.stubCandidate(7L);
        when(fixture.repository.save(any(SocialMedia.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

        SocialMediaResponse result = fixture.service.create(new CreateSocialMediaRequest(7L, "GitHub", null));

        assertNull(result.socialMediaLink());
    }

    @Test
    void createRejectsALinkExceedingTheColumnLimit() {
        Fixture fixture = new Fixture();
        fixture.stubCandidate(7L);

        assertStatus(HttpStatus.BAD_REQUEST, () -> fixture.service.create(
            new CreateSocialMediaRequest(7L, "GitHub", "a".repeat(2049))
        ));
        verifyNoInteractions(fixture.repository);
    }

    @Test
    void updatePreservesTheExistingLinkWhenItIsOmitted() {
        Fixture fixture = new Fixture();
        SocialMedia entry = fixture.entry(31L, "GitHub");
        when(fixture.repository.findBySocialMediaIdAndIsDeletedFalse(31L))
            .thenReturn(Optional.of(entry));

        SocialMediaResponse result = fixture.service.update(31L, new UpdateSocialMediaRequest("LinkedIn", null));

        assertEquals("https://example.com/profile", entry.getSocialMediaLink());
        assertEquals("https://example.com/profile", result.socialMediaLink());
    }

    @Test
    void updateClearsTheLinkWhenItIsBlank() {
        Fixture fixture = new Fixture();
        SocialMedia entry = fixture.entry(31L, "GitHub");
        when(fixture.repository.findBySocialMediaIdAndIsDeletedFalse(31L))
            .thenReturn(Optional.of(entry));

        SocialMediaResponse result = fixture.service.update(31L, new UpdateSocialMediaRequest("GitHub", "   "));

        assertNull(entry.getSocialMediaLink());
        assertNull(result.socialMediaLink());
    }

    @Test
    void updateRejectsAnOversizedLinkBeforeChangingTheRecord() {
        Fixture fixture = new Fixture();
        SocialMedia entry = fixture.entry(31L, "GitHub");
        when(fixture.repository.findBySocialMediaIdAndIsDeletedFalse(31L))
            .thenReturn(Optional.of(entry));

        assertStatus(HttpStatus.BAD_REQUEST, () -> fixture.service.update(
            31L, new UpdateSocialMediaRequest("LinkedIn", "a".repeat(2049))
        ));

        assertEquals("GitHub", entry.getSocialMediaName());
        assertEquals("https://example.com/profile", entry.getSocialMediaLink());
    }

    private static void assertStatus(HttpStatus expected, Runnable operation) {
        ResponseStatusException exception = assertThrows(ResponseStatusException.class, operation::run);
        assertEquals(expected, exception.getStatusCode());
    }

    private static class Fixture {
        private final SocialMediaRepository repository = mock(SocialMediaRepository.class);
        private final CandidateRepository candidateRepository = mock(CandidateRepository.class);
        private final SocialMediaServiceImpl service = new SocialMediaServiceImpl(repository, candidateRepository);

        private void stubCandidate(Long candidateId) {
            when(candidateRepository.findByCandidateIdAndIsDeletedFalse(candidateId))
                .thenReturn(Optional.of(Candidate.builder().candidateId(candidateId).build()));
        }

        private SocialMedia entry(Long id, String name) {
            return SocialMedia.builder()
                .socialMediaId(id)
                .candidate(Candidate.builder().candidateId(7L).build())
                .socialMediaName(name)
                .socialMediaLink("https://example.com/profile")
                .createdDate(LocalDate.of(2026, 12, 17))
                .isDeleted(false)
                .build();
        }
    }
}
