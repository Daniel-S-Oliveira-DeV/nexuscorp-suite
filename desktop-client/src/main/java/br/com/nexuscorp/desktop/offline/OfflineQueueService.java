package br.com.nexuscorp.desktop.offline;

import br.com.nexuscorp.desktop.config.ClientConfig;
import br.com.nexuscorp.desktop.net.ApiClient;
import br.com.nexuscorp.shared.dto.ItsmContracts.ChamadoCreateRequest;
import br.com.nexuscorp.shared.dto.ItsmContracts.ChamadoDetalheResponse;
import br.com.nexuscorp.shared.enums.PrioridadeChamado;
import br.com.nexuscorp.shared.enums.TipoChamado;
import com.fasterxml.jackson.core.type.TypeReference;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class OfflineQueueService {

    private static final Logger log = LoggerFactory.getLogger(OfflineQueueService.class);

    private final String jdbcUrl;

    public OfflineQueueService(ClientConfig config) {
        this.jdbcUrl = "jdbc:sqlite:" + config.getSqliteDbPath().toAbsolutePath();
        inicializarSchema();
    }

    private void inicializarSchema() {
        String sql = """
                CREATE TABLE IF NOT EXISTS rascunhos_chamado (
                    id                  INTEGER PRIMARY KEY AUTOINCREMENT,
                    tipo                TEXT NOT NULL,
                    titulo              TEXT NOT NULL,
                    descricao           TEXT NOT NULL,
                    prioridade          TEXT NOT NULL,
                    setor_destino_id    INTEGER NOT NULL,
                    espaco_id           INTEGER,
                    ativo_id            INTEGER,
                    interditar_espaco   INTEGER NOT NULL DEFAULT 0,
                    diagnostico_json    TEXT,
                    criado_em           TEXT NOT NULL
                )
                """;
        try (Connection conn = DriverManager.getConnection(jdbcUrl);
             Statement st = conn.createStatement()) {
            st.execute(sql);
        } catch (SQLException ex) {
            log.error("Erro ao inicializar banco SQLite offline: {}", ex.getMessage(), ex);
        }
    }

    public long salvarRascunho(
            TipoChamado tipo, String titulo, String descricao, PrioridadeChamado prioridade,
            Long setorDestinoId, Long espacoId, Long ativoId, boolean interditarEspaco, String diagnosticoJson
    ) {
        String sql = """
                INSERT INTO rascunhos_chamado (
                    tipo, titulo, descricao, prioridade, setor_destino_id,
                    espaco_id, ativo_id, interditar_espaco, diagnostico_json, criado_em
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (Connection conn = DriverManager.getConnection(jdbcUrl);
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, tipo.name());
            ps.setString(2, titulo);
            ps.setString(3, descricao);
            ps.setString(4, prioridade.name());
            ps.setLong(5, setorDestinoId);
            if (espacoId != null) ps.setLong(6, espacoId); else ps.setNull(6, Types.BIGINT);
            if (ativoId != null) ps.setLong(7, ativoId); else ps.setNull(7, Types.BIGINT);
            ps.setInt(8, interditarEspaco ? 1 : 0);
            ps.setString(9, diagnosticoJson);
            ps.setString(10, Instant.now().toString());
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                return keys.next() ? keys.getLong(1) : -1L;
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Falha ao gravar rascunho offline no SQLite: " + ex.getMessage(), ex);
        }
    }

    public List<OfflineDraftRecord> listarPendentes() {
        String sql = "SELECT * FROM rascunhos_chamado ORDER BY id ASC";
        List<OfflineDraftRecord> lista = new ArrayList<>();
        try (Connection conn = DriverManager.getConnection(jdbcUrl);
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                long espacoVal = rs.getLong("espaco_id");
                Long espacoId = rs.wasNull() ? null : espacoVal;
                long ativoVal = rs.getLong("ativo_id");
                Long ativoId = rs.wasNull() ? null : ativoVal;

                lista.add(new OfflineDraftRecord(
                        rs.getLong("id"),
                        TipoChamado.valueOf(rs.getString("tipo")),
                        rs.getString("titulo"),
                        rs.getString("descricao"),
                        PrioridadeChamado.valueOf(rs.getString("prioridade")),
                        rs.getLong("setor_destino_id"),
                        espacoId,
                        ativoId,
                        rs.getInt("interditar_espaco") == 1,
                        rs.getString("diagnostico_json"),
                        Instant.parse(rs.getString("criado_em"))
                ));
            }
        } catch (SQLException ex) {
            log.error("Falha ao listar rascunhos offline: {}", ex.getMessage());
        }
        return lista;
    }

    public int contarPendentes() {
        try (Connection conn = DriverManager.getConnection(jdbcUrl);
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM rascunhos_chamado")) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException ex) {
            return 0;
        }
    }

    public void remover(long id) {
        try (Connection conn = DriverManager.getConnection(jdbcUrl);
             PreparedStatement ps = conn.prepareStatement("DELETE FROM rascunhos_chamado WHERE id = ?")) {
            ps.setLong(1, id);
            ps.executeUpdate();
        } catch (SQLException ex) {
            log.warn("Falha ao remover rascunho offline {}: {}", id, ex.getMessage());
        }
    }

    public int sincronizarPendentes(ApiClient apiClient) {
        List<OfflineDraftRecord> pendentes = listarPendentes();
        int sincronizados = 0;
        for (OfflineDraftRecord draft : pendentes) {
            try {
                Map<String, Object> diag = null;
                if (draft.diagnosticoJson() != null && !draft.diagnosticoJson().isBlank()) {
                    diag = apiClient.getObjectMapper().readValue(draft.diagnosticoJson(), new TypeReference<>() {});
                }
                ChamadoCreateRequest req = new ChamadoCreateRequest(
                        draft.tipo(),
                        draft.titulo(),
                        draft.descricao(),
                        draft.prioridade(),
                        draft.setorDestinoId(),
                        draft.espacoId(),
                        draft.ativoId(),
                        draft.interditarEspaco(),
                        diag
                );
                apiClient.post("/api/chamados", req, ChamadoDetalheResponse.class);
                remover(draft.id());
                sincronizados++;
            } catch (Exception ex) {
                log.warn("Falha ao sincronizar rascunho #{}: {}", draft.id(), ex.getMessage());
            }
        }
        return sincronizados;
    }
}