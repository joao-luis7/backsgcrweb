package br.com.ifba.prg03projetosgcr.relatorio.dto;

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
        Double totalVendido,
        Long quantidadeVendas,
        Double ticketMedio,
        Double totalRecebidoFiado,
        Double lucroEstimado,
        List<FaturamentoFormaPagamentoDTO> faturamentoPorFormaPagamento
) {
}
