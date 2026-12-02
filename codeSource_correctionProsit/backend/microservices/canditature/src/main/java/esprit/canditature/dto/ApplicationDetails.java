package esprit.canditature.dto;

import esprit.canditature.entity.Application;

import java.time.LocalDate;

public record ApplicationDetails(Long id, Long candidateId, Long jobId,
                                 String motivation, LocalDate applicationDate,
                                 Candidate candidate, JobDto job) {

    public static ApplicationDetails from(Application application, Candidate candidate, JobDto job) {
        return new ApplicationDetails(application.getId(), application.getCandidateId(), application.getJobId(),
                application.getMotivation(), application.getApplicationDate(), candidate, job);
    }
}
