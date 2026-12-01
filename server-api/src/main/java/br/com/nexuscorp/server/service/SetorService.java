package br.com.nexuscorp.server.service;

import br.com.nexuscorp.server.audit.AuditContext;
import br.com.nexuscorp.server.audit.Auditable;
import br.com.nexuscorp.server.domain.entity.Setor;
import br.com.nexuscorp.server.exception.ConflictException;
import br.com.nexuscorp.server.exception.ResourceNotFoundException;
import br.com.nexuscorp.server.repository.SetorRepository;
import br.com.nexuscorp.shared.dto.GovernanceContracts.SetorRequest;
import br.com.nexuscorp.shared.dto.GovernanceContracts.SetorResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class SetorService {

    private final SetorRepository setorRepository;

    public SetorService(SetorRepository setorRepository) {
        this.setorRepository = setorRepository;
    }

    @Transactional(readOnly = true)
    public List<SetorResponse> listarAtivos() {
        return setorRepository.findAllByAtivoTrueOrderByNomeAsc().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public SetorResponse buscarPorId(Long id) {
        return toResponse(buscarEntidade(id));
    }

    @Transactional
    @Auditable(acao = "CRIAR", entidade = "Setor")
    public SetorResponse criar(SetorRequest request) {
        if (setorRepository.findBySiglaIgnoreCase(request.sigla().trim()).isPresent()) {
            throw new ConflictException("SETOR_SIGLA_DUPLICADA", "Já existe um setor com a sigla " + request.sigla());
        }
        Setor setor = new Setor();
        setor.setNome(request.nome().trim());
        setor.setSigla(request.sigla().trim().toUpperCase());
        setor.setDescricao(request.descricao());
        setor.setAtivo(true);
        return toResponse(setorRepository.save(setor));
    }

    @Transactional
    @Auditable(acao = "ATUALIZAR", entidade = "Setor")
    public SetorResponse atualizar(Long id, SetorRequest request) {
        Setor setor = buscarEntidade(id);
        AuditContext.capturarEstadoAnterior(id, toResponse(setor));

        if (setorRepository.existsByNomeIgnoreCaseAndIdNot(request.nome().trim(), id)) {
            throw new ConflictException("SETOR_NOME_DUPLICADO", "Já existe outro setor com esse nome.");
        }
        if (setorRepository.existsBySiglaIgnoreCaseAndIdNot(request.sigla().trim(), id)) {
            throw new ConflictException("SETOR_SIGLA_DUPLICADA", "Já existe outro setor com essa sigla.");
        }

        setor.setNome(request.nome().trim());
        setor.setSigla(request.sigla().trim().toUpperCase());
        setor.setDescricao(request.descricao());
        return toResponse(setorRepository.save(setor));
    }

    @Transactional
    @Auditable(acao = "DESATIVAR", entidade = "Setor")
    public SetorResponse desativar(Long id) {
        Setor setor = buscarEntidade(id);
        AuditContext.capturarEstadoAnterior(id, toResponse(setor));
        setor.setAtivo(false);
        return toResponse(setorRepository.save(setor));
    }

    public Setor buscarEntidade(Long id) {
        return setorRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Setor não encontrado: ID " + id));
    }

    private SetorResponse toResponse(Setor s) {
        return new SetorResponse(
                s.getId(), s.getNome(), s.getSigla(), s.getDescricao(),
                s.isAtivo(), s.getCriadoEm(), s.getAtualizadoEm()
        );
    }
}