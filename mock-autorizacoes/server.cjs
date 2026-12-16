const crypto = require("node:crypto");
const http = require("node:http");

const PORT = Number(process.env.PORT || 3001);
const MAX_BODY_BYTES = 16 * 1024;
const AUTHORIZATIONS_PATH = "/autorizacoes";
const PORTABILITIES_PATH = "/portabilidades";
const AGENDA_PATH = "/agenda";
const SOLICITATION_STATUS_PATH = "/solicitacoes/status";
const MOCK_AUTHORIZATION_ID = "d65fcf04-8b78-4e15-8a61-801db924eab2";
const TIMESTAMP_TOLERANCE_SECONDS = 300;
const SOLICITATION_PENDING_MILLISECONDS = 5 * 60 * 1000;
const UUID_PATTERN = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;
const authorizationData = [
  {
    codigoAutorizacao: "AUT-2026-0081",
    beneficiario: "Marina Costa",
    beneficiarioId: "11111111-1111-4111-8111-111111111111",
    convenioId: "aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa",
    dataInicio: "2023-08-15",
    pagamentosPendentes: [
      { dataVencimento: "2026-12-10", valor: 248.9, status: "ABERTA" },
      { dataVencimento: "2026-11-10", valor: 248.9, status: "LIQUIDADA" },
      { dataVencimento: "2026-10-10", valor: 248.9, status: "ATRASADA" },
    ],
  },
  {
    codigoAutorizacao: "AUT-2026-0076",
    beneficiario: "Marina Costa",
    beneficiarioId: "11111111-1111-4111-8111-111111111111",
    convenioId: "aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa",
    dataInicio: "2022-03-01",
    pagamentosPendentes: [
      { dataVencimento: "2027-01-05", valor: 119.5, status: "ABERTA" },
      { dataVencimento: "2026-12-05", valor: 119.5, status: "ABERTA" },
    ],
  },
  {
    codigoAutorizacao: "AUT-2026-0068",
    beneficiario: "Rafael Nunes",
    beneficiarioId: "22222222-2222-4222-8222-222222222222",
    convenioId: "bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb",
    dataInicio: "2024-01-22",
    pagamentosPendentes: [
      { dataVencimento: "2026-12-18", valor: 382.75, status: "ABERTA" },
      { dataVencimento: "2026-11-18", valor: 382.75, status: "LIQUIDADA" },
    ],
  },
  {
    codigoAutorizacao: "AUT-2026-0059",
    beneficiario: "Joana Lima",
    beneficiarioId: "33333333-3333-4333-8333-333333333333",
    convenioId: "cccccccc-cccc-4ccc-8ccc-cccccccccccc",
    dataInicio: "2021-11-09",
    pagamentosPendentes: [
      { dataVencimento: "2026-12-20", valor: 94.2, status: "ABERTA" },
    ],
  },
  {
    codigoAutorizacao: "AUT-2026-0042",
    beneficiario: "Pedro Alves",
    beneficiarioId: "44444444-4444-4444-8444-444444444444",
    convenioId: "dddddddd-dddd-4ddd-8ddd-dddddddddddd",
    dataInicio: "2025-02-14",
    pagamentosPendentes: [
      { dataVencimento: "2027-01-14", valor: 560, status: "ABERTA" },
      { dataVencimento: "2026-12-14", valor: 560, status: "ABERTA" },
    ],
  },
];

class HttpError extends Error {
  constructor(statusCode, message) {
    super(message);
    this.statusCode = statusCode;
  }
}

function isFreshTimestamp(timestamp) {
  if (typeof timestamp !== "string" || !/^\d+$/.test(timestamp)) return false;
  const issuedAt = Number(timestamp);
  const now = Math.floor(Date.now() / 1000);
  return Number.isSafeInteger(issuedAt)
    && Math.abs(now - issuedAt) <= TIMESTAMP_TOLERANCE_SECONDS;
}

function createSignature(secret, canonicalPrefix, body) {
  return crypto.createHmac("sha256", secret)
    .update(canonicalPrefix, "utf8")
    .update(body)
    .digest();
}

function signatureMatches(secret, canonicalPrefix, body, signature) {
  const match = typeof signature === "string"
    ? /^sha256=([a-f0-9]{64})$/.exec(signature)
    : null;
  if (!match) return false;

  const expected = createSignature(secret, canonicalPrefix, body);
  const received = Buffer.from(match[1], "hex");
  return received.length === expected.length
    && crypto.timingSafeEqual(received, expected);
}

function sendJson(response, statusCode, payload, headers = {}) {
  const body = Buffer.from(JSON.stringify(payload), "utf8");
  response.writeHead(statusCode, {
    "content-type": "application/json; charset=utf-8",
    "content-length": body.length,
    "cache-control": "no-store",
    ...headers,
  });
  response.end(body);
}

function sendSignedJson(response, statusCode, payload, timestamp, messageId, secret, path) {
  const body = Buffer.from(JSON.stringify(payload), "utf8");
  const canonicalPrefix = `response\n${statusCode}\n${path}\n${timestamp}\n${messageId}\n`;
  const signature = `sha256=${createSignature(secret, canonicalPrefix, body).toString("hex")}`;

  sendJson(response, statusCode, payload, {
    "x-message-timestamp": timestamp,
    "x-message-id": messageId,
    "x-message-signature": signature,
  });
}

async function readRawBody(request) {
  const chunks = [];
  let totalBytes = 0;
  let bodyTooLarge = false;

  for await (const chunk of request) {
    totalBytes += chunk.length;
    if (totalBytes > MAX_BODY_BYTES) {
      bodyTooLarge = true;
      chunks.length = 0;
    } else if (!bodyTooLarge) {
      chunks.push(chunk);
    }
  }

  if (bodyTooLarge) {
    throw new HttpError(413, "Corpo da requisicao excede o limite permitido.");
  }

  return Buffer.concat(chunks);
}

function parseJsonBody(rawBody) {
  let body;
  try {
    body = JSON.parse(rawBody.toString("utf8"));
  } catch (error) {
    if (error instanceof SyntaxError) {
      throw new HttpError(400, "O corpo da requisicao deve conter JSON valido.");
    }
    throw error;
  }

  if (body === null || typeof body !== "object" || Array.isArray(body)) {
    throw new HttpError(400, "O corpo da requisicao deve ser um objeto JSON.");
  }
  return body;
}

function readAuthorizationIdentifiers(body) {
  const { beneficiarioId, convenioId } = body;
  if (
    typeof beneficiarioId !== "string"
    || !UUID_PATTERN.test(beneficiarioId.trim())
    || typeof convenioId !== "string"
    || !UUID_PATTERN.test(convenioId.trim())
  ) {
    throw new HttpError(
      400,
      "Os campos beneficiarioId e convenioId devem ser UUIDs validos.",
    );
  }
  return {
    beneficiarioId: beneficiarioId.trim(),
    convenioId: convenioId.trim(),
  };
}

function deterministicUuid(seed) {
  const bytes = crypto.createHash("sha256").update(seed, "utf8").digest().subarray(0, 16);
  bytes[6] = (bytes[6] & 0x0f) | 0x50;
  bytes[8] = (bytes[8] & 0x3f) | 0x80;
  const hex = bytes.toString("hex");
  return `${hex.slice(0, 8)}-${hex.slice(8, 12)}-${hex.slice(12, 16)}-${hex.slice(16, 20)}-${hex.slice(20)}`;
}

async function handleSignedJsonRequest(request, response, secret, path, action) {
  const rawBody = await readRawBody(request);
  const timestamp = request.headers["x-message-timestamp"];
  const messageId = request.headers["x-message-id"];

  if (!isFreshTimestamp(timestamp)) {
    throw new HttpError(401, "Timestamp ausente, invalido ou expirado.");
  }
  if (typeof messageId !== "string" || !/^[a-zA-Z0-9-]{1,64}$/.test(messageId)) {
    throw new HttpError(401, "Identificador da mensagem ausente ou invalido.");
  }

  const requestPrefix = `request\nPOST\n${path}\n${timestamp}\n${messageId}\n`;
  if (!signatureMatches(
    secret,
    requestPrefix,
    rawBody,
    request.headers["x-message-signature"],
  )) {
    throw new HttpError(401, "Assinatura da requisicao invalida.");
  }

  try {
    const contentType = (request.headers["content-type"] || "")
      .split(";")[0]
      .trim()
      .toLowerCase();
    if (contentType !== "application/json") {
      throw new HttpError(415, "Envie o corpo usando Content-Type application/json.");
    }

    const body = parseJsonBody(rawBody);
    const result = action(body);
    sendSignedJson(
      response,
      result.statusCode,
      result.payload,
      timestamp,
      messageId,
      secret,
      path,
    );
  } catch (error) {
    if (!(error instanceof HttpError)) throw error;
    sendSignedJson(
      response,
      error.statusCode,
      { erro: error.message },
      timestamp,
      messageId,
      secret,
      path,
    );
  }
}

function searchAuthorizations(request, response, secret) {
  return handleSignedJsonRequest(
    request,
    response,
    secret,
    AUTHORIZATIONS_PATH,
    (body) => {
      const { beneficiarioId, convenioId } = readAuthorizationIdentifiers(body);
      const authorizations = authorizationData.filter(
        (authorization) => authorization.beneficiarioId === beneficiarioId
          && authorization.convenioId === convenioId,
      );
      return { statusCode: 200, payload: { autorizacoes: authorizations } };
    },
  );
}

function createPortability(request, response, secret) {
  return handleSignedJsonRequest(
    request,
    response,
    secret,
    PORTABILITIES_PATH,
    (body) => {
      readAuthorizationIdentifiers(body);
      return { statusCode: 201, payload: { autorizacaoId: MOCK_AUTHORIZATION_ID } };
    },
  );
}

function getAgenda(request, response, secret) {
  return handleSignedJsonRequest(
    request,
    response,
    secret,
    AGENDA_PATH,
    (body) => {
      const { beneficiarioId, convenioId } = readAuthorizationIdentifiers(body);
      const pair = `${beneficiarioId}\n${convenioId}`;
      const parcelas = [
        {
          parcelaId: deterministicUuid(`${pair}\n1`),
          convenioId,
          valor: 248.9,
          dataDesconto: "2027-01-10",
          status: "ABERTA",
        },
        {
          parcelaId: deterministicUuid(`${pair}\n2`),
          convenioId,
          valor: 248.9,
          dataDesconto: "2027-02-10",
          status: "ABERTA",
        },
        {
          parcelaId: deterministicUuid(`${pair}\n3`),
          convenioId,
          valor: 248.9,
          dataDesconto: "2027-03-10",
          status: "LIQUIDADA",
        },
      ];
      return { statusCode: 200, payload: { parcelas } };
    },
  );
}

function getSolicitationStatus(request, response, secret) {
  return handleSignedJsonRequest(
    request,
    response,
    secret,
    SOLICITATION_STATUS_PATH,
    (body) => {
      if (
        !body
        || typeof body.solicitacaoId !== "string"
        || !/^[0-9a-f]{8}-[0-9a-f]{4}-[1-8][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/i
          .test(body.solicitacaoId)
        || typeof body.dataSolicitacao !== "string"
      ) {
        throw new HttpError(400, "Informe solicitacaoId e dataSolicitacao validos.");
      }

      const submittedAt = Date.parse(body.dataSolicitacao);
      if (!Number.isFinite(submittedAt)) {
        throw new HttpError(400, "dataSolicitacao deve ser uma data ISO valida.");
      }

      let payload = {
        solicitacaoId: body.solicitacaoId,
        status: "PENDENTE",
        motivoRejeicao: null,
      };
      if (Date.now() - submittedAt >= SOLICITATION_PENDING_MILLISECONDS) {
        const outcome = crypto.createHash("sha256")
          .update(body.solicitacaoId.toLowerCase(), "utf8")
          .digest();
        if (outcome[0] % 2 === 0) {
          payload = { solicitacaoId: body.solicitacaoId, status: "CONFIRMADA" };
        } else {
          payload = {
            solicitacaoId: body.solicitacaoId,
            status: "REJEITADA",
            motivoRejeicao: outcome[1] % 2 === 0
              ? "Pendências com o convênio atual"
              : "Pendência de documentos",
          };
        }
      }

      return { statusCode: 200, payload };
    },
  );
}

function createServer({ secret = process.env.AUTORIZACOES_HMAC_SECRET } = {}) {
  if (typeof secret !== "string" || Buffer.byteLength(secret, "utf8") < 32) {
    throw new Error("AUTORIZACOES_HMAC_SECRET deve conter pelo menos 32 bytes.");
  }

  return http.createServer((request, response) => {
    const path = (request.url || "").split("?")[0];

    if (path === "/health" && request.method === "GET") {
      sendJson(response, 200, { status: "UP" });
      return;
    }

    if (
      path !== AUTHORIZATIONS_PATH
      && path !== PORTABILITIES_PATH
      && path !== AGENDA_PATH
      && path !== SOLICITATION_STATUS_PATH
    ) {
      sendJson(response, 404, { erro: "Rota nao encontrada." });
      return;
    }

    if (request.method !== "POST") {
      sendJson(
        response,
        405,
        { erro: "Metodo nao permitido." },
        { allow: "POST" },
      );
      return;
    }

    const handler = path === AUTHORIZATIONS_PATH
      ? searchAuthorizations
      : path === PORTABILITIES_PATH
        ? createPortability
          : path === AGENDA_PATH
            ? getAgenda
            : getSolicitationStatus;
    handler(request, response, secret).catch((error) => {
      if (error instanceof HttpError) {
        sendJson(response, error.statusCode, { erro: error.message });
        return;
      }

      console.error("Falha inesperada ao processar mensagem de autorizacoes.", error);
      sendJson(response, 500, { erro: "Falha interna ao processar autorizacoes." });
    });
  });
}

if (require.main === module) {
  createServer().listen(PORT, "0.0.0.0", () => {
    console.log(`Mock de autorizacoes ouvindo na porta ${PORT}.`);
  });
}

module.exports = { createServer };
