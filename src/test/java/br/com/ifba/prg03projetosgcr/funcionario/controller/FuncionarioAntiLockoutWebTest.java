package br.com.ifba.prg03projetosgcr.funcionario.controller;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.ifba.prg03projetosgcr.funcionario.entity.Funcionario;
import br.com.ifba.prg03projetosgcr.funcionario.entity.enums.PerfilAcesso;
import br.com.ifba.prg03projetosgcr.funcionario.repository.FuncionarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
@Transactional
class FuncionarioAntiLockoutWebTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private FuncionarioRepository funcionarioRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    @Test
    void deveBloquearAutoInativacaoEAutoRebaixamentoCom400ErrorResponse() throws Exception {
        Funcionario admin = salvarFuncionario("Admin Teste", "admin_lockout_test", PerfilAcesso.ADMIN);

        mockMvc.perform(delete("/funcionarios/delete/" + admin.getId())
                        .with(user(admin.getUsername()).roles("ADMIN")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Não é permitido inativar o próprio usuário autenticado."))
                .andExpect(jsonPath("$.path").value("/funcionarios/delete/" + admin.getId()));

        mockMvc.perform(put("/funcionarios/update/" + admin.getId())
                        .with(user(admin.getUsername()).roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Admin Teste\",\"username\":\"admin_lockout_test\",\"perfil\":\"CAIXA\",\"ativo\":true}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Não é permitido alterar o próprio perfil de acesso."));

        mockMvc.perform(put("/funcionarios/update/" + admin.getId())
                        .with(user(admin.getUsername()).roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Admin Teste\",\"username\":\"admin_lockout_test\",\"perfil\":\"ADMIN\",\"ativo\":false}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Não é permitido inativar o próprio usuário autenticado."));
    }

    @Test
    void devePermitirInativarOutroFuncionarioERetornar404ParaIdInexistente() throws Exception {
        Funcionario admin = salvarFuncionario("Admin Operador", "admin_op_test", PerfilAcesso.ADMIN);
        Funcionario caixa = salvarFuncionario("Caixa Alvo", "caixa_alvo_test", PerfilAcesso.CAIXA);

        mockMvc.perform(delete("/funcionarios/delete/" + caixa.getId())
                        .with(user(admin.getUsername()).roles("ADMIN")))
                .andExpect(status().isNoContent());

        mockMvc.perform(delete("/funcionarios/delete/999999999")
                        .with(user(admin.getUsername()).roles("ADMIN")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    private Funcionario salvarFuncionario(String nome, String username, PerfilAcesso perfil) {
        Funcionario f = new Funcionario();
        f.setNome(nome);
        f.setUsername(username);
        f.setSenha(passwordEncoder.encode("senha123"));
        f.setPerfil(perfil);
        f.setAtivo(true);
        return funcionarioRepository.saveAndFlush(f);
    }
}
