package esprit.canditature.Service;

import esprit.canditature.FeignClient.CandidatClient;
import esprit.canditature.FeignClient.JobClient;
import esprit.canditature.dto.ApplicationCreateRequest;
import esprit.canditature.dto.ApplicationDetails;
import esprit.canditature.dto.ApplicationSummary;
import esprit.canditature.dto.ApplicationUpdateRequest;
import esprit.canditature.dto.Candidate;
import esprit.canditature.dto.JobDto;
import esprit.canditature.entity.Application;
import esprit.canditature.exception.ApplicationConflictException;
import esprit.canditature.exception.ApplicationNotFoundException;
import esprit.canditature.exception.InvalidApplicationDateException;
import esprit.canditature.exception.InvalidApplicationException;
import esprit.canditature.exception.RemoteBadGatewayException;
import esprit.canditature.exception.RemoteServiceUnavailableException;
import esprit.canditature.repository.ApplicationRepository;
import feign.FeignException;
import feign.RetryableException;
import feign.codec.DecodeException;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.function.Supplier;

@Service
@Transactional
public class ApplicationService {

    private static final String UNIQUE_CONSTRAINT = "uk_application_candidate_job";

    private final ApplicationRepository applicationRepository;
    private final CandidatClient candidatClient;
    private final JobClient jobClient;

    public ApplicationService(ApplicationRepository applicationRepository,
                              CandidatClient candidatClient,
                              JobClient jobClient) {
        this.applicationRepository = applicationRepository;
        this.candidatClient = candidatClient;
        this.jobClient = jobClient;
    }

    @Transactional(readOnly = true)
    public List<ApplicationSummary> search(Long candidateId, Long jobId) {
        return applicationRepository.search(candidateId, jobId).stream()
                .map(ApplicationSummary::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public ApplicationDetails findById(Long id) {
        Application application = getApplication(id);
        Candidate candidate = findCandidate(application.getCandidateId());
        JobDto job = findJob(application.getJobId());
        return ApplicationDetails.from(application, candidate, job);
    }

    public ApplicationDetails create(ApplicationCreateRequest request) {
        LocalDate applicationDate = request.applicationDate() == null
                ? LocalDate.now() : request.applicationDate();
        validateDate(applicationDate);

        Candidate candidate = findCandidate(request.candidateId());
        JobDto job = findJob(request.jobId());
        if (!Boolean.TRUE.equals(job.available())) {
            throw new ApplicationConflictException("L'offre " + request.jobId() + " n'est pas disponible.");
        }
        if (applicationRepository.existsByCandidateIdAndJobId(request.candidateId(), request.jobId())) {
            throw duplicateApplication(request.candidateId(), request.jobId());
        }

        Application application = new Application();
        application.setCandidateId(request.candidateId());
        application.setJobId(request.jobId());
        application.setMotivation(request.motivation().trim());
        application.setApplicationDate(applicationDate);

        Application saved;
        try {
            saved = applicationRepository.saveAndFlush(application);
        } catch (DataIntegrityViolationException exception) {
            if (isDuplicateApplicationConstraint(exception)) {
                throw duplicateApplication(request.candidateId(), request.jobId());
            }
            throw exception;
        }
        return ApplicationDetails.from(saved, candidate, job);
    }

    public ApplicationSummary update(Long id, ApplicationUpdateRequest request) {
        if (request.motivation() == null && request.applicationDate() == null) {
            throw new InvalidApplicationException("Fournissez une motivation ou une date à modifier.");
        }

        Application application = getApplication(id);
        if (request.motivation() != null) {
            if (request.motivation().isBlank()) {
                throw new InvalidApplicationException("La motivation ne peut pas être vide.");
            }
            application.setMotivation(request.motivation().trim());
        }
        if (request.applicationDate() != null) {
            validateDate(request.applicationDate());
            application.setApplicationDate(request.applicationDate());
        }
        return ApplicationSummary.from(applicationRepository.save(application));
    }

    public void delete(Long id) {
        applicationRepository.delete(getApplication(id));
    }

    private Candidate findCandidate(Long id) {
        return callRemote(() -> candidatClient.findById(id), "candidat", id);
    }

    private JobDto findJob(Long id) {
        return callRemote(() -> jobClient.findById(id), "offre", id);
    }

    private <T> T callRemote(Supplier<T> call, String resource, Long id) {
        try {
            T response = call.get();
            if (response == null) {
                throw new RemoteBadGatewayException("Réponse vide du service distant pour " + resource + " " + id + ".", null);
            }
            return response;
        } catch (FeignException.NotFound exception) {
            throw new ApplicationNotFoundException("Le/la " + resource + " " + id + " n'existe pas.");
        } catch (RetryableException exception) {
            throw new RemoteServiceUnavailableException("Le service " + resource + " est inaccessible.", exception);
        } catch (DecodeException exception) {
            throw new RemoteBadGatewayException("La réponse du service " + resource + " est illisible.", exception);
        } catch (FeignException exception) {
            if (exception.status() >= 500 || exception.status() < 0) {
                throw new RemoteServiceUnavailableException("Le service " + resource + " ne répond pas correctement.", exception);
            }
            throw new RemoteBadGatewayException("Le service " + resource + " a renvoyé une réponse inattendue.", exception);
        }
    }

    private Application getApplication(Long id) {
        return applicationRepository.findById(id)
                .orElseThrow(() -> new ApplicationNotFoundException("La candidature " + id + " n'existe pas."));
    }

    private void validateDate(LocalDate applicationDate) {
        if (applicationDate.isAfter(LocalDate.now())) {
            throw new InvalidApplicationDateException("La date de candidature ne peut pas être dans le futur.");
        }
    }

    private ApplicationConflictException duplicateApplication(Long candidateId, Long jobId) {
        return new ApplicationConflictException(
                "Le candidat " + candidateId + " a déjà postulé à l'offre " + jobId + ".");
    }

    private boolean isDuplicateApplicationConstraint(Throwable exception) {
        for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
            if (cause instanceof ConstraintViolationException constraint
                    && UNIQUE_CONSTRAINT.equalsIgnoreCase(constraint.getConstraintName())) {
                return true;
            }
            if (cause.getMessage() != null && cause.getMessage().contains(UNIQUE_CONSTRAINT)) {
                return true;
            }
        }
        return false;
    }
}
