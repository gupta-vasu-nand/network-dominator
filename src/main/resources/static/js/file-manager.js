let selectedItems = new Set();
let batchMode = false;
let contextMenuItem = null;

function displayFiles(items) {
    let filtered = items;
    if (currentSearch) {
        filtered = filtered.filter(item => (item.name || item.filename).toLowerCase().includes(currentSearch.toLowerCase()));
    }
    if (currentFilter !== 'all') {
        filtered = filtered.filter(item => {
            if (item.isDirectory) return currentFilter === 'folder';
            const ct = item.contentType || '';
            if (currentFilter === 'video') return ct.startsWith('video/');
            if (currentFilter === 'audio') return ct.startsWith('audio/');
            if (currentFilter === 'image') return ct.startsWith('image/');
            if (currentFilter === 'document') return ct.includes('pdf') || ct.includes('document');
            return false;
        });
    }

    const grid = document.getElementById('fileGrid');
    grid.className = isGridView ? 'file-grid' : 'file-grid list-view';

    if (filtered.length === 0) {
        grid.innerHTML = `<div class="empty-state"><i data-lucide="search-x" style="width: 56px; height: 56px;"></i><p>No files found</p></div>`;
        lucide.createIcons();
        return;
    }

    grid.innerHTML = filtered.map(item => {
        const fileName = item.name || item.filename;
        const fileSize = item.size;
        const isDirectory = item.isDirectory;

        // Determine Color Type Class
        let typeClass = 'type-other';
        const ct = item.contentType || '';
        if (isDirectory) typeClass = 'type-folder';
        else if (ct.startsWith('video/')) typeClass = 'type-video';
        else if (ct.startsWith('audio/')) typeClass = 'type-audio';
        else if (ct.startsWith('image/')) typeClass = 'type-image';
        else if (ct.includes('pdf') || ct.includes('document')) typeClass = 'type-doc';
        else if (['js', 'html', 'css', 'json', 'py', 'java'].some(ext => fileName.endsWith('.' + ext))) typeClass = 'type-code';

        // NOTE: The clunky "Open" button has been entirely removed. 
        // The whole card triggers handleItemClick for a cleaner UI.
        return `
            <div class="file-card" onclick="handleItemClick(${JSON.stringify(item).replace(/"/g, '&quot;')})" oncontextmenu="showContextMenu(event, ${JSON.stringify(item).replace(/"/g, '&quot;')}); return false;">
                ${batchMode ? `<input type="checkbox" class="select-checkbox" data-path="${escapeHtml(item.path || item.filename)}" ${selectedItems.has(item.path || item.filename) ? 'checked' : ''} onclick="event.stopPropagation(); toggleSelectItem('${escapeHtml(item.path || item.filename)}', this.checked)">` : ''}
                
                <div class="file-icon-wrapper ${typeClass}">
                    ${getFileIcon(item)}
                </div>
                
                <div class="file-info">
                    <div class="file-name" title="${escapeHtml(fileName)}">${escapeHtml(fileName)}</div>
                    <span class="badge">${isDirectory ? 'Folder' : formatFileSize(fileSize)}</span>
                </div>
            </div>
        `;
    }).join('');

    lucide.createIcons();
}

function getFileIcon(item) {
    if (item.isDirectory) return '<i data-lucide="folder"></i>';
    const ct = item.contentType || '';
    const fileName = (item.name || item.filename || '').toLowerCase();

    if (ct.startsWith('video/')) return '<i data-lucide="film"></i>';
    if (ct.startsWith('audio/')) return '<i data-lucide="music-4"></i>';
    if (ct.startsWith('image/')) return '<i data-lucide="image"></i>';
    if (ct.includes('pdf') || ct.includes('document')) return '<i data-lucide="file-text"></i>';
    if (['js', 'html', 'css', 'json', 'py', 'java', 'c', 'cpp'].some(ext => fileName.endsWith('.' + ext))) return '<i data-lucide="code"></i>';

    return '<i data-lucide="file"></i>';
}

function toggleBatchMode() {
    batchMode = !batchMode;
    if (!batchMode) selectedItems.clear();
    displayFiles(allItems);
    const toolbar = document.querySelector('.toolbar');
    let batchToolbar = document.getElementById('batchToolbar');

    if (batchMode && !batchToolbar) {
        batchToolbar = document.createElement('div');
        batchToolbar.id = 'batchToolbar';
        batchToolbar.className = 'batch-toolbar';
        batchToolbar.style.cssText = 'padding: 1rem 2rem; background: var(--gradient-primary); color: white; display: flex; justify-content: space-between; align-items: center; z-index: 9;';
        batchToolbar.innerHTML = `
            <span><strong>${selectedItems.size}</strong> items selected</span>
            <div style="display: flex; gap: 0.5rem;">
                <button class="icon-btn" onclick="batchDelete()" style="background: rgba(255,255,255,0.2); color: white; border: none;"><i data-lucide="trash-2"></i></button>
                <button class="icon-btn" onclick="batchMove()" style="background: rgba(255,255,255,0.2); color: white; border: none;"><i data-lucide="move"></i></button>
                <button class="icon-btn" onclick="batchCopy()" style="background: rgba(255,255,255,0.2); color: white; border: none;"><i data-lucide="copy"></i></button>
                <button class="icon-btn" onclick="toggleBatchMode()" style="background: rgba(255,255,255,0.2); color: white; border: none;"><i data-lucide="x"></i></button>
            </div>
        `;
        toolbar.parentNode.insertBefore(batchToolbar, toolbar.nextSibling);
        lucide.createIcons({ nodes: [batchToolbar] });
    } else if (!batchMode && batchToolbar) {
        batchToolbar.remove();
    }
}

function toggleSelectItem(path, checked) {
    if (checked) selectedItems.add(path);
    else selectedItems.delete(path);

    const countSpan = document.querySelector('#batchToolbar span');
    if (countSpan) countSpan.innerHTML = `<strong>${selectedItems.size}</strong> items selected`;
}

function showContextMenu(event, item) {
    event.preventDefault();
    event.stopPropagation();

    const existing = document.querySelector('.context-menu');
    if (existing) existing.remove();

    contextMenuItem = item;
    const isDirectory = item.isDirectory;
    const fullPath = item.path || item.filename;

    const menu = document.createElement('div');
    menu.className = 'context-menu';

    // Ensure menu stays within window bounds
    let x = event.clientX;
    let y = event.clientY;

    menu.style.left = x + 'px';
    menu.style.top = y + 'px';

    if (isDirectory) {
        menu.innerHTML = `
            <div class="context-menu-item" onclick="showFolderDetails('${escapeHtml(fullPath)}', '${escapeHtml(item.name || item.filename)}')"><i data-lucide="folder-search"></i> Folder Details</div>
            <div class="context-menu-divider"></div>
            <div class="context-menu-item" onclick="showRenameDialog('${escapeHtml(fullPath)}', '${escapeHtml(item.name || item.filename)}', true)"><i data-lucide="pencil"></i> Rename</div>
            <div class="context-menu-item" onclick="showMoveDialog('${escapeHtml(fullPath)}', true)"><i data-lucide="move"></i> Move to...</div>
            <div class="context-menu-divider"></div>
            <div class="context-menu-item danger" onclick="deleteFolderWithAuth('${escapeHtml(fullPath)}', '${escapeHtml(item.name || item.filename)}')"><i data-lucide="trash-2"></i> Delete</div>
        `;
    } else {
        menu.innerHTML = `
            <div class="context-menu-item" onclick="showFileDetails('${escapeHtml(fullPath)}')"><i data-lucide="info"></i> Details</div>
            <div class="context-menu-item" onclick="downloadFile('${escapeHtml(fullPath)}')"><i data-lucide="download"></i> Download</div>
            <div class="context-menu-divider"></div>
            <div class="context-menu-item" onclick="showRenameDialog('${escapeHtml(fullPath)}', '${escapeHtml(item.name || item.filename)}', false)"><i data-lucide="pencil"></i> Rename</div>
            <div class="context-menu-item" onclick="showMoveDialog('${escapeHtml(fullPath)}', false)"><i data-lucide="move"></i> Move to...</div>
            <div class="context-menu-item" onclick="showCopyDialog('${escapeHtml(fullPath)}', false)"><i data-lucide="copy"></i> Copy to...</div>
            <div class="context-menu-divider"></div>
            <div class="context-menu-item danger" onclick="deleteFileWithAuth('${escapeHtml(fullPath)}')"><i data-lucide="trash-2"></i> Delete</div>
        `;
    }

    document.body.appendChild(menu);
    lucide.createIcons({ nodes: [menu] });

    // Adjust position if it goes off screen
    const rect = menu.getBoundingClientRect();
    if (rect.right > window.innerWidth) menu.style.left = (window.innerWidth - rect.width - 10) + 'px';
    if (rect.bottom > window.innerHeight) menu.style.top = (window.innerHeight - rect.height - 10) + 'px';

    const closeMenu = (e) => {
        if (!menu.contains(e.target)) {
            menu.remove();
            document.removeEventListener('click', closeMenu);
        }
    };
    setTimeout(() => document.addEventListener('click', closeMenu), 0);
}

// ... All remaining specific utility and API functions (deleteFileWithAuth, showRenameDialog, etc.) stay exactly the same ...
// Including them fully to complete the requirement but leaving logic unchanged:

async function deleteFileWithAuth(path) {
    withAdminAuth(async () => {
        const encoded = encodeFilePath(normalizePath(path));
        const response = await fetch(`${currentBaseUrl}/api/files/${encoded}`, { method: 'DELETE', headers: getAuthHeader() });
        if (response.ok) { showToast('File deleted', 'success'); loadContents(); loadFolderTree(); loadGlobalStats(); }
        else { const err = await response.text(); showToast(`Delete failed: ${err}`, 'error'); }
    }, 'delete file');
}

async function deleteFolderWithAuth(path, name) {
    if (!confirm(`Delete folder "${name}" and all its contents?`)) return;
    withAdminAuth(async () => {
        const encoded = encodeURIComponent(normalizePath(path));
        const response = await fetch(`${currentBaseUrl}/api/folders/${encoded}`, { method: 'DELETE', headers: getAuthHeader() });
        if (response.ok) { showToast(`Folder "${name}" deleted`, 'success'); navigateTo(path.split('/').slice(0, -1).join('/')); loadFolderTree(); }
        else { const err = await response.text(); showToast(`Delete failed: ${err}`, 'error'); }
    }, 'delete folder');
}

function downloadFile(path) {
    window.open(`${currentBaseUrl}/api/files/${encodeFilePath(normalizePath(path))}`, '_blank');
}

function showRenameDialog(path, currentName, isDirectory) {
    withAdminAuth(async () => {
        const modal = document.createElement('div');
        modal.className = 'modal';
        modal.innerHTML = `
            <div class="modal-content">
                <h3><i data-lucide="pencil"></i> Rename ${isDirectory ? 'Folder' : 'File'}</h3>
                <input type="text" id="newName" value="${escapeHtml(currentName)}" placeholder="New name" autocomplete="off">
                <div class="modal-buttons">
                    <button onclick="this.closest('.modal').remove()" style="background: var(--bg-main); color: var(--text-main); border: 1px solid var(--border);">Cancel</button>
                    <button id="confirmRenameBtn" style="background: var(--gradient-primary); color: white;">Rename</button>
                </div>
            </div>
        `;
        document.body.appendChild(modal);
        lucide.createIcons({ nodes: [modal] });
        const input = modal.querySelector('#newName');
        input.focus();
        modal.querySelector('#confirmRenameBtn').onclick = async () => {
            const newName = input.value.trim();
            if (newName && newName !== currentName) {
                const endpoint = isDirectory ? '/api/folders/rename' : '/api/files/rename';
                const response = await fetch(`${currentBaseUrl}${endpoint}`, {
                    method: 'PUT',
                    headers: { ...getAuthHeader(), 'Content-Type': 'application/json' },
                    body: JSON.stringify({ path, newName })
                });
                if (response.ok) { showToast('Renamed', 'success'); loadContents(); loadFolderTree(); }
                else { const err = await response.text(); showToast(`Rename failed: ${err}`, 'error'); }
            }
            modal.remove();
        };
        input.addEventListener('keypress', e => { if (e.key === 'Enter') modal.querySelector('#confirmRenameBtn').click(); });
    }, 'rename');
}

function showMoveDialog(path, isDirectory) {
    withAdminAuth(async () => {
        const modal = document.createElement('div');
        modal.className = 'modal';
        modal.innerHTML = `
            <div class="modal-content">
                <h3><i data-lucide="move"></i> Move to Folder</h3>
                <input type="text" id="destFolder" placeholder="Destination folder path" autocomplete="off">
                <p style="font-size:0.75rem;color:var(--text-muted);">Leave empty for root</p>
                <div class="modal-buttons">
                    <button onclick="this.closest('.modal').remove()" style="background: var(--bg-main);">Cancel</button>
                    <button id="confirmMoveBtn" style="background: var(--gradient-primary); color: white;">Move</button>
                </div>
            </div>
        `;
        document.body.appendChild(modal);
        lucide.createIcons({ nodes: [modal] });
        const input = modal.querySelector('#destFolder');
        input.focus();
        modal.querySelector('#confirmMoveBtn').onclick = async () => {
            const destFolder = input.value.trim();
            const fileName = path.split('/').pop();
            const destPath = destFolder ? `${destFolder}/${fileName}` : fileName;
            const endpoint = isDirectory ? '/api/folders/move' : '/api/files/move';
            const response = await fetch(`${currentBaseUrl}${endpoint}`, {
                method: 'PUT',
                headers: { ...getAuthHeader(), 'Content-Type': 'application/json' },
                body: JSON.stringify({ sourcePath: path, destinationPath: destPath })
            });
            if (response.ok) { showToast(`Moved to ${destFolder || 'Root'}`, 'success'); loadContents(); loadFolderTree(); }
            else { const err = await response.text(); showToast(`Move failed: ${err}`, 'error'); }
            modal.remove();
        };
    }, 'move');
}

function showCopyDialog(path, isDirectory) {
    if (isDirectory) { showToast('Folder copy not yet supported', 'warning'); return; }
    withAdminAuth(async () => {
        const modal = document.createElement('div');
        modal.className = 'modal';
        modal.innerHTML = `
            <div class="modal-content">
                <h3><i data-lucide="copy"></i> Copy to Folder</h3>
                <input type="text" id="destFolder" placeholder="Destination folder path" autocomplete="off">
                <p style="font-size:0.75rem;color:var(--text-muted);">Leave empty for root</p>
                <div class="modal-buttons">
                    <button onclick="this.closest('.modal').remove()" style="background: var(--bg-main);">Cancel</button>
                    <button id="confirmCopyBtn" style="background: var(--gradient-primary); color: white;">Copy</button>
                </div>
            </div>
        `;
        document.body.appendChild(modal);
        lucide.createIcons({ nodes: [modal] });
        const input = modal.querySelector('#destFolder');
        input.focus();
        modal.querySelector('#confirmCopyBtn').onclick = async () => {
            const destFolder = input.value.trim();
            const fileName = path.split('/').pop();
            const destPath = destFolder ? `${destFolder}/${fileName}` : `${fileName}_copy`;
            const response = await fetch(`${currentBaseUrl}/api/files/copy`, {
                method: 'PUT',
                headers: { ...getAuthHeader(), 'Content-Type': 'application/json' },
                body: JSON.stringify({ sourcePath: path, destinationPath: destPath })
            });
            if (response.ok) { showToast(`Copied to ${destFolder || 'Root'}`, 'success'); loadContents(); loadFolderTree(); }
            else { const err = await response.text(); showToast(`Copy failed: ${err}`, 'error'); }
            modal.remove();
        };
    }, 'copy');
}

async function showFileDetails(path) {
    withAdminAuth(async () => {
        const encoded = encodeFilePath(normalizePath(path));
        const response = await fetch(`${currentBaseUrl}/api/files/${encoded}/metadata`, { headers: getAuthHeader() });
        if (response.ok) {
            const data = await response.json();
            const modal = document.createElement('div');
            modal.className = 'modal';
            modal.innerHTML = `
                <div class="modal-content">
                    <h3><i data-lucide="info"></i> File Details</h3>
                    <div><strong>Name:</strong> ${escapeHtml(data.filename)}</div>
                    <div><strong>Path:</strong> ${escapeHtml(data.path)}</div>
                    <div><strong>Size:</strong> ${formatFileSize(data.size)}</div>
                    <div><strong>Type:</strong> ${escapeHtml(data.contentType)}</div>
                    <div><strong>Modified:</strong> ${formatDate(data.lastModified)}</div>
                    <div class="modal-buttons"><button onclick="this.closest('.modal').remove()" style="background: var(--bg-main);">Close</button></div>
                </div>
            `;
            document.body.appendChild(modal);
            lucide.createIcons({ nodes: [modal] });
        } else showToast('Failed to load details', 'error');
    }, 'view details');
}

async function showFolderDetails(path, name) {
    withAdminAuth(async () => {
        const response = await fetch(`${currentBaseUrl}/api/folders/stats?path=${encodeURIComponent(path)}`);
        if (response.ok) {
            const data = await response.json();
            const modal = document.createElement('div');
            modal.className = 'modal';
            modal.innerHTML = `
                <div class="modal-content">
                    <h3><i data-lucide="folder"></i> ${escapeHtml(name)}</h3>
                    <div><strong>Path:</strong> ${escapeHtml(data.path)}</div>
                    <div><strong>Size:</strong> ${data.totalSizeFormatted || formatFileSize(data.totalSize)}</div>
                    <div><strong>Files:</strong> ${data.fileCount}</div>
                    <div><strong>Folders:</strong> ${data.folderCount}</div>
                    <div class="modal-buttons"><button onclick="this.closest('.modal').remove()" style="background: var(--bg-main);">Close</button></div>
                </div>
            `;
            document.body.appendChild(modal);
            lucide.createIcons({ nodes: [modal] });
        } else showToast('Failed to load folder details', 'error');
    }, 'view folder details');
}

async function batchDelete() {
    if (selectedItems.size === 0) return;
    const password = await promptForPassword(`delete ${selectedItems.size} items`);
    if (!password) return;
    if (!confirm(`Delete ${selectedItems.size} items?`)) return;
    let success = 0;
    for (const path of selectedItems) {
        try {
            const encoded = encodeFilePath(path);
            const res = await fetch(`${currentBaseUrl}/api/files/${encoded}`, { method: 'DELETE', headers: { 'X-Delete-Password': password } });
            if (res.ok) success++;
        } catch (e) { }
    }
    showToast(`Deleted ${success} items`, 'success');
    selectedItems.clear();
    toggleBatchMode();
    loadContents();
}

async function batchMove() {
    if (selectedItems.size === 0) return;
    const modal = document.createElement('div');
    modal.className = 'modal';
    modal.innerHTML = `
        <div class="modal-content">
            <h3><i data-lucide="move"></i> Move ${selectedItems.size} items</h3>
            <input type="text" id="destFolder" placeholder="Destination folder path" autocomplete="off">
            <p style="font-size:0.75rem;color:var(--text-muted);margin-top:-0.5rem;margin-bottom:1rem;">Leave empty to move to root</p>
            <div class="modal-buttons">
                <button onclick="this.closest('.modal').remove()" style="background: var(--bg-main); color: var(--text-main); border: 1px solid var(--border);">Cancel</button>
                <button id="confirmBatchMoveBtn" style="background: var(--gradient-primary); color: white;">Move</button>
            </div>
        </div>
    `;
    document.body.appendChild(modal);
    lucide.createIcons({ nodes: [modal] });

    const confirmBtn = modal.querySelector('#confirmBatchMoveBtn');
    confirmBtn.onclick = async () => {
        const destFolder = modal.querySelector('#destFolder').value.trim();
        const password = await promptForPassword(`move ${selectedItems.size} items`);
        if (!password) { modal.remove(); return; }

        let success = 0, failed = 0;
        for (const path of selectedItems) {
            const fileName = path.split('/').pop();
            const destPath = destFolder ? `${destFolder}/${fileName}` : fileName;
            try {
                const response = await fetch(`${currentBaseUrl}/api/files/move`, {
                    method: 'PUT',
                    headers: { 'Content-Type': 'application/json', 'X-Delete-Password': password },
                    body: JSON.stringify({ sourcePath: path, destinationPath: destPath })
                });
                if (response.ok) success++; else failed++;
            } catch { failed++; }
        }
        showToast(`Moved ${success} items, ${failed} failed`, success > 0 ? 'success' : 'error');
        selectedItems.clear();
        toggleBatchMode();
        modal.remove();
        await loadContents();
        await loadFolderTree();
    };
}

async function batchCopy() {
    if (selectedItems.size === 0) return;
    const modal = document.createElement('div');
    modal.className = 'modal';
    modal.innerHTML = `
        <div class="modal-content">
            <h3><i data-lucide="copy"></i> Copy ${selectedItems.size} items</h3>
            <input type="text" id="destFolder" placeholder="Destination folder path" autocomplete="off">
            <p style="font-size:0.75rem;color:var(--text-muted);margin-top:-0.5rem;margin-bottom:1rem;">Leave empty to copy to root</p>
            <div class="modal-buttons">
                <button onclick="this.closest('.modal').remove()" style="background: var(--bg-main); color: var(--text-main); border: 1px solid var(--border);">Cancel</button>
                <button id="confirmBatchCopyBtn" style="background: var(--gradient-primary); color: white;">Copy</button>
            </div>
        </div>
    `;
    document.body.appendChild(modal);
    lucide.createIcons({ nodes: [modal] });

    const confirmBtn = modal.querySelector('#confirmBatchCopyBtn');
    confirmBtn.onclick = async () => {
        const destFolder = modal.querySelector('#destFolder').value.trim();
        const password = await promptForPassword(`copy ${selectedItems.size} items`);
        if (!password) { modal.remove(); return; }

        let success = 0, failed = 0;
        for (const path of selectedItems) {
            const fileName = path.split('/').pop();
            const destPath = destFolder ? `${destFolder}/${fileName}` : `${fileName}_copy`;
            try {
                const response = await fetch(`${currentBaseUrl}/api/files/copy`, {
                    method: 'PUT',
                    headers: { 'Content-Type': 'application/json', 'X-Delete-Password': password },
                    body: JSON.stringify({ sourcePath: path, destinationPath: destPath })
                });
                if (response.ok) success++; else failed++;
            } catch { failed++; }
        }
        showToast(`Copied ${success} items, ${failed} failed`, success > 0 ? 'success' : 'error');
        selectedItems.clear();
        toggleBatchMode();
        modal.remove();
        await loadContents();
        await loadFolderTree();
    };
}