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

## Banco local de validacao

Os scripts SQL em `db/init/` sao montados pelo Compose em `/docker-entrypoint-initdb.d`. Na primeira inicializacao de um diretorio de dados vazio, o PostgreSQL os executa em ordem de nome. `01-schema.sql` cria as tabelas de beneficiarios, contratos, solicitacoes de portabilidade e parcelas, com restricoes e indices. O status das parcelas aceito nesta versao e `ABERTA` ou `LIQUIDADA`.

Essa inicializacao acontece somente quando o diretorio de dados do PostgreSQL esta vazio. O volume `postgres_data` preserva os dados entre reinicializacoes, portanto alteracoes nos scripts nao modificam um banco ja inicializado. Para recriar o banco local e apagar os dados desse volume, execute `docker compose down -v` e depois `docker compose up --build`. Use `-v` somente quando tiver certeza de que pode descartar os dados locais.

Esses scripts sao apenas o bootstrap do ambiente local/dev, nao um mecanismo de atualizacao do schema de producao. Em producao, o backend deve receber a configuracao de conexao da base existente e o schema deve ser provisionado e alterado pelo processo definido para aquele ambiente. As telas do operador ainda usam dados mockados; os registros SQL nao estao conectados a elas.

Para parar os containers sem apagar os dados, execute `docker compose down`.

O endpoint de verificacao do backend responde com HTTP 200 em `http://localhost:8080/health`. Para confirma-lo localmente, execute `curl -i http://localhost:8080/health`.

O frontend apresenta login, dashboard, consulta de autorizacoes e acompanhamento de solicitacoes usando dados mockados. No prototipo, qualquer usuario e senha nao vazios permitem entrar; essa tela ainda nao autentica no backend.

## Integridade da consulta de autorizacoes

O backend expoe `GET /api/autorizacoes?beneficiarioId=...&convenioId=...` para consultar autorizacoes e `POST /api/autorizacoes` para solicitar uma autorizacao de portabilidade. A consulta chama `POST /autorizacoes` no mock e retorna 404 quando nao ha resultados. A criacao valida que `beneficiarioId` e o UUID de um beneficiario local, chama `POST /portabilidades` no mock, grava `autorizacao_id` e `data_autorizacao` no beneficiario e retorna 201 com `{ "autorizacaoId": "..." }`. Dentro da rede do Compose, o backend acessa o servico `mock-autorizacoes` em `http://mock-autorizacoes:3001`. A porta `3001` tambem fica publicada localmente para verificacoes.

O endpoint `GET /api/beneficiarios/{beneficiarioId}/agenda` recebe o UUID local do beneficiario e retorna itens com `parcelaId`, `convenioId`, `valor`, `dataDesconto` e `status`. O backend localiza seus contratos, exige que todos usem o mesmo convenio e envia o par `beneficiarioId`/`convenioId` ao mock por `POST /agenda`. O mock retorna uma lista deterministica de parcelas, com ao menos uma `ABERTA`; os demais itens podem estar `ABERTA` ou `LIQUIDADA`. Sem contrato, a API retorna 404; se houver mais de um convenio para o beneficiario, retorna 409.

O mock retorna `{ "autorizacoes": [...] }` para consultas; os registros sao dados ficticios fixos. A criacao no mock retorna um UUID fixo de autorizacao. Os dados da agenda sao deterministicos: o mesmo par beneficiario/convenio produz as mesmas parcelas.

O backend consulta todas as solicitacoes `PENDENTE` a cada minuto (intervalo configuravel por `PORTABILIDADE_SOLICITACOES_INTERVALO_CONSULTA_MS`, em milissegundos). O mock mantem cada solicitacao `PENDENTE` nos primeiros cinco minutos desde `data_solicitacao`; depois disso retorna um resultado terminal deterministico por `solicitacao_id`: `CONFIRMADA` ou `REJEITADA`, com motivo permitido quando rejeitada. Ao confirmar, o backend cria o contrato, consulta a agenda e persiste as parcelas na mesma transacao. Solicitacoes rejeitadas nao criam contrato nem parcelas.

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
