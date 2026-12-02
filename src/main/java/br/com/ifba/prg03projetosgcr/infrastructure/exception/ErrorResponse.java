package br.com.ifba.prg03projetosgcr.infrastructure.exception;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Payload padronizado retornado pela API em respostas de erro HTTP.
 * Os campos fieldErrors (exclusivo para erros de validação de entrada 400) e stackTrace
 * (exclusivo quando habilitado em ambiente de depuração) são omitidos quando nulos.
 *
 * @author João Luis
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErrorResponse(
        LocalDateTime timestamp,
        int status,
        String error,
        String message,
        String path,
        List<FieldValidationError> fieldErrors,
        String stackTrace
) {

    public ErrorResponse(
            LocalDateTime timestamp,
            int status,
            String error,
            String message,
            String path) {
        this(timestamp, status, error, message, path, null, null);
    }

    public ErrorResponse(
            LocalDateTime timestamp,
            int status,
            String error,
            String message,
            String path,
            String stackTrace) {
        this(timestamp, status, error, message, path, null, stackTrace);
    }
}
