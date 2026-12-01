package br.com.nexuscorp.server.service;

import br.com.nexuscorp.server.audit.AuditContext;
import br.com.nexuscorp.server.audit.Auditable;
import br.com.nexuscorp.server.domain.entity.Ativo;
import br.com.nexuscorp.server.domain.entity.Espaco;
import br.com.nexuscorp.server.domain.entity.PlanoManutencaoPreventiva;
import br.com.nexuscorp.server.domain.entity.Setor;
import br.com.nexuscorp.server.exception.BusinessException;
import br.com.nexuscorp.server.exception.ResourceNotFoundException;
import br.com.nexuscorp.server.repository.AtivoRepository;
import br.com.nexuscorp.server.repository.EspacoRepository;
import br.com.nexuscorp.server.repository.PlanoManutencaoPreventivaRepository;
import br.com.nexuscorp.server.repository.SetorRepository;
import br.com.nexuscorp.shared.dto.CmdbContracts.PlanoPreventivaRequest;
import br.com.nexuscorp.shared.dto.CmdbContracts.PlanoPreventivaResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class PlanoPreventivaService {

    private final PlanoManutencaoPreventivaRepository repository;
    private final AtivoRepository ativoRepository;
    private final EspacoRepository espacoRepository;
    private final SetorRepository setorRepository;

    public PlanoPreventivaService(
            PlanoManutencaoPreventivaRepository repository,
            AtivoRepository ativoRepository,
            EspacoRepository espacoRepository,
            SetorRepository setorRepository
    ) {
        this.repository = repository;
        this.ativoRepository = ativoRepository;
        this.espacoRepository = espacoRepository;
        this.setorRepository = setorRepository;
    }

    @Transactional(readOnly = true)
    public List<PlanoPreventivaResponse> listarAtivos() {
        return repository.findAllByAtivoTrueOrderByProximaExecucaoAsc().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    @Auditable(acao = "CRIAR", entidade = "PlanoManutencaoPreventiva")
    public PlanoPreventivaResponse criar(PlanoPreventivaRequest req) {
        validarAlvo(req);
        PlanoManutencaoPreventiva plano = new PlanoManutencaoPreventiva();
        aplicarDados(plano, req);
        plano.setAtivo(true);
        return toResponse(repository.save(plano));
    }

    @Transactional
    @Auditable(acao = "ATUALIZAR", entidade = "PlanoManutencaoPreventiva")
    public PlanoPreventivaResponse atualizar(Long id, PlanoPreventivaRequest req) {
        validarAlvo(req);
        PlanoManutencaoPreventiva plano = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Plano preventivo não encontrado: ID " + id));
        AuditContext.capturarEstadoAnterior(id, toResponse(plano));
        aplicarDados(plano, req);
        return toResponse(repository.save(plano));
    }

    @Transactional
    @Auditable(acao = "DESATIVAR", entidade = "PlanoManutencaoPreventiva")
    public PlanoPreventivaResponse desativar(Long id) {
        PlanoManutencaoPreventiva plano = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Plano preventivo não encontrado: ID " + id));
        AuditContext.capturarEstadoAnterior(id, toResponse(plano));
        plano.setAtivo(false);
        return toResponse(repository.save(plano));
    }

    private void validarAlvo(PlanoPreventivaRequest req) {
        if (req.ativoId() == null && req.espacoId() == null) {
            throw new BusinessException("ALVO_OBRIGATORIO", "Informe ao menos um ativo ou um espaço para o plano preventivo.");
        }
    }

    private void aplicarDados(PlanoManutencaoPreventiva p, PlanoPreventivaRequest req) {
        Setor setor = setorRepository.findById(req.setorDestinoId())
                .orElseThrow(() -> new ResourceNotFoundException("Setor não encontrado: ID " + req.setorDestinoId()));

        Ativo ativo = req.ativoId() != null
                ? ativoRepository.findById(req.ativoId())
                        .orElseThrow(() -> new ResourceNotFoundException("Ativo não encontrado: ID " + req.ativoId()))
                : null;

        Espaco espaco = req.espacoId() != null
                ? espacoRepository.findById(req.espacoId())
                        .orElseThrow(() -> new ResourceNotFoundException("Espaço não encontrado: ID " + req.espacoId()))
                : null;

        p.setTitulo(req.titulo().trim());
        p.setDescricao(req.descricao().trim());
        p.setAtivoAlvo(ativo);
        p.setEspaco(espaco);
        p.setSetorDestino(setor);
        p.setPeriodicidadeDias(req.periodicidadeDias());
        p.setAntecedenciaAlertaDias(req.antecedenciaAlertaDias());
        p.setProximaExecucao(req.proximaExecucao());
    }

    private PlanoPreventivaResponse toResponse(PlanoManutencaoPreventiva p) {
        return new PlanoPreventivaResponse(
                p.getId(),
                p.getTitulo(),
                p.getDescricao(),
                p.getAtivoAlvo() != null ? p.getAtivoAlvo().getId() : null,
                p.getAtivoAlvo() != null ? p.getAtivoAlvo().getNome() : null,
                p.getEspaco() != null ? p.getEspaco().getId() : null,
                p.getEspaco() != null ? p.getEspaco().getNome() : null,
                p.getSetorDestino().getId(),
                p.getSetorDestino().getSigla(),
                p.getPeriodicidadeDias(),
                p.getAntecedenciaAlertaDias(),
                p.getProximaExecucao(),
                p.getUltimaGeracaoEm(),
                p.isAtivo()
        );
    }
}