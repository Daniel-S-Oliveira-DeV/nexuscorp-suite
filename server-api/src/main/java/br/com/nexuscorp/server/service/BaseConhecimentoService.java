package br.com.nexuscorp.server.service;

import br.com.nexuscorp.server.audit.AuditContext;
import br.com.nexuscorp.server.audit.Auditable;
import br.com.nexuscorp.server.domain.entity.BaseConhecimentoArtigo;
import br.com.nexuscorp.server.domain.entity.Setor;
import br.com.nexuscorp.server.domain.entity.Usuario;
import br.com.nexuscorp.server.exception.ResourceNotFoundException;
import br.com.nexuscorp.server.repository.BaseConhecimentoArtigoRepository;
import br.com.nexuscorp.server.repository.SetorRepository;
import br.com.nexuscorp.server.repository.UsuarioRepository;
import br.com.nexuscorp.server.security.SecurityUtils;
import br.com.nexuscorp.shared.dto.ItsmContracts.ArtigoKbRequest;
import br.com.nexuscorp.shared.dto.ItsmContracts.ArtigoKbResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class BaseConhecimentoService {

    private final BaseConhecimentoArtigoRepository repository;
    private final SetorRepository setorRepository;
    private final UsuarioRepository usuarioRepository;

    public BaseConhecimentoService(
            BaseConhecimentoArtigoRepository repository,
            SetorRepository setorRepository,
            UsuarioRepository usuarioRepository
    ) {
        this.repository = repository;
        this.setorRepository = setorRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Transactional(readOnly = true)
    public List<ArtigoKbResponse> listarAtivos() {
        return repository.findAllByAtivoTrueOrderByVotosUteisDescVisualizacoesDesc().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ArtigoKbResponse> sugerir(String termo, int limite) {
        if (termo == null || termo.trim().length() < 3) {
            return List.of();
        }
        int max = Math.min(Math.max(limite, 1), 10);
        return repository.sugerirPorTexto(termo.trim(), max).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public ArtigoKbResponse visualizar(Long id) {
        BaseConhecimentoArtigo artigo = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Artigo não encontrado: ID " + id));
        artigo.setVisualizacoes(artigo.getVisualizacoes() + 1);
        return toResponse(repository.save(artigo));
    }

    @Transactional
    public ArtigoKbResponse votarUtil(Long id) {
        BaseConhecimentoArtigo artigo = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Artigo não encontrado: ID " + id));
        artigo.setVotosUteis(artigo.getVotosUteis() + 1);
        return toResponse(repository.save(artigo));
    }

    @Transactional
    @Auditable(acao = "CRIAR", entidade = "BaseConhecimentoArtigo")
    public ArtigoKbResponse criar(ArtigoKbRequest req) {
        Usuario autor = usuarioRepository.findById(SecurityUtils.requireCurrentUser().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Autor não encontrado."));

        BaseConhecimentoArtigo artigo = new BaseConhecimentoArtigo();
        aplicarDados(artigo, req);
        artigo.setAutor(autor);
        artigo.setAtivo(true);
        return toResponse(repository.save(artigo));
    }

    @Transactional
    @Auditable(acao = "ATUALIZAR", entidade = "BaseConhecimentoArtigo")
    public ArtigoKbResponse atualizar(Long id, ArtigoKbRequest req) {
        BaseConhecimentoArtigo artigo = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Artigo não encontrado: ID " + id));
        AuditContext.capturarEstadoAnterior(id, toResponse(artigo));
        aplicarDados(artigo, req);
        return toResponse(repository.save(artigo));
    }

    @Transactional
    @Auditable(acao = "DESATIVAR", entidade = "BaseConhecimentoArtigo")
    public void desativar(Long id) {
        BaseConhecimentoArtigo artigo = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Artigo não encontrado: ID " + id));
        AuditContext.capturarEstadoAnterior(id, toResponse(artigo));
        artigo.setAtivo(false);
        repository.save(artigo);
    }

    private void aplicarDados(BaseConhecimentoArtigo a, ArtigoKbRequest req) {
        a.setTitulo(req.titulo().trim());
        a.setResumo(req.resumo() != null ? req.resumo().trim() : null);
        a.setConteudo(req.conteudo().trim());
        a.setPalavrasChave(req.palavrasChave() != null ? new ArrayList<>(req.palavrasChave()) : new ArrayList<>());
        if (req.setorId() != null) {
            Setor setor = setorRepository.findById(req.setorId())
                    .orElseThrow(() -> new ResourceNotFoundException("Setor não encontrado: ID " + req.setorId()));
            a.setSetor(setor);
        } else {
            a.setSetor(null);
        }
    }

    private ArtigoKbResponse toResponse(BaseConhecimentoArtigo a) {
        return new ArtigoKbResponse(
                a.getId(),
                a.getTitulo(),
                a.getResumo(),
                a.getConteudo(),
                a.getPalavrasChave(),
                a.getSetor() != null ? a.getSetor().getId() : null,
                a.getSetor() != null ? a.getSetor().getSigla() : null,
                a.getAutor().getId(),
                a.getAutor().getNome(),
                a.getVisualizacoes(),
                a.getVotosUteis(),
                a.isAtivo(),
                a.getAtualizadoEm()
        );
    }
}