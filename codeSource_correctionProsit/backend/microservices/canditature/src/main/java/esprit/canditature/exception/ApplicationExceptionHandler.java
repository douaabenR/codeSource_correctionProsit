package esprit.canditature.exception;

import feign.FeignException;
import feign.RetryableException;
import feign.codec.DecodeException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class ApplicationExceptionHandler {

    @ExceptionHandler(ApplicationNotFoundException.class)
    public ProblemDetail notFound(ApplicationNotFoundException exception) {
        return problem(HttpStatus.NOT_FOUND, "Ressource introuvable", exception.getMessage());
    }

    @ExceptionHandler(ApplicationConflictException.class)
    public ProblemDetail conflict(ApplicationConflictException exception) {
        return problem(HttpStatus.CONFLICT, "Conflit", exception.getMessage());
    }

    @ExceptionHandler({InvalidApplicationDateException.class, InvalidApplicationException.class})
    public ProblemDetail invalidApplication(RuntimeException exception) {
        return problem(HttpStatus.BAD_REQUEST, "Requête invalide", exception.getMessage());
    }

    @ExceptionHandler(RemoteServiceUnavailableException.class)
    public ProblemDetail serviceUnavailable(RemoteServiceUnavailableException exception) {
        return problem(HttpStatus.SERVICE_UNAVAILABLE, "Service distant indisponible", exception.getMessage());
    }

    @ExceptionHandler(RemoteBadGatewayException.class)
    public ProblemDetail badGateway(RemoteBadGatewayException exception) {
        return problem(HttpStatus.BAD_GATEWAY, "Réponse distante invalide", exception.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail validation(MethodArgumentNotValidException exception) {
        Map<String, String> errors = new LinkedHashMap<>();
        for (FieldError error : exception.getBindingResult().getFieldErrors()) {
            errors.putIfAbsent(error.getField(), error.getDefaultMessage());
        }
        ProblemDetail detail = problem(HttpStatus.BAD_REQUEST, "Validation échouée", "Un ou plusieurs champs sont invalides.");
        detail.setProperty("errors", errors);
        return detail;
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ProblemDetail unreadableBody(HttpMessageNotReadableException exception) {
        return problem(HttpStatus.BAD_REQUEST, "Corps de requête invalide", "Le JSON est absent ou mal formé.");
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ProblemDetail invalidParameter(MethodArgumentTypeMismatchException exception) {
        return problem(HttpStatus.BAD_REQUEST, "Paramètre invalide",
                "Le paramètre '" + exception.getName() + "' a une valeur invalide.");
    }

    // Defensive mappings for Feign exceptions that escape a client call wrapper.
    @ExceptionHandler(FeignException.NotFound.class)
    public ProblemDetail remoteNotFound(FeignException.NotFound exception) {
        return problem(HttpStatus.NOT_FOUND, "Ressource distante introuvable", "Le candidat ou l'offre demandé n'existe pas.");
    }

    @ExceptionHandler(RetryableException.class)
    public ProblemDetail retryable(RetryableException exception) {
        return problem(HttpStatus.SERVICE_UNAVAILABLE, "Service distant indisponible", "Impossible de joindre un service distant.");
    }

    @ExceptionHandler(DecodeException.class)
    public ProblemDetail decode(DecodeException exception) {
        return problem(HttpStatus.BAD_GATEWAY, "Réponse distante invalide", "La réponse JSON d'un service distant est illisible.");
    }

    @ExceptionHandler(FeignException.class)
    public ProblemDetail feign(FeignException exception) {
        if (exception.status() >= 500 || exception.status() < 0) {
            return problem(HttpStatus.SERVICE_UNAVAILABLE, "Service distant indisponible", "Un service distant a échoué.");
        }
        return problem(HttpStatus.BAD_GATEWAY, "Réponse distante inattendue", "Un service distant a renvoyé une erreur.");
    }

    private ProblemDetail problem(HttpStatus status, String title, String message) {
        ProblemDetail detail = ProblemDetail.forStatusAndDetail(status, message);
        detail.setTitle(title);
        return detail;
    }
}
