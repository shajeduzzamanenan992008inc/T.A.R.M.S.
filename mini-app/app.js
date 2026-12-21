(() => {
  const tg = window.Telegram && window.Telegram.WebApp ? window.Telegram.WebApp : null;
  const pill = document.getElementById("connection-pill");
  const tabHistory = ["dashboard"];

  function readPref(key) {
    try { return localStorage.getItem(key); } catch (_) { return null; }
  }

  function writePref(key, value) {
    try { localStorage.setItem(key, value); } catch (_) { /* ignore private-mode storage failures */ }
  }

  function applyTelegramTheme() {
    if (!tg || !tg.themeParams) return;
    if (tg.themeParams.hint_color) {
      document.documentElement.style.setProperty("--tg-hint", tg.themeParams.hint_color);
    }
  }

  function updateStatusPill() {
    if (!pill) return;
    if (!navigator.onLine) {
      pill.textContent = "Offline";
      pill.className = "status-pill offline";
      return;
    }
    if (tg) {
      pill.textContent = "Telegram WebApp";
      pill.className = "status-pill live";
    } else {
      pill.textContent = "Local Preview";
      pill.className = "status-pill";
    }
  }

  function renderDiagnostics() {
    const diagList = document.getElementById("diag-list");
    if (!diagList) return;
    const viewportHeight = (tg && tg.viewportStableHeight) || window.innerHeight;
    const entries = [
      ["Hosting Status", "Deployment-ready bundle (NOT DEPLOYED)"],
      ["Network", navigator.onLine ? "Online" : "Offline"],
      ["Telegram WebApp SDK", tg ? `Available (v${tg.version || "unknown"})` : "Not running inside Telegram"],
      ["initData Present", tg && tg.initData ? "Yes (verify HMAC server-side)" : "No (preview mode)"],
      ["initData Verifier", "Ready in backend/src/security.js"],
      ["Viewport", `${window.innerWidth}×${viewportHeight}`],
      ["Reduced Motion", document.body.classList.contains("reduced-motion") ? "Enabled" : "Disabled"],
    ];
    diagList.textContent = "";
    entries.forEach(([k, v]) => {
      const dt = document.createElement("dt");
      dt.textContent = k;
      const dd = document.createElement("dd");
      dd.textContent = v;
      diagList.appendChild(dt);
      diagList.appendChild(dd);
    });
  }

  // Telegram WebApp SDK initialization (ready, expand, themeParams, BackButton, viewportChanged)
  if (tg) {
    tg.ready();
    tg.expand();
    applyTelegramTheme();
    if (typeof tg.onEvent === "function") {
      tg.onEvent("themeChanged", applyTelegramTheme);
      tg.onEvent("viewportChanged", renderDiagnostics);
    }
    if (tg.BackButton) {
      tg.BackButton.onClick(() => {
        if (tabHistory.length > 1) {
          tabHistory.pop();
          activateTab(tabHistory[tabHistory.length - 1], false);
        } else {
          tg.BackButton.hide();
        }
      });
    }
  }

  updateStatusPill();
  window.addEventListener("online", () => { updateStatusPill(); renderDiagnostics(); });
  window.addEventListener("offline", () => { updateStatusPill(); renderDiagnostics(); });
  window.addEventListener("resize", renderDiagnostics);

  const tabs = document.querySelectorAll(".tab");
  const panels = document.querySelectorAll(".panel");

  function activateTab(target, pushHistory = true) {
    tabs.forEach((t) => {
      const active = t.dataset.tab === target;
      t.classList.toggle("active", active);
      t.setAttribute("aria-selected", String(active));
    });
    panels.forEach((p) => p.classList.toggle("active", p.id === `panel-${target}`));
    if (pushHistory && tabHistory[tabHistory.length - 1] !== target) {
      tabHistory.push(target);
    }
    if (tg && tg.BackButton) {
      if (target === "dashboard") tg.BackButton.hide();
      else tg.BackButton.show();
    }
    if (tg && tg.MainButton) {
      if (target === "ai") {
        tg.MainButton.setText("SEND COMMAND");
        tg.MainButton.show();
      } else {
        tg.MainButton.hide();
      }
    }
  }

  tabs.forEach((tab) => {
    tab.addEventListener("click", () => activateTab(tab.dataset.tab));
  });

  function sendCommand(rawText, outputEl) {
    if (!outputEl) return;
    const clean = String(rawText || "").trim();
    if (!clean) {
      outputEl.textContent = "Enter a command first.";
      return;
    }
    if (!navigator.onLine) {
      outputEl.textContent = "You are offline. Reconnect before sending commands to Telegram.";
      return;
    }
    const payload = JSON.stringify({
      type: "tarms_command",
      text: clean.slice(0, 500),
      note: "Backend MUST verify initData HMAC-SHA256 before executing sensitive actions.",
    });
    if (tg && typeof tg.sendData === "function") {
      try {
        tg.sendData(payload);
        outputEl.textContent = `Sent to Telegram bot: "${clean}"`;
      } catch (_) {
        outputEl.textContent = "Could not send payload through Telegram WebApp. Please try again from chat.";
      }
    } else {
      outputEl.textContent = `Local preview only — prepared payload for bot: "${clean}" (not executed).`;
    }
  }

  const cmdInput = document.getElementById("command-input");
  const aiOut = document.getElementById("ai-output");
  if (tg && tg.MainButton && cmdInput) {
    tg.MainButton.onClick(() => sendCommand(cmdInput.value, aiOut));
  }
  document.getElementById("btn-send-cmd")?.addEventListener("click", () => sendCommand(cmdInput?.value, aiOut));
  document.getElementById("btn-clear-cmd")?.addEventListener("click", () => {
    if (cmdInput) cmdInput.value = "";
    if (aiOut) aiOut.textContent = "Cleared.";
  });

  const ctrlOut = document.getElementById("control-output");
  document.querySelectorAll(".control-tile").forEach((btn) => {
    btn.addEventListener("click", () => sendCommand(btn.dataset.cmd, ctrlOut));
  });

  // Reduced motion preference
  const motionCheck = document.getElementById("pref-motion");
  const prefersReduced = window.matchMedia && window.matchMedia("(prefers-reduced-motion: reduce)").matches;
  const savedMotion = readPref("tarms_reduced_motion");
  const initialReduced = savedMotion === null ? Boolean(prefersReduced) : savedMotion === "1";
  if (motionCheck) {
    motionCheck.checked = initialReduced;
    document.body.classList.toggle("reduced-motion", initialReduced);
    motionCheck.addEventListener("change", () => {
      document.body.classList.toggle("reduced-motion", motionCheck.checked);
      writePref("tarms_reduced_motion", motionCheck.checked ? "1" : "0");
      renderDiagnostics();
    });
  } else if (initialReduced) {
    document.body.classList.add("reduced-motion");
  }

  // Language preference
  const langSel = document.getElementById("pref-lang");
  if (langSel) {
    const saved = readPref("tarms_lang");
    if (saved) langSel.value = saved;
    langSel.addEventListener("change", () => writePref("tarms_lang", langSel.value));
  }

  renderDiagnostics();
})();
