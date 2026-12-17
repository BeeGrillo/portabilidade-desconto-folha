# Telas do projeto

## Home (primeiro acesso)

título: portabilidade de convênio
formulário de acesso: usuário e senha (no protótipo aceitará qualquer par de usuário e senha)
botão de submit: Entrar
botão de recuperar senha: sem borda, sem sublinhado, texto "Recuperar a senha"

## Tela administrativa
 
menu superior: consultar autorização, acompanhar solicitações, sair

título: dashboard

tabela carregada por GET /api/solicitacoes/recentes, com até 5 solicitações ordenadas pela data de atualização. Cada item contém protocolo, dataSolicitacao, dataAtualizacao (Instant em ISO-8601) e status ("PENDENTE" | "CONFIRMADA" | "REJEITADA"). Sem registros, a API retorna uma lista vazia.

Gráfico de barras com número de contratos com status "CONFIRMADA" por mês, mostrar os últimos 5 meses. Neste momento faça mock de valores entre 20 e 150.

## Tela de consulta de autorização

formulário de consulta:
    input: 
        nome: beneficiarioId
        label:"Código do usuário"
        type: UUID
    input:
        nome: convenioId
        label: "Código do convênio"
        type: UUID
    submit: buscar

Exibir os campos retornados em autorizacoes. Se houver autorização, exibir botão de visualização; se a API retornar 404, exibir a ação de criar autorização.
GET /api/autorizacoes recebe beneficiarioId e convenioId como query parameters. Retorna 200 com { "autorizacoes": [...] } ou 404 quando não houver autorização. Ao selecionar "Criar autorização", enviar POST /api/autorizacoes com { "beneficiarioId": "UUID", "convenioId": "UUID" }; o backend exige que o beneficiarioId já exista localmente e retorna 201 com { "autorizacaoId": "UUID" }.

## Tela de exibição da autorização

Existindo uma autorização para o par beneficiarioId e convenioId, na visualização de autorização exibir os seguintes dados:

    Pessoa Beneficiada: string (nome)
    Código Beneficiada: UUID (beneficiarioId)
    Código do convênio: UUID (convenioId)
    Data início: Date YYYY-MM-DD
    Pagamentos da autorização: table
        Data de vencimento: YYYY-MM-DD
        Valor (R$): número JSON
        Status: "ABERTA" | "LIQUIDADA" | "ATRASADA"

    Botão de ação: Solicitar Portabilidade
        POST /api/solicitacoes com { "beneficiarioId": "UUID", "convenioId": "UUID" }
        Só pode ser usado após a consulta encontrar uma autorização.
        O backend confirma que a autorização existe e cria a solicitação com status PENDENTE.
        Retorna 201 com { "protocolo": "UUID" }; o UUID da solicitação é interno.

A API de operação de portabilidade também aceita POST /api/operacoes-portabilidade com:
    beneficiarioId: UUID
    parcelas: UUID[]
    credorCessionario: string
    contaRecebimento: { banco: string, agencia: string, conta: string }
    assinatura: string (valor opaco obrigatório; não validado criptograficamente)
Retorna 202 com { "protocolo": "UUID" }. Os IDs de parcela devem estar na agenda autorizada do beneficiário.
GET /api/operacoes-portabilidade/{protocolo} retorna 200 com status e motivoRejeicao.
O status fica PENDENTE até o processamento periódico. O backend mantém a rota /api/solicitacoes usada pela tela atual.

A agenda é consultada em GET /api/beneficiarios/{beneficiarioId}/agenda. O convenioId é associado ao beneficiário e preenchido pelo cadastro local ou ao registrar uma autorização. A API exige autorização e consulta o mock mesmo antes de existir contrato local. Retorna parcelaId (UUID), convenioId, valor (número), dataDesconto (YYYY-MM-DD) e status.

## Tela de acompanhar solicitação

formulário de consulta:
    input: 
        name: protocolo
        label:"Número de Protocolo"
        type: string
    
    submit: Buscar

Ao abrir a tela, consultar GET /api/solicitacoes/recentes para exibir até cinco solicitações reais.
Ao buscar um protocolo, consultar GET /api/solicitacoes/{protocolo}. Retorna 200 com:
    protocolo: string (UUID)
    beneficiarioId: UUID
    nomeBeneficiario: string
    convenioId: UUID
    dataSolicitacao: Instant em ISO-8601
    dataAtualizacao: Instant em ISO-8601
    status: "PENDENTE" | "CONFIRMADA" | "REJEITADA"
    motivoRejeicao: string ou null
Retorna 404 quando não houver solicitação para o protocolo.
Se não houver solicitações recentes: exibir mensagem de estado vazio.