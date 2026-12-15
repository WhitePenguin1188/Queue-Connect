(() => {
  "use strict";

  const STORAGE_KEY = "queueconnect_web_v1";

  const LANGUAGES = [
    { id: "Hindi", locale: "hi-IN" },
    { id: "Telugu", locale: "te-IN" },
    { id: "English", locale: "en-IN" },
  ];

  const DEFAULTS = {
    business: "Reception",
    language: "Hindi",
    theme: "system",
    templates: {
      smsHindi: "नमस्ते {name}, आपकी बारी अगली है। कृपया तैयार रहें।",
      smsTelugu: "నమస్కారం {name}, మీ వంతు తదుపరి. దయచేసి సిద్ధంగా ఉండండి.",
      smsEnglish: "Hello {name}, you are next in line. Please be ready.",
      waHindi: "नमस्ते {name}! आपकी बारी अगली है। कृपया रिसेप्शन के पास आएं।",
      waTelugu: "నమస్కారం {name}! మీ వంతు తదుపరి. దయచేసి రిసెప్షన్ వద్దకు రండి.",
      waEnglish: "Hello {name}! You are next in line. Please come to reception.",
    },
    scripts: {
      hindi: "नमस्ते! आपकी बारी अगली है। कृपया काउंटर पर आएं।",
      telugu: "నమస్కారం! మీ వంతు తదుపరి. దయచేసి కౌంటర్ వద్దకు రండి.",
      english: "Hello! You are next in line. Please come to the reception counter.",
    },
    queue: [],
  };

  const TEMPLATE_FIELDS = {
    sms: [
      { key: "smsHindi", title: "Hindi SMS", lang: "Hindi" },
      { key: "smsTelugu", title: "Telugu SMS", lang: "Telugu" },
      { key: "smsEnglish", title: "English SMS", lang: "English" },
    ],
    wa: [
      { key: "waHindi", title: "Hindi WhatsApp", lang: "Hindi" },
      { key: "waTelugu", title: "Telugu WhatsApp", lang: "Telugu" },
      { key: "waEnglish", title: "English WhatsApp", lang: "English" },
    ],
  };

  const SCRIPT_FIELDS = [
    { key: "hindi", title: "Option 1 · Hindi", lang: "Hindi" },
    { key: "telugu", title: "Option 2 · Telugu", lang: "Telugu" },
    { key: "english", title: "Option 3 · English", lang: "English" },
  ];

  function loadState() {
    try {
      const raw = localStorage.getItem(STORAGE_KEY);
      if (!raw) return structuredClone(DEFAULTS);
      const parsed = JSON.parse(raw);
      return {
        business: typeof parsed.business === "string" && parsed.business.trim() ? parsed.business : DEFAULTS.business,
        language: LANGUAGES.some((l) => l.id === parsed.language) ? parsed.language : DEFAULTS.language,
        theme: ["system", "light", "dark"].includes(parsed.theme) ? parsed.theme : "system",
        templates: { ...DEFAULTS.templates, ...(parsed.templates || {}) },
        scripts: { ...DEFAULTS.scripts, ...(parsed.scripts || {}) },
        queue: Array.isArray(parsed.queue) ? parsed.queue : [],
      };
    } catch {
      return structuredClone(DEFAULTS);
    }
  }

  let state = loadState();
  let customerName = "";
  let customerPhone = "";

  const els = {
    businessSubtitle: document.getElementById("business-subtitle"),
    statQueueCount: document.getElementById("stat-queue-count"),
    customerName: document.getElementById("customer-name"),
    customerPhone: document.getElementById("customer-phone"),
    languagePicker: document.getElementById("language-picker"),
    smsPreview: document.getElementById("sms-preview"),
    waPreview: document.getElementById("wa-preview"),
    copySmsBtn: document.getElementById("copy-sms-btn"),
    copyWaBtn: document.getElementById("copy-wa-btn"),
    openSmsBtn: document.getElementById("open-sms-btn"),
    openWaBtn: document.getElementById("open-wa-btn"),
    addQueueBtn: document.getElementById("add-queue-btn"),
    queueList: document.getElementById("queue-list"),
    smsEditors: document.getElementById("sms-editors"),
    waEditors: document.getElementById("wa-editors"),
    scriptEditors: document.getElementById("script-editors"),
    saveTemplatesBtn: document.getElementById("save-templates-btn"),
    saveScriptsBtn: document.getElementById("save-scripts-btn"),
    openDialerBtn: document.getElementById("open-dialer-btn"),
    businessName: document.getElementById("business-name"),
    themeSelect: document.getElementById("theme-select"),
    themeToggleBtn: document.getElementById("theme-toggle-btn"),
    saveSettingsBtn: document.getElementById("save-settings-btn"),
    resetDefaultsBtn: document.getElementById("reset-defaults-btn"),
    settingsShortcutBtn: document.getElementById("settings-shortcut-btn"),
    noticeChip: document.getElementById("notice-chip"),
    noticeText: document.getElementById("notice-text"),
    navItems: document.querySelectorAll(".nav-item"),
    tabPanels: document.querySelectorAll(".tab-panel"),
  };

  function persistState() {
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(state));
    } catch {
      showNotice("Could not save to browser storage");
    }
  }

  function showNotice(message) {
    els.noticeText.textContent = message;
    els.noticeChip.classList.remove("hidden");
  }

  function hideNotice() {
    els.noticeChip.classList.add("hidden");
  }

  function getLocale(lang) {
    return (LANGUAGES.find((l) => l.id === lang) || LANGUAGES[2]).locale;
  }

  function renderTemplate(template) {
    const name = customerName.trim() || "Customer";
    return template.replaceAll("{name}", name);
  }

  function currentSmsBody() {
    const key = `sms${state.language}`;
    return renderTemplate(state.templates[key] || "");
  }

  function currentWaBody() {
    const key = `wa${state.language}`;
    return renderTemplate(state.templates[key] || "");
  }

  function applyTheme() {
    if (state.theme === "system") {
      document.documentElement.removeAttribute("data-theme");
    } else {
      document.documentElement.setAttribute("data-theme", state.theme);
    }
    els.themeSelect.value = state.theme;
  }

  function switchTab(tabName) {
    els.tabPanels.forEach((panel) => {
      panel.classList.toggle("active", panel.id === `tab-${tabName}`);
    });
    els.navItems.forEach((btn) => {
      btn.classList.toggle("active", btn.dataset.tab === tabName);
    });
  }

  function renderLanguagePicker() {
    els.languagePicker.replaceChildren();
    LANGUAGES.forEach(({ id }) => {
      const btn = document.createElement("button");
      btn.type = "button";
      btn.className = `chip${state.language === id ? " selected" : ""}`;
      btn.setAttribute("role", "radio");
      btn.setAttribute("aria-checked", String(state.language === id));
      btn.textContent = id;
      btn.addEventListener("click", () => {
        state.language = id;
        persistState();
        renderLanguagePicker();
        updatePreviews();
      });
      els.languagePicker.appendChild(btn);
    });
  }

  function updatePreviews() {
    els.smsPreview.textContent = currentSmsBody();
    els.waPreview.textContent = currentWaBody();
    const hasPhone = customerPhone.trim().length > 0;
    els.openSmsBtn.disabled = !hasPhone;
    els.openWaBtn.disabled = !hasPhone;
    els.openDialerBtn.disabled = !hasPhone;
  }

  function renderQueue() {
    els.statQueueCount.textContent = String(state.queue.length);
    els.queueList.replaceChildren();

    if (state.queue.length === 0) {
      const empty = document.createElement("p");
      empty.className = "muted small-note";
      empty.textContent = "No customers waiting";
      els.queueList.appendChild(empty);
      return;
    }

    state.queue.forEach((entry, index) => {
      const row = document.createElement("div");
      row.className = "queue-item";

      const main = document.createElement("div");
      main.className = "queue-item-main";
      main.title = "Click to load customer into form";
      main.addEventListener("click", () => {
        customerName = entry.name;
        customerPhone = entry.phone || "";
        if (entry.language) state.language = entry.language;
        els.customerName.value = customerName;
        els.customerPhone.value = customerPhone;
        renderLanguagePicker();
        updatePreviews();
        showNotice(`Loaded ${entry.name}`);
      });

      const title = document.createElement("span");
      title.className = "queue-item-title";
      title.textContent = `${index + 1}. ${entry.name}`;
      main.appendChild(title);

      const metaParts = [entry.language, entry.phone].filter(Boolean);
      if (metaParts.length > 0) {
        const sub = document.createElement("span");
        sub.className = "queue-item-sub";
        sub.textContent = metaParts.join(" · ");
        main.appendChild(sub);
      }

      const doneBtn = document.createElement("button");
      doneBtn.type = "button";
      doneBtn.className = "text-btn";
      doneBtn.textContent = "Done";
      doneBtn.addEventListener("click", () => {
        state.queue.splice(index, 1);
        persistState();
        renderQueue();
        showNotice(`${entry.name} marked done`);
      });

      row.append(main, doneBtn);
      els.queueList.appendChild(row);
    });
  }

  function startDictation(lang, onText) {
    const Recognition = window.SpeechRecognition || window.webkitSpeechRecognition;
    if (!Recognition) {
      showNotice("Speech recognition is not supported in this browser");
      return;
    }

    const recognition = new Recognition();
    recognition.lang = getLocale(lang);
    recognition.interimResults = false;
    recognition.maxAlternatives = 1;

    recognition.onstart = () => showNotice(`Listening (${lang})...`);
    recognition.onresult = (event) => {
      const transcript = event.results?.[0]?.[0]?.transcript;
      if (transcript) {
        onText(transcript);
        showNotice("Dictation applied");
      }
    };
    recognition.onerror = (event) => {
      showNotice(`Speech recognition error: ${event.error}`);
    };

    try {
      recognition.start();
    } catch {
      showNotice("Could not start speech recognition");
    }
  }

  function speakText(text, lang) {
    if (!("speechSynthesis" in window)) {
      showNotice("Text-to-Speech is not supported in this browser");
      return;
    }

    window.speechSynthesis.cancel();
    const utterance = new SpeechSynthesisUtterance(text);
    const locale = getLocale(lang);
    utterance.lang = locale;

    const voices = window.speechSynthesis.getVoices();
    const matched = voices.find((v) => v.lang.toLowerCase() === locale.toLowerCase())
      || voices.find((v) => v.lang.toLowerCase().startsWith(locale.split("-")[0]));
    if (matched) utterance.voice = matched;

    utterance.onstart = () => showNotice(`Speaking ${lang} preview...`);
    utterance.onerror = () => showNotice("Could not play voice preview");
    window.speechSynthesis.speak(utterance);
  }

  function createEditorCard({ title, lang, value, onChange, withPreview }) {
    const card = document.createElement("div");
    card.className = "card";

    const heading = document.createElement("h3");
    heading.textContent = title;

    const textarea = document.createElement("textarea");
    textarea.rows = 3;
    textarea.value = value;
    textarea.addEventListener("input", () => onChange(textarea.value));

    const actions = document.createElement("div");
    actions.className = "action-row";

    const dictateBtn = document.createElement("button");
    dictateBtn.type = "button";
    dictateBtn.className = "btn btn-tonal";
    dictateBtn.textContent = "Dictate";
    dictateBtn.addEventListener("click", () => {
      startDictation(lang, (spoken) => {
        textarea.value = spoken;
        onChange(spoken);
      });
    });
    actions.appendChild(dictateBtn);

    if (withPreview) {
      const previewBtn = document.createElement("button");
      previewBtn.type = "button";
      previewBtn.className = "btn btn-primary";
      previewBtn.textContent = "Preview voice";
      previewBtn.addEventListener("click", () => speakText(textarea.value, lang));
      actions.appendChild(previewBtn);
    }

    card.append(heading, textarea, actions);
    return card;
  }

  function renderEditors() {
    els.smsEditors.replaceChildren();
    TEMPLATE_FIELDS.sms.forEach((field) => {
      els.smsEditors.appendChild(createEditorCard({
        title: field.title,
        lang: field.lang,
        value: state.templates[field.key],
        onChange: (val) => {
          state.templates[field.key] = val;
          updatePreviews();
        },
        withPreview: false,
      }));
    });

    els.waEditors.replaceChildren();
    TEMPLATE_FIELDS.wa.forEach((field) => {
      els.waEditors.appendChild(createEditorCard({
        title: field.title,
        lang: field.lang,
        value: state.templates[field.key],
        onChange: (val) => {
          state.templates[field.key] = val;
          updatePreviews();
        },
        withPreview: false,
      }));
    });

    els.scriptEditors.replaceChildren();
    SCRIPT_FIELDS.forEach((field) => {
      els.scriptEditors.appendChild(createEditorCard({
        title: field.title,
        lang: field.lang,
        value: state.scripts[field.key],
        onChange: (val) => {
          state.scripts[field.key] = val;
        },
        withPreview: true,
      }));
    });
  }

  async function copyToClipboard(text, label) {
    try {
      await navigator.clipboard.writeText(text);
      showNotice(`${label} copied to clipboard`);
    } catch {
      showNotice(`Could not copy ${label}`);
    }
  }

  function bindEvents() {
    els.navItems.forEach((btn) => {
      btn.addEventListener("click", () => switchTab(btn.dataset.tab));
    });

    els.settingsShortcutBtn.addEventListener("click", () => switchTab("settings"));
    els.noticeChip.addEventListener("click", hideNotice);

    els.themeToggleBtn.addEventListener("click", () => {
      const order = ["system", "light", "dark"];
      const next = order[(order.indexOf(state.theme) + 1) % order.length];
      state.theme = next;
      applyTheme();
      persistState();
      showNotice(`Theme: ${next}`);
    });

    els.customerName.addEventListener("input", (e) => {
      customerName = e.target.value;
      updatePreviews();
    });

    els.customerPhone.addEventListener("input", (e) => {
      customerPhone = e.target.value;
      updatePreviews();
    });

    els.copySmsBtn.addEventListener("click", () => copyToClipboard(currentSmsBody(), "SMS message"));
    els.copyWaBtn.addEventListener("click", () => copyToClipboard(currentWaBody(), "WhatsApp message"));

    els.openSmsBtn.addEventListener("click", () => {
      const phone = customerPhone.trim();
      if (!phone) {
        showNotice("Enter a phone number first");
        return;
      }
      const body = currentSmsBody();
      window.location.href = `sms:${encodeURIComponent(phone)}?body=${encodeURIComponent(body)}`;
      showNotice("SMS composer opened — review and tap Send");
    });

    els.openWaBtn.addEventListener("click", () => {
      const phone = customerPhone.trim();
      if (!phone) {
        showNotice("Enter a phone number first");
        return;
      }
      const digits = phone.replace(/\D/g, "");
      if (!digits) {
        showNotice("Enter a valid phone number");
        return;
      }
      const url = `https://wa.me/${digits}?text=${encodeURIComponent(currentWaBody())}`;
      window.open(url, "_blank", "noopener,noreferrer");
      showNotice("WhatsApp opened — review and tap Send");
    });

    els.openDialerBtn.addEventListener("click", () => {
      const phone = customerPhone.trim();
      if (!phone) {
        showNotice("Enter a phone number on Home first");
        return;
      }
      window.location.href = `tel:${encodeURIComponent(phone)}`;
      showNotice("Dialer opened");
    });

    els.addQueueBtn.addEventListener("click", () => {
      const name = customerName.trim();
      if (!name) {
        showNotice("Enter a customer name");
        return;
      }
      state.queue.push({
        name,
        phone: customerPhone.trim(),
        language: state.language,
      });
      persistState();
      customerName = "";
      customerPhone = "";
      els.customerName.value = "";
      els.customerPhone.value = "";
      renderQueue();
      updatePreviews();
      showNotice(`${name} added to queue`);
    });

    els.saveTemplatesBtn.addEventListener("click", () => {
      persistState();
      showNotice("Templates saved in browser");
    });

    els.saveScriptsBtn.addEventListener("click", () => {
      persistState();
      showNotice("Call scripts saved in browser");
    });

    els.saveSettingsBtn.addEventListener("click", () => {
      state.business = els.businessName.value.trim() || DEFAULTS.business;
      state.theme = els.themeSelect.value;
      els.businessSubtitle.textContent = state.business;
      applyTheme();
      persistState();
      showNotice("Settings saved in browser");
    });

    els.resetDefaultsBtn.addEventListener("click", () => {
      state.templates = structuredClone(DEFAULTS.templates);
      state.scripts = structuredClone(DEFAULTS.scripts);
      persistState();
      renderEditors();
      updatePreviews();
      showNotice("Templates & call scripts reset to defaults");
    });
  }

  function init() {
    els.businessName.value = state.business;
    els.businessSubtitle.textContent = state.business;
    applyTheme();
    renderLanguagePicker();
    renderEditors();
    renderQueue();
    updatePreviews();
    bindEvents();
  }

  init();
})();
