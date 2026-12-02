package br.com.ifba.prg03projetosgcr.pagamento.dto;

import br.com.ifba.prg03projetosgcr.pagamento.entity.FormaPagamento;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/**
 * DTO de entrada dedicado à atualização administrativa de recibos de pagamento.
 * Omite id, dataHora e clienteId, preservando o vínculo e o carimbo temporal originais do recibo.
 *
 * @author João Luis
 */
public record PagamentoUpdateRequestDTO(
        @NotNull(message = "O valor do pagamento é obrigatório.")
        @Positive(message = "O valor do pagamento deve ser maior que zero.")
        Double valorTotal,

        @NotNull(message = "A forma de pagamento é obrigatória.")
        FormaPagamento formaPagamento
) {
}
