document.addEventListener('keydown', e => {
    if (['INPUT', 'TEXTAREA', 'SELECT'].includes(document.activeElement.tagName)) return;
    const key = e.key.toLowerCase();
    const ctrl = e.ctrlKey || e.metaKey;
    const shift = e.shiftKey;
    if (ctrl && key === 'b') { e.preventDefault(); toggleSidebar(); }
    if (shift && (key === 't' || key === 'T')) { toggleTheme(); }
    if (key === 'escape') { document.querySelector('.modal')?.remove(); document.querySelector('.context-menu')?.remove(); }
    if (ctrl && key === 'u') { e.preventDefault(); document.getElementById('uploadInput')?.click(); }
    if (shift && key === 'n') { e.preventDefault(); showCreateFolderModal(); }
    if (ctrl && key === 'f') { e.preventDefault(); document.getElementById('searchInput')?.focus(); }
    if (ctrl && key === 'g') { e.preventDefault(); toggleView(); }
    if (ctrl && shift && key === 'd') { e.preventDefault(); toggleDistractionFreeFileManager(); }
    // Media player shortcuts are handled in media-player.js
});