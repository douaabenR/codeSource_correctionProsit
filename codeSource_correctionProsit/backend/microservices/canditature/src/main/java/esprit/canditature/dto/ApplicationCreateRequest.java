package esprit.canditature.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record ApplicationCreateRequest(
        @NotNull(message = "candidateId est obligatoire")
        Long candidateId,

        @NotNull(message = "jobId est obligatoire")
        Long jobId,

        @NotBlank(message = "motivation est obligatoire")
        @Size(max = 2000, message = "motivation ne peut pas dépasser 2000 caractères")
        String motivation,

        @PastOrPresent(message = "applicationDate ne peut pas être dans le futur")
        LocalDate applicationDate
) {
}
