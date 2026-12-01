package br.com.ifba.prg03projetosgcr.infrastructure.exception;

import java.io.Serial;

/**
 * Exceção lançada quando um recurso solicitado por identificador não é encontrado na base de dados.
 * Mapeada globalmente para HTTP 404 Not Found pelo GlobalExceptionHandler.
 *
 * @author João Luis
 */
public class RecursoNaoEncontradoException extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    public RecursoNaoEncontradoException(String mensagem) {
        super(mensagem);
    }

    public RecursoNaoEncontradoException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
