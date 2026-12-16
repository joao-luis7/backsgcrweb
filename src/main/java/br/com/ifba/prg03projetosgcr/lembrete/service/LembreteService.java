package br.com.ifba.prg03projetosgcr.lembrete.service;

import br.com.ifba.prg03projetosgcr.lembrete.dto.ClienteElegivelLembreteDTO;
import br.com.ifba.prg03projetosgcr.lembrete.entity.Lembrete;
import br.com.ifba.prg03projetosgcr.lembrete.entity.enums.StatusLembrete;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface LembreteService {

    Page<ClienteElegivelLembreteDTO> listarElegiveis(Pageable pageable);

    Page<Lembrete> findAll(StatusLembrete status, Pageable pageable);

    Lembrete findById(Long id);
}
