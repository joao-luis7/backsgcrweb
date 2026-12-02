package br.com.ifba.prg03projetosgcr.pagamento.dto;

/**
 * DTO de saída contendo o faturamento consolidado de pagamentos recebidos nos últimos 30 dias.
 *
 * @author João Luis
 */
public record PagamentoFaturamentoResponseDTO(
        double faturamentoUltimos30Dias
) {
}
