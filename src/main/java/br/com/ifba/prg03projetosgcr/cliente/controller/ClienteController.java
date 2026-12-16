package br.com.ifba.prg03projetosgcr.cliente.controller;

import br.com.ifba.prg03projetosgcr.cliente.dto.ClienteRequestDTO;
import br.com.ifba.prg03projetosgcr.cliente.dto.ClienteResponseDTO;
import br.com.ifba.prg03projetosgcr.cliente.entity.Cliente;
import br.com.ifba.prg03projetosgcr.cliente.entity.Endereco;
import br.com.ifba.prg03projetosgcr.cliente.service.ClienteService;
import br.com.ifba.prg03projetosgcr.infrastructure.mapper.ObjectMapperUtil;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controller REST do módulo de clientes.
 * Recebe e devolve DTOs validados na borda HTTP: a entidade Cliente nunca é exposta diretamente
 * e seu saldoDevedor é protegido contra manipulação direta pelo payload.
 *
 * @author João Luis
 */
@Validated
@Slf4j
@RequiredArgsConstructor
@RestController
@RequestMapping(path = "/clientes")
public class ClienteController {

    private final ClienteService clienteService;
    private final ObjectMapperUtil objectMapperUtil;

    /**
     * @author João Luis
     * @apiNote Endpoint criado desde a versão 1.0.0
     *
     * Cadastra um novo cliente com ou sem endereço. O cliente nasce ativo e com saldoDevedor zerado.
     * @param dto dados do cliente a ser cadastrado
     * @return 201 Created com os dados do cliente salvo, incluindo id e saldoDevedor inicial.
     */
    @PostMapping(path = "/save",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ClienteResponseDTO> save(@Valid @RequestBody ClienteRequestDTO dto) {
        log.info("Requisição para salvar cliente recebida no controller: {}", dto.nome());

        Cliente cliente = objectMapperUtil.map(dto, Cliente.class);
        cliente.setAtivo(dto.ativo() != null ? dto.ativo() : true);
        cliente.setSaldoDevedor(BigDecimal.ZERO);

        Cliente salvo = clienteService.save(cliente);
        return ResponseEntity.status(HttpStatus.CREATED).body(ClienteResponseDTO.fromEntity(salvo));
    }

    /**
     * @author João Luis
     * @apiNote Endpoint criado desde a versão 1.0.0 e evoluído com paginação nativa Spring Data.
     *
     * Lista os clientes ativos de forma paginada com seus respectivos endereços.
     * @param pageable parâmetros de paginação e ordenação (page, size, sort)
     * @return 200 OK com a página de clientes ativos convertidos para ClienteResponseDTO.
     */
    @GetMapping(path = "/findall", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Page<ClienteResponseDTO>> findAll(Pageable pageable) {
        log.debug("Requisição para listar clientes paginados recebida no controller: {}", pageable);
        return ResponseEntity.status(HttpStatus.OK)
                .body(clienteService.findAll(pageable).map(ClienteResponseDTO::fromEntity));
    }

    /**
     * @author João Luis
     * @apiNote Endpoint criado desde a versão 1.0.0
     *
     * Atualiza os dados cadastrais e endereço de um cliente existente sem alterar seu saldoDevedor.
     * @param id identificador positivo do cliente vindo da URL
     * @param dto novos dados do cliente
     * @return 200 OK com o cliente atualizado, ou 404 Not Found se o id não existir.
     */
    @PutMapping(path = "/update/{id}",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ClienteResponseDTO> update(
            @PathVariable("id") @Positive(message = "O ID do cliente deve ser um número positivo.") Long id,
            @Valid @RequestBody ClienteRequestDTO dto) {
        log.info("Requisição para atualizar cliente ID: {}", id);

        Cliente existente = clienteService.findById(id);

        existente.setNome(dto.nome());
        existente.setTelefone(dto.telefone());
        if (dto.ativo() != null) {
            existente.setAtivo(dto.ativo());
        }

        if (dto.endereco() != null) {
            Endereco endereco = existente.getEndereco();
            if (endereco == null) {
                endereco = objectMapperUtil.map(dto.endereco(), Endereco.class);
                existente.setEndereco(endereco);
            } else {
                objectMapperUtil.map(dto.endereco(), endereco);
            }
        } else {
            existente.setEndereco(null);
        }

        Cliente atualizado = clienteService.update(existente);
        return ResponseEntity.status(HttpStatus.OK).body(ClienteResponseDTO.fromEntity(atualizado));
    }

    /**
     * @author João Luis
     * @apiNote Endpoint criado desde a versão 1.0.0
     *
     * Inativa logicamente um cliente (ativo = false).
     * @param id identificador positivo do cliente
     * @return 204 No Content, ou 404 Not Found se o id não existir.
     */
    @DeleteMapping(path = "/delete/{id}")
    public ResponseEntity<Void> delete(
            @PathVariable("id") @Positive(message = "O ID do cliente deve ser um número positivo.") Long id) {
        log.info("Requisição para inativar cliente ID: {} recebida no controller", id);
        clienteService.delete(id);
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }

    /**
     * @author João Luis
     * @apiNote Endpoint criado desde a versão 1.0.0
     *
     * Busca clientes ativos por nome (parcial e ignorando maiúsculas/minúsculas).
     * @param nome termo de busca
     * @return 200 OK com a lista de clientes encontrados.
     */
    @GetMapping(path = "/findbynome", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<ClienteResponseDTO>> findByNome(@RequestParam(name = "nome", required = false) String nome) {
        log.debug("Requisição para buscar clientes por nome: {} recebida no controller", nome);
        return ResponseEntity.status(HttpStatus.OK)
                .body(ClienteResponseDTO.fromEntities(clienteService.findByNome(nome)));
    }

    /**
     * @author João Luis
     * @apiNote Endpoint criado desde a versão 1.0.0
     *
     * Busca um cliente pelo seu ID.
     * @param id identificador positivo do cliente
     * @return 200 OK com os dados do cliente, ou 404 Not Found se não encontrado.
     */
    @GetMapping(path = "/findbyid/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ClienteResponseDTO> findById(
            @PathVariable("id") @Positive(message = "O ID do cliente deve ser um número positivo.") Long id) {
        log.debug("Requisição recebida para buscar cliente ID: {}", id);
        return ResponseEntity.status(HttpStatus.OK).body(ClienteResponseDTO.fromEntity(clienteService.findById(id)));
    }
}
