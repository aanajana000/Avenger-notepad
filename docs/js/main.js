(function () {
  const SESSION_KEY = "avengers_notepad_whatsnew_session_dismissed";
  const STORAGE_KEY = "avengers_notepad_whatsnew_dismissed_version";
  let versionData = null;

  function safeGetStorage(key) {
    try { return window.localStorage.getItem(key); } catch (_) { return null; }
  }
  function safeSetStorage(key, val) {
    try { window.localStorage.setItem(key, val); } catch (_) {}
  }
  function safeGetSession(key) {
    try { return window.sessionStorage.getItem(key); } catch (_) { return null; }
  }
  function safeSetSession(key, val) {
    try { window.sessionStorage.setItem(key, val); } catch (_) {}
  }

  function escapeHtml(str) {
    return String(str || "")
      .replace(/&/g, "&amp;")
      .replace(/</g, "&lt;")
      .replace(/>/g, "&gt;")
      .replace(/"/g, "&quot;");
  }

  function renderList(title, items) {
    if (!Array.isArray(items) || items.length === 0) return "";
    return `<div class="vh-group-title">${escapeHtml(title)}</div><ul>` +
      items.map((it) => `<li>${escapeHtml(it)}</li>`).join("") +
      `</ul>`;
  }

  function renderModalSection(title, items) {
    if (!Array.isArray(items) || items.length === 0) return "";
    return `<div class="modal-section"><h4>${escapeHtml(title)}</h4><ul>` +
      items.map((it) => `<li>${escapeHtml(it)}</li>`).join("") +
      `</ul></div>`;
  }

  function renderTimeline(releases) {
    const container = document.getElementById("version-history-container");
    if (!container) return;
    if (!Array.isArray(releases) || releases.length === 0) {
      container.innerHTML = `<p>Version history data is currently unavailable.</p>`;
      return;
    }

    const latestReleased = releases.find((r) => r.status === "released");
    container.innerHTML = releases.map((r, idx) => {
      const isLatest = latestReleased && r.version === latestReleased.version;
      const isOpen = isLatest || idx === 0;
      const statusClass = r.status === "released" ? "released" : "planned";
      const statusLabel = r.status === "released" ? "Released" : "Planned";
      const latestPill = isLatest ? `<span class="vh-pill latest">LATEST</span>` : "";
      const codeStr = r.versionCode != null ? `versionCode ${r.versionCode}` : "versionCode unavailable";
      const dateStr = r.releaseDate || "Date unavailable";
      const apkHtml = r.apkUrl
        ? `<p style="margin-top:12px;"><strong>Verified APK:</strong> <a href="${escapeHtml(r.apkUrl)}">${escapeHtml(r.apkName || "Download APK")}</a>${r.apkSize ? ` (${escapeHtml(r.apkSize)})` : ""}</p>`
        : `<p style="margin-top:12px;"><strong>APK:</strong> Unavailable</p>`;
      const releaseLink = r.releaseUrl
        ? `<p><strong>GitHub Release:</strong> <a href="${escapeHtml(r.releaseUrl)}">${escapeHtml(r.releaseUrl)}</a></p>`
        : "";
      const compat = r.compatibility ? `<p><strong>Compatibility:</strong> ${escapeHtml(r.compatibility)}</p>` : "";

      return `
        <div class="vh-card ${isLatest ? "is-latest" : ""} ${isOpen ? "open" : ""}" id="release-${escapeHtml(r.version)}">
          <div class="vh-header" role="button" tabindex="0" aria-expanded="${isOpen}">
            <div>
              <div class="vh-title-group">
                <span class="vh-version">v${escapeHtml(r.version)}</span>
                <span class="vh-pill ${statusClass}">${statusLabel}</span>
                ${latestPill}
              </div>
              <div class="vh-meta">${escapeHtml(codeStr)} • ${escapeHtml(dateStr)}</div>
            </div>
            <span class="vh-toggle-label">${isOpen ? "Hide details ▲" : "Show details ▼"}</span>
          </div>
          <div class="vh-body">
            ${r.summary ? `<p style="margin-top:12px;">${escapeHtml(r.summary)}</p>` : ""}
            ${renderList("New Features", r.newFeatures)}
            ${renderList("UI / UX Improvements", r.uiImprovements)}
            ${renderList("Liquid Glass Design", r.liquidGlass)}
            ${renderList("Performance Improvements", r.performanceImprovements)}
            ${renderList("Security Improvements", r.securityImprovements)}
            ${renderList("Bug Fixes", r.bugFixes)}
            ${renderList("Other Changes", r.otherChanges)}
            ${compat}
            ${releaseLink}
            ${apkHtml}
          </div>
        </div>
      `;
    }).join("");

    container.querySelectorAll(".vh-header").forEach((hdr) => {
      const toggle = () => {
        const card = hdr.closest(".vh-card");
        const isOpen = card.classList.toggle("open");
        hdr.setAttribute("aria-expanded", String(isOpen));
        const lbl = hdr.querySelector(".vh-toggle-label");
        if (lbl) lbl.textContent = isOpen ? "Hide details ▲" : "Show details ▼";
      };
      hdr.addEventListener("click", toggle);
      hdr.addEventListener("keydown", (e) => {
        if (e.key === "Enter" || e.key === " ") { e.preventDefault(); toggle(); }
      });
    });
  }

  function showWhatsNewModal(release, forceManual) {
    const backdrop = document.getElementById("whats-new-modal");
    if (!backdrop || !release) return;
    if (!forceManual) {
      if (safeGetSession(SESSION_KEY) === release.version) return;
      if (safeGetStorage(STORAGE_KEY) === release.version) return;
    }

    const titleEl = document.getElementById("wn-title");
    const subEl = document.getElementById("wn-subtitle");
    const bodyEl = document.getElementById("wn-body");
    if (titleEl) titleEl.textContent = `What’s New in Avengers Notepad ${release.version}`;
    if (subEl) subEl.textContent = `Verified Release • ${release.releaseDate || "Date unavailable"}${release.versionCode != null ? ` • versionCode ${release.versionCode}` : ""}`;
    if (bodyEl) {
      bodyEl.innerHTML =
        (release.summary ? `<p style="color:var(--muted);font-size:0.95rem;">${escapeHtml(release.summary)}</p>` : "") +
        renderModalSection("New Features", release.newFeatures) +
        renderModalSection("UI/UX Improvements", release.uiImprovements) +
        renderModalSection("Liquid Glass Design", release.liquidGlass) +
        renderModalSection("Performance Improvements", release.performanceImprovements) +
        renderModalSection("Bug Fixes", release.bugFixes) +
        renderModalSection("Other Changes", release.otherChanges);
    }

    backdrop.classList.add("open");
    backdrop.setAttribute("aria-hidden", "false");

    const closeModal = (persist) => {
      backdrop.classList.remove("open");
      backdrop.setAttribute("aria-hidden", "true");
      if (persist) {
        safeSetSession(SESSION_KEY, release.version);
        safeSetStorage(STORAGE_KEY, release.version);
      }
    };

    const btnCloseX = document.getElementById("wn-close-x");
    const btnClose = document.getElementById("wn-close-btn");
    const btnExplore = document.getElementById("wn-explore-btn");
    const btnHistory = document.getElementById("wn-history-btn");

    if (btnCloseX) btnCloseX.onclick = () => closeModal(true);
    if (btnClose) btnClose.onclick = () => closeModal(true);
    backdrop.onclick = (e) => { if (e.target === backdrop) closeModal(true); };

    if (btnExplore) btnExplore.onclick = () => {
      closeModal(true);
      const target = document.getElementById(`release-${release.version}`);
      if (target) {
        target.classList.add("open");
        const lbl = target.querySelector(".vh-toggle-label");
        if (lbl) lbl.textContent = "Hide details ▲";
        target.scrollIntoView({ behavior: "smooth", block: "start" });
      }
    };
    if (btnHistory) btnHistory.onclick = () => {
      closeModal(true);
      const section = document.getElementById("version-history");
      if (section) section.scrollIntoView({ behavior: "smooth", block: "start" });
    };
  }

  document.addEventListener("DOMContentLoaded", () => {
    const toggle = document.querySelector(".menu-toggle");
    const links = document.querySelector(".nav-links");
    if (toggle && links) toggle.addEventListener("click", () => links.classList.toggle("open"));

    const yearEl = document.getElementById("year");
    if (yearEl) yearEl.textContent = new Date().getFullYear();

    // Load central version-history.json if present on this page
    const needsHistory = document.getElementById("version-history-container") || document.getElementById("whats-new-modal");
    if (!needsHistory) return;

    fetch("data/version-history.json", { cache: "no-store" })
      .then((res) => {
        if (!res.ok) throw new Error("Failed to load version history");
        return res.json();
      })
      .then((data) => {
        versionData = data;
        const releases = Array.isArray(data.releases) ? data.releases : [];
        renderTimeline(releases);

        const latestReleased = releases.find((r) => r.status === "released");
        const manualBtn = document.getElementById("btn-whats-new");
        if (manualBtn) {
          if (latestReleased) {
            manualBtn.addEventListener("click", () => showWhatsNewModal(latestReleased, true));
          } else {
            manualBtn.style.display = "none";
          }
        }

        // Automatically show What's New popup on About page for latest VERIFIED published release
        if (document.body.dataset.page === "about" && latestReleased) {
          setTimeout(() => showWhatsNewModal(latestReleased, false), 350);
        }
      })
      .catch(() => {
        const container = document.getElementById("version-history-container");
        if (container) container.innerHTML = `<p>Version history could not be loaded right now. Check <a href="https://github.com/aanajana000/Avenger-notepad/releases">GitHub Releases</a>.</p>`;
      });
  });
})();
