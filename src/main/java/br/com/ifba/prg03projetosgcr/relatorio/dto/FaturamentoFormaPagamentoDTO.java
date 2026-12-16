package br.com.ifba.prg03projetosgcr.relatorio.dto;

import br.com.ifba.prg03projetosgcr.pagamento.entity.FormaPagamento;
import java.math.BigDecimal;

/**
 * Projeção de faturamento agrupado por forma de pagamento em um período.
 *
 * @author João Luis
 */
public record FaturamentoFormaPagamentoDTO(
        FormaPagamento formaPagamento,
        Long quantidadeVendas,
        BigDecimal valorTotal
) {
}
