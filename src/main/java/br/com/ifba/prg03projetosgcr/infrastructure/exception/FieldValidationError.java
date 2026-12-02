package br.com.ifba.prg03projetosgcr.infrastructure.exception;

/**
 * Representa um erro individual de validação associado a um atributo específico
 * de um RequestDTO (@Valid) ou parâmetro de rota/consulta (@Validated).
 *
 * @param field   nome ou caminho do campo inválido (ex.: "nome", "endereco.bairro", "itens[0].quantidade")
 * @param message motivo detalhado pelo qual a constraint de validação falhou
 * @author João Luis
 */
public record FieldValidationError(
        String field,
        String message
) {
}
