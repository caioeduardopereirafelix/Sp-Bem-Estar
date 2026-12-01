const KEY = 'onboarding-done';

const dialog = document.getElementById('onboarding');
const steps = [...dialog.querySelectorAll('.onboarding-step')];
const dots = [...dialog.querySelectorAll('.onboarding-dots li')];
const next = document.getElementById('onboarding-next');
const skip = document.getElementById('onboarding-skip');

let current = 0;

function seen() {
    try {
        return localStorage.getItem(KEY) === '1';
    } catch {
        return true;
    }
}

function remember() {
    try {
        localStorage.setItem(KEY, '1');
    } catch {
    }
}

export function shouldShowOnboarding() {
    const params = new URLSearchParams(location.search);
    return !seen() && !params.has('issue') && !params.has('acao') && !params.has('aba')
        && typeof dialog.showModal === 'function';
}

function render() {
    steps.forEach((step, index) => {
        step.hidden = index !== current;
    });
    dots.forEach((dot, index) => dot.classList.toggle('active', index === current));
    const last = current === steps.length - 1;
    next.textContent = last ? 'Começar' : 'Próximo';
    skip.hidden = last;
}

export function showOnboarding() {
    return new Promise((resolve) => {
        current = 0;
        render();
        dialog.addEventListener('close', () => {
            remember();
            resolve();
        }, {once: true});
        dialog.showModal();
        next.focus();
    });
}

next.addEventListener('click', () => {
    if (current === steps.length - 1) {
        dialog.close();
        return;
    }
    current++;
    render();
    next.focus();
});

skip.addEventListener('click', () => dialog.close());
