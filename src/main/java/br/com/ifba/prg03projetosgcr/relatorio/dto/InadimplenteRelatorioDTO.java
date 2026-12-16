package br.com.ifba.prg03projetosgcr.relatorio.dto;

/**
 * Projeção de cliente inadimplente com dívida FIADO vencida (DOM-02).
 *
 * @author João Luis
 */
public record InadimplenteRelatorioDTO(
        Long clienteId,
        String nomeCliente,
        String telefone,
        Double saldoDevedor,
        Double valorVencido,
        Integer diasEmAtraso
) {
}
