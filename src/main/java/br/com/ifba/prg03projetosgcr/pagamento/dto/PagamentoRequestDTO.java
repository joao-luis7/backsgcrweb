package br.com.ifba.prg03projetosgcr.pagamento.dto;

import br.com.ifba.prg03projetosgcr.pagamento.entity.FormaPagamento;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;

/**
 * DTO de entrada para registro de pagamentos.
 * Utiliza BigDecimal em valorTotal para precisão monetária e captura omissão/null via @NotNull, omitindo id/dataHora.
 *
 * @author João Luis
 */
public record PagamentoRequestDTO(
        @NotNull(message = "O pagamento deve estar vinculado a um cliente válido.")
        @Positive(message = "O ID do cliente deve ser um número positivo.")
        Long clienteId,

        @NotNull(message = "O valor do pagamento é obrigatório.")
        @DecimalMin(value = "0.01", message = "O valor do pagamento deve ser maior que zero.")
        @Digits(integer = 10, fraction = 2, message = "O valor do pagamento deve ter no máximo 10 dígitos inteiros e 2 casas decimais.")
        BigDecimal valorTotal,

        @NotNull(message = "A forma de pagamento é obrigatória.")
        FormaPagamento formaPagamento
) {
}
