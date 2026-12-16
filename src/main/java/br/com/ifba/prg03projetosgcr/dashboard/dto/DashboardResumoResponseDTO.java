package br.com.ifba.prg03projetosgcr.dashboard.dto;

import br.com.ifba.prg03projetosgcr.produto.dto.ProdutoResponseDTO;
import br.com.ifba.prg03projetosgcr.produto.entity.Produto;
import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;

/**
 * DTO de saída consolidado com os indicadores gerenciais do painel inicial.
 *
 * @author João Luis
 */
public record DashboardResumoResponseDTO(
        BigDecimal faturamentoDoDia,
        Long totalVendasDoDia,
        Long totalClientesAtivos,
        List<ProdutoResponseDTO> produtosComEstoqueBaixo
) {

    public static DashboardResumoResponseDTO of(
            BigDecimal faturamentoDoDia,
            Long totalVendasDoDia,
            Long totalClientesAtivos,
            Collection<Produto> produtosEstoqueBaixo) {
        return new DashboardResumoResponseDTO(
                faturamentoDoDia,
                totalVendasDoDia,
                totalClientesAtivos,
                ProdutoResponseDTO.fromEntities(produtosEstoqueBaixo)
        );
    }
}
