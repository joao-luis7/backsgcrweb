package br.com.ifba.prg03projetosgcr.venda.mapper;

import br.com.ifba.prg03projetosgcr.cliente.entity.Cliente;
import br.com.ifba.prg03projetosgcr.cliente.service.ClienteService;
import br.com.ifba.prg03projetosgcr.produto.entity.Produto;
import br.com.ifba.prg03projetosgcr.produto.service.ProdutoService;
import br.com.ifba.prg03projetosgcr.venda.dto.ItemVendaRequestDTO;
import br.com.ifba.prg03projetosgcr.venda.dto.VendaRequestDTO;
import br.com.ifba.prg03projetosgcr.venda.dto.VendaResponseDTO;
import br.com.ifba.prg03projetosgcr.venda.entity.ItemVenda;
import br.com.ifba.prg03projetosgcr.venda.entity.Venda;
import java.util.Collection;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Componente de mapeamento explícito do agregado Venda <-> DTOs.
 * Utiliza conversão explícita em vez de reflexão genérica para preservar o vínculo
 * bidirecional Venda <-> ItemVenda, evitar LazyInitializationException e garantir a
 * invariante SEC-03 (preços, subtotais e valorTotal calculados exclusivamente no Service).
 *
 * @author João Luis
 */
@Component
@RequiredArgsConstructor
public class VendaMapper {

    private final ClienteService clienteService;
    private final ProdutoService produtoService;

    public Venda toEntity(VendaRequestDTO dto) {
        Venda venda = new Venda();
        venda.setFormaPagamento(dto.formaPagamento());

        if (dto.clienteId() != null) {
            Cliente cliente = clienteService.findById(dto.clienteId());
            venda.setCliente(cliente);
        }

        for (ItemVendaRequestDTO itemDto : dto.itens()) {
            Produto produto = produtoService.findById(itemDto.produtoId());
            ItemVenda item = new ItemVenda();
            item.setProduto(produto);
            item.setQuantidade(itemDto.quantidade());
            item.setVenda(venda);
            venda.getItens().add(item);
        }

        return venda;
    }

    public VendaResponseDTO toResponseComItens(Venda venda) {
        return VendaResponseDTO.fromEntityComItens(venda);
    }

    public List<VendaResponseDTO> toResponseList(Collection<Venda> vendas) {
        return VendaResponseDTO.fromEntities(vendas);
    }
}
