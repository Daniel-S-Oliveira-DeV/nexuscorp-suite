# NexusCorp Suite

![Java](https://img.shields.io/badge/Java-21%20LTS-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.3+-6DB33F?style=for-the-badge&logo=springboot&logoColor=white)
![JavaFX](https://img.shields.io/badge/JavaFX-21+-007396?style=for-the-badge&logo=java&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-4169E1?style=for-the-badge&logo=postgresql&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-Compose-2496ED?style=for-the-badge&logo=docker&logoColor=white)
![Versão](https://img.shields.io/badge/Release-v0.3.0--itsm-blue?style=for-the-badge)

Suíte corporativa cliente-servidor **100% em Java** projetada para redes locais (intranet) e ambientes corporativos, integrando em uma única plataforma dois pilares operacionais:

* **ITSM & CMDB:** Central de chamados com SLA, gestão de patrimônio, base de conhecimento e almoxarifado de insumos.
* **IWMS:** Mapeamento interativo de plantas baixas, agendamento de espaços com aprovação hierárquica e controle de recursos móveis em tempo real.

---

## Arquitetura (Monorepo Multi-Módulo Maven)

O projeto adota uma estrutura modular para compartilhar contratos tipados entre o servidor e o aplicativo desktop nativo:

```text
nexuscorp-suite/
├── shared-dto/       # Contratos compartilhados (Java Records, Enums e payloads WebSocket)
├── server-api/       # Backend REST + WebSocket (STOMP), Spring Security, JPA, Flyway e Jobs
├── desktop-client/   # Aplicativo desktop nativo em JavaFX (AtlantaFX, OSHI, SQLite, jpackage)
├── docker/           # Infraestrutura PostgreSQL 16 (docker-compose.yml)
├── docs/             # Documentação arquitetural e diagramas
└── scripts/          # Scripts de empacotamento nativo (.deb / .exe)
```

---

## Stack Tecnológica

| Camada | Tecnologias |
| :--- | :--- |
| **Linguagem & Build** | Java 21 LTS (Records, Virtual Threads), Apache Maven Multi-Módulo |
| **Backend (`server-api`)** | Spring Boot 3, Spring Security 6 (JWT + Refresh Token + BCrypt), Spring Data JPA, Spring WebSocket (STOMP), Spring Scheduler (`@Scheduled`), OpenAPI / Swagger |
| **Banco de Dados** | PostgreSQL 16 (Docker), Flyway Migrations, extensão `btree_gist` para bloqueio transacional de conflitos |
| **Cliente Desktop (`desktop-client`)** | JavaFX 21+, AtlantaFX, Ikonli, ControlsFX, `HttpClient`, OSHI (diagnóstico de hardware), ZXing (QR Code), OpenPDF, Apache POI (Excel), SQLite (cache offline), `jpackage` |

---

## Funcionalidades e Roadmap

### Concluído até a `v0.3.0-itsm` (Infraestrutura, Segurança e ITSM)
- [x] Monorepo multi-módulo Maven (`shared-dto`, `server-api`, `desktop-client`)
- [x] Infraestrutura PostgreSQL 16 via Docker Compose + Migrations versionadas no Flyway
- [x] Autenticação JWT com Refresh Token, senhas em BCrypt e exclusão lógica (`ativo = false`)
- [x] RBAC granular (Cargos, Permissões individuais e delegação temporária para modo férias)
- [x] Trilha de Auditoria imutável (`audit_logs` com snapshot antes/depois)
- [x] Comunicação em tempo real via WebSocket (STOMP) autenticada por JWT
- [x] CMDB (cadastro de ativos fixos/móveis), Base de Conhecimento e Mini-Almoxarifado
- [x] Motor de Chamados: Incidentes vs. Requisições, trava setorial, linha do tempo (público vs. nota interna), cálculo e pausa de SLA, avaliação CSAT e Banner de Incidente Massivo

### Próximas Etapas
- [ ] **Etapa 4 (`server-api` — IWMS & Analytics):** Plantas baixas (4 status em tempo real), grade matricial, busca por requisitos, reservas recorrentes com resolução parcial de conflitos, aprovação por gestor, fila de espera, vistoria relâmpago, visitantes, jobs `@Scheduled` (No-Show, Ping Watchdog, Preventiva) e relatórios PDF/Excel.
- [ ] **Etapa 5 (`desktop-client` — Fundação JavaFX):** Tema AtlantaFX, cliente HTTP/STOMP assíncrono, menu dinâmico por permissão, `SystemTray`, busca global `Ctrl+K` e fila offline em SQLite.
- [ ] **Etapa 6 (`desktop-client` — Telas & Distribuição):** Telas operacionais completas, diagnóstico via OSHI, captura de tela com anotação, modo TV (`--kiosk`) e empacotamento nativo via `jpackage` (`.exe` / `.deb`).

---

## Como Executar Localmente

### Pré-requisitos
* **JDK 21 LTS** (Eclipse Temurin ou OpenJDK)
* **Apache Maven 3.9+**
* **Docker** e **Docker Compose**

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
   mvn spring-boot:run -pl server-api
   ```
   Ao subir, o Flyway aplicará automaticamente as migrations (`V1` e `V2`) e a documentação interativa estará disponível em:
   * **Swagger UI:** `http://localhost:8080/swagger-ui.html`

---

## Autor

**Daniel Souza de Oliveira**  
GitHub: [@Daniel-S-Oliveira-DeV](https://github.com/Daniel-S-Oliveira-DeV)