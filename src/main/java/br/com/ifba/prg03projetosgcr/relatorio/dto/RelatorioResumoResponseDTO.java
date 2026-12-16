package br.com.ifba.prg03projetosgcr.relatorio.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * DTO consolidado do relatório financeiro por período.
 *
 * @author João Luis
 */
public record RelatorioResumoResponseDTO(
        LocalDate dataInicio,
        LocalDate dataFim,
        BigDecimal totalVendido,
        Long quantidadeVendas,
        BigDecimal ticketMedio,
        BigDecimal totalRecebidoFiado,
        BigDecimal lucroEstimado,
        List<FaturamentoFormaPagamentoDTO> faturamentoPorFormaPagamento
) {
}
