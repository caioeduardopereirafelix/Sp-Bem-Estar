import {categoryIcon, escapeHtml, numberFormat, shortName, timeAgo} from './core.js';
import {citizenSignedIn, reporterFetch} from './reporter.js';
import {focusIssue} from './links.js';
import {openLogin} from './login.js';

export const myReports = {page: 0, items: [], total: 0};

const CLASSIFIED_BY = {
    ai: 'Foto conferida pela IA',
    onnx: 'Foto conferida pelo modelo do app',
    onnx_fallback: 'Foto conferida pelo modelo do app (a IA não respondeu)',
};

const myReportsMessage = document.getElementById('my-reports-message');

export function setMyReportsMessage(text, kind) {
    myReportsMessage.textContent = text;
    myReportsMessage.className = `message ${kind ?? ''}`;
}

export async function loadMyReports(append = false) {
    const list = document.getElementById('my-reports-list');
    if (!citizenSignedIn()) {
        myReports.items = [];
        myReports.total = 0;
        list.innerHTML = '';
        document.getElementById('my-impact').hidden = true;
        document.getElementById('my-reports-more').hidden = true;
        renderMineEmpty(0);
        return;
    }
    myReports.page = append ? myReports.page + 1 : 0;
    const result = await reporterFetch(`/reporters/me/reports?page=${myReports.page}&size=10`).catch((error) => {
        if (error instanceof TypeError || navigator.onLine === false) {
            myReports.page = Math.max(0, myReports.page - (append ? 1 : 0));
            throw new Error('Sem conexão agora. A lista atualiza quando o sinal voltar.');
        }
        throw error;
    });
    setMyReportsMessage('');
    myReports.items = append ? myReports.items.concat(result.items) : result.items;
    myReports.total = result.total;
    list.innerHTML = myReports.items.map((item, index) => `<li><button type="button" class="track" data-index="${index}"
            ${item.issueStatus === 'RESOLVED' ? 'disabled' : ''}>
            <span class="track-head">
                <span class="track-icon">${categoryIcon(item.category)}</span>
                <span class="track-title">${escapeHtml(shortName(item.category, item.categoryName))}</span>
                <span class="track-meta">Enviado ${timeAgo(item.sentAt)}</span>
            </span>
            ${item.issueStatus === 'RESOLVED'
                ? '<span class="track-done">Consertado, confirmado pela comunidade.</span>' : ''}
            ${CLASSIFIED_BY[item.photoCheck?.classifiedBy]
                ? `<span class="track-source">${CLASSIFIED_BY[item.photoCheck.classifiedBy]}</span>` : ''}
            ${['MISMATCH', 'LOW_CONFIDENCE'].includes(item.photoCheck?.status)
                ? '<span class="track-check">A conferência automática não teve certeza de que a foto mostra este problema.</span>' : ''}
        </button></li>`).join('');
    list.querySelectorAll('[data-index]:not([disabled])').forEach((button) => {
        const item = myReports.items[Number(button.dataset.index)];
        button.addEventListener('click', () => focusIssue({id: item.issueId, latitude: item.latitude,
            longitude: item.longitude, category: item.category}));
    });
    document.getElementById('my-reports-more').hidden = myReports.items.length >= result.total;
    renderMineEmpty(result.total);
    if (!append) {
        window.dispatchEvent(new Event('outbox-check'));
        loadImpact().catch(() => {
            document.getElementById('my-impact').hidden = true;
        });
    }
}

async function loadImpact() {
    const section = document.getElementById('my-impact');
    const impact = await reporterFetch('/reporters/me/impact');
    if (!impact.reported) {
        section.hidden = true;
        return;
    }
    document.getElementById('impact-reported').textContent = numberFormat.format(impact.reported);
    document.getElementById('impact-fixed').textContent = numberFormat.format(impact.fixed);
    document.getElementById('impact-people').textContent = numberFormat.format(impact.people);
    const summary = document.getElementById('impact-summary');
    summary.textContent = impactSummary(impact);
    summary.hidden = !summary.textContent;
    section.hidden = false;
}

function impactSummary({reported, fixed, people}) {
    if (fixed > 0 || people > 0) {
        return '';
    }
    return reported === 1
        ? 'Quando alguém confirmar o problema que você relatou, ou ele for consertado, aparece aqui.'
        : 'Quando alguém confirmar os problemas que você relatou, ou eles forem consertados, aparece aqui.';
}

function renderMineEmpty(total) {
    const signedIn = citizenSignedIn();
    document.getElementById('mine-count').textContent = total ? numberFormat.format(total) : '';
    document.getElementById('my-reports-hint').textContent = !signedIn
        ? 'Entre com o seu e-mail para ver aqui os seus relatos, em qualquer aparelho.'
        : total === 0
            ? 'Você ainda não relatou nada. Os problemas que você relatar aparecem aqui.'
            : 'Toque num relato para ver o chamado no mapa.';
    document.getElementById('mine-empty-cta').hidden = !signedIn || total > 0;
    document.getElementById('mine-login').hidden = signedIn;
}

window.addEventListener('outbox-change', (event) => {
    const count = event.detail.count;
    const line = document.getElementById('my-pending');
    line.textContent = count === 1 ? '1 relato esperando conexão' : `${numberFormat.format(count)} relatos esperando conexão`;
    line.hidden = count === 0;
});

document.getElementById('mine-login').addEventListener('click', () =>
    openLogin('Entre com o seu e-mail para ver os seus relatos.', 'mine'));

document.getElementById('my-reports-more').addEventListener('click', () =>
    loadMyReports(true).catch((error) => setMyReportsMessage(error.message, 'error')));
