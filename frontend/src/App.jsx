import React from "react";

function BrandMark() {
  return (
    <a className="brand" href="#inicio" aria-label="Portabilidade, página inicial">
      <span className="brand-word">Portabilidade</span>
    </a>
  );
}

function ArrowIcon({ diagonal = false }) {
  return (
    <svg
      aria-hidden="true"
      viewBox="0 0 20 20"
      fill="none"
      className="arrow-icon"
    >
      {diagonal ? (
        <path d="M5 15 15 5M6 5h9v9" />
      ) : (
        <path d="M3.5 10h12m-5-5 5 5-5 5" />
      )}
    </svg>
  );
}

function ServiceIcon({ kind }) {
  const paths = {
    document: (
      <>
        <path d="M7 3.75h6l4 4v8.5a1.5 1.5 0 0 1-1.5 1.5h-8A1.5 1.5 0 0 1 6 16.25v-11A1.5 1.5 0 0 1 7.5 3.75Z" />
        <path d="M13 4v4h4M9 12h5m-5 3h5" />
      </>
    ),
    search: (
      <>
        <circle cx="9" cy="9" r="5.25" />
        <path d="m13 13 3.75 3.75" />
      </>
    ),
    support: (
      <>
        <path d="M4.25 10a5.75 5.75 0 0 1 11.5 0v4.25A1.75 1.75 0 0 1 14 16h-1.5" />
        <path d="M4.25 10H6v4.5H5.5a1.25 1.25 0 0 1-1.25-1.25V10Zm11.5 0H14v4.5h.5a1.25 1.25 0 0 0 1.25-1.25V10ZM8.5 16h2" />
      </>
    ),
  };

  return (
    <svg
      aria-hidden="true"
      className="service-icon"
      viewBox="0 0 20 20"
      fill="none"
    >
      {paths[kind]}
    </svg>
  );
}

function Header() {
  return (
    <header className="site-header">
      <div className="header-inner">
        <BrandMark />
        <nav
          className="primary-navigation"
          aria-label="Navegação principal"
        >
          <a className="header-cta" href="#servicos">
            Acessar portal <ArrowIcon diagonal />
          </a>
        </nav>
      </div>
    </header>
  );
}

function HeroArtwork() {
  return (
    <div className="hero-art" aria-hidden="true">
      <div className="art-orbit orbit-one" />
      <div className="art-orbit orbit-two" />
      <div className="art-glow" />
      <div className="art-card">
        <div className="art-card-top">
          <span className="art-card-icon">
            <ServiceIcon kind="document" />
          </span>
          <span className="art-menu-dots">•••</span>
        </div>
        <span className="art-card-label">PORTABILIDADE</span>
        <span className="art-card-title">Sua jornada<br />começa aqui.</span>
        <div className="art-progress">
          <span />
        </div>
        <span className="art-card-caption">Simples, segura e transparente</span>
      </div>
      <div className="art-badge">
        <span className="badge-check">✓</span>
        <span>
          <strong>Você no controle</strong>
          <small>Acompanhe cada etapa</small>
        </span>
      </div>
      <span className="art-spark spark-one">✳</span>
      <span className="art-spark spark-two">✳</span>
    </div>
  );
}

function Hero() {
  return (
    <section className="hero" id="inicio">
      <div className="hero-inner">
        <div className="hero-copy">
          <span className="eyebrow"><span /> PORTABILIDADE DE CONVÊNIO</span>
          <h1>
            Uma nova etapa,
            <br />
            <span>mais simples</span>
            <br />
            para você.
          </h1>
          <p>
            Faça sua solicitação de portabilidade com praticidade e acompanhe
            tudo em um só lugar.
          </p>
          <div className="hero-actions">
            <a className="button button-light" href="#servicos">
              Começar agora <ArrowIcon />
            </a>
            <a className="text-link" href="#como-funciona">
              Entenda como funciona <ArrowIcon />
            </a>
          </div>
          <div className="hero-reassurance">
            <span className="reassurance-check">✓</span>
            <span>Uma experiência digital pensada para você</span>
          </div>
        </div>
        <HeroArtwork />
      </div>
      <div className="hero-bottom-shape" aria-hidden="true" />
    </section>
  );
}

const services = [
  {
    id: "nova-solicitacao",
    kind: "document",
    number: "01",
    title: "Iniciar solicitação",
    description:
      "Dê o primeiro passo. Reúna seus dados e comece uma nova solicitação de portabilidade.",
    label: "Começar solicitação",
    href: "#como-funciona",
  },
  {
    id: "acompanhar",
    kind: "search",
    number: "02",
    title: "Acompanhar pedido",
    description:
      "Consulte o andamento da sua solicitação e saiba o que esperar em cada etapa.",
    label: "Acompanhar agora",
    href: "#acompanhar",
  },
  {
    id: "ajuda-card",
    kind: "support",
    number: "03",
    title: "Precisa de ajuda?",
    description:
      "Encontre orientações para entender o processo e preparar seus documentos.",
    label: "Ver orientações",
    href: "#ajuda",
  },
];

function Services() {
  return (
    <section className="services-section" id="servicos">
      <div className="section-heading">
        <div>
          <span className="section-kicker">COMO PODEMOS AJUDAR?</span>
          <h2>Escolha por onde começar.</h2>
        </div>
        <p>
          Estamos aqui para deixar sua jornada mais clara, do primeiro passo
          até a conclusão.
        </p>
      </div>
      <div className="service-grid">
        {services.map((service) => (
          <article className="service-card" id={service.id} key={service.id}>
            <div className="service-card-top">
              <span className="service-icon-wrap">
                <ServiceIcon kind={service.kind} />
              </span>
              <span className="service-number">{service.number}</span>
            </div>
            <h3>{service.title}</h3>
            <p>{service.description}</p>
            <a className="service-link" href={service.href}>
              {service.label} <ArrowIcon />
            </a>
          </article>
        ))}
      </div>
    </section>
  );
}

function HowItWorks() {
  const steps = [
    ["01", "Conte para a gente", "Preencha seus dados com tranquilidade."],
    ["02", "A gente analisa", "Acompanhe a avaliação da sua solicitação."],
    ["03", "Pronto, é só acompanhar", "Você recebe atualizações em cada etapa."],
  ];

  return (
    <section className="steps-section" id="como-funciona">
      <div className="steps-intro">
        <span className="section-kicker">SEM COMPLICAÇÃO</span>
        <h2>Três passos.<br />Uma jornada mais leve.</h2>
        <p>Transparência para você saber exatamente onde está e o que vem a seguir.</p>
        <a className="button button-blue" href="#servicos">
          Quero começar <ArrowIcon />
        </a>
      </div>
      <div className="steps-list">
        {steps.map(([number, title, description]) => (
          <article className="step-item" key={number}>
            <span className="step-number">{number}</span>
            <div>
              <h3>{title}</h3>
              <p>{description}</p>
            </div>
            <span className="step-check" aria-hidden="true">✓</span>
          </article>
        ))}
      </div>
    </section>
  );
}

function HelpBanner() {
  return (
    <section className="help-banner" id="ajuda">
      <div className="help-spark" aria-hidden="true">✳</div>
      <div>
        <span className="help-kicker">CONTE COM A GENTE</span>
        <h2>Ficou com alguma dúvida?</h2>
        <p>Estamos aqui para ajudar você a seguir com segurança.</p>
      </div>
      <a href="#servicos" className="button button-light">
        Ver opções do portal <ArrowIcon />
      </a>
    </section>
  );
}

function Footer() {
  return (
    <footer className="site-footer">
      <div className="footer-main">
        <BrandMark />
        <p>Portabilidade de convênio<br />com mais clareza em cada etapa.</p>
        <div className="footer-links">
          <a href="#servicos">Serviços</a>
          <a href="#como-funciona">Como funciona</a>
          <a href="#ajuda">Ajuda</a>
        </div>
      </div>
      <div className="footer-bottom">
        <span>© 2026 Portabilidade de Convênio.</span>
        <span>Feito para simplificar sua jornada.</span>
      </div>
    </footer>
  );
}

export default function App() {
  return (
    <>
      <a className="skip-link" href="#conteudo">Pular para o conteúdo</a>
      <Header />
      <main id="conteudo">
        <Hero />
        <Services />
        <HowItWorks />
        <HelpBanner />
      </main>
      <Footer />
    </>
  );
}
