# Instrucoes do agente

## Contexto do projeto

Este repositorio contem uma aplicacao de gestao de solicitacoes de portabilidade de convenio com desconto em folha. O backend Spring Boot expoe `GET /health`, e o frontend React/Vite tem uma tela inicial responsiva.

## Stack e ambiente local

- Backend: Java 21 com Spring Boot e Maven, em `backend/`.
- Frontend: React com Vite, em `frontend/`.
- Banco de dados: PostgreSQL 16.
- Ambiente local: Docker Compose na raiz, definido em `compose.yaml`.
- O Nginx do frontend encaminha requisicoes iniciadas por `/api` para o servico `backend`. O codigo React deve usar caminhos relativos `/api/...` para chamadas a API.
- Dentro da rede do Compose, o backend acessa o PostgreSQL pelo hostname `db` e porta `5432`; nao use `localhost` para comunicacao entre containers.

## Diretrizes de desenvolvimento

- Mantenha backend, frontend e infraestrutura em seus diretorios definidos.
- Prefira validacao e regras de negocio no backend; valide tambem os dados recebidos pela API.
- Nao exponha credenciais reais. Os valores padrao do Compose (`app`/`app`) servem somente para desenvolvimento local; use variaveis de ambiente para outros ambientes.
- Preserve a separacao entre configuracao local e configuracao de producao. Nao inclua segredos em arquivos versionados.
- Ao alterar portas, nomes dos servicos ou variaveis de ambiente, atualize conjuntamente `compose.yaml`, a configuracao Spring/Nginx e a documentacao afetada.
- Escreva testes focados para novos comportamentos e execute os testes/builds relevantes antes de concluir.
- Siga o idioma e os padroes de nomenclatura ja usados nos arquivos proximos da alteracao.

## Comandos locais

- Iniciar os tres servicos: `docker compose up --build`
- Parar os servicos: `docker compose down`
- A interface fica disponivel em `http://localhost:3000`; a API pode ser acessada pelo proxy `/api` da interface ou diretamente em `http://localhost:8080`.
- Os dados do PostgreSQL persistem no volume `postgres_data`. Para apagar os dados, solicite explicitamente a remocao desse volume.
