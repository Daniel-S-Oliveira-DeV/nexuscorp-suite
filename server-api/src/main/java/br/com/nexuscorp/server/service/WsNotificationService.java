package br.com.nexuscorp.server.service;

import br.com.nexuscorp.shared.dto.CommonContracts.WsEventPayload;
import br.com.nexuscorp.shared.enums.TipoEventoWs;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;

@Service
public class WsNotificationService {

    private static final Logger log = LoggerFactory.getLogger(WsNotificationService.class);

    private final SimpMessagingTemplate messagingTemplate;

    public WsNotificationService(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
    }

    public void broadcastGlobal(TipoEventoWs tipo, String titulo, String mensagem, Long entidadeId, Map<String, Object> dados) {
        WsEventPayload payload = new WsEventPayload(
                tipo, titulo, mensagem, entidadeId, dados != null ? dados : Map.of(), Instant.now()
        );
        try {
            messagingTemplate.convertAndSend("/topic/eventos", payload);
        } catch (Exception ex) {
            log.warn("Falha ao enviar broadcast WebSocket [{}]: {}", tipo, ex.getMessage());
        }
    }

    public void notificarUsuario(String login, TipoEventoWs tipo, String titulo, String mensagem, Long entidadeId, Map<String, Object> dados) {
        if (login == null || login.isBlank()) {
            return;
        }
        WsEventPayload payload = new WsEventPayload(
                tipo, titulo, mensagem, entidadeId, dados != null ? dados : Map.of(), Instant.now()
        );
        try {
            messagingTemplate.convertAndSendToUser(login, "/queue/notificacoes", payload);
        } catch (Exception ex) {
            log.warn("Falha ao notificar usuário '{}' via WebSocket [{}]: {}", login, tipo, ex.getMessage());
        }
    }
}