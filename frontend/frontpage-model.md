# Telas do projeto

## Home (primeiro acesso)

título: portabilidade de convênio
formulário de acesso: usuário e senha (no protótipo aceitará qualquer par de usuário e senha)
botão de submit: Entrar
botão de recuperar senha: sem borda, sem sublinhado, texto "Recuperar a senha"

## Tela administrativa
 
menu superior: consultar autorização, acompanhar solicitações, sair

título: dashboard

tabela com até 5 solicitações com alterações mais recentes, exibindo o código da solicitação, data de abertura da solicitação e data da atualização do status. e seus status no presente momento {"PENDENTE", "CONFIRMADA", "REJEITADA"}

Gráfico de barras com número de contratos com status "CONFIRMADA" por mês, mostrar os últimos 5 meses. Neste momento faça mock de valores entre 20 e 150.

## Tela de consulta de autorização

formulário de consulta:
    input: 
        nome: codigo_beneficiario
        label:"Código do usuário"
        type: string
    select:
        nome: convenio
        label: "Convênio atual"
        type:
            opject:
                label: Bradesco
                value: conv_bradesco_01

                label: Sulamérica
                value: conv_sulameri_02

                label: Porto Seguro
                value: conv_portoseg_03

                label: Cielo
                value: conv_cielo_04
    submit: buscar

Exibir lista com autorizações.
Estado inicial: não exibir
Após consulta: exibir lista com resultados e botão de ação "visualizar" a cada linha
Se não houver resultados: exibir mensagem "Não foram encontrados convênios"

## Tela de exibição da autorização

Dados da autorização:
    Pessoa Beneficiada: string
    Código Beneficiada: string
    Data início: Date YYYY-MM-DD
    Pagamentos pendentes: table
        Data de vencimento: YYYY-MM-DD
        Valor (R$): BigDecimal
        Status: "ABERTA" | "PAGA" | "ATRASADA"
    
    Botão de ação: Solicitar Portabilidade

## Tela de acompanhar solicitação

formulário de consulta:
    input: 
        name: protocolo
        label:"Número de Protocolo"
        type: string
    
    submit: Buscar

Exibir lista com solicitações
    Beneficiário: string
    Data de Solicitação: Date YYYY-MM-DD
    Data de Atualização: Date YYYY-MM-DD
    Status: { "PENDENTE" | "CONFIRMADA" | "REJEITADA" }
    Motivo Rejeição: "string ou null"

Estado inicial: exibir 5 solicitações com status alterado mais recentemente
Após consulta: exibir lista com resultados
Se não houver resultados: exibir mensagem "Não há solicitação com esse protocolo"