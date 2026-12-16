package br.com.ifba.prg03projetosgcr.lembrete.controller;

import br.com.ifba.prg03projetosgcr.lembrete.dto.ClienteElegivelLembreteDTO;
import br.com.ifba.prg03projetosgcr.lembrete.dto.LembreteRequestDTO;
import br.com.ifba.prg03projetosgcr.lembrete.dto.LembreteResponseDTO;
import br.com.ifba.prg03projetosgcr.lembrete.entity.Lembrete;
import br.com.ifba.prg03projetosgcr.lembrete.entity.enums.StatusLembrete;
import br.com.ifba.prg03projetosgcr.lembrete.service.LembreteService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@Slf4j
@RequiredArgsConstructor
@RestController
@RequestMapping(path = "/lembretes")
public class LembreteController {

    private final LembreteService lembreteService;

    @GetMapping(path = "/elegiveis", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Page<ClienteElegivelLembreteDTO>> listarElegiveis(Pageable pageable) {
        log.debug("Requisição recebida para listar clientes elegíveis para lembrete: {}", pageable);
        return ResponseEntity.ok(lembreteService.listarElegiveis(pageable));
    }

    @GetMapping(path = "/findall", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Page<LembreteResponseDTO>> findAll(
            @RequestParam(name = "status", required = false) StatusLembrete status,
            Pageable pageable) {
        log.debug("Requisição recebida para listar lembretes (status={}): {}", status, pageable);
        return ResponseEntity.ok(lembreteService.findAll(status, pageable).map(LembreteResponseDTO::fromEntity));
    }

    @GetMapping(path = "/findbyid/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<LembreteResponseDTO> findById(
            @PathVariable("id") @Positive(message = "O ID do lembrete deve ser um número positivo.") Long id) {
        log.debug("Requisição recebida para buscar lembrete por ID: {}", id);
        return ResponseEntity.ok(LembreteResponseDTO.fromEntity(lembreteService.findById(id)));
    }

    @PostMapping(path = "/disparar",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<LembreteResponseDTO> disparar(
            Authentication authentication,
            @Valid @RequestBody LembreteRequestDTO dto) {
        log.info("Requisição para disparar lembrete recebida de '{}'", authentication.getName());
        Lembrete salvo = lembreteService.dispararImediato(dto, authentication.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(LembreteResponseDTO.fromEntity(salvo));
    }

    @PostMapping(path = "/save",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<LembreteResponseDTO> save(
            Authentication authentication,
            @Valid @RequestBody LembreteRequestDTO dto) {
        log.info("Requisição para salvar lembrete pendente recebida de '{}'", authentication.getName());
        Lembrete salvo = lembreteService.salvarPendente(dto, authentication.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(LembreteResponseDTO.fromEntity(salvo));
    }

    @PatchMapping(path = "/disparar/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<LembreteResponseDTO> dispararPendente(
            @PathVariable("id") @Positive(message = "O ID do lembrete deve ser um número positivo.") Long id) {
        log.info("Requisição para disparar lembrete pendente ID: {}", id);
        return ResponseEntity.ok(LembreteResponseDTO.fromEntity(lembreteService.dispararPendente(id)));
    }

    @PatchMapping(path = "/cancelar/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<LembreteResponseDTO> cancelar(
            @PathVariable("id") @Positive(message = "O ID do lembrete deve ser um número positivo.") Long id) {
        log.info("Requisição para cancelar lembrete ID: {}", id);
        return ResponseEntity.ok(LembreteResponseDTO.fromEntity(lembreteService.cancelar(id)));
    }
}
