let currentBaseUrl = '';
let currentPath = '';
let currentFilter = 'all';
let currentSearch = '';
let allItems = [];
let isGridView = true;
let distractionFreeFileManager = localStorage.getItem('distractionFreeFileManager') === 'true';
let currentFolderStats = { fileCount: 0, folderCount: 0, totalSize: 0 };

function initTheme() {
    const savedTheme = localStorage.getItem('theme');
    if (savedTheme === 'dark') document.body.classList.add('dark-theme');
    updateThemeIcon();
}

function toggleTheme() {
    document.body.classList.toggle('dark-theme');
    localStorage.setItem('theme', document.body.classList.contains('dark-theme') ? 'dark' : 'light');
    updateThemeIcon();
    lucide.createIcons();
}

function updateThemeIcon() {
    const iconEl = document.getElementById('themeIcon');
    if (iconEl) iconEl.setAttribute('data-lucide', document.body.classList.contains('dark-theme') ? 'sun' : 'moon');
}

function toggleSidebar() {
    const sidebar = document.getElementById('sidebar');
    const overlay = document.getElementById('mobileOverlay');
    if (window.innerWidth <= 900) {
        sidebar.classList.toggle('open');
        overlay.classList.toggle('active');
    } else {
        sidebar.classList.toggle('collapsed');
    }
}

function toggleDistractionFreeFileManager() {
    distractionFreeFileManager = !distractionFreeFileManager;
    localStorage.setItem('distractionFreeFileManager', distractionFreeFileManager);

    const btn = document.getElementById('distractionFreeFileBtn');

    if (distractionFreeFileManager) {
        document.body.classList.add('distraction-free-file-manager');
        if (btn) btn.innerHTML = '<i data-lucide="eye"></i>';
        showToast('Distraction Free Mode Enabled', 'success');
    } else {
        document.body.classList.remove('distraction-free-file-manager');
        if (btn) btn.innerHTML = '<i data-lucide="eye-off"></i>';
        showToast('Standard Mode', 'info');
    }
    lucide.createIcons();
}

async function connectToServer() {
    const ip = document.getElementById('serverIp').value.trim();
    const port = document.getElementById('serverPort').value.trim();
    if (!ip || !port) { showToast('Enter IP and port', 'warning'); return; }
    currentBaseUrl = `http://${ip}:${port}`;
    localStorage.setItem('serverIp', ip);
    localStorage.setItem('serverPort', port);
    if (window.innerWidth <= 900) toggleSidebar();
    document.getElementById('fileGrid').innerHTML = `<div class="empty-state"><i data-lucide="loader-2" class="spinner" style="width: 56px; height: 56px;"></i><p>Connecting...</p></div>`;
    lucide.createIcons();
    await loadContents();
    await loadFolderTree();
    await loadGlobalStats();
    loadDeviceCount();
    setInterval(loadDeviceCount, 10000);
    setInterval(loadGlobalStats, 30000);
    setInterval(loadFolderTree, 30000);
}

function autoDetectIp() {
    const hostname = window.location.hostname;
    document.getElementById('serverIp').value = hostname || 'localhost';
    connectToServer();
}

async function loadContents() {
    try {
        const url = `${currentBaseUrl}/api/folders/contents?path=${encodeURIComponent(currentPath)}`;
        const response = await fetch(url);
        if (!response.ok) throw new Error(`HTTP ${response.status}`);
        const data = await response.json();
        allItems = [...data.folders.map(f => ({ ...f, isDirectory: true })), ...data.files];
        currentFolderStats = { fileCount: data.fileCount || 0, folderCount: data.folderCount || 0, totalSize: data.totalSize || 0 };
        updateFolderStats();
        displayFiles(allItems);
        updateBreadcrumb(data.currentPath);
    } catch (error) {
        console.error('Load error:', error);
        document.getElementById('fileGrid').innerHTML = `<div class="empty-state"><i data-lucide="alert-triangle" style="width: 56px; height: 56px;"></i><p>Connection failed</p></div>`;
        lucide.createIcons();
    }
}

function updateFolderStats() {
    document.getElementById('folderFileCount').innerHTML = `<i data-lucide="file"></i> ${currentFolderStats.fileCount}`;
    document.getElementById('folderCount').innerHTML = `<i data-lucide="folder"></i> ${currentFolderStats.folderCount}`;
    document.getElementById('folderTotalSize').innerHTML = `<i data-lucide="hard-drive"></i> ${formatFileSize(currentFolderStats.totalSize)}`;
    lucide.createIcons();
}

async function loadGlobalStats() {
    if (!currentBaseUrl) return;
    try {
        const sysRes = await fetch(`${currentBaseUrl}/api/system/info`);
        const sys = await sysRes.json();
        const filesRes = await fetch(`${currentBaseUrl}/api/folders/contents?path=`);
        const files = await filesRes.json();
        document.getElementById('storageUsed').innerHTML = `<i data-lucide="gauge"></i> ${sys.usedSpaceFormatted} (${sys.usagePercentage}%)`;
        document.getElementById('globalFileCount').innerHTML = `<i data-lucide="database"></i> ${files.fileCount || 0}`;
        document.getElementById('globalTotalSize').innerHTML = `<i data-lucide="hard-drive"></i> ${formatFileSize(files.totalSize || 0)}`;
        lucide.createIcons();
    } catch (e) { console.error('Failed to load global stats:', e); }
}

async function loadFolderTree() {
    try {
        const response = await fetch(`${currentBaseUrl}/api/folders/tree`);
        const folders = await response.json();
        const tree = document.getElementById('folderTree');

        let html = `<div class="tree-item ${currentPath === '' ? 'active' : ''}" onclick="navigateTo('')"><i data-lucide="folder-root"></i> <span class="tree-label">Root Directory</span></div>`;

        const buildTree = (items, depth = 1) => {
            items.forEach(f => {
                const isActive = currentPath === f.path || currentPath.startsWith(f.path + '/');
                html += `
                <div class="tree-item ${isActive ? 'active' : ''}" onclick="navigateTo('${f.path}')" style="padding-left: calc(1rem + ${depth * 14}px)">
                    <i data-lucide="folder"></i> 
                    <span class="tree-label" title="${escapeHtml(f.name)}">${escapeHtml(f.name)}</span>
                    <span class="tree-badge">${f.fileCount}</span>
                </div>`;
                if (f.children) buildTree(f.children, depth + 1);
            });
        };

        buildTree(folders);
        tree.innerHTML = html;
        lucide.createIcons();
    } catch (e) { console.error('Failed to load folder tree:', e); }
}

function navigateTo(path) {
    currentPath = path || '';
    document.getElementById('searchInput').value = '';
    currentSearch = '';
    loadContents();
}

function updateBreadcrumb(path) {
    const parts = path.split('/').filter(p => p);
    const breadcrumb = document.getElementById('breadcrumb');
    let html = `<span class="breadcrumb-item ${parts.length === 0 ? 'active' : ''}" onclick="navigateTo('')"><i data-lucide="home"></i> Root</span>`;
    parts.forEach((part, i) => {
        const isLast = i === parts.length - 1;
        html += `<i data-lucide="chevron-right" style="color:var(--text-muted); width:18px;"></i><span class="breadcrumb-item ${isLast ? 'active' : ''}" onclick="navigateTo('${parts.slice(0, i + 1).join('/')}')">${escapeHtml(part)}</span>`;
    });
    breadcrumb.innerHTML = html;
    lucide.createIcons();
}

function filterFiles(type) {
    currentFilter = type;
    document.querySelectorAll('.filter-btn').forEach(btn => btn.classList.remove('active'));
    event.currentTarget.classList.add('active');
    if (currentSearch) performGlobalSearch(currentSearch);
    else displayFiles(allItems);
}

function toggleView() {
    isGridView = !isGridView;
    document.getElementById('viewIcon').setAttribute('data-lucide', isGridView ? 'layout-list' : 'layout-grid');
    displayFiles(allItems);
}

function showCreateFolderModal() {
    withAdminAuth(async () => {
        const modal = document.createElement('div');
        modal.className = 'modal';
        modal.innerHTML = `
            <div class="modal-content">
                <h3><i data-lucide="folder-plus"></i> Create New Folder</h3>
                <input type="text" id="newFolderName" placeholder="Folder name" autocomplete="off">
                <div class="modal-buttons">
                    <button onclick="this.closest('.modal').remove()" style="background: var(--bg-main); color: var(--text-main); border: 1px solid var(--border);">Cancel</button>
                    <button id="createFolderBtn" style="background: var(--gradient-primary); color: white;">Create</button>
                </div>
            </div>
        `;
        document.body.appendChild(modal);
        lucide.createIcons({ nodes: [modal] });
        const input = modal.querySelector('#newFolderName');
        input.focus();
        modal.querySelector('#createFolderBtn').onclick = async () => {
            const folderName = input.value.trim();
            if (folderName) {
                const folderPath = currentPath ? `${currentPath}/${folderName}` : folderName;
                const response = await fetch(`${currentBaseUrl}/api/folders`, {
                    method: 'POST',
                    headers: { ...getAuthHeader(), 'Content-Type': 'application/json' },
                    body: JSON.stringify({ path: folderPath, createParents: true })
                });
                if (response.ok) { showToast('Folder created', 'success'); loadContents(); loadFolderTree(); }
                else showToast('Failed to create folder', 'error');
                modal.remove();
            }
        };
        input.addEventListener('keypress', e => { if (e.key === 'Enter') modal.querySelector('#createFolderBtn').click(); });
    }, 'create folder');
}

async function uploadFiles() {
    const files = document.getElementById('uploadInput').files;
    if (!files.length) return;
    withAdminAuth(async () => {
        const formData = new FormData();
        for (const file of files) formData.append('file', file);
        if (currentPath) formData.append('path', currentPath);
        const response = await fetch(`${currentBaseUrl}/api/files/upload`, { method: 'POST', headers: getAuthHeader(), body: formData });
        if (response.ok) { showToast(`Uploaded ${files.length} file(s)`, 'success'); loadContents(); loadGlobalStats(); }
        else showToast('Upload failed', 'error');
        document.getElementById('uploadInput').value = '';
    }, 'upload files');
}

function playFile(path, contentType, name) {
    const params = new URLSearchParams();
    params.append('path', normalizePath(path));
    params.append('baseUrl', currentBaseUrl);
    params.append('type', contentType);
    params.append('name', name);
    params.append('currentFolder', normalizePath(currentPath));
    window.location.href = `player.html?${params.toString()}`;
}

function handleItemClick(item) {
    if (item.isDirectory) navigateTo(item.path);
    else playFile(item.path, item.contentType || '', item.name || item.filename);
}

// Initialize System
initTheme();
lucide.createIcons();

const savedIp = localStorage.getItem('serverIp');
const savedPort = localStorage.getItem('serverPort');
if (savedIp) document.getElementById('serverIp').value = savedIp;
if (savedPort) document.getElementById('serverPort').value = savedPort;
if (savedIp && savedPort) setTimeout(connectToServer, 500);

if (distractionFreeFileManager) {
    document.body.classList.add('distraction-free-file-manager');
    const btn = document.getElementById('distractionFreeFileBtn');
    if (btn) btn.innerHTML = '<i data-lucide="eye"></i>';
}