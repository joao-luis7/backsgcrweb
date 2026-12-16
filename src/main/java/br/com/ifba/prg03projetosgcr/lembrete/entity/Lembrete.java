package br.com.ifba.prg03projetosgcr.lembrete.entity;

import br.com.ifba.prg03projetosgcr.cliente.entity.Cliente;
import br.com.ifba.prg03projetosgcr.funcionario.entity.Funcionario;
import br.com.ifba.prg03projetosgcr.infrastructure.entity.PersistenceEntity;
import br.com.ifba.prg03projetosgcr.infrastructure.exception.RegraNegocioException;
import br.com.ifba.prg03projetosgcr.lembrete.entity.enums.CanalLembrete;
import br.com.ifba.prg03projetosgcr.lembrete.entity.enums.StatusLembrete;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "lembrete")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Lembrete extends PersistenceEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cliente_id", nullable = false)
    private Cliente cliente;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "funcionario_id", nullable = false)
    private Funcionario funcionario;

    @Column(name = "valor_cobrado", nullable = false, precision = 12, scale = 2)
    private BigDecimal valorCobrado;

    @Column(name = "dias_em_atraso_snapshot", nullable = false)
    private Integer diasEmAtrasoSnapshot;

    @Column(nullable = false, length = 500)
    private String mensagem;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CanalLembrete canal;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusLembrete status;

    @Column(name = "data_criacao", nullable = false)
    private LocalDateTime dataCriacao;

    @Column(name = "data_envio")
    private LocalDateTime dataEnvio;

    public void disparar(LocalDateTime momentoEnvio) {
        if (this.status != StatusLembrete.PENDENTE) {
            throw new RegraNegocioException(
                    "Apenas lembretes com status PENDENTE podem ser disparados. Status atual: " + this.status
            );
        }
        this.status = StatusLembrete.ENVIADO;
        this.dataEnvio = momentoEnvio != null ? momentoEnvio : LocalDateTime.now();
    }

    public void cancelar() {
        if (this.status != StatusLembrete.PENDENTE) {
            throw new RegraNegocioException(
                    "Apenas lembretes com status PENDENTE podem ser cancelados. Status atual: " + this.status
            );
        }
        this.status = StatusLembrete.CANCELADO;
    }

    public String gerarLinkWhatsApp() {
        if (this.canal != CanalLembrete.WHATSAPP
                || this.cliente == null
                || this.cliente.getTelefone() == null
                || this.cliente.getTelefone().isBlank()) {
            return null;
        }
        String telefoneDigitos = this.cliente.getTelefone().replaceAll("\\D", "");
        if (telefoneDigitos.isBlank()) {
            return null;
        }
        String textoCodificado = URLEncoder.encode(
                this.mensagem != null ? this.mensagem : "",
                StandardCharsets.UTF_8
        );
        return "https://wa.me/55" + telefoneDigitos + "?text=" + textoCodificado;
    }
}
