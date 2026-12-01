-- ============================================================================
-- NexusCorp Suite :: Flyway V2 - Seed Inicial de RBAC, SLA e Admin
-- ============================================================================

-- 1. Setores Corporativos Iniciais
INSERT INTO setores (nome, sigla, descricao) VALUES
    ('Tecnologia da Informação', 'TI',        'Infraestrutura, Service Desk, Redes e Sistemas'),
    ('Manutenção Predial',       'MANUT',     'Elétrica, Climatização, Hidráulica e Facilities'),
    ('Administração e Espaços',  'ADM',       'Gestão de Salas, Auditórios e Patrimônio Geral'),
    ('Compras e Suprimentos',    'COMPRAS',   'Aquisição de Insumos e Reposição de Almoxarifado'),
    ('Recepção e Portaria',      'RECEP',     'Controle de Visitantes e Apoio Presencial'),
    ('Diretoria Executiva',      'DIR',       'Gestão Estratégica e Aprovações Superiores')
ON CONFLICT (sigla) DO NOTHING;

-- 2. Permissões Granulares
INSERT INTO permissoes (codigo, descricao, modulo) VALUES
    ('CHAMADO_CRIAR',                'Abrir novos incidentes e requisições',                         'ITSM'),
    ('CHAMADO_TRATAR',               'Assumir e atender chamados do próprio setor',                  'ITSM'),
    ('CHAMADO_TRATAR_GLOBAL',        'Tratar chamados de qualquer setor (ignora trava setorial)',    'ITSM'),
    ('CHAMADO_NOTA_INTERNA',         'Visualizar e registrar notas internas em chamados',            'ITSM'),
    ('CHAMADO_TRANSFERIR',           'Transferir chamados entre setores',                            'ITSM'),
    ('BASE_CONHECIMENTO_GERENCIAR',  'Criar, editar e desativar artigos da Base de Conhecimento',    'ITSM'),
    ('INCIDENTE_MASSIVO_GERENCIAR',  'Ativar e encerrar banners globais de incidente massivo',       'ITSM'),
    ('ATIVO_VISUALIZAR',             'Consultar ficha e histórico de ativos do patrimônio',          'CMDB'),
    ('ATIVO_GERENCIAR',              'Cadastrar ativos, gerar etiquetas QR e termos de cautela',     'CMDB'),
    ('ALMOXARIFADO_GERENCIAR',       'Gerenciar estoque e dar baixa de insumos em chamados',         'CMDB'),
    ('SALA_RESERVAR',                'Consultar disponibilidade e solicitar reservas de espaços',    'IWMS'),
    ('SALA_APROVAR',                 'Aprovar ou recusar solicitações de reserva de espaços',        'IWMS'),
    ('MAPA_EDITAR',                  'Editar plantas baixas e posicionamento de salas no mapa',      'IWMS'),
    ('VISITANTE_RECEPCAO',           'Visualizar lista de visitantes e confirmar chegadas',          'IWMS'),
    ('USUARIO_GERENCIAR',            'Gerenciar usuários, setores, cargos e sobrescritas RBAC',      'GOVERNANCA'),
    ('RELATORIO_VER',                'Acessar dashboard analítico e exportar relatórios PDF/Excel',  'ANALYTICS'),
    ('AUDITORIA_VER',                'Consultar trilha de auditoria imutável (Audit Log)',           'GOVERNANCA')
ON CONFLICT (codigo) DO NOTHING;

-- 3. Cargos (Roles)
INSERT INTO cargos (nome, descricao) VALUES
    ('ADMIN',        'Administrador Geral com acesso total à plataforma'),
    ('TECNICO_TI',   'Analista/Técnico de TI com atuação em Service Desk, CMDB e Almoxarifado'),
    ('MANUTENCAO',   'Técnico de Manutenção Predial e Facilities'),
    ('GESTOR',       'Gestor de Equipe com poder de aprovação de reservas e relatórios'),
    ('RECEPCAO',     'Operador de Recepção e controle de visitantes'),
    ('COMPRAS',      'Analista de Compras e reposição de insumos'),
    ('COLABORADOR',  'Colaborador padrão com abertura de chamados e reserva de espaços')
ON CONFLICT (nome) DO NOTHING;

-- 4. Matriz Cargo -> Permissões
-- ADMIN: todas as permissões
INSERT INTO cargo_permissoes (cargo_id, permissao_id)
SELECT c.id, p.id
FROM cargos c
CROSS JOIN permissoes p
WHERE c.nome = 'ADMIN'
ON CONFLICT DO NOTHING;

-- TECNICO_TI
INSERT INTO cargo_permissoes (cargo_id, permissao_id)
SELECT c.id, p.id
FROM cargos c
JOIN permissoes p ON p.codigo IN (
    'CHAMADO_CRIAR', 'CHAMADO_TRATAR', 'CHAMADO_NOTA_INTERNA', 'CHAMADO_TRANSFERIR',
    'BASE_CONHECIMENTO_GERENCIAR', 'INCIDENTE_MASSIVO_GERENCIAR',
    'ATIVO_VISUALIZAR', 'ATIVO_GERENCIAR', 'ALMOXARIFADO_GERENCIAR',
    'SALA_RESERVAR', 'RELATORIO_VER'
)
WHERE c.nome = 'TECNICO_TI'
ON CONFLICT DO NOTHING;

-- MANUTENCAO
INSERT INTO cargo_permissoes (cargo_id, permissao_id)
SELECT c.id, p.id
FROM cargos c
JOIN permissoes p ON p.codigo IN (
    'CHAMADO_CRIAR', 'CHAMADO_TRATAR', 'CHAMADO_NOTA_INTERNA', 'CHAMADO_TRANSFERIR',
    'ATIVO_VISUALIZAR', 'ATIVO_GERENCIAR', 'ALMOXARIFADO_GERENCIAR', 'SALA_RESERVAR'
)
WHERE c.nome = 'MANUTENCAO'
ON CONFLICT DO NOTHING;

-- GESTOR
INSERT INTO cargo_permissoes (cargo_id, permissao_id)
SELECT c.id, p.id
FROM cargos c
JOIN permissoes p ON p.codigo IN (
    'CHAMADO_CRIAR', 'ATIVO_VISUALIZAR', 'SALA_RESERVAR', 'SALA_APROVAR', 'RELATORIO_VER'
)
WHERE c.nome = 'GESTOR'
ON CONFLICT DO NOTHING;

-- RECEPCAO
INSERT INTO cargo_permissoes (cargo_id, permissao_id)
SELECT c.id, p.id
FROM cargos c
JOIN permissoes p ON p.codigo IN (
    'CHAMADO_CRIAR', 'ATIVO_VISUALIZAR', 'SALA_RESERVAR', 'VISITANTE_RECEPCAO'
)
WHERE c.nome = 'RECEPCAO'
ON CONFLICT DO NOTHING;

-- COMPRAS
INSERT INTO cargo_permissoes (cargo_id, permissao_id)
SELECT c.id, p.id
FROM cargos c
JOIN permissoes p ON p.codigo IN (
    'CHAMADO_CRIAR', 'CHAMADO_TRATAR', 'CHAMADO_NOTA_INTERNA',
    'ALMOXARIFADO_GERENCIAR', 'SALA_RESERVAR'
)
WHERE c.nome = 'COMPRAS'
ON CONFLICT DO NOTHING;

-- COLABORADOR
INSERT INTO cargo_permissoes (cargo_id, permissao_id)
SELECT c.id, p.id
FROM cargos c
JOIN permissoes p ON p.codigo IN (
    'CHAMADO_CRIAR', 'ATIVO_VISUALIZAR', 'SALA_RESERVAR'
)
WHERE c.nome = 'COLABORADOR'
ON CONFLICT DO NOTHING;

-- 5. Políticas de SLA Padrão
INSERT INTO sla_politicas (prioridade, tempo_inicio_minutos, tempo_resolucao_minutos, descricao) VALUES
    ('CRITICA', 15,  240,  'Indisponibilidade total ou impacto em múltiplos usuários (4h)'),
    ('ALTA',    30,  480,  'Serviço degradado ou bloqueio de atividade crítica (8h)'),
    ('MEDIA',   120, 1440, 'Incidente pontual com contorno disponível (24h)'),
    ('BAIXA',   240, 2880, 'Requisição de rotina ou melhoria sem urgência (48h)')
ON CONFLICT (prioridade) DO NOTHING;

-- 6. Usuário Administrador Inicial (login: admin | senha inicial: Admin@123)
INSERT INTO usuarios (
    nome, email, login, senha_hash, matricula, setor_id, cargo_id, tema_preferido, ativo
) VALUES (
    'Administrador NexusCorp',
    'admin@nexuscorp.local',
    'admin',
    crypt('Admin@123', gen_salt('bf', 12)),
    'NX-0001',
    (SELECT id FROM setores WHERE sigla = 'TI'),
    (SELECT id FROM cargos  WHERE nome  = 'ADMIN'),
    'PRIMER_DARK',
    TRUE
)
ON CONFLICT (login) DO NOTHING;