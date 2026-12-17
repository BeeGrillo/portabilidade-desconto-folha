import React, { useEffect, useState } from "react";

const monthlyValues = [76, 124, 92, 148, 116];
const UUID_HTML_PATTERN = "[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}";
const uuidPattern = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;
const datePattern = /^\d{4}-\d{2}-\d{2}$/;
const parcelStatuses = new Set(["ABERTA", "LIQUIDADA", "ATRASADA"]);
const solicitationStatuses = new Set(["PENDENTE", "CONFIRMADA", "REJEITADA"]);

function Icon({ name, className = "" }) {
  const paths = {
    arrow: <path d="M4 10h12m-5-5 5 5-5 5" />,
    search: (
      <>
        <circle cx="8.5" cy="8.5" r="5.5" />
        <path d="m13 13 4 4" />
      </>
    ),
    list: (
      <>
        <path d="M8 5h9M8 10h9M8 15h9" />
        <circle cx="4" cy="5" r=".7" fill="currentColor" />
        <circle cx="4" cy="10" r=".7" fill="currentColor" />
        <circle cx="4" cy="15" r=".7" fill="currentColor" />
      </>
    ),
    logout: (
      <>
        <path d="M10 4H5.5A1.5 1.5 0 0 0 4 5.5v9A1.5 1.5 0 0 0 5.5 16H10" />
        <path d="M9 10h8m-3-3 3 3-3 3" />
      </>
    ),
    document: (
      <>
        <path d="M6 3.75h6l4 4v8.5a1.5 1.5 0 0 1-1.5 1.5h-8A1.5 1.5 0 0 1 5 16.25v-11a1.5 1.5 0 0 1 1.5-1.5Z" />
        <path d="M12 4v4h4M8 12h5m-5 3h5" />
      </>
    ),
    back: <path d="m12 4-6 6 6 6M6 10h12" />,
    close: <path d="m5 5 10 10M15 5 5 15" />,
    chart: (
      <>
        <path d="M4 17V9h3v8m3 0V4h3v13m3 0v-6h3v6" />
        <path d="M3 18h16" />
      </>
    ),
  };

  return (
    <svg
      aria-hidden="true"
      className={`icon ${className}`}
      viewBox="0 0 20 20"
      fill="none"
      stroke="currentColor"
      strokeLinecap="round"
      strokeLinejoin="round"
      strokeWidth="1.7"
    >
      {paths[name]}
    </svg>
  );
}

function Brand({ onClick }) {
  return (
    <button className="brand" type="button" onClick={onClick}>
      <span className="brand-mark" aria-hidden="true">P</span>
      <span className="brand-copy">
        <strong>Portabilidade</strong>
        <small>Convênio com desconto em folha</small>
      </span>
    </button>
  );
}

function StatusBadge({ status }) {
  const statusClass = status.toLowerCase();
  return <span className={`status-badge status-${statusClass}`}>{status}</span>;
}

function formatDate(value) {
  if (!value) return "—";
  const date = value.slice(0, 10);
  if (!datePattern.test(date)) return "—";
  const [year, month, day] = date.split("-");
  return `${day}/${month}/${year}`;
}

function formatCurrency(value) {
  return new Intl.NumberFormat("pt-BR", {
    style: "currency",
    currency: "BRL",
  }).format(value);
}

function isAuthorization(value) {
  return value
    && typeof value.codigoAutorizacao === "string"
    && typeof value.beneficiario === "string"
    && uuidPattern.test(value.beneficiarioId)
    && uuidPattern.test(value.convenioId)
    && typeof value.dataInicio === "string"
    && datePattern.test(value.dataInicio)
    && Array.isArray(value.pagamentosPendentes)
    && value.pagamentosPendentes.every((payment) => (
      payment
      && typeof payment.dataVencimento === "string"
      && datePattern.test(payment.dataVencimento)
      && typeof payment.valor === "number"
      && parcelStatuses.has(payment.status)
    ));
}

function isAgendaInstallment(value) {
  return value
    && uuidPattern.test(value.parcelaId)
    && uuidPattern.test(value.convenioId)
    && typeof value.valor === "number"
    && Number.isFinite(value.valor)
    && value.valor >= 0
    && typeof value.dataDesconto === "string"
    && datePattern.test(value.dataDesconto)
    && parcelStatuses.has(value.status);
}

function isRecentSolicitation(value) {
  return value
    && typeof value.protocolo === "string"
    && value.protocolo.trim() !== ""
    && uuidPattern.test(value.beneficiarioId)
    && typeof value.nomeBeneficiario === "string"
    && uuidPattern.test(value.convenioId)
    && typeof value.dataSolicitacao === "string"
    && Number.isFinite(Date.parse(value.dataSolicitacao))
    && typeof value.dataAtualizacao === "string"
    && Number.isFinite(Date.parse(value.dataAtualizacao))
    && solicitationStatuses.has(value.status)
    && (value.motivoRejeicao === null || typeof value.motivoRejeicao === "string");
}

function toTrackingRequest(value) {
  return {
    protocol: value.protocolo,
    beneficiary: value.nomeBeneficiario,
    beneficiaryCode: value.beneficiarioId,
    openedAt: value.dataSolicitacao,
    updatedAt: value.dataAtualizacao,
    status: value.status,
    rejectionReason: value.motivoRejeicao,
  };
}

async function getApiError(response) {
  const payload = await response.json().catch(() => null);
  return typeof payload?.erro === "string"
    ? payload.erro
    : `A API retornou HTTP ${response.status}.`;
}

async function createAuthorization(beneficiarioId, convenioId) {
  const response = await fetch("/api/autorizacoes", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ beneficiarioId, convenioId }),
  });
  if (!response.ok) throw new Error(await getApiError(response));

  const payload = await response.json();
  if (!uuidPattern.test(payload?.autorizacaoId)) {
    throw new Error("A API retornou um identificador de autorização inválido.");
  }
  return payload.autorizacaoId;
}

async function createSolicitation(beneficiarioId, convenioId) {
  const response = await fetch("/api/solicitacoes", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ beneficiarioId, convenioId }),
  });
  if (!response.ok) throw new Error(await getApiError(response));

  const payload = await response.json();
  if (!uuidPattern.test(payload?.protocolo)) {
    throw new Error("A API retornou um protocolo inválido.");
  }
  return payload.protocolo;
}

function LoginScreen({ onLogin }) {
  const [username, setUsername] = useState("");
  const [password, setPassword] = useState("");
  const [message, setMessage] = useState("");

  function handleSubmit(event) {
    event.preventDefault();
    onLogin();
  }

  return (
    <main className="login-screen">
      <section className="login-aside">
        <Brand />
        <div className="login-aside-content">
          <span className="eyebrow">AMBIENTE CORPORATIVO</span>
          <h1>Gestão de portabilidade, com clareza em cada etapa.</h1>
          <p>
            Consulte autorizações e acompanhe solicitações de portabilidade
            dos convênios da sua empresa.
          </p>
          <div className="login-aside-note">
            <span className="note-dot" />
            Acesso seguro para operadores
          </div>
        </div>
        <span className="login-aside-footer">Plataforma de uso interno</span>
      </section>

      <section className="login-panel">
        <div className="login-card">
          <span className="login-kicker">BEM-VINDO(A)</span>
          <h2>Portabilidade de Convênio</h2>
          <p className="login-description">
            Entre com seus dados de operador para acessar a plataforma.
          </p>
          <form className="login-form" onSubmit={handleSubmit}>
            <label htmlFor="username">Usuário</label>
            <input
              id="username"
              name="usuario"
              type="text"
              autoComplete="username"
              placeholder="Digite seu usuário"
              value={username}
              onChange={(event) => setUsername(event.target.value)}
              required
            />
            <label htmlFor="password">Senha</label>
            <input
              id="password"
              name="senha"
              type="password"
              autoComplete="current-password"
              placeholder="Digite sua senha"
              value={password}
              onChange={(event) => setPassword(event.target.value)}
              required
            />
            {message && <p className="form-message" role="status">{message}</p>}
            <button className="primary-button login-submit" type="submit">
              Entrar <Icon name="arrow" />
            </button>
          </form>
          <button
            className="recover-button"
            type="button"
            onClick={() =>
              setMessage(
                "Para recuperar sua senha, entre em contato com o administrador da sua empresa.",
              )
            }
          >
            Recuperar a senha
          </button>
          <div className="prototype-note">
            Protótipo: qualquer usuário e senha são aceitos.
          </div>
        </div>
      </section>
    </main>
  );
}

function AdminHeader({ activeScreen, onNavigate, onLogout }) {
  return (
    <header className="admin-header">
      <div className="admin-header-inner">
        <Brand onClick={() => onNavigate("dashboard")} />
        <nav className="admin-nav" aria-label="Menu principal">
          <button
            className={activeScreen.startsWith("authorization") ? "active" : ""}
            type="button"
            onClick={() => onNavigate("authorizations")}
          >
            <Icon name="search" />
            Consultar autorização
          </button>
          <button
            className={activeScreen === "tracking" ? "active" : ""}
            type="button"
            onClick={() => onNavigate("tracking")}
          >
            <Icon name="list" />
            Acompanhar solicitações
          </button>
          <button className="logout-button" type="button" onClick={onLogout}>
            <Icon name="logout" />
            Sair
          </button>
        </nav>
      </div>
    </header>
  );
}

function PageHeading({ eyebrow, title, description, children }) {
  return (
    <div className="page-heading">
      <div>
        {eyebrow && <span className="page-eyebrow">{eyebrow}</span>}
        <h1>{title}</h1>
        {description && <p>{description}</p>}
      </div>
      {children}
    </div>
  );
}

function Dashboard({ onNavigate }) {
  const [requests, setRequests] = useState([]);
  const [requestsLoading, setRequestsLoading] = useState(true);
  const [requestsError, setRequestsError] = useState("");

  useEffect(() => {
    const controller = new AbortController();

    async function loadRecentRequests() {
      try {
        const response = await fetch("/api/solicitacoes/recentes", {
          signal: controller.signal,
        });
        if (!response.ok) throw new Error(await getApiError(response));

        const payload = await response.json();
        if (!Array.isArray(payload) || !payload.every(isRecentSolicitation)) {
          throw new Error("A API retornou solicitações em formato inválido.");
        }
        setRequests(payload);
      } catch (requestError) {
        if (controller.signal.aborted) return;
        setRequestsError(
          requestError instanceof Error
            ? requestError.message
            : "Não foi possível consultar as solicitações recentes.",
        );
      } finally {
        if (!controller.signal.aborted) setRequestsLoading(false);
      }
    }

    loadRecentRequests();
    return () => controller.abort();
  }, []);

  const latestRequests = requests;
  const chartData = monthlyValues.map((value, index) => {
    const date = new Date();
    date.setDate(1);
    date.setMonth(date.getMonth() - (monthlyValues.length - index - 1));
    return {
      month: date.toLocaleDateString("pt-BR", { month: "short" }).replace(".", ""),
      value,
    };
  });

  return (
    <>
      <PageHeading
        eyebrow="VISÃO GERAL"
        title="Dashboard"
        description="Acompanhe as movimentações recentes e o volume de contratos confirmados."
      >
        <span className="operator-pill">
          <span className="operator-avatar">OP</span>
          Operador
        </span>
      </PageHeading>
      <div className="demo-data-notice" role="note">
        O gráfico mensal usa valores de demonstração; a tabela de solicitações recentes consulta o backend.
      </div>

      <section className="dashboard-grid">
        <article className="panel chart-panel">
          <div className="panel-heading">
            <div className="panel-title-wrap">
              <span className="panel-icon"><Icon name="chart" /></span>
              <div>
                <h2>Contratos confirmados</h2>
                <p>Volume mensal · últimos 5 meses</p>
              </div>
            </div>
            <span className="chart-legend"><span /> Confirmadas</span>
          </div>
          <div
            className="chart-plot"
            role="img"
            aria-label={`Contratos confirmados: ${chartData.map((item) => `${item.month}: ${item.value}`).join(", ")}`}
          >
            <div className="chart-y-axis" aria-hidden="true">
              <span>150</span>
              <span>100</span>
              <span>50</span>
              <span>0</span>
            </div>
            <div className="chart-columns">
              {chartData.map((item) => (
                <div className="chart-column" key={item.month}>
                  <span className="chart-value">{item.value}</span>
                  <div className="chart-bar-area">
                    <span
                      className="chart-bar"
                      style={{ height: `${(item.value / 150) * 100}%` }}
                    />
                  </div>
                  <span className="chart-month">{item.month}</span>
                </div>
              ))}
            </div>
          </div>
        </article>

        <article className="panel dashboard-summary">
          <span className="summary-icon"><Icon name="document" /></span>
          <span className="summary-label">Solicitações registradas</span>
          <strong>{requestsLoading || requestsError ? "—" : requests.length}</strong>
          <span className="summary-caption">
            Até 5 solicitações mais recentes retornadas pelo backend
          </span>
          <button
            className="inline-link"
            type="button"
            onClick={() => onNavigate("tracking")}
          >
            Ver solicitações <Icon name="arrow" />
          </button>
        </article>
      </section>

      <section className="panel table-panel dashboard-table-panel">
        <div className="panel-heading">
          <div>
            <h2>Solicitações atualizadas recentemente</h2>
            <p>As 5 movimentações mais recentes</p>
          </div>
          <button
            className="secondary-button"
            type="button"
            onClick={() => onNavigate("tracking")}
          >
            Ver todas
          </button>
        </div>
        <div className="table-scroll">
          <table>
            <thead>
              <tr>
                <th>Código da solicitação</th>
                <th>Data de abertura</th>
                <th>Status atual</th>
                <th>Atualização do status</th>
              </tr>
            </thead>
            <tbody>
              {requestsLoading && (
                <tr><td className="dashboard-load-state" colSpan="4">Carregando solicitações...</td></tr>
              )}
              {requestsError && (
                <tr><td className="dashboard-load-state dashboard-load-error" colSpan="4" role="alert">
                  {requestsError}
                </td></tr>
              )}
              {!requestsLoading && !requestsError && latestRequests.length === 0 && (
                <tr><td className="dashboard-load-state" colSpan="4">Nenhuma solicitação encontrada.</td></tr>
              )}
              {!requestsLoading && !requestsError && latestRequests.map((request) => (
                <tr key={request.protocolo}>
                  <td className="code-cell">{request.protocolo}</td>
                  <td>{formatDate(request.dataSolicitacao)}</td>
                  <td><StatusBadge status={request.status} /></td>
                  <td>{formatDate(request.dataAtualizacao)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </section>
    </>
  );
}

function AuthorizationSearch({ onViewAuthorization }) {
  const [beneficiarioId, setBeneficiarioId] = useState("");
  const [convenioId, setConvenioId] = useState("");
  const [results, setResults] = useState([]);
  const [searched, setSearched] = useState(false);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");
  const [creatingAuthorization, setCreatingAuthorization] = useState(false);
  const [createError, setCreateError] = useState("");
  const [createMessage, setCreateMessage] = useState("");

  async function handleSubmit(event) {
    event.preventDefault();
    setSearched(true);
    setLoading(true);
    setError("");
    setCreateError("");
    setCreateMessage("");
    setResults([]);

    const query = new URLSearchParams({
      beneficiarioId: beneficiarioId.trim(),
      convenioId: convenioId.trim(),
    });

    try {
      const response = await fetch(`/api/autorizacoes?${query}`);
      if (response.status === 404) return;
      if (!response.ok) throw new Error(await getApiError(response));

      const payload = await response.json();
      if (
        !payload
        || !Array.isArray(payload.autorizacoes)
        || !payload.autorizacoes.every(isAuthorization)
      ) {
        throw new Error("A API retornou autorizações em formato inválido.");
      }
      setResults(payload.autorizacoes);
    } catch (requestError) {
      setError(
        requestError instanceof Error
          ? requestError.message
          : "Não foi possível consultar as autorizações.",
      );
    } finally {
      setLoading(false);
    }
  }

  async function handleCreateAuthorization() {
    setCreatingAuthorization(true);
    setCreateError("");
    setCreateMessage("");
    try {
      const authorizationId = await createAuthorization(
        beneficiarioId.trim(),
        convenioId.trim(),
      );
      setCreateMessage(`Autorização criada. Identificador: ${authorizationId}`);
    } catch (requestError) {
      setCreateError(
        requestError instanceof Error
          ? requestError.message
          : "Não foi possível criar a autorização.",
      );
    } finally {
      setCreatingAuthorization(false);
    }
  }

  return (
    <>
      <PageHeading
        eyebrow="CONSULTAS"
        title="Consultar autorização"
        description="Localize as autorizações de convênio vinculadas ao beneficiário."
      />
      <section className="panel search-panel">
        <form className="search-form" onSubmit={handleSubmit}>
          <div className="field-group">
            <label htmlFor="beneficiarioId">Código do beneficiário</label>
            <input
              id="beneficiarioId"
              name="beneficiarioId"
              type="text"
              placeholder="11111111-1111-4111-8111-111111111111"
              pattern={UUID_HTML_PATTERN}
              value={beneficiarioId}
              onChange={(event) => setBeneficiarioId(event.target.value)}
              required
            />
          </div>
          <div className="field-group">
            <label htmlFor="convenioId">Código do convênio</label>
            <input
              id="convenioId"
              name="convenioId"
              type="text"
              placeholder="aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa"
              pattern={UUID_HTML_PATTERN}
              value={convenioId}
              onChange={(event) => setConvenioId(event.target.value)}
              required
            />
          </div>
          <button className="primary-button search-submit" type="submit" disabled={loading}>
            <Icon name="search" /> {loading ? "Consultando..." : "Buscar"}
          </button>
        </form>
      </section>

      {error && <div className="notice-banner" role="alert">{error}</div>}

      {searched && !loading && !error && results.length > 0 && (
        <section className="panel table-panel results-panel" aria-live="polite">
          <div className="panel-heading">
            <div>
              <h2>Autorizações encontradas</h2>
              <p>{results.length} resultado(s) para o beneficiário informado</p>
            </div>
            <span className="result-count">{results.length}</span>
          </div>
          <div className="table-scroll">
            <table>
              <thead>
                <tr>
                  <th>Código da autorização</th>
                  <th>Pessoa beneficiada</th>
                  <th>Convênio</th>
                  <th>Data início</th>
                  <th><span className="sr-only">Ação</span></th>
                </tr>
              </thead>
              <tbody>
                {results.map((authorization) => (
                  <tr key={authorization.codigoAutorizacao}>
                    <td className="code-cell">{authorization.codigoAutorizacao}</td>
                    <td>{authorization.beneficiario}</td>
                    <td className="code-cell">{authorization.convenioId}</td>
                    <td>{formatDate(authorization.dataInicio)}</td>
                    <td className="action-cell">
                      <button
                        className="table-action"
                        type="button"
                        onClick={() => onViewAuthorization(authorization)}
                      >
                        Visualizar <Icon name="arrow" />
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </section>
      )}

      {searched && !loading && !error && results.length === 0 && (
        <section className="empty-state panel" aria-live="polite">
          <span className="empty-icon"><Icon name="search" /></span>
          <h2>Não foram encontrados convênios</h2>
          <p>Confira os códigos informados e tente novamente.</p>
          <button
            className="primary-button"
            type="button"
            onClick={handleCreateAuthorization}
            disabled={creatingAuthorization}
          >
            {creatingAuthorization ? "Criando..." : "Criar autorização"}
          </button>
          {createMessage && <p className="creation-message" role="status">{createMessage}</p>}
          {createError && <p className="creation-error" role="alert">{createError}</p>}
        </section>
      )}
    </>
  );
}

function AuthorizationDetail({ authorization, onBack }) {
  const [submitting, setSubmitting] = useState(false);
  const [message, setMessage] = useState("");
  const [requestError, setRequestError] = useState(false);
  const [agenda, setAgenda] = useState([]);
  const [agendaLoading, setAgendaLoading] = useState(true);
  const [agendaError, setAgendaError] = useState("");
  const [agendaMessage, setAgendaMessage] = useState("");

  useEffect(() => {
    const controller = new AbortController();
    setAgenda([]);
    setAgendaLoading(true);
    setAgendaError("");
    setAgendaMessage("");

    async function loadAgenda() {
      try {
        const response = await fetch(
          `/api/beneficiarios/${encodeURIComponent(authorization.beneficiarioId)}/agenda`,
          { signal: controller.signal },
        );
        if (response.status === 404) {
          setAgendaMessage(await getApiError(response));
          return;
        }
        if (!response.ok) throw new Error(await getApiError(response));

        const payload = await response.json();
        if (
          !Array.isArray(payload)
          || payload.length === 0
          || !payload.every(isAgendaInstallment)
        ) {
          throw new Error("A API retornou uma agenda em formato inválido.");
        }
        setAgenda(payload);
      } catch (requestFailure) {
        if (controller.signal.aborted) return;
        setAgendaError(
          requestFailure instanceof Error
            ? requestFailure.message
            : "Não foi possível consultar a agenda do convênio.",
        );
      } finally {
        if (!controller.signal.aborted) setAgendaLoading(false);
      }
    }

    loadAgenda();
    return () => controller.abort();
  }, [authorization.beneficiarioId]);

  async function handleCreateSolicitation() {
    setSubmitting(true);
    setMessage("");
    setRequestError(false);
    try {
      const protocol = await createSolicitation(
        authorization.beneficiarioId,
        authorization.convenioId,
      );
      setMessage(`Solicitação criada. Protocolo: ${protocol}`);
    } catch (requestFailure) {
      setRequestError(true);
      setMessage(
        requestFailure instanceof Error
          ? requestFailure.message
          : "Não foi possível solicitar a portabilidade.",
      );
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <>
      <PageHeading
        eyebrow="DETALHES DA AUTORIZAÇÃO"
        title="Dados da autorização"
        description={`Autorização ${authorization.codigoAutorizacao}`}
      >
        <button className="secondary-button back-button" type="button" onClick={onBack}>
          <Icon name="back" /> Voltar à consulta
        </button>
      </PageHeading>

      <section className="panel detail-panel">
        <div className="panel-heading">
          <div>
            <h2>Dados da pessoa beneficiada</h2>
            <p>Informações vinculadas à autorização selecionada</p>
          </div>
          <span className="detail-agreement">{authorization.convenioId}</span>
        </div>
        <div className="detail-fields">
          <div className="detail-field">
            <span>Pessoa beneficiada</span>
            <strong>{authorization.beneficiario}</strong>
          </div>
          <div className="detail-field">
            <span>Código beneficiada</span>
            <strong className="code-cell">{authorization.beneficiarioId}</strong>
          </div>
          <div className="detail-field">
            <span>Data início</span>
            <strong>{formatDate(authorization.dataInicio)}</strong>
          </div>
          <div className="detail-field">
            <span>Código da autorização</span>
            <strong className="code-cell">{authorization.codigoAutorizacao}</strong>
          </div>
        </div>
      </section>

      <section className="panel table-panel payments-panel">
        <div className="panel-heading">
          <div>
            <h2>Pagamentos informados na autorização</h2>
            <p>Parcelas e situação retornadas pelo serviço de autorizações</p>
          </div>
          <span className="result-count">{authorization.pagamentosPendentes.length}</span>
        </div>
        <div className="table-scroll">
          <table>
            <thead>
              <tr>
                <th>Data de vencimento</th>
                <th>Valor (R$)</th>
                <th>Status</th>
              </tr>
            </thead>
            <tbody>
              {authorization.pagamentosPendentes.map((payment) => (
                <tr key={`${authorization.codigoAutorizacao}-${payment.dataVencimento}`}>
                  <td>{formatDate(payment.dataVencimento)}</td>
                  <td>{formatCurrency(payment.valor)}</td>
                  <td><StatusBadge status={payment.status} /></td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </section>

      <section className="panel table-panel payments-panel">
        <div className="panel-heading">
          <div>
            <h2>Agenda do contrato</h2>
            <p>Parcelas consultadas na API do backend</p>
          </div>
          {!agendaLoading && !agendaError && !agendaMessage && (
            <span className="result-count">{agenda.length}</span>
          )}
        </div>
        {agendaLoading && <p className="agenda-state">Consultando agenda no backend...</p>}
        {agendaError && <div className="notice-banner" role="alert">{agendaError}</div>}
        {agendaMessage && (
          <div className="demo-data-notice" role="status">{agendaMessage}</div>
        )}
        {!agendaLoading && !agendaError && !agendaMessage && (
          <div className="table-scroll">
            <table>
              <thead>
                <tr>
                  <th>Data de desconto</th>
                  <th>Valor (R$)</th>
                  <th>Status</th>
                </tr>
              </thead>
              <tbody>
                {agenda.map((installment) => (
                  <tr key={installment.parcelaId}>
                    <td>{formatDate(installment.dataDesconto)}</td>
                    <td>{formatCurrency(installment.valor)}</td>
                    <td><StatusBadge status={installment.status} /></td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>

      <div className="detail-actions">
        <p>Confira os dados antes de iniciar uma nova solicitação.</p>
        <button
          className="primary-button"
          type="button"
          onClick={handleCreateSolicitation}
          disabled={submitting}
        >
          {submitting ? "Solicitando..." : "Solicitar Portabilidade"} <Icon name="arrow" />
        </button>
      </div>
      {message && (
        <div className="notice-banner" role={requestError ? "alert" : "status"}>
          {message}
        </div>
      )}
    </>
  );
}

function RequestTable({ requests }) {
  return (
    <div className="table-scroll">
      <table>
        <thead>
          <tr>
            <th>Beneficiário</th>
            <th>Número de protocolo</th>
            <th>Data de solicitação</th>
            <th>Data de atualização</th>
            <th>Status</th>
            <th>Motivo rejeição</th>
          </tr>
        </thead>
        <tbody>
          {requests.map((request) => (
            <tr key={request.protocol}>
              <td>
                <span className="beneficiary-name">{request.beneficiary}</span>
                <span className="sub-cell">{request.beneficiaryCode}</span>
              </td>
              <td className="code-cell">{request.protocol}</td>
              <td>{formatDate(request.openedAt)}</td>
              <td>{formatDate(request.updatedAt)}</td>
              <td><StatusBadge status={request.status} /></td>
              <td className="reason-cell">{request.rejectionReason || "—"}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}

function TrackingScreen() {
  const [protocol, setProtocol] = useState("");
  const [submitted, setSubmitted] = useState(false);
  const [requests, setRequests] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [refreshRecent, setRefreshRecent] = useState(0);

  useEffect(() => {
    const controller = new AbortController();

    async function loadRecentRequests() {
      try {
        const response = await fetch("/api/solicitacoes/recentes", {
          signal: controller.signal,
        });
        if (!response.ok) throw new Error(await getApiError(response));

        const payload = await response.json();
        if (!Array.isArray(payload) || !payload.every(isRecentSolicitation)) {
          throw new Error("A API retornou solicitações em formato inválido.");
        }
        setRequests(payload.map(toTrackingRequest));
      } catch (requestError) {
        if (controller.signal.aborted) return;
        setError(
          requestError instanceof Error
            ? requestError.message
            : "Não foi possível consultar as solicitações recentes.",
        );
      } finally {
        if (!controller.signal.aborted) setLoading(false);
      }
    }

    loadRecentRequests();
    return () => controller.abort();
  }, [refreshRecent]);

  async function handleSubmit(event) {
    event.preventDefault();
    setSubmitted(true);
    setLoading(true);
    setError("");
    setRequests([]);

    try {
      const response = await fetch(
        `/api/solicitacoes/${encodeURIComponent(protocol.trim())}`,
      );
      if (response.status === 404) {
        setRequests([]);
        return;
      }
      if (!response.ok) throw new Error(await getApiError(response));

      const payload = await response.json();
      if (!isRecentSolicitation(payload)) {
        throw new Error("A API retornou a solicitação em formato inválido.");
      }
      setRequests([toTrackingRequest(payload)]);
    } catch (requestError) {
      setError(
        requestError instanceof Error
          ? requestError.message
          : "Não foi possível consultar a solicitação.",
      );
    } finally {
      setLoading(false);
    }
  }

  function clearSearch() {
    setProtocol("");
    setSubmitted(false);
    setLoading(true);
    setError("");
    setRefreshRecent((value) => value + 1);
  }

  return (
    <>
      <PageHeading
        eyebrow="ACOMPANHAMENTO"
        title="Acompanhar solicitações"
        description="Consulte o andamento e as atualizações dos protocolos."
      />
      {error && <div className="notice-banner" role="alert">{error}</div>}

      <section className="panel search-panel">
        <form className="search-form tracking-form" onSubmit={handleSubmit}>
          <div className="field-group">
            <label htmlFor="protocolo">Número de Protocolo</label>
            <input
              id="protocolo"
              name="protocolo"
              type="text"
              placeholder="Informe o protocolo"
              value={protocol}
              onChange={(event) => setProtocol(event.target.value)}
              required
            />
          </div>
          <button className="primary-button search-submit" type="submit">
            <Icon name="search" /> Buscar
          </button>
          {submitted && (
            <button className="text-button clear-search" type="button" onClick={clearSearch}>
              Limpar busca
            </button>
          )}
        </form>
      </section>

      {loading ? (
        <section className="panel" role="status">Consultando solicitações...</section>
      ) : requests.length > 0 ? (
        <section className="panel table-panel results-panel">
          <div className="panel-heading">
            <div>
              <h2>{submitted ? "Resultado da consulta" : "Solicitações recentes"}</h2>
              <p>
                {submitted
                  ? "Solicitação encontrada para o protocolo informado"
                  : "Até 5 solicitações com atualização mais recente"}
              </p>
            </div>
            <span className="result-count">{requests.length}</span>
          </div>
          <RequestTable requests={requests} />
        </section>
      ) : error ? null : (
        <section className="empty-state panel" aria-live="polite">
          <span className="empty-icon"><Icon name="search" /></span>
          <h2>{submitted ? "Não há solicitação com esse protocolo" : "Nenhuma solicitação encontrada"}</h2>
          {submitted && <p>Verifique o número informado e faça uma nova busca.</p>}
        </section>
      )}
    </>
  );
}

export default function App() {
  const [activeScreen, setActiveScreen] = useState("login");
  const [selectedAuthorization, setSelectedAuthorization] = useState(null);

  function navigate(screen) {
    setActiveScreen(screen);
  }

  function handleLogout() {
    setSelectedAuthorization(null);
    setActiveScreen("login");
  }

  if (activeScreen === "login") {
    return <LoginScreen onLogin={() => navigate("dashboard")} />;
  }

  return (
    <div className="app-shell">
      <AdminHeader
        activeScreen={activeScreen}
        onNavigate={navigate}
        onLogout={handleLogout}
      />
      <main className="page-container">
        {activeScreen === "dashboard" && (
          <Dashboard onNavigate={navigate} />
        )}
        {activeScreen === "authorizations" && (
          <AuthorizationSearch
            onViewAuthorization={(authorization) => {
              setSelectedAuthorization(authorization);
              navigate("authorizationDetail");
            }}
          />
        )}
        {activeScreen === "authorizationDetail" && selectedAuthorization && (
          <AuthorizationDetail
            authorization={selectedAuthorization}
            onBack={() => navigate("authorizations")}
          />
        )}
        {activeScreen === "tracking" && (
          <TrackingScreen />
        )}
      </main>
      <footer className="app-footer">
        <span>Plataforma de Portabilidade de Convênio de Desconto em Folha</span>
        <span>Ambiente de operação</span>
      </footer>
    </div>
  );
}
