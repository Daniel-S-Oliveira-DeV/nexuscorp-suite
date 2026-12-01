package br.com.nexuscorp.server.service;

import br.com.nexuscorp.server.audit.AuditContext;
import br.com.nexuscorp.server.audit.Auditable;
import br.com.nexuscorp.server.domain.entity.IncidenteMassivo;
import br.com.nexuscorp.server.domain.entity.IncidenteMassivoAfetado;
import br.com.nexuscorp.server.domain.entity.IncidenteMassivoAfetadoId;
import br.com.nexuscorp.server.domain.entity.Usuario;
import br.com.nexuscorp.server.exception.BusinessException;
import br.com.nexuscorp.server.exception.ResourceNotFoundException;
import br.com.nexuscorp.server.repository.IncidenteMassivoAfetadoRepository;
import br.com.nexuscorp.server.repository.IncidenteMassivoRepository;
import br.com.nexuscorp.server.repository.UsuarioRepository;
import br.com.nexuscorp.server.security.SecurityUtils;
import br.com.nexuscorp.shared.dto.ItsmContracts.IncidenteMassivoCreateRequest;
import br.com.nexuscorp.shared.dto.ItsmContracts.IncidenteMassivoResponse;
import br.com.nexuscorp.shared.enums.TipoEventoWs;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@Service
public class IncidenteMassivoService {

    private final IncidenteMassivoRepository repository;
    private final IncidenteMassivoAfetadoRepository afetadoRepository;
    private final UsuarioRepository usuarioRepository;
    private final WsNotificationService wsNotificationService;

    public IncidenteMassivoService(
            IncidenteMassivoRepository repository,
            IncidenteMassivoAfetadoRepository afetadoRepository,
            UsuarioRepository usuarioRepository,
            WsNotificationService wsNotificationService
    ) {
        this.repository = repository;
        this.afetadoRepository = afetadoRepository;
        this.usuarioRepository = usuarioRepository;
        this.wsNotificationService = wsNotificationService;
    }

    @Transactional(readOnly = true)
    public List<IncidenteMassivoResponse> listarAtivos() {
        Long currentUserId = SecurityUtils.requireCurrentUser().getId();
        return repository.findAllByAtivoTrueOrderByCriadoEmDesc().stream()
                .map(i -> toResponse(i, currentUserId))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<IncidenteMassivoResponse> listarHistorico() {
        Long currentUserId = SecurityUtils.requireCurrentUser().getId();
        return repository.findAllByOrderByCriadoEmDesc().stream()
                .map(i -> toResponse(i, currentUserId))
                .toList();
    }

    @Transactional
    @Auditable(acao = "ATIVAR_INCIDENTE_MASSIVO", entidade = "IncidenteMassivo")
    public IncidenteMassivoResponse ativar(IncidenteMassivoCreateRequest req) {
        Long currentUserId = SecurityUtils.requireCurrentUser().getId();
        Usuario autor = usuarioRepository.findById(currentUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado."));

        IncidenteMassivo inc = new IncidenteMassivo();
        inc.setTitulo(req.titulo().trim());
        inc.setMensagem(req.mensagem().trim());
        inc.setSeveridade(req.severidade());
        inc.setCriadoPor(autor);
        inc.setAtivo(true);

        IncidenteMassivo salvo = repository.save(inc);
        wsNotificationService.broadcastGlobal(
                TipoEventoWs.INCIDENTE_MASSIVO_ATIVADO,
                salvo.getTitulo(),
                salvo.getMensagem(),
                salvo.getId(),
                Map.of("severidade", salvo.getSeveridade().name())
        );

        return toResponse(salvo, currentUserId);
    }

    @Transactional
    public IncidenteMassivoResponse marcarTambemAfetado(Long incidenteId) {
        Long currentUserId = SecurityUtils.requireCurrentUser().getId();
        IncidenteMassivo inc = repository.findById(incidenteId)
                .orElseThrow(() -> new ResourceNotFoundException("Incidente massivo não encontrado: ID " + incidenteId));
        if (!inc.isAtivo()) {
            throw new BusinessException("INCIDENTE_JA_RESOLVIDO", "Este incidente massivo já foi resolvido.");
        }

        if (!afetadoRepository.existsByIdIncidenteIdAndIdUsuarioId(incidenteId, currentUserId)) {
            Usuario usuario = usuarioRepository.findById(currentUserId)
                    .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado."));
            IncidenteMassivoAfetado registro = new IncidenteMassivoAfetado();
            registro.setId(new IncidenteMassivoAfetadoId(incidenteId, currentUserId));
            registro.setIncidente(inc);
            registro.setUsuario(usuario);
            afetadoRepository.save(registro);
        }

        return toResponse(inc, currentUserId);
    }

    @Transactional
    @Auditable(acao = "RESOLVER_INCIDENTE_MASSIVO", entidade = "IncidenteMassivo")
    public IncidenteMassivoResponse resolver(Long incidenteId) {
        Long currentUserId = SecurityUtils.requireCurrentUser().getId();
        IncidenteMassivo inc = repository.findById(incidenteId)
                .orElseThrow(() -> new ResourceNotFoundException("Incidente massivo não encontrado: ID " + incidenteId));
        if (!inc.isAtivo()) {
            return toResponse(inc, currentUserId);
        }

        AuditContext.capturarEstadoAnterior(incidenteId, toResponse(inc, currentUserId));
        Usuario resolvedor = usuarioRepository.findById(currentUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado."));

        inc.setAtivo(false);
        inc.setResolvidoPor(resolvedor);
        inc.setResolvidoEm(Instant.now());
        IncidenteMassivo salvo = repository.save(inc);

        wsNotificationService.broadcastGlobal(
                TipoEventoWs.INCIDENTE_MASSIVO_RESOLVIDO,
                "Normalizado: " + salvo.getTitulo(),
                "O incidente massivo foi resolvido pela equipe técnica.",
                salvo.getId(),
                Map.of("ativo", false)
        );

        List<String> loginsAfetados = afetadoRepository.findLoginsAfetados(incidenteId);
        for (String login : loginsAfetados) {
            wsNotificationService.notificarUsuario(
                    login,
                    TipoEventoWs.INCIDENTE_MASSIVO_RESOLVIDO,
                    "Serviço Normalizado",
                    "O problema '" + salvo.getTitulo() + "' que você reportou foi resolvido.",
                    salvo.getId(),
                    Map.of("incidenteId", salvo.getId())
            );
        }

        return toResponse(salvo, currentUserId);
    }

    private IncidenteMassivoResponse toResponse(IncidenteMassivo i, Long currentUserId) {
        long total = afetadoRepository.countByIdIncidenteId(i.getId());
        boolean afetado = afetadoRepository.existsByIdIncidenteIdAndIdUsuarioId(i.getId(), currentUserId);
        return new IncidenteMassivoResponse(
                i.getId(),
                i.getTitulo(),
                i.getMensagem(),
                i.getSeveridade(),
                i.isAtivo(),
                i.getCriadoPor().getId(),
                i.getCriadoPor().getNome(),
                total,
                afetado,
                i.getCriadoEm(),
                i.getResolvidoEm()
        );
    }
}
