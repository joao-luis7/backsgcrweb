package br.com.ifba.prg03projetosgcr.pagamento.dto;

import br.com.ifba.prg03projetosgcr.pagamento.entity.FormaPagamento;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/**
 * DTO de entrada para registro de pagamentos.
 * Utiliza Wrapper Double em valorTotal para capturar omissão/null via @NotNull e omite id/dataHora.
 *
 * @author João Luis
 */
public record PagamentoRequestDTO(
        @NotNull(message = "O pagamento deve estar vinculado a um cliente válido.")
        @Positive(message = "O ID do cliente deve ser um número positivo.")
        Long clienteId,

        @NotNull(message = "O valor do pagamento é obrigatório.")
        @Positive(message = "O valor do pagamento deve ser maior que zero.")
        Double valorTotal,

        @NotNull(message = "A forma de pagamento é obrigatória.")
        FormaPagamento formaPagamento
) {
}
