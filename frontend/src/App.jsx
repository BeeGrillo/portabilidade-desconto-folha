import React, { useMemo, useState } from "react";

const agreements = [
  { label: "Bradesco", value: "conv_bradesco_01" },
  { label: "Sulamérica", value: "conv_sulameri_02" },
  { label: "Porto Seguro", value: "conv_portoseg_03" },
  { label: "Cielo", value: "conv_cielo_04" },
];

const authorizationData = [
  {
    authorizationCode: "AUT-2026-0081",
    beneficiary: "Marina Costa",
    beneficiaryCode: "BEN-10001",
    agreement: "Bradesco",
    agreementId: "conv_bradesco_01",
    startDate: "2023-08-15",
    payments: [
      { dueDate: "2026-12-10", amount: 248.9, status: "ABERTA" },
      { dueDate: "2026-11-10", amount: 248.9, status: "PAGA" },
      { dueDate: "2026-10-10", amount: 248.9, status: "ATRASADA" },
    ],
  },
  {
    authorizationCode: "AUT-2026-0076",
    beneficiary: "Marina Costa",
    beneficiaryCode: "BEN-10001",
    agreement: "Bradesco",
    agreementId: "conv_bradesco_01",
    startDate: "2022-03-01",
    payments: [
      { dueDate: "2027-01-05", amount: 119.5, status: "ABERTA" },
      { dueDate: "2026-12-05", amount: 119.5, status: "ABERTA" },
    ],
  },
  {
    authorizationCode: "AUT-2026-0068",
    beneficiary: "Rafael Nunes",
    beneficiaryCode: "BEN-10002",
    agreement: "Sulamérica",
    agreementId: "conv_sulameri_02",
    startDate: "2024-01-22",
    payments: [
      { dueDate: "2026-12-18", amount: 382.75, status: "ABERTA" },
      { dueDate: "2026-11-18", amount: 382.75, status: "PAGA" },
    ],
  },
  {
    authorizationCode: "AUT-2026-0059",
    beneficiary: "Joana Lima",
    beneficiaryCode: "BEN-10003",
    agreement: "Porto Seguro",
    agreementId: "conv_portoseg_03",
    startDate: "2021-11-09",
    payments: [
      { dueDate: "2026-12-20", amount: 94.2, status: "ABERTA" },
    ],
  },
  {
    authorizationCode: "AUT-2026-0042",
    beneficiary: "Pedro Alves",
    beneficiaryCode: "BEN-10004",
    agreement: "Cielo",
    agreementId: "conv_cielo_04",
    startDate: "2025-02-14",
    payments: [
      { dueDate: "2027-01-14", amount: 560, status: "ABERTA" },
      { dueDate: "2026-12-14", amount: 560, status: "ABERTA" },
    ],
  },
];

const initialRequests = [
  {
    protocol: "PORT-2026-00954",
    beneficiary: "Marina Costa",
    beneficiaryCode: "BEN-10001",
    agreement: "Bradesco",
    openedAt: "2026-12-11",
    updatedAt: "2026-12-15",
    status: "PENDENTE",
    rejectionReason: null,
  },
  {
    protocol: "PORT-2026-00951",
    beneficiary: "Rafael Nunes",
    beneficiaryCode: "BEN-10002",
    agreement: "Sulamérica",
    openedAt: "2026-12-10",
    updatedAt: "2026-12-15",
    status: "CONFIRMADA",
    rejectionReason: null,
  },
  {
    protocol: "PORT-2026-00947",
    beneficiary: "Joana Lima",
    beneficiaryCode: "BEN-10003",
    agreement: "Porto Seguro",
    openedAt: "2026-12-08",
    updatedAt: "2026-12-14",
    status: "REJEITADA",
    rejectionReason: "Dados cadastrais divergentes.",
  },
  {
    protocol: "PORT-2026-00942",
    beneficiary: "Pedro Alves",
    beneficiaryCode: "BEN-10004",
    agreement: "Cielo",
    openedAt: "2026-12-05",
    updatedAt: "2026-12-13",
    status: "CONFIRMADA",
    rejectionReason: null,
  },
  {
    protocol: "PORT-2026-00938",
    beneficiary: "Camila Rocha",
    beneficiaryCode: "BEN-10005",
    agreement: "Bradesco",
    openedAt: "2026-12-02",
    updatedAt: "2026-12-12",
    status: "PENDENTE",
    rejectionReason: null,
  },
];

const monthlyValues = [76, 124, 92, 148, 116];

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
  const [year, month, day] = value.split("-");
  return `${day}/${month}/${year}`;
}

function formatCurrency(value) {
  return new Intl.NumberFormat("pt-BR", {
    style: "currency",
    currency: "BRL",
  }).format(value);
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

function Dashboard({ requests, onNavigate }) {
  const latestRequests = [...requests]
    .sort((a, b) => b.updatedAt.localeCompare(a.updatedAt))
    .slice(0, 5);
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
          <strong>{requests.length}</strong>
          <span className="summary-caption">
            Inclui solicitações pendentes, confirmadas e rejeitadas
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
              {latestRequests.map((request) => (
                <tr key={request.protocol}>
                  <td className="code-cell">{request.protocol}</td>
                  <td>{formatDate(request.openedAt)}</td>
                  <td><StatusBadge status={request.status} /></td>
                  <td>{formatDate(request.updatedAt)}</td>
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
  const [beneficiaryCode, setBeneficiaryCode] = useState("");
  const [agreementId, setAgreementId] = useState("");
  const [search, setSearch] = useState(null);

  const results = useMemo(() => {
    if (!search) return [];
    const query = search.beneficiaryCode.trim().toLocaleLowerCase("pt-BR");
    return authorizationData.filter((authorization) => (
      authorization.beneficiaryCode.toLocaleLowerCase("pt-BR").includes(query)
      && authorization.agreementId === search.agreementId
    ));
  }, [search]);

  function handleSubmit(event) {
    event.preventDefault();
    setSearch({ beneficiaryCode, agreementId });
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
            <label htmlFor="codigo_beneficiario">Código do usuário</label>
            <input
              id="codigo_beneficiario"
              name="codigo_beneficiario"
              type="text"
              placeholder="Ex.: BEN-10001"
              value={beneficiaryCode}
              onChange={(event) => setBeneficiaryCode(event.target.value)}
              required
            />
          </div>
          <div className="field-group">
            <label htmlFor="convenio">Convênio atual</label>
            <select
              id="convenio"
              name="convenio"
              value={agreementId}
              onChange={(event) => setAgreementId(event.target.value)}
              required
            >
              <option value="" disabled>Selecione um convênio</option>
              {agreements.map((agreement) => (
                <option key={agreement.value} value={agreement.value}>
                  {agreement.label}
                </option>
              ))}
            </select>
          </div>
          <button className="primary-button search-submit" type="submit">
            <Icon name="search" /> Buscar
          </button>
        </form>
      </section>

      {search && results.length > 0 && (
        <section className="panel table-panel results-panel" aria-live="polite">
          <div className="panel-heading">
            <div>
              <h2>Autorizações encontradas</h2>
              <p>{results.length} resultado(s) para o código informado</p>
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
                  <tr key={authorization.authorizationCode}>
                    <td className="code-cell">{authorization.authorizationCode}</td>
                    <td>{authorization.beneficiary}</td>
                    <td>{authorization.agreement}</td>
                    <td>{authorization.startDate}</td>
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

      {search && results.length === 0 && (
        <section className="empty-state panel" aria-live="polite">
          <span className="empty-icon"><Icon name="search" /></span>
          <h2>Não foram encontrados convênios</h2>
          <p>Confira o código do usuário e o convênio selecionado e tente novamente.</p>
        </section>
      )}
    </>
  );
}

function AuthorizationDetail({ authorization, onBack, onRequestPortability }) {
  return (
    <>
      <PageHeading
        eyebrow="DETALHES DA AUTORIZAÇÃO"
        title="Dados da autorização"
        description={`Autorização ${authorization.authorizationCode}`}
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
          <span className="detail-agreement">{authorization.agreement}</span>
        </div>
        <div className="detail-fields">
          <div className="detail-field">
            <span>Pessoa beneficiada</span>
            <strong>{authorization.beneficiary}</strong>
          </div>
          <div className="detail-field">
            <span>Código beneficiada</span>
            <strong className="code-cell">{authorization.beneficiaryCode}</strong>
          </div>
          <div className="detail-field">
            <span>Data início</span>
            <strong>{authorization.startDate}</strong>
          </div>
          <div className="detail-field">
            <span>Código da autorização</span>
            <strong className="code-cell">{authorization.authorizationCode}</strong>
          </div>
        </div>
      </section>

      <section className="panel table-panel payments-panel">
        <div className="panel-heading">
          <div>
            <h2>Pagamentos pendentes</h2>
            <p>Parcelas e situação atual dos pagamentos vinculados</p>
          </div>
          <span className="result-count">{authorization.payments.length}</span>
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
              {authorization.payments.map((payment) => (
                <tr key={`${authorization.authorizationCode}-${payment.dueDate}`}>
                  <td>{payment.dueDate}</td>
                  <td>{formatCurrency(payment.amount)}</td>
                  <td><StatusBadge status={payment.status} /></td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </section>

      <div className="detail-actions">
        <p>Confira os dados antes de iniciar uma nova solicitação.</p>
        <button
          className="primary-button"
          type="button"
          onClick={() => onRequestPortability(authorization)}
        >
          Solicitar Portabilidade <Icon name="arrow" />
        </button>
      </div>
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

function TrackingScreen({ requests, onSearchSubmitted, notice, onDismissNotice }) {
  const [protocol, setProtocol] = useState("");
  const [search, setSearch] = useState("");
  const [submitted, setSubmitted] = useState(false);

  const visibleRequests = useMemo(() => {
    if (!submitted || !search.trim()) {
      return [...requests]
        .sort((a, b) => b.updatedAt.localeCompare(a.updatedAt))
        .slice(0, 5);
    }
    const query = search.trim().toLocaleLowerCase("pt-BR");
    return requests.filter((request) => (
      request.protocol.toLocaleLowerCase("pt-BR").includes(query)
    ));
  }, [requests, search, submitted]);

  function handleSubmit(event) {
    event.preventDefault();
    setSearch(protocol);
    setSubmitted(true);
    onSearchSubmitted();
  }

  function clearSearch() {
    setProtocol("");
    setSearch("");
    setSubmitted(false);
  }

  return (
    <>
      <PageHeading
        eyebrow="ACOMPANHAMENTO"
        title="Acompanhar solicitações"
        description="Consulte o andamento e as atualizações dos protocolos."
      />

      {notice && (
        <div className="notice-banner" role="status">
          <span>{notice}</span>
          <button type="button" aria-label="Fechar aviso" onClick={onDismissNotice}>
            <Icon name="close" />
          </button>
        </div>
      )}

      <section className="panel search-panel">
        <form className="search-form tracking-form" onSubmit={handleSubmit}>
          <div className="field-group">
            <label htmlFor="protocolo">Número de Protocolo</label>
            <input
              id="protocolo"
              name="protocolo"
              type="text"
              placeholder="Ex.: PORT-2026-00954"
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

      {visibleRequests.length > 0 ? (
        <section className="panel table-panel results-panel">
          <div className="panel-heading">
            <div>
              <h2>{submitted ? "Resultado da consulta" : "Solicitações recentes"}</h2>
              <p>
                {submitted
                  ? `${visibleRequests.length} solicitação(ões) encontrada(s)`
                  : "5 solicitações com atualização de status mais recente"}
              </p>
            </div>
            <span className="result-count">{visibleRequests.length}</span>
          </div>
          <RequestTable requests={visibleRequests} />
        </section>
      ) : (
        <section className="empty-state panel" aria-live="polite">
          <span className="empty-icon"><Icon name="search" /></span>
          <h2>Não há solicitação com esse protocolo</h2>
          <p>Verifique o número informado e faça uma nova busca.</p>
        </section>
      )}
    </>
  );
}

export default function App() {
  const [activeScreen, setActiveScreen] = useState("login");
  const [selectedAuthorization, setSelectedAuthorization] = useState(null);
  const [requests, setRequests] = useState(initialRequests);
  const [notice, setNotice] = useState("");

  function navigate(screen) {
    setNotice("");
    setActiveScreen(screen);
  }

  function handleLogout() {
    setNotice("");
    setSelectedAuthorization(null);
    setActiveScreen("login");
  }

  function handleRequestPortability(authorization) {
    const today = new Date().toISOString().slice(0, 10);
    const nextNumber = String(1000 + requests.length + 1).padStart(5, "0");
    const protocol = `PORT-${new Date().getFullYear()}-${nextNumber}`;
    const request = {
      protocol,
      beneficiary: authorization.beneficiary,
      beneficiaryCode: authorization.beneficiaryCode,
      agreement: authorization.agreement,
      openedAt: today,
      updatedAt: today,
      status: "PENDENTE",
      rejectionReason: null,
    };

    setRequests((current) => [request, ...current]);
    setNotice(`Solicitação criada. Protocolo: ${protocol}`);
    setSelectedAuthorization(null);
    setActiveScreen("tracking");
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
          <Dashboard requests={requests} onNavigate={navigate} />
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
            onRequestPortability={handleRequestPortability}
          />
        )}
        {activeScreen === "tracking" && (
          <TrackingScreen
            requests={requests}
            notice={notice}
            onDismissNotice={() => setNotice("")}
            onSearchSubmitted={() => setNotice("")}
          />
        )}
      </main>
      <footer className="app-footer">
        <span>Plataforma de Portabilidade de Convênio de Desconto em Folha</span>
        <span>Ambiente de operação</span>
      </footer>
    </div>
  );
}
