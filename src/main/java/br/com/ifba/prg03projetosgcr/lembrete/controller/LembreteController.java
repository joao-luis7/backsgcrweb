package br.com.ifba.prg03projetosgcr.lembrete.controller;

import br.com.ifba.prg03projetosgcr.lembrete.dto.ClienteElegivelLembreteDTO;
import br.com.ifba.prg03projetosgcr.lembrete.dto.LembreteResponseDTO;
import br.com.ifba.prg03projetosgcr.lembrete.entity.enums.StatusLembrete;
import br.com.ifba.prg03projetosgcr.lembrete.service.LembreteService;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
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
}
