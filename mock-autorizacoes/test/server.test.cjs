const assert = require("node:assert/strict");
const crypto = require("node:crypto");
const { after, before, test } = require("node:test");
const { createServer } = require("../server.cjs");

const SECRET = "a-local-test-secret-with-at-least-32-bytes";
const MESSAGE_ID = "53e31325-df1c-4bd9-b503-cb46c7e21c33";
const BENEFICIARIO_ID = "11111111-1111-4111-8111-111111111111";
const CONVENIO_ID = "aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa";
let server;
let baseUrl;

before(async () => {
  server = createServer({ secret: SECRET });
  await new Promise((resolve) => server.listen(0, "127.0.0.1", resolve));
  baseUrl = `http://127.0.0.1:${server.address().port}`;
});

after(async () => {
  await new Promise((resolve, reject) => {
    server.close((error) => (error ? reject(error) : resolve()));
  });
});

function createSignature(prefix, body) {
  return `sha256=${crypto.createHmac("sha256", SECRET)
    .update(prefix, "utf8")
    .update(body)
    .digest("hex")}`;
}

async function postSigned(path, body, options = {}) {
  const timestamp = options.timestamp || String(Math.floor(Date.now() / 1000));
  const messageId = options.messageId || MESSAGE_ID;
  const signature = options.signature || createSignature(
    `request\nPOST\n${path}\n${timestamp}\n${messageId}\n`,
    Buffer.from(body, "utf8"),
  );
  return fetch(`${baseUrl}${path}`, {
    method: "POST",
    headers: {
      "content-type": options.contentType || "application/json",
      "x-message-timestamp": timestamp,
      "x-message-id": messageId,
      "x-message-signature": signature,
    },
    body,
  });
}

function postAuthorizations(body, options = {}) {
  return postSigned("/autorizacoes", body, options);
}

test("returns mock authorizations for a matching beneficiary and agreement", async () => {
  const requestBody = JSON.stringify({
    beneficiarioId: BENEFICIARIO_ID,
    convenioId: CONVENIO_ID,
  });
  const response = await postAuthorizations(requestBody);
  const responseBody = Buffer.from(await response.arrayBuffer());
  const payload = JSON.parse(responseBody.toString("utf8"));
  const timestamp = response.headers.get("x-message-timestamp");
  const messageId = response.headers.get("x-message-id");
  const expectedResponseSignature = createSignature(
    `response\n200\n/autorizacoes\n${timestamp}\n${messageId}\n`,
    responseBody,
  );

  assert.equal(response.status, 200);
  assert.equal(messageId, MESSAGE_ID);
  assert.equal(response.headers.get("x-message-signature"), expectedResponseSignature);
  assert.equal(payload.autorizacoes.length, 2);
  assert.equal(payload.autorizacoes[0].beneficiarioId, BENEFICIARIO_ID);
  assert.equal(payload.autorizacoes[0].convenioId, CONVENIO_ID);
  assert.deepEqual(Object.keys(payload.autorizacoes[0]), [
    "codigoAutorizacao",
    "beneficiario",
    "beneficiarioId",
    "convenioId",
    "dataInicio",
    "pagamentosPendentes",
  ]);
  assert.equal(payload.autorizacoes[0].pagamentosPendentes[0].status, "ABERTA");
});

test("returns the same portability authorization ID for the same request", async () => {
  const body = JSON.stringify({
    beneficiarioId: BENEFICIARIO_ID,
    convenioId: CONVENIO_ID,
  });
  const response = await postSigned("/portabilidades", body);
  const responseBody = Buffer.from(await response.arrayBuffer());
  const payload = JSON.parse(responseBody.toString("utf8"));
  const repeatedResponse = await postSigned("/portabilidades", body);
  const repeatedPayload = await repeatedResponse.json();
  const timestamp = response.headers.get("x-message-timestamp");
  const messageId = response.headers.get("x-message-id");
  const expectedResponseSignature = createSignature(
    `response\n201\n/portabilidades\n${timestamp}\n${messageId}\n`,
    responseBody,
  );

  assert.equal(response.status, 201);
  assert.equal(payload.autorizacaoId, "d65fcf04-8b78-4e15-8a61-801db924eab2");
  assert.equal(repeatedResponse.status, 201);
  assert.equal(repeatedPayload.autorizacaoId, payload.autorizacaoId);
  assert.equal(response.headers.get("x-message-signature"), expectedResponseSignature);
});

test("returns a stable agenda with an open installment for the same beneficiary and agreement", async () => {
  const body = JSON.stringify({
    beneficiarioId: BENEFICIARIO_ID,
    convenioId: CONVENIO_ID,
  });
  const response = await postSigned("/agenda", body);
  const payload = await response.json();
  const repeatedResponse = await postSigned("/agenda", body);
  const repeatedPayload = await repeatedResponse.json();

  assert.equal(response.status, 200);
  assert.equal(repeatedResponse.status, 200);
  assert.deepEqual(repeatedPayload, payload);
  assert.ok(payload.parcelas.length >= 1);
  assert.ok(payload.parcelas.some((parcela) => parcela.status === "ABERTA"));
  assert.ok(payload.parcelas.every((parcela) => (
    ["ABERTA", "LIQUIDADA"].includes(parcela.status)
    && parcela.convenioId === CONVENIO_ID
    && /^[0-9a-f-]{36}$/.test(parcela.parcelaId)
    && /^\d{4}-\d{2}-\d{2}$/.test(parcela.dataDesconto)
  )));
});

test("keeps a solicitation pending for its first five minutes", async () => {
  const body = JSON.stringify({
    solicitacaoId: "7b6fc28e-313a-45d7-b67a-38f5bfc9df04",
    dataSolicitacao: new Date(Date.now() - 60_000).toISOString(),
  });
  const response = await postSigned("/solicitacoes/status", body);
  const repeatedResponse = await postSigned("/solicitacoes/status", body);

  assert.equal(response.status, 200);
  assert.deepEqual(await response.json(), {
    solicitacaoId: "7b6fc28e-313a-45d7-b67a-38f5bfc9df04",
    status: "PENDENTE",
    motivoRejeicao: null,
  });
  assert.deepEqual(await repeatedResponse.json(), {
    solicitacaoId: "7b6fc28e-313a-45d7-b67a-38f5bfc9df04",
    status: "PENDENTE",
    motivoRejeicao: null,
  });
});

test("returns the same terminal status and rejection reason for an old solicitation", async () => {
  const body = JSON.stringify({
    solicitacaoId: "7b6fc28e-313a-45d7-b67a-38f5bfc9df04",
    dataSolicitacao: new Date(Date.now() - 6 * 60_000).toISOString(),
  });
  const response = await postSigned("/solicitacoes/status", body);
  const payload = await response.json();
  const repeatedResponse = await postSigned("/solicitacoes/status", body);
  const repeatedPayload = await repeatedResponse.json();

  assert.equal(response.status, 200);
  assert.deepEqual(repeatedPayload, payload);
  assert.ok(["CONFIRMADA", "REJEITADA"].includes(payload.status));
  if (payload.status === "REJEITADA") {
    assert.ok([
      "Pendências com o convênio atual",
      "Pendência de documentos",
    ].includes(payload.motivoRejeicao));
  } else {
    assert.equal(payload.motivoRejeicao, undefined);
  }
});

test("rejects portability requests with missing required fields", async () => {
  const response = await postSigned("/portabilidades", JSON.stringify({
    beneficiarioId: "",
    convenioId: CONVENIO_ID,
  }));

  assert.equal(response.status, 400);
  assert.ok(response.headers.get("x-message-signature"));
});

test("returns an empty authorization list when there is no match", async () => {
  const response = await postAuthorizations(JSON.stringify({
    beneficiarioId: "99999999-9999-4999-8999-999999999999",
    convenioId: CONVENIO_ID,
  }));

  assert.equal(response.status, 200);
  assert.deepEqual(await response.json(), { autorizacoes: [] });
});

test("rejects malformed JSON and missing required fields with signed errors", async () => {
  const malformedResponse = await postAuthorizations("{");
  assert.equal(malformedResponse.status, 400);
  assert.ok(malformedResponse.headers.get("x-message-signature"));

  const invalidFieldsResponse = await postAuthorizations(JSON.stringify({
    beneficiarioId: "",
    convenioId: CONVENIO_ID,
  }));
  assert.equal(invalidFieldsResponse.status, 400);
});

test("rejects requests that are not JSON", async () => {
  const response = await postAuthorizations("{}", { contentType: "text/plain" });

  assert.equal(response.status, 415);
  assert.ok(response.headers.get("x-message-signature"));
});

test("rejects invalid signatures and expired timestamps", async () => {
  const body = JSON.stringify({
    beneficiarioId: BENEFICIARIO_ID,
    convenioId: CONVENIO_ID,
  });
  const invalidSignatureResponse = await postAuthorizations(body, {
    signature: `sha256=${"0".repeat(64)}`,
  });
  assert.equal(invalidSignatureResponse.status, 401);

  const expiredTimestamp = String(Math.floor(Date.now() / 1000) - 301);
  const expiredResponse = await postAuthorizations(body, { timestamp: expiredTimestamp });
  assert.equal(expiredResponse.status, 401);
});
