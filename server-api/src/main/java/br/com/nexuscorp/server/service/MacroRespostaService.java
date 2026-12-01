package br.com.nexuscorp.server.service;

import br.com.nexuscorp.server.audit.AuditContext;
import br.com.nexuscorp.server.audit.Auditable;
import br.com.nexuscorp.server.domain.entity.MacroResposta;
import br.com.nexuscorp.server.domain.entity.Setor;
import br.com.nexuscorp.server.exception.ResourceNotFoundException;
import br.com.nexuscorp.server.repository.MacroRespostaRepository;
import br.com.nexuscorp.server.repository.SetorRepository;
import br.com.nexuscorp.server.security.SecurityUtils;
import br.com.nexuscorp.shared.dto.ItsmContracts.MacroRequest;
import br.com.nexuscorp.shared.dto.ItsmContracts.MacroResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class MacroRespostaService {

    private final MacroRespostaRepository repository;
    private final SetorRepository setorRepository;

    public MacroRespostaService(MacroRespostaRepository repository, SetorRepository setorRepository) {
        this.repository = repository;
        this.setorRepository = setorRepository;
    }

    @Transactional(readOnly = true)
    public List<MacroResponse> listarDisponiveis(Long setorIdOpcional) {
        Long setorAlvo = setorIdOpcional != null ? setorIdOpcional : SecurityUtils.requireCurrentUser().getSetorId();
        return repository.findDisponiveisParaSetor(setorAlvo).stream().map(this::toResponse).toList();
    }

    @Transactional
    @Auditable(acao = "CRIAR", entidade = "MacroResposta")
    public MacroResponse criar(MacroRequest req) {
        MacroResposta macro = new MacroResposta();
        aplicarDados(macro, req);
        macro.setAtivo(true);
        return toResponse(repository.save(macro));
    }

    @Transactional
    @Auditable(acao = "ATUALIZAR", entidade = "MacroResposta")
    public MacroResponse atualizar(Long id, MacroRequest req) {
        MacroResposta macro = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Macro não encontrada: ID " + id));
        AuditContext.capturarEstadoAnterior(id, toResponse(macro));
        aplicarDados(macro, req);
        return toResponse(repository.save(macro));
    }

    @Transactional
    @Auditable(acao = "DESATIVAR", entidade = "MacroResposta")
    public void desativar(Long id) {
        MacroResposta macro = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Macro não encontrada: ID " + id));
        AuditContext.capturarEstadoAnterior(id, toResponse(macro));
        macro.setAtivo(false);
        repository.save(macro);
    }

    private void aplicarDados(MacroResposta m, MacroRequest req) {
        m.setTitulo(req.titulo().trim());
        m.setAtalho(req.atalho() != null && !req.atalho().isBlank() ? req.atalho().trim().toLowerCase() : null);
        m.setConteudo(req.conteudo().trim());
        if (req.setorId() != null) {
            Setor setor = setorRepository.findById(req.setorId())
                    .orElseThrow(() -> new ResourceNotFoundException("Setor não encontrado: ID " + req.setorId()));
            m.setSetor(setor);
        } else {
            m.setSetor(null);
        }
    }

    private MacroResponse toResponse(MacroResposta m) {
        return new MacroResponse(
                m.getId(),
                m.getTitulo(),
                m.getAtalho(),
                m.getConteudo(),
                m.getSetor() != null ? m.getSetor().getId() : null,
                m.getSetor() != null ? m.getSetor().getSigla() : null,
                m.isAtivo()
        );
    }
}