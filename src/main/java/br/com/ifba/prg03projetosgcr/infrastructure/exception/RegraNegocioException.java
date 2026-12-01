package br.com.ifba.prg03projetosgcr.infrastructure.exception;

import java.io.Serial;

/**
 * Exceção de domínio lançada quando uma regra ou política de negócio do SGCR é violada.
 * Mapeada globalmente para HTTP 400 Bad Request pelo GlobalExceptionHandler.
 *
 * @author João Luis
 */
public class RegraNegocioException extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    public RegraNegocioException(String mensagem) {
        super(mensagem);
    }

    public RegraNegocioException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
