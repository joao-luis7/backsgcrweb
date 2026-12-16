package br.com.ifba.prg03projetosgcr.lembrete.controller;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
class LembreteControllerWebTest {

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
    void deveRetornar401SemAutenticacao() throws Exception {
        mockMvc.perform(get("/lembretes/elegiveis"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/lembretes/findall"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/lembretes/findbyid/1"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/lembretes/disparar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"clienteId\":1,\"canal\":\"WHATSAPP\",\"mensagem\":\"Teste\"}"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/lembretes/save")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"clienteId\":1,\"canal\":\"WHATSAPP\",\"mensagem\":\"Teste\"}"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(patch("/lembretes/disparar/1"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(patch("/lembretes/cancelar/1"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void devePermitirRoleCaixaEmLeituras() throws Exception {
        mockMvc.perform(get("/lembretes/elegiveis").with(user("caixa").roles("CAIXA")))
                .andExpect(status().isOk());

        mockMvc.perform(get("/lembretes/findall").with(user("caixa").roles("CAIXA")))
                .andExpect(status().isOk());
    }

    @Test
    void devePermitirRoleAdminEmLeiturasComStatus() throws Exception {
        mockMvc.perform(get("/lembretes/elegiveis").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk());

        mockMvc.perform(get("/lembretes/findall").with(user("admin").roles("ADMIN")).param("status", "ENVIADO"))
                .andExpect(status().isOk());
    }

    @Test
    void deveBloquearRoleNaoAutorizadaCom403() throws Exception {
        mockMvc.perform(get("/lembretes/elegiveis").with(user("outro").roles("OUTRO")))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/lembretes/findall").with(user("outro").roles("OUTRO")))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/lembretes/findbyid/1").with(user("outro").roles("OUTRO")))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/lembretes/disparar")
                        .with(user("outro").roles("OUTRO"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"clienteId\":1,\"canal\":\"WHATSAPP\",\"mensagem\":\"Teste\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/lembretes/save")
                        .with(user("outro").roles("OUTRO"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"clienteId\":1,\"canal\":\"WHATSAPP\",\"mensagem\":\"Teste\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/lembretes/disparar/1").with(user("outro").roles("OUTRO")))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/lembretes/cancelar/1").with(user("outro").roles("OUTRO")))
                .andExpect(status().isForbidden());
    }

    @Test
    void deveRetornar400ParaIdInvalidoOuPayloadInvalido() throws Exception {
        mockMvc.perform(get("/lembretes/findbyid/0").with(user("admin").roles("ADMIN")))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/lembretes/findbyid/-1").with(user("admin").roles("ADMIN")))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/lembretes/disparar")
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(patch("/lembretes/disparar/0")
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isBadRequest());

        mockMvc.perform(patch("/lembretes/cancelar/-1")
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deveRetornar404ParaIdInexistente() throws Exception {
        mockMvc.perform(get("/lembretes/findbyid/999999").with(user("admin").roles("ADMIN")))
                .andExpect(status().isNotFound());
    }
}
