package br.com.nexuscorp.shared.dto;

import br.com.nexuscorp.shared.enums.TipoEventoWs;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public final class CommonContracts {

    private CommonContracts() {
    }

    public record PageResponse<T>(
            List<T> content,
            int page,
            int size,
            long totalElements,
            int totalPages,
            boolean last
    ) {
    }

    public record WsEventPayload(
            TipoEventoWs tipo,
            String titulo,
            String mensagem,
            Long entidadeId,
            Map<String, Object> dados,
            Instant timestamp
    ) {
    }

    public record ClientVersionResponse(
            String latestVersion,
            String minSupportedVersion,
            String releaseNotes,
            String downloadUrl
    ) {
    }
}