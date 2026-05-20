function generateDeviceFingerprint() {
    const screen = `${window.screen.width}x${window.screen.height}x${window.screen.colorDepth}`;
    const timezone = Intl.DateTimeFormat().resolvedOptions().timeZone;
    const language = navigator.language;
    const platform = navigator.platform;
    const userAgent = navigator.userAgent;
    const fingerprint = `${platform}|${language}|${timezone}|${screen}|${userAgent.substring(0, 50)}`;
    let hash = 0;
    for (let i = 0; i < fingerprint.length; i++) {
        hash = ((hash << 5) - hash) + fingerprint.charCodeAt(i);
        hash = hash & hash;
    }
    return Math.abs(hash).toString(36);
}

window.persistentSessionId = localStorage.getItem('deviceSessionId') || (() => {
    const id = generateDeviceFingerprint() + '-' + Date.now();
    localStorage.setItem('deviceSessionId', id);
    return id;
})();

const originalFetch = window.fetch;
window.fetch = function (url, options = {}) {
    const headers = options.headers || {};
    headers['X-Session-Id'] = window.persistentSessionId;
    options.headers = headers;
    return originalFetch.call(this, url, options);
};

const originalOpen = XMLHttpRequest.prototype.open;
XMLHttpRequest.prototype.open = function (method, url, async, user, password) {
    this._url = url;
    return originalOpen.call(this, method, url, async !== false, user, password);
};
const originalSend = XMLHttpRequest.prototype.send;
XMLHttpRequest.prototype.send = function (body) {
    this.setRequestHeader('X-Session-Id', window.persistentSessionId);
    return originalSend.call(this, body);
};

// Utility functions
function encodeFilePath(path) {
    if (!path) return '';
    return path.split('/').map(encodeURIComponent).join('/');
}

function formatFileSize(bytes) {
    if (!bytes || bytes === 0) return '0 B';
    const units = ['B', 'KB', 'MB', 'GB', 'TB'];
    const i = Math.floor(Math.log(bytes) / Math.log(1024));
    return `${(bytes / Math.pow(1024, i)).toFixed(1)} ${units[i]}`;
}

function formatDate(date) {
    return new Date(date).toLocaleDateString(undefined, { month: 'short', day: 'numeric', year: 'numeric' });
}

function escapeHtml(text) {
    if (!text) return '';
    const div = document.createElement('div');
    div.textContent = text;
    return div.innerHTML;
}

function normalizePath(path) {
    return path ? path.replace(/\\/g, '/') : '';
}

function showToast(message, type = 'info') {
    const toast = document.createElement('div');
    toast.className = `toast ${type}`;
    toast.innerHTML = `<i data-lucide="${type === 'success' ? 'check-circle' : type === 'error' ? 'alert-circle' : 'info'}"></i><span>${escapeHtml(message)}</span>`;
    document.body.appendChild(toast);
    lucide.createIcons({ nodes: [toast] });
    setTimeout(() => {
        toast.style.opacity = '0';
        setTimeout(() => toast.remove(), 300);
    }, 3000);
}

function showModal(title, content, onConfirm) {
    const modal = document.createElement('div');
    modal.className = 'modal';
    modal.innerHTML = `
        <div class="modal-content">
            <h3>${escapeHtml(title)}</h3>
            ${content}
            <div class="modal-buttons">
                <button onclick="this.closest('.modal').remove()" style="background: var(--bg-main); color: var(--text-main); border: 1px solid var(--border);">Cancel</button>
                <button id="modalConfirmBtn" style="background: var(--gradient-primary); color: white;">Confirm</button>
            </div>
        </div>
    `;
    document.body.appendChild(modal);
    lucide.createIcons({ nodes: [modal] });
    const confirmBtn = modal.querySelector('#modalConfirmBtn');
    confirmBtn.onclick = () => { onConfirm(); modal.remove(); };
    return modal;
}