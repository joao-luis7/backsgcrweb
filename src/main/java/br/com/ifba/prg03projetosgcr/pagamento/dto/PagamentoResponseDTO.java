package br.com.ifba.prg03projetosgcr.pagamento.dto;

import br.com.ifba.prg03projetosgcr.pagamento.entity.FormaPagamento;
import br.com.ifba.prg03projetosgcr.pagamento.entity.Pagamento;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

/**
 * DTO de saída para representação de recibos de pagamento na API REST.
 * Inclui dados do cliente e saldo devedor atualizado sem risco de LazyInitializationException.
 *
 * @author João Luis
 */
public record PagamentoResponseDTO(
        Long id,
        LocalDateTime dataHora,
        BigDecimal valorTotal,
        FormaPagamento formaPagamento,
        Long clienteId,
        String clienteNome,
        BigDecimal clienteSaldoDevedorAtual
) {

    /**
     * Converte uma entidade Pagamento em PagamentoResponseDTO.
     *
     * @param pagamento entidade persistida
     * @return DTO com os dados do recibo e do cliente associado, ou null se pagamento for null
     */
    public static PagamentoResponseDTO fromEntity(Pagamento pagamento) {
        if (pagamento == null) {
            return null;
        }
        Long clienteId = pagamento.getCliente() != null ? pagamento.getCliente().getId() : null;
        String clienteNome = pagamento.getCliente() != null ? pagamento.getCliente().getNome() : null;
        BigDecimal saldoAtual = pagamento.getCliente() != null && pagamento.getCliente().getSaldoDevedor() != null
                ? pagamento.getCliente().getSaldoDevedor()
                : BigDecimal.ZERO;

        return new PagamentoResponseDTO(
                pagamento.getId(),
                pagamento.getDataHora(),
                pagamento.getValorTotal(),
                pagamento.getFormaPagamento(),
                clienteId,
                clienteNome,
                saldoAtual
        );
    }

    public static List<PagamentoResponseDTO> fromEntities(Collection<Pagamento> pagamentos) {
        if (pagamentos == null || pagamentos.isEmpty()) {
            return List.of();
        }
        return pagamentos.stream()
                .map(PagamentoResponseDTO::fromEntity)
                .toList();
    }
}
