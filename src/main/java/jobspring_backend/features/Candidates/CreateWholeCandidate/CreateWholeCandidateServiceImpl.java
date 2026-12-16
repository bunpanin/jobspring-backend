package jobspring_backend.features.Candidates.CreateWholeCandidate;

import jakarta.validation.Validator;
import jobspring_backend.features.Candidates.Achievement.AchievementService;
import jobspring_backend.features.Candidates.Achievement.dto.requests.CreateAchievementRequest;
import jobspring_backend.features.Candidates.Candidate.CandidateService;
import jobspring_backend.features.Candidates.Candidate.dto.requests.UpdateCandidateRequest;
import jobspring_backend.features.Candidates.Candidate.dto.responses.CandidateResponse;
import jobspring_backend.features.Candidates.CreateWholeCandidate.dto.requests.CreateWholeCandidateRequest;
import jobspring_backend.features.Candidates.CreateWholeCandidate.dto.responses.CreateWholeCandidateResponse;
import jobspring_backend.features.Candidates.Education.EducationService;
import jobspring_backend.features.Candidates.Education.dto.requests.CreateEducationRequest;
import jobspring_backend.features.Candidates.JobLevel.JobLevelRepository;
import jobspring_backend.features.Candidates.Language.LanguageService;
import jobspring_backend.features.Candidates.Language.dto.requests.CreateCandidateLanguageRequest;
import jobspring_backend.features.Candidates.Reference.ReferenceService;
import jobspring_backend.features.Candidates.Reference.dto.requests.CreateReferenceRequest;
import jobspring_backend.features.Candidates.WorkExperience.WorkExperienceService;
import jobspring_backend.features.Candidates.WorkExperience.dto.requests.CreateWorkExperienceRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class CreateWholeCandidateServiceImpl implements CreateWholeCandidateService {

    private final CandidateService candidateService;
    private final JobLevelRepository jobLevelRepository;
    private final EducationService educationService;
    private final WorkExperienceService workExperienceService;
    private final LanguageService languageService;
    private final AchievementService achievementService;
    private final ReferenceService referenceService;
    private final Validator validator;

    @Override
    public CreateWholeCandidateResponse save(Long candidateId, CreateWholeCandidateRequest request) {
        if (candidateId == null || candidateId <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Candidate ID must be positive");
        }
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Candidate request is required");
        }
        validate(request);
        UpdateCandidateRequest candidateRequest = validate(new UpdateCandidateRequest(
            null, null, null, null, findJobLevelId(request.jobLevelName()),
            request.industry(), request.address(), request.city(), request.country(),
            request.githubUsername(), request.linkedinUsername(), request.portfolio(), request.description()
        ));
        CandidateResponse candidate = candidateService.update(candidateId, candidateRequest);
        String creator = candidate.userId();

        List<CreateEducationRequest> educations = request.educations().stream()
            .map(education -> validate(new CreateEducationRequest(
                candidateId, education.institution(), education.educationLevelId(), education.majorName(),
                education.city(), education.country(), education.startDate(), education.endDate(),
                education.isCurrent(), education.isHidden(), createdBy(education.createdBy(), creator)
            )))
            .toList();
        List<CreateWorkExperienceRequest> workExperiences = request.workExperiences().stream()
            .map(experience -> validate(new CreateWorkExperienceRequest(
                candidateId, experience.jobTitle(), experience.jobLevelId(), experience.companyName(),
                experience.typeOfExperienceId(), experience.city(), experience.country(),
                createdBy(experience.createdBy(), creator), experience.startDate(), experience.endDate(),
                experience.isCurrent(), experience.jobResponsibility()
            )))
            .toList();
        List<CreateCandidateLanguageRequest> languages = request.languages().stream()
            .map(language -> validate(new CreateCandidateLanguageRequest(
                candidateId, language.languageName(), language.languageLevelId()
            )))
            .toList();
        List<CreateAchievementRequest> achievements = request.achievements().stream()
            .map(achievement -> validate(new CreateAchievementRequest(
                candidateId, achievement.title(), achievement.achievementDate(), achievement.description(),
                createdBy(achievement.createdBy(), creator)
            )))
            .toList();
        List<CreateReferenceRequest> references = request.references().stream()
            .map(reference -> validate(new CreateReferenceRequest(
                candidateId, reference.fullName(), reference.position(), reference.companyName(),
                reference.phoneNumber(), reference.email(), createdBy(reference.createdBy(), creator)
            )))
            .toList();

        return new CreateWholeCandidateResponse(
            candidate,
            educations.isEmpty() ? List.of() : educationService.createMultiple(educations),
            workExperiences.isEmpty() ? List.of() : workExperienceService.createMultiple(workExperiences),
            languages.isEmpty() ? List.of() : languageService.createMultiple(languages),
            achievements.isEmpty() ? List.of() : achievementService.createMultiple(achievements),
            references.isEmpty() ? List.of() : referenceService.createMultiple(references)
        );
    }

    private Long findJobLevelId(String name) {
        if (name == null || name.isBlank()) {
            return null;
        }
        return jobLevelRepository.findAllByStatusTrue().stream()
            .filter(level -> level.getName().equalsIgnoreCase(name.trim()))
            .findFirst()
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Active job level not found with name: " + name
            ))
            .getJobLevelId();
    }

    private String createdBy(String value, String userId) {
        return value == null || value.isBlank() ? userId : value;
    }

    private <T> T validate(T request) {
        var violations = validator.validate(request);
        if (!violations.isEmpty()) {
            String message = violations.stream()
                .map(violation -> violation.getPropertyPath() + ": " + violation.getMessage())
                .sorted()
                .collect(Collectors.joining("; "));
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
        }
        return request;
    }
}
