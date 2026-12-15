package br.com.ifba.prg03projetosgcr.config;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
class SecurityRbacWebTest {

    @Autowired
    private WebApplicationContext context;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    @Test
    void deveRetornar401EmErrorResponseQuandoSemAutenticacao() throws Exception {
        mockMvc.perform(get("/dashboard/resumo"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("Unauthorized"))
                .andExpect(jsonPath("$.path").value("/dashboard/resumo"));
    }

    @Test
    void deveBloquearCaixaCom403NasRotasExclusivasDeAdmin() throws Exception {
        mockMvc.perform(get("/funcionarios/findall").with(user("caixa").roles("CAIXA")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.error").value("Forbidden"))
                .andExpect(jsonPath("$.message").value("Acesso negado. Permissão insuficiente para executar esta operação."));

        mockMvc.perform(post("/produtos/save")
                        .with(user("caixa").roles("CAIXA"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/categorias/save")
                        .with(user("caixa").roles("CAIXA"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/vendas/cancelar/1").with(user("caixa").roles("CAIXA")))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/pagamentos/delete/1").with(user("caixa").roles("CAIXA")))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/pagamentos/update/1")
                        .with(user("caixa").roles("CAIXA"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void devePermitirCaixaNasRotasOperacionaisDeLeituraEClientes() throws Exception {
        mockMvc.perform(get("/dashboard/resumo").with(user("caixa").roles("CAIXA")))
                .andExpect(status().isOk());

        mockMvc.perform(get("/produtos/ativos").with(user("caixa").roles("CAIXA")))
                .andExpect(status().isOk());

        mockMvc.perform(get("/clientes/findall").with(user("caixa").roles("CAIXA")))
                .andExpect(status().isOk());
    }

    @Test
    void devePermitirAdminEmFuncionariosFindAll() throws Exception {
        mockMvc.perform(get("/funcionarios/findall").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk());
    }

    @Test
    void deveValidarAlterarSenhaComMinimum8CaracteresEPermitirCaixaEAdmin() throws Exception {
        mockMvc.perform(patch("/funcionarios/alterar-senha")
                        .with(user("caixa").roles("CAIXA"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"senhaAtual\":\"1234\",\"novaSenha\":\"curta\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("novaSenha"));

        mockMvc.perform(patch("/funcionarios/alterar-senha")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"senhaAtual\":\"1234\",\"novaSenha\":\"novaSenha123\"}"))
                .andExpect(status().isUnauthorized());
    }
}
