package br.com.ifba.prg03projetosgcr.relatorio.controller;

import br.com.ifba.prg03projetosgcr.relatorio.dto.InadimplenteRelatorioDTO;
import br.com.ifba.prg03projetosgcr.relatorio.dto.ProdutoMaisVendidoDTO;
import br.com.ifba.prg03projetosgcr.relatorio.dto.RelatorioResumoResponseDTO;
import br.com.ifba.prg03projetosgcr.relatorio.service.RelatorioService;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controller REST do módulo de relatórios analíticos por período (exclusivo ROLE_ADMIN).
 *
 * @author João Luis
 */
@RestController
@RequestMapping(path = "/relatorios")
@RequiredArgsConstructor
@Slf4j
public class RelatorioController {

    private final RelatorioService relatorioService;

    @GetMapping(path = "/resumo", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<RelatorioResumoResponseDTO> obterResumo(
            @RequestParam("dataInicio") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataInicio,
            @RequestParam("dataFim") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataFim) {
        log.debug("Requisição GET /relatorios/resumo recebida: {} a {}", dataInicio, dataFim);
        return ResponseEntity.status(HttpStatus.OK)
                .body(relatorioService.gerarResumo(dataInicio, dataFim));
    }

    @GetMapping(path = "/produtos-mais-vendidos", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<ProdutoMaisVendidoDTO>> listarProdutosMaisVendidos(
            @RequestParam("dataInicio") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataInicio,
            @RequestParam("dataFim") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataFim,
            @RequestParam(name = "limite", defaultValue = "10") int limite) {
        log.debug("Requisição GET /relatorios/produtos-mais-vendidos recebida: {} a {} (limite={})",
                dataInicio, dataFim, limite);
        return ResponseEntity.status(HttpStatus.OK)
                .body(relatorioService.listarProdutosMaisVendidos(dataInicio, dataFim, limite));
    }

    @GetMapping(path = "/inadimplencia", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<InadimplenteRelatorioDTO>> listarInadimplencia(
            @RequestParam("dataInicio") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataInicio,
            @RequestParam("dataFim") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataFim) {
        log.debug("Requisição GET /relatorios/inadimplencia recebida: {} a {}", dataInicio, dataFim);
        return ResponseEntity.status(HttpStatus.OK)
                .body(relatorioService.listarInadimplentes(dataInicio, dataFim));
    }
}
