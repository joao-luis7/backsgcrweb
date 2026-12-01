package br.com.ifba.prg03projetosgcr.infrastructure.exception;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.LocalDateTime;

/**
 * Payload padronizado retornado pela API em respostas de erro HTTP.
 * O campo stackTrace só é serializado caso esteja explicitamente habilitado em ambiente de depuração.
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
        String stackTrace
) {

    public ErrorResponse(
            LocalDateTime timestamp,
            int status,
            String error,
            String message,
            String path) {
        this(timestamp, status, error, message, path, null);
    }
}
