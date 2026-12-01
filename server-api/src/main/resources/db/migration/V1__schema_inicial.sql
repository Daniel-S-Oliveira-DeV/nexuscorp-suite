-- ============================================================================
-- NexusCorp Suite :: Flyway V1 - Schema Inicial Completo (PostgreSQL 16)
-- Módulos: A (Identidade/RBAC/Auditoria), B (CMDB/Almoxarifado),
--          C (ITSM/SLA/KB), D (IWMS/Espaços/Reservas/Aprovações)
-- ============================================================================

CREATE EXTENSION IF NOT EXISTS btree_gist;
CREATE EXTENSION IF NOT EXISTS pgcrypto;

-- ============================================================================
-- MÓDULO A: IDENTIDADE, SEGURANÇA, RBAC E GOVERNANÇA
-- ============================================================================

CREATE TABLE setores (
    id              BIGSERIAL       PRIMARY KEY,
    nome            VARCHAR(100)    NOT NULL UNIQUE,
    sigla           VARCHAR(20)     NOT NULL UNIQUE,
    descricao       TEXT,
    ativo           BOOLEAN         NOT NULL DEFAULT TRUE,
    criado_em       TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    atualizado_em   TIMESTAMPTZ     NOT NULL DEFAULT NOW()
);

CREATE TABLE permissoes (
    id              BIGSERIAL       PRIMARY KEY,
    codigo          VARCHAR(80)     NOT NULL UNIQUE,
    descricao       VARCHAR(255)    NOT NULL,
    modulo          VARCHAR(40)     NOT NULL
);

CREATE TABLE cargos (
    id              BIGSERIAL       PRIMARY KEY,
    nome            VARCHAR(80)     NOT NULL UNIQUE,
    descricao       VARCHAR(255),
    ativo           BOOLEAN         NOT NULL DEFAULT TRUE,
    criado_em       TIMESTAMPTZ     NOT NULL DEFAULT NOW()
);

CREATE TABLE cargo_permissoes (
    cargo_id        BIGINT          NOT NULL REFERENCES cargos(id),
    permissao_id    BIGINT          NOT NULL REFERENCES permissoes(id),
    PRIMARY KEY (cargo_id, permissao_id)
);

CREATE TABLE usuarios (
    id                  BIGSERIAL       PRIMARY KEY,
    nome                VARCHAR(150)    NOT NULL,
    email               VARCHAR(150)    NOT NULL UNIQUE,
    login               VARCHAR(80)     NOT NULL UNIQUE,
    senha_hash          VARCHAR(255)    NOT NULL,
    matricula           VARCHAR(40)     UNIQUE,
    telefone            VARCHAR(30),
    setor_id            BIGINT          NOT NULL REFERENCES setores(id),
    cargo_id            BIGINT          NOT NULL REFERENCES cargos(id),
    gestor_id           BIGINT          REFERENCES usuarios(id),
    substituto_id       BIGINT          REFERENCES usuarios(id),
    delegacao_inicio    TIMESTAMPTZ,
    delegacao_fim       TIMESTAMPTZ,
    tema_preferido      VARCHAR(20)     NOT NULL DEFAULT 'PRIMER_LIGHT',
    ativo               BOOLEAN         NOT NULL DEFAULT TRUE,
    ultimo_login_em     TIMESTAMPTZ,
    criado_em           TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    atualizado_em       TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_usuario_delegacao_periodo
        CHECK (delegacao_inicio IS NULL OR delegacao_fim IS NULL OR delegacao_fim > delegacao_inicio),
    CONSTRAINT chk_usuario_substituto_diferente
        CHECK (substituto_id IS NULL OR substituto_id <> id),
    CONSTRAINT chk_usuario_gestor_diferente
        CHECK (gestor_id IS NULL OR gestor_id <> id)
);

CREATE TABLE usuario_permissoes_override (
    usuario_id          BIGINT          NOT NULL REFERENCES usuarios(id),
    permissao_id        BIGINT          NOT NULL REFERENCES permissoes(id),
    tipo                VARCHAR(10)     NOT NULL CHECK (tipo IN ('GRANT', 'REVOKE')),
    concedido_por_id    BIGINT          REFERENCES usuarios(id),
    motivo              VARCHAR(255),
    criado_em           TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    PRIMARY KEY (usuario_id, permissao_id)
);

CREATE TABLE refresh_tokens (
    id                  UUID            PRIMARY KEY DEFAULT gen_random_uuid(),
    usuario_id          BIGINT          NOT NULL REFERENCES usuarios(id),
    token_hash          VARCHAR(255)    NOT NULL UNIQUE,
    familia_token       UUID            NOT NULL,
    ip_origem           VARCHAR(64),
    user_agent          VARCHAR(255),
    expira_em           TIMESTAMPTZ     NOT NULL,
    revogado            BOOLEAN         NOT NULL DEFAULT FALSE,
    substituido_por_id  UUID            REFERENCES refresh_tokens(id),
    criado_em           TIMESTAMPTZ     NOT NULL DEFAULT NOW()
);

CREATE TABLE audit_logs (
    id                      BIGSERIAL       PRIMARY KEY,
    usuario_id              BIGINT          REFERENCES usuarios(id),
    usuario_login           VARCHAR(80),
    ip_origem               VARCHAR(64),
    acao                    VARCHAR(60)     NOT NULL,
    entidade                VARCHAR(80)     NOT NULL,
    entidade_id             VARCHAR(80)     NOT NULL,
    estado_anterior_json    JSONB,
    estado_novo_json        JSONB,
    criado_em               TIMESTAMPTZ     NOT NULL DEFAULT NOW()
);

-- ============================================================================
-- MÓDULO D (ESTRUTURA ESPACIAL): PLANTAS BAIXAS E ESPAÇOS
-- ============================================================================

CREATE TABLE plantas_baixas (
    id              BIGSERIAL       PRIMARY KEY,
    nome            VARCHAR(120)    NOT NULL,
    bloco           VARCHAR(60)     NOT NULL,
    andar           VARCHAR(40)     NOT NULL,
    imagem_path     VARCHAR(500),
    largura_px      INTEGER         NOT NULL DEFAULT 1200 CHECK (largura_px > 0),
    altura_px       INTEGER         NOT NULL DEFAULT 800  CHECK (altura_px > 0),
    ativo           BOOLEAN         NOT NULL DEFAULT TRUE,
    criado_em       TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_planta_bloco_andar_nome UNIQUE (bloco, andar, nome)
);

CREATE TABLE espacos (
    id                      BIGSERIAL           PRIMARY KEY,
    planta_id               BIGINT              REFERENCES plantas_baixas(id),
    codigo                  VARCHAR(40)         NOT NULL UNIQUE,
    codigo_qr               UUID                NOT NULL UNIQUE DEFAULT gen_random_uuid(),
    nome                    VARCHAR(120)        NOT NULL,
    tipo                    VARCHAR(40)         NOT NULL,
    capacidade              INTEGER             NOT NULL DEFAULT 1 CHECK (capacidade > 0),
    pos_x                   DOUBLE PRECISION    NOT NULL DEFAULT 0,
    pos_y                   DOUBLE PRECISION    NOT NULL DEFAULT 0,
    largura                 DOUBLE PRECISION    NOT NULL DEFAULT 120 CHECK (largura > 0),
    altura                  DOUBLE PRECISION    NOT NULL DEFAULT 80  CHECK (altura > 0),
    exige_aprovacao         BOOLEAN             NOT NULL DEFAULT FALSE,
    tipo_aprovacao          VARCHAR(30)         NOT NULL DEFAULT 'LIVRE'
        CHECK (tipo_aprovacao IN ('LIVRE', 'GESTOR_SOLICITANTE', 'SETOR_RESPONSAVEL', 'CARGO_ESPECIFICO')),
    setor_aprovador_id      BIGINT              REFERENCES setores(id),
    cargo_aprovador_id      BIGINT              REFERENCES cargos(id),
    antecedencia_max_dias   INTEGER             NOT NULL DEFAULT 30 CHECK (antecedencia_max_dias > 0),
    interditado             BOOLEAN             NOT NULL DEFAULT FALSE,
    motivo_interdicao       TEXT,
    recursos_fixos_tags     TEXT[]              NOT NULL DEFAULT '{}',
    ativo                   BOOLEAN             NOT NULL DEFAULT TRUE,
    criado_em               TIMESTAMPTZ         NOT NULL DEFAULT NOW(),
    atualizado_em           TIMESTAMPTZ         NOT NULL DEFAULT NOW()
);

-- ============================================================================
-- MÓDULO B: CMDB, PATRIMÔNIO, ALMOXARIFADO E MANUTENÇÃO PREVENTIVA
-- ============================================================================

CREATE TABLE ativos (
    id                          BIGSERIAL       PRIMARY KEY,
    codigo_patrimonio           VARCHAR(60)     NOT NULL UNIQUE,
    codigo_qr                   UUID            NOT NULL UNIQUE DEFAULT gen_random_uuid(),
    nome                        VARCHAR(150)    NOT NULL,
    categoria                   VARCHAR(60)     NOT NULL,
    tipo_mobilidade             VARCHAR(20)     NOT NULL CHECK (tipo_mobilidade IN ('FIXO', 'MOVEL')),
    marca                       VARCHAR(80),
    modelo                      VARCHAR(100),
    numero_serie                VARCHAR(100),
    ip_fixo                     VARCHAR(45),
    porta_monitoramento         INTEGER         CHECK (porta_monitoramento IS NULL OR porta_monitoramento BETWEEN 1 AND 65535),
    online_status               BOOLEAN         NOT NULL DEFAULT TRUE,
    falhas_ping_consecutivas    INTEGER         NOT NULL DEFAULT 0 CHECK (falhas_ping_consecutivas >= 0),
    ultimo_ping_em              TIMESTAMPTZ,
    estado                      VARCHAR(25)     NOT NULL DEFAULT 'OPERACIONAL'
        CHECK (estado IN ('OPERACIONAL', 'EM_MANUTENCAO', 'BAIXADO')),
    espaco_id                   BIGINT          REFERENCES espacos(id),
    setor_responsavel_id        BIGINT          REFERENCES setores(id),
    total_incidentes            INTEGER         NOT NULL DEFAULT 0 CHECK (total_incidentes >= 0),
    data_aquisicao              DATE,
    observacoes                 TEXT,
    ativo                       BOOLEAN         NOT NULL DEFAULT TRUE,
    criado_em                   TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    atualizado_em               TIMESTAMPTZ     NOT NULL DEFAULT NOW()
);

CREATE TABLE insumos_almoxarifado (
    id                          BIGSERIAL       PRIMARY KEY,
    codigo_sku                  VARCHAR(50)     NOT NULL UNIQUE,
    nome                        VARCHAR(150)    NOT NULL,
    categoria                   VARCHAR(60)     NOT NULL,
    unidade_medida              VARCHAR(20)     NOT NULL DEFAULT 'UN',
    quantidade_atual            INTEGER         NOT NULL DEFAULT 0 CHECK (quantidade_atual >= 0),
    estoque_minimo              INTEGER         NOT NULL DEFAULT 5 CHECK (estoque_minimo >= 0),
    requisicao_compras_aberta   BOOLEAN         NOT NULL DEFAULT FALSE,
    ativo                       BOOLEAN         NOT NULL DEFAULT TRUE,
    atualizado_em               TIMESTAMPTZ     NOT NULL DEFAULT NOW()
);

CREATE TABLE planos_manutencao_preventiva (
    id                          BIGSERIAL       PRIMARY KEY,
    titulo                      VARCHAR(150)    NOT NULL,
    descricao                   TEXT            NOT NULL,
    ativo_id                    BIGINT          REFERENCES ativos(id),
    espaco_id                   BIGINT          REFERENCES espacos(id),
    setor_destino_id            BIGINT          NOT NULL REFERENCES setores(id),
    periodicidade_dias          INTEGER         NOT NULL CHECK (periodicidade_dias > 0),
    antecedencia_alerta_dias    INTEGER         NOT NULL DEFAULT 7 CHECK (antecedencia_alerta_dias >= 0),
    proxima_execucao            DATE            NOT NULL,
    ultima_geracao_em           TIMESTAMPTZ,
    ativo                       BOOLEAN         NOT NULL DEFAULT TRUE,
    CONSTRAINT chk_preventiva_alvo CHECK (ativo_id IS NOT NULL OR espaco_id IS NOT NULL)
);

-- ============================================================================
-- MÓDULO C: ITSM (SERVICE DESK, SLA, BASE DE CONHECIMENTO, INCIDENTE MASSIVO)
-- ============================================================================

CREATE SEQUENCE chamados_codigo_seq START WITH 1 INCREMENT BY 1;

CREATE TABLE sla_politicas (
    id                      BIGSERIAL       PRIMARY KEY,
    prioridade              VARCHAR(20)     NOT NULL UNIQUE
        CHECK (prioridade IN ('BAIXA', 'MEDIA', 'ALTA', 'CRITICA')),
    tempo_inicio_minutos    INTEGER         NOT NULL CHECK (tempo_inicio_minutos > 0),
    tempo_resolucao_minutos INTEGER         NOT NULL CHECK (tempo_resolucao_minutos > 0),
    descricao               VARCHAR(255)
);

CREATE TABLE chamados (
    id                          BIGSERIAL       PRIMARY KEY,
    codigo                      VARCHAR(20)     NOT NULL UNIQUE,
    tipo                        VARCHAR(20)     NOT NULL CHECK (tipo IN ('INCIDENTE', 'REQUISICAO')),
    titulo                      VARCHAR(200)    NOT NULL,
    descricao                   TEXT            NOT NULL,
    prioridade                  VARCHAR(20)     NOT NULL DEFAULT 'MEDIA'
        CHECK (prioridade IN ('BAIXA', 'MEDIA', 'ALTA', 'CRITICA')),
    status                      VARCHAR(30)     NOT NULL DEFAULT 'ABERTO'
        CHECK (status IN ('ABERTO', 'EM_ATENDIMENTO', 'AGUARDANDO_SOLICITANTE', 'RESOLVIDO', 'ENCERRADO', 'CANCELADO')),
    solicitante_id              BIGINT          NOT NULL REFERENCES usuarios(id),
    responsavel_id              BIGINT          REFERENCES usuarios(id),
    setor_destino_id            BIGINT          NOT NULL REFERENCES setores(id),
    espaco_id                   BIGINT          REFERENCES espacos(id),
    ativo_id                    BIGINT          REFERENCES ativos(id),
    interditar_espaco           BOOLEAN         NOT NULL DEFAULT FALSE,
    origem                      VARCHAR(30)     NOT NULL DEFAULT 'MANUAL'
        CHECK (origem IN ('MANUAL', 'PREVENTIVA', 'WATCHDOG', 'VISTORIA', 'APOIO_RESERVA', 'ALMOXARIFADO')),
    diagnostico_pc_json         JSONB,
    sla_inicio_limite           TIMESTAMPTZ     NOT NULL,
    sla_resolucao_limite        TIMESTAMPTZ     NOT NULL,
    sla_pausado_em              TIMESTAMPTZ,
    sla_total_pausado_segundos  BIGINT          NOT NULL DEFAULT 0 CHECK (sla_total_pausado_segundos >= 0),
    primeiro_atendimento_em     TIMESTAMPTZ,
    resolvido_em                TIMESTAMPTZ,
    encerrado_em                TIMESTAMPTZ,
    csat_nota                   SMALLINT        CHECK (csat_nota IS NULL OR csat_nota BETWEEN 1 AND 5),
    csat_comentario             TEXT,
    criado_em                   TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    atualizado_em               TIMESTAMPTZ     NOT NULL DEFAULT NOW()
);

CREATE TABLE chamado_interacoes (
    id              BIGSERIAL       PRIMARY KEY,
    chamado_id      BIGINT          NOT NULL REFERENCES chamados(id),
    autor_id        BIGINT          REFERENCES usuarios(id),
    tipo            VARCHAR(25)     NOT NULL
        CHECK (tipo IN ('COMENTARIO_PUBLICO', 'NOTA_INTERNA', 'SISTEMA', 'TRANSFERENCIA_SETOR')),
    conteudo        TEXT            NOT NULL,
    criado_em       TIMESTAMPTZ     NOT NULL DEFAULT NOW()
);

CREATE TABLE chamado_anexos (
    id              BIGSERIAL       PRIMARY KEY,
    chamado_id      BIGINT          NOT NULL REFERENCES chamados(id),
    interacao_id    BIGINT          REFERENCES chamado_interacoes(id),
    nome_original   VARCHAR(255)    NOT NULL,
    caminho_storage VARCHAR(500)    NOT NULL,
    content_type    VARCHAR(120)    NOT NULL,
    tamanho_bytes   BIGINT          NOT NULL CHECK (tamanho_bytes >= 0),
    enviado_por_id  BIGINT          NOT NULL REFERENCES usuarios(id),
    criado_em       TIMESTAMPTZ     NOT NULL DEFAULT NOW()
);

CREATE TABLE chamado_movimentacoes_insumo (
    id              BIGSERIAL       PRIMARY KEY,
    chamado_id      BIGINT          NOT NULL REFERENCES chamados(id),
    insumo_id       BIGINT          NOT NULL REFERENCES insumos_almoxarifado(id),
    quantidade      INTEGER         NOT NULL CHECK (quantidade > 0),
    tecnico_id      BIGINT          NOT NULL REFERENCES usuarios(id),
    criado_em       TIMESTAMPTZ     NOT NULL DEFAULT NOW()
);

CREATE TABLE macros_resposta (
    id              BIGSERIAL       PRIMARY KEY,
    titulo          VARCHAR(120)    NOT NULL,
    atalho          VARCHAR(40)     UNIQUE,
    conteudo        TEXT            NOT NULL,
    setor_id        BIGINT          REFERENCES setores(id),
    ativo           BOOLEAN         NOT NULL DEFAULT TRUE
);

CREATE TABLE base_conhecimento_artigos (
    id              BIGSERIAL       PRIMARY KEY,
    titulo          VARCHAR(200)    NOT NULL,
    resumo          VARCHAR(400),
    conteudo        TEXT            NOT NULL,
    palavras_chave  TEXT[]          NOT NULL DEFAULT '{}',
    setor_id        BIGINT          REFERENCES setores(id),
    autor_id        BIGINT          NOT NULL REFERENCES usuarios(id),
    visualizacoes   INTEGER         NOT NULL DEFAULT 0 CHECK (visualizacoes >= 0),
    votos_uteis     INTEGER         NOT NULL DEFAULT 0 CHECK (votos_uteis >= 0),
    ativo           BOOLEAN         NOT NULL DEFAULT TRUE,
    criado_em       TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    atualizado_em   TIMESTAMPTZ     NOT NULL DEFAULT NOW()
);

CREATE TABLE incidentes_massivos (
    id                  BIGSERIAL       PRIMARY KEY,
    titulo              VARCHAR(180)    NOT NULL,
    mensagem            TEXT            NOT NULL,
    severidade          VARCHAR(20)     NOT NULL DEFAULT 'ALTA'
        CHECK (severidade IN ('INFO', 'ALERTA', 'ALTA', 'CRITICA')),
    ativo               BOOLEAN         NOT NULL DEFAULT TRUE,
    criado_por_id       BIGINT          NOT NULL REFERENCES usuarios(id),
    resolvido_por_id    BIGINT          REFERENCES usuarios(id),
    criado_em           TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    resolvido_em        TIMESTAMPTZ
);

CREATE TABLE incidente_massivo_afetados (
    incidente_id    BIGINT          NOT NULL REFERENCES incidentes_massivos(id),
    usuario_id      BIGINT          NOT NULL REFERENCES usuarios(id),
    reportado_em    TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    PRIMARY KEY (incidente_id, usuario_id)
);

-- ============================================================================
-- MÓDULO D (OPERACIONAL): RESERVAS, RECORRÊNCIA, CHECK-IN, WAITLIST, VISITANTES
-- ============================================================================

CREATE SEQUENCE reservas_codigo_seq START WITH 1 INCREMENT BY 1;

CREATE TABLE reservas (
    id                      BIGSERIAL       PRIMARY KEY,
    codigo                  VARCHAR(25)     NOT NULL UNIQUE,
    serie_recorrencia_id    UUID,
    espaco_id               BIGINT          NOT NULL REFERENCES espacos(id),
    solicitante_id          BIGINT          NOT NULL REFERENCES usuarios(id),
    aprovador_designado_id  BIGINT          REFERENCES usuarios(id),
    aprovado_por_id         BIGINT          REFERENCES usuarios(id),
    titulo                  VARCHAR(180)    NOT NULL,
    descricao               TEXT,
    qtd_participantes       INTEGER         NOT NULL DEFAULT 1 CHECK (qtd_participantes > 0),
    inicio                  TIMESTAMPTZ     NOT NULL,
    fim                     TIMESTAMPTZ     NOT NULL,
    status                  VARCHAR(30)     NOT NULL DEFAULT 'CONFIRMADO'
        CHECK (status IN ('PENDENTE_APROVACAO', 'CONFIRMADO', 'EM_USO', 'CONCLUIDO', 'RECUSADO', 'CANCELADO', 'NO_SHOW')),
    justificativa_decisao   TEXT,
    checkin_em              TIMESTAMPTZ,
    checkout_em             TIMESTAMPTZ,
    decidido_em             TIMESTAMPTZ,
    criado_em               TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    atualizado_em           TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_reserva_periodo_valido CHECK (fim > inicio),
    CONSTRAINT excl_reservas_conflito_horario
        EXCLUDE USING gist (
            espaco_id WITH =,
            tstzrange(inicio, fim, '[)') WITH &&
        )
        WHERE (status IN ('PENDENTE_APROVACAO', 'CONFIRMADO', 'EM_USO'))
);

CREATE TABLE reserva_ativos_moveis (
    id              BIGSERIAL       PRIMARY KEY,
    reserva_id      BIGINT          NOT NULL REFERENCES reservas(id),
    ativo_id        BIGINT          NOT NULL REFERENCES ativos(id),
    inicio          TIMESTAMPTZ     NOT NULL,
    fim             TIMESTAMPTZ     NOT NULL,
    ativo_reserva   BOOLEAN         NOT NULL DEFAULT TRUE,
    CONSTRAINT chk_reserva_ativo_periodo CHECK (fim > inicio),
    CONSTRAINT uq_reserva_ativo UNIQUE (reserva_id, ativo_id),
    CONSTRAINT excl_reserva_ativo_movel_conflito
        EXCLUDE USING gist (
            ativo_id WITH =,
            tstzrange(inicio, fim, '[)') WITH &&
        )
        WHERE (ativo_reserva = TRUE)
);

CREATE TABLE emprestimos_ativos (
    id                          BIGSERIAL       PRIMARY KEY,
    codigo_termo                VARCHAR(40)     NOT NULL UNIQUE,
    ativo_id                    BIGINT          NOT NULL REFERENCES ativos(id),
    usuario_solicitante_id      BIGINT          NOT NULL REFERENCES usuarios(id),
    usuario_entrega_id          BIGINT          NOT NULL REFERENCES usuarios(id),
    usuario_recebimento_id      BIGINT          REFERENCES usuarios(id),
    reserva_id                  BIGINT          REFERENCES reservas(id),
    retirado_em                 TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    previsto_devolucao_em       TIMESTAMPTZ     NOT NULL,
    devolvido_em                TIMESTAMPTZ,
    status                      VARCHAR(25)     NOT NULL DEFAULT 'EM_POSSE'
        CHECK (status IN ('EM_POSSE', 'ATRASADO', 'DEVOLVIDO', 'EXTRAVIADO')),
    checklist_retirada_json     JSONB           NOT NULL DEFAULT '[]'::jsonb,
    checklist_devolucao_json    JSONB,
    alerta_atraso_enviado       BOOLEAN         NOT NULL DEFAULT FALSE,
    observacoes                 TEXT,
    CONSTRAINT chk_emprestimo_devolucao CHECK (previsto_devolucao_em >= retirado_em)
);

CREATE TABLE reserva_servicos_apoio (
    id                      BIGSERIAL       PRIMARY KEY,
    reserva_id              BIGINT          NOT NULL REFERENCES reservas(id),
    tipo_servico            VARCHAR(50)     NOT NULL,
    setor_responsavel_id    BIGINT          NOT NULL REFERENCES setores(id),
    observacoes             TEXT,
    chamado_gerado_id       BIGINT          REFERENCES chamados(id)
);

CREATE TABLE reserva_vistorias (
    id                  BIGSERIAL       PRIMARY KEY,
    reserva_id          BIGINT          NOT NULL REFERENCES reservas(id),
    momento             VARCHAR(15)     NOT NULL CHECK (momento IN ('CHECKIN', 'CHECKOUT')),
    realizado_por_id    BIGINT          NOT NULL REFERENCES usuarios(id),
    itens_json          JSONB           NOT NULL,
    possui_avaria       BOOLEAN         NOT NULL DEFAULT FALSE,
    chamado_gerado_id   BIGINT          REFERENCES chamados(id),
    criado_em           TIMESTAMPTZ     NOT NULL DEFAULT NOW()
);

CREATE TABLE fila_espera_espacos (
    id                  BIGSERIAL       PRIMARY KEY,
    espaco_id           BIGINT          NOT NULL REFERENCES espacos(id),
    usuario_id          BIGINT          NOT NULL REFERENCES usuarios(id),
    inicio_desejado     TIMESTAMPTZ     NOT NULL,
    fim_desejado        TIMESTAMPTZ     NOT NULL,
    status              VARCHAR(25)     NOT NULL DEFAULT 'AGUARDANDO'
        CHECK (status IN ('AGUARDANDO', 'NOTIFICADO', 'CONVERTIDO', 'EXPIRADO', 'CANCELADO')),
    notificado_em       TIMESTAMPTZ,
    criado_em           TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_waitlist_periodo CHECK (fim_desejado > inicio_desejado)
);

CREATE TABLE reserva_visitantes (
    id                  BIGSERIAL       PRIMARY KEY,
    reserva_id          BIGINT          NOT NULL REFERENCES reservas(id),
    nome_completo       VARCHAR(150)    NOT NULL,
    documento           VARCHAR(40)     NOT NULL,
    empresa             VARCHAR(120),
    email               VARCHAR(150),
    status              VARCHAR(25)     NOT NULL DEFAULT 'PRE_CADASTRADO'
        CHECK (status IN ('PRE_CADASTRADO', 'CHEGOU', 'SAIDA_REGISTRADA', 'AUSENTE')),
    chegada_em          TIMESTAMPTZ,
    recepcionista_id    BIGINT          REFERENCES usuarios(id),
    criado_em           TIMESTAMPTZ     NOT NULL DEFAULT NOW()
);

-- ============================================================================
-- ÍNDICES DE PERFORMANCE E OPERAÇÃO EM TEMPO REAL
-- ============================================================================

-- Segurança & Auditoria
CREATE INDEX idx_usuarios_setor ON usuarios(setor_id) WHERE ativo = TRUE;
CREATE INDEX idx_usuarios_gestor ON usuarios(gestor_id) WHERE gestor_id IS NOT NULL;
CREATE INDEX idx_refresh_tokens_usuario ON refresh_tokens(usuario_id) WHERE revogado = FALSE;
CREATE INDEX idx_refresh_tokens_familia ON refresh_tokens(familia_token);
CREATE INDEX idx_audit_logs_entidade ON audit_logs(entidade, entidade_id, criado_em DESC);
CREATE INDEX idx_audit_logs_usuario ON audit_logs(usuario_id, criado_em DESC);

-- CMDB & Watchdog
CREATE INDEX idx_ativos_espaco ON ativos(espaco_id) WHERE ativo = TRUE;
CREATE INDEX idx_ativos_watchdog ON ativos(ip_fixo) WHERE ativo = TRUE AND ip_fixo IS NOT NULL AND estado <> 'BAIXADO';
CREATE INDEX idx_emprestimos_atraso ON emprestimos_ativos(previsto_devolucao_em) WHERE status IN ('EM_POSSE', 'ATRASADO');
CREATE INDEX idx_preventiva_proxima ON planos_manutencao_preventiva(proxima_execucao) WHERE ativo = TRUE;

-- ITSM & Filas
CREATE INDEX idx_chamados_fila_setor ON chamados(setor_destino_id, status, prioridade);
CREATE INDEX idx_chamados_responsavel ON chamados(responsavel_id, status);
CREATE INDEX idx_chamados_solicitante ON chamados(solicitante_id, criado_em DESC);
CREATE INDEX idx_chamados_auto_fechamento ON chamados(resolvido_em) WHERE status = 'RESOLVIDO';
CREATE INDEX idx_chamados_interdicao ON chamados(espaco_id) WHERE interditar_espaco = TRUE AND status NOT IN ('RESOLVIDO', 'ENCERRADO', 'CANCELADO');
CREATE INDEX idx_chamado_interacoes_timeline ON chamado_interacoes(chamado_id, criado_em ASC);

-- Base de Conhecimento (Busca Full-Text em Português)
CREATE INDEX idx_kb_fts_pt ON base_conhecimento_artigos
    USING gin (to_tsvector('portuguese', titulo || ' ' || COALESCE(resumo, '') || ' ' || conteudo))
    WHERE ativo = TRUE;

-- IWMS, Filtros por Requisitos & Jobs Agendados
CREATE INDEX idx_espacos_planta ON espacos(planta_id) WHERE ativo = TRUE;
CREATE INDEX idx_espacos_tags_gin ON espacos USING gin (recursos_fixos_tags);
CREATE INDEX idx_reservas_status_inicio ON reservas(status, inicio);
CREATE INDEX idx_reservas_aprovador_pendente ON reservas(aprovador_designado_id) WHERE status = 'PENDENTE_APROVACAO';
CREATE INDEX idx_reservas_serie ON reservas(serie_recorrencia_id) WHERE serie_recorrencia_id IS NOT NULL;
CREATE INDEX idx_waitlist_ativa ON fila_espera_espacos(espaco_id, inicio_desejado, fim_desejado) WHERE status = 'AGUARDANDO';
CREATE INDEX idx_visitantes_reserva ON reserva_visitantes(reserva_id, status);