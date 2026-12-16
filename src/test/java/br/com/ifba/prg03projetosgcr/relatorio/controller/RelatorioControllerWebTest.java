package br.com.ifba.prg03projetosgcr.relatorio.controller;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
class RelatorioControllerWebTest {

    @Autowired
    private WebApplicationContext context;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    @Test
    void deveRetornar401SemAutenticacaoNasTresRotas() throws Exception {
        mockMvc.perform(get("/relatorios/resumo")
                        .param("dataInicio", "2026-12-01")
                        .param("dataFim", "2026-12-15"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        mockMvc.perform(get("/relatorios/produtos-mais-vendidos")
                        .param("dataInicio", "2026-12-01")
                        .param("dataFim", "2026-12-15"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/relatorios/inadimplencia")
                        .param("dataInicio", "2026-12-01")
                        .param("dataFim", "2026-12-15"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void deveBloquearCaixaCom403NasTresRotas() throws Exception {
        mockMvc.perform(get("/relatorios/resumo")
                        .with(user("caixa").roles("CAIXA"))
                        .param("dataInicio", "2026-12-01")
                        .param("dataFim", "2026-12-15"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        mockMvc.perform(get("/relatorios/produtos-mais-vendidos")
                        .with(user("caixa").roles("CAIXA"))
                        .param("dataInicio", "2026-12-01")
                        .param("dataFim", "2026-12-15"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/relatorios/inadimplencia")
                        .with(user("caixa").roles("CAIXA"))
                        .param("dataInicio", "2026-12-01")
                        .param("dataFim", "2026-12-15"))
                .andExpect(status().isForbidden());
    }

    @Test
    void devePermitirAdminEmPeriodoVazioRetornandoZerosEListasVazias() throws Exception {
        mockMvc.perform(get("/relatorios/resumo")
                        .with(user("admin").roles("ADMIN"))
                        .param("dataInicio", "1999-01-01")
                        .param("dataFim", "1999-01-31"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dataInicio").value("1999-01-01"))
                .andExpect(jsonPath("$.dataFim").value("1999-01-31"))
                .andExpect(jsonPath("$.totalVendido").value(0.0))
                .andExpect(jsonPath("$.quantidadeVendas").value(0))
                .andExpect(jsonPath("$.ticketMedio").value(0.0))
                .andExpect(jsonPath("$.totalRecebidoFiado").value(0.0))
                .andExpect(jsonPath("$.lucroEstimado").value(0.0))
                .andExpect(jsonPath("$.faturamentoPorFormaPagamento").isArray())
                .andExpect(jsonPath("$.faturamentoPorFormaPagamento").isEmpty());

        mockMvc.perform(get("/relatorios/produtos-mais-vendidos")
                        .with(user("admin").roles("ADMIN"))
                        .param("dataInicio", "1999-01-01")
                        .param("dataFim", "1999-01-31"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$").isEmpty());

        mockMvc.perform(get("/relatorios/inadimplencia")
                        .with(user("admin").roles("ADMIN"))
                        .param("dataInicio", "1999-01-01")
                        .param("dataFim", "1999-01-31"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    void deveRetornar400QuandoParametrosOuPeriodoForemInvalidos() throws Exception {
        mockMvc.perform(get("/relatorios/resumo")
                        .with(user("admin").roles("ADMIN"))
                        .param("dataInicio", "2026-12-20")
                        .param("dataFim", "2026-12-10"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("A data inicial não pode ser posterior à data final."));

        mockMvc.perform(get("/relatorios/resumo")
                        .with(user("admin").roles("ADMIN"))
                        .param("dataInicio", "2026-12-01"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        mockMvc.perform(get("/relatorios/resumo")
                        .with(user("admin").roles("ADMIN"))
                        .param("dataInicio", "data-invalida")
                        .param("dataFim", "2026-12-15"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        mockMvc.perform(get("/relatorios/produtos-mais-vendidos")
                        .with(user("admin").roles("ADMIN"))
                        .param("dataInicio", "2026-12-01")
                        .param("dataFim", "2026-12-15")
                        .param("limite", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("O limite deve estar entre 1 e 50."));

        mockMvc.perform(get("/relatorios/produtos-mais-vendidos")
                        .with(user("admin").roles("ADMIN"))
                        .param("dataInicio", "2026-12-01")
                        .param("dataFim", "2026-12-15")
                        .param("limite", "51"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }
}
