package br.com.nexuscorp.server.repository;

import br.com.nexuscorp.shared.dto.AnalyticsContracts.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

@Repository
public class AnalyticsQueryRepository {

    private final JdbcTemplate jdbcTemplate;

    public AnalyticsQueryRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public SlaCsatStats buscarStatsItsm(Instant inicio, Instant fim) {
        String sql = """
                SELECT
                    COUNT(*) AS total_chamados,
                    COUNT(*) FILTER (WHERE status IN ('RESOLVIDO', 'ENCERRADO')) AS total_resolvidos,
                    COUNT(*) FILTER (
                        WHERE status IN ('RESOLVIDO', 'ENCERRADO')
                          AND resolvido_em IS NOT NULL
                          AND resolvido_em <= sla_resolucao_limite
                    ) AS dentro_sla,
                    COALESCE(AVG(csat_nota) FILTER (WHERE csat_nota IS NOT NULL), 0) AS media_csat,
                    COUNT(csat_nota) AS total_csat
                FROM chamados
                WHERE criado_em >= ? AND criado_em <= ?
                """;

        return jdbcTemplate.queryForObject(sql, (rs, rowNum) -> new SlaCsatStats(
                rs.getLong("total_chamados"),
                rs.getLong("total_resolvidos"),
                rs.getLong("dentro_sla"),
                rs.getDouble("media_csat"),
                rs.getLong("total_csat")
        ), Timestamp.from(inicio), Timestamp.from(fim));
    }

    public ReservaTotaisStats buscarTotaisReservas(Instant inicio, Instant fim) {
        String sql = """
                SELECT
                    COUNT(*) AS total_reservas,
                    COUNT(*) FILTER (WHERE status = 'NO_SHOW') AS total_no_shows
                FROM reservas
                WHERE LEAST(inicio, checkin_em) <= ? AND fim >= ?
                """;
        return jdbcTemplate.queryForObject(sql, (rs, rowNum) -> new ReservaTotaisStats(
                rs.getLong("total_reservas"),
                rs.getLong("total_no_shows")
        ), Timestamp.from(fim), Timestamp.from(inicio));
    }

    public List<OcupacaoEspacoMetric> buscarOcupacaoPorEspaco(Instant inicio, Instant fim) {
        long dias = Math.max(1L, Duration.between(inicio, fim).toDays());
        double horasUteisDisponiveis = dias * 10.0; // Base padrão corporativa: 10h/dia útil por espaço

        String sql = """
                SELECT
                    e.id AS espaco_id,
                    e.codigo AS espaco_codigo,
                    e.nome AS espaco_nome,
                    COUNT(r.id) AS total_reservas,
                    COALESCE(SUM(
                        CASE WHEN r.id IS NOT NULL
                             THEN GREATEST(0, EXTRACT(EPOCH FROM (LEAST(r.fim, ?) - GREATEST(LEAST(r.inicio, r.checkin_em), ?))) / 3600.0)
                             ELSE 0
                        END
                    ), 0) AS horas_ocupadas
                FROM espacos e
                LEFT JOIN reservas r
                  ON r.espaco_id = e.id
                 AND r.status IN ('CONFIRMADO', 'EM_USO', 'CONCLUIDO')
                 AND LEAST(r.inicio, r.checkin_em) < ?
                 AND r.fim > ?
                WHERE e.ativo = TRUE
                GROUP BY e.id, e.codigo, e.nome
                ORDER BY horas_ocupadas DESC, e.nome ASC
                """;

        Timestamp tsInicio = Timestamp.from(inicio);
        Timestamp tsFim = Timestamp.from(fim);

        return jdbcTemplate.query(sql, (rs, rowNum) -> {
            double horas = Math.max(0.0, rs.getDouble("horas_ocupadas"));
            double taxa = Math.min(100.0, Math.round((horas / horasUteisDisponiveis) * 10000.0) / 100.0);
            double horasArredondadas = Math.round(horas * 100.0) / 100.0;
            return new OcupacaoEspacoMetric(
                    rs.getLong("espaco_id"),
                    rs.getString("espaco_codigo"),
                    rs.getString("espaco_nome"),
                    rs.getLong("total_reservas"),
                    horasArredondadas,
                    taxa
            );
        }, tsFim, tsInicio, tsFim, tsInicio);
    }

    public List<UsoAtivoMovelMetric> buscarUsoAtivosMoveis(Instant inicio, Instant fim) {
        String sql = """
                SELECT
                    a.id AS ativo_id,
                    a.codigo_patrimonio,
                    a.nome,
                    (SELECT COUNT(*) FROM reserva_ativos_moveis ram
                     WHERE ram.ativo_id = a.id AND ram.inicio >= ? AND ram.inicio <= ?) AS total_reservas,
                    (SELECT COUNT(*) FROM emprestimos_ativos ea
                     WHERE ea.ativo_id = a.id AND ea.retirado_em >= ? AND ea.retirado_em <= ?) AS total_emprestimos
                FROM ativos a
                WHERE a.ativo = TRUE AND a.tipo_mobilidade = 'MOVEL'
                ORDER BY (
                    (SELECT COUNT(*) FROM reserva_ativos_moveis ram WHERE ram.ativo_id = a.id AND ram.inicio >= ? AND ram.inicio <= ?)
                    + (SELECT COUNT(*) FROM emprestimos_ativos ea WHERE ea.ativo_id = a.id AND ea.retirado_em >= ? AND ea.retirado_em <= ?)
                ) DESC, a.nome ASC
                """;

        Timestamp tsInicio = Timestamp.from(inicio);
        Timestamp tsFim = Timestamp.from(fim);

        return jdbcTemplate.query(sql, (rs, rowNum) -> new UsoAtivoMovelMetric(
                rs.getLong("ativo_id"),
                rs.getString("codigo_patrimonio"),
                rs.getString("nome"),
                rs.getLong("total_reservas"),
                rs.getLong("total_emprestimos")
        ), tsInicio, tsFim, tsInicio, tsFim, tsInicio, tsFim, tsInicio, tsFim);
    }

    public List<SaudeAtivoMetric> buscarSaudeAtivosCriticos(int limite) {
        String sql = """
                SELECT id, codigo_patrimonio, nome, estado, online_status, total_incidentes
                FROM ativos
                WHERE ativo = TRUE
                ORDER BY total_incidentes DESC, online_status ASC, nome ASC
                LIMIT ?
                """;
        return jdbcTemplate.query(sql, (rs, rowNum) -> new SaudeAtivoMetric(
                rs.getLong("id"),
                rs.getString("codigo_patrimonio"),
                rs.getString("nome"),
                rs.getString("estado"),
                rs.getBoolean("online_status"),
                rs.getInt("total_incidentes")
        ), limite);
    }

    public record SlaCsatStats(
            long totalChamados,
            long totalResolvidos,
            long dentroSla,
            double mediaCsat,
            long totalCsat
    ) {
    }

    public record ReservaTotaisStats(
            long totalReservas,
            long totalNoShows
    ) {
    }
}