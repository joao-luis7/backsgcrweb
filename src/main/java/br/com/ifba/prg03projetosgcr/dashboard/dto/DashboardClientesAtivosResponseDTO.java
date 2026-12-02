package br.com.ifba.prg03projetosgcr.dashboard.dto;

/**
 * DTO de saída com o total de clientes ativos identificados (excluindo "Não Identificado" — DOM-04).
 *
 * @author João Luis
 */
public record DashboardClientesAtivosResponseDTO(
        Long totalClientesAtivos
) {
}
