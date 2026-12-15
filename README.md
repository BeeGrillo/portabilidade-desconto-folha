# portabilidade desconto folha
Projeto em Java e React para gestão de solicitação de portabilidade de convênio com desconto em folha

## Set-up

O ambiente local usa Docker Compose. O backend fica em `backend/` (Spring Boot/Maven) e o frontend inicial fica em `frontend/` (React/Vite).

1. Na raiz do repositorio, execute:

   ```sh
   docker compose up --build
   ```

2. Acesse `http://localhost:3000`. As chamadas do frontend para `/api/...` sao encaminhadas pelo Nginx ao backend; o backend se conecta ao PostgreSQL usando o hostname `db`.

O PostgreSQL fica disponivel em `localhost:5432`. Por padrao, o Compose usa o banco `portabilidade` e as credenciais locais `app`/`app`. Sobrescreva `POSTGRES_DB`, `POSTGRES_USER` e `POSTGRES_PASSWORD` no ambiente antes de iniciar os servicos para usar outros valores. Esses padroes nao devem ser usados em producao.

Para parar os containers, execute `docker compose down`. Os dados permanecem no volume `postgres_data`.

O endpoint de verificacao do backend responde com HTTP 200 em `http://localhost:8080/health`. Para confirma-lo localmente, execute `curl -i http://localhost:8080/health`.
