document.addEventListener('DOMContentLoaded', () => {
    
    // 1. Navbar Glass Effect on Scroll
    const navbar = document.querySelector('.navbar');
    window.addEventListener('scroll', () => {
        if (window.scrollY > 50) {
            navbar.style.background = 'rgba(10, 10, 15, 0.9)';
            navbar.style.borderBottom = '1px solid rgba(255, 255, 255, 0.1)';
        } else {
            navbar.style.background = 'rgba(10, 10, 15, 0.8)';
            navbar.style.borderBottom = '1px solid rgba(255, 255, 255, 0.05)';
        }
    });

    // 2. Scroll Reveal Animation
    const revealElements = document.querySelectorAll('.reveal');
    
    const revealOptions = {
        threshold: 0.15,
        rootMargin: "0px 0px -50px 0px"
    };

    const revealObserver = new IntersectionObserver(function(entries, observer) {
        entries.forEach(entry => {
            if (!entry.isIntersecting) {
                return;
            }
            entry.target.classList.add('active');
            observer.unobserve(entry.target);
        });
    }, revealOptions);

    revealElements.forEach(el => revealObserver.observe(el));
    
    // Trigger immediately for elements in view on load
    setTimeout(() => {
        revealElements.forEach(el => {
            const rect = el.getBoundingClientRect();
            if(rect.top < window.innerHeight) {
                el.classList.add('active');
            }
        });
    }, 100);

    // 3. Bento Card Mouse Hover Glow Effect
    document.querySelectorAll('.bento-card').forEach(card => {
        card.addEventListener('mousemove', e => {
            const rect = card.getBoundingClientRect();
            const x = e.clientX - rect.left;
            const y = e.clientY - rect.top;
            
            card.style.setProperty('--mouse-x', `${x}px`);
            card.style.setProperty('--mouse-y', `${y}px`);
        });
    });

    // 4. Live Now Playing Phone Mockup
    const mockupEl = document.getElementById('live-player-mockup');
    if (mockupEl) {
        const params = new URLSearchParams(window.location.search);
        const uid = (params.get('id') || 'TwDPVPNcw8bxwq1De8s2MlE5ETi1').trim();
        const endpoint = `https://sekai-tune.onrender.com/now-playing/${encodeURIComponent(uid)}.json`;

        const bgEl = document.getElementById('live-player-bg');
        const artEl = document.getElementById('live-player-art');
        const titleEl = document.getElementById('live-player-title');
        const artistEl = document.getElementById('live-player-artist');
        const statusEl = document.getElementById('live-player-status');
        const fillEl = document.getElementById('live-player-bar-fill');
        const elapsedEl = document.getElementById('live-player-elapsed');
        const durationEl = document.getElementById('live-player-duration');
        const playIconEl = document.getElementById('live-player-play-icon');

        let state = {
            durationSec: 0,
            elapsedSec: 0,
            activelyPlaying: false,
            lastTickMs: Date.now(),
        };

        const formatTime = (sec) => {
            const s = Math.max(0, Math.floor(sec || 0));
            const m = Math.floor(s / 60);
            const rem = s % 60;
            return `${m}:${rem.toString().padStart(2, '0')}`;
        };

        const renderProgress = () => {
            const dur = state.durationSec;
            const cur = dur > 0 ? Math.min(state.elapsedSec, dur) : state.elapsedSec;
            const pct = dur > 0 ? Math.min(100, (cur / dur) * 100) : (state.activelyPlaying ? 45 : 0);
            fillEl.style.width = `${pct.toFixed(1)}%`;
            elapsedEl.textContent = formatTime(cur);
            durationEl.textContent = dur > 0 ? formatTime(dur) : '--:--';
        };

        const cacheKey = `sekai_tune_np_${uid}`;
        let hasRenderedData = false;

        const applyTrackData = (data) => {
            if (!data || !data.title) return false;

            titleEl.textContent = data.title;
            const subtitleParts = [data.artist, data.album].filter(Boolean);
            artistEl.textContent = subtitleParts.join(' • ') || 'Sekai Tune';

            if (data.artworkUrl) {
                bgEl.style.backgroundImage = `url("${data.artworkUrl}")`;
                artEl.src = data.artworkUrl;
            }

            const isPlaying = Boolean(data.activelyPlaying);
            mockupEl.classList.toggle('is-playing', isPlaying);
            statusEl.textContent = isPlaying ? 'NOW PLAYING' : 'LAST PLAYED';
            playIconEl.className = isPlaying ? 'fas fa-pause' : 'fas fa-play';

            const dur = Number(data.durationSec) || 0;
            const sinceUpdateSec = data.updatedAt ? Math.max(0, (Date.now() - Number(data.updatedAt)) / 1000) : 0;
            state.durationSec = dur;
            state.activelyPlaying = isPlaying;
            state.elapsedSec = isPlaying
                ? (dur > 0 ? Math.min(dur, sinceUpdateSec) : sinceUpdateSec)
                : 0;
            state.lastTickMs = Date.now();

            renderProgress();
            mockupEl.classList.remove('is-fallback');
            mockupEl.setAttribute('aria-hidden', 'false');
            hasRenderedData = true;
            return true;
        };

        try {
            const cachedRaw = localStorage.getItem(cacheKey);
            if (cachedRaw) {
                applyTrackData(JSON.parse(cachedRaw));
            }
        } catch (_err) {
            // Ignore storage errors
        }

        const fetchNowPlaying = async () => {
            try {
                const resp = await fetch(endpoint, { cache: 'no-store' });
                if (!resp.ok) {
                    if (!hasRenderedData) mockupEl.classList.add('is-fallback');
                    return;
                }
                const data = await resp.json();
                if (applyTrackData(data)) {
                    try {
                        localStorage.setItem(cacheKey, JSON.stringify(data));
                    } catch (_err) {
                        // Ignore storage quota errors
                    }
                }
            } catch (_err) {
                if (!hasRenderedData) {
                    mockupEl.classList.add('is-fallback');
                }
            }
        };

        fetchNowPlaying();
        setInterval(fetchNowPlaying, 12000);
        setInterval(() => {
            if (!state.activelyPlaying) return;
            const now = Date.now();
            const deltaSec = (now - state.lastTickMs) / 1000;
            state.lastTickMs = now;
            state.elapsedSec += deltaSec;
            if (state.durationSec > 0 && state.elapsedSec > state.durationSec) {
                state.elapsedSec = state.durationSec;
            }
            renderProgress();
        }, 1000);
    }

});
