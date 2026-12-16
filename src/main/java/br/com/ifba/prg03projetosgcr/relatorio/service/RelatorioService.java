package br.com.ifba.prg03projetosgcr.relatorio.service;

import br.com.ifba.prg03projetosgcr.relatorio.dto.InadimplenteRelatorioDTO;
import br.com.ifba.prg03projetosgcr.relatorio.dto.ProdutoMaisVendidoDTO;
import br.com.ifba.prg03projetosgcr.relatorio.dto.RelatorioResumoResponseDTO;
import java.time.LocalDate;
import java.util.List;

/**
 * Contrato de serviço para geração de relatórios analíticos por período.
 *
 * @author João Luis
 */
public interface RelatorioService {

    RelatorioResumoResponseDTO gerarResumo(LocalDate dataInicio, LocalDate dataFim);

    List<ProdutoMaisVendidoDTO> listarProdutosMaisVendidos(LocalDate dataInicio, LocalDate dataFim, int limite);

    List<InadimplenteRelatorioDTO> listarInadimplentes(LocalDate dataInicio, LocalDate dataFim);
}
