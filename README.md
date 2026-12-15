# portabilidade desconto folha
Projeto em Java e React para gestão de solicitação de portabilidade de convênio com desconto em folha

## Set-up

O ambiente local usa Docker Compose. O backend fica em `backend/` (Spring Boot/Maven), o prototipo das telas do operador em `frontend/` (React/Vite) e o mock do sistema externo de autorizacoes em `mock-autorizacoes/` (Node.js nativo).

1. Na raiz do repositorio, execute:

   ```sh
   cp .env.example .env
   openssl rand -hex 32
   # Copie o valor gerado para AUTORIZACOES_HMAC_SECRET no arquivo .env
   docker compose up --build
   ```

2. Acesse `http://localhost:3000`. As chamadas do frontend para `/api/...` sao encaminhadas pelo Nginx ao backend; o backend se conecta ao PostgreSQL usando o hostname `db`.

O PostgreSQL fica disponivel em `localhost:5432`. Por padrao, o Compose usa o banco `portabilidade` e as credenciais locais `app`/`app`. Sobrescreva `POSTGRES_DB`, `POSTGRES_USER` e `POSTGRES_PASSWORD` no ambiente antes de iniciar os servicos para usar outros valores. Esses padroes nao devem ser usados em producao.

Para parar os containers, execute `docker compose down`. Os dados permanecem no volume `postgres_data`.

O endpoint de verificacao do backend responde com HTTP 200 em `http://localhost:8080/health`. Para confirma-lo localmente, execute `curl -i http://localhost:8080/health`.

O frontend apresenta login, dashboard, consulta de autorizacoes e acompanhamento de solicitacoes usando dados mockados. No prototipo, qualquer usuario e senha nao vazios permitem entrar; essa tela ainda nao autentica no backend.

## Integridade da consulta de autorizacoes

O frontend deve chamar o backend por `/api/autorizacoes`; o backend consulta o mock e repassa a resposta JSON. Dentro da rede do Compose, o backend acessa o servico `mock-autorizacoes` em `http://mock-autorizacoes:3001/autorizacoes`. A porta `3001` tambem fica publicada localmente para verificacoes.

O endpoint do backend `POST /api/autorizacoes` recebe `beneficiarioId` e `convenioId` como strings. O mock retorna `{ "autorizacoes": [...] }`; combinacoes sem correspondencia retornam HTTP 200 com uma lista vazia. Os registros sao dados ficticios fixos.

As mensagens entre backend e mock usam HMAC-SHA256 com o segredo compartilhado `AUTORIZACOES_HMAC_SECRET`, que deve ter pelo menos 32 bytes e permanecer fora do controle de versao. A requisicao inclui `X-Message-Timestamp`, `X-Message-Id` e `X-Message-Signature`; a resposta repete o timestamp e o identificador e leva sua propria assinatura. O conteudo assinado e o metodo/caminho, status da resposta, timestamp, identificador e bytes exatos do corpo. Mensagens com timestamp fora da tolerancia de cinco minutos ou assinatura invalida sao rejeitadas. HMAC verifica autenticidade e integridade, mas nao cifra o conteudo.

O segredo local pode ser gerado com `openssl rand -hex 32` e salvo no `.env` (ignorado pelo Git). Em producao, injete-o por um gerenciador de segredos. O servidor usa somente modulos nativos do Node.js, sem dependencias npm externas. Os testes do mock podem ser executados com `cd mock-autorizacoes && node --test`.

## Resumo do trabalho realizado em 15/12/2026

- Configurado o ambiente local com Docker Compose para PostgreSQL, backend Spring Boot, frontend React servido por Nginx e mock externo de autorizacoes em Node.js. O Nginx encaminha chamadas `/api/...` ao backend, que acessa os outros servicos por seus nomes na rede do Compose.
- Criado o endpoint `GET /health` no backend e mantida a tela do operador como prototipo, com login, dashboard, consulta e acompanhamento de solicitacoes. As telas ainda usam dados locais; o login nao autentica no backend.
- Implementado o mock `POST /autorizacoes`, com dados ficticios de autorizacoes, usando modulos nativos do Node.js.
- Implementado o fluxo `POST /api/autorizacoes`: o backend valida os identificadores recebidos, consulta o mock, valida a resposta e a repassa ao consumidor. Falhas de integracao retornam HTTP 502.
- Protegida a comunicacao entre backend e mock com HMAC-SHA256 nas requisicoes e respostas. As assinaturas cobrem os dados da mensagem, usam timestamp e identificador unico, e mensagens fora da tolerancia de cinco minutos ou com integridade invalida sao rejeitadas.
- Adicionadas configuracoes e orientacoes para manter `AUTORIZACOES_HMAC_SECRET` fora do Git, incluindo `.env.example`, regras no `.gitignore`, Compose e documentacao de desenvolvimento.
- Atualizadas estas instrucoes e o arquivo `.github/copilot-instructions.md` para refletir a arquitetura, o fluxo da API e as limitacoes do prototipo.
- Validacao realizada: os 5 testes do backend e os 5 testes do mock passaram; a configuracao do Compose foi validada; uma chamada pelo proxy do frontend a `POST /api/autorizacoes` retornou HTTP 200 com dados mockados; `GET /health` retornou HTTP 200.
