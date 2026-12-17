# Portabilidade de desconto em folha

Aplicacao de demonstracao para consultar autorizacoes e acompanhar solicitacoes de portabilidade de convenios com desconto em folha.

## Componentes

- `backend/`: API Java 21 com Spring Boot, Maven e PostgreSQL.
- `frontend/`: interface React/Vite servida por Nginx. As chamadas `/api/...` sao encaminhadas ao backend.
- `mock-autorizacoes/`: servico Node.js sem dependencias externas que simula o sistema de autorizacoes.
- `db/init/`: schema SQL de inicializacao do PostgreSQL local.

O login e o grafico mensal do dashboard sao demonstrativos. As telas de consulta de autorizacoes, solicitacoes recentes, acompanhamento por protocolo e agenda usam a API; as solicitacoes e os dados de beneficiarios, contratos e parcelas sao persistidos no banco local conforme o fluxo. A consulta de autorizacoes e a agenda consultam o mock externo. O mock nao representa um servico de producao nem contem dados reais.

## Iniciar o ambiente local

Requisitos: Docker Compose e OpenSSL para gerar o segredo local.

Na raiz do repositorio:

```sh
cp .env.example .env
openssl rand -hex 32
# Defina o valor gerado como AUTORIZACOES_HMAC_SECRET no arquivo .env
docker compose up --build
```

Servicos locais:

| Componente | Endereco |
| --- | --- |
| Frontend | `http://localhost:3000` |
| API backend | `http://localhost:8080` |
| Health do backend | `http://localhost:8080/health` |
| Mock de autorizacoes | `http://localhost:3001` (limitado a localhost) |
| PostgreSQL | `localhost:5432` |

O backend acessa o PostgreSQL pelo hostname `db` e o mock pelo hostname `mock-autorizacoes` dentro da rede do Compose. O Nginx encaminha as requisicoes do navegador iniciadas por `/api` ao backend.

O Compose usa por padrao o banco `portabilidade` e as credenciais locais `app`/`app`. Para altera-las, configure `POSTGRES_DB`, `POSTGRES_USER` e `POSTGRES_PASSWORD` no ambiente antes de iniciar os servicos. Esses valores sao apenas para desenvolvimento e nao devem ser usados em producao.

Para parar os servicos sem remover os dados:

```sh
docker compose down
```

### Executar componentes individualmente

Para executar os processos fora do Compose, instale Java 21 e Maven para o backend, Node.js 22 e npm para o frontend e mock, e mantenha um PostgreSQL acessivel. O banco local pode continuar no Compose:

```sh
docker compose up -d db
```

Gere um segredo com `openssl rand -hex 32` e use o mesmo valor no backend e no mock. Nos comandos abaixo, substitua `<segredo-gerado>` por esse valor. Se tiver alterado as credenciais do PostgreSQL, atualize tambem as variaveis de conexao. O banco precisa estar inicializado; se o volume ja existia antes das alteracoes de schema, aplique a migracao descrita em [Banco de dados local](#banco-de-dados-local).

**Terminal 1: mock da Central de Convenios**

```sh
cd mock-autorizacoes
export AUTORIZACOES_HMAC_SECRET="<segredo-gerado>"
node server.cjs
```

**Terminal 2: backend**

```sh
cd backend
export AUTORIZACOES_HMAC_SECRET="<segredo-gerado>"
export AUTORIZACOES_MOCK_BASE_URL="http://localhost:3001"
export SPRING_DATASOURCE_URL="jdbc:postgresql://localhost:5432/portabilidade"
export SPRING_DATASOURCE_USERNAME="app"
export SPRING_DATASOURCE_PASSWORD="app"
mvn spring-boot:run
```

**Terminal 3: frontend para desenvolvimento visual**

```sh
cd frontend
npm ci
npm run dev -- --host 0.0.0.0
```

O Vite disponibiliza a interface em `http://localhost:5173`. Essa execucao isolada serve a interface, mas o Vite nao tem proxy `/api` configurado neste projeto. Para testar o fluxo integrado do navegador com o backend, use o Compose: o frontend servido pelo Nginx encaminha `/api` ao backend. O mock independente fica disponivel em `http://localhost:3001/health`.

## Banco de dados local

Na primeira inicializacao com o volume vazio, o PostgreSQL executa os scripts de `db/init/` em ordem de nome. O schema atual cria as tabelas `beneficiario`, `contrato`, `solicitacao_portabilidade` e `parcela`, com chaves, restricoes e indices. Os scripts criam a estrutura, mas nao inserem beneficiarios de exemplo.

Os scripts sao um bootstrap descartavel para validacao local/dev, nao um mecanismo de migracao de producao. O volume `postgres_data` preserva os dados e alteracoes nos scripts nao modificam um banco ja inicializado. Para atualizar um banco local ja existente com os campos da operacao, aplique `db/migrations/002-operacao-portabilidade.sql`:

```sh
docker compose exec -T db psql -U "${POSTGRES_USER:-app}" -d "${POSTGRES_DB:-portabilidade}" < db/migrations/002-operacao-portabilidade.sql
```

Essa migracao e aditiva e tenta preencher `beneficiario.convenio_id` a partir de contratos/solicitacoes antigas quando ha somente um convenio conhecido. Beneficiarios sem esse historico precisam ter o convenio informado no cadastro local. Para apagar o banco local e recria-lo, execute `docker compose down -v` e depois `docker compose up --build`. Use `-v` somente se puder descartar os dados.

Em producao, configure o backend para acessar a base ja provisionada no servidor e use o processo de schema desse ambiente. Nao copie as credenciais locais nem o segredo HMAC para arquivos versionados.

## Decisoes arquiteturais

- O backend concentra validacao, regras de negocio e persistencia. Controllers recebem e respondem pelos contratos HTTP; services coordenam regras e integracoes; repositories e JPA acessam o PostgreSQL.
- O PostgreSQL e a fonte de dados persistentes para beneficiarios, autorizacoes registradas localmente, solicitacoes, contratos e parcelas. No Compose, `db` e o hostname interno; processos executados no host usam `localhost`.
- O frontend usa caminhos relativos `/api/...`. No ambiente integrado, o Nginx serve os arquivos estaticos e encaminha essas chamadas ao backend, sem exigir que o navegador conheca o endereco interno do servico.
- A Central de Convenios e substituida localmente por um processo Node.js separado. A fronteira HTTP e a assinatura HMAC exercitam o formato e a integridade das mensagens sem depender de um ambiente externo.
- O processamento de solicitacoes pendentes e periodico, com intervalo padrao de um minuto. Chamadas de rede ao mock acontecem fora da transacao; antes de persistir, o backend relê e bloqueia a solicitacao e confirma que ela continua `PENDENTE`.
- Os scripts em `db/init/` inicializam bancos locais vazios. A migracao versionada cobre a atualizacao local aditiva documentada; a evolucao do schema de producao deve seguir o processo de mudanca de banco adotado naquele ambiente.

## Bibliotecas e runtimes

| Componente | Biblioteca/runtime | Uso e justificativa |
| --- | --- | --- |
| Backend | Java 21 e Spring Boot 3.5 | Plataforma da API e configuracao da aplicacao. |
| Backend | `spring-boot-starter-web` | Controllers REST, cliente HTTP e serializacao JSON. |
| Backend | `spring-boot-starter-validation` | Validacao declarativa dos dados recebidos pela API. |
| Backend | `spring-boot-starter-data-jpa` | Mapeamento das entidades e acesso transacional ao banco. |
| Backend | PostgreSQL JDBC Driver | Conexao JDBC do backend ao PostgreSQL. |
| Backend | `spring-boot-starter-test` | Testes automatizados dos controllers e servicos. |
| Frontend | React e React DOM (`^19.1.0`) | Interface declarativa e renderizacao no navegador. |
| Frontend | Vite (`^6.3.5`) | Servidor de desenvolvimento e build dos arquivos estaticos. |
| Mock | Node.js, `node:http` e `node:crypto` | Servidor HTTP e HMAC; o mock nao usa dependencias npm de terceiros. |
| Ambiente local | PostgreSQL 16, Nginx e Docker Compose | Persistencia local, servico dos arquivos do frontend/proxy e orquestracao reproduzivel. |

## API do backend

| Metodo e rota | Comportamento |
| --- | --- |
| `GET /health` | Retorna HTTP 200 quando o backend esta disponivel. |
| `GET /api/autorizacoes?beneficiarioId={UUID}&convenioId={UUID}` | Consulta o servico externo simulado. Retorna HTTP 200 com `{ "autorizacoes": [...] }` ou 404 quando nao ha autorizacao. |
| `POST /api/autorizacoes` | Recebe `{ "beneficiarioId": "UUID", "convenioId": "UUID" }`, exige beneficiario existente no banco, solicita a autorizacao ao mock e grava o identificador e a data no beneficiario. Retorna HTTP 201 com `{ "autorizacaoId": "UUID" }`. |
| `POST /api/solicitacoes` | Recebe os mesmos identificadores, confirma a autorizacao no servico externo, exige beneficiario existente no banco e cria uma solicitacao interna `PENDENTE`. Retorna HTTP 201 com `{ "protocolo": "UUID" }`. |
| `POST /api/operacoes-portabilidade` | Recebe beneficiario, IDs das parcelas selecionadas, credor cessionario, conta de recebimento e assinatura opaca. Confirma autorizacao e parcelas antes de persistir a operacao `PENDENTE`. Retorna HTTP 202 com `{ "protocolo": "UUID" }`. |
| `GET /api/operacoes-portabilidade/{protocolo}` | Retorna HTTP 200 com `{ "status": "PENDENTE|CONFIRMADA|REJEITADA", "motivoRejeicao": "string|null" }`; enquanto pendente, responde 200 com `PENDENTE` (nao usa 204/Retry-After). |
| `GET /api/solicitacoes/recentes` | Retorna uma lista, possivelmente vazia, com ate cinco solicitacoes ordenadas pela atualizacao mais recente. Cada item inclui protocolo, IDs e nome do beneficiario, datas, status e motivo de rejeicao. |
| `GET /api/solicitacoes/{protocolo}` | Consulta uma solicitacao pelo protocolo. Retorna os mesmos dados de uma solicitacao recente ou HTTP 404 quando nao encontrada. |
| `GET /api/beneficiarios/{beneficiarioId}/agenda` | Exige convenio associado e autorizacao valida, e consulta a agenda no mock mesmo antes de existir contrato. Retorna parcelas; 404 se o beneficiario nao existe, 409 se nao ha convenio associado. |

Os identificadores `beneficiarioId` e `convenioId` sao fornecidos externamente; `solicitacaoId`, `contratoId` e protocolo sao internos. O `convenioId` fica associado ao beneficiario no cadastro local e tambem e salvo quando a autorizacao e registrada. A agenda requer autorizacao, mas nao requer contrato local. Uma operacao confirmada cria contrato e persiste apenas as parcelas selecionadas; uma rejeitada nao cria contrato nem parcelas. Os status sao `PENDENTE`, `CONFIRMADA` e `REJEITADA`; os status de parcela aceitos sao `ABERTA`, `LIQUIDADA` e `ATRASADA`.

A interface atual ainda usa `POST /api/solicitacoes` para o fluxo simplificado. O novo endpoint de operacoes esta disponivel para clientes que enviem os campos completos; o formulario da interface ainda nao coleta credor, conta de recebimento, parcelas selecionadas e assinatura.

## Mock e processamento de solicitacoes

O backend integra-se ao mock por requisicoes `POST` assinadas para `/autorizacoes`, `/portabilidades`, `/agenda` e `/solicitacoes/status`. Os dados do mock sao ficticios: a criacao de autorizacao retorna um ID fixo e a agenda deterministica retorna tres parcelas para o mesmo par beneficiario/convenio, incluindo parcelas `ABERTA`.

O mock da Central aceita identificadores UUID e fornece um conjunto fixo de autorizacoes para consulta. A agenda e calculada de forma deterministica a partir do par beneficiario/convenio, para que consultas repetidas retornem os mesmos IDs e valores. O backend usa esses resultados para validar a autorizacao e as parcelas selecionadas antes de registrar a operacao. O mock nao consulta sistemas reais, nao persiste cadastros da Central e nao deve ser usado como fonte de dados de producao.

O backend consulta as solicitacoes `PENDENTE` a cada minuto por padrao. O intervalo pode ser alterado pela propriedade `portabilidade.solicitacoes.intervalo-consulta-ms` (por exemplo, pela variavel `PORTABILIDADE_SOLICITACOES_INTERVALO_CONSULTA_MS`). O mock mantem cada solicitacao pendente nos primeiros cinco minutos desde a criacao; depois retorna um resultado terminal deterministico por solicitacao: `CONFIRMADA` ou `REJEITADA`. A rejeicao inclui um dos motivos permitidos: `Pendências com o convênio atual` ou `Pendência de documentos`.

As chamadas de rede para obter o status e, quando aplicavel, a agenda sao feitas fora da transacao de persistencia. Antes de gravar o resultado, o backend relê e bloqueia a solicitacao e confirma que ela ainda esta `PENDENTE`.

## Integridade das mensagens

Backend e mock usam HMAC-SHA256 com o segredo compartilhado `AUTORIZACOES_HMAC_SECRET`, obrigatorio e com pelo menos 32 bytes. Gere um segredo local com `openssl rand -hex 32` e mantenha-o em `.env`, que nao deve ser versionado. Em outros ambientes, injete-o por um gerenciador de segredos.

As mensagens usam os cabecalhos `X-Message-Timestamp`, `X-Message-Id` e `X-Message-Signature`. A assinatura cobre o metodo e caminho da requisicao (ou o status da resposta), timestamp, identificador e bytes exatos do corpo. Mensagens com timestamp fora da tolerancia de cinco minutos ou assinatura invalida sao rejeitadas. HMAC valida autenticidade e integridade, mas nao cifra o conteudo.

## Trade-offs e limitacoes

- O mock deterministico facilita testes repetidos, mas nao representa latencia, disponibilidade, dados ou regras completas da Central de Convenios.
- O scheduler simplifica o acompanhamento sem exigir callback da Central; em contrapartida, uma mudanca de status pode levar ate aproximadamente um intervalo de consulta para aparecer.
- O backend responde `200` com `PENDENTE` na consulta de status, em vez de `204` com `Retry-After`. Isso mantem uma resposta JSON uniforme, mas deixa a politica e o intervalo de nova consulta a cargo do cliente.
- O HMAC autentica e protege a integridade das mensagens entre backend e mock, mas nao cifra o conteudo. Fora do ambiente local, use TLS e proteja/rotacione o segredo por um gerenciador de segredos.
- A assinatura enviada na criacao da operacao e armazenada como texto opaco: o backend nao valida certificado, identidade do signatario ou validade juridica.
- O frontend ainda tem partes demonstrativas: o login aceita qualquer usuario e senha nao vazios, o grafico mensal nao vem da API e a interface nao coleta todos os campos do novo endpoint `/api/operacoes-portabilidade`.
- O bootstrap do banco local e simples e o volume persiste entre execucoes. Isso evita apagar dados acidentalmente, mas exige aplicar a migracao local documentada quando o banco ja foi inicializado; nao substitui uma estrategia completa de migracoes para producao.

## Testes

```sh
cd backend && mvn test
cd ../mock-autorizacoes && node --test
```
