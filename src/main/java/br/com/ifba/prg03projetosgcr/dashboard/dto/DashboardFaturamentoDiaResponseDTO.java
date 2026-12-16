package br.com.ifba.prg03projetosgcr.dashboard.dto;

import java.math.BigDecimal;

/**
 * DTO de saída com o faturamento total das vendas válidas realizadas no dia atual.
 *
 * @author João Luis
 */
public record DashboardFaturamentoDiaResponseDTO(
        BigDecimal faturamentoDoDia
) {
}
