package br.com.ifba.prg03projetosgcr.lembrete.dto;

import br.com.ifba.prg03projetosgcr.lembrete.entity.Lembrete;
import br.com.ifba.prg03projetosgcr.lembrete.entity.enums.CanalLembrete;
import br.com.ifba.prg03projetosgcr.lembrete.entity.enums.StatusLembrete;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record LembreteResponseDTO(
        Long id,
        Long clienteId,
        String nomeCliente,
        String telefoneCliente,
        Long funcionarioId,
        String nomeFuncionario,
        BigDecimal valorCobrado,
        Integer diasEmAtrasoSnapshot,
        String mensagem,
        CanalLembrete canal,
        StatusLembrete status,
        LocalDateTime dataCriacao,
        LocalDateTime dataEnvio,
        String linkWhatsApp
) {
    public static LembreteResponseDTO fromEntity(Lembrete lembrete) {
        return new LembreteResponseDTO(
                lembrete.getId(),
                lembrete.getCliente().getId(),
                lembrete.getCliente().getNome(),
                lembrete.getCliente().getTelefone(),
                lembrete.getFuncionario().getId(),
                lembrete.getFuncionario().getNome(),
                lembrete.getValorCobrado(),
                lembrete.getDiasEmAtrasoSnapshot(),
                lembrete.getMensagem(),
                lembrete.getCanal(),
                lembrete.getStatus(),
                lembrete.getDataCriacao(),
                lembrete.getDataEnvio(),
                lembrete.gerarLinkWhatsApp()
        );
    }
}
