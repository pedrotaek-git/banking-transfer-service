# Checklist — enunciado do desafio

Referência: requisitos do teste (API REST banco digital). Itens fora do escopo da aplicação (ex.: repositório público) aparecem como **avaliador / fora do código**.

## 1. Contexto

| Item | Status | Onde / nota |
|------|--------|-------------|
| API REST simplificada para banco digital | OK | Módulo `app`, controllers sob `/api` |
| Transferência de valores entre contas | OK | `POST /api/transfers`, `TransferService` |
| Consulta de movimentações financeiras | OK | `GET /api/transfers/events`, entidades `Transfer` / `TransferEvent` |
| Consistência transacional | OK | PostgreSQL + `@Transactional`, saldos em `Account` |
| Resiliência (concorrência) | OK | `@Version` em `Account`, `@Retryable` + `@Recover` em `TransferService` |
| Performance / alto volume (direcionamento) | OK | Virtual threads em `application.properties`; locking otimista (sem pessimista global) |

## 2.A Gestão de contas (simplificado)

| Item | Status | Onde / nota |
|------|--------|-------------|
| Base pré-carregada de clientes / contas | OK | `app/.../data.sql` + usuários seed em `SecurityConfig` (atende o enunciado no ramo “base pré-carregada”; cadastro via API permanece opcional) |
| Cadastro básico (ID, nome, saldo) via API | Parcial | Não há `POST` de conta; apenas listagem (`/api/accounts`, `/api/accounts/me`). O enunciado permite **ou** seeds **ou** cadastro — seeds atendem um ramo. |

## 2.B Transferência de fundos

| Item | Status | Onde / nota |
|------|--------|-------------|
| Transferir dinheiro entre duas contas | OK | Validações, débito/crédito, persistência de `Transfer` |
| Regras de valor / contas | OK | Testes unitários em `TransferServiceTest` |
| Autorização cliente (conta origem) | OK | `TransferController` + `owner_username` em `Account` |

## 2.C Notificações

| Item | Status | Onde / nota |
|------|--------|-------------|
| Após sucesso, enviar notificação ao cliente | OK | `NotificationPort` ao final de `TransferService.transfer`; **dev** envia e-mail HTML (Mailpit) para o e-mail fictício do usuário seed que iniciou a transferência (ex.: `customer1@test.com`) com valor e quem transferiu/recebe; **teste** usa mock em log |
| Ver no ambiente local | OK | Mailpit: [http://localhost:8025](http://localhost:8025) após `docker compose up` |
| Cobertura por teste | OK | `verify(notificationPort)` em `TransferServiceTest`; integração core usa mock sem `verify` (opcional reforçar) |

## 3. Requisitos não funcionais

| Item | Status | Onde / nota |
|------|--------|-------------|
| Testes unitários | OK | Core (`TransferServiceTest`, etc.) |
| Swagger / OpenAPI | OK | SpringDoc, JWT documentado em `OpenApiConfig` |

## 4. Stack sugerida

| Item | Status |
|------|--------|
| Java | OK (25 no POM) |
| Spring Boot | OK (3.x) |
| Banco de dados | OK (PostgreSQL) |
| Maven | OK (multi-módulo: `core`, `security`, `app`) |

## 5. Entregáveis

| Item | Status | Nota |
|------|--------|------|
| Link repositório público | Avaliador | Fora do repositório local |
| README — como rodar | OK | `README.md` (Docker, Swagger, perfis) |
| README — decisões de design / arquitetura | OK | Seções no `README.md` |

## Extra (desafio estendido / qualidade)

| Item | Status | Onde / nota |
|------|--------|-------------|
| Mensagens externalizadas | OK | `messages.properties` |
| Testes de integração com DB real | OK | Testcontainers (`core`, `app`) |
| Cobertura JaCoCo | OK | `pom.xml` (plugin + metas) |
| Segurança por roles | OK | `ROLE_CUSTOMER`, `ROLE_ADMIN`, JWT |

---

**Legenda:** OK = atendido no código; Parcial = atende parte do texto do enunciado; N/A = não aplicável ao tipo de entrega; Avaliador = depende de quem publica o Git.
