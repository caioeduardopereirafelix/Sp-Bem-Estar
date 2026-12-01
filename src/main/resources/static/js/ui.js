import {MARKER_COLOR, numberFormat} from './core.js';

export const toast = document.getElementById('toast');

let toastTimer = null;

export function showToast(text, duration = 6000) {
    toast.textContent = text;
    toast.hidden = false;
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => {
        toast.hidden = true;
    }, duration);
}

export function markerSvg(size = 18) {
    const c = size / 2;
    const r = size / 2 - 3;
    const mark = `<circle cx="${c}" cy="${c}" r="${r}"/>`;
    return `<svg width="${size}" height="${size}" viewBox="0 0 ${size} ${size}" aria-hidden="true">
        <g fill="none" stroke="rgba(11,11,11,0.55)" stroke-width="4">${mark}</g>
        <g fill="${MARKER_COLOR}" stroke="#ffffff" stroke-width="2">${mark}</g></svg>`;
}

export function peopleLabel(reporters) {
    return reporters === 1 ? '1 pessoa viu este problema' : `${numberFormat.format(reporters)} pessoas viram este problema`;
}

export function reportsLabel(reports, reporters) {
    const text = `${numberFormat.format(reports)} relato${reports === 1 ? '' : 's'}`;
    return reporters === reports ? text
        : `${text} de ${numberFormat.format(reporters)} pessoa${reporters === 1 ? '' : 's'}`;
}
