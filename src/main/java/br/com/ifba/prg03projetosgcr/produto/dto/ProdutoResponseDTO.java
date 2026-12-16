package br.com.ifba.prg03projetosgcr.produto.dto;

import br.com.ifba.prg03projetosgcr.produto.entity.Produto;
import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;

/**
 * DTO de saída para representação de produtos na API REST.
 * Inclui os dados resumidos da categoria associada para evitar LazyInitializationException.
 *
 * @author João Luis
 */
public record ProdutoResponseDTO(
        Long id,
        String nome,
        String descricao,
        BigDecimal precoUnidade,
        BigDecimal precoCusto,
        int quantidadeEstoque,
        boolean ativo,
        Long categoriaId,
        String categoriaNome
) {

    public static ProdutoResponseDTO fromEntity(Produto produto) {
        if (produto == null) {
            return null;
        }
        Long categoriaId = produto.getCategoria() != null ? produto.getCategoria().getId() : null;
        String categoriaNome = produto.getCategoria() != null ? produto.getCategoria().getNome() : null;

        return new ProdutoResponseDTO(
                produto.getId(),
                produto.getNome(),
                produto.getDescricao(),
                produto.getPrecoUnidade(),
                produto.getPrecoCusto(),
                produto.getQuantidadeEstoque(),
                produto.isAtivo(),
                categoriaId,
                categoriaNome
        );
    }

    public static List<ProdutoResponseDTO> fromEntities(Collection<Produto> produtos) {
        if (produtos == null || produtos.isEmpty()) {
            return List.of();
        }
        return produtos.stream()
                .map(ProdutoResponseDTO::fromEntity)
                .toList();
    }
}
