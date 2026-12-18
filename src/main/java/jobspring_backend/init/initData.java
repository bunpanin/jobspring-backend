package jobspring_backend.init;


import jakarta.annotation.PostConstruct;
import jobspring_backend.features.Candidates.EducationLevel.EducationLevelRepository;
import jobspring_backend.features.Candidates.EducationLevel.entity.EducationLevel;
import jobspring_backend.features.Candidates.JobLevel.JobLevelRepository;
import jobspring_backend.features.Candidates.JobLevel.entity.JobLevel;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class initData {

    private final EducationLevelRepository educationLevelRepository;
    private final JobLevelRepository jobLevelRepository;

    @PostConstruct
    void init(){
        initEducationLevels();
        initJobLevels();
    }

    private void initEducationLevels() {
        List<String> names = List.of(
                "High School",
                "Associate Degree",
                "Bachelor",
                "Master",
                "Doctorate"
        );
        for (String name : names) {
            if (educationLevelRepository.findByNameIgnoreCase(name).isPresent()) {
                continue;
            }
            EducationLevel educationLevel = EducationLevel.builder().name(name).isDeleted(false).build();
            educationLevelRepository.save(educationLevel);
        }
    }

    private void initJobLevels() {
        List<String> names = List.of(
                "Entry level",
                "Junior Level",
                "Mid Level",
                "Senior Level",
                "Manager Level",
                "Top Executive"
        );
        for (String name : names) {
            JobLevel jobLevel = JobLevel.builder().name(name).isDeleted(false).build();
            jobLevelRepository.save(jobLevel);

        }
    }

}
