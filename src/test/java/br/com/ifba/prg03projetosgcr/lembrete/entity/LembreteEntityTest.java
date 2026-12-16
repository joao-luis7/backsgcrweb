package br.com.ifba.prg03projetosgcr.lembrete.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.com.ifba.prg03projetosgcr.cliente.entity.Cliente;
import br.com.ifba.prg03projetosgcr.infrastructure.exception.RegraNegocioException;
import br.com.ifba.prg03projetosgcr.lembrete.entity.enums.CanalLembrete;
import br.com.ifba.prg03projetosgcr.lembrete.entity.enums.StatusLembrete;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class LembreteEntityTest {

    @Test
    void deveDispararLembretePendenteEPreencherDataEnvio() {
        Lembrete lembrete = new Lembrete();
        lembrete.setStatus(StatusLembrete.PENDENTE);
        LocalDateTime agora = LocalDateTime.of(2026, 12, 15, 18, 0);

        lembrete.disparar(agora);

        assertEquals(StatusLembrete.ENVIADO, lembrete.getStatus());
        assertEquals(agora, lembrete.getDataEnvio());
    }

    @Test
    void deveCancelarLembretePendente() {
        Lembrete lembrete = new Lembrete();
        lembrete.setStatus(StatusLembrete.PENDENTE);

        lembrete.cancelar();

        assertEquals(StatusLembrete.CANCELADO, lembrete.getStatus());
    }

    @Test
    void deveBloquearTransicoesEmEstadosTerminais() {
        Lembrete enviado = new Lembrete();
        enviado.setStatus(StatusLembrete.ENVIADO);
        assertThrows(RegraNegocioException.class, () -> enviado.disparar(LocalDateTime.now()));
        assertThrows(RegraNegocioException.class, enviado::cancelar);

        Lembrete cancelado = new Lembrete();
        cancelado.setStatus(StatusLembrete.CANCELADO);
        assertThrows(RegraNegocioException.class, () -> cancelado.disparar(LocalDateTime.now()));
        assertThrows(RegraNegocioException.class, cancelado::cancelar);
    }

    @Test
    void deveGerarLinkWhatsAppApenasParaCanalWhatsApp() {
        Cliente cliente = new Cliente();
        cliente.setTelefone("77999998888");

        Lembrete whats = new Lembrete();
        whats.setCliente(cliente);
        whats.setCanal(CanalLembrete.WHATSAPP);
        whats.setMensagem("Olá Maria, saldo em aberto.");

        String link = whats.gerarLinkWhatsApp();
        assertTrue(link.startsWith("https://wa.me/5577999998888?text="));

        whats.setCanal(CanalLembrete.TELEFONE);
        assertNull(whats.gerarLinkWhatsApp());
    }
}
