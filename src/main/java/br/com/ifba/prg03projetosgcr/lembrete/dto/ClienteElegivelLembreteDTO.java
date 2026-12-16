package br.com.ifba.prg03projetosgcr.lembrete.dto;

import java.time.LocalDateTime;

public record ClienteElegivelLembreteDTO(
        Long clienteId,
        String nomeCliente,
        String telefone,
        Double saldoDevedor,
        boolean inadimplente,
        int diasEmAtraso,
        LocalDateTime ultimoLembreteEm
) {
}
