package esprit.canditature.dto;

import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/** Both fields are optional; at least one must be supplied for an update. */
public record ApplicationUpdateRequest(
        @Size(max = 2000, message = "motivation ne peut pas dépasser 2000 caractères")
        String motivation,
        LocalDate applicationDate
) {
}
