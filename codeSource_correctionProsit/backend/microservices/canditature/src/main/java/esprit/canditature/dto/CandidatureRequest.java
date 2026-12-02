package esprit.canditature.dto;

import java.time.LocalDate;

public record CandidatureRequest(Long candidateId, Long jobId, String motivation, LocalDate applicationDate) {
}
