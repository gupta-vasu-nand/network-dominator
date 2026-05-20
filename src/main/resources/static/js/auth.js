let isAdmin = false;
let adminCredentials = null;

function getAuthHeader() {
    if (adminCredentials) {
        return { 'Authorization': 'Basic ' + btoa(adminCredentials) };
    }
    return {};
}

async function verifyPassword(password) {
    try {
        const response = await fetch(`${currentBaseUrl}/api/auth/login`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ password })
        });
        const result = await response.json();
        return result.success === true;
    } catch (error) {
        console.error('Password verification error:', error);
        return false;
    }
}

async function promptForPassword(action) {
    return new Promise((resolve) => {
        const modal = document.createElement('div');
        modal.className = 'modal';
        modal.innerHTML = `
            <div class="modal-content">
                <h3><i data-lucide="lock"></i> Authentication Required</h3>
                <p style="margin-bottom: 1.5rem; color: var(--text-muted);">Enter administrator password to ${action}:</p>
                <input type="password" id="passwordInput" class="password-input" placeholder="Password" autocomplete="off">
                <div class="modal-buttons">
                    <button id="cancelBtn" style="background: var(--bg-main); color: var(--text-main); border: 1px solid var(--border);">Cancel</button>
                    <button id="confirmBtn" style="background: var(--gradient-primary); color: white;">Confirm</button>
                </div>
            </div>
        `;
        document.body.appendChild(modal);
        lucide.createIcons({ nodes: [modal] });
        const input = modal.querySelector('#passwordInput');
        input.focus();
        const confirmBtn = modal.querySelector('#confirmBtn');
        const cancelBtn = modal.querySelector('#cancelBtn');
        const cleanup = () => modal.remove();
        confirmBtn.onclick = async () => {
            const password = input.value;
            if (!password) { showToast('Please enter a password', 'warning'); return; }
            const isValid = await verifyPassword(password);
            if (isValid) {
                adminCredentials = `admin:${password}`;
                isAdmin = true;
                cleanup();
                resolve(password);
            } else {
                showToast('Incorrect password', 'error');
                input.value = '';
                input.focus();
            }
        };
        cancelBtn.onclick = () => { cleanup(); resolve(null); };
        input.addEventListener('keypress', (e) => { if (e.key === 'Enter') confirmBtn.click(); });
    });
}

async function withAdminAuth(action, operationName) {
    if (isAdmin) return await action();
    const password = await promptForPassword(operationName);
    if (password) return await action();
    return null;
}