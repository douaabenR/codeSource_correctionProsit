package esprit.canditature.Service;

import esprit.canditature.FeignClient.CandidatClient;
import esprit.canditature.FeignClient.JobClient;
import esprit.canditature.dto.ApplicationCreateRequest;
import esprit.canditature.dto.Candidate;
import esprit.canditature.dto.JobDto;
import esprit.canditature.entity.Application;
import esprit.canditature.exception.ApplicationConflictException;
import esprit.canditature.exception.ApplicationNotFoundException;
import esprit.canditature.exception.InvalidApplicationDateException;
import esprit.canditature.repository.ApplicationRepository;
import feign.FeignException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.dao.DataIntegrityViolationException;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ApplicationServiceTest {

    @Mock
    private ApplicationRepository applicationRepository;
    @Mock
    private CandidatClient candidatClient;
    @Mock
    private JobClient jobClient;
    @InjectMocks
    private ApplicationService applicationService;

    @Test
    void createChecksProvidersAndUsesTodayWhenDateIsMissing() {
        when(candidatClient.findById(10L)).thenReturn(candidate(10L));
        when(jobClient.findById(20L)).thenReturn(job(20L, true));
        when(applicationRepository.existsByCandidateIdAndJobId(10L, 20L)).thenReturn(false);
        when(applicationRepository.saveAndFlush(any(Application.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var response = applicationService.create(new ApplicationCreateRequest(10L, 20L, "Je suis motivée", null));

        assertEquals(10L, response.candidateId());
        assertEquals(20L, response.jobId());
        assertEquals("Je suis motivée", response.motivation());
        assertEquals(LocalDate.now(), response.applicationDate());
        assertEquals("Amina", response.candidate().firstname());
        assertEquals("Développeuse", response.job().name());
        verify(applicationRepository).saveAndFlush(any(Application.class));
    }

    @Test
    void createRejectsAnUnavailableJob() {
        when(candidatClient.findById(10L)).thenReturn(candidate(10L));
        when(jobClient.findById(20L)).thenReturn(job(20L, false));

        assertThrows(ApplicationConflictException.class, () -> applicationService.create(
                new ApplicationCreateRequest(10L, 20L, "Motivation", null)));

        verify(applicationRepository, never()).saveAndFlush(any(Application.class));
    }

    @Test
    void createRejectsAnExistingCandidateAndJobPair() {
        when(candidatClient.findById(10L)).thenReturn(candidate(10L));
        when(jobClient.findById(20L)).thenReturn(job(20L, true));
        when(applicationRepository.existsByCandidateIdAndJobId(10L, 20L)).thenReturn(true);

        assertThrows(ApplicationConflictException.class, () -> applicationService.create(
                new ApplicationCreateRequest(10L, 20L, "Motivation", null)));

        verify(applicationRepository, never()).saveAndFlush(any(Application.class));
    }

    @Test
    void createMapsTheDatabaseUniqueConstraintToConflict() {
        when(candidatClient.findById(10L)).thenReturn(candidate(10L));
        when(jobClient.findById(20L)).thenReturn(job(20L, true));
        when(applicationRepository.existsByCandidateIdAndJobId(10L, 20L)).thenReturn(false);
        when(applicationRepository.saveAndFlush(any(Application.class)))
                .thenThrow(new DataIntegrityViolationException("uk_application_candidate_job"));

        assertThrows(ApplicationConflictException.class, () -> applicationService.create(
                new ApplicationCreateRequest(10L, 20L, "Motivation", null)));
    }

    @Test
    void createRejectsAFutureDateBeforeCallingRemoteServices() {
        assertThrows(InvalidApplicationDateException.class, () -> applicationService.create(
                new ApplicationCreateRequest(10L, 20L, "Motivation", LocalDate.now().plusDays(1))));

        verify(candidatClient, never()).findById(10L);
        verify(jobClient, never()).findById(20L);
    }

    @Test
    void missingRemoteCandidateIsReturnedAsNotFound() {
        when(candidatClient.findById(10L)).thenThrow(org.mockito.Mockito.mock(FeignException.NotFound.class));

        assertThrows(ApplicationNotFoundException.class, () -> applicationService.create(
                new ApplicationCreateRequest(10L, 20L, "Motivation", null)));
    }

    private Candidate candidate(Long id) {
        return new Candidate(id, "Amina", "Ben Ali", "amina@example.com", null);
    }

    private JobDto job(Long id, boolean available) {
        return new JobDto(id, "Développeuse", "Description", available, LocalDate.now());
    }
}
