import {api, escapeHtml, isDesktop} from './core.js';
import {map} from './mapview.js';
import {setSheet} from './sheet.js';
import {setFollow} from './location.js';

const form = document.getElementById('search-form');
const input = document.getElementById('search-input');
const results = document.getElementById('search-results');
const message = document.getElementById('search-message');

let pin = null;

function setMessage(text, kind) {
    message.textContent = text;
    message.className = `message ${kind ?? ''}`;
}

function show(places) {
    results.innerHTML = places.map((place, index) => `<li><button type="button" data-index="${index}">
        <strong>${escapeHtml(place.name)}</strong>${place.detail ? `<span>${escapeHtml(place.detail)}</span>` : ''}
    </button></li>`).join('');
    results.hidden = places.length === 0;
    results.querySelectorAll('[data-index]').forEach((button) => {
        button.addEventListener('click', () => go(places[Number(button.dataset.index)]));
    });
}

function go(place) {
    setFollow(false);
    pin?.remove();
    pin = L.circleMarker([place.latitude, place.longitude], {
        radius: 9, weight: 3, color: '#ffffff', fillColor: '#0b3d91', fillOpacity: 1, interactive: false,
    }).addTo(map);
    map.setView([place.latitude, place.longitude], 17);
    if (isDesktop()) {
        map.panBy([-210, 0], {animate: false});
    } else {
        setSheet('peek');
    }
    results.hidden = true;
    input.value = place.name;
    setMessage('');
    document.querySelector('.views').scrollTop = 0;
}

form.addEventListener('submit', async (event) => {
    event.preventDefault();
    const query = input.value.trim();
    if (query.length < 3) {
        setMessage('Digite pelo menos 3 letras: uma rua, um bairro ou um lugar.', 'error');
        return;
    }
    const button = form.querySelector('[type="submit"]');
    button.disabled = true;
    setMessage('Buscando…');
    try {
        const {places} = await api(`/geocode?q=${encodeURIComponent(query)}`);
        show(places);
        setMessage(places.length ? '' : 'Nada encontrado em São Paulo. Tente o nome da rua com o bairro.',
            places.length ? '' : 'error');
    } catch (error) {
        results.hidden = true;
        setMessage(error.message, 'error');
    } finally {
        button.disabled = false;
    }
});

input.addEventListener('search', () => {
    if (!input.value) {
        results.hidden = true;
        setMessage('');
        pin?.remove();
        pin = null;
    }
});
