BEGIN;

ALTER TABLE beneficiario
    ADD COLUMN IF NOT EXISTS convenio_id VARCHAR(100);

ALTER TABLE solicitacao_portabilidade
    ADD COLUMN IF NOT EXISTS credor_cessionario TEXT,
    ADD COLUMN IF NOT EXISTS conta_recebimento_banco TEXT,
    ADD COLUMN IF NOT EXISTS conta_recebimento_agencia TEXT,
    ADD COLUMN IF NOT EXISTS conta_recebimento_conta TEXT,
    ADD COLUMN IF NOT EXISTS assinatura TEXT;

WITH convenio_por_beneficiario AS (
    SELECT beneficiario_id, MIN(convenio_id) AS convenio_id
    FROM (
        SELECT beneficiario_id, convenio_id FROM contrato
        UNION
        SELECT beneficiario_id, convenio_id FROM solicitacao_portabilidade
    ) convenios
    GROUP BY beneficiario_id
    HAVING COUNT(DISTINCT convenio_id) = 1
)
UPDATE beneficiario beneficiario
SET convenio_id = convenio_por_beneficiario.convenio_id
FROM convenio_por_beneficiario
WHERE beneficiario.beneficiario_id = convenio_por_beneficiario.beneficiario_id
  AND beneficiario.convenio_id IS NULL;

CREATE TABLE IF NOT EXISTS solicitacao_portabilidade_parcela (
    solicitacao_id UUID NOT NULL
        REFERENCES solicitacao_portabilidade(solicitacao_id) ON DELETE CASCADE,
    parcela_id UUID NOT NULL,
    PRIMARY KEY (solicitacao_id, parcela_id)
);

COMMIT;
