let filePath = "", baseUrl = "", fileName = "", fileTypeStr = "", currentFolder = "", fileSize = 0;
let mediaElement = null;
let isPlaying = false, isMuted = false, volume = 1.0, audioBoost = 1.0;
let playlist = [], currentIndex = -1, isShuffle = false;
let isAmbientMode = true, ambientRafId = null;
let audioContext = null, gainNode = null, analyserNode = null, visualizerRafId = null;
let osdTimer = null;
let isDistractionFree = false;
let heartbeatInterval = null;

// Floating Bar States
let isFloatingBarEnabled = true;
let isFloatingVertical = false;
let floatingTimer = null;

const audioPalettes = [
    [{ r: 239, g: 68, b: 68 }, { r: 249, g: 115, b: 22 }, { r: 239, g: 68, b: 68 }],
    [{ r: 14, g: 165, b: 233 }, { r: 59, g: 130, b: 246 }, { r: 14, g: 165, b: 233 }],
    [{ r: 16, g: 185, b: 129 }, { r: 34, g: 197, b: 94 }, { r: 16, g: 185, b: 129 }],
    [{ r: 245, g: 158, b: 11 }, { r: 234, g: 179, b: 8 }, { r: 245, g: 158, b: 11 }],
    [{ r: 139, g: 92, b: 246 }, { r: 99, g: 102, b: 241 }, { r: 139, g: 92, b: 246 }],
    [{ r: 6, g: 182, b: 212 }, { r: 59, g: 130, b: 246 }, { r: 6, g: 182, b: 212 }],
    [{ r: 236, g: 72, b: 153 }, { r: 217, g: 70, b: 239 }, { r: 236, g: 72, b: 153 }],
    [{ r: 20, g: 184, b: 166 }, { r: 16, g: 185, b: 129 }, { r: 20, g: 184, b: 166 }],
    [{ r: 244, g: 63, b: 94 }, { r: 225, g: 29, b: 72 }, { r: 244, g: 63, b: 94 }],
    [{ r: 168, g: 85, b: 247 }, { r: 236, g: 72, b: 153 }, { r: 168, g: 85, b: 247 }]
];
let currentPaletteIdx = 0, nextPaletteIdx = 1, transitionProgress = 0;
const transitionSpeed = 0.005;

function interpolateColorRaw(color1, color2, factor) {
    return {
        r: Math.round(color1.r + factor * (color2.r - color1.r)),
        g: Math.round(color1.g + factor * (color2.g - color1.g)),
        b: Math.round(color1.b + factor * (color2.b - color1.b)),
    };
}

function showOSD(icon, text) {
    const el = document.getElementById("osd");
    if (!el) return;
    el.innerHTML = `<i data-lucide="${icon}" style="width:28px;height:28px;flex-shrink:0;"></i><span>${text}</span>`;
    lucide.createIcons({ nodes: [el] });
    el.classList.add("show");
    clearTimeout(osdTimer);
    osdTimer = setTimeout(() => el.classList.remove("show"), 1500);
}

function parseURLParams() {
    const p = new URLSearchParams(window.location.search);
    const rawFilePath = p.get("path") || p.get("file") || "";
    filePath = normalizePath(rawFilePath);
    baseUrl = p.get("baseUrl") || "";
    fileTypeStr = p.get("type") || "";
    fileName = p.get("name") || filePath?.split("/").pop() || "Unknown";
    fileSize = parseInt(p.get("size")) || 0;
    currentFolder = normalizePath(p.get("currentFolder") || "");
}

function initTheme() {
    if (localStorage.getItem("theme") === "light") {
        document.body.classList.add("light-theme");
        const themeBtn = document.getElementById("themeToggleBtn");
        if (themeBtn) themeBtn.innerHTML = '<i data-lucide="moon"></i>';
    }
}

function toggleTheme() {
    const isLight = document.body.classList.toggle("light-theme");
    localStorage.setItem("theme", isLight ? "light" : "dark");
    const btn = document.getElementById("themeToggleBtn");
    if (btn) {
        btn.innerHTML = `<i data-lucide="${isLight ? "moon" : "sun"}"></i>`;
        lucide.createIcons({ nodes: [btn] });
    }
}

function getFileType(filename, contentType) {
    const normalized = normalizePath(filename);
    const ext = (normalized.split("/").pop() || "").split(".").pop().toLowerCase() || "";
    if ((contentType && contentType.startsWith("video/")) || ["mp4", "mkv", "avi", "mov", "webm", "m4v"].includes(ext)) return "video";
    if ((contentType && contentType.startsWith("audio/")) || ["mp3", "wav", "flac", "aac", "ogg", "m4a", "opus"].includes(ext)) return "audio";
    if ((contentType && contentType.startsWith("image/")) || ["jpg", "jpeg", "png", "gif", "webp", "bmp", "svg"].includes(ext)) return "image";
    if (contentType === "application/pdf" || ext === "pdf") return "pdf";
    if (["js", "html", "css", "json", "xml", "py", "java", "kt", "cpp", "c", "php", "rb", "go", "ts", "txt", "md"].includes(ext)) return "code";
    return "other";
}

async function initPlayer() {
    parseURLParams();
    initTheme();
    if (!filePath || !baseUrl) {
        showError("No file or Base URL specified.");
        return;
    }
    await fetchPlaylist();
    renderMediaUI();
    setupMiniSliders();
    setupFloatingControls();
}

async function fetchPlaylist() {
    try {
        const folderContentsRes = await fetch(`${baseUrl}/api/folders/contents?path=${encodeURIComponent(currentFolder)}`);
        let allItems = [];
        if (folderContentsRes.ok) {
            const folderData = await folderContentsRes.json();
            const folders = folderData.folders.map((f) => ({ ...f, isDirectory: true, type: "folder" }));
            allItems = [...folders, ...folderData.files];
        } else {
            const res = await fetch(`${baseUrl}/api/media`);
            if (!res.ok) return;
            let files = await res.json();
            if (currentFolder) files = files.filter((f) => normalizePath(f.path || f.filename).startsWith(currentFolder));
            allItems = files;
        }
        allItems.sort((a, b) => {
            if (a.isDirectory && !b.isDirectory) return -1;
            if (!a.isDirectory && b.isDirectory) return 1;
            return (a.name || a.filename).localeCompare(b.name || b.filename);
        });
        playlist = allItems.map((item) => ({
            ...item, path: item.path || item.filename, name: item.name || item.filename,
            isDirectory: item.isDirectory || false,
            contentType: item.contentType || (item.isDirectory ? "application/x-directory" : "application/octet-stream"),
        }));
        currentIndex = playlist.findIndex((item) => normalizePath(item.path) === filePath);
        if (currentIndex === -1 && playlist.length > 0) currentIndex = playlist.findIndex((item) => item.name.split("/").pop() === filePath.split("/").pop());
        if (currentIndex === -1 && playlist.length > 0) currentIndex = 0;
        updatePlaylistInfo();
    } catch (e) {
        console.error("Playlist error:", e);
        playlist = [];
        currentIndex = -1;
    }
}

function updatePlaylistInfo() {
    const info = document.getElementById("playlistInfo");
    if (info) {
        const safeFolderName = currentFolder ? escapeHtml(currentFolder.split("/").pop()) : "All Files";
        if (playlist.length > 0) {
            info.innerHTML = `<div class="playlist-header-row">${currentIndex >= 0 ? currentIndex + 1 : 0} of ${playlist.length}${isShuffle ? ' <i data-lucide="shuffle" style="width:14px;height:14px;vertical-align:middle;margin-left:4px;"></i>' : ' <i data-lucide="play" style="width:14px;height:14px;vertical-align:middle;margin-left:4px;"></i>'}</div><div class="playlist-stats"><i data-lucide="folder" style="width:14px;height:14px;vertical-align:middle;margin-right:6px;"></i>${safeFolderName}</div>`;
        } else {
            info.innerHTML = '<div class="playlist-header-row">No items</div><div class="playlist-stats">No files in this folder</div>';
        }
        lucide.createIcons({ nodes: [info] });
    }
}

async function renderMediaUI() {
    const encodedPath = encodeURIComponent(filePath);
    const sessionId = window.persistentSessionId || "";
    const streamUrl = `${baseUrl}/api/stream?path=${encodedPath}&_sid=${encodeURIComponent(sessionId)}`;

    const container = document.getElementById("playerContainer");
    const wrapper = document.getElementById("playerWrapper");
    const controls = document.getElementById("playerControls");
    const audioGrp = document.getElementById("audioToolsGroup");
    const seekSec = document.getElementById("seekSection");

    stopAmbientLoop();
    stopVisualizerLoop();
    stopHeartbeat();
    container.classList.remove("ambient-active");
    document.getElementById("playPauseBtn").innerHTML = '<i data-lucide="play"></i>';
    const floatingPlayIcon = document.getElementById("floatingPlayIcon");
    if (floatingPlayIcon) floatingPlayIcon.setAttribute("data-lucide", "play");

    const type = getFileType(filePath, fileTypeStr);
    container.setAttribute("data-type", type);

    const isMediaFile = type === "video" || type === "audio";
    controls.style.display = isMediaFile ? "flex" : "none";

    if (isMediaFile) {
        audioGrp.style.display = "flex";
        seekSec.style.display = "flex";
        document.getElementById("speedSelect").value = "1";
        audioBoost = 1.0;
        updateBoostUI();
        resetTimers();
        updateVolumeUI();
    } else {
        audioGrp.style.display = "none";
        seekSec.style.display = "none";
    }

    document.getElementById("ambientBtn").style.display = isMediaFile ? "flex" : "none";
    document.getElementById("pipBtn").style.display = type === "video" ? "flex" : "none";

    if (type === "video") {
        wrapper.innerHTML = `<video id="mediaElement" autoplay playsinline webkit-playsinline controls crossorigin="anonymous"><source src="${streamUrl}"></video>`;
        mediaElement = document.getElementById("mediaElement");
        mediaElement.volume = isMuted ? 0 : volume;
        setupVideoEvents();
    } else if (type === "audio") {
        wrapper.innerHTML = `<div class="audio-view"><div class="audio-icon-wrapper" id="audioIconIndicator"><i data-lucide="music-4" style="width: 48px; height: 48px;"></i></div><canvas id="visualizerCanvas"></canvas></div><audio id="mediaElement" autoplay crossorigin="anonymous"><source src="${streamUrl}" type="${escapeHtml(fileTypeStr)}"></audio>`;
        mediaElement = document.getElementById("mediaElement");
        mediaElement.volume = isMuted ? 0 : volume;
        setupAudioEvents();
    } else if (type === "image") {
        wrapper.innerHTML = `<img src="${streamUrl}" class="image-viewer" alt="">`;
        mediaElement = null;
    } else if (type === "pdf") {
        const isMobile = window.innerWidth <= 768;
        if (isMobile) {
            wrapper.innerHTML = `<div style="padding:50px 20px;text-align:center;width:100%;"><i data-lucide="file-text" style="width:72px;height:72px;display:block;margin:0 auto 20px;color:var(--primary);"></i><h3 style="margin-bottom:12px;font-size:1.4rem;">PDF Document</h3><p style="color:var(--text-muted);font-size:1rem;margin-bottom:30px;line-height:1.5;">Inline viewing is limited on mobile browsers.<br/>Download to view full content.</p><a href="${streamUrl}" target="_blank" class="download-link"><i data-lucide="external-link"></i> Read PDF</a></div>`;
        } else {
            wrapper.innerHTML = `<iframe src="${streamUrl}" class="doc-viewer" title="Document"></iframe>`;
        }
        mediaElement = null;
    } else if (type === "code") {
        try {
            wrapper.innerHTML = `<div style="padding: 50px;"><i data-lucide="loader-2" class="spinner"></i> Loading Code...</div>`;
            const r = await fetch(streamUrl);
            wrapper.innerHTML = `<pre class="code-viewer"><code>${escapeHtml(await r.text())}</code></pre>`;
        } catch {
            showError("Failed to load file content.");
        }
        mediaElement = null;
    } else {
        showDownloadOnly(streamUrl);
        mediaElement = null;
    }

    displayMediaInfo(fileName, fileSize, type, streamUrl);
    updatePlaylistInfo();
    lucide.createIcons();

    // Send initial idle heartbeat for non-media files
    if (!isMediaFile) {
        sendHeartbeat('idle', null, 0, 0, 0);
    }
}

function displayMediaInfo(name, size, type, url) {
    const icons = { video: "video", audio: "music", image: "image", pdf: "file-text", code: "file-code-2" };
    const mediaInfoEl = document.getElementById("mediaInfo");
    if (mediaInfoEl) {
        mediaInfoEl.innerHTML = `
            <div class="stats-dashboard">
                <div class="stat-card">
                    <div class="stat-label"><i data-lucide="${icons[type] || "file"}"></i> Filename</div>
                    <div class="stat-value">${escapeHtml(name)}</div>
                </div>
                <div class="stat-card">
                    <div class="stat-label"><i data-lucide="hard-drive"></i> Size</div>
                    <div class="stat-value">${formatFileSize(parseInt(size))}</div>
                </div>
            </div>
            <div style="text-align:center;">
                <a href="${url}" class="download-link" download><i data-lucide="download"></i> Download Original File</a>
            </div>
        `;
        lucide.createIcons();
    }
}

function showDownloadOnly(url) {
    document.getElementById("playerWrapper").innerHTML = `
        <div style="padding:60px 20px;text-align:center;color:var(--text-muted);">
            <i data-lucide="file-x" style="width:64px;height:64px;display:block;margin:0 auto 20px;"></i>
            <p style="font-size:1.1rem;font-weight:600;margin-bottom:12px;">Preview Unavailable</p>
            <a href="${url}" class="download-link" download><i data-lucide="download"></i> Download File</a>
        </div>`;
    lucide.createIcons();
}

function showError(msg) {
    document.getElementById("playerWrapper").innerHTML = `<div style="padding:60px 20px;text-align:center;"><i data-lucide="alert-circle" style="width:64px;height:64px;display:block;margin:0 auto 20px;color:#ef4444;"></i><p style="font-weight:600; font-size: 1.1rem;">${msg}</p></div>`;
    lucide.createIcons();
}

function setupVideoEvents() {
    if (!mediaElement) return;
    mediaElement.addEventListener("timeupdate", updateProgress);
    mediaElement.addEventListener("play", onPlay);
    mediaElement.addEventListener("pause", onPause);
    mediaElement.addEventListener("ended", playNext);
    mediaElement.addEventListener("loadeddata", () => {
        const c = document.getElementById("ambientCanvas");
        if (c) {
            c.width = 64;
            c.height = 36;
        }
        updateProgress();
    });
}

function setupAudioEvents() {
    if (!mediaElement) return;
    mediaElement.addEventListener("timeupdate", updateProgress);
    mediaElement.addEventListener("play", onPlay);
    mediaElement.addEventListener("pause", onPause);
    mediaElement.addEventListener("ended", playNext);
}

function onPlay() {
    isPlaying = true;
    if (audioContext?.state === "suspended") audioContext.resume();
    initAudioProcessor();
    if (mediaElement.tagName === "VIDEO" && isAmbientMode) startAmbientLoop();
    else if (mediaElement.tagName === "AUDIO") {
        startVisualizerLoop();
        const iconInd = document.getElementById("audioIconIndicator");
        if (iconInd) iconInd.classList.add("playing");
        if (isAmbientMode) document.getElementById("playerContainer").classList.add("ambient-active");
    }
    document.getElementById("playPauseBtn").innerHTML = '<i data-lucide="pause"></i>';
    const floatingPlayIcon = document.getElementById("floatingPlayIcon");
    if (floatingPlayIcon) floatingPlayIcon.setAttribute("data-lucide", "pause");
    lucide.createIcons();
    startHeartbeat();
}

function onPause() {
    isPlaying = false;
    stopAmbientLoop();
    stopVisualizerLoop();
    const iconInd = document.getElementById("audioIconIndicator");
    if (iconInd) iconInd.classList.remove("playing");
    document.getElementById("playPauseBtn").innerHTML = '<i data-lucide="play"></i>';
    const floatingPlayIcon = document.getElementById("floatingPlayIcon");
    if (floatingPlayIcon) floatingPlayIcon.setAttribute("data-lucide", "play");
    lucide.createIcons();

    // Send idle status when paused
    sendHeartbeat('idle', null, 0, 0, 0);
    stopHeartbeat();
}

function initAudioProcessor() {
    if (!mediaElement) return;
    try {
        if (!audioContext) audioContext = new (window.AudioContext || window.webkitAudioContext)();
        if (!analyserNode) {
            analyserNode = audioContext.createAnalyser();
            analyserNode.fftSize = 256;
        }
        if (!gainNode) {
            gainNode = audioContext.createGain();
            gainNode.connect(audioContext.destination);
        }
        if (!mediaElement.dataset.processed) {
            const source = audioContext.createMediaElementSource(mediaElement);
            source.connect(analyserNode);
            analyserNode.connect(gainNode);
            mediaElement.dataset.processed = "true";
        }
    } catch (e) {
        console.error("AudioCtx Error:", e);
    }
}

function startVisualizerLoop() {
    if (!analyserNode || !mediaElement || mediaElement.paused || mediaElement.tagName !== "AUDIO") return;
    const canvas = document.getElementById("visualizerCanvas");
    if (!canvas) return;
    const rect = canvas.parentElement.getBoundingClientRect();
    canvas.width = rect.width;
    canvas.height = rect.height;
    const ctx = canvas.getContext("2d");
    const bufferLength = analyserNode.frequencyBinCount;
    const dataArray = new Uint8Array(bufferLength);
    const root = document.documentElement;

    function draw() {
        if (!isPlaying || !analyserNode) return;
        visualizerRafId = requestAnimationFrame(draw);
        analyserNode.getByteFrequencyData(dataArray);
        ctx.clearRect(0, 0, canvas.width, canvas.height);
        transitionProgress += transitionSpeed;
        if (transitionProgress >= 1) {
            transitionProgress = 0;
            currentPaletteIdx = nextPaletteIdx;
            nextPaletteIdx = (nextPaletteIdx + 1) % audioPalettes.length;
        }
        const currPal = audioPalettes[currentPaletteIdx];
        const nextPal = audioPalettes[nextPaletteIdx];
        const activeColor1 = interpolateColorRaw(currPal[0], nextPal[0], transitionProgress);
        const activeColor2 = interpolateColorRaw(currPal[1], nextPal[1], transitionProgress);
        const activeColor3 = interpolateColorRaw(currPal[2], nextPal[2], transitionProgress);
        if (isAmbientMode) {
            let sum = 0;
            for (let i = 0; i < bufferLength; i++) sum += dataArray[i];
            const avg = sum / bufferLength;
            const intensity = Math.max(0.15, (avg / 255) * 0.9);
            root.style.setProperty("--ambient-tl", `rgba(${activeColor1.r},${activeColor1.g},${activeColor1.b},${intensity})`);
            root.style.setProperty("--ambient-tr", `rgba(${activeColor2.r},${activeColor2.g},${activeColor2.b},${intensity})`);
            root.style.setProperty("--ambient-bl", `rgba(${activeColor3.r},${activeColor3.g},${activeColor3.b},${intensity})`);
            root.style.setProperty("--ambient-br", `rgba(${activeColor1.r},${activeColor1.g},${activeColor1.b},${intensity})`);
        }
        const barWidth = (canvas.width / bufferLength) * 2.5;
        let x = 0;
        const centerY = canvas.height / 2;
        for (let i = 0; i < bufferLength; i++) {
            const barHeight = (dataArray[i] / 255) * (canvas.height * 0.7);
            const gradient = ctx.createLinearGradient(0, centerY - barHeight / 2, 0, centerY + barHeight / 2);
            gradient.addColorStop(0, `rgb(${activeColor1.r},${activeColor1.g},${activeColor1.b})`);
            gradient.addColorStop(0.5, `rgb(${activeColor2.r},${activeColor2.g},${activeColor2.b})`);
            gradient.addColorStop(1, `rgb(${activeColor3.r},${activeColor3.g},${activeColor3.b})`);
            ctx.fillStyle = gradient;
            ctx.fillRect(x, centerY - barHeight / 2, barWidth, barHeight);
            x += barWidth + 2;
        }
    }
    draw();
}

function stopVisualizerLoop() {
    if (visualizerRafId) {
        cancelAnimationFrame(visualizerRafId);
        visualizerRafId = null;
    }
}

function fmtTime(secs) {
    if (!isFinite(secs) || isNaN(secs)) return "0:00";
    secs = Math.max(0, Math.floor(secs));
    const h = Math.floor(secs / 3600), m = Math.floor((secs % 3600) / 60), s = secs % 60;
    if (h > 0) return `${h}:${String(m).padStart(2, "0")}:${String(s).padStart(2, "0")}`;
    return `${m}:${String(s).padStart(2, "0")}`;
}

function resetTimers() {
    document.getElementById("timeElapsed").textContent = "0:00";
    document.getElementById("timeCountdown").textContent = "-0:00";
    document.getElementById("seekFill").style.width = "0%";
    document.getElementById("seekThumb").style.left = "0%";

    const floatFill = document.getElementById("floatingSeekFill");
    if (floatFill) floatFill.style.width = "0%";
}

function updateProgress() {
    if (!mediaElement?.duration) return;
    const cur = mediaElement.currentTime, dur = mediaElement.duration, pct = (cur / dur) * 100, left = dur - cur;

    document.getElementById("seekFill").style.width = `${pct}%`;
    document.getElementById("seekThumb").style.left = `${pct}%`;

    const floatSeek = document.getElementById("floatingSeekFill");
    if (floatSeek) floatSeek.style.width = `${pct}%`;

    document.getElementById("timeElapsed").textContent = fmtTime(cur);
    const cdEl = document.getElementById("timeCountdown");
    if (cdEl) {
        cdEl.textContent = `-${fmtTime(left)}`;
        cdEl.classList.toggle("urgent", left < 30 && dur > 0);
    }
}

const seekWrap = document.getElementById("seekTrackWrap"), seekPreview = document.getElementById("seekPreview");
let seekDragging = false;

function clientXFromEvent(e) {
    return e.touches ? e.touches[0].clientX : e.clientX;
}

function posToFraction(e, elem) {
    const rect = elem.getBoundingClientRect();
    const isVerticalSlider = rect.height > rect.width;
    if (isVerticalSlider) {
        const clientY = e.touches ? e.touches[0].clientY : e.clientY;
        return Math.max(0, Math.min(1, (rect.bottom - clientY) / rect.height));
    } else {
        const clientX = e.touches ? e.touches[0].clientX : e.clientX;
        return Math.max(0, Math.min(1, (clientX - rect.left) / rect.width));
    }
}

function doSeek(e) {
    if (!mediaElement?.duration) return;
    mediaElement.currentTime = posToFraction(e, seekWrap) * mediaElement.duration;
    updateProgress();
}

function updatePreview(e) {
    if (!mediaElement?.duration || !seekPreview) return;
    const frac = posToFraction(e, seekWrap);
    seekPreview.textContent = fmtTime(frac * mediaElement.duration);
    seekPreview.style.left = `${frac * 100}%`;
    const ww = seekWrap.getBoundingClientRect().width, px = frac * ww;
    if (px < 40) seekPreview.style.transform = "translateX(0)";
    else if (px > ww - 40) seekPreview.style.transform = "translateX(-100%)";
    else seekPreview.style.transform = "translateX(-50%)";
}

if (seekWrap) {
    seekWrap.addEventListener("click", doSeek);
    seekWrap.addEventListener("mousemove", updatePreview);
    seekWrap.addEventListener("mousedown", (e) => {
        seekDragging = true;
        seekWrap.classList.add("dragging");
        doSeek(e);
    });
    document.addEventListener("mousemove", (e) => {
        if (seekDragging) doSeek(e);
    });
    document.addEventListener("mouseup", () => {
        seekDragging = false;
        seekWrap.classList.remove("dragging");
    });
    seekWrap.addEventListener("touchstart", (e) => {
        seekDragging = true;
        seekWrap.classList.add("dragging");
        doSeek(e);
    }, { passive: true });
    seekWrap.addEventListener("touchmove", (e) => {
        if (seekDragging) doSeek(e);
    }, { passive: true });
    seekWrap.addEventListener("touchend", () => {
        seekDragging = false;
        seekWrap.classList.remove("dragging");
    });
}

function skipTime(seconds) {
    if (mediaElement && mediaElement.duration) {
        mediaElement.currentTime = Math.max(0, Math.min(mediaElement.duration, mediaElement.currentTime + seconds));
        updateProgress();
        showOSD(seconds > 0 ? "fast-forward" : "rewind", seconds > 0 ? "+10s" : "-10s");
    }
}

function togglePlayPause() {
    if (!mediaElement) return;
    mediaElement.paused ? mediaElement.play() : mediaElement.pause();
}

function setPlaybackSpeed(val) {
    if (!mediaElement) return;
    mediaElement.playbackRate = parseFloat(val);
    document.getElementById("speedSelect").value = String(val);
    showOSD("gauge", `${val}x`);
}

function attachDragLogic(wrapId, onChange) {
    const wrap = document.getElementById(wrapId);
    if (!wrap) return;
    let isDragging = false;

    function update(e) {
        onChange(posToFraction(e, wrap));
    }

    wrap.addEventListener("mousedown", (e) => {
        isDragging = true;
        wrap.classList.add("dragging");
        update(e);
    });
    document.addEventListener("mousemove", (e) => {
        if (isDragging) update(e);
    });
    document.addEventListener("mouseup", () => {
        isDragging = false;
        wrap.classList.remove("dragging");
    });
    wrap.addEventListener("touchstart", (e) => {
        isDragging = true;
        wrap.classList.add("dragging");
        update(e);
    }, { passive: true });
    wrap.addEventListener("touchmove", (e) => {
        if (isDragging) update(e);
        if (isDragging && wrapId === 'floatingVolWrap') e.preventDefault();
    }, { passive: false });
    wrap.addEventListener("touchend", () => {
        isDragging = false;
        wrap.classList.remove("dragging");
    });
}

function setupMiniSliders() {
    attachDragLogic("volumeWrap", (pos) => {
        volume = pos;
        isMuted = false;
        if (mediaElement) mediaElement.volume = volume;
        updateVolumeUI();
        showOSD("volume-2", `Vol ${Math.round(volume * 100)}%`);
    });

    attachDragLogic("boostWrap", (pos) => {
        audioBoost = 1 + pos * 4;
        if (gainNode) gainNode.gain.value = audioBoost;
        updateBoostUI();
        showOSD("speaker", `Boost ${audioBoost.toFixed(1)}x`);
    });

    attachDragLogic("floatingSeekWrap", (pos) => {
        if (!mediaElement?.duration) return;
        mediaElement.currentTime = pos * mediaElement.duration;
        updateProgress();
    });

    attachDragLogic("floatingVolWrap", (pos) => {
        volume = pos;
        isMuted = false;
        if (mediaElement) mediaElement.volume = volume;
        updateVolumeUI();
        showOSD("volume-2", `Vol ${Math.round(volume * 100)}%`);
    });
}

function updateVolumeUI() {
    const fill = document.getElementById("volumeFill");
    if (fill) fill.style.width = isMuted ? "0%" : `${volume * 100}%`;

    const floatVolFill = document.getElementById("floatingVolFill");
    if (floatVolFill) {
        if (isFloatingVertical) {
            floatVolFill.style.width = isMuted ? "0%" : `${volume * 100}%`;
            floatVolFill.style.height = "100%";
        } else {
            floatVolFill.style.height = isMuted ? "0%" : `${volume * 100}%`;
            floatVolFill.style.width = "100%";
        }
    }

    const iconName = isMuted || volume === 0 ? "volume-x" : volume < 0.5 ? "volume-1" : "volume-2";
    const muteBtn = document.getElementById("muteBtn");
    if (muteBtn) {
        muteBtn.innerHTML = `<i data-lucide="${iconName}"></i>`;
        lucide.createIcons({ nodes: [muteBtn] });
    }

    const floatMuteIcon = document.getElementById("floatingVolumeIcon");
    if (floatMuteIcon) {
        floatMuteIcon.setAttribute("data-lucide", iconName);
        lucide.createIcons();
    }
}

function toggleMute() {
    isMuted = !isMuted;
    if (mediaElement) mediaElement.volume = isMuted ? 0 : volume;
    updateVolumeUI();
    showOSD(isMuted ? "volume-x" : "volume-2", isMuted ? "Muted" : `Vol ${Math.round(volume * 100)}%`);
}

function updateBoostUI() {
    const fill = document.getElementById("boostFill"), valText = document.getElementById("boostValue");
    if (fill) fill.style.width = `${((audioBoost - 1) / 4) * 100}%`;
    if (valText) valText.textContent = `${audioBoost.toFixed(1)}x`;
}

function setupFloatingControls() {
    const bar = document.getElementById("floatingControls");
    const handle = document.getElementById("floatingDragHandle");

    const show = () => {
        if (!isDistractionFree || !isFloatingBarEnabled || !bar) return;
        bar.classList.add("visible");
        clearTimeout(floatingTimer);
        floatingTimer = setTimeout(() => {
            if (!bar.classList.contains("is-dragged-active") && !bar.matches(":hover")) {
                bar.classList.remove("visible");
            }
        }, 3000);
    };

    document.addEventListener("mousemove", show);
    document.addEventListener("touchstart", show, { passive: true });

    if (bar && handle) {
        let isDragging = false;
        let startX, startY, initialLeft, initialTop;

        function onDown(e) {
            isDragging = true;
            bar.classList.add("is-dragged-active");
            bar.classList.add("is-dragged");
            bar.style.transition = 'none';

            const rect = bar.getBoundingClientRect();
            bar.style.left = rect.left + 'px';
            bar.style.top = rect.top + 'px';

            const clientX = e.touches ? e.touches[0].clientX : e.clientX;
            const clientY = e.touches ? e.touches[0].clientY : e.clientY;

            startX = clientX;
            startY = clientY;
            initialLeft = rect.left;
            initialTop = rect.top;

            document.addEventListener('mousemove', onMove);
            document.addEventListener('mouseup', onUp);
            document.addEventListener('touchmove', onMove, { passive: false });
            document.addEventListener('touchend', onUp);

            clearTimeout(floatingTimer);
        }

        function onMove(e) {
            if (!isDragging) return;
            e.preventDefault();

            const clientX = e.touches ? e.touches[0].clientX : e.clientX;
            const clientY = e.touches ? e.touches[0].clientY : e.clientY;

            const dx = clientX - startX;
            const dy = clientY - startY;

            let newLeft = initialLeft + dx;
            let newTop = initialTop + dy;

            const rect = bar.getBoundingClientRect();
            newLeft = Math.max(10, Math.min(window.innerWidth - rect.width - 10, newLeft));
            newTop = Math.max(10, Math.min(window.innerHeight - rect.height - 10, newTop));

            bar.style.left = newLeft + 'px';
            bar.style.top = newTop + 'px';
        }

        function onUp() {
            isDragging = false;
            bar.classList.remove("is-dragged-active");
            bar.style.transition = 'opacity 0.3s ease';

            document.removeEventListener('mousemove', onMove);
            document.removeEventListener('mouseup', onUp);
            document.removeEventListener('touchmove', onMove);
            document.removeEventListener('touchend', onUp);

            floatingTimer = setTimeout(() => bar.classList.remove("visible"), 3000);
        }

        handle.addEventListener('mousedown', onDown);
        handle.addEventListener('touchstart', onDown, { passive: false });
    }
}

function toggleFloatingOrientation() {
    isFloatingVertical = !isFloatingVertical;
    const bar = document.getElementById("floatingControls");
    if (bar) {
        if (isFloatingVertical) bar.classList.add("is-vertical");
        else bar.classList.remove("is-vertical");
        updateVolumeUI();
    }
}

function toggleFloatingBar() {
    isFloatingBarEnabled = !isFloatingBarEnabled;
    const btn = document.getElementById("floatingToggleBtn");
    const bar = document.getElementById("floatingControls");

    if (isFloatingBarEnabled) {
        if (btn) btn.classList.add("active");
        showOSD("panel-bottom", "Floating Bar Enabled");
        if (isDistractionFree && bar) {
            bar.classList.add("visible");
            clearTimeout(floatingTimer);
            floatingTimer = setTimeout(() => bar.classList.remove("visible"), 3000);
        }
    } else {
        if (btn) btn.classList.remove("active");
        if (bar) {
            bar.classList.remove("visible");
            clearTimeout(floatingTimer);
        }
        showOSD("eye-off", "Floating Bar Disabled");
    }
}

function toggleDistractionFree() {
    isDistractionFree = !isDistractionFree;
    const btn = document.getElementById("dfBtn");

    if (isDistractionFree) {
        document.body.classList.add("distraction-free");
        if (btn) btn.classList.add("active");
        if (!document.fullscreenElement) {
            document.documentElement.requestFullscreen().catch(err => {
                console.log(`Error attempting to enable fullscreen: ${err.message}`);
            });
        }
        if (isFloatingBarEnabled) {
            const floating = document.getElementById("floatingControls");
            if (floating) {
                floating.classList.add("visible");
                clearTimeout(floatingTimer);
                floatingTimer = setTimeout(() => floating.classList.remove("visible"), 3000);
            }
        }
        showOSD("maximize", "Distraction Free Mode");
    } else {
        document.body.classList.remove("distraction-free");
        if (btn) btn.classList.remove("active");
        if (document.fullscreenElement) {
            document.exitFullscreen();
        }
        const floating = document.getElementById("floatingControls");
        if (floating) floating.classList.remove("visible");
        showOSD("minimize", "Standard Mode");
    }
    setTimeout(() => window.dispatchEvent(new Event('resize')), 50);
}

document.addEventListener("fullscreenchange", () => {
    if (!document.fullscreenElement && isDistractionFree) {
        isDistractionFree = false;
        document.body.classList.remove("distraction-free");
        const btn = document.getElementById("dfBtn");
        if (btn) btn.classList.remove("active");
        const floating = document.getElementById("floatingControls");
        if (floating) floating.classList.remove("visible");
        setTimeout(() => window.dispatchEvent(new Event('resize')), 50);
    }
});

async function togglePiP() {
    if (!mediaElement || mediaElement.tagName !== "VIDEO") return;
    try {
        if (document.pictureInPictureElement) {
            await document.exitPictureInPicture();
            showOSD("picture-in-picture-2", "PiP Off");
        } else {
            await mediaElement.requestPictureInPicture();
            showOSD("picture-in-picture-2", "PiP On");
        }
    } catch {
        showOSD("alert-circle", "PiP unavailable");
    }
}

function toggleFullscreen() {
    const t = mediaElement || document.getElementById("playerWrapper");
    if (!document.fullscreenElement) {
        if (t.requestFullscreen) t.requestFullscreen();
        else if (t.webkitRequestFullscreen) t.webkitRequestFullscreen();
    } else {
        if (document.exitFullscreen) document.exitFullscreen();
        else if (document.webkitExitFullscreen) document.webkitExitFullscreen();
    }
}

function toggleShuffle() {
    isShuffle = !isShuffle;
    const btn = document.getElementById("shuffleBtn");
    if (isShuffle) {
        btn.classList.add("active");
        showOSD("shuffle", "Shuffle ON");
    } else {
        btn.classList.remove("active");
        showOSD("shuffle", "Shuffle OFF");
    }
    updatePlaylistInfo();
}

function playNext() {
    if (!playlist.length || playlist.length <= 1) {
        showOSD("info", "No more items in this folder");
        return;
    }
    currentIndex = isShuffle ? randomIdx() : (currentIndex + 1) % playlist.length;
    processNextItem(playlist[currentIndex]);
}

function playPrev() {
    if (!playlist.length || playlist.length <= 1) {
        showOSD("info", "No more items in this folder");
        return;
    }
    currentIndex = isShuffle ? randomIdx() : (currentIndex - 1 + playlist.length) % playlist.length;
    processNextItem(playlist[currentIndex]);
}

function processNextItem(item) {
    if (item.isDirectory) fetchAndPlayFirstFileInFolder(item.path);
    else transitionToNewMedia(item);
}

async function fetchAndPlayFirstFileInFolder(folderPath) {
    try {
        const response = await fetch(`${baseUrl}/api/folders/contents?path=${encodeURIComponent(folderPath)}`);
        if (response.ok) {
            const data = await response.json();
            const firstFile = data.files[0];
            if (firstFile) {
                currentFolder = folderPath;
                const url = new URL(window.location);
                url.searchParams.set("path", firstFile.path || firstFile.filename);
                url.searchParams.set("type", firstFile.contentType || "");
                url.searchParams.set("name", firstFile.name || firstFile.filename);
                url.searchParams.set("size", firstFile.size || 0);
                url.searchParams.set("currentFolder", folderPath);
                window.history.replaceState({}, "", url);
                filePath = firstFile.path || firstFile.filename;
                fileTypeStr = firstFile.contentType || "";
                fileName = firstFile.name || firstFile.filename;
                fileSize = firstFile.size || 0;
                await fetchPlaylist();
                renderMediaUI();
                showOSD("folder", `Opened folder: ${folderPath.split("/").pop()}`);
            } else showOSD("info", "Folder has no playable files");
        }
    } catch (e) {
        showOSD("alert-circle", "Cannot open folder");
    }
}

function transitionToNewMedia(item) {
    filePath = item.path || item.filename;
    fileTypeStr = item.contentType || "";
    fileName = item.name || item.filename || "Unknown";
    fileSize = item.size || 0;
    const url = new URL(window.location);
    url.searchParams.set("path", filePath);
    url.searchParams.set("type", fileTypeStr);
    url.searchParams.set("name", fileName);
    url.searchParams.set("size", fileSize);
    url.searchParams.set("currentFolder", currentFolder);
    window.history.replaceState({}, "", url);
    renderMediaUI();
    showOSD("skip-forward", `Now playing: ${fileName}`);
}

function randomIdx() {
    let n;
    do { n = Math.floor(Math.random() * playlist.length); } while (n === currentIndex && playlist.length > 1);
    return n;
}

function startAmbientLoop() {
    if (!isAmbientMode || !mediaElement || mediaElement.tagName !== "VIDEO") return;
    const canvas = document.getElementById("ambientCanvas");
    if (!canvas) return;

    const ctx = canvas.getContext("2d", { alpha: false, willReadFrequently: true });
    const root = document.documentElement;
    document.getElementById("playerContainer").classList.add("ambient-active");

    function sample() {
        if (!mediaElement || mediaElement.paused || mediaElement.ended) return;
        ctx.drawImage(mediaElement, 0, 0, canvas.width, canvas.height);
        const W = canvas.width, H = canvas.height, e = 4;
        root.style.setProperty("--ambient-tl", avgColor(ctx, 0, 0, W / 2, e));
        root.style.setProperty("--ambient-tr", avgColor(ctx, W / 2, 0, W / 2, e));
        root.style.setProperty("--ambient-bl", avgColor(ctx, 0, H - e, W / 2, e));
        root.style.setProperty("--ambient-br", avgColor(ctx, W / 2, H - e, W / 2, e));
        ambientRafId = requestAnimationFrame(sample);
    }

    ambientRafId = requestAnimationFrame(sample);
}

function stopAmbientLoop() {
    if (ambientRafId) {
        cancelAnimationFrame(ambientRafId);
        ambientRafId = null;
    }
    const c = document.getElementById("playerContainer");
    if (c) c.classList.remove("ambient-active");
    const r = document.documentElement;
    ["--ambient-tl", "--ambient-tr", "--ambient-bl", "--ambient-br"].forEach((v) => r.style.setProperty(v, "#000"));
}

function avgColor(ctx, x, y, w, h) {
    x = Math.floor(x);
    y = Math.floor(y);
    w = Math.max(1, Math.floor(w));
    h = Math.max(1, Math.floor(h));
    const d = ctx.getImageData(x, y, w, h).data;
    let r = 0, g = 0, b = 0, n = d.length / 4;
    for (let i = 0; i < d.length; i += 4) {
        r += d[i];
        g += d[i + 1];
        b += d[i + 2];
    }
    return `rgb(${(r / n) | 0},${(g / n) | 0},${(b / n) | 0})`;
}

function toggleAmbientMode() {
    isAmbientMode = !isAmbientMode;
    const btn = document.getElementById("ambientBtn");
    if (isAmbientMode) {
        btn.classList.add("active");
        if (mediaElement && !mediaElement.paused) {
            if (mediaElement.tagName === "VIDEO") startAmbientLoop();
            else if (mediaElement.tagName === "AUDIO") document.getElementById("playerContainer").classList.add("ambient-active");
        }
        showOSD("sun-dim", "Ambilight ON");
    } else {
        btn.classList.remove("active");
        stopAmbientLoop();
        showOSD("sun-dim", "Ambilight OFF");
    }
}

// ============================================================
// HEARTBEAT FOR DEVICE TRACKING
// ============================================================

function sendHeartbeat(operation, filePath, progress, currentTime, duration) {
    if (!baseUrl) return;

    fetch(`${baseUrl}/api/devices/heartbeat`, {
        method: 'POST',
        headers: {
            'Content-Type': 'application/json',
            'X-Session-Id': window.persistentSessionId
        },
        body: JSON.stringify({
            operation: operation,
            filePath: filePath,
            progress: Math.round(progress),
            currentTime: currentTime,
            duration: duration
        })
    }).catch(e => console.debug('Heartbeat failed:', e));
}

function startHeartbeat() {
    if (heartbeatInterval) clearInterval(heartbeatInterval);

    heartbeatInterval = setInterval(() => {
        if (mediaElement && !mediaElement.paused && mediaElement.duration) {
            const currentTime = mediaElement.currentTime;
            const duration = mediaElement.duration;
            const progress = duration > 0 ? (currentTime / duration) * 100 : 0;

            sendHeartbeat('stream', filePath, progress, currentTime, duration);
        } else if (mediaElement && mediaElement.paused) {
            // Send idle status when paused
            sendHeartbeat('idle', null, 0, 0, 0);
        }
    }, 5000);
}

function stopHeartbeat() {
    if (heartbeatInterval) {
        clearInterval(heartbeatInterval);
        heartbeatInterval = null;
    }
    // Send final idle status
    sendHeartbeat('idle', null, 0, 0, 0);
}

// Clean up on page unload
window.addEventListener('beforeunload', () => {
    stopHeartbeat();
});

// ============================================================
// KEYBOARD LISTENER
// ============================================================

document.addEventListener("keydown", (e) => {
    if (document.activeElement && ["INPUT", "TEXTAREA", "SELECT"].includes(document.activeElement.tagName)) return;
    const key = e.key;

    if (e.shiftKey && (key === 'T' || key === 't')) {
        e.preventDefault();
        toggleTheme();
        return;
    }

    switch (key) {
        case "j": case "J": case "ArrowLeft":
            e.preventDefault();
            skipTime(-10);
            break;
        case "l": case "L": case "ArrowRight":
            e.preventDefault();
            skipTime(10);
            break;
        case "k": case "K": case " ":
            e.preventDefault();
            togglePlayPause();
            break;
        case "d": case "D":
            e.preventDefault();
            toggleDistractionFree();
            break;
        case "b": case "B":
            e.preventDefault();
            toggleFloatingBar();
            break;
        case "r": case "R":
            e.preventDefault();
            toggleFloatingOrientation();
            break;
        case "ArrowUp":
            e.preventDefault();
            volume = Math.min(1.0, volume + 0.05);
            isMuted = false;
            if (mediaElement) mediaElement.volume = volume;
            updateVolumeUI();
            showOSD(volume === 0 ? "volume-x" : "volume-2", `Vol ${Math.round(volume * 100)}%`);
            break;
        case "ArrowDown":
            e.preventDefault();
            volume = Math.max(0.0, volume - 0.05);
            isMuted = false;
            if (mediaElement) mediaElement.volume = volume;
            updateVolumeUI();
            showOSD(volume === 0 ? "volume-x" : "volume-2", `Vol ${Math.round(volume * 100)}%`);
            break;
        case "f": case "F":
            e.preventDefault();
            toggleFullscreen();
            break;
        case "s": case "S":
            e.preventDefault();
            toggleShuffle();
            break;
        case "a": case "A":
            e.preventDefault();
            toggleAmbientMode();
            break;
        case "i": case "I":
            e.preventDefault();
            togglePiP();
            break;
        case "m": case "M":
            e.preventDefault();
            toggleMute();
            break;
        case "N":
            if (e.shiftKey) { e.preventDefault(); playNext(); }
            break;
        case "P":
            if (e.shiftKey) { e.preventDefault(); playPrev(); }
            break;
    }
});

window.addEventListener("resize", () => {
    if (mediaElement && mediaElement.tagName === "AUDIO") {
        const canvas = document.getElementById("visualizerCanvas");
        if (canvas) {
            const rect = canvas.parentElement.getBoundingClientRect();
            canvas.width = rect.width;
            canvas.height = rect.height;
        }
    }
});

// Initialize player
initPlayer();