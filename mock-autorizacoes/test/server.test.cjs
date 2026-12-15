const assert = require("node:assert/strict");
const crypto = require("node:crypto");
const { after, before, test } = require("node:test");
const { createServer } = require("../server.cjs");

const SECRET = "a-local-test-secret-with-at-least-32-bytes";
const MESSAGE_ID = "53e31325-df1c-4bd9-b503-cb46c7e21c33";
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

async function postAuthorizations(body, options = {}) {
  const timestamp = options.timestamp || String(Math.floor(Date.now() / 1000));
  const messageId = options.messageId || MESSAGE_ID;
  const signature = options.signature || createSignature(
    `request\nPOST\n/autorizacoes\n${timestamp}\n${messageId}\n`,
    Buffer.from(body, "utf8"),
  );
  return fetch(`${baseUrl}/autorizacoes`, {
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

test("returns mock authorizations for a matching beneficiary and agreement", async () => {
  const requestBody = JSON.stringify({
    beneficiarioId: "BEN-10001",
    convenioId: "conv_bradesco_01",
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

test("returns an empty authorization list when there is no match", async () => {
  const response = await postAuthorizations(JSON.stringify({
    beneficiarioId: "BEN-00000",
    convenioId: "conv_bradesco_01",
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
    convenioId: "conv_bradesco_01",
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
    beneficiarioId: "BEN-10001",
    convenioId: "conv_bradesco_01",
  });
  const invalidSignatureResponse = await postAuthorizations(body, {
    signature: `sha256=${"0".repeat(64)}`,
  });
  assert.equal(invalidSignatureResponse.status, 401);

  const expiredTimestamp = String(Math.floor(Date.now() / 1000) - 301);
  const expiredResponse = await postAuthorizations(body, { timestamp: expiredTimestamp });
  assert.equal(expiredResponse.status, 401);
});
