package br.com.ifba.prg03projetosgcr.pagamento.dto;

import br.com.ifba.prg03projetosgcr.pagamento.entity.FormaPagamento;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

/**
 * DTO de entrada dedicado à atualização administrativa de recibos de pagamento.
 * Omite id, dataHora e clienteId, preservando o vínculo e o carimbo temporal originais do recibo.
 *
 * @author João Luis
 */
public record PagamentoUpdateRequestDTO(
        @NotNull(message = "O valor do pagamento é obrigatório.")
        @DecimalMin(value = "0.01", message = "O valor do pagamento deve ser maior que zero.")
        @Digits(integer = 10, fraction = 2, message = "O valor do pagamento deve ter no máximo 10 dígitos inteiros e 2 casas decimais.")
        BigDecimal valorTotal,

        @NotNull(message = "A forma de pagamento é obrigatória.")
        FormaPagamento formaPagamento
) {
}
