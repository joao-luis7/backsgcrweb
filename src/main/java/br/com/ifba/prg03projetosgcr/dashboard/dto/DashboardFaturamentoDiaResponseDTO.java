package br.com.ifba.prg03projetosgcr.dashboard.dto;

/**
 * DTO de saída com o faturamento total das vendas válidas realizadas no dia atual.
 *
 * @author João Luis
 */
public record DashboardFaturamentoDiaResponseDTO(
        Double faturamentoDoDia
) {
}
