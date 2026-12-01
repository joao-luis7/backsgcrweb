package br.com.ifba.prg03projetosgcr.infrastructure.exception;

import java.io.Serial;

/**
 * Exceção lançada em falhas de autenticação (credenciais inválidas ou conta inativa).
 * Mapeada globalmente para HTTP 401 Unauthorized pelo GlobalExceptionHandler.
 *
 * @author João Luis
 */
public class AutenticacaoException extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    public AutenticacaoException(String mensagem) {
        super(mensagem);
    }

    public AutenticacaoException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
