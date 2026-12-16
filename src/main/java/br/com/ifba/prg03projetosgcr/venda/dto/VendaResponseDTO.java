package br.com.ifba.prg03projetosgcr.venda.dto;

import br.com.ifba.prg03projetosgcr.pagamento.entity.FormaPagamento;
import br.com.ifba.prg03projetosgcr.venda.entity.Venda;
import br.com.ifba.prg03projetosgcr.venda.entity.enums.StatusVenda;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

/**
 * DTO de saída para representação de vendas na API REST.
 *
 * @author João Luis
 */
public record VendaResponseDTO(
        Long id,
        LocalDateTime dataHora,
        BigDecimal valorTotal,
        Long clienteId,
        String clienteNome,
        StatusVenda statusVenda,
        FormaPagamento formaPagamento,
        List<ItemVendaResponseDTO> itens
) {

    /**
     * Converte uma entidade Venda em VendaResponseDTO sem inicializar a coleção LAZY de itens.
     *
     * @param venda entidade persistida
     * @return DTO resumido da venda com lista de itens vazia, ou null se venda for null
     */
    public static VendaResponseDTO fromEntity(Venda venda) {
        if (venda == null) {
            return null;
        }
        return buildDto(venda, List.of());
    }

    /**
     * Converte uma entidade Venda (com itens já carregados) em VendaResponseDTO completo.
     *
     * @param venda entidade persistida com itens carregados
     * @return DTO completo da venda incluindo seus itens, ou null se venda for null
     */
    public static VendaResponseDTO fromEntityComItens(Venda venda) {
        if (venda == null) {
            return null;
        }
        return buildDto(venda, ItemVendaResponseDTO.fromEntities(venda.getItens()));
    }

    public static List<VendaResponseDTO> fromEntities(Collection<Venda> vendas) {
        if (vendas == null || vendas.isEmpty()) {
            return List.of();
        }
        return vendas.stream()
                .map(VendaResponseDTO::fromEntity)
                .toList();
    }

    private static VendaResponseDTO buildDto(Venda venda, List<ItemVendaResponseDTO> itens) {
        Long clienteId = venda.getCliente() != null ? venda.getCliente().getId() : null;
        String clienteNome = venda.getCliente() != null ? venda.getCliente().getNome() : null;

        return new VendaResponseDTO(
                venda.getId(),
                venda.getDataHora(),
                venda.getValorTotal(),
                clienteId,
                clienteNome,
                venda.getStatusVenda(),
                venda.getFormaPagamento(),
                itens
        );
    }
}
