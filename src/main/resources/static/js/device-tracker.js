async function loadDeviceCount() {
    if (!currentBaseUrl) return;
    try {
        const res = await fetch(`${currentBaseUrl}/api/devices/active`);
        if (res.ok) {
            const devices = await res.json();
            // Filter unique IPs
            const uniqueIps = new Set();
            devices.forEach(d => {
                if (d.deviceInfo?.ipAddress) uniqueIps.add(d.deviceInfo.ipAddress);
            });
            const countEl = document.getElementById('deviceCount');
            if (countEl) {
                countEl.innerHTML = `<i data-lucide="smartphone"></i> ${uniqueIps.size}`;
                lucide.createIcons();
            }
        }
    } catch (e) { 
        console.error('Device count error:', e); 
    }
}

async function loadFullDeviceInfo() {
    if (!currentBaseUrl) return;
    try {
        const res = await fetch(`${currentBaseUrl}/api/devices/active`);
        if (res.ok) {
            const devices = await res.json();
            return devices;
        }
    } catch (e) {
        console.error('Device info error:', e);
    }
    return [];
}

function formatDuration(startTime) {
    if (!startTime) return 'Just now';
    const diff = Date.now() - startTime;
    const mins = Math.floor(diff / 60000);
    const hours = Math.floor(mins / 60);
    const days = Math.floor(hours / 24);
    if (days > 0) return `${days}d ${hours % 24}h`;
    if (hours > 0) return `${hours}h ${mins % 60}m`;
    if (mins > 0) return `${mins}m`;
    return 'Just now';
}

function getDeviceTypeIcon(deviceType) {
    const icons = {
        'DESKTOP': 'monitor',
        'MOBILE': 'smartphone',
        'TABLET': 'tablet',
        'TV': 'tv'
    };
    return icons[deviceType] || 'monitor';
}

window.loadFullDeviceInfo = loadFullDeviceInfo;
window.formatDuration = formatDuration;
window.getDeviceTypeIcon = getDeviceTypeIcon;