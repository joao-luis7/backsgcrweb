package br.com.ifba.prg03projetosgcr.venda.controller;

import br.com.ifba.prg03projetosgcr.venda.dto.VendaRequestDTO;
import br.com.ifba.prg03projetosgcr.venda.dto.VendaResponseDTO;
import br.com.ifba.prg03projetosgcr.venda.entity.Venda;
import br.com.ifba.prg03projetosgcr.venda.mapper.VendaMapper;
import br.com.ifba.prg03projetosgcr.venda.service.VendaService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controller REST do módulo de vendas.
 * Recebe e devolve DTOs validados na borda HTTP, delegando a montagem ao VendaMapper e os cálculos ao servidor.
 *
 * @author João Luis
 */
@Validated
@Slf4j
@RequiredArgsConstructor
@RestController
@RequestMapping(path = "/vendas")
public class VendaController {

    private final VendaService vendaService;
    private final VendaMapper vendaMapper;

    /**
     * @author João Luis
     * @apiNote Endpoint criado desde a versão 1.0.0
     *
     * Realiza uma nova venda recalculando preços unitários, subtotais e valor total no servidor.
     * Vendas à vista sem cliente são vinculadas automaticamente ao cliente "Não Identificado".
     * @param dto dados da venda e itens do carrinho
     * @return 201 Created com a venda registrada e seus itens.
     */
    @PostMapping(path = "/save",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<VendaResponseDTO> realizarVenda(@Valid @RequestBody VendaRequestDTO dto) {
        log.info("Requisição recebida para realizar nova venda");

        Venda venda = vendaMapper.toEntity(dto);
        Venda salva = vendaService.realizarVenda(venda);
        return ResponseEntity.status(HttpStatus.CREATED).body(vendaMapper.toResponseComItens(salva));
    }

    /**
     * @author João Luis
     * @apiNote Endpoint criado desde a versão 1.0.0 e evoluído com paginação nativa Spring Data.
     *
     * Lista as vendas cadastradas de forma paginada com os dados resumidos do cliente.
     * @param pageable parâmetros de paginação e ordenação (page, size, sort)
     * @return 200 OK com a página de vendas convertidas para VendaResponseDTO.
     */
    @GetMapping(path = "/findall", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Page<VendaResponseDTO>> findAll(Pageable pageable) {
        log.debug("Requisição recebida para buscar vendas paginadas: {}", pageable);
        return ResponseEntity.status(HttpStatus.OK)
                .body(vendaService.findAll(pageable).map(VendaResponseDTO::fromEntity));
    }

    /**
     * @author João Luis
     * @apiNote Endpoint criado desde a versão 1.0.0
     *
     * Busca uma venda detalhada pelo ID, incluindo todos os itens e produtos.
     * @param id identificador positivo da venda
     * @return 200 OK com a venda e seus itens, ou 404 Not Found se o id não existir.
     */
    @GetMapping(path = "/findbyid/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<VendaResponseDTO> findByIdComItens(
            @PathVariable("id") @Positive(message = "O ID da venda deve ser um número positivo.") Long id) {
        log.debug("Requisição recebida para buscar venda detalhada (com itens) ID: {}", id);
        return ResponseEntity.status(HttpStatus.OK)
                .body(vendaMapper.toResponseComItens(vendaService.findByIdComItens(id)));
    }

    /**
     * Lista o histórico de vendas de um cliente específico ordenado da mais recente para a mais antiga.
     * @param idCliente identificador positivo do cliente
     * @return 200 OK com as vendas vinculadas ao cliente.
     */
    @GetMapping(path = "/cliente/{idCliente}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<VendaResponseDTO>> findByClienteId(
            @PathVariable("idCliente") @Positive(message = "O ID do cliente deve ser um número positivo.") Long idCliente) {
        log.debug("Requisição recebida para buscar vendas do cliente ID: {}", idCliente);
        return ResponseEntity.status(HttpStatus.OK)
                .body(VendaResponseDTO.fromEntities(vendaService.findByClienteId(idCliente)));
    }

    /**
     * @author João Luis
     * @apiNote Endpoint criado desde a versão 1.0.0
     *
     * Cancela uma venda existente, devolvendo o estoque dos produtos e estornando o saldo devedor se FIADO.
     * @param id identificador positivo da venda
     * @return 204 No Content, 400 Bad Request se já cancelada, ou 404 Not Found se o id não existir.
     */
    @PatchMapping(path = "/cancelar/{id}")
    public ResponseEntity<Void> cancelarVenda(
            @PathVariable("id") @Positive(message = "O ID da venda deve ser um número positivo.") Long id) {
        log.info("Requisição recebida para cancelar a venda ID: {}", id);
        vendaService.cancelarVenda(id);
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }
}
