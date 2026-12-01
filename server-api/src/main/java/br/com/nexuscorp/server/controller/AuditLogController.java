package br.com.nexuscorp.server.controller;

import br.com.nexuscorp.server.domain.entity.AuditLog;
import br.com.nexuscorp.server.repository.AuditLogRepository;
import br.com.nexuscorp.shared.dto.CommonContracts.PageResponse;
import br.com.nexuscorp.shared.dto.GovernanceContracts.AuditLogResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/auditoria")
public class AuditLogController {

    private final AuditLogRepository auditLogRepository;

    public AuditLogController(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('AUDITORIA_VER')")
    public ResponseEntity<PageResponse<AuditLogResponse>> pesquisar(
            @RequestParam(required = false) String entidade,
            @RequestParam(required = false) String entidadeId,
            @RequestParam(required = false) Long usuarioId,
            @PageableDefault(size = 30) Pageable pageable
    ) {
        Page<AuditLog> page = auditLogRepository.pesquisar(entidade, entidadeId, usuarioId, pageable);
        List<AuditLogResponse> content = page.getContent().stream()
                .map(a -> new AuditLogResponse(
                        a.getId(),
                        a.getUsuarioId(),
                        a.getUsuarioLogin(),
                        a.getIpOrigem(),
                        a.getAcao(),
                        a.getEntidade(),
                        a.getEntidadeId(),
                        a.getEstadoAnteriorJson() != null ? a.getEstadoAnteriorJson().toString() : null,
                        a.getEstadoNovoJson() != null ? a.getEstadoNovoJson().toString() : null,
                        a.getCriadoEm()
                ))
                .toList();

        return ResponseEntity.ok(new PageResponse<>(
                content, page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages(), page.isLast()
        ));
    }
}