package br.com.ifba.prg03projetosgcr.lembrete.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ClienteElegivelLembreteDTO(
        Long clienteId,
        String nomeCliente,
        String telefone,
        BigDecimal saldoDevedor,
        boolean inadimplente,
        int diasEmAtraso,
        LocalDateTime ultimoLembreteEm
) {
}
