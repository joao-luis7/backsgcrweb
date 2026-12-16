package br.com.ifba.prg03projetosgcr.cliente.dto;

import br.com.ifba.prg03projetosgcr.cliente.entity.Cliente;
import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;

/**
 * Dados de saída de um cliente, incluindo id, saldoDevedor e endereço.
 *
 * @author João Luis
 */
public record ClienteResponseDTO(
        Long id,
        String nome,
        String telefone,
        boolean ativo,
        BigDecimal saldoDevedor,
        EnderecoResponseDTO endereco
) {
    public static ClienteResponseDTO fromEntity(Cliente cliente) {
        if (cliente == null) {
            return null;
        }
        return new ClienteResponseDTO(
                cliente.getId(),
                cliente.getNome(),
                cliente.getTelefone(),
                cliente.isAtivo(),
                cliente.getSaldoDevedor(),
                EnderecoResponseDTO.fromEntity(cliente.getEndereco())
        );
    }

    public static List<ClienteResponseDTO> fromEntities(Collection<Cliente> clientes) {
        if (clientes == null || clientes.isEmpty()) {
            return List.of();
        }
        return clientes.stream()
                .map(ClienteResponseDTO::fromEntity)
                .toList();
    }
}
