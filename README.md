# banking-transfer-service

API REST para banco digital com foco em transferências, consistência transacional e concorrência.

## Caminho Feliz

### 1) Subir banco + aplicação com um comando

```bash
cd stack_local_environment
docker compose up --build -d
```

### 2) Validar aplicação em pé e testar no Swagger

- Healthcheck: [http://localhost:8080/actuator/health](http://localhost:8080/actuator/health)
- Swagger UI: [http://localhost:8080/swagger-ui/index.html](http://localhost:8080/swagger-ui/index.html)
- **Mailpit** (ver e-mail de notificação após transferência com sucesso): [http://localhost:8025](http://localhost:8025)

Contas e usuários seed (`data.sql` + `SecurityConfig`) atendem ao enunciado no trecho **“base pré-carregada”** (o “ou cadastro básico” via API não é obrigatório se a base já existir).

**Notificação (e-mail fictício):** após um `POST /api/transfers` **bem-sucedido** (HTTP 2xx), o validador deve abrir o **Mailpit** e procurar a mensagem no e-mail do cliente **destinatário da transferência**, carregado em memória (`customer1@test.com`, `customer2@test.com`, `customer3@test.com`). No Mailpit, o campo **`To`** deve ser exatamente o e-mail de quem **recebeu** a transferência. O corpo do e-mail resume a operação de transferência em formato simples: **valor em destaque**, **quem transferiu** (nome da conta, ID e usuário) e **quem recebe** (idem). Em **`mvn test`**, o SMTP fica desligado e o mock só registra em log.

Credenciais básicas (senha padrão para simulação: `123456`):

- customer1 (ROLE_CUSTOMER, conta Cliente A)
- customer2 (ROLE_CUSTOMER, conta Cliente B)
- customer3 (ROLE_CUSTOMER, conta Cliente C)
- admin (ROLE_ADMIN)

Autenticação usada no desafio:

- A autenticação foi implementada em memória (`InMemoryUserDetailsManager`) para viabilizar execução rápida dos fluxos.
- O login retorna JWT válido e permite validar o módulo de autenticação/segurança com perfis (`ROLE_CUSTOMER` e `ROLE_ADMIN`).
- O foco principal da simulação é o perfil de cliente, com validação de ownership na transferência.

### 3) Autenticação JWT no Swagger (Authorize)

1. Execute `POST /api/auth/login` com usuário/senha.
2. Copie o `accessToken` retornado.
3. Clique em `Authorize` no Swagger e informe: `Bearer <token>`.
4. Teste os endpoints protegidos.

Observação importante:

- `GET /api/accounts` retorna a lista completa de contas e exige autenticação com `admin`.
- Clientes (`customer1`, `customer2`, `customer3`) não possuem acesso à listagem completa e devem usar `GET /api/accounts/me`.

### 4) Transferência de exemplo

`POST /api/transfers`

Exemplo para validar no Swagger:

- Login com `customer1` / `123456`.
- Use `Authorize` com o token Bearer.
- Envie a transferência da conta do cliente1 para cliente2:

```json
{
  "fromAccountId": 1,
  "toAccountId": 2,
  "amount": 25.00
}
```

Em seguida, confira a notificação: [http://localhost:8025](http://localhost:8025) → mensagem para **`customer1@test.com`** (valor + remetente + destinatário).

### 5) Consulta de movimentações financeiras

`GET /api/transfers/events`

- Sem parâmetro: lista eventos de movimentação.
- Com `accountId`: filtra eventos da conta.
- `ROLE_CUSTOMER` só enxerga eventos de contas do próprio usuário.
- Eventos registram `SUCCESS` e `FAILURE`, inclusive falha por concorrência (`error.transfer.concurrentModification`).

## Arquitetura

Estrutura multi-módulo Maven com separação por camadas:

- `core`: domínio e regras de negócio (transações, entidades, serviços, repositórios).
- `security`: configuração de segurança (roles e proteção de endpoints).
- `app`: camada web, orquestração, configurações de infraestrutura e adapters.
- Auditoria: tabela `transfer_events` para trilha de sucesso/falha por transferência.

## Decisões Técnicas

- **PostgreSQL**: escolhido por garantias ACID e suporte robusto à concorrência transacional.
- **Optimistic Locking**: `@Version` em `Account` para evitar `lost update` com melhor escalabilidade.
- **Virtual Threads (Java 25)**: `spring.threads.virtual.enabled=true` para melhorar eficiência em alta concorrência.
- **Internacionalização**: mensagens centralizadas em `messages.properties`, sem hardcoded strings de negócio/erro.
- **Notificação por e-mail (Mailpit)**: a confirmação vai para o e-mail fictício do usuário seed que iniciou a transferência (ex.: `customer1@test.com`).

## Testes

Rodar todos os testes:

```bash
mvn test
```

Inclui:

- Unitários (JUnit 5 + Mockito) no `core`.
- Integração com PostgreSQL real em tempo de teste (Testcontainers).

## Comandos úteis

Parar tudo:

```bash
cd stack_local_environment
docker compose down
```
