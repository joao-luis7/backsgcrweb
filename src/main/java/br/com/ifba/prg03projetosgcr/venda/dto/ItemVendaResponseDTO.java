package br.com.ifba.prg03projetosgcr.venda.dto;

import br.com.ifba.prg03projetosgcr.venda.entity.ItemVenda;
import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;

/**
 * DTO de saída para representação de um item de venda.
 *
 * @author João Luis
 */
public record ItemVendaResponseDTO(
        Long id,
        Long produtoId,
        String produtoNome,
        int quantidade,
        BigDecimal precoUnitario,
        BigDecimal subtotal
) {

    /**
     * Converte uma entidade ItemVenda em ItemVendaResponseDTO.
     *
     * @param item entidade persistida
     * @return DTO com os dados do item e do produto associado, ou null se item for null
     */
    public static ItemVendaResponseDTO fromEntity(ItemVenda item) {
        if (item == null) {
            return null;
        }
        Long produtoId = item.getProduto() != null ? item.getProduto().getId() : null;
        String produtoNome = item.getProduto() != null ? item.getProduto().getNome() : null;

        return new ItemVendaResponseDTO(
                item.getId(),
                produtoId,
                produtoNome,
                item.getQuantidade(),
                item.getPrecoUnitario(),
                item.getSubtotal()
        );
    }

    public static List<ItemVendaResponseDTO> fromEntities(Collection<ItemVenda> itens) {
        if (itens == null || itens.isEmpty()) {
            return List.of();
        }
        return itens.stream()
                .map(ItemVendaResponseDTO::fromEntity)
                .toList();
    }
}
