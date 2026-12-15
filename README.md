# NexusCorp Suite

![Java](https://img.shields.io/badge/Java-21%20LTS-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.4-6DB33F?style=for-the-badge&logo=springboot&logoColor=white)
![JavaFX](https://img.shields.io/badge/JavaFX-21-007396?style=for-the-badge&logo=java&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-4169E1?style=for-the-badge&logo=postgresql&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-Compose-2496ED?style=for-the-badge&logo=docker&logoColor=white)
![Versão](https://img.shields.io/badge/Release-v0.6.0--desktop--itsm-blue?style=for-the-badge)

Suíte corporativa cliente-servidor **100% em Java 21 LTS** projetada para redes locais (intranet) e ambientes corporativos, integrando em uma única plataforma três pilares operacionais:

- **ITSM & Base de Conhecimento:** Central de chamados com SLA automático/pausável, sigilo de notas internas, diagnóstico de hardware via OSHI, captura de tela anotada, resiliência offline em SQLite e busca Full-Text em português.
- **CMDB & Almoxarifado:** Gestão de patrimônio fixo/móvel, leitor USB/QR, etiquetas e Termos de Cautela em PDF, Ping Watchdog e estoque de insumos integrado aos chamados.
- **IWMS & Analytics:** Mapeamento de plantas baixas em 4 cores, grade matricial, reservas recorrentes com resolução parcial de conflitos, aprovação hierárquica com Modo Férias, portaria de visitantes e exportação de relatórios em PDF e Excel.

---

## Arquitetura (Monorepo Multi-Módulo Maven)

O projeto adota uma arquitetura modular para compartilhar contratos tipados entre o servidor e o aplicativo desktop nativo:

```text
nexuscorp-suite/
├── shared-dto/       # Contratos compartilhados (Java Records, Enums, validações e payloads WebSocket)
├── server-api/       # Backend REST + WebSocket (STOMP), Spring Security, JPA, Flyway, AOP, Jobs e Relatórios
├── desktop-client/   # Aplicativo desktop nativo em JavaFX (AtlantaFX, OSHI, STOMP, SystemTray, SQLite)
├── docker/           # Infraestrutura PostgreSQL 16 (docker-compose.yml)
├── docs/             # Documentação arquitetural e diagramas
└── scripts/          # Scripts de empacotamento nativo (.deb / .exe via jpackage)
```

---

## Stack Tecnológica

| Camada | Tecnologias |
| :--- | :--- |
| **Linguagem & Build** | Java 21 LTS (Records, Virtual Threads), Apache Maven Multi-Módulo |
| **Backend (`server-api`)** | Spring Boot 3.4, Spring Security 6 (JWT + Refresh Token rotacionado + BCrypt), Bucket4j (Rate Limiting), Spring AOP (Auditoria), Spring Data JPA, Spring WebSocket (STOMP), Spring Scheduler (`@Scheduled`), RFC 7807 (`ProblemDetail`), OpenPDF, ZXing (QR Code), Apache POI (`.xlsx`), OpenAPI / Swagger |
| **Banco de Dados** | PostgreSQL 16 (Docker), Flyway Migrations (`V1`/`V2`), extensão `btree_gist` (Exclusion Constraints anti-conflito), colunas JSONB e Full-Text Search |
| **Cliente Desktop (`desktop-client`)** | JavaFX 21 (`controls`, `fxml`, `swing`), AtlantaFX (Primer Light/Dark), Ikonli, ControlsFX, `java.net.http.HttpClient`, Spring STOMP Client + Tyrus, OSHI (telemetria de hardware), SQLite JDBC (fila resiliente offline), `java.awt.SystemTray`, `jpackage` |

---

## Funcionalidades e Roadmap

### Concluído até a `v0.6.0-desktop-itsm` (Backend 100% + Desktop ITSM/CMDB/KB)

**Backend (`server-api` — Etapas 1 a 4 concluídas)**
- [x] Monorepo multi-módulo Maven (`shared-dto`, `server-api`, `desktop-client`) com PostgreSQL 16 (Docker) e migrations Flyway
- [x] Segurança corporativa: JWT + Refresh Token rotacionado com detecção de reuso, Rate Limiting (`HTTP 429`), RBAC granular (17 permissões + overrides `GRANT`/`REVOKE`), Modo Férias (delegação de aprovações) e auditoria imutável via AOP (`audit_logs` em JSONB)
- [x] CMDB, Empréstimos e Almoxarifado: scanner USB/QR, etiquetas QR e Termos de Cautela em PDF, devolução com detecção de avaria, baixa de insumos com requisição automática para Compras e jobs `@Scheduled` (Ping Watchdog e Preventivas)
- [x] Motor de ITSM e KB: filas com trava setorial, cálculo/pausa de SLA, sigilo de `NOTA_INTERNA`, macros, anexos, encerramento em 2 etapas com CSAT, Banner Global de Incidente Massivo via WebSocket e Base de Conhecimento Full-Text
- [x] IWMS e Analytics: plantas baixas, mapa 4 cores em tempo real, grade matricial, busca por requisitos, reservas recorrentes com resolução parcial de conflitos, check-in/no-show automático, vistoria relâmpago, waitlist, visitantes/recepção e exportação gerencial em PDF e Excel (`.xlsx`)

**Cliente Desktop (`desktop-client` — Etapas 5 e 6 concluídas)**
- [x] Fundação Desktop: tela de login configurável, `ApiClient` com auto-refresh sincronizado de JWT, temas AtlantaFX Light/Dark persistidos, menu dinâmico RBAC, WebSocket STOMP com reconexão exponencial, `SystemTray`, busca global `Ctrl+K` e Fila Resiliente Offline em SQLite
- [x] Telas operacionais de Service Desk, CMDB e KB: abertura inteligente com sugestão ao vivo da KB, telemetria local via OSHI, captura de tela nativa com editor de anotação/desenho, fallback automático para SQLite offline, timeline completo, leitor USB, abertura de PDFs (etiquetas/cautela) e gestão de almoxarifado

### Próximas Etapas
- [ ] **Etapa 7 (`desktop-client` — Telas de IWMS, Analytics & Governança):** Canvas interativo da planta baixa (4 cores + zoom/pan + edição arrasta-e-solta), grade matricial, assistente de recorrência, central de aprovações, portaria de visitantes, dashboard visual com download PDF/Excel e painel administrativo de RBAC/Auditoria.
- [ ] **Etapa 8 (Acabamento & Distribuição):** Modo TV (`--kiosk`), suíte de testes automatizados e empacotamento nativo via `jpackage` (`.deb` / `.exe`).

---

## Como Executar Localmente

### Pré-requisitos
- **JDK 21 LTS** (Eclipse Temurin ou OpenJDK)
- **Apache Maven 3.9+**
- **Docker** e **Docker Compose**

### Passo a passo

1. **Clone o repositório:**
   ```bash
   git clone [https://github.com/Daniel-S-Oliveira-DeV/nexuscorp-suite.git](https://github.com/Daniel-S-Oliveira-DeV/nexuscorp-suite.git)
   cd nexuscorp-suite
   ```

2. **Suba o banco de dados PostgreSQL 16:**
   ```bash
   docker compose -f docker/docker-compose.yml up -d
   ```

3. **Compile os módulos do monorepo:**
   ```bash
   mvn clean install -DskipTests
   ```

4. **Inicie o servidor (`server-api`):**
   ```bash
   mvn -pl server-api spring-boot:run
   ```
   Ao subir, o Flyway aplica automaticamente as migrations (`V1` e `V2`) e a documentação interativa fica disponível em:
   - **Swagger UI:** `http://localhost:8080/swagger-ui.html`

5. **Inicie o aplicativo Desktop (`desktop-client`) em outro terminal:**
   ```bash
   mvn -pl desktop-client javafx:run
   ```

### Acesso Padrão (Seed Local)

| Perfil | Login | Senha |
| :--- | :--- | :--- |
| **Administrador (acesso total)** | `admin` | `Admin@123` |

> **Atalho útil no Desktop:** pressione `Ctrl + K` em qualquer tela para abrir a paleta de comandos e navegação rápida.

---

## Autor

**Daniel Souza de Oliveira**  
GitHub: [@Daniel-S-Oliveira-DeV](https://github.com/Daniel-S-Oliveira-DeV)