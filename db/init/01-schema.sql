CREATE TABLE beneficiario (
    beneficiario_id UUID PRIMARY KEY,
    nome_beneficiario VARCHAR(150) NOT NULL,
    convenio_id VARCHAR(100),
    autorizacao_id UUID DEFAULT NULL,
    data_autorizacao TIMESTAMPTZ NULL
);

CREATE TABLE contrato (
    contrato_id UUID PRIMARY KEY,
    convenio_id VARCHAR(100) NOT NULL,
    beneficiario_id UUID NOT NULL REFERENCES beneficiario(beneficiario_id),
    data_consulta TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    data_expirada TIMESTAMPTZ NOT NULL DEFAULT (CURRENT_TIMESTAMP + INTERVAL '90 days')
);

CREATE INDEX contrato_beneficiario_convenio_idx
    ON contrato (beneficiario_id, convenio_id);

CREATE TABLE solicitacao_portabilidade (
    solicitacao_id UUID PRIMARY KEY,
    protocolo VARCHAR(40) NOT NULL UNIQUE,
    beneficiario_id UUID NOT NULL REFERENCES beneficiario(beneficiario_id),
    convenio_id VARCHAR(100) NOT NULL,
    contrato_id UUID REFERENCES contrato(contrato_id),
    data_solicitacao TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    data_atualizacao TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    status VARCHAR(12) NOT NULL,
    motivo_rejeicao VARCHAR(100),
    credor_cessionario TEXT,
    conta_recebimento_banco TEXT,
    conta_recebimento_agencia TEXT,
    conta_recebimento_conta TEXT,
    assinatura TEXT,
    CONSTRAINT solicitacao_portabilidade_status_check
        CHECK (status IN ('PENDENTE', 'CONFIRMADA', 'REJEITADA')),
    CONSTRAINT solicitacao_portabilidade_contrato_check
        CHECK (
            (status = 'CONFIRMADA' AND contrato_id IS NOT NULL)
            OR (status <> 'CONFIRMADA' AND contrato_id IS NULL)
        ),
    CONSTRAINT solicitacao_portabilidade_motivo_check
        CHECK (
            (status = 'REJEITADA' AND motivo_rejeicao IS NOT NULL AND motivo_rejeicao IN (
                'Pendências com o convênio atual',
                'Pendência de documentos'
            ))
            OR (status <> 'REJEITADA' AND motivo_rejeicao IS NULL)
        ),
    CONSTRAINT solicitacao_portabilidade_datas_check
        CHECK (data_atualizacao >= data_solicitacao)
);

CREATE TABLE solicitacao_portabilidade_parcela (
    solicitacao_id UUID NOT NULL
        REFERENCES solicitacao_portabilidade(solicitacao_id) ON DELETE CASCADE,
    parcela_id UUID NOT NULL,
    PRIMARY KEY (solicitacao_id, parcela_id)
);

CREATE INDEX solicitacao_portabilidade_atualizacao_idx
    ON solicitacao_portabilidade (data_atualizacao DESC);

CREATE INDEX solicitacao_portabilidade_contrato_idx
    ON solicitacao_portabilidade (contrato_id);

CREATE INDEX solicitacao_portabilidade_pendente_idx
    ON solicitacao_portabilidade (data_solicitacao, solicitacao_id)
    WHERE status = 'PENDENTE';

CREATE INDEX solicitacao_portabilidade_beneficiario_idx
    ON solicitacao_portabilidade (beneficiario_id);

CREATE TABLE parcela (
    parcela_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    contrato_id UUID NOT NULL REFERENCES contrato(contrato_id),
    parcela_externa_id UUID NOT NULL,
    valor NUMERIC(12, 2) NOT NULL CHECK (valor >= 0),
    data_desconto DATE NOT NULL,
    status VARCHAR(12) NOT NULL,
    CONSTRAINT parcela_externa_por_contrato_unique
        UNIQUE (contrato_id, parcela_externa_id),
    CONSTRAINT parcela_status_check
        CHECK (status IN ('ABERTA', 'LIQUIDADA', 'ATRASADA'))
);

CREATE INDEX parcela_contrato_data_desconto_idx
    ON parcela (contrato_id, data_desconto);
