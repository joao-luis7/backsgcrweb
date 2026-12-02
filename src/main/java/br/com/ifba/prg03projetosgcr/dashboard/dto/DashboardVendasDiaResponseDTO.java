package br.com.ifba.prg03projetosgcr.dashboard.dto;

/**
 * DTO de saída com a quantidade total de vendas válidas realizadas no dia atual.
 *
 * @author João Luis
 */
public record DashboardVendasDiaResponseDTO(
        Long totalVendasDoDia
) {
}
