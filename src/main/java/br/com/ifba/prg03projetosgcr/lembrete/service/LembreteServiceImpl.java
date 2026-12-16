package br.com.ifba.prg03projetosgcr.lembrete.service;

import br.com.ifba.prg03projetosgcr.cliente.entity.Cliente;
import br.com.ifba.prg03projetosgcr.cliente.repository.ClienteRepository;
import br.com.ifba.prg03projetosgcr.funcionario.entity.Funcionario;
import br.com.ifba.prg03projetosgcr.funcionario.repository.FuncionarioRepository;
import br.com.ifba.prg03projetosgcr.infrastructure.exception.RecursoNaoEncontradoException;
import br.com.ifba.prg03projetosgcr.infrastructure.exception.RegraNegocioException;
import br.com.ifba.prg03projetosgcr.lembrete.dto.ClienteElegivelLembreteDTO;
import br.com.ifba.prg03projetosgcr.lembrete.dto.LembreteRequestDTO;
import br.com.ifba.prg03projetosgcr.lembrete.entity.Lembrete;
import br.com.ifba.prg03projetosgcr.lembrete.entity.enums.StatusLembrete;
import br.com.ifba.prg03projetosgcr.lembrete.repository.LembreteRepository;
import br.com.ifba.prg03projetosgcr.pagamento.entity.FormaPagamento;
import br.com.ifba.prg03projetosgcr.venda.entity.Venda;
import br.com.ifba.prg03projetosgcr.venda.entity.enums.StatusVenda;
import br.com.ifba.prg03projetosgcr.venda.repository.VendaRepository;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class LembreteServiceImpl implements LembreteService {

    private static final String CLIENTE_NAO_IDENTIFICADO = "Não Identificado";
    private static final int PRAZO_VENCIMENTO_DIAS = 30;

    private final LembreteRepository lembreteRepository;
    private final ClienteRepository clienteRepository;
    private final VendaRepository vendaRepository;
    private final FuncionarioRepository funcionarioRepository;

    @Override
    @Transactional(readOnly = true)
    public Page<ClienteElegivelLembreteDTO> listarElegiveis(Pageable pageable) {
        log.debug("Listando clientes elegíveis para lembrete de cobrança: {}", pageable);
        Page<Cliente> paginaClientes = clienteRepository.findByAtivoTrueAndSaldoDevedorGreaterThanAndNomeNot(
                BigDecimal.ZERO, CLIENTE_NAO_IDENTIFICADO, pageable
        );

        if (paginaClientes.isEmpty()) {
            return Page.empty(pageable);
        }

        List<Long> clienteIds = paginaClientes.getContent().stream()
                .map(Cliente::getId)
                .toList();

        Map<Long, List<Venda>> vendasPorCliente = vendaRepository
                .findVendasFiadoFinalizadasPorClientes(clienteIds, FormaPagamento.FIADO, StatusVenda.FINALIZADA)
                .stream()
                .collect(Collectors.groupingBy(v -> v.getCliente().getId()));

        Map<Long, LocalDateTime> ultimoEnvioPorCliente = new HashMap<>();
        for (Object[] linha : lembreteRepository.buscarUltimosEnviosPorClientes(clienteIds, StatusLembrete.ENVIADO)) {
            ultimoEnvioPorCliente.put((Long) linha[0], (LocalDateTime) linha[1]);
        }

        LocalDateTime agora = LocalDateTime.now();

        return paginaClientes.map(cliente -> {
            List<Venda> vendas = vendasPorCliente.getOrDefault(cliente.getId(), Collections.emptyList());
            AtrasoCalculado atraso = calcularAtrasoFifo(cliente.getSaldoDevedor(), vendas, agora);
            return new ClienteElegivelLembreteDTO(
                    cliente.getId(),
                    cliente.getNome(),
                    cliente.getTelefone(),
                    cliente.getSaldoDevedor(),
                    atraso.inadimplente(),
                    atraso.diasEmAtraso(),
                    ultimoEnvioPorCliente.get(cliente.getId())
            );
        });
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Lembrete> findAll(StatusLembrete status, Pageable pageable) {
        log.debug("Listando histórico de lembretes (status={}): {}", status, pageable);
        if (status != null) {
            return lembreteRepository.findByStatus(status, pageable);
        }
        return lembreteRepository.findAll(pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public Lembrete findById(Long id) {
        log.debug("Buscando lembrete por ID: {}", id);
        return lembreteRepository.findByIdComRelacionamentos(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Lembrete não encontrado com o ID: " + id));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Lembrete dispararImediato(LembreteRequestDTO dto, String usernameAutenticado) {
        log.info("Disparando lembrete imediato para cliente ID {} por '{}'", dto.clienteId(), usernameAutenticado);
        Lembrete lembrete = montarLembreteInicial(dto, usernameAutenticado, StatusLembrete.ENVIADO);
        lembrete.setDataEnvio(lembrete.getDataCriacao());
        return lembreteRepository.save(lembrete);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Lembrete salvarPendente(LembreteRequestDTO dto, String usernameAutenticado) {
        log.info("Salvando lembrete pendente para cliente ID {} por '{}'", dto.clienteId(), usernameAutenticado);
        Lembrete lembrete = montarLembreteInicial(dto, usernameAutenticado, StatusLembrete.PENDENTE);
        lembrete.setDataEnvio(null);
        return lembreteRepository.save(lembrete);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Lembrete dispararPendente(Long id) {
        log.info("Disparando lembrete pendente ID: {}", id);
        Lembrete lembrete = findById(id);
        validarClienteElegivel(lembrete.getCliente());
        lembrete.disparar(LocalDateTime.now());
        return lembreteRepository.save(lembrete);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Lembrete cancelar(Long id) {
        log.info("Cancelando lembrete ID: {}", id);
        Lembrete lembrete = findById(id);
        lembrete.cancelar();
        return lembreteRepository.save(lembrete);
    }

    private Lembrete montarLembreteInicial(
            LembreteRequestDTO dto,
            String usernameAutenticado,
            StatusLembrete statusInicial) {
        Cliente cliente = clienteRepository.findById(dto.clienteId())
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Cliente não encontrado com o ID informado (" + dto.clienteId() + ")."
                ));
        validarClienteElegivel(cliente);

        Funcionario funcionario = funcionarioRepository.findByUsername(usernameAutenticado)
                .filter(Funcionario::isAtivo)
                .orElseThrow(() -> new RegraNegocioException(
                        "Funcionário autenticado não encontrado ou inativo."
                ));

        LocalDateTime agora = LocalDateTime.now();
        List<Venda> vendasFiado = vendaRepository.findVendasFiadoFinalizadasPorClientes(
                List.of(cliente.getId()), FormaPagamento.FIADO, StatusVenda.FINALIZADA
        );
        AtrasoCalculado atraso = calcularAtrasoFifo(cliente.getSaldoDevedor(), vendasFiado, agora);

        Lembrete lembrete = new Lembrete();
        lembrete.setCliente(cliente);
        lembrete.setFuncionario(funcionario);
        lembrete.setValorCobrado(cliente.getSaldoDevedor());
        lembrete.setDiasEmAtrasoSnapshot(atraso.diasEmAtraso());
        lembrete.setMensagem(dto.mensagem().trim());
        lembrete.setCanal(dto.canal());
        lembrete.setStatus(statusInicial);
        lembrete.setDataCriacao(agora);
        return lembrete;
    }

    private void validarClienteElegivel(Cliente cliente) {
        if (!cliente.isAtivo()) {
            throw new RegraNegocioException("Não é possível registrar lembrete para cliente inativo.");
        }
        if (CLIENTE_NAO_IDENTIFICADO.equalsIgnoreCase(cliente.getNome())) {
            throw new RegraNegocioException("Não é possível registrar lembrete para o cliente Não Identificado.");
        }
        if (cliente.getSaldoDevedor() == null || cliente.getSaldoDevedor().compareTo(BigDecimal.ZERO) <= 0) {
            throw new RegraNegocioException("Não é possível registrar lembrete para cliente sem saldo devedor.");
        }
    }

    protected AtrasoCalculado calcularAtrasoFifo(BigDecimal saldoDevedor, List<Venda> vendasFiadoDesc, LocalDateTime agora) {
        if (saldoDevedor == null || saldoDevedor.compareTo(BigDecimal.ZERO) <= 0
                || vendasFiadoDesc == null || vendasFiadoDesc.isEmpty()) {
            return new AtrasoCalculado(false, 0);
        }

        BigDecimal acumulado = BigDecimal.ZERO;
        Venda maisAntigaEmAberto = null;
        for (Venda venda : vendasFiadoDesc) {
            BigDecimal valorVenda = venda.getValorTotal() != null ? venda.getValorTotal() : BigDecimal.ZERO;
            acumulado = acumulado.add(valorVenda);
            maisAntigaEmAberto = venda;
            if (acumulado.compareTo(saldoDevedor) >= 0) {
                break;
            }
        }

        if (maisAntigaEmAberto == null || maisAntigaEmAberto.getDataHora() == null) {
            return new AtrasoCalculado(false, 0);
        }

        LocalDateTime vencimento = maisAntigaEmAberto.getDataHora().plusDays(PRAZO_VENCIMENTO_DIAS);
        if (vencimento.isBefore(agora)) {
            int dias = (int) Math.max(0, ChronoUnit.DAYS.between(vencimento, agora));
            return new AtrasoCalculado(true, dias);
        }
        return new AtrasoCalculado(false, 0);
    }

    protected record AtrasoCalculado(boolean inadimplente, int diasEmAtraso) {
    }
}
