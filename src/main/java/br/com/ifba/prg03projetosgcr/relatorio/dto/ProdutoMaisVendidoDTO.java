package br.com.ifba.prg03projetosgcr.relatorio.dto;

import java.math.BigDecimal;

/**
 * Projeção de ranking de produtos mais vendidos em um período.
 *
 * @author João Luis
 */
public record ProdutoMaisVendidoDTO(
        Long produtoId,
        String nomeProduto,
        Long quantidadeVendida,
        BigDecimal totalFaturado
) {
}
