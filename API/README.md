# Waterpump API

API REST do sistema de distribuição de água (Spring Boot + PostgreSQL + Redis).

## Stack
- Java 21, Spring Boot 4.0.x, Maven
- PostgreSQL (dados), Redis (cache)
- Flyway, JPA/Hibernate, Bean Validation
- Spring Security + JWT
- springdoc OpenAPI/Swagger
- JUnit 5, MockMvc, H2 (test profile)

## Estrutura
- `src/main/java/com/waterpump/api/domain` - entidades/enums
- `repository`, `service`, `controller`, `dto`, `security`, `config`
- `src/main/resources/db/migration/V1__init.sql` - schema inicial
- `docker-compose.yml` - PostgreSQL + Redis

## Configuração
1. Subir infra:
   ```bash
   docker compose up -d
   ```
2. Executar API:
   ```bash
   export JAVA_HOME=/opt/homebrew/opt/openjdk@21
   export PATH="$JAVA_HOME/bin:$PATH"
   ./mvnw spring-boot:run
   ```

Variáveis (`.env.example`): `DB_URL`, `DB_USER`, `DB_PASSWORD`, `REDIS_HOST`, `REDIS_PORT`, `JWT_SECRET`, `JWT_EXPIRATION_MS`.

## Seed inicial
No arranque, se BD vazia, cria:
- empresa `Waterpump`
- utilizador `admin` / `admin123` (role ADMIN)
- produtos `AGUA-20L`, `AGUA-10L`
- caixa `CAIXA-01` e denominações Kz

## Endpoints principais
- `POST /api/auth/login`
- `GET/POST/PUT/DELETE /api/customers`, `/api/customers/{id}/addresses`, `/api/customers/blocks`
- `GET/POST/PUT/DELETE /api/products`
- `GET/POST /api/orders`, `PATCH /api/orders/{id}/status`
- `GET/POST /api/sales`
- `GET/POST /api/payments`
- `GET/POST /api/cash/registers`, `/api/cash/denominations`, `/api/cash/sessions`, `/api/cash/sessions/open`, `/api/cash/sessions/{id}/movements`, `/api/cash/sessions/{id}/close`
- `GET/POST/PUT /api/production/batches`
- `GET/POST /api/inventory/movements`
- `GET/POST/PUT /api/deliveries`
- `GET/POST /api/expenses`
- `GET/POST /api/whatsapp/messages`, `GET/POST /api/whatsapp/webhook`
- `POST /api/sync/push`, `GET /api/sync/events`
- `GET /api/reports/dashboard`
- Swagger: `/swagger-ui.html`, OpenAPI: `/v3/api-docs`, Health: `/actuator/health`

## Testes
```bash
export JAVA_HOME=/opt/homebrew/opt/openjdk@21
export PATH="$JAVA_HOME/bin:$PATH"
./mvnw test
```
