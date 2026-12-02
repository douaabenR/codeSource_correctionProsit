package esprit.canditature.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.LocalDate;

/** Fields Candidature needs from Job; the provider also returns a category object. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record JobDto(Long id, String name, String description, Boolean available, LocalDate date) {
}
