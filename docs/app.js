/* ==========================================================================
   Nurra Official Website Script — Material 3 Expressive
   Real-Time Prayer Times (myQuran API v2), Hijri Calendar, Location Picker,
   Adzan Popup & Notifications, and Stable GitHub Releases Sync (v1.0.10)
   Created by bayyzaid
   ========================================================================== */

(() => {
  'use strict';

  /* ------------------------------------------------------------------------
     1. Constants & Storage Keys
     ------------------------------------------------------------------------ */
  const GITHUB_OWNER = 'Ubayzaid';
  const GITHUB_REPO = 'Nurra';
  const RELEASES_API = `https://api.github.com/repos/${GITHUB_OWNER}/${GITHUB_REPO}/releases`;
  const USER_API = `https://api.github.com/users/${GITHUB_OWNER}`;

  const MYQURAN_BASE = 'https://api.myquran.com/v2';
  const REVERSE_GEO_API = 'https://api.bigdatacloud.net/data/reverse-geocode-client';

  const STORAGE_KEYS = {
    theme: 'nurra_web_theme_v2',
    location: 'nurra_selected_location_v1',
    prayerCache: 'nurra_prayer_cache_v1',
    hijriCache: 'nurra_hijri_cache_v1',
    hijriMonthCache: 'nurra_hijri_month_cache_v1',
    hijriAdj: 'nurra_hijri_adj_v1',
    adzanShown: 'nurra_adzan_shown_v1',
    adzanSound: 'nurra_adzan_sound_v1',
  };

  // Exact fallback matching Nurra v1.0.10 Stable Release
  const FALLBACK_RELEASE = {
    tag_name: 'v1.0.10',
    name: 'Nurra v1.0.10 — Stable Release',
    published_at: '2026-12-15T22:55:51Z',
    html_url: 'https://github.com/Ubayzaid/Nurra/releases/tag/v1.0.10',
    prerelease: false,
    draft: false,
    assets: [
      {
        name: 'Nurra.v1.0.10.apk',
        size: 9093080,
        download_count: 7,
        browser_download_url:
          'https://github.com/Ubayzaid/Nurra/releases/download/v1.0.10/Nurra.v1.0.10.apk',
      },
    ],
    body: `# Nurra v1.0.10 — Stable Release

Alhamdulillah, Nurra kini resmi memasuki rilis stabil! 🎉

Versi ini membawa penyempurnaan antarmuka, pengalaman penggunaan, informasi aplikasi, serta peningkatan pada beberapa bagian agar Nurra semakin nyaman digunakan sehari-hari.

### ✨ Fitur dan Penyempurnaan
- **Kalender Hijriah**: Penyempurnaan tampilan kalender, navigasi bulan sebelumnya & berikutnya, penanda tanggal hari ini & dipilih, serta informasi hari-hari penting Islam.
- **Tentang Nurra**: Penyusunan ulang halaman Tentang Nurra, menu Repository & Website, halaman Pengembang, Sumber Data, dan Lisensi Terbuka.
- **Tampilan dan Pengalaman Pengguna**: Konsistensi Material 3 Expressive, peningkatan navigasi antarhalaman, dan penyempurnaan tata letak di berbagai ukuran layar.
- **Pembaruan Aplikasi**: Penyesuaian informasi rilis agar sesuai dengan versi stabil v1.0.10 (Version Code 10).`,
  };

  const PRAYER_DEFS = [
    { key: 'imsak', label: 'Imsak', icon: '🌙', isAdzanPrayer: false },
    { key: 'subuh', label: 'Subuh', icon: '🌄', isAdzanPrayer: true },
    { key: 'terbit', label: 'Terbit', icon: '🌅', isAdzanPrayer: false },
    { key: 'dzuhur', label: 'Dzuhur', icon: '☀️', isAdzanPrayer: true },
    { key: 'ashar', label: 'Ashar', icon: '🌤️', isAdzanPrayer: true },
    { key: 'maghrib', label: 'Maghrib', icon: '🌇', isAdzanPrayer: true },
    { key: 'isya', label: 'Isya', icon: '🌌', isAdzanPrayer: true },
  ];

  const HIJRI_MONTHS_ID = [
    'Muharram', 'Safar', 'Rabiul Awal', 'Rabiul Akhir',
    'Jumadil Awal', 'Jumadil Akhir', 'Rajab', "Sya'ban",
    'Ramadan', 'Syawal', "Dzulqa'dah", 'Dzulhijjah',
  ];

  const MASEHI_MONTHS_ID = [
    'Januari', 'Februari', 'Maret', 'April', 'Mei', 'Juni',
    'Juli', 'Agustus', 'September', 'Oktober', 'November', 'Desember',
  ];

  const DEFAULT_CITY_BY_TZ = {
    'Asia/Jakarta': { id: '1301', lokasi: 'KOTA JAKARTA', daerah: 'DKI JAKARTA', timezoneId: 'Asia/Jakarta' },
    'Asia/Makassar': { id: '2622', lokasi: 'KOTA MAKASSAR', daerah: 'SULAWESI SELATAN', timezoneId: 'Asia/Makassar' },
    'Asia/Jayapura': { id: '3329', lokasi: 'KOTA JAYAPURA', daerah: 'PAPUA', timezoneId: 'Asia/Jayapura' },
  };

  /* ------------------------------------------------------------------------
     2. Application State & Cleanup Registry
     ------------------------------------------------------------------------ */
  const state = {
    location: null,
    todayIso: null,
    tomorrowIso: null,
    todaySchedule: null,
    tomorrowSchedule: null,
    scheduleStatus: 'loading', // 'loading' | 'live' | 'cached' | 'error'
    scheduleErrorMsg: '',
    lastUpdatedAt: null,
    hijriAdj: 0,
    todayHijri: null,
    selectedDateIso: null,
    selectedHijri: null,
    calendarYear: 2026,
    calendarMonth: 12,
    soundEnabled: false,
    adzanModalOpen: false,
    lastFocusEl: null,
  };

  const cleanupCallbacks = [];
  const inflightRequests = new Map();
  let searchDebounceTimer = null;
  let audioCtx = null;

  /* ------------------------------------------------------------------------
     3. Safe Storage & Formatting Utilities
     ------------------------------------------------------------------------ */
  function readStorage(key, fallback = null) {
    try {
      const raw = localStorage.getItem(key);
      return raw ? JSON.parse(raw) : fallback;
    } catch {
      return fallback;
    }
  }

  function writeStorage(key, value) {
    try {
      localStorage.setItem(key, JSON.stringify(value));
    } catch {
      // Ignore quota / private browsing errors
    }
  }

  function pad2(num) {
    return String(num).padStart(2, '0');
  }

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
    return `${(bytes / (1024 * 1024)).toFixed(2)} MB`;
  }

  function formatIndoDateFromIso(isoDate) {
    const [y, m, d] = isoDate.split('-').map(Number);
    const dt = new Date(Date.UTC(y, m - 1, d, 12, 0, 0));
    return new Intl.DateTimeFormat('id-ID', {
      weekday: 'long',
      day: 'numeric',
      month: 'long',
      year: 'numeric',
      timeZone: 'UTC',
    }).format(dt);
  }

  function formatIndoTimestamp(isoStr) {
    try {
      return new Intl.DateTimeFormat('id-ID', {
        day: 'numeric',
        month: 'long',
        year: 'numeric',
      }).format(new Date(isoStr));
    } catch {
      return '16 Desember 2026';
    }
  }

  function shiftIsoDate(isoDate, deltaDays) {
    const [y, m, d] = isoDate.split('-').map(Number);
    const dt = new Date(Date.UTC(y, m - 1, d + deltaDays, 12, 0, 0));
    return `${dt.getUTCFullYear()}-${pad2(dt.getUTCMonth() + 1)}-${pad2(dt.getUTCDate())}`;
  }

  /* ------------------------------------------------------------------------
     4. Timezone Resolution & City Local Clock
     ------------------------------------------------------------------------ */
  function getTimezoneShortLabel(tzId) {
    if (tzId === 'Asia/Makassar') return { code: 'WITA', utc: 'UTC+8' };
    if (tzId === 'Asia/Jayapura') return { code: 'WIT', utc: 'UTC+9' };
    return { code: 'WIB', utc: 'UTC+7' };
  }

  function resolveTimezone({ daerah = '', cityId = '', longitude = null } = {}) {
    const prov = String(daerah).toUpperCase();
    if (prov) {
      if (prov.includes('PAPUA') || prov.includes('MALUKU')) return 'Asia/Jayapura';
      if (
        prov.includes('BALI') ||
        prov.includes('NUSA TENGGARA') ||
        prov.includes('KALIMANTAN SELATAN') ||
        prov.includes('KALIMANTAN TIMUR') ||
        prov.includes('KALIMANTAN UTARA') ||
        prov.includes('SULAWESI') ||
        prov.includes('GORONTALO')
      ) {
        return 'Asia/Makassar';
      }
      return 'Asia/Jakarta';
    }

    const prefix = String(cityId).slice(0, 2);
    if (['31', '32', '33', '34'].includes(prefix)) return 'Asia/Jayapura';
    if (['17', '18', '19', '21', '23', '24', '25', '26', '27', '28', '29', '30'].includes(prefix)) {
      return 'Asia/Makassar';
    }
    if (prefix) return 'Asia/Jakarta';

    if (typeof longitude === 'number' && !Number.isNaN(longitude)) {
      if (longitude >= 125.0) return 'Asia/Jayapura';
      if (longitude >= 115.0) return 'Asia/Makassar';
      return 'Asia/Jakarta';
    }

    return 'Asia/Jakarta';
  }

  function getZonedNowParts(tzId) {
    const now = new Date();
    const parts = new Intl.DateTimeFormat('en-CA', {
      timeZone: tzId,
      year: 'numeric',
      month: '2-digit',
      day: '2-digit',
      hour: '2-digit',
      minute: '2-digit',
      second: '2-digit',
      hour12: false,
    }).formatToParts(now);

    const map = {};
    for (const p of parts) {
      if (p.type !== 'literal') map[p.type] = p.value;
    }

    const hour = Number(map.hour === '24' ? '0' : map.hour);
    const minute = Number(map.minute);
    const second = Number(map.second);
    const isoDate = `${map.year}-${map.month}-${map.day}`;

    return {
      year: Number(map.year),
      month: Number(map.month),
      day: Number(map.day),
      hour,
      minute,
      second,
      isoDate,
      hhmm: `${pad2(hour)}:${pad2(minute)}`,
      hhmmss: `${pad2(hour)}:${pad2(minute)}:${pad2(second)}`,
      secondsSinceMidnight: hour * 3600 + minute * 60 + second,
    };
  }

  function parseTimeToSeconds(hhmm) {
    if (typeof hhmm !== 'string') return null;
    const match = hhmm.trim().match(/^(\d{1,2}):(\d{2})$/);
    if (!match) return null;
    const h = Number(match[1]);
    const m = Number(match[2]);
    if (h < 0 || h > 23 || m < 0 || m > 59) return null;
    return h * 3600 + m * 60;
  }

  function formatCountdownHHMMSS(totalSeconds) {
    const safe = Math.max(0, Math.floor(totalSeconds));
    const h = Math.floor(safe / 3600);
    const m = Math.floor((safe % 3600) / 60);
    const s = safe % 60;
    return `${pad2(h)}:${pad2(m)}:${pad2(s)}`;
  }

  function formatRemainingReadable(totalSeconds) {
    const safe = Math.max(0, Math.floor(totalSeconds));
    const h = Math.floor(safe / 3600);
    const m = Math.floor((safe % 3600) / 60);
    const s = safe % 60;
    if (h > 0) return `${h} jam ${m} menit lagi`;
    if (m > 0) return `${m} menit ${s} detik lagi`;
    return `${s} detik lagi`;
  }

  /* ------------------------------------------------------------------------
     5. Islamic Events Lookup (Matched to Nurra Android HijriCalendarUtils.kt)
     ------------------------------------------------------------------------ */
  function getIslamicEvent(hMonth, hDay) {
    const m = Number(hMonth);
    const d = Number(hDay);
    if (!m || !d) return null;

    if (m === 1 && d === 1) {
      return {
        title: 'Tahun Baru Islam (1 Muharram)',
        desc: 'Awal tahun baru penanggalan Hijriah Islam. Momen refleksi dan hijrah menuju kebaikan.',
      };
    }
    if (m === 1 && d === 9) {
      return {
        title: "Puasa Tasu'a (9 Muharram)",
        desc: 'Puasa sunnah di bulan Muharram menjelang hari Asyura.',
      };
    }
    if (m === 1 && d === 10) {
      return {
        title: 'Puasa Asyura (10 Muharram)',
        desc: 'Puasa sunnah di bulan Muharram yang dianjurkan Rasulullah SAW.',
      };
    }
    if (m === 3 && d === 12) {
      return {
        title: 'Maulid Nabi Muhammad SAW (12 Rabiul Awal)',
        desc: 'Peringatan hari kelahiran Baginda Rasulullah Muhammad SAW.',
      };
    }
    if (m === 7 && d === 27) {
      return {
        title: 'Isra Mikraj Nabi Muhammad SAW (27 Rajab)',
        desc: 'Perjalanan agung Rasulullah SAW menerima perintah salat lima waktu.',
      };
    }
    if (m === 8 && d === 15) {
      return {
        title: "Nisfu Sya'ban (15 Sya'ban)",
        desc: "Pertengahan bulan Sya'ban menuju persiapan menyambut bulan suci Ramadan.",
      };
    }
    if (m === 9 && d === 1) {
      return {
        title: 'Awal Ramadan (1 Ramadan)',
        desc: 'Hari pertama ibadah puasa wajib bulan suci Ramadan.',
      };
    }
    if (m === 9 && d === 17) {
      return {
        title: "Nuzulul Qur'an (17 Ramadan)",
        desc: "Peringatan malam turunnya wahyu Al-Qur'anul Karim kepada Nabi Muhammad SAW.",
      };
    }
    if (m === 9 && d >= 21 && d <= 29 && d % 2 === 1) {
      return {
        title: 'Malam Ganjil 10 Akhir Ramadan (Lailatul Qadar)',
        desc: 'Malam-malam mulia di 10 hari terakhir Ramadan yang lebih baik dari seribu bulan.',
      };
    }
    if (m === 10 && d === 1) {
      return {
        title: 'Hari Raya Idul Fitri (1 Syawal)',
        desc: 'Hari kemenangan umat Islam setelah sebulan penuh berpuasa Ramadan.',
      };
    }
    if (m === 12 && d === 9) {
      return {
        title: 'Puasa Sunnah Arafah (9 Dzulhijjah)',
        desc: 'Puasa sunnah yang sangat dianjurkan bagi yang tidak sedang berhaji.',
      };
    }
    if (m === 12 && d === 10) {
      return {
        title: 'Hari Raya Idul Adha (10 Dzulhijjah)',
        desc: 'Hari Raya Kurban memperingati ketakwaan Nabi Ibrahim AS dan Nabi Ismail AS.',
      };
    }
    if (m === 12 && d >= 11 && d <= 13) {
      return {
        title: 'Hari Tasyrik (11–13 Dzulhijjah)',
        desc: 'Hari-hari berzikir dan menyembelih hewan kurban (diharamkan berpuasa).',
      };
    }
    return null;
  }

  /* ------------------------------------------------------------------------
     6. Network & myQuran API v2 Layer (Validated, Deduplicated & Cached)
     ------------------------------------------------------------------------ */
  async function fetchJsonSafe(url, { timeoutMs = 18000, retries = 1 } = {}) {
    if (inflightRequests.has(url)) {
      return inflightRequests.get(url);
    }

    const attemptFetch = async (attemptLeft) => {
      const controller = new AbortController();
      const timer = setTimeout(() => controller.abort(), timeoutMs);

      try {
        const res = await fetch(url, {
          signal: controller.signal,
          headers: { Accept: 'application/json' },
        });

        if (res.status === 429) {
          throw new Error('Batas permintaan API tercapai (HTTP 429). Silakan tunggu sebentar lalu coba lagi.');
        }
        if (!res.ok) {
          throw new Error(`Permintaan gagal dengan kode HTTP ${res.status}.`);
        }

        let json;
        try {
          json = await res.json();
        } catch {
          throw new Error('Respons server bukan JSON yang valid.');
        }

        if (!json || typeof json !== 'object') {
          throw new Error('Struktur respons server tidak valid.');
        }

        return json;
      } catch (err) {
        if (err && err.name === 'AbortError') {
          if (attemptLeft > 0) {
            await new Promise((r) => setTimeout(r, 450));
            return attemptFetch(attemptLeft - 1);
          }
          throw new Error('Koneksi ke server myQuran habis waktu (timeout). Periksa internet Anda.');
        }
        if (typeof navigator !== 'undefined' && navigator.onLine === false) {
          throw new Error('Perangkat sedang offline. Menampilkan data tersimpan jika tersedia.');
        }
        throw err instanceof Error ? err : new Error('Gagal terhubung ke server API.');
      } finally {
        clearTimeout(timer);
      }
    };

    const promise = attemptFetch(retries).finally(() => {
      inflightRequests.delete(url);
    });

    inflightRequests.set(url, promise);
    return promise;
  }

  async function apiSearchCities(keyword) {
    const clean = keyword.trim();
    if (clean.length < 2) return [];
    const url = `${MYQURAN_BASE}/sholat/kota/cari/${encodeURIComponent(clean)}`;
    const json = await fetchJsonSafe(url);
    if (json.status !== true || !Array.isArray(json.data)) {
      if (json.status === false && String(json.message || '').toLowerCase().includes('not found')) {
        return [];
      }
      throw new Error(json.message || 'Data pencarian kota tidak valid.');
    }
    return json.data.filter((item) => item && item.id && item.lokasi);
  }

  function validatePrayerJadwal(jadwal) {
    if (!jadwal || typeof jadwal !== 'object') return false;
    return PRAYER_DEFS.every((def) => Boolean(parseTimeToSeconds(jadwal[def.key])));
  }

  async function apiGetPrayerSchedule(cityId, isoDate, { forceRefresh = false } = {}) {
    const [year, month, day] = isoDate.split('-');
    const url = `${MYQURAN_BASE}/sholat/jadwal/${encodeURIComponent(cityId)}/${year}/${month}/${day}`;
    const cacheMap = readStorage(STORAGE_KEYS.prayerCache, {});
    const cacheKey = `${cityId}_${isoDate}`;
    const cachedEntry = cacheMap[cacheKey] || null;

    // If today's fresh cache was fetched within last 6 hours, reuse without redundant calls
    if (!forceRefresh && cachedEntry && cachedEntry.fetchedAt && Date.now() - cachedEntry.fetchedAt < 6 * 3600 * 1000) {
      return { source: 'live-cache', payload: cachedEntry.payload, fetchedAt: cachedEntry.fetchedAt };
    }

    try {
      const json = await fetchJsonSafe(url);
      if (json.status !== true || !json.data || !validatePrayerJadwal(json.data.jadwal)) {
        throw new Error(json.message || 'Format jadwal salat dari myQuran tidak lengkap.');
      }

      const payload = {
        id: String(json.data.id || cityId),
        lokasi: json.data.lokasi || '',
        daerah: json.data.daerah || '',
        jadwal: json.data.jadwal,
      };
      const fetchedAt = Date.now();

      // Keep cache compact (max 14 entries)
      const keys = Object.keys(cacheMap);
      if (keys.length > 14) {
        keys.sort((a, b) => (cacheMap[a].fetchedAt || 0) - (cacheMap[b].fetchedAt || 0));
        keys.slice(0, keys.length - 12).forEach((k) => delete cacheMap[k]);
      }
      cacheMap[cacheKey] = { payload, fetchedAt };
      writeStorage(STORAGE_KEYS.prayerCache, cacheMap);

      return { source: 'live', payload, fetchedAt };
    } catch (err) {
      if (cachedEntry && cachedEntry.payload && validatePrayerJadwal(cachedEntry.payload.jadwal)) {
        return {
          source: 'offline-cache',
          payload: cachedEntry.payload,
          fetchedAt: cachedEntry.fetchedAt,
          errorMessage: err.message,
        };
      }
      throw err;
    }
  }

  function parseHijriPayload(json) {
    if (!json || json.status !== true || !json.data || !Array.isArray(json.data.date) || !Array.isArray(json.data.num)) {
      throw new Error('Format tanggal Hijriah dari myQuran tidak valid.');
    }
    const [dayName, hijriFormatted, masehiFormatted] = json.data.date;
    const [, gDay, gMonth, gYear, hDay, hMonth, hYear] = json.data.num.map(Number);
    if (!hDay || !hMonth || !hYear) {
      throw new Error('Angka tanggal Hijriah tidak valid.');
    }
    const monthName = HIJRI_MONTHS_ID[hMonth - 1] || '';
    return {
      dayName,
      hijriFormatted,
      masehiFormatted,
      gDay,
      gMonth,
      gYear,
      hDay,
      hMonth,
      hYear,
      monthName,
    };
  }

  async function apiGetHijriDate(isoDate, adj = 0, { forceRefresh = false } = {}) {
    const cacheMap = readStorage(STORAGE_KEYS.hijriCache, {});
    const cacheKey = `${isoDate}_adj${adj}`;
    if (!forceRefresh && cacheMap[cacheKey] && cacheMap[cacheKey].hDay) {
      return { source: 'cache', data: cacheMap[cacheKey] };
    }

    const url = `${MYQURAN_BASE}/cal/hijr/${isoDate}?adj=${encodeURIComponent(adj)}`;
    try {
      const json = await fetchJsonSafe(url);
      const parsed = parseHijriPayload(json);

      const keys = Object.keys(cacheMap);
      if (keys.length > 60) {
        keys.slice(0, keys.length - 45).forEach((k) => delete cacheMap[k]);
      }
      cacheMap[cacheKey] = parsed;
      writeStorage(STORAGE_KEYS.hijriCache, cacheMap);
      return { source: 'live', data: parsed };
    } catch (err) {
      if (cacheMap[cacheKey]) {
        return { source: 'offline-cache', data: cacheMap[cacheKey], errorMessage: err.message };
      }
      throw err;
    }
  }

  /**
   * Reconstructs the exact Hijri date for every Gregorian day in (year, month)
   * using at most 3 verified myQuran API calls (day 1, lastDay, and 1 boundary probe
   * if the Hijri month rolls over mid-month). Cached permanently per YYYY-MM + adj.
   */
  async function apiGetMonthHijriMap(year, month, adj) {
    const monthKey = `${year}-${pad2(month)}_adj${adj}`;
    const monthCache = readStorage(STORAGE_KEYS.hijriMonthCache, {});
    if (monthCache[monthKey] && Array.isArray(monthCache[monthKey].days)) {
      return { source: 'cache', days: monthCache[monthKey].days };
    }

    const daysInMonth = new Date(year, month, 0).getDate();
    const firstIso = `${year}-${pad2(month)}-01`;
    const lastIso = `${year}-${pad2(month)}-${pad2(daysInMonth)}`;

    const firstRes = await apiGetHijriDate(firstIso, adj);
    const lastRes = await apiGetHijriDate(lastIso, adj);
    const firstH = firstRes.data;
    const lastH = lastRes.data;

    let boundaryDay = null; // 1-based Gregorian day where hMonth switches to next month
    let outgoingMonthDays = 30;

    if (firstH.hMonth !== lastH.hMonth) {
      const probeGDay = 1 + (30 - firstH.hDay);
      if (probeGDay >= 2 && probeGDay <= daysInMonth) {
        const probeIso = `${year}-${pad2(month)}-${pad2(probeGDay)}`;
        const probeRes = await apiGetHijriDate(probeIso, adj);
        if (probeRes.data.hMonth !== firstH.hMonth) {
          outgoingMonthDays = 29;
          boundaryDay = probeGDay;
        } else {
          outgoingMonthDays = 30;
          boundaryDay = probeGDay + 1;
        }
      }
    }

    const days = [];
    for (let gDay = 1; gDay <= daysInMonth; gDay++) {
      let hDay;
      let hMonth;
      let hYear;

      if (!boundaryDay || gDay < boundaryDay) {
        hDay = firstH.hDay + (gDay - 1);
        hMonth = firstH.hMonth;
        hYear = firstH.hYear;
      } else {
        const deltaAfterBoundary = gDay - boundaryDay;
        if (deltaAfterBoundary < lastH.hDay) {
          hDay = 1 + deltaAfterBoundary;
          hMonth = lastH.hMonth;
          hYear = lastH.hYear;
        } else {
          hDay = 1 + (deltaAfterBoundary - lastH.hDay);
          hMonth = (lastH.hMonth % 12) + 1;
          hYear = lastH.hMonth === 12 ? lastH.hYear + 1 : lastH.hYear;
        }
      }

      days.push({
        iso: `${year}-${pad2(month)}-${pad2(gDay)}`,
        gDay,
        hDay,
        hMonth,
        hYear,
        hMonthName: HIJRI_MONTHS_ID[hMonth - 1] || '',
        event: getIslamicEvent(hMonth, hDay),
        outgoingMonthDays,
      });
    }

    const keys = Object.keys(monthCache);
    if (keys.length > 18) {
      keys.slice(0, keys.length - 12).forEach((k) => delete monthCache[k]);
    }
    monthCache[monthKey] = { days };
    writeStorage(STORAGE_KEYS.hijriMonthCache, monthCache);

    return { source: 'live', days };
  }

  /* ------------------------------------------------------------------------
     7. Location Selection, Geolocation & Reverse Geocoding
     ------------------------------------------------------------------------ */
  function getInitialLocation() {
    const saved = readStorage(STORAGE_KEYS.location);
    if (saved && saved.id && saved.lokasi && saved.timezoneId) {
      return saved;
    }
    const browserTz = Intl.DateTimeFormat().resolvedOptions().timeZone || 'Asia/Jakarta';
    const base = DEFAULT_CITY_BY_TZ[browserTz] || DEFAULT_CITY_BY_TZ['Asia/Jakarta'];
    return {
      ...base,
      source: 'AUTO_TZ',
    };
  }

  function normalizeCityKeyword(rawName) {
    return String(rawName || '')
      .toUpperCase()
      .replace(/\bKOTA\b/g, '')
      .replace(/\bKABUPATEN\b/g, '')
      .replace(/\bKAB\.\b/g, '')
      .replace(/\bADMINISTRASI\b/g, '')
      .trim();
  }

  async function matchReverseGeoToMyQuranCity(geoData) {
    const candidates = [
      geoData.city,
      geoData.locality,
      geoData.principalSubdivision,
    ].filter(Boolean);

    // Inspect Indonesian administrative hierarchy returned by BigDataCloud if present
    if (geoData.localityInfo && Array.isArray(geoData.localityInfo.administrative)) {
      const admins = [...geoData.localityInfo.administrative]
        .sort((a, b) => (b.adminLevel || 0) - (a.adminLevel || 0))
        .map((a) => a.name)
        .filter(Boolean);
      candidates.push(...admins);
    }

    const tried = new Set();
    for (const raw of candidates) {
      const cleaned = normalizeCityKeyword(raw);
      if (!cleaned || cleaned === 'INDONESIA' || cleaned === 'JAWA' || tried.has(cleaned)) continue;
      tried.add(cleaned);

      try {
        const list = await apiSearchCities(cleaned);
        if (list.length > 0) {
          const preferKota = list.find((c) => c.lokasi.toUpperCase().includes(`KOTA ${cleaned}`));
          const preferKab = list.find((c) => c.lokasi.toUpperCase().includes(`KAB. ${cleaned}`));
          return preferKota || preferKab || list[0];
        }
      } catch {
        // Continue trying next candidate keyword
      }
    }
    return null;
  }

  async function selectCityAndRefresh(cityObj, source = 'MANUAL', coords = null) {
    const tzId = resolveTimezone({
      daerah: cityObj.daerah || '',
      cityId: cityObj.id,
      longitude: coords ? coords.longitude : null,
    });

    state.location = {
      id: String(cityObj.id),
      lokasi: cityObj.lokasi,
      daerah: cityObj.daerah || '',
      timezoneId: tzId,
      source,
    };

    writeStorage(STORAGE_KEYS.location, state.location);
    renderLocationHeader();
    await loadAllDashboardData({ forceScheduleRefresh: true });
  }

  function renderLocationHeader() {
    const loc = state.location;
    if (!loc) return;
    const tzMeta = getTimezoneShortLabel(loc.timezoneId);

    const cityEl = document.getElementById('dash-city-name');
    const tzEl = document.getElementById('dash-tz-pill');
    const regionEl = document.getElementById('dash-region-info');
    const mockLocEl = document.getElementById('mock-location-label');
    const mockTzEl = document.getElementById('mock-tz-badge');

    if (cityEl) cityEl.textContent = loc.lokasi;
    if (tzEl) tzEl.textContent = `${tzMeta.code} (${tzMeta.utc})`;

    if (regionEl) {
      const originLabel =
        loc.source === 'GPS'
          ? 'Terdeteksi dari GPS Anda'
          : loc.source === 'MANUAL'
          ? 'Pilihan kota tersimpan'
          : 'Lokasi awal sesuai zona waktu browser (dapat diubah)';
      regionEl.textContent = loc.daerah ? `${loc.daerah} • ${originLabel}` : originLabel;
    }

    if (mockLocEl) mockLocEl.textContent = `${loc.lokasi} • myQuran`;
    if (mockTzEl) mockTzEl.textContent = tzMeta.code;
  }

  function setLocationFeedback(message, isError = false) {
    const el = document.getElementById('location-feedback');
    if (!el) return;
    el.textContent = message;
    el.classList.toggle('error', Boolean(isError));
  }

  function renderCitySearchResults(cities) {
    const container = document.getElementById('city-results-list');
    if (!container) return;

    if (!cities || cities.length === 0) {
      container.innerHTML = '';
      return;
    }

    container.innerHTML = cities
      .slice(0, 24)
      .map((city) => {
        const isCurrent = state.location && String(state.location.id) === String(city.id);
        const tz = getTimezoneShortLabel(resolveTimezone({ cityId: city.id })).code;
        return `<button type="button" class="city-result-btn ${isCurrent ? 'active' : ''}" data-city-id="${escapeHtml(city.id)}" data-city-name="${escapeHtml(city.lokasi)}">
          <span>${escapeHtml(city.lokasi)}</span>
          <small>${tz}</small>
        </button>`;
      })
      .join('');

    container.querySelectorAll('.city-result-btn').forEach((btn) => {
      btn.addEventListener('click', async () => {
        const id = btn.dataset.cityId;
        const lokasi = btn.dataset.cityName;
        const panel = document.getElementById('location-picker-panel');
        const toggleBtn = document.getElementById('btn-toggle-location-panel');
        if (panel) panel.hidden = true;
        if (toggleBtn) toggleBtn.setAttribute('aria-expanded', 'false');
        setLocationFeedback(`Lokasi diubah ke ${lokasi}.`);
        await selectCityAndRefresh({ id, lokasi, daerah: '' }, 'MANUAL');
      });
    });
  }

  async function handleCitySearch(keyword) {
    const clean = keyword.trim();
    if (clean.length < 2) {
      setLocationFeedback('Ketik minimal 2 huruf nama kota atau kabupaten.');
      renderCitySearchResults([]);
      return;
    }

    setLocationFeedback(`Mencari "${clean}" di database myQuran...`);
    try {
      const results = await apiSearchCities(clean);
      if (results.length === 0) {
        setLocationFeedback(`Tidak ditemukan kota/kabupaten dengan kata kunci "${clean}".`, true);
        renderCitySearchResults([]);
      } else {
        setLocationFeedback(`Ditemukan ${results.length} lokasi. Pilih salah satu:`);
        renderCitySearchResults(results);
      }
    } catch (err) {
      setLocationFeedback(err.message || 'Gagal mencari kota.', true);
      renderCitySearchResults([]);
    }
  }

  function handleUseMyLocation() {
    const gpsBtn = document.getElementById('btn-use-gps');
    const panel = document.getElementById('location-picker-panel');
    const toggleBtn = document.getElementById('btn-toggle-location-panel');

    if (!('geolocation' in navigator)) {
      if (panel) panel.hidden = false;
      if (toggleBtn) toggleBtn.setAttribute('aria-expanded', 'true');
      setLocationFeedback('Browser Anda tidak mendukung Geolocation. Silakan cari kota secara manual.', true);
      return;
    }

    if (gpsBtn) gpsBtn.disabled = true;
    setLocationFeedback('Meminta izin akses lokasi perangkat...');
    updateApiStatusBadge('loading', 'Mendeteksi lokasi perangkat...');

    navigator.geolocation.getCurrentPosition(
      async (pos) => {
        try {
          const { latitude, longitude } = pos.coords;
          const geoUrl = `${REVERSE_GEO_API}?latitude=${encodeURIComponent(latitude)}&longitude=${encodeURIComponent(longitude)}&localityLanguage=id`;
          const geoRes = await fetch(geoUrl, { headers: { Accept: 'application/json' } });
          if (!geoRes.ok) {
            throw new Error(`Reverse geocoding gagal (HTTP ${geoRes.status}).`);
          }
          const geoData = await geoRes.json();
          if (geoData.countryCode && geoData.countryCode !== 'ID') {
            throw new Error('Lokasi GPS berada di luar Indonesia. Silakan pilih kota Indonesia secara manual.');
          }

          const matchedCity = await matchReverseGeoToMyQuranCity(geoData);
          if (!matchedCity) {
            throw new Error(`Wilayah "${geoData.city || geoData.locality || 'tidak dikenal'}" belum cocok otomatis. Silakan cari manual.`);
          }

          setLocationFeedback(`Lokasi GPS ditemukan: ${matchedCity.lokasi}`);
          await selectCityAndRefresh(matchedCity, 'GPS', { latitude, longitude });
        } catch (err) {
          if (panel) panel.hidden = false;
          if (toggleBtn) toggleBtn.setAttribute('aria-expanded', 'true');
          setLocationFeedback(err.message || 'Gagal mencocokkan lokasi GPS.', true);
          updateApiStatusBadge(state.todaySchedule ? 'live' : 'error', err.message);
        } finally {
          if (gpsBtn) gpsBtn.disabled = false;
        }
      },
      (geoErr) => {
        if (gpsBtn) gpsBtn.disabled = false;
        if (panel) panel.hidden = false;
        if (toggleBtn) toggleBtn.setAttribute('aria-expanded', 'true');

        let msg = 'Izin lokasi ditolak. Silakan cari dan pilih kota/kabupaten Anda secara manual di bawah.';
        if (geoErr && geoErr.code === geoErr.POSITION_UNAVAILABLE) {
          msg = 'Sinyal lokasi tidak tersedia. Silakan cari kota Anda secara manual.';
        } else if (geoErr && geoErr.code === geoErr.TIMEOUT) {
          msg = 'Permintaan lokasi habis waktu. Silakan coba lagi atau cari kota secara manual.';
        }
        setLocationFeedback(msg, true);
        updateApiStatusBadge(state.todaySchedule ? 'live' : 'error', msg);
      },
      { enableHighAccuracy: false, timeout: 10000, maximumAge: 300000 }
    );
  }

  /* ------------------------------------------------------------------------
     8. Prayer Schedule & Real-Time Countdown Engine
     ------------------------------------------------------------------------ */
  function updateApiStatusBadge(mode, text) {
    const badge = document.getElementById('api-status-badge');
    const updatedEl = document.getElementById('api-last-updated');

    if (badge) {
      badge.className = `status-badge ${mode}`;
      if (mode === 'live') badge.textContent = 'Live • myQuran API v2';
      else if (mode === 'cached') badge.textContent = 'Data Tersimpan (Cache/Offline)';
      else if (mode === 'loading') badge.textContent = 'Memuat myQuran API v2...';
      else badge.textContent = 'Gagal Memuat Data';
    }

    if (updatedEl && text) {
      updatedEl.textContent = text;
    }
  }

  function renderPrayerError(message) {
    const listEl = document.getElementById('dashboard-prayer-list');
    const nextNameEl = document.getElementById('next-prayer-name');
    const nextRemEl = document.getElementById('next-prayer-remaining');
    const nextCountdownEl = document.getElementById('next-prayer-countdown');
    const nextClockEl = document.getElementById('next-prayer-clock');
    const mockRows = document.getElementById('mock-prayer-rows');

    if (nextNameEl) nextNameEl.textContent = 'Data Tidak Tersedia';
    if (nextRemEl) nextRemEl.textContent = message;
    if (nextCountdownEl) nextCountdownEl.textContent = '--:--:--';
    if (nextClockEl) nextClockEl.textContent = '--:--';

    if (listEl) {
      listEl.innerHTML = `<div class="prayer-error-box">
        <p>${escapeHtml(message)}</p>
        <button type="button" class="m3-btn-tonal-sm" id="inline-retry-btn">Coba Lagi</button>
      </div>`;
      const inlineBtn = document.getElementById('inline-retry-btn');
      if (inlineBtn) {
        inlineBtn.addEventListener('click', () => loadAllDashboardData({ forceScheduleRefresh: true }));
      }
    }

    if (mockRows) {
      mockRows.innerHTML = `<div class="p-row muted"><span>Gagal memuat jadwal</span><span class="mono">--:--</span></div>`;
    }
  }

  function computeCountdownState() {
    if (!state.todaySchedule || !state.todaySchedule.jadwal || !state.location) return null;

    const tzId = state.location.timezoneId;
    const tzShort = getTimezoneShortLabel(tzId).code;
    const nowParts = getZonedNowParts(tzId);
    const nowSec = nowParts.secondsSinceMidnight;
    const jadwal = state.todaySchedule.jadwal;

    const items = PRAYER_DEFS.map((def) => {
      const timeStr = jadwal[def.key];
      const sec = parseTimeToSeconds(timeStr);
      return { ...def, timeStr, sec };
    });

    const nextIndex = items.findIndex((item) => item.sec !== null && item.sec > nowSec);

    let nextPrayer;
    let prevPrayer;
    let remainingSec;
    let elapsedPct = 0;

    if (nextIndex !== -1) {
      nextPrayer = { ...items[nextIndex], isTomorrow: false };
      prevPrayer = nextIndex > 0 ? items[nextIndex - 1] : { label: 'Tengah Malam', timeStr: '00:00', sec: 0 };
      remainingSec = nextPrayer.sec - nowSec;
      const span = Math.max(1, nextPrayer.sec - prevPrayer.sec);
      elapsedPct = Math.min(100, Math.max(0, Math.round(((nowSec - prevPrayer.sec) / span) * 100)));
    } else {
      // After Isya: point to tomorrow's Subuh from real API
      const isyaItem = items[items.length - 1];
      const tomorrowSubuhStr = state.tomorrowSchedule?.jadwal?.subuh || jadwal.subuh;
      const tomorrowSubuhSec = parseTimeToSeconds(tomorrowSubuhStr) ?? 4 * 3600 + 30 * 60;
      nextPrayer = {
        key: 'subuh',
        label: 'Subuh (Besok)',
        baseLabel: 'Subuh',
        icon: '🌄',
        timeStr: tomorrowSubuhStr,
        sec: tomorrowSubuhSec,
        isTomorrow: true,
      };
      prevPrayer = isyaItem;
      remainingSec = 86400 - nowSec + tomorrowSubuhSec;
      const span = Math.max(1, 86400 - isyaItem.sec + tomorrowSubuhSec);
      const progressed = nowSec - isyaItem.sec;
      elapsedPct = Math.min(100, Math.max(0, Math.round((progressed / span) * 100)));
    }

    return {
      tzShort,
      nowParts,
      items,
      nextIndex,
      nextPrayer,
      prevPrayer,
      remainingSec,
      elapsedPct,
    };
  }

  function renderRealTimePrayerDashboard() {
    if (!state.location) return;
    const tzId = state.location.timezoneId;
    const nowParts = getZonedNowParts(tzId);
    const tzMeta = getTimezoneShortLabel(tzId);

    // Midnight rollover check in the city's timezone
    if (state.todayIso && nowParts.isoDate !== state.todayIso) {
      state.todayIso = nowParts.isoDate;
      state.tomorrowIso = shiftIsoDate(nowParts.isoDate, 1);
      loadAllDashboardData({ forceScheduleRefresh: true });
      return;
    }

    // Update digital clock & Masehi date
    const clockEl = document.getElementById('dash-live-clock');
    const masehiEl = document.getElementById('dash-masehi-date');
    const mockClockEl = document.getElementById('mock-clock');
    if (clockEl) clockEl.textContent = `${nowParts.hhmmss} ${tzMeta.code}`;
    if (masehiEl) masehiEl.textContent = formatIndoDateFromIso(nowParts.isoDate);
    if (mockClockEl) mockClockEl.textContent = nowParts.hhmm;

    const computed = computeCountdownState();
    if (!computed) return;

    const { nextPrayer, prevPrayer, remainingSec, elapsedPct, items, nextIndex, tzShort } = computed;

    // 1. Update Next Prayer Hero Card
    const nextEyebrowEl = document.getElementById('next-prayer-eyebrow');
    const nextClockEl = document.getElementById('next-prayer-clock');
    const nextNameEl = document.getElementById('next-prayer-name');
    const nextRemEl = document.getElementById('next-prayer-remaining');
    const nextCountdownEl = document.getElementById('next-prayer-countdown');
    const progressBarEl = document.getElementById('next-prayer-progressbar');
    const progressFillEl = document.getElementById('next-prayer-progress-fill');
    const progressStartEl = document.getElementById('next-progress-start');
    const progressEndEl = document.getElementById('next-progress-end');
    const progressPctEl = document.getElementById('next-progress-percent');

    if (nextEyebrowEl) {
      nextEyebrowEl.textContent = nextPrayer.isTomorrow
        ? 'Jadwal Hari Ini Selesai • Menuju Subuh Besok'
        : 'Menuju Waktu Salat Berikutnya';
    }
    if (nextClockEl) nextClockEl.textContent = `${nextPrayer.timeStr} ${tzShort}`;
    if (nextNameEl) nextNameEl.textContent = nextPrayer.label;
    if (nextRemEl) nextRemEl.textContent = `Tersisa ${formatRemainingReadable(remainingSec)}`;
    if (nextCountdownEl) nextCountdownEl.textContent = formatCountdownHHMMSS(remainingSec);
    if (progressBarEl) progressBarEl.setAttribute('aria-valuenow', String(elapsedPct));
    if (progressFillEl) progressFillEl.style.width = `${elapsedPct}%`;
    if (progressStartEl) progressStartEl.textContent = `${prevPrayer.label} (${prevPrayer.timeStr})`;
    if (progressEndEl) progressEndEl.textContent = `${nextPrayer.label} (${nextPrayer.timeStr})`;
    if (progressPctEl) progressPctEl.textContent = `${elapsedPct}%`;

    // 2. Render 7 Prayer Rows (only re-render HTML when status key changes to keep DOM calm)
    const listEl = document.getElementById('dashboard-prayer-list');
    const statusSignature = `${state.location.id}_${state.todayIso}_${nextIndex}`;
    if (listEl && listEl.dataset.sig !== statusSignature) {
      listEl.dataset.sig = statusSignature;
      listEl.innerHTML = items
        .map((item, idx) => {
          let statusClass = 'status-upcoming';
          let statusLabel = 'Akan datang';
          let statusBadge = '⏳ Akan datang';
          if (nextIndex === -1 || idx < nextIndex) {
            statusClass = 'status-passed';
            statusLabel = 'Waktu ini sudah lewat';
            statusBadge = '✓ Sudah lewat';
          } else if (idx === nextIndex) {
            statusClass = 'status-next';
            statusLabel = 'Waktu salat berikutnya';
            statusBadge = '● Waktu berikutnya';
          }

          return `<div class="prayer-row-item ${statusClass}" role="listitem">
            <div class="prayer-row-left">
              <span class="prayer-icon-pill" aria-hidden="true">${item.icon}</span>
              <div class="prayer-name-block">
                <strong>${escapeHtml(item.label)}</strong>
                <span class="prayer-status-text">${statusLabel}</span>
              </div>
            </div>
            <div class="prayer-row-right">
              <span class="prayer-status-chip">${statusBadge}</span>
              <span class="prayer-time-val mono">${escapeHtml(item.timeStr)} ${tzShort}</span>
            </div>
          </div>`;
        })
        .join('');
    }

    // 3. Sync Hero Phone Mockup with real schedule & real countdown
    const mockNextName = document.getElementById('mock-next-name');
    const mockCountdown = document.getElementById('mock-countdown');
    const mockNextSub = document.getElementById('mock-next-sub');
    const mockDateLabel = document.getElementById('mock-date-label');
    const mockRows = document.getElementById('mock-prayer-rows');

    if (mockNextName) mockNextName.textContent = `Menuju ${nextPrayer.label}`;
    if (mockCountdown) mockCountdown.textContent = formatCountdownHHMMSS(remainingSec);
    if (mockNextSub) mockNextSub.textContent = `${nextPrayer.timeStr} ${tzShort} • ${formatRemainingReadable(remainingSec)}`;
    if (mockDateLabel) {
      mockDateLabel.textContent = state.todayHijri
        ? `${state.todayHijri.hijriFormatted}`
        : formatIndoDateFromIso(nowParts.isoDate);
    }

    if (mockRows && mockRows.dataset.sig !== statusSignature) {
      mockRows.dataset.sig = statusSignature;
      mockRows.innerHTML = items
        .map((item, idx) => {
          const isNext = idx === nextIndex;
          const isPassed = nextIndex === -1 || idx < nextIndex;
          const cls = ['p-row', isPassed ? 'muted' : '', isNext ? 'active-next' : ''].filter(Boolean).join(' ');
          return `<div class="${cls}"><span>${escapeHtml(item.label)}</span><span class="mono">${escapeHtml(item.timeStr)}</span></div>`;
        })
        .join('');
    }

    // 4. Check Real-Time Adzan Arrival
    checkAndTriggerAdzan(computed);
  }

  /* ------------------------------------------------------------------------
     9. Hijri Calendar Card & Interactive Monthly Grid
     ------------------------------------------------------------------------ */
  function renderSelectedHijriDetails(hijriData, isoDate) {
    const fullDateEl = document.getElementById('hijri-full-date');
    const monthYearEl = document.getElementById('hijri-month-year');
    const masehiPairEl = document.getElementById('hijri-masehi-pair');
    const dashHijriSummaryEl = document.getElementById('dash-hijri-summary');
    const eventBox = document.getElementById('islamic-event-box');
    const eventBadge = document.getElementById('islamic-event-badge');
    const eventTitle = document.getElementById('islamic-event-title');
    const eventDesc = document.getElementById('islamic-event-desc');

    if (!hijriData) return;

    if (fullDateEl) fullDateEl.textContent = hijriData.hijriFormatted;
    if (monthYearEl) monthYearEl.textContent = `${hijriData.monthName} ${hijriData.hYear} H`;
    if (masehiPairEl) masehiPairEl.textContent = formatIndoDateFromIso(isoDate);
    if (dashHijriSummaryEl && state.todayHijri) {
      dashHijriSummaryEl.textContent = state.todayHijri.hijriFormatted;
    }

    const ev = getIslamicEvent(hijriData.hMonth, hijriData.hDay);
    if (eventBox && eventBadge && eventTitle && eventDesc) {
      eventBox.classList.toggle('has-event', Boolean(ev));
      if (ev) {
        eventBadge.textContent = 'Hari Besar / Momen Islam';
        eventTitle.textContent = ev.title;
        eventDesc.textContent = ev.desc;
      } else {
        eventBadge.textContent = 'Agenda Islam';
        eventTitle.textContent = 'Tidak ada peringatan hari besar Islam khusus';
        eventDesc.textContent = `Tanggal ${hijriData.hijriFormatted} tercatat langsung dari konversi myQuran API v2.`;
      }
    }
  }

  async function renderMonthlyCalendar() {
    const gridEl = document.getElementById('cal-days-grid');
    const titleEl = document.getElementById('cal-masehi-title');
    const hijriSpanEl = document.getElementById('cal-hijri-span');
    const noteEl = document.getElementById('cal-api-note');
    if (!gridEl) return;

    const year = state.calendarYear;
    const month = state.calendarMonth;
    if (titleEl) titleEl.textContent = `${MASEHI_MONTHS_ID[month - 1]} ${year}`;
    gridEl.innerHTML = '<div class="prayer-skeleton" style="grid-column:1/-1;">Memuat kalender Hijriah...</div>';

    try {
      const { source, days } = await apiGetMonthHijriMap(year, month, state.hijriAdj);
      const firstDay = days[0];
      const lastDay = days[days.length - 1];

      if (hijriSpanEl) {
        hijriSpanEl.textContent =
          firstDay.hMonth === lastDay.hMonth
            ? `${firstDay.hMonthName} ${firstDay.hYear} H`
            : `${firstDay.hMonthName} – ${lastDay.hMonthName} ${lastDay.hYear} H`;
      }
      if (noteEl) {
        noteEl.textContent = source === 'cache' ? 'Sumber: myQuran v2 (tersimpan)' : 'Sumber: myQuran API v2';
      }

      const startWeekday = new Date(year, month - 1, 1).getDay(); // 0 = Minggu
      let html = '';
      for (let i = 0; i < startWeekday; i++) {
        html += '<div class="cal-day-cell empty" aria-hidden="true"></div>';
      }

      for (const day of days) {
        const isToday = day.iso === state.todayIso;
        const isSelected = day.iso === state.selectedDateIso;
        const classes = ['cal-day-cell', isToday ? 'is-today' : '', isSelected ? 'is-selected' : '']
          .filter(Boolean)
          .join(' ');
        const eventTitle = day.event ? ` • ${day.event.title}` : '';
        html += `<button type="button" class="${classes}" data-cal-iso="${day.iso}" aria-label="${day.gDay} ${MASEHI_MONTHS_ID[month - 1]} ${year}, ${day.hDay} ${day.hMonthName} ${day.hYear} H${escapeHtml(eventTitle)}">
          ${day.event ? '<span class="cal-event-dot" aria-hidden="true"></span>' : ''}
          <span class="cal-g-num">${day.gDay}</span>
          <span class="cal-h-num">${day.hDay}</span>
        </button>`;
      }

      gridEl.innerHTML = html;

      gridEl.querySelectorAll('.cal-day-cell[data-cal-iso]').forEach((cell) => {
        cell.addEventListener('click', async () => {
          const iso = cell.dataset.calIso;
          state.selectedDateIso = iso;
          const picked = days.find((d) => d.iso === iso);
          if (picked) {
            const detail = {
              hijriFormatted: `${picked.hDay} ${picked.hMonthName} ${picked.hYear} H`,
              monthName: picked.hMonthName,
              hDay: picked.hDay,
              hMonth: picked.hMonth,
              hYear: picked.hYear,
            };
            state.selectedHijri = detail;
            renderSelectedHijriDetails(detail, iso);
          }
          gridEl.querySelectorAll('.cal-day-cell').forEach((c) => {
            c.classList.toggle('is-selected', c.dataset.calIso === iso);
          });
          // Verify exact date with myQuran API (uses cache when already stored)
          try {
            const res = await apiGetHijriDate(iso, state.hijriAdj);
            state.selectedHijri = res.data;
            renderSelectedHijriDetails(res.data, iso);
          } catch {
            // Keep reconstructed day data if offline
          }
        });
      });
    } catch (err) {
      if (hijriSpanEl) hijriSpanEl.textContent = 'Gagal memuat';
      gridEl.innerHTML = `<div class="prayer-error-box" style="grid-column:1/-1;">
        <p>${escapeHtml(err.message || 'Gagal memuat kalender Hijriah dari myQuran API v2.')}</p>
        <button type="button" class="m3-btn-tonal-sm" id="cal-retry-btn">Coba Lagi</button>
      </div>`;
      const retryBtn = document.getElementById('cal-retry-btn');
      if (retryBtn) retryBtn.addEventListener('click', () => renderMonthlyCalendar());
    }
  }

  function initHijriControls() {
    const savedAdj = Number(readStorage(STORAGE_KEYS.hijriAdj, 0));
    state.hijriAdj = [-1, 0, 1].includes(savedAdj) ? savedAdj : 0;

    const adjButtons = document.querySelectorAll('.adj-btn[data-hijri-adj]');
    const syncAdjUI = () => {
      adjButtons.forEach((btn) => {
        const val = Number(btn.dataset.hijriAdj);
        const active = val === state.hijriAdj;
        btn.classList.toggle('active', active);
        btn.setAttribute('aria-pressed', String(active));
      });
    };
    syncAdjUI();

    adjButtons.forEach((btn) => {
      btn.addEventListener('click', async () => {
        const val = Number(btn.dataset.hijriAdj);
        if (![-1, 0, 1].includes(val) || val === state.hijriAdj) return;
        state.hijriAdj = val;
        writeStorage(STORAGE_KEYS.hijriAdj, val);
        syncAdjUI();

        try {
          const todayRes = await apiGetHijriDate(state.todayIso, state.hijriAdj);
          state.todayHijri = todayRes.data;
          if (state.selectedDateIso === state.todayIso) {
            state.selectedHijri = todayRes.data;
            renderSelectedHijriDetails(todayRes.data, state.todayIso);
          } else if (state.selectedDateIso) {
            const selRes = await apiGetHijriDate(state.selectedDateIso, state.hijriAdj);
            state.selectedHijri = selRes.data;
            renderSelectedHijriDetails(selRes.data, state.selectedDateIso);
          }
        } catch {
          // Handled inside calendar error view if offline
        }
        renderMonthlyCalendar();
      });
    });

    const prevMonthBtn = document.getElementById('cal-prev-month');
    const nextMonthBtn = document.getElementById('cal-next-month');
    const todayBtn = document.getElementById('cal-btn-today');

    if (prevMonthBtn) {
      prevMonthBtn.addEventListener('click', () => {
        if (state.calendarMonth === 1) {
          state.calendarMonth = 12;
          state.calendarYear -= 1;
        } else {
          state.calendarMonth -= 1;
        }
        renderMonthlyCalendar();
      });
    }

    if (nextMonthBtn) {
      nextMonthBtn.addEventListener('click', () => {
        if (state.calendarMonth === 12) {
          state.calendarMonth = 1;
          state.calendarYear += 1;
        } else {
          state.calendarMonth += 1;
        }
        renderMonthlyCalendar();
      });
    }

    if (todayBtn) {
      todayBtn.addEventListener('click', async () => {
        const parts = getZonedNowParts(state.location.timezoneId);
        state.todayIso = parts.isoDate;
        state.selectedDateIso = parts.isoDate;
        state.calendarYear = parts.year;
        state.calendarMonth = parts.month;
        if (state.todayHijri) {
          state.selectedHijri = state.todayHijri;
          renderSelectedHijriDetails(state.todayHijri, state.todayIso);
        }
        await renderMonthlyCalendar();
      });
    }
  }

  /* ------------------------------------------------------------------------
     10. Real-Time Adzan Popup, Browser Notifications & Optional Sound
     ------------------------------------------------------------------------ */
  function getAdzanMessageCopy(prayerName) {
    switch (prayerName) {
      case 'Subuh':
        return 'Awali hari dengan salat Subuh berjamaah atau tepat waktu.';
      case 'Dzuhur':
        return 'Saatnya menunaikan salat Dzuhur di sela aktivitas Anda.';
      case 'Ashar':
        return 'Waktu salat Ashar telah masuk. Luangkan sejenak untuk beribadah.';
      case 'Maghrib':
        return 'Waktu salat Maghrib untuk lokasi Anda telah masuk.';
      case 'Isya':
        return 'Waktu salat Isya telah tiba. Sempurnakan ibadah wajib hari ini.';
      default:
        return `Informasi waktu ${prayerName} untuk lokasi Anda.`;
    }
  }

  function playGentleChime() {
    if (!state.soundEnabled) return;
    try {
      const AudioCtx = window.AudioContext || window.webkitAudioContext;
      if (!AudioCtx) return;
      if (!audioCtx) audioCtx = new AudioCtx();
      if (audioCtx.state === 'suspended') {
        audioCtx.resume().catch(() => {});
      }

      const notes = [523.25, 659.25, 783.99];
      const now = audioCtx.currentTime;
      notes.forEach((freq, idx) => {
        const osc = audioCtx.createOscillator();
        const gain = audioCtx.createGain();
        osc.type = 'sine';
        osc.frequency.setValueAtTime(freq, now + idx * 0.22);
        gain.gain.setValueAtTime(0.001, now + idx * 0.22);
        gain.gain.exponentialRampToValueAtTime(0.12, now + idx * 0.22 + 0.04);
        gain.gain.exponentialRampToValueAtTime(0.0001, now + idx * 0.22 + 0.7);
        osc.connect(gain);
        gain.connect(audioCtx.destination);
        osc.start(now + idx * 0.22);
        osc.stop(now + idx * 0.22 + 0.75);
      });
    } catch {
      // Ignore audio errors if blocked by autoplay policy
    }
  }

  function openAdzanModal({ prayerName, timeStr, isManual = false }) {
    const modal = document.getElementById('adzan-modal');
    if (!modal || !state.location) return;

    const tzShort = getTimezoneShortLabel(state.location.timezoneId).code;
    const titleEl = document.getElementById('adzan-modal-title');
    const descEl = document.getElementById('adzan-modal-desc');
    const badgeEl = document.getElementById('adzan-modal-badge');
    const iconEl = document.getElementById('adzan-modal-icon');
    const specialEl = document.getElementById('adzan-special-banner');
    const detailName = document.getElementById('adzan-detail-name');
    const detailTime = document.getElementById('adzan-detail-time');
    const detailLoc = document.getElementById('adzan-detail-location');
    const detailDates = document.getElementById('adzan-detail-dates');

    const masehiStr = formatIndoDateFromIso(state.todayIso);
    const hijriStr = state.todayHijri ? state.todayHijri.hijriFormatted : '—';

    if (badgeEl) badgeEl.textContent = isManual ? 'Informasi Waktu Salat' : 'Adzan Telah Tiba';
    if (iconEl) {
      const def = PRAYER_DEFS.find((d) => d.label === prayerName);
      iconEl.textContent = def ? def.icon : '🕌';
    }
    if (titleEl) {
      titleEl.textContent = isManual
        ? `Info Waktu ${prayerName}`
        : `Waktu ${prayerName} Telah Tiba`;
    }
    if (descEl) descEl.textContent = getAdzanMessageCopy(prayerName);
    if (specialEl) specialEl.hidden = prayerName !== 'Maghrib';

    if (detailName) detailName.textContent = prayerName;
    if (detailTime) detailTime.textContent = `${timeStr} ${tzShort}`;
    if (detailLoc) detailLoc.textContent = state.location.lokasi;
    if (detailDates) detailDates.textContent = `${masehiStr} • ${hijriStr}`;

    state.lastFocusEl = document.activeElement;
    state.adzanModalOpen = true;
    modal.hidden = false;

    const closeBtn = document.getElementById('adzan-modal-close-btn');
    if (closeBtn) closeBtn.focus();
  }

  function closeAdzanModal() {
    const modal = document.getElementById('adzan-modal');
    if (!modal || modal.hidden) return;
    modal.hidden = true;
    state.adzanModalOpen = false;
    if (state.lastFocusEl && typeof state.lastFocusEl.focus === 'function') {
      state.lastFocusEl.focus();
    }
  }

  function hasAdzanBeenShown(uniqueKey, isoDate) {
    const store = readStorage(STORAGE_KEYS.adzanShown, { date: '', keys: [] });
    if (store.date !== isoDate) return false;
    return Array.isArray(store.keys) && store.keys.includes(uniqueKey);
  }

  function markAdzanAsShown(uniqueKey, isoDate) {
    let store = readStorage(STORAGE_KEYS.adzanShown, { date: isoDate, keys: [] });
    if (store.date !== isoDate) {
      store = { date: isoDate, keys: [] };
    }
    if (!store.keys.includes(uniqueKey)) {
      store.keys.push(uniqueKey);
      writeStorage(STORAGE_KEYS.adzanShown, store);
    }
  }

  function showBrowserNotification(prayerName, timeStr, tzShort) {
    if (!('Notification' in window) || Notification.permission !== 'granted') return;
    const isMaghrib = prayerName === 'Maghrib';
    const body = isMaghrib
      ? `Waktu berbuka puasa & salat Maghrib (${timeStr} ${tzShort}) untuk ${state.location.lokasi} telah tiba.`
      : `Waktu salat ${prayerName} (${timeStr} ${tzShort}) untuk ${state.location.lokasi} telah masuk.`;

    try {
      new Notification(`Waktu ${prayerName} Telah Tiba — Nurra`, {
        body,
        icon: 'assets/logo.jpg',
        tag: `nurra-adzan-${state.todayIso}-${prayerName}`,
      });
    } catch {
      // Ignore notification creation errors in restricted environments
    }
  }

  function checkAndTriggerAdzan(computed) {
    if (!computed || !state.location || !state.todayIso) return;
    const { nowParts, items, tzShort } = computed;
    const nowSec = nowParts.secondsSinceMidnight;

    for (const item of items) {
      if (!item.isAdzanPrayer || item.sec === null) continue;
      const elapsedSincePrayer = nowSec - item.sec;
      // Trigger strictly during the arrival minute (0..59s) so past/yesterday prayers never fire on open
      if (elapsedSincePrayer >= 0 && elapsedSincePrayer < 60) {
        const key = `${state.todayIso}_${state.location.id}_${item.key}`;
        if (!hasAdzanBeenShown(key, state.todayIso)) {
          markAdzanAsShown(key, state.todayIso);
          openAdzanModal({ prayerName: item.label, timeStr: item.timeStr, isManual: false });
          showBrowserNotification(item.label, item.timeStr, tzShort);
          playGentleChime();
        }
        break;
      }
    }
  }

  function updateNotificationStatusUI() {
    const statusEl = document.getElementById('notif-permission-status');
    const enableBtn = document.getElementById('btn-enable-notifications');
    if (!statusEl) return;

    if (!('Notification' in window)) {
      statusEl.textContent = 'Tidak didukung browser';
      statusEl.className = 'notif-status-pill denied';
      if (enableBtn) enableBtn.disabled = true;
      return;
    }

    const perm = Notification.permission;
    if (perm === 'granted') {
      statusEl.textContent = 'Diizinkan';
      statusEl.className = 'notif-status-pill granted';
      if (enableBtn) enableBtn.textContent = 'Notifikasi Aktif ✓';
    } else if (perm === 'denied') {
      statusEl.textContent = 'Ditolak (ubah di setelan browser)';
      statusEl.className = 'notif-status-pill denied';
      if (enableBtn) enableBtn.textContent = 'Izin Notifikasi Ditolak';
    } else {
      statusEl.textContent = 'Belum diaktifkan';
      statusEl.className = 'notif-status-pill';
      if (enableBtn) enableBtn.textContent = 'Aktifkan Notifikasi Waktu Salat';
    }
  }

  function initAdzanAndNotifications() {
    const modal = document.getElementById('adzan-modal');
    const closeX = document.getElementById('adzan-modal-close-x');
    const closeBtn = document.getElementById('adzan-modal-close-btn');
    const schedBtn = document.getElementById('adzan-modal-schedule-btn');
    const previewBtn = document.getElementById('btn-preview-adzan');
    const enableNotifBtn = document.getElementById('btn-enable-notifications');
    const soundToggle = document.getElementById('toggle-adzan-sound');
    const testSoundBtn = document.getElementById('btn-test-sound');

    if (closeX) closeX.addEventListener('click', closeAdzanModal);
    if (closeBtn) closeBtn.addEventListener('click', closeAdzanModal);
    if (schedBtn) schedBtn.addEventListener('click', closeAdzanModal);

    if (modal) {
      modal.addEventListener('click', (e) => {
        if (e.target === modal) closeAdzanModal();
      });
    }

    const onEsc = (e) => {
      if (e.key === 'Escape' && state.adzanModalOpen) {
        closeAdzanModal();
      }
    };
    document.addEventListener('keydown', onEsc);
    cleanupCallbacks.push(() => document.removeEventListener('keydown', onEsc));

    if (previewBtn) {
      previewBtn.addEventListener('click', () => {
        const computed = computeCountdownState();
        if (computed) {
          const name = computed.nextPrayer.baseLabel || computed.nextPrayer.label;
          openAdzanModal({
            prayerName: name,
            timeStr: computed.nextPrayer.timeStr,
            isManual: true,
          });
        } else {
          openAdzanModal({ prayerName: 'Maghrib', timeStr: '--:--', isManual: true });
        }
      });
    }

    // Notifications permission requested ONLY after explicit user click
    updateNotificationStatusUI();
    if (enableNotifBtn) {
      enableNotifBtn.addEventListener('click', async () => {
        if (!('Notification' in window)) {
          updateNotificationStatusUI();
          return;
        }
        try {
          await Notification.requestPermission();
        } catch {
          // Ignore browser rejection errors
        }
        updateNotificationStatusUI();
      });
    }

    // Optional reminder sound (requires user interaction to enable)
    state.soundEnabled = Boolean(readStorage(STORAGE_KEYS.adzanSound, false));
    if (soundToggle) {
      soundToggle.checked = state.soundEnabled;
      if (testSoundBtn) testSoundBtn.hidden = !state.soundEnabled;

      soundToggle.addEventListener('change', () => {
        state.soundEnabled = soundToggle.checked;
        writeStorage(STORAGE_KEYS.adzanSound, state.soundEnabled);
        if (testSoundBtn) testSoundBtn.hidden = !state.soundEnabled;
        if (state.soundEnabled) playGentleChime();
      });
    }

    if (testSoundBtn) {
      testSoundBtn.addEventListener('click', () => playGentleChime());
    }
  }

  /* ------------------------------------------------------------------------
     11. Unified Dashboard Loader
     ------------------------------------------------------------------------ */
  async function loadAllDashboardData({ forceScheduleRefresh = false } = {}) {
    if (!state.location) state.location = getInitialLocation();
    renderLocationHeader();

    const tzId = state.location.timezoneId;
    const nowParts = getZonedNowParts(tzId);
    state.todayIso = nowParts.isoDate;
    state.tomorrowIso = shiftIsoDate(nowParts.isoDate, 1);

    if (!state.selectedDateIso) {
      state.selectedDateIso = state.todayIso;
      state.calendarYear = nowParts.year;
      state.calendarMonth = nowParts.month;
    }

    if (forceScheduleRefresh) {
      const listEl = document.getElementById('dashboard-prayer-list');
      if (listEl) delete listEl.dataset.sig;
      const mockRows = document.getElementById('mock-prayer-rows');
      if (mockRows) delete mockRows.dataset.sig;
    }

    updateApiStatusBadge('loading', 'Meminta jadwal salat & kalender Hijriah...');

    // Load Today + Tomorrow Prayer Schedules and Today's Hijri Date in parallel
    const [todaySchedResult, tomorrowSchedResult, hijriResult] = await Promise.allSettled([
      apiGetPrayerSchedule(state.location.id, state.todayIso, { forceRefresh: forceScheduleRefresh }),
      apiGetPrayerSchedule(state.location.id, state.tomorrowIso, { forceRefresh: forceScheduleRefresh }),
      apiGetHijriDate(state.todayIso, state.hijriAdj, { forceRefresh: forceScheduleRefresh }),
    ]);

    if (hijriResult.status === 'fulfilled') {
      state.todayHijri = hijriResult.value.data;
      if (state.selectedDateIso === state.todayIso) {
        state.selectedHijri = state.todayHijri;
        renderSelectedHijriDetails(state.todayHijri, state.todayIso);
      }
    }

    if (tomorrowSchedResult.status === 'fulfilled') {
      state.tomorrowSchedule = tomorrowSchedResult.value.payload;
    }

    if (todaySchedResult.status === 'fulfilled') {
      const res = todaySchedResult.value;
      state.todaySchedule = res.payload;

      // Sync official province/region & verify timezone from API response
      if (res.payload.daerah || res.payload.lokasi) {
        const verifiedTz = resolveTimezone({
          daerah: res.payload.daerah || state.location.daerah,
          cityId: res.payload.id || state.location.id,
        });
        state.location = {
          ...state.location,
          lokasi: res.payload.lokasi || state.location.lokasi,
          daerah: res.payload.daerah || state.location.daerah,
          timezoneId: verifiedTz,
        };
        writeStorage(STORAGE_KEYS.location, state.location);
        renderLocationHeader();
      }

      const capEl = document.getElementById('schedule-date-caption');
      if (capEl) {
        capEl.textContent = `${state.todaySchedule.jadwal.tanggal} • ${state.location.lokasi}`;
      }

      const updatedDate = new Date(res.fetchedAt || Date.now());
      const timeLabel = new Intl.DateTimeFormat('id-ID', {
        hour: '2-digit',
        minute: '2-digit',
        second: '2-digit',
      }).format(updatedDate);

      if (res.source === 'offline-cache') {
        state.scheduleStatus = 'cached';
        updateApiStatusBadge(
          'cached',
          `Menampilkan data tersimpan (diambil ${timeLabel}) • ${res.errorMessage || 'Offline'}`
        );
      } else {
        state.scheduleStatus = 'live';
        updateApiStatusBadge('live', `Terakhir diperbarui pukul ${timeLabel}`);
      }

      renderRealTimePrayerDashboard();
    } else {
      state.todaySchedule = null;
      state.scheduleStatus = 'error';
      const errMsg = todaySchedResult.reason?.message || 'Gagal mengambil jadwal salat dari myQuran API v2.';
      updateApiStatusBadge('error', errMsg);
      renderPrayerError(errMsg);
    }

    renderMonthlyCalendar();
  }

  /* ------------------------------------------------------------------------
     12. GitHub Releases Sync (Prioritizes Stable Release v1.0.10)
     ------------------------------------------------------------------------ */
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
      if (line.startsWith('### ') || line.startsWith('## ')) {
        closeList();
        html += `<h4>${formatInline(line.replace(/^#{2,3}\s+/, ''))}</h4>`;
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

  function applyReleaseData(release, totalDownloads, isLive) {
    const apkAsset =
      (release.assets || []).find((a) => a.name && a.name.toLowerCase().endsWith('.apk')) ||
      (release.assets && release.assets[0]) ||
      FALLBACK_RELEASE.assets[0];

    const versionTag = release.tag_name || FALLBACK_RELEASE.tag_name;
    const cleanVersion = versionTag.replace(/^v/i, '');
    const isPrerelease = Boolean(release.prerelease);
    const channelLabel = isPrerelease ? 'Beta' : 'Stable';
    const sizeLabel = formatBytes(apkAsset.size);
    const downloadUrl = apkAsset.browser_download_url;
    const releaseDateText = formatIndoTimestamp(release.published_at);
    const downloadsCount =
      typeof totalDownloads === 'number'
        ? totalDownloads.toLocaleString('id-ID')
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
    setText('hero-btn-meta', `${versionTag} • ${sizeLabel} • Android 8.1+`);
    setText(
      'hero-status-text',
      `${isPrerelease ? 'Rilis Beta Terbaru' : 'Rilis Stabil Terbaru'} • Android 8.1+`
    );

    setText('release-tag', versionTag);
    setText('release-channel-badge', `${channelLabel} Channel`);
    setText('release-title', release.name || `Nurra ${versionTag}`);
    setText('release-date', `Dirilis pada ${releaseDateText} • Platform Android 8.1+`);
    setText('release-asset-name', apkAsset.name);
    setText('release-asset-meta', `${sizeLabel} • Ketuk untuk unduh APK`);
    setText('aside-filename', apkAsset.name);
    setText('aside-version', cleanVersion === '1.0.10' ? '1.0.10 (Code 10)' : cleanVersion);
    setText('aside-channel', channelLabel);
    setText('aside-size', sizeLabel);
    setText('aside-downloads', `${downloadsCount}x`);
    setText('release-sync-status', isLive ? 'Live dari GitHub' : 'Rilis Resmi GitHub');

    setHref('hero-download-btn', downloadUrl);
    setHref('release-download-btn', downloadUrl);
    setHref('release-github-link', release.html_url);
    setHref('hero-releases-link', release.html_url);

    const notesEl = document.getElementById('release-notes-content');
    if (notesEl) {
      notesEl.innerHTML = renderReleaseMarkdown(release.body);
    }
  }

  async function syncGitHubReleases() {
    applyReleaseData(FALLBACK_RELEASE, FALLBACK_RELEASE.assets[0].download_count, false);

    try {
      const response = await fetch(RELEASES_API, {
        headers: { Accept: 'application/vnd.github+json' },
      });
      if (!response.ok) return;
      const releases = await response.json();
      if (!Array.isArray(releases) || releases.length === 0) return;

      const published = releases.filter((r) => !r.draft);
      if (published.length === 0) return;

      // Prioritize latest Stable release (prerelease === false) over beta prereleases
      const latestStable = published.find((r) => !r.prerelease);
      const chosen = latestStable || published[0];

      const totalDownloads = published.reduce((sum, rel) => {
        const assetSum = (rel.assets || []).reduce(
          (aSum, asset) => aSum + (asset.download_count || 0),
          0
        );
        return sum + assetSum;
      }, 0);

      applyReleaseData(chosen, totalDownloads, true);
    } catch {
      // Keep v1.0.10 Stable fallback when offline or rate-limited
    }
  }

  async function syncGitHubProfile() {
    const avatarEl = document.getElementById('creator-github-avatar');
    if (!avatarEl) return;
    try {
      const response = await fetch(USER_API, {
        headers: { Accept: 'application/vnd.github+json' },
      });
      if (!response.ok) return;
      const profile = await response.json();
      if (profile && profile.avatar_url) {
        avatarEl.src = profile.avatar_url;
      }
    } catch {
      // Keep local assets/github-avatar.jpg
    }
  }

  /* ------------------------------------------------------------------------
     13. Theme Switcher, Mockup Tabs, Navigation Scroll-Spy & Particles
     ------------------------------------------------------------------------ */
  function initThemeSwitcher() {
    const html = document.documentElement;
    const buttons = document.querySelectorAll('.seg-btn');
    const mockLabel = document.getElementById('mock-theme-label');
    const themeNames = { light: 'Light', dark: 'Dark', amoled: 'AMOLED' };

    const applyTheme = (theme) => {
      const valid = themeNames[theme] ? theme : 'dark';
      html.setAttribute('data-theme', valid);
      writeStorage(STORAGE_KEYS.theme, valid);
      buttons.forEach((btn) => {
        const isActive = btn.dataset.themeValue === valid;
        btn.classList.toggle('active', isActive);
        btn.setAttribute('aria-pressed', String(isActive));
      });
      if (mockLabel) {
        mockLabel.textContent = themeNames[valid];
      }
    };

    const saved = readStorage(STORAGE_KEYS.theme, 'dark');
    applyTheme(typeof saved === 'string' ? saved : 'dark');

    buttons.forEach((btn) => {
      btn.addEventListener('click', () => applyTheme(btn.dataset.themeValue));
    });
  }

  function initPhoneMockup() {
    const tabs = document.querySelectorAll('.mock-seg');
    const panels = {
      salat: document.getElementById('mock-panel-salat'),
      quran: document.getElementById('mock-panel-quran'),
    };

    tabs.forEach((tab) => {
      tab.addEventListener('click', () => {
        const target = tab.dataset.mockTab;
        tabs.forEach((t) => {
          const active = t === tab;
          t.classList.toggle('active', active);
          t.setAttribute('aria-selected', String(active));
        });
        Object.entries(panels).forEach(([key, panel]) => {
          if (panel) panel.classList.toggle('active', key === target);
        });
      });
    });

    const phone = document.getElementById('phone-device');
    const wrap = document.querySelector('.hero-mockup-col');
    if (phone && wrap && window.matchMedia('(pointer: fine)').matches && !window.matchMedia('(prefers-reduced-motion: reduce)').matches) {
      const onMove = (e) => {
        const rect = wrap.getBoundingClientRect();
        const x = (e.clientX - rect.left) / rect.width - 0.5;
        const y = (e.clientY - rect.top) / rect.height - 0.5;
        phone.style.transform = `rotateY(${x * 11}deg) rotateX(${-y * 9}deg)`;
      };
      const onLeave = () => {
        phone.style.transform = 'rotateY(0deg) rotateX(0deg)';
      };
      wrap.addEventListener('mousemove', onMove);
      wrap.addEventListener('mouseleave', onLeave);
      cleanupCallbacks.push(() => {
        wrap.removeEventListener('mousemove', onMove);
        wrap.removeEventListener('mouseleave', onLeave);
      });
    }
  }

  function initNavigationAndScrollEffects() {
    const navbar = document.getElementById('navbar');
    const onScroll = () => {
      if (navbar) {
        navbar.classList.toggle('scrolled', window.scrollY > 14);
      }
    };
    onScroll();
    window.addEventListener('scroll', onScroll, { passive: true });
    cleanupCallbacks.push(() => window.removeEventListener('scroll', onScroll));

    // Mobile drawer
    const menuBtn = document.getElementById('mobile-menu-btn');
    const drawer = document.getElementById('mobile-drawer');
    if (menuBtn && drawer) {
      const closeDrawer = () => {
        drawer.classList.remove('open');
        menuBtn.setAttribute('aria-expanded', 'false');
      };

      menuBtn.addEventListener('click', () => {
        const isOpen = drawer.classList.toggle('open');
        menuBtn.setAttribute('aria-expanded', String(isOpen));
      });

      drawer.querySelectorAll('a').forEach((link) => {
        link.addEventListener('click', closeDrawer);
      });

      const onDocKey = (e) => {
        if (e.key === 'Escape' && drawer.classList.contains('open')) {
          closeDrawer();
          menuBtn.focus();
        }
      };
      document.addEventListener('keydown', onDocKey);
      cleanupCallbacks.push(() => document.removeEventListener('keydown', onDocKey));
    }

    // Active Navigation Highlight (Scroll-Spy)
    const navLinks = document.querySelectorAll('[data-nav-target]');
    const sections = document.querySelectorAll('[data-section]');
    const setActiveNav = (id) => {
      navLinks.forEach((link) => {
        link.classList.toggle('active', link.dataset.navTarget === id);
      });
    };

    if ('IntersectionObserver' in window && sections.length > 0) {
      const spy = new IntersectionObserver(
        (entries) => {
          entries.forEach((entry) => {
            if (entry.isIntersecting) {
              setActiveNav(entry.target.dataset.section);
            }
          });
        },
        { rootMargin: '-28% 0px -58% 0px', threshold: 0.01 }
      );
      sections.forEach((sec) => spy.observe(sec));
      cleanupCallbacks.push(() => spy.disconnect());
    }

    // Scroll reveal for cards
    const reveals = document.querySelectorAll('.reveal');
    if ('IntersectionObserver' in window) {
      const revObs = new IntersectionObserver(
        (entries) => {
          entries.forEach((entry) => {
            if (entry.isIntersecting) {
              entry.target.classList.add('is-visible');
              revObs.unobserve(entry.target);
            }
          });
        },
        { rootMargin: '140px 0px 140px 0px', threshold: 0.01 }
      );
      reveals.forEach((el) => revObs.observe(el));
      cleanupCallbacks.push(() => revObs.disconnect());
    } else {
      reveals.forEach((el) => el.classList.add('is-visible'));
    }

    // Ensure target section reveals immediately when clicking nav anchors
    document.querySelectorAll('a[href^="#"]').forEach((anchor) => {
      anchor.addEventListener('click', () => {
        const id = anchor.getAttribute('href').slice(1);
        const target = id ? document.getElementById(id) : null;
        if (target) {
          target.querySelectorAll('.reveal').forEach((el) => el.classList.add('is-visible'));
        }
      });
    });

    // Download Snackbar
    const toast = document.getElementById('download-toast');
    const toastMsg = document.getElementById('toast-msg');
    let toastTimer = null;

    document.querySelectorAll('[data-download-trigger="true"]').forEach((btn) => {
      btn.addEventListener('click', () => {
        if (!toast) return;
        const version = document.getElementById('stat-version')?.textContent || 'v1.0.10';
        if (toastMsg) {
          toastMsg.textContent = `Mengambil Nurra (${version}) dari GitHub Releases.`;
        }
        toast.classList.add('show');
        clearTimeout(toastTimer);
        toastTimer = setTimeout(() => toast.classList.remove('show'), 4500);
      });
    });
  }

  function initParticles() {
    const canvas = document.getElementById('hero-particles');
    if (!canvas) return;
    if (window.matchMedia('(prefers-reduced-motion: reduce)').matches) return;

    const ctx = canvas.getContext('2d');
    if (!ctx) return;

    let width = 0;
    let height = 0;
    let particles = [];
    let rafId = null;

    const resize = () => {
      const parent = canvas.parentElement;
      width = canvas.width = parent ? parent.clientWidth : window.innerWidth;
      height = canvas.height = parent ? parent.clientHeight : 600;
      const count = Math.min(34, Math.max(12, Math.floor(width / 38)));
      particles = Array.from({ length: count }, () => ({
        x: Math.random() * width,
        y: Math.random() * height,
        r: Math.random() * 1.9 + 0.8,
        vx: (Math.random() - 0.5) * 0.22,
        vy: -Math.random() * 0.28 - 0.08,
        alpha: Math.random() * 0.48 + 0.16,
        gold: Math.random() > 0.45,
      }));
    };

    const draw = () => {
      if (!document.hidden) {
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
      }
      rafId = requestAnimationFrame(draw);
    };

    resize();
    window.addEventListener('resize', resize);
    rafId = requestAnimationFrame(draw);
    cleanupCallbacks.push(() => {
      window.removeEventListener('resize', resize);
      if (rafId) cancelAnimationFrame(rafId);
    });
  }

  function initLocationControls() {
    const gpsBtn = document.getElementById('btn-use-gps');
    const toggleBtn = document.getElementById('btn-toggle-location-panel');
    const closeBtn = document.getElementById('btn-close-location-panel');
    const panel = document.getElementById('location-picker-panel');
    const searchForm = document.getElementById('city-search-form');
    const searchInput = document.getElementById('city-search-input');
    const retryBtn = document.getElementById('btn-retry-prayer');

    if (gpsBtn) gpsBtn.addEventListener('click', handleUseMyLocation);

    if (toggleBtn && panel) {
      toggleBtn.addEventListener('click', () => {
        const opening = panel.hidden;
        panel.hidden = !opening;
        toggleBtn.setAttribute('aria-expanded', String(opening));
        if (opening && searchInput) searchInput.focus();
      });
    }

    if (closeBtn && panel && toggleBtn) {
      closeBtn.addEventListener('click', () => {
        panel.hidden = true;
        toggleBtn.setAttribute('aria-expanded', 'false');
      });
    }

    if (searchForm && searchInput) {
      searchForm.addEventListener('submit', (e) => {
        e.preventDefault();
        clearTimeout(searchDebounceTimer);
        handleCitySearch(searchInput.value);
      });

      searchInput.addEventListener('input', () => {
        clearTimeout(searchDebounceTimer);
        const val = searchInput.value.trim();
        if (val.length < 2) {
          setLocationFeedback('');
          renderCitySearchResults([]);
          return;
        }
        searchDebounceTimer = setTimeout(() => handleCitySearch(val), 420);
      });
    }

    if (retryBtn) {
      retryBtn.addEventListener('click', () => loadAllDashboardData({ forceScheduleRefresh: true }));
    }
  }

  /* ------------------------------------------------------------------------
     14. Boot & Lifecycle Cleanup
     ------------------------------------------------------------------------ */
  document.addEventListener('DOMContentLoaded', () => {
    state.location = getInitialLocation();

    initThemeSwitcher();
    initPhoneMockup();
    initNavigationAndScrollEffects();
    initParticles();
    initLocationControls();
    initHijriControls();
    initAdzanAndNotifications();

    loadAllDashboardData();
    syncGitHubReleases();
    syncGitHubProfile();

    const tickerId = setInterval(() => {
      renderRealTimePrayerDashboard();
    }, 1000);
    cleanupCallbacks.push(() => clearInterval(tickerId));

    window.addEventListener('pagehide', () => {
      cleanupCallbacks.forEach((fn) => {
        try {
          fn();
        } catch {
          // Ignore cleanup errors
        }
      });
    });
  });
})();
