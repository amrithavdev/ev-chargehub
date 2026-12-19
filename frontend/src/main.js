import { APP_NAME, APP_TAGLINE, APP_ROOT_ID } from './ts/constants';
import './css/reset.css';
import './css/variables.css';
import './css/global.css';
import './css/components.css';
import './css/utilities.css';

/* ==========================================================================
   Static configuration
   ========================================================================== */

const NAV_ITEMS = [
  { id: 'home', label: 'Home', targetId: 'hero', implemented: true },
  { id: 'stations', label: 'Find stations', targetId: 'station-search', implemented: true },
  { id: 'features', label: 'Platform', targetId: 'platform-features', implemented: true },
  { id: 'login', label: 'Login', targetId: null, implemented: false },
  { id: 'garage', label: 'EV Garage', targetId: null, implemented: false },
];

const DEMO_STATIONS = [
  {
    id: 'stn-001',
    name: 'Adyar Charge Point',
    locality: 'Adyar',
    city: 'Chennai',
    connectors: ['CCS2', 'Type 2'],
    slotsAvailable: 3,
    slotsTotal: 6,
    indicativeRate: '₹9.00 / kWh (demo rate)',
  },
  {
    id: 'stn-002',
    name: 'T Nagar Transit Hub',
    locality: 'T Nagar',
    city: 'Chennai',
    connectors: ['CCS2'],
    slotsAvailable: 0,
    slotsTotal: 4,
    indicativeRate: '₹10.00 / kWh (demo rate)',
  },
  {
    id: 'stn-003',
    name: 'OMR Tech Corridor Station',
    locality: 'OMR',
    city: 'Chennai',
    connectors: ['CCS2', 'CHAdeMO', 'Type 2'],
    slotsAvailable: 5,
    slotsTotal: 8,
    indicativeRate: '₹8.50 / kWh (demo rate)',
  },
  {
    id: 'stn-004',
    name: 'Velachery Mall Charging Bay',
    locality: 'Velachery',
    city: 'Chennai',
    connectors: ['Type 2'],
    slotsAvailable: 2,
    slotsTotal: 4,
    indicativeRate: '₹9.50 / kWh (demo rate)',
  },
  {
    id: 'stn-005',
    name: 'Anna Nagar Grid Station',
    locality: 'Anna Nagar',
    city: 'Chennai',
    connectors: ['CCS2', 'Type 2'],
    slotsAvailable: 1,
    slotsTotal: 5,
    indicativeRate: '₹9.00 / kWh (demo rate)',
  },
  {
    id: 'stn-006',
    name: 'Guindy Industrial Estate Point',
    locality: 'Guindy',
    city: 'Chennai',
    connectors: ['CCS2'],
    slotsAvailable: 4,
    slotsTotal: 4,
    indicativeRate: '₹8.00 / kWh (demo rate)',
  },
];

const CONNECTOR_TYPE_COUNT = new Set(DEMO_STATIONS.flatMap((s) => s.connectors)).size;
const TOTAL_BAYS = DEMO_STATIONS.reduce((sum, s) => sum + s.slotsTotal, 0);

/* ==========================================================================
   Small DOM helpers
   ========================================================================== */

function el(tag, options = {}, children = []) {
  const node = document.createElement(tag);

  if (options.className) node.className = options.className;
  if (options.text !== undefined) node.textContent = options.text;
  if (options.attrs) {
    Object.entries(options.attrs).forEach(([key, value]) => {
      node.setAttribute(key, value);
    });
  }

  children.forEach((child) => {
    if (child) node.appendChild(child);
  });

  return node;
}

const SVG_NS = 'http://www.w3.org/2000/svg';

function svgEl(tag, attrs = {}) {
  const node = document.createElementNS(SVG_NS, tag);
  Object.entries(attrs).forEach(([key, value]) => {
    node.setAttribute(key, value);
  });
  return node;
}

function buildBrandMarkIcon() {
  const svg = svgEl('svg', {
    viewBox: '0 0 24 24',
    width: '18',
    height: '18',
    fill: 'none',
    stroke: 'currentColor',
    'stroke-width': '2',
    'stroke-linecap': 'round',
    'stroke-linejoin': 'round',
    'aria-hidden': 'true',
  });
  svg.appendChild(svgEl('path', { d: 'M13 3 5 14h5l-1 7 8-11h-5z' }));
  return svg;
}

function buildMenuIcon(isOpen) {
  const svg = svgEl('svg', {
    viewBox: '0 0 24 24',
    width: '22',
    height: '22',
    fill: 'none',
    stroke: 'currentColor',
    'stroke-width': '2',
    'stroke-linecap': 'round',
    'aria-hidden': 'true',
  });

  if (isOpen) {
    svg.appendChild(svgEl('path', { d: 'M5 5l14 14' }));
    svg.appendChild(svgEl('path', { d: 'M19 5 5 19' }));
  } else {
    svg.appendChild(svgEl('path', { d: 'M4 7h16' }));
    svg.appendChild(svgEl('path', { d: 'M4 12h16' }));
    svg.appendChild(svgEl('path', { d: 'M4 17h16' }));
  }

  return svg;
}

/* Abstract charging-grid motif: a plug bolt set inside concentric grid
   arcs. Built once as static markup — this is the one deliberately bold
   element on the page, so everything else stays quiet around it. */
function buildHeroGraphic() {
  const svg = svgEl('svg', {
    viewBox: '0 0 360 360',
    role: 'img',
    'aria-label': 'Illustration of a charging bolt inside a network grid',
  });

  const defs = svgEl('defs');
  const style = document.createElementNS(SVG_NS, 'style');
  style.textContent = `
    .grid-ring { fill: none; stroke: var(--color-border-strong); stroke-width: 1; }
    .grid-line { stroke: var(--color-border); stroke-width: 1; }
    .bolt-fill { fill: var(--color-primary); }
    .node-dot { fill: var(--color-accent); }
  `;
  defs.appendChild(style);
  svg.appendChild(defs);

  [60, 100, 140, 170].forEach((r) => {
    svg.appendChild(svgEl('circle', { cx: 180, cy: 180, r, class: 'grid-ring' }));
  });

  for (let angle = 0; angle < 360; angle += 45) {
    const rad = (angle * Math.PI) / 180;
    const x2 = 180 + 170 * Math.cos(rad);
    const y2 = 180 + 170 * Math.sin(rad);
    svg.appendChild(
      svgEl('line', { x1: 180, y1: 180, x2, y2, class: 'grid-line' }),
    );
  }

  [0, 90, 180, 270].forEach((angle) => {
    const rad = (angle * Math.PI) / 180;
    const cx = 180 + 140 * Math.cos(rad);
    const cy = 180 + 140 * Math.sin(rad);
    svg.appendChild(svgEl('circle', { cx, cy, r: 4, class: 'node-dot' }));
  });

  svg.appendChild(
    svgEl('path', {
      d: 'M196 110 148 196h34l-10 64 72-98h-38z',
      class: 'bolt-fill',
    }),
  );

  return svg;
}

/* ==========================================================================
   Header + navigation
   ========================================================================== */

function buildHeader() {
  const header = el('header', { className: 'site-header', attrs: { role: 'banner' } });
  const container = el('div', { className: 'container' });
  const row = el('div', { className: 'site-header-row' });

  const brand = el('a', {
    className: 'brand',
    attrs: { href: '#hero', 'aria-label': `${APP_NAME} home` },
  });
  const brandMark = el('span', { className: 'brand-mark' }, [buildBrandMarkIcon()]);
  brand.appendChild(brandMark);
  brand.appendChild(el('span', { text: APP_NAME }));

  const nav = el('nav', { className: 'primary-nav', attrs: { 'aria-label': 'Primary navigation' } });
  const navLinkEls = [];

  NAV_ITEMS.forEach((item) => {
    if (item.implemented) {
      const li = el('span', { className: 'nav-item' });
      const link = el('a', {
        className: 'nav-link',
        attrs: { href: `#${item.targetId}`, 'data-nav-id': item.id },
        text: item.label,
      });
      navLinkEls.push({ id: item.id, el: link, targetId: item.targetId });
      li.appendChild(link);
      nav.appendChild(li);
    } else {
      const li = el('span', { className: 'nav-item' });
      li.appendChild(
        el('button', {
          className: 'nav-link-disabled',
          attrs: { type: 'button', 'data-coming-soon': item.label },
          text: item.label,
        }),
      );
      li.appendChild(el('span', { className: 'nav-soon-tag', text: 'Soon' }));
      nav.appendChild(li);
    }
  });

  const actions = el('div', { className: 'header-actions' });
  const ctaButton = el('a', {
    className: 'btn btn-primary btn-sm header-cta',
    attrs: { href: '#station-search' },
    text: 'Find stations',
  });

  const mobileToggle = el('button', {
    className: 'nav-toggle',
    attrs: {
      type: 'button',
      'aria-controls': 'mobile-nav-panel',
      'aria-expanded': 'false',
      'aria-label': 'Toggle navigation menu',
    },
  });
  mobileToggle.appendChild(buildMenuIcon(false));

  actions.appendChild(ctaButton);
  actions.appendChild(mobileToggle);

  row.appendChild(brand);
  row.appendChild(nav);
  row.appendChild(actions);

  const mobileNavPanel = el('nav', {
    className: 'mobile-nav',
    attrs: { id: 'mobile-nav-panel', 'aria-label': 'Mobile navigation' },
  });

  NAV_ITEMS.forEach((item) => {
    if (item.implemented) {
      mobileNavPanel.appendChild(
        el('a', { className: 'mobile-nav-link', attrs: { href: `#${item.targetId}` }, text: item.label }),
      );
    } else {
      const row2 = el('div', { className: 'mobile-nav-link-disabled' });
      row2.appendChild(el('span', { text: item.label }));
      row2.appendChild(el('span', { className: 'nav-soon-tag', text: 'Soon' }));
      mobileNavPanel.appendChild(row2);
    }
  });

  let isMobileNavOpen = false;
  mobileToggle.addEventListener('click', () => {
    isMobileNavOpen = !isMobileNavOpen;
    mobileNavPanel.classList.toggle('is-open', isMobileNavOpen);
    mobileToggle.setAttribute('aria-expanded', String(isMobileNavOpen));
    mobileToggle.replaceChildren(buildMenuIcon(isMobileNavOpen));
  });

  mobileNavPanel.addEventListener('click', (event) => {
    if (event.target.closest('a')) {
      isMobileNavOpen = false;
      mobileNavPanel.classList.remove('is-open');
      mobileToggle.setAttribute('aria-expanded', 'false');
      mobileToggle.replaceChildren(buildMenuIcon(false));
    }
  });

  let comingSoonTimer = null;
  container.addEventListener('click', (event) => {
    const target = event.target.closest('[data-coming-soon]');
    if (!target) return;

    const existing = document.getElementById('coming-soon-note');
    if (existing) existing.remove();

    const note = el('p', {
      className: 'inline-notice',
      attrs: { id: 'coming-soon-note', role: 'status' },
      text: `${target.getAttribute('data-coming-soon')} is not available yet — it will be built in a later batch.`,
    });
    container.appendChild(note);

    if (comingSoonTimer) clearTimeout(comingSoonTimer);
    comingSoonTimer = setTimeout(() => note.remove(), 4000);
  });

  container.appendChild(row);
  container.appendChild(mobileNavPanel);
  header.appendChild(container);

  setupActiveNavTracking(navLinkEls);

  return header;
}

function setupActiveNavTracking(navLinkEls) {
  if (!('IntersectionObserver' in window) || navLinkEls.length === 0) return;

  const setActive = (activeId) => {
    navLinkEls.forEach(({ id, el: linkEl }) => {
      linkEl.classList.toggle('is-active', id === activeId);
    });
  };

  const observer = new IntersectionObserver(
    (entries) => {
      const visible = entries
        .filter((entry) => entry.isIntersecting)
        .sort((a, b) => b.intersectionRatio - a.intersectionRatio)[0];

      if (!visible) return;

      const match = navLinkEls.find((item) => item.targetId === visible.target.id);
      if (match) setActive(match.id);
    },
    { threshold: [0.3, 0.6] },
  );

  navLinkEls.forEach(({ targetId }) => {
    const section = document.getElementById(targetId);
    if (section) observer.observe(section);
  });
}

/* ==========================================================================
   Hero section
   ========================================================================== */

function buildHero() {
  const section = el('section', { className: 'hero', attrs: { id: 'hero' } });
  const container = el('div', { className: 'container' });
  const grid = el('div', { className: 'hero-grid' });

  const content = el('div', { className: 'hero-content' });
  content.appendChild(el('h1', { className: 'hero-title', text: 'One platform for every charge, ticket and vehicle you manage.' }));
  content.appendChild(
    el('p', {
      className: 'hero-description',
      text: `${APP_NAME} is being built as an integrated EV charging and service platform for Chennai. Station discovery below is a working demonstration today; cost estimates, service tickets and vehicle records are planned modules arriving in later batches.`,
    }),
  );

  const actions = el('div', { className: 'hero-actions' });
  actions.appendChild(
    el('a', { className: 'btn btn-primary btn-lg', attrs: { href: '#station-search' }, text: 'Explore charging stations' }),
  );
  actions.appendChild(
    el('a', { className: 'btn btn-outline btn-lg', attrs: { href: '#platform-features' }, text: 'See platform capabilities' }),
  );
  content.appendChild(actions);

  const stats = el('div', { className: 'hero-stats' });
  const statData = [
    { value: String(DEMO_STATIONS.length), label: 'Demonstration stations in this build' },
    { value: String(CONNECTOR_TYPE_COUNT), label: 'Connector types represented' },
    { value: String(TOTAL_BAYS), label: 'Simulated charging bays total' },
  ];
  statData.forEach((stat) => {
    const block = el('div', { className: 'hero-stat' });
    block.appendChild(el('span', { className: 'hero-stat-value', text: stat.value }));
    block.appendChild(el('span', { className: 'hero-stat-label', text: stat.label }));
    stats.appendChild(block);
  });
  content.appendChild(stats);
  content.appendChild(
    el('p', {
      className: 'hero-stats-caption',
      text: 'These figures describe the demonstration dataset only, not a live network.',
    }),
  );

  const visual = el('div', { className: 'hero-visual' }, [buildHeroGraphic()]);

  grid.appendChild(content);
  grid.appendChild(visual);
  container.appendChild(grid);
  section.appendChild(container);

  return section;
}

/* ==========================================================================
   Station search
   ========================================================================== */

function stationMatches(station, query) {
  const haystack = `${station.name} ${station.locality} ${station.city}`.toLowerCase();
  return haystack.includes(query.toLowerCase());
}

function buildStationCard(station) {
  const isAvailable = station.slotsAvailable > 0;
  const card = el('article', {
    className: `station-card${isAvailable ? ' station-card-available' : ''}`,
  });

  const head = el('div', { className: 'station-card-head' });
  const titleGroup = el('div');
  titleGroup.appendChild(el('h3', { className: 'station-card-name', text: station.name }));
  titleGroup.appendChild(el('p', { className: 'station-card-locality', text: `${station.locality}, ${station.city}` }));
  head.appendChild(titleGroup);
  head.appendChild(el('span', { className: 'station-demo-tag', text: 'DEMO' }));
  card.appendChild(head);

  const connectorRow = el('div', { className: 'connector-row' });
  station.connectors.forEach((connector) => {
    connectorRow.appendChild(el('span', { className: 'connector-chip', text: connector }));
  });
  card.appendChild(connectorRow);

  const status = el('p', { className: 'station-status' });
  const dot = el('span', {
    className: `status-dot ${isAvailable ? 'status-dot-available' : 'status-dot-full'}`,
  });
  status.appendChild(dot);
  status.appendChild(
    el('span', {
      text: isAvailable
        ? `${station.slotsAvailable} of ${station.slotsTotal} demo slots free`
        : 'No demo slots free',
    }),
  );
  card.appendChild(status);

  card.appendChild(el('p', { className: 'station-rate', text: station.indicativeRate }));

  return card;
}

function buildStationSearch() {
  const section = el('section', { className: 'section', attrs: { id: 'station-search' } });
  const container = el('div', { className: 'container' });

  const head = el('div', { className: 'section-head' });
  head.appendChild(el('h2', { text: 'Find a charging station' }));
  head.appendChild(el('p', { text: 'Search the demonstration station dataset by locality or city.' }));
  container.appendChild(head);

  const form = el('form', { className: 'search-form', attrs: { role: 'search', 'aria-label': 'Charging station search' } });

  const formGroup = el('div', { className: 'form-group search-form-field' });
  formGroup.appendChild(
    el('label', { className: 'form-label', attrs: { for: 'station-location-input' }, text: 'City or locality' }),
  );
  const input = el('input', {
    className: 'form-input',
    attrs: {
      id: 'station-location-input',
      name: 'location',
      type: 'text',
      placeholder: 'e.g. Adyar, T Nagar, Chennai',
      autocomplete: 'off',
    },
  });
  const errorText = el('p', {
    className: 'form-error-text d-none',
    attrs: { id: 'station-search-error', role: 'alert' },
  });
  formGroup.appendChild(input);
  formGroup.appendChild(errorText);

  const submitButton = el('button', { className: 'btn btn-primary', attrs: { type: 'submit' }, text: 'Search' });

  form.appendChild(formGroup);
  form.appendChild(submitButton);
  container.appendChild(form);

  const statusText = el('p', {
    className: 'search-status',
    attrs: { id: 'station-search-status', role: 'status', 'aria-live': 'polite' },
  });
  container.appendChild(statusText);

  const resultsGrid = el('div', { className: 'stations-grid mt-6', attrs: { id: 'station-results' } });
  container.appendChild(resultsGrid);

  function renderResults(stations, query) {
    resultsGrid.replaceChildren();

    if (stations.length === 0) {
      const empty = el('div', { className: 'empty-state' });
      empty.appendChild(el('p', { className: 'empty-state-title', text: `No demo stations found for "${query}".` }));
      empty.appendChild(
        el('p', {
          className: 'empty-state-description',
          text: 'Try a Chennai locality such as Adyar, T Nagar, OMR, Velachery, Anna Nagar or Guindy.',
        }),
      );
      resultsGrid.appendChild(empty);
      statusText.textContent = `0 demonstration stations found for "${query}".`;
      return;
    }

    stations.forEach((station) => resultsGrid.appendChild(buildStationCard(station)));
    statusText.textContent = `${stations.length} demonstration station${stations.length === 1 ? '' : 's'} found${
      query ? ` for "${query}"` : ''
    }.`;
  }

  form.addEventListener('submit', (event) => {
    event.preventDefault();
    const query = input.value.trim();

    if (!query) {
      errorText.textContent = 'Enter a city or locality to search.';
      errorText.classList.remove('d-none');
      input.classList.add('form-input-error');
      statusText.textContent = '';
      resultsGrid.replaceChildren();
      return;
    }

    errorText.classList.add('d-none');
    input.classList.remove('form-input-error');

    const matches = DEMO_STATIONS.filter((station) => stationMatches(station, query));
    renderResults(matches, query);
  });

  renderResults(DEMO_STATIONS, '');
  statusText.textContent = `Showing all ${DEMO_STATIONS.length} demonstration stations.`;

  section.appendChild(container);
  return section;
}

/* ==========================================================================
   Featured stations
   ========================================================================== */

function buildFeaturedStations() {
  const section = el('section', { className: 'section' });
  const container = el('div', { className: 'container' });

  const head = el('div', { className: 'section-head' });
  head.appendChild(el('h2', { text: 'Featured demonstration stations' }));
  head.appendChild(
    el('p', {
      text: 'These are fictional stations used for demonstration only. Availability, connectors and rates shown here are not live data.',
    }),
  );
  container.appendChild(head);

  const grid = el('div', { className: 'stations-grid' });
  DEMO_STATIONS.slice(0, 3).forEach((station) => grid.appendChild(buildStationCard(station)));
  container.appendChild(grid);

  section.appendChild(container);
  return section;
}

/* ==========================================================================
   Platform features
   ========================================================================== */

function buildFeatures() {
  const section = el('section', { className: 'section', attrs: { id: 'platform-features' } });
  const container = el('div', { className: 'container' });

  const head = el('div', { className: 'section-head' });
  head.appendChild(el('h2', { text: 'What EV ChargeHub will offer' }));
  head.appendChild(
    el('p', {
      text: 'The modules below are planned for this platform. Some are available to try now; others are being built in later development batches.',
    }),
  );
  container.appendChild(head);

  const features = [
    { title: 'Station discovery', description: 'Search and filter charging stations by location, connector type and availability.', available: true },
    { title: 'EV Garage', description: 'Register and manage your electric vehicles in one place.', available: false },
    { title: 'Bookings & history', description: 'Reserve a charger, track charging history and manage cancellations.', available: false },
    { title: 'Cost estimator', description: 'Get an estimated charging cost before you book a session.', available: false },
    { title: 'Service tickets', description: 'Report issues with a station or vehicle and track resolution.', available: false },
    { title: 'Admin dashboard', description: 'Manage stations, chargers, users and tickets from one console.', available: false },
  ];

  const grid = el('div', { className: 'features-grid' });

  features.forEach((feature) => {
    const card = el('div', { className: 'feature-card' });
    const cardHead = el('div', { className: 'feature-card-head' });
    cardHead.appendChild(el('h3', { className: 'card-title', text: feature.title }));
    cardHead.appendChild(
      el('span', {
        className: `feature-status ${feature.available ? 'feature-status-available' : 'feature-status-planned'}`,
        text: feature.available ? 'Available now' : 'Planned',
      }),
    );
    card.appendChild(cardHead);
    card.appendChild(el('p', { text: feature.description }));
    grid.appendChild(card);
  });

  container.appendChild(grid);
  section.appendChild(container);
  return section;
}

/* ==========================================================================
   Footer
   ========================================================================== */

function buildFooter() {
  const footer = el('footer', { className: 'site-footer' });
  const container = el('div', { className: 'container' });

  const row = el('div', { className: 'footer-row' });

  const brand = el('div', { className: 'brand' });
  const brandMark = el('span', { className: 'brand-mark' }, [buildBrandMarkIcon()]);
  brand.appendChild(brandMark);
  brand.appendChild(el('span', { text: APP_NAME }));
  row.appendChild(brand);

  const footerNav = el('nav', { className: 'footer-nav', attrs: { 'aria-label': 'Footer navigation' } });
  NAV_ITEMS.filter((item) => item.implemented).forEach((item) => {
    footerNav.appendChild(el('a', { attrs: { href: `#${item.targetId}` }, text: item.label }));
  });
  row.appendChild(footerNav);

  container.appendChild(row);
  container.appendChild(
    el('p', {
      className: 'footer-note',
      text: `${APP_NAME} is an academic/internship project. Station data shown is for demonstration purposes only.`,
    }),
  );

  footer.appendChild(container);
  return footer;
}

/* ==========================================================================
   Application entry point
   ========================================================================== */

function start() {
  const root = document.getElementById(APP_ROOT_ID);

  if (!root) {
    console.error(`Startup failed: element #${APP_ROOT_ID} was not found in index.html.`);
    return;
  }

  const header = buildHeader();
  const main = el('main', {}, [
    buildHero(),
    buildStationSearch(),
    buildFeaturedStations(),
    buildFeatures(),
  ]);
  const footer = buildFooter();

  root.replaceChildren(header, main, footer);
}
start();