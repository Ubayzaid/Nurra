/* ==========================================================================
   Nurra Website Script — Material 3 Expressive & GitHub Releases Sync
   Created by bayyzaid
   ========================================================================== */

(() => {
  'use strict';

  const GITHUB_OWNER = 'Ubayzaid';
  const GITHUB_REPO = 'Nurra';
  const RELEASES_API = `https://api.github.com/repos/${GITHUB_OWNER}/${GITHUB_REPO}/releases`;

  // Exact fallback matching Ubayzaid/Nurra v1.0.7-beta
  const FALLBACK_RELEASE = {
    tag_name: 'v1.0.7-beta',
    name: 'Nurra v1.0.7-beta',
    published_at: '2026-12-07T13:50:53Z',
    html_url: 'https://github.com/Ubayzaid/Nurra/releases/tag/v1.0.7-beta',
    prerelease: true,
    assets: [
      {
        name: 'Nurra.v1.0.7-beta.apk',
        size: 8775186,
        download_count: 0,
        browser_download_url:
          'https://github.com/Ubayzaid/Nurra/releases/download/v1.0.7-beta/Nurra.v1.0.7-beta.apk',
      },
    ],
    body: `# Nurra v1.0.7-beta

Pembaruan beta dengan penyempurnaan tampilan dan pengalaman penggunaan Nurra.

### ✨ What's New
- Penyempurnaan tampilan Navigation Bar agar lebih bersih dan konsisten.
- Navigasi tanggal jadwal salat kini dapat berpindah ke hari sebelumnya dan berikutnya.
- Jadwal salat diperbarui mengikuti tanggal yang dipilih.
- Tampilan daftar jadwal salat lebih minimalis.
- Penghapusan ikon notifikasi pada waktu Imsak dan Terbit.

### 🔧 Improvements
- Peningkatan konsistensi tampilan Material 3 Expressive.
- Penyempurnaan pengalaman navigasi di halaman Beranda.
- Perbaikan beberapa elemen antarmuka.`,
  };

  /* ------------------------------------------------------------------------
     Helpers
     ------------------------------------------------------------------------ */
  function escapeHtml(str) {
    return String(str)
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')
      .replace(/'/g, '&#39;');
  }

  function formatBytes(bytes) {
    if (!bytes || Number.isNaN(bytes)) return '—';
    const mb = bytes / (1024 * 1024);
    return `${mb.toFixed(2)} MB`;
  }

  function formatIndoDate(isoStr) {
    try {
      const date = new Date(isoStr);
      return new Intl.DateTimeFormat('id-ID', {
        day: 'numeric',
        month: 'long',
        year: 'numeric',
      }).format(date);
    } catch {
      return '7 Desember 2026';
    }
  }

  function renderReleaseMarkdown(md) {
    if (!md) return '<p>Tidak ada catatan rilis.</p>';
    const lines = md.replace(/\r\n/g, '\n').split('\n');
    let html = '';
    let inList = false;

    const closeList = () => {
      if (inList) {
        html += '</ul>';
        inList = false;
      }
    };

    const formatInline = (text) => {
      let safe = escapeHtml(text);
      safe = safe.replace(/\*\*(.+?)\*\*/g, '<strong>$1</strong>');
      safe = safe.replace(/`([^`]+)`/g, '<code>$1</code>');
      return safe;
    };

    for (const rawLine of lines) {
      const line = rawLine.trim();
      if (!line) {
        closeList();
        continue;
      }
      if (line.startsWith('### ')) {
        closeList();
        html += `<h4>${formatInline(line.slice(4))}</h4>`;
      } else if (line.startsWith('## ')) {
        closeList();
        html += `<h4>${formatInline(line.slice(3))}</h4>`;
      } else if (line.startsWith('# ')) {
        closeList();
      } else if (line.startsWith('- ') || line.startsWith('* ')) {
        if (!inList) {
          html += '<ul>';
          inList = true;
        }
        html += `<li>${formatInline(line.slice(2))}</li>`;
      } else {
        closeList();
        html += `<p>${formatInline(line)}</p>`;
      }
    }
    closeList();
    return html;
  }

  /* ------------------------------------------------------------------------
     GitHub Releases Sync
     ------------------------------------------------------------------------ */
  function applyReleaseData(release, totalDownloadsAcrossReleases, isLive) {
    const apkAsset =
      (release.assets || []).find((a) => a.name.toLowerCase().endsWith('.apk')) ||
      (release.assets && release.assets[0]) ||
      FALLBACK_RELEASE.assets[0];

    const versionTag = release.tag_name || FALLBACK_RELEASE.tag_name;
    const cleanVersion = versionTag.replace(/^v/i, '');
    const sizeLabel = formatBytes(apkAsset.size);
    const downloadUrl = apkAsset.browser_download_url;
    const releaseDateText = formatIndoDate(release.published_at);
    const downloadsCount =
      typeof totalDownloadsAcrossReleases === 'number'
        ? totalDownloadsAcrossReleases.toLocaleString('id-ID')
        : (apkAsset.download_count ?? 0).toLocaleString('id-ID');

    const setText = (id, value) => {
      const el = document.getElementById(id);
      if (el) el.textContent = value;
    };

    const setHref = (id, url) => {
      const el = document.getElementById(id);
      if (el && url) el.href = url;
    };

    setText('nav-version-badge', versionTag);
    setText('stat-version', versionTag);
    setText('stat-size', sizeLabel);
    setText('stat-downloads', downloadsCount);
    setText('hero-btn-meta', `${versionTag} • ${sizeLabel} • Android`);
    setText(
      'hero-status-text',
      `${release.prerelease ? 'Rilis Beta Terbaru' : 'Rilis Stabil Terbaru'} • Android 8.0+`
    );

    setText('release-tag', versionTag);
    setText('release-title', release.name || `Nurra ${versionTag}`);
    setText('release-date', `Dirilis pada ${releaseDateText} • Platform Android`);
    setText('release-asset-name', apkAsset.name);
    setText('release-asset-meta', `${sizeLabel} • Ketuk untuk unduh APK`);
    setText('aside-filename', apkAsset.name);
    setText('aside-version', cleanVersion);
    setText('aside-size', sizeLabel);
    setText('aside-downloads', `${downloadsCount}x`);
    setText('release-sync-status', isLive ? 'Live dari GitHub' : 'Rilis Resmi GitHub');

    setHref('hero-download-btn', downloadUrl);
    setHref('release-download-btn', downloadUrl);
    setHref('release-github-link', release.html_url);

    const notesEl = document.getElementById('release-notes-content');
    if (notesEl) {
      notesEl.innerHTML = renderReleaseMarkdown(release.body);
    }
  }

  async function syncGitHubReleases() {
    applyReleaseData(FALLBACK_RELEASE, 0, false);

    try {
      const response = await fetch(RELEASES_API, {
        headers: { Accept: 'application/vnd.github+json' },
      });
      if (!response.ok) return;
      const releases = await response.json();
      if (!Array.isArray(releases) || releases.length === 0) return;

      const latest = releases[0];
      const totalDownloads = releases.reduce((sum, rel) => {
        const assetSum = (rel.assets || []).reduce(
          (aSum, asset) => aSum + (asset.download_count || 0),
          0
        );
        return sum + assetSum;
      }, 0);

      applyReleaseData(latest, totalDownloads, true);
    } catch {
      // Keep fallback data if offline or rate-limited
    }
  }

  /* ------------------------------------------------------------------------
     M3 Segmented Theme Switcher (Light / Dark / AMOLED)
     ------------------------------------------------------------------------ */
  function initThemeSwitcher() {
    const html = document.documentElement;
    const buttons = document.querySelectorAll('.seg-btn');
    const mockLabel = document.getElementById('mock-theme-label');
    const themeNames = { light: 'Light', dark: 'Dark', amoled: 'AMOLED' };

    const applyTheme = (theme) => {
      const valid = themeNames[theme] ? theme : 'dark';
      html.setAttribute('data-theme', valid);
      try {
        localStorage.setItem('nurra-web-theme', valid);
      } catch {
        // Ignore storage error
      }
      buttons.forEach((btn) => {
        btn.classList.toggle('active', btn.dataset.themeValue === valid);
      });
      if (mockLabel) {
        mockLabel.textContent = themeNames[valid];
      }
    };

    let saved = 'dark';
    try {
      saved = localStorage.getItem('nurra-web-theme') || 'dark';
    } catch {
      saved = 'dark';
    }
    applyTheme(saved);

    buttons.forEach((btn) => {
      btn.addEventListener('click', () => {
        applyTheme(btn.dataset.themeValue);
      });
    });
  }

  /* ------------------------------------------------------------------------
     Interactive Phone Mockup (Tabs, Date Switcher, Live Clock & 3D Tilt)
     ------------------------------------------------------------------------ */
  function initPhoneMockup() {
    // Segmented Tabs inside mockup
    const tabs = document.querySelectorAll('.mock-seg');
    const panels = {
      salat: document.getElementById('mock-panel-salat'),
      quran: document.getElementById('mock-panel-quran'),
    };

    tabs.forEach((tab) => {
      tab.addEventListener('click', () => {
        const target = tab.dataset.mockTab;
        tabs.forEach((t) => t.classList.toggle('active', t === tab));
        Object.entries(panels).forEach(([key, panel]) => {
          if (panel) panel.classList.toggle('active', key === target);
        });
      });
    });

    // Interactive Prayer Date Navigation (v1.0.7-beta)
    let dayOffset = 0;
    const dateLabelEl = document.getElementById('mock-date-label');
    const rowsContainer = document.getElementById('mock-prayer-rows');
    const prevBtn = document.getElementById('mock-prev-day');
    const nextBtn = document.getElementById('mock-next-day');

    const baseTimes = [
      { name: 'Imsak', h: 4, m: 2, notif: false, muted: true },
      { name: 'Subuh', h: 4, m: 12, notif: true, active: true },
      { name: 'Dzuhur', h: 11, m: 46, notif: true },
      { name: 'Ashar', h: 15, m: 10, notif: true },
      { name: 'Maghrib', h: 17, m: 58, notif: true },
      { name: 'Isya', h: 19, m: 12, notif: true },
    ];

    const pad = (n) => String(n).padStart(2, '0');

    const renderDaySchedule = () => {
      const d = new Date();
      d.setDate(d.getDate() + dayOffset);
      const dayName = new Intl.DateTimeFormat('id-ID', { weekday: 'long' }).format(d);
      const shortDate = new Intl.DateTimeFormat('id-ID', {
        day: 'numeric',
        month: 'short',
      }).format(d);

      if (dateLabelEl) {
        if (dayOffset === 0) dateLabelEl.textContent = `Hari Ini • ${dayName}`;
        else if (dayOffset === 1) dateLabelEl.textContent = `Besok • ${shortDate}`;
        else if (dayOffset === -1) dateLabelEl.textContent = `Kemarin • ${shortDate}`;
        else dateLabelEl.textContent = `${dayName} • ${shortDate}`;
      }

      if (rowsContainer) {
        rowsContainer.innerHTML = baseTimes
          .map((item) => {
            const totalMin = item.h * 60 + item.m + dayOffset;
            const hh = Math.floor(totalMin / 60);
            const mm = ((totalMin % 60) + 60) % 60;
            const cls = [
              'p-row',
              item.muted ? 'muted' : '',
              dayOffset === 0 && item.active ? 'active-next' : '',
            ]
              .filter(Boolean)
              .join(' ');
            const label = item.notif ? `${item.name} 🔔` : item.name;
            return `<div class="${cls}"><span>${label}</span><span class="mono">${pad(hh)}:${pad(mm)}</span></div>`;
          })
          .join('');
      }
    };

    if (prevBtn) {
      prevBtn.addEventListener('click', () => {
        dayOffset = Math.max(-7, dayOffset - 1);
        renderDaySchedule();
      });
    }

    if (nextBtn) {
      nextBtn.addEventListener('click', () => {
        dayOffset = Math.min(7, dayOffset + 1);
        renderDaySchedule();
      });
    }

    renderDaySchedule();

    // Live countdown & clock
    const countdownEl = document.getElementById('mock-countdown');
    const clockEl = document.getElementById('mock-clock');
    let remainingSeconds = 7 * 3600 + 14 * 60 + 22;

    const tick = () => {
      if (countdownEl) {
        remainingSeconds = remainingSeconds > 0 ? remainingSeconds - 1 : 4 * 3600;
        const h = Math.floor(remainingSeconds / 3600);
        const m = Math.floor((remainingSeconds % 3600) / 60);
        const s = remainingSeconds % 60;
        countdownEl.textContent = `${pad(h)}:${pad(m)}:${pad(s)}`;
      }
      if (clockEl) {
        const now = new Date();
        clockEl.textContent = `${pad(now.getHours())}:${pad(now.getMinutes())}`;
      }
    };

    tick();
    setInterval(tick, 1000);

    // Subtle 3D tilt on desktop pointers
    const phone = document.getElementById('phone-device');
    const wrap = document.querySelector('.hero-mockup-col');
    if (phone && wrap && window.matchMedia('(pointer: fine)').matches) {
      wrap.addEventListener('mousemove', (e) => {
        const rect = wrap.getBoundingClientRect();
        const x = (e.clientX - rect.left) / rect.width - 0.5;
        const y = (e.clientY - rect.top) / rect.height - 0.5;
        phone.style.transform = `rotateY(${x * 13}deg) rotateX(${-y * 11}deg)`;
      });
      wrap.addEventListener('mouseleave', () => {
        phone.style.transform = 'rotateY(0deg) rotateX(0deg)';
      });
    }
  }

  /* ------------------------------------------------------------------------
     Hero Starlight Particles
     ------------------------------------------------------------------------ */
  function initParticles() {
    const canvas = document.getElementById('hero-particles');
    if (!canvas) return;
    if (window.matchMedia('(prefers-reduced-motion: reduce)').matches) return;

    const ctx = canvas.getContext('2d');
    if (!ctx) return;

    let width = 0;
    let height = 0;
    let particles = [];

    const resize = () => {
      const parent = canvas.parentElement;
      width = canvas.width = parent ? parent.clientWidth : window.innerWidth;
      height = canvas.height = parent ? parent.clientHeight : 620;
      const count = Math.min(42, Math.max(16, Math.floor(width / 30)));
      particles = Array.from({ length: count }, () => ({
        x: Math.random() * width,
        y: Math.random() * height,
        r: Math.random() * 2 + 0.8,
        vx: (Math.random() - 0.5) * 0.25,
        vy: -Math.random() * 0.32 - 0.1,
        alpha: Math.random() * 0.5 + 0.18,
        gold: Math.random() > 0.45,
      }));
    };

    const draw = () => {
      ctx.clearRect(0, 0, width, height);
      for (const p of particles) {
        p.x += p.vx;
        p.y += p.vy;

        if (p.y < -10) {
          p.y = height + 10;
          p.x = Math.random() * width;
        }
        if (p.x < -10) p.x = width + 10;
        if (p.x > width + 10) p.x = -10;

        ctx.beginPath();
        ctx.arc(p.x, p.y, p.r, 0, Math.PI * 2);
        ctx.fillStyle = p.gold
          ? `rgba(247, 195, 72, ${p.alpha})`
          : `rgba(107, 224, 141, ${p.alpha * 0.85})`;
        ctx.fill();
      }
      requestAnimationFrame(draw);
    };

    resize();
    window.addEventListener('resize', resize);
    requestAnimationFrame(draw);
  }

  /* ------------------------------------------------------------------------
     Scroll Reveal, Top App Bar, Mobile Sheet & Snackbar
     ------------------------------------------------------------------------ */
  function initUIEffects() {
    const navbar = document.getElementById('navbar');
    const onScroll = () => {
      if (navbar) {
        navbar.classList.toggle('scrolled', window.scrollY > 14);
      }
    };
    onScroll();
    window.addEventListener('scroll', onScroll, { passive: true });

    const menuBtn = document.getElementById('mobile-menu-btn');
    const drawer = document.getElementById('mobile-drawer');
    if (menuBtn && drawer) {
      menuBtn.addEventListener('click', () => {
        const isOpen = drawer.classList.toggle('open');
        menuBtn.setAttribute('aria-expanded', String(isOpen));
      });
      drawer.querySelectorAll('a').forEach((link) => {
        link.addEventListener('click', () => {
          drawer.classList.remove('open');
          menuBtn.setAttribute('aria-expanded', 'false');
        });
      });
    }

    const reveals = document.querySelectorAll('.reveal');
    if ('IntersectionObserver' in window) {
      const observer = new IntersectionObserver(
        (entries) => {
          entries.forEach((entry) => {
            if (entry.isIntersecting) {
              entry.target.classList.add('is-visible');
              observer.unobserve(entry.target);
            }
          });
        },
        { threshold: 0.1 }
      );
      reveals.forEach((el) => observer.observe(el));
    } else {
      reveals.forEach((el) => el.classList.add('is-visible'));
    }

    const toast = document.getElementById('download-toast');
    const toastMsg = document.getElementById('toast-msg');
    let toastTimer = null;

    document.querySelectorAll('[data-download-trigger="true"]').forEach((btn) => {
      btn.addEventListener('click', () => {
        if (!toast) return;
        const version = document.getElementById('stat-version')?.textContent || 'v1.0.7-beta';
        if (toastMsg) {
          toastMsg.textContent = `Mengambil Nurra (${version}) dari GitHub Releases.`;
        }
        toast.classList.add('show');
        clearTimeout(toastTimer);
        toastTimer = setTimeout(() => {
          toast.classList.remove('show');
        }, 4500);
      });
    });
  }

  async function syncGitHubProfile() {
    const avatarEl = document.getElementById('creator-github-avatar');
    if (!avatarEl) return;
    try {
      const response = await fetch(`https://api.github.com/users/${GITHUB_OWNER}`, {
        headers: { Accept: 'application/vnd.github+json' },
      });
      if (!response.ok) return;
      const profile = await response.json();
      if (profile && profile.avatar_url) {
        avatarEl.src = profile.avatar_url;
      }
    } catch {
      // Keep local assets/github-avatar.jpg when offline
    }
  }

  /* ------------------------------------------------------------------------
     Boot
     ------------------------------------------------------------------------ */
  document.addEventListener('DOMContentLoaded', () => {
    initThemeSwitcher();
    initPhoneMockup();
    initParticles();
    initUIEffects();
    syncGitHubReleases();
    syncGitHubProfile();
  });
})();
