package br.com.ifba.prg03projetosgcr.pagamento.dto;

import java.math.BigDecimal;

/**
 * DTO de saída contendo o faturamento consolidado de pagamentos recebidos nos últimos 30 dias.
 *
 * @author João Luis
 */
public record PagamentoFaturamentoResponseDTO(
        BigDecimal faturamentoUltimos30Dias
) {
}
