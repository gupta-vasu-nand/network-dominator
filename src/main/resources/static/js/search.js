let searchTimeout = null;

function handleSearch() {
    clearTimeout(searchTimeout);
    const query = document.getElementById('searchInput').value;
    searchTimeout = setTimeout(() => {
        if (query.length > 0) performGlobalSearch(query);
        else { currentSearch = ''; displayFiles(allItems); document.getElementById('searchSuggestions').style.display = 'none'; }
    }, 300);
}

async function performGlobalSearch(query) {
    if (!currentBaseUrl) return;
    try {
        const response = await fetch(`${currentBaseUrl}/api/search?query=${encodeURIComponent(query)}&folder=${encodeURIComponent(currentPath)}`);
        let results = [];
        if (response.ok) {
            const data = await response.json();
            results = data.results || [];
        }
        const localMatches = allItems.filter(item => (item.name || item.filename).toLowerCase().includes(query.toLowerCase()));
        const unique = [...new Map([...results, ...localMatches].map(item => [item.path || item.filename, item])).values()];
        unique.sort((a, b) => (a.name || a.filename).localeCompare(b.name || b.filename));
        currentSearch = query;
        displayFiles(unique);
        showSuggestions(unique.slice(0, 5));
    } catch (e) { console.error('Search error:', e); }
}

function showSuggestions(results) {
    const box = document.getElementById('searchSuggestions');
    if (results.length) {
        box.innerHTML = results.map(item => `
            <div class="search-suggestion-item" onclick="selectSuggestion('${escapeHtml(item.name || item.filename)}')">
                ${getFileIcon(item)} <span>${escapeHtml(item.name || item.filename)}</span>
            </div>
        `).join('');
        box.style.display = 'block';
        lucide.createIcons({ nodes: [box] });
    } else {
        box.style.display = 'none';
    }
}

function selectSuggestion(name) {
    document.getElementById('searchInput').value = name;
    currentSearch = name.toLowerCase();
    document.getElementById('searchSuggestions').style.display = 'none';
    performGlobalSearch(name);
}

document.addEventListener('click', e => {
    if (!e.target.closest('.search-container')) {
        document.getElementById('searchSuggestions').style.display = 'none';
    }
});