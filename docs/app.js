/* ==========================================================================
   Nurra Website Script — GitHub Releases Sync, Animations & Mockup
   Created by bayyzaid
   ========================================================================== */

(() => {
  'use strict';

  const GITHUB_OWNER = 'Ubayzaid';
  const GITHUB_REPO = 'Nurra';
  const RELEASES_API = `https://api.github.com/repos/${GITHUB_OWNER}/${GITHUB_REPO}/releases`;

  // Exact fallback matching Ubayzaid/Nurra v0.1.0-beta
  const FALLBACK_RELEASE = {
    tag_name: 'v0.1.0-beta',
    name: 'Nurra v0.1.0-beta',
    published_at: '2026-11-26T10:37:04Z',
    html_url: 'https://github.com/Ubayzaid/Nurra/releases/tag/v0.1.0-beta',
    prerelease: true,
    assets: [
      {
        name: 'Nurra-v0.1.0-beta.apk',
        size: 3681341,
        download_count: 0,
        browser_download_url:
          'https://github.com/Ubayzaid/Nurra/releases/download/v0.1.0-beta/Nurra-v0.1.0-beta.apk',
      },
    ],
    body: `# Nurra v0.1.0-beta

🌙 **Selamat datang di Nurra Beta!**

Ini merupakan rilis beta pertama Nurra, aplikasi Islami yang dikembangkan untuk membantu aktivitas ibadah sehari-hari dengan tampilan Android modern berbasis Material 3.

## ✨ Fitur

- Beranda dengan informasi jadwal salat dan hitung mundur waktu salat.
- Jadwal salat berdasarkan lokasi.
- Integrasi jadwal salat menggunakan myQuran API v3.
- Pengingat waktu salat melalui notifikasi.
- Tombol tindakan notifikasi untuk menandai sudah salat dan mengingatkan kembali.
- Pengaturan tampilan Light, Dark, Dynamic Color, dan AMOLED.
- Pengaturan lokasi dan notifikasi.
- Fitur Al-Qur'an dan pengelolaan data offline.

## 🎨 Tampilan

- Menggunakan Jetpack Compose dan Material 3.
- Mendukung tema mengikuti sistem Android.
- Tampilan dirancang agar nyaman digunakan sehari-hari.

## 🧪 Status Beta

Nurra masih dalam tahap pengembangan dan pengujian. Beberapa fitur mungkin masih memiliki bug atau belum berjalan sempurna.`,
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
      return '26 November 2026';
    }
  }

  // Minimal, safe Markdown renderer for GitHub release notes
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
        // Skip duplicate top-level title if it repeats release title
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
    setText('release-asset-meta', `${sizeLabel} • Ketuk untuk unduh langsung`);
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
    // Render fallback immediately so page never shows empty placeholders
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
      // Silently keep fallback data when offline or rate-limited
    }
  }

  /* ------------------------------------------------------------------------
     Theme Switcher (Dark / Light / AMOLED)
     ------------------------------------------------------------------------ */
  function initThemeSwitcher() {
    const html = document.documentElement;
    const buttons = document.querySelectorAll('.theme-btn');
    const mockLabel = document.getElementById('mock-theme-label');
    const themeNames = { light: 'Light', dark: 'Dark', amoled: 'AMOLED' };

    const applyTheme = (theme) => {
      const valid = themeNames[theme] ? theme : 'dark';
      html.setAttribute('data-theme', valid);
      try {
        localStorage.setItem('nurra-web-theme', valid);
      } catch {
        // Ignore storage errors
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
     Interactive Phone Mockup (Tabs, Live Countdown & 3D Tilt)
     ------------------------------------------------------------------------ */
  function initPhoneMockup() {
    // Tabs inside phone screen
    const tabs = document.querySelectorAll('.mock-tab');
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

    // Live ticking prayer countdown & clock
    const countdownEl = document.getElementById('mock-countdown');
    const clockEl = document.getElementById('mock-clock');
    let remainingSeconds = 2 * 3600 + 27 * 60 + 44;

    const pad = (n) => String(n).padStart(2, '0');

    const tick = () => {
      if (countdownEl) {
        remainingSeconds = remainingSeconds > 0 ? remainingSeconds - 1 : 3 * 3600;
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

    // Subtle 3D tilt on pointer move
    const phone = document.getElementById('phone-device');
    const wrap = document.querySelector('.hero-mockup-wrap');
    if (phone && wrap && window.matchMedia('(pointer: fine)').matches) {
      wrap.addEventListener('mousemove', (e) => {
        const rect = wrap.getBoundingClientRect();
        const x = (e.clientX - rect.left) / rect.width - 0.5;
        const y = (e.clientY - rect.top) / rect.height - 0.5;
        phone.style.transform = `rotateY(${x * 14}deg) rotateX(${-y * 12}deg)`;
      });
      wrap.addEventListener('mouseleave', () => {
        phone.style.transform = 'rotateY(0deg) rotateX(0deg)';
      });
    }
  }

  /* ------------------------------------------------------------------------
     Hero Starlight Particle Canvas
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
      height = canvas.height = parent ? parent.clientHeight : 650;
      const count = Math.min(48, Math.max(18, Math.floor(width / 28)));
      particles = Array.from({ length: count }, () => ({
        x: Math.random() * width,
        y: Math.random() * height,
        r: Math.random() * 2.1 + 0.8,
        vx: (Math.random() - 0.5) * 0.28,
        vy: -Math.random() * 0.35 - 0.12,
        alpha: Math.random() * 0.55 + 0.2,
        gold: Math.random() > 0.42,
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
          : `rgba(34, 197, 94, ${p.alpha * 0.85})`;
        ctx.fill();
      }
      requestAnimationFrame(draw);
    };

    resize();
    window.addEventListener('resize', resize);
    requestAnimationFrame(draw);
  }

  /* ------------------------------------------------------------------------
     Scroll Reveal, Navbar & Download Toast
     ------------------------------------------------------------------------ */
  function initUIEffects() {
    // Navbar scroll state
    const navbar = document.getElementById('navbar');
    const onScroll = () => {
      if (navbar) {
        navbar.classList.toggle('scrolled', window.scrollY > 18);
      }
    };
    onScroll();
    window.addEventListener('scroll', onScroll, { passive: true });

    // Mobile drawer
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

    // Scroll reveal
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
        { threshold: 0.12 }
      );
      reveals.forEach((el) => observer.observe(el));
    } else {
      reveals.forEach((el) => el.classList.add('is-visible'));
    }

    // Download toast feedback
    const toast = document.getElementById('download-toast');
    const toastMsg = document.getElementById('toast-msg');
    let toastTimer = null;

    document.querySelectorAll('[data-download-trigger="true"]').forEach((btn) => {
      btn.addEventListener('click', () => {
        if (!toast) return;
        const version = document.getElementById('stat-version')?.textContent || 'v0.1.0-beta';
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

  /* ------------------------------------------------------------------------
     Boot
     ------------------------------------------------------------------------ */
  document.addEventListener('DOMContentLoaded', () => {
    initThemeSwitcher();
    initPhoneMockup();
    initParticles();
    initUIEffects();
    syncGitHubReleases();
  });
})();
