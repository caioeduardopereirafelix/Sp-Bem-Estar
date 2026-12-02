import {loadReporter, sendReport} from './reporter.js';
import {showToast} from './ui.js';
import {loadIssues} from './issues.js';
import {loadDistricts} from './districts.js';
import {loadMyReports} from './mine.js';

const DB_NAME = 'spbemestar';
const STORE = 'outbox';
const MAX_SIDE = 1600;
const JPEG_QUALITY = 0.82;
const SEND_TIMEOUT = 90_000;

export const OFFLINE_NOTICE = 'Sem sinal: o relato fica guardado e é enviado sozinho quando a conexão voltar.';

let database = null;
let flushing = null;

function openDatabase() {
    database ??= new Promise((resolve, reject) => {
        const request = indexedDB.open(DB_NAME, 1);
        request.onupgradeneeded = () => request.result.createObjectStore(STORE, {keyPath: 'id', autoIncrement: true});
        request.onsuccess = () => resolve(request.result);
        request.onerror = () => reject(request.error);
        request.onblocked = () => reject(new Error('IndexedDB bloqueado'));
    }).catch((error) => {
        database = null;
        throw error;
    });
    return database;
}

async function withStore(mode, action) {
    const db = await openDatabase();
    return new Promise((resolve, reject) => {
        const transaction = db.transaction(STORE, mode);
        const request = action(transaction.objectStore(STORE));
        transaction.oncomplete = () => resolve(request?.result);
        transaction.onerror = () => reject(transaction.error);
        transaction.onabort = () => reject(transaction.error ?? new Error('Transação cancelada'));
    });
}

const currentEmail = () => loadReporter()?.email ?? null;

async function pendingItems() {
    const email = currentEmail();
    const items = await withStore('readonly', (store) => store.getAll());
    return (items ?? []).filter((item) => item.email === email);
}

export function isNetworkError(error) {
    if (error?.status || error?.loginRequired) {
        return false;
    }
    return navigator.onLine === false || error instanceof TypeError
        || error?.name === 'AbortError' || error?.name === 'TimeoutError';
}

export function sendWithTimeout(data) {
    if (navigator.onLine === false) {
        return Promise.reject(new TypeError('Sem conexão'));
    }
    const controller = new AbortController();
    const timer = setTimeout(() => controller.abort(), SEND_TIMEOUT);
    return sendReport(data, controller.signal).finally(() => clearTimeout(timer));
}

export async function enqueueReport(data) {
    const photo = data.get('photo');
    const item = {
        email: currentEmail(),
        category: data.get('category'),
        latitude: data.get('latitude'),
        longitude: data.get('longitude'),
        photo: {blob: photo, name: photo.name || 'foto.jpg'},
        extras: data.getAll('extraPhoto').map((file) => ({blob: file, name: file.name || 'foto.jpg'})),
        createdAt: Date.now(),
    };
    await withStore('readwrite', (store) => store.add(item));
    await announceCount();
}

function formDataOf(item) {
    const data = new FormData();
    data.set('category', item.category);
    data.set('latitude', item.latitude);
    data.set('longitude', item.longitude);
    data.set('photo', item.photo.blob, item.photo.name);
    item.extras.forEach((extra) => data.append('extraPhoto', extra.blob, extra.name));
    return data;
}

async function announceCount() {
    let count = 0;
    try {
        count = (await pendingItems()).length;
    } catch {
    }
    window.dispatchEvent(new CustomEvent('outbox-change', {detail: {count}}));
    return count;
}

const keepsTrying = (status) => status === 401 || status === 408 || status === 429 || status >= 500;

async function sendPending() {
    let items;
    try {
        items = await pendingItems();
    } catch {
        return;
    }
    let sent = 0;
    for (const item of items.sort((a, b) => a.createdAt - b.createdAt)) {
        try {
            await sendWithTimeout(formDataOf(item));
            await withStore('readwrite', (store) => store.delete(item.id));
            sent++;
        } catch (error) {
            if (isNetworkError(error) || error.loginRequired || keepsTrying(error.status)) {
                break;
            }
            await withStore('readwrite', (store) => store.delete(item.id)).catch(() => {});
            showToast(`Um relato guardado não pôde ser enviado: ${error.message}`, 10000);
        }
    }
    await announceCount();
    if (sent > 0) {
        showToast(sent === 1 ? 'Relato enviado' : `${sent} relatos enviados`);
        await Promise.allSettled([loadIssues(), loadDistricts(), loadMyReports()]);
    }
}

export function flushOutbox() {
    if (navigator.onLine === false || typeof indexedDB === 'undefined') {
        return Promise.resolve();
    }
    flushing ??= (navigator.locks
        ? navigator.locks.request('spbemestar-outbox', {ifAvailable: true}, (lock) => lock && sendPending())
        : sendPending()
    ).catch(() => {}).finally(() => {
        flushing = null;
    });
    return flushing;
}

export function refreshOutboxCount() {
    if (typeof indexedDB === 'undefined') {
        return Promise.resolve(0);
    }
    return announceCount();
}

function outputName(name) {
    return `${(name || 'foto').replace(/\.[^.]*$/, '')}.jpg`;
}

async function decode(file) {
    if (window.createImageBitmap) {
        try {
            return await createImageBitmap(file, {imageOrientation: 'from-image'});
        } catch {
        }
    }
    const url = URL.createObjectURL(file);
    try {
        const image = new Image();
        image.src = url;
        await image.decode();
        return image;
    } finally {
        URL.revokeObjectURL(url);
    }
}

export async function shrinkPhoto(file) {
    if (!(file instanceof Blob) || !file.type.startsWith('image/') || file.type === 'image/gif') {
        return file;
    }
    try {
        const image = await decode(file);
        const width = image.width;
        const height = image.height;
        const scale = Math.min(1, MAX_SIDE / Math.max(width, height));
        const canvas = document.createElement('canvas');
        canvas.width = Math.max(1, Math.round(width * scale));
        canvas.height = Math.max(1, Math.round(height * scale));
        const context = canvas.getContext('2d');
        context.fillStyle = '#fff';
        context.fillRect(0, 0, canvas.width, canvas.height);
        context.drawImage(image, 0, 0, canvas.width, canvas.height);
        image.close?.();
        const blob = await new Promise((resolve) => canvas.toBlob(resolve, 'image/jpeg', JPEG_QUALITY));
        if (!blob || blob.size >= file.size) {
            return file;
        }
        return new File([blob], outputName(file.name), {type: 'image/jpeg', lastModified: Date.now()});
    } catch {
        return file;
    }
}

window.addEventListener('outbox-check', () => {
    refreshOutboxCount().then(() => flushOutbox());
});
window.addEventListener('online', () => flushOutbox());
window.addEventListener('focus', () => flushOutbox());
document.addEventListener('visibilitychange', () => {
    if (document.visibilityState === 'visible') {
        flushOutbox();
    }
});
