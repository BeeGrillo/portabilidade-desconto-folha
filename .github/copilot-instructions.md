# Instrucoes do agente

## Contexto do projeto

Este repositorio contem uma aplicacao de gestao de solicitacoes de portabilidade de convenio com desconto em folha. O backend Spring Boot expoe `GET /health`, e o frontend React/Vite apresenta um prototipo operacional com login, dashboard, consulta de autorizacoes e acompanhamento de solicitacoes.

## Stack e ambiente local

- Backend: Java 21 com Spring Boot e Maven, em `backend/`.
- Frontend: React com Vite, em `frontend/`.
- Mock do sistema externo de autorizacoes: Node.js usando apenas modulos nativos, em `mock-autorizacoes/`, disponivel no Compose pelo hostname `mock-autorizacoes` na porta `3001`.
- O frontend chama `POST /api/autorizacoes` no backend; o backend consulta `POST http://mock-autorizacoes:3001/autorizacoes` e repassa o JSON validado.
- Backend e mock assinam e verificam as mensagens com HMAC-SHA256. `AUTORIZACOES_HMAC_SECRET` e obrigatorio, deve ter ao menos 32 bytes e deve ser configurado fora do Git em `.env` local ou em um gerenciador de segredos.
- O mock usa os cabecalhos `X-Message-Timestamp`, `X-Message-Id` e `X-Message-Signature`; a assinatura cobre metodo/caminho ou status, timestamp, id da mensagem e corpo. Timestamp tem tolerancia maxima de cinco minutos.
- Banco de dados: PostgreSQL 16.
- Ambiente local: Docker Compose na raiz, definido em `compose.yaml`.
- O Nginx do frontend encaminha requisicoes iniciadas por `/api` para o servico `backend`. O codigo React deve usar caminhos relativos `/api/...` para chamadas a API.
- Dentro da rede do Compose, o backend acessa o PostgreSQL pelo hostname `db` e porta `5432`; nao use `localhost` para comunicacao entre containers.
- As telas do operador atualmente usam dados mockados; o login aceita qualquer par nao vazio de usuario e senha. Nao apresente essas regras de prototipo como autenticacao ou dados reais.

## Diretrizes de desenvolvimento

- Mantenha backend, frontend e infraestrutura em seus diretorios definidos.
- Prefira validacao e regras de negocio no backend; valide tambem os dados recebidos pela API.
- Nao exponha credenciais reais. Os valores padrao do Compose (`app`/`app`) servem somente para desenvolvimento local; mantenha o segredo HMAC fora do repositorio e injete-o por variavel de ambiente em outros ambientes.
- Preserve a separacao entre configuracao local e configuracao de producao. Nao inclua segredos em arquivos versionados.
- Ao alterar portas, nomes dos servicos ou variaveis de ambiente, atualize conjuntamente `compose.yaml`, as configuracoes Spring/Nginx/Node aplicaveis e a documentacao afetada.
- Escreva testes focados para novos comportamentos e execute os testes/builds relevantes antes de concluir.
- Siga o idioma e os padroes de nomenclatura ja usados nos arquivos proximos da alteracao.

## Comandos locais

- Iniciar os quatro servicos: `docker compose up --build`
- Parar os servicos: `docker compose down`
- A interface fica disponivel em `http://localhost:3000`; a API pode ser acessada pelo proxy `/api` da interface ou diretamente em `http://localhost:8080`.
- O mock de autorizacoes fica disponivel em `http://localhost:3001`; dentro do Compose, use `http://mock-autorizacoes:3001`.
- Antes de iniciar os servicos, configure `AUTORIZACOES_HMAC_SECRET` em `.env` (gere um valor local com `openssl rand -hex 32`).
- Os dados do PostgreSQL persistem no volume `postgres_data`. Para apagar os dados, solicite explicitamente a remocao desse volume.
