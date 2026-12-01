package br.com.nexuscorp.server.audit;

import br.com.nexuscorp.server.domain.entity.AuditLog;
import br.com.nexuscorp.server.repository.AuditLogRepository;
import br.com.nexuscorp.server.security.NexusUserDetails;
import br.com.nexuscorp.server.security.SecurityUtils;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.Set;

@Service
public class AuditService {

    private static final Logger log = LoggerFactory.getLogger(AuditService.class);
    private static final Set<String> CAMPOS_SENSIVEIS = Set.of("senha", "senhaHash", "novaSenha", "senhaAtual", "accessToken", "refreshToken");

    private final AuditLogRepository auditLogRepository;
    private final ObjectMapper objectMapper;

    public AuditService(AuditLogRepository auditLogRepository, ObjectMapper objectMapper) {
        this.auditLogRepository = auditLogRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void registrar(String acao, String entidade, String entidadeId, Object estadoAnterior, Object estadoNovo) {
        try {
            Optional<NexusUserDetails> currentUser = SecurityUtils.getCurrentUser();
            AuditLog entry = new AuditLog();
            entry.setUsuarioId(currentUser.map(NexusUserDetails::getId).orElse(null));
            entry.setUsuarioLogin(currentUser.map(NexusUserDetails::getLogin).orElse("SYSTEM"));
            entry.setIpOrigem(SecurityUtils.getCurrentClientIp());
            entry.setAcao(acao);
            entry.setEntidade(entidade);
            entry.setEntidadeId(entidadeId != null ? entidadeId : "N/A");
            entry.setEstadoAnteriorJson(converterESanitizar(estadoAnterior));
            entry.setEstadoNovoJson(converterESanitizar(estadoNovo));
            auditLogRepository.save(entry);
        } catch (Exception ex) {
            log.error("Falha ao gravar registro de auditoria [{} {}:{}]", acao, entidade, entidadeId, ex);
        }
    }

    private JsonNode converterESanitizar(Object valor) {
        if (valor == null) {
            return null;
        }
        JsonNode node = objectMapper.valueToTree(valor);
        sanitizarRecursivo(node);
        return node;
    }

    private void sanitizarRecursivo(JsonNode node) {
        if (node instanceof ObjectNode obj) {
            for (String sensivel : CAMPOS_SENSIVEIS) {
                if (obj.has(sensivel)) {
                    obj.put(sensivel, "***REDACTED***");
                }
            }
            obj.elements().forEachRemaining(this::sanitizarRecursivo);
        } else if (node != null && node.isArray()) {
            node.elements().forEachRemaining(this::sanitizarRecursivo);
        }
    }
}