# Denguard

Plataforma de apoio à prevenção da dengue: cidadão registra denúncias (Android), agente de saúde atende (Angular) e um agente de IA local (Python + Ollama) analisa regiões.

Projeto Integrador da FATEC Americana (Análise e Desenvolvimento de Sistemas, AMS/IBM).

**Situação atual:** esqueleto do backend (build, migrations, testes e CI). Nenhuma funcionalidade foi implementada.

## Estrutura

| Pasta | Conteúdo |
|---|---|
| `backend/` | Spring Boot 4.2, Java 21, Flyway, PostgreSQL 16 |
| `frontend/` | Angular (reservado) |
| `android/` | App Android em Java (reservado) |
| `ai-agent/` | Worker Python + Ollama (reservado) |
| `api/` | Contrato OpenAPI único, consumido por web e Android |
| `.github/` | Template de PR e workflow de CI |
| `docker-compose.yml`, `.env.example` | PostgreSQL local e variáveis fictícias |

## Pré-requisitos

- JDK 21
- Docker (para o banco local e para os testes de integração com Testcontainers)
- Node.js, só para validar mensagens de commit localmente (opcional)

## Como rodar

```sh
# 1. Banco local (PostgreSQL 16)
docker compose up -d

# 2. Build e testes (os testes sobem um PostgreSQL próprio via Testcontainers)
cd backend
./mvnw verify          # Windows: mvnw.cmd verify

# 3. Aplicação local: defina JWT_SECRET (ver .env.example) e rode
./mvnw spring-boot:run
```

O Spring Boot não lê o `.env` sozinho: exporte as variáveis no terminal ou na IDE. O `docker-compose.yml` usa credenciais fixas de desenvolvimento (`denguard` / `denguard_dev`); se mudar `DB_PASSWORD`, mude também o compose.

### Migrations

- `backend/src/main/resources/db/migration`: schema, aplicado em todos os ambientes.
- `backend/src/main/resources/db/dev`: dados de desenvolvimento, carregados só no perfil padrão e nos testes; o perfil `neon` não os aplica.
- Migrations aplicadas são imutáveis; correções entram em nova versão.

## Contribuição

- Uma tarefa por branch (`<tipo>/<ID>-<slug>`), merge por PR para `main`, sem squash.
- Commits em [Conventional Commits](https://www.conventionalcommits.org/pt-br/v1.0.0/): `tipo(escopo): descrição` no imperativo, em minúsculas, sem ponto final, até 72 caracteres, com rodapé `Refs: <tarefa>`.
  - Tipos: `feat`, `fix`, `test`, `refactor`, `docs`, `build`, `ci`, `chore`, `perf`, `style`.
  - Escopos: `backend`, `frontend`, `android`, `ai-agent`, `api`, `db`, `ci`, `repo`.
- O CI valida build, testes e mensagens de commit em cada PR. Para validar antes, ative o hook local:

```sh
git config core.hooksPath .githooks
```
