package br.com.ifba.prg03projetosgcr.relatorio.dto;

import java.math.BigDecimal;

/**
 * Projeção de cliente inadimplente com dívida FIADO vencida (DOM-02).
 *
 * @author João Luis
 */
public record InadimplenteRelatorioDTO(
        Long clienteId,
        String nomeCliente,
        String telefone,
        BigDecimal saldoDevedor,
        BigDecimal valorVencido,
        Integer diasEmAtraso
) {
}
