package esprit.canditature.dto;

import esprit.canditature.entity.Application;

import java.time.LocalDate;

public record ApplicationSummary(Long id, Long candidateId, Long jobId,
                                 String motivation, LocalDate applicationDate) {

    public static ApplicationSummary from(Application application) {
        return new ApplicationSummary(application.getId(), application.getCandidateId(),
                application.getJobId(), application.getMotivation(), application.getApplicationDate());
    }
}
