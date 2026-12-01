import {CITY, DISTRICT_COLORS, api, escapeHtml, numberFormat, state} from './core.js';
import {districtLayer, legend, map} from './mapview.js';

function countColor(count) {
    const index = state.districtBreaks.findIndex((limit) => count <= limit);
    return DISTRICT_COLORS[index === -1 ? DISTRICT_COLORS.length - 1 : index];
}

export function districtStyle(feature) {
    return {
        color: '#ffffff',
        weight: 1,
        fillColor: countColor(feature.properties.openIssues ?? 0),
        fillOpacity: 0.55,
    };
}

function computeBreaks(features) {
    const max = Math.max(0, ...features.map((f) => Number(f.properties.openIssues ?? 0)));
    if (max === 0) {
        return [0];
    }
    const steps = [0, ...[1, 2, 3, 4].map((i) => Math.ceil((max * i) / 4))];
    return [...new Set(steps)];
}

function renderLegend() {
    const breaks = state.districtBreaks;
    const rows = breaks.length === 1
        ? `<div class="legend-row"><span class="swatch" data-color="0"></span>Nenhum problema em aberto</div>`
        : breaks.map((limit, i) => {
            const text = i === 0 ? 'Nenhum' : `até ${numberFormat.format(limit)}`;
            return `<div class="legend-row"><span class="swatch" data-color="${i}"></span>${text}</div>`;
        }).join('');
    const container = legend.getContainer();
    container.innerHTML = `<h3>Problemas em aberto</h3>${rows}`;
    container.querySelectorAll('.swatch[data-color]').forEach((swatch) => {
        swatch.style.background = DISTRICT_COLORS[swatch.dataset.color];
    });
}

export async function loadDistricts() {
    const collection = await api(`/neighborhoods?city=${encodeURIComponent(CITY)}`);
    state.districtBreaks = computeBreaks(collection.features);
    districtLayer.clearLayers().addData(collection);
    if (map.hasLayer(districtLayer)) {
        renderLegend();
    }
    renderRanking(collection.features.map((f) => f.properties));
}

function renderRanking(stats) {
    const rows = stats.filter((s) => s.openIssues > 0)
        .sort((a, b) => b.openIssues - a.openIssues || a.name.localeCompare(b.name, 'pt-BR'))
        .slice(0, 10);
    document.getElementById('ranking-body').innerHTML = rows.length === 0
        ? '<tr><td colspan="2">Nenhum problema em aberto ainda.</td></tr>'
        : rows.map((s) => `<tr><td>${escapeHtml(s.name)}</td><td>${numberFormat.format(s.openIssues)}</td></tr>`)
            .join('');
}

document.getElementById('districts-toggle').addEventListener('change', (event) => {
    if (event.target.checked) {
        districtLayer.addTo(map);
        legend.addTo(map);
        renderLegend();
    } else {
        districtLayer.remove();
        legend.remove();
    }
});
