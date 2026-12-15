const crypto = require("node:crypto");
const http = require("node:http");

const PORT = Number(process.env.PORT || 3001);
const MAX_BODY_BYTES = 16 * 1024;
const PATH = "/autorizacoes";
const TIMESTAMP_TOLERANCE_SECONDS = 300;
const authorizationData = [
  {
    codigoAutorizacao: "AUT-2026-0081",
    beneficiario: "Marina Costa",
    beneficiarioId: "BEN-10001",
    convenioId: "conv_bradesco_01",
    dataInicio: "2023-08-15",
    pagamentosPendentes: [
      { dataVencimento: "2026-12-10", valor: 248.9, status: "ABERTA" },
      { dataVencimento: "2026-11-10", valor: 248.9, status: "PAGA" },
      { dataVencimento: "2026-10-10", valor: 248.9, status: "ATRASADA" },
    ],
  },
  {
    codigoAutorizacao: "AUT-2026-0076",
    beneficiario: "Marina Costa",
    beneficiarioId: "BEN-10001",
    convenioId: "conv_bradesco_01",
    dataInicio: "2022-03-01",
    pagamentosPendentes: [
      { dataVencimento: "2027-01-05", valor: 119.5, status: "ABERTA" },
      { dataVencimento: "2026-12-05", valor: 119.5, status: "ABERTA" },
    ],
  },
  {
    codigoAutorizacao: "AUT-2026-0068",
    beneficiario: "Rafael Nunes",
    beneficiarioId: "BEN-10002",
    convenioId: "conv_sulameri_02",
    dataInicio: "2024-01-22",
    pagamentosPendentes: [
      { dataVencimento: "2026-12-18", valor: 382.75, status: "ABERTA" },
      { dataVencimento: "2026-11-18", valor: 382.75, status: "PAGA" },
    ],
  },
  {
    codigoAutorizacao: "AUT-2026-0059",
    beneficiario: "Joana Lima",
    beneficiarioId: "BEN-10003",
    convenioId: "conv_portoseg_03",
    dataInicio: "2021-11-09",
    pagamentosPendentes: [
      { dataVencimento: "2026-12-20", valor: 94.2, status: "ABERTA" },
    ],
  },
  {
    codigoAutorizacao: "AUT-2026-0042",
    beneficiario: "Pedro Alves",
    beneficiarioId: "BEN-10004",
    convenioId: "conv_cielo_04",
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

function sendSignedJson(response, statusCode, payload, timestamp, messageId, secret) {
  const body = Buffer.from(JSON.stringify(payload), "utf8");
  const canonicalPrefix = `response\n${statusCode}\n${PATH}\n${timestamp}\n${messageId}\n`;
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

async function searchAuthorizations(request, response, secret) {
  const rawBody = await readRawBody(request);
  const timestamp = request.headers["x-message-timestamp"];
  const messageId = request.headers["x-message-id"];

  if (!isFreshTimestamp(timestamp)) {
    throw new HttpError(401, "Timestamp ausente, invalido ou expirado.");
  }
  if (typeof messageId !== "string" || !/^[a-zA-Z0-9-]{1,64}$/.test(messageId)) {
    throw new HttpError(401, "Identificador da mensagem ausente ou invalido.");
  }

  const requestPrefix = `request\nPOST\n${PATH}\n${timestamp}\n${messageId}\n`;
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
    const { beneficiarioId, convenioId } = body;
    if (
      typeof beneficiarioId !== "string"
      || beneficiarioId.trim() === ""
      || typeof convenioId !== "string"
      || convenioId.trim() === ""
    ) {
      throw new HttpError(
        400,
        "Os campos beneficiarioId e convenioId devem ser strings nao vazias.",
      );
    }

    const authorizations = authorizationData.filter(
      (authorization) => authorization.beneficiarioId === beneficiarioId.trim()
        && authorization.convenioId === convenioId.trim(),
    );
    sendSignedJson(response, 200, { autorizacoes: authorizations }, timestamp, messageId, secret);
  } catch (error) {
    if (!(error instanceof HttpError)) throw error;
    sendSignedJson(
      response,
      error.statusCode,
      { erro: error.message },
      timestamp,
      messageId,
      secret,
    );
  }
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

    if (path !== PATH) {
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

    searchAuthorizations(request, response, secret).catch((error) => {
      if (error instanceof HttpError) {
        sendJson(response, error.statusCode, { erro: error.message });
        return;
      }

      console.error("Falha inesperada ao consultar autorizacoes.", error);
      sendJson(response, 500, { erro: "Falha interna ao consultar autorizacoes." });
    });
  });
}

if (require.main === module) {
  createServer().listen(PORT, "0.0.0.0", () => {
    console.log(`Mock de autorizacoes ouvindo na porta ${PORT}.`);
  });
}

module.exports = { createServer };
