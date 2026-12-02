import {api, canHover, categoryIcon, escapeHtml, isDesktop, numberFormat, shortName, state, timeAgo} from './core.js';
import {issueLayer, map} from './mapview.js';
import {showView} from './sheet.js';
import {centerShowing, knownUserLatLng, mapPadding, setFollow} from './location.js';
import {markerSvg, peopleLabel, reportsLabel, showToast} from './ui.js';
import {citizenSignedIn, reporterFetch} from './reporter.js';
import {openLogin} from './login.js';

export function scheduleIssueLoad() {
    if (state.autoPanning) {
        state.autoPanning = false;
        return;
    }
    if (state.loaded?.zoom === map.getZoom() && state.loaded.bounds.contains(map.getBounds())) {
        renderIssueCount();
        return;
    }
    clearTimeout(state.loadTimer);
    state.loadTimer = setTimeout(loadIssues, 250);
}

export async function loadIssues() {
    const visible = map.getBounds();
    if (visible.getWest() >= visible.getEast() || visible.getSouth() >= visible.getNorth()) {
        return;
    }
    const padded = visible.pad(0.3);
    const bounds = L.latLngBounds([Math.max(padded.getSouth(), -90), Math.max(padded.getWest(), -180)],
        [Math.min(padded.getNorth(), 90), Math.min(padded.getEast(), 180)]);
    const params = new URLSearchParams({
        bbox: [bounds.getWest(), bounds.getSouth(), bounds.getEast(), bounds.getNorth()].map((v) => v.toFixed(6)).join(','),
    });
    if (state.filters.category) params.set('category', state.filters.category);

    const collection = await api(`/issues?${params}`);
    state.loaded = {bounds, zoom: map.getZoom(), truncated: collection.features.length >= 500};
    issueLayer.clearLayers();
    state.markers.clear();
    nearby.clear();
    for (const feature of collection.features) {
        const [lon, lat] = feature.geometry.coordinates;
        const p = feature.properties;
        const marker = L.marker([lat, lon], {
            icon: L.divIcon({className: '', html: markerSvg(28), iconSize: [28, 28]}),
            title: p.categoryName,
            keyboard: true,
        });
        if (canHover()) {
            marker.bindTooltip(escapeHtml(shortName(p.category, p.categoryName)));
        }
        marker.on('click', () => openIssue(feature.id, marker));
        issueLayer.addLayer(marker);
        state.markers.set(feature.id, marker);
        nearby.set(feature.id, {id: feature.id, latlng: L.latLng(lat, lon), ...p});
    }
    renderIssueCount();
}

function renderIssueCount() {
    const visible = map.getBounds();
    let count = 0;
    state.markers.forEach((marker) => {
        if (visible.contains(marker.getLatLng())) count++;
    });
    document.getElementById('issue-count').textContent = count === 0
        ? 'Nenhum problema relatado nesta área'
        : `${numberFormat.format(count)} ${count === 1 ? 'problema relatado' : 'problemas relatados'} nesta área${
            state.loaded?.truncated ? ' (mostrando parte)' : ''}`;
    renderNearby(visible);
}

const NEARBY_LIMIT = 20;
const nearby = new Map();
const nearbyList = document.getElementById('nearby-list');

function renderNearby(visible) {
    const user = knownUserLatLng();
    const origin = user && visible.pad(0.5).contains(user) ? user : map.getCenter();
    const items = [...nearby.values()]
        .filter((item) => visible.contains(item.latlng))
        .map((item) => ({...item, distance: origin.distanceTo(item.latlng)}))
        .sort((a, b) => a.distance - b.distance)
        .slice(0, NEARBY_LIMIT);
    const hint = document.getElementById('nearby-hint');
    hint.hidden = items.length === 0;
    hint.textContent = origin === user
        ? 'Os mais perto de você primeiro. Toque num problema para ver os detalhes.'
        : 'Os mais perto do centro do mapa primeiro. Toque num problema para ver os detalhes.';
    document.getElementById('explore-lede').hidden = items.length > 0;
    nearbyList.innerHTML = items.map((item) => `<li><button type="button" class="nearby-item" data-id="${item.id}">
            ${item.photoUrl
                ? `<img class="nearby-photo" src="${escapeHtml(item.photoUrl)}" alt="" loading="lazy" width="56" height="56">`
                : `<span class="nearby-photo nearby-icon">${categoryIcon(item.category)}</span>`}
            <span class="nearby-text">
                <span class="nearby-title">${escapeHtml(shortName(item.category, item.categoryName))}</span>
                <span class="nearby-meta">${distanceLabel(item.distance, origin === user)}, ${seenLabel(item.reporterCount)}</span>
                ${item.neighborhood ? `<span class="nearby-meta">${escapeHtml(item.neighborhood)}</span>` : ''}
            </span>
        </button></li>`).join('');
}

function distanceLabel(meters, fromUser) {
    const value = meters < 1000
        ? `${numberFormat.format(Math.max(10, Math.round(meters / 10) * 10))} m`
        : `${(meters / 1000).toLocaleString('pt-BR', {maximumFractionDigits: 1})} km`;
    return fromUser ? `A ${value} de você` : `A ${value} do centro`;
}

function seenLabel(people) {
    return people === 1 ? '1 pessoa viu' : `${numberFormat.format(people)} pessoas viram`;
}

nearbyList.addEventListener('click', (event) => {
    const button = event.target.closest('[data-id]');
    if (!button) {
        return;
    }
    const id = Number(button.dataset.id);
    const marker = state.markers.get(id);
    if (marker) {
        openIssue(id, marker);
    }
});

export function openIssue(id, marker) {
    setFollow(false);
    if (isDesktop()) {
        if (!marker.getPopup()) {
            marker.bindPopup('Carregando…', {maxWidth: 320, minWidth: 260, autoPanPaddingTopLeft: mapPadding()});
            marker.on('popupopen', () => showIssue(id, popupHost(marker)));
        }
        marker.openPopup();
        return;
    }
    map.closePopup();
    selectMarker(marker);
    issueDetail.innerHTML = '<p class="hint">Carregando…</p>';
    showView('issue');
    setTimeout(() => map.panTo(centerShowing(marker.getLatLng(), map.getZoom()), {animate: true}), 280);
    showIssue(id, sheetHost);
}

const issueDetail = document.getElementById('issue-detail');

function popupHost(marker) {
    return {
        setContent: (html) => marker.setPopupContent(html),
        element: () => marker.getPopup()?.getElement(),
        close: () => marker.closePopup(),
    };
}

const sheetHost = {
    setContent: (html) => {
        issueDetail.innerHTML = html;
    },
    element: () => issueDetail,
    close: () => showView('explore'),
};

export function selectMarker(marker) {
    state.selectedMarker?.getElement()?.classList.remove('selected');
    state.selectedMarker = marker;
    marker?.getElement()?.classList.add('selected');
}

document.getElementById('issue-back').addEventListener('click', () => showView('explore'));

async function showIssue(id, host, vote = null, note = null) {
    try {
        const issue = await api(`/issues/${id}`);
        const [hero, ...more] = issue.reports.flatMap((r) => r.photoUrls?.length ? r.photoUrls : [r.photoUrl]);
        const photos = more.slice(0, 6).map((url) =>
            `<a href="${url}" target="_blank" rel="noopener"><img src="${url}" alt="Outra foto do problema" loading="lazy"></a>`).join('');
        const heroHtml = hero ? `<a class="popup-hero" href="${hero}" target="_blank" rel="noopener">
                <img src="${hero}" alt="Foto do problema"></a>` : '';

        host.setContent(`<div class="issue-popup">
            ${heroHtml}
            <h3>${escapeHtml(issue.categoryName)}</h3>
            <ul class="popup-facts">
                <li><strong>${peopleLabel(issue.reporterCount)}</strong>${seenDetail(issue)}</li>
                <li>Primeiro relato ${timeAgo(issue.firstReportedAt)}</li>
                <li>${escapeHtml(issue.neighborhood ?? 'Fora dos distritos importados')}, chamado #${issue.id}</li>
            </ul>
            <button type="button" class="button popup-share" data-share>Compartilhar o problema com outras pessoas</button>
            ${photos ? `<div class="photos">${photos}</div>` : ''}
            <section class="community" aria-label="Ainda está lá?">${communityHtml(issue.community, vote, note)}</section>
        </div>`);
        bindCommunity(issue.id, host);
        bindShare(issue, host);
    } catch (error) {
        host.setContent(`<p class="message error">${escapeHtml(error.message)}</p>`);
    }
}

function seenDetail(issue) {
    const confirmed = issue.reporterCount - issue.photoReporterCount;
    if (confirmed <= 0) {
        return issue.reportCount !== issue.photoReporterCount
            ? `<br>${reportsLabel(issue.reportCount, issue.photoReporterCount)}` : '';
    }
    const reported = issue.photoReporterCount === 1 ? '1 relatou com foto' : `${numberFormat.format(issue.photoReporterCount)} relataram com foto`;
    const stillThere = confirmed === 1 ? '1 confirmou que ainda está lá' : `${numberFormat.format(confirmed)} confirmaram que ainda está lá`;
    return `<br>${reported}, ${stillThere}`;
}

function communityHtml(community, vote, note) {
    if (community.resolved) {
        return `<p class="community-done">Consertado: ${numberFormat.format(community.fixed)} ${community.fixed === 1
            ? 'pessoa confirmou' : 'pessoas confirmaram'}.</p>`;
    }
    const seen = community.lastStillThereAt
        ? ` Última confirmação de que ainda está lá: ${timeAgo(community.lastStillThereAt)}.` : '';
    return `<h4>Ainda está lá?</h4>
        <p class="hint">${community.fixed} de ${community.fixedNeeded} confirmações de que foi consertado.${seen}</p>
        <div class="community-actions">
            <button type="button" class="button" data-vote="still" aria-pressed="${vote === 'still'}">Ainda está lá</button>
            <button type="button" class="button" data-vote="fixed" aria-pressed="${vote === 'fixed'}">Já consertaram</button>
        </div>
        <p class="message" aria-live="polite">${note ?? ''}</p>`;
}

function bindShare(issue, host) {
    host.element()?.querySelector('[data-share]')?.addEventListener('click', (event) => {
        event.stopPropagation();
        shareIssue(issue);
    });
}

async function shareIssue(issue) {
    const url = `${location.origin}/chamado/${issue.id}`;
    const place = issue.neighborhood ? ` em ${issue.neighborhood}` : '';
    const data = {
        title: `${issue.categoryName}${place}`,
        text: `${issue.categoryName}${place}. Veja no mapa e diga se ainda está lá:`,
        url,
    };
    if (navigator.share && (!navigator.canShare || navigator.canShare(data))) {
        try {
            await navigator.share(data);
            return;
        } catch (error) {
            if (error.name === 'AbortError') {
                return;
            }
        }
    }
    try {
        await navigator.clipboard.writeText(url);
        showToast('Link do chamado copiado. Cole onde quiser compartilhar.');
    } catch {
        showToast(`Copie o link do chamado: ${url}`, 12000);
    }
}

function bindCommunity(issueId, host) {
    const section = host.element()?.querySelector('.community');
    section?.querySelectorAll('[data-vote]').forEach((button) => {
        button.addEventListener('click', (event) => {
            event.stopPropagation();
            castVote(issueId, button.dataset.vote, host);
        });
    });
}

async function castVote(issueId, choice, host) {
    if (!citizenSignedIn()) {
        openLogin('Entre com o seu e-mail para dizer se o problema ainda está lá.');
        return;
    }
    const section = host.element()?.querySelector('.community');
    section?.querySelectorAll('[data-vote]').forEach((b) => {
        b.disabled = true;
    });
    try {
        const community = await reporterFetch(`/issues/${issueId}/confirmations`, {
            method: 'POST',
            headers: {'Content-Type': 'application/json'},
            body: JSON.stringify({stillThere: choice === 'still'}),
        });
        if (community.resolved) {
            host.close();
            showToast('Obrigado! Com a sua confirmação, o problema foi marcado como consertado e saiu do mapa.');
            await loadIssues();
            return;
        }
        await showIssue(issueId, host, choice, choice === 'still'
            ? 'Obrigado! O problema continua no mapa.'
            : 'Obrigado! Quando mais pessoas confirmarem, ele sai do mapa.');
    } catch (error) {
        if (error.loginRequired) {
            openLogin(error.message);
            return;
        }
        section?.querySelectorAll('[data-vote]').forEach((b) => {
            b.disabled = false;
        });
        const message = section?.querySelector('.message');
        if (message) {
            message.textContent = error.message;
            message.className = 'message error';
        }
    }
}

export function renderCategoryChips() {
    const chips = [{code: '', name: 'Todos'}, ...state.categories];
    const container = document.getElementById('category-chips');
    container.innerHTML = chips.map((c) => `<button type="button" class="chip" data-category="${c.code}"
        aria-pressed="${state.filters.category === c.code}">${c.code ? categoryIcon(c.code) : ''}${
        escapeHtml(c.code ? shortName(c.code, c.name) : c.name)}</button>`).join('');
    container.querySelectorAll('[data-category]').forEach((chip) => {
        chip.addEventListener('click', () => {
            state.filters.category = chip.dataset.category;
            renderCategoryChips();
            loadIssues();
        });
    });
}
