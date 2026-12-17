const $ = id => document.getElementById(id);
const md = window.markdownit({
  html: false,
  linkify: true,
  breaks: true,
  typographer: false
});

let conversations = [];
let activeId = null;
let pendingFiles = [];
let config = {
  model: "gpt-6.3-astra",
  webSearch: true,
  reasoningEffort: "max",
  hasApiKey: false
};
let busy = false;
let currentAssistantNode = null;
let currentAssistantMessage = null;
let activeDisposers = [];
let saveTimer = null;

function makeId() {
  return crypto.randomUUID ? crypto.randomUUID() : String(Date.now()) + Math.random().toString(16).slice(2);
}
function currentConversation() {
  return conversations.find(item => item.id === activeId) || null;
}
function scheduleSave() {
  clearTimeout(saveTimer);
  saveTimer = setTimeout(async () => {
    try {
      await window.aiApp.saveHistory(conversations);
    } catch (error) {
      console.error("Could not save conversation history:", error);
    }
  }, 250);
}
function newConversation() {
  const conversation = {
    id: makeId(),
    title: "New chat",
    updatedAt: Date.now(),
    messages: []
  };
  conversations.push(conversation);
  activeId = conversation.id;
  pendingFiles = [];
  renderHistory();
  renderConversation();
  renderAttachments();
  scheduleSave();
  $("prompt").focus();
}
function renderHistory() {
  const host = $("history");
  host.replaceChildren();
  [...conversations]
    .sort((a, b) => (b.updatedAt || 0) - (a.updatedAt || 0))
    .forEach(conversation => {
      const button = document.createElement("button");
      button.className = "history-item" + (conversation.id === activeId ? " selected" : "");
      button.title = conversation.title || "New chat";

      const icon = document.createElement("span");
      icon.className = "history-icon";
      icon.textContent = "▱";

      const title = document.createElement("span");
      title.className = "history-title";
      title.textContent = conversation.title || "New chat";

      button.append(icon, title);
      button.addEventListener("click", () => {
        if (busy) return;
        activeId = conversation.id;
        pendingFiles = [];
        renderHistory();
        renderConversation();
        renderAttachments();
      });
      host.appendChild(button);
    });
}
function addMessageNode(message) {
  const row = document.createElement("article");
  row.className = "message " + (message.role === "assistant" ? "assistant" : "user");

  const avatar = document.createElement("div");
  avatar.className = "message-avatar";
  avatar.textContent = message.role === "assistant" ? "A" : "Y";

  const body = document.createElement("div");
  body.className = "message-body";

  const header = document.createElement("div");
  header.className = "message-header";
  const role = document.createElement("strong");
  role.textContent = message.role === "assistant" ? "AI" : "YOU";
  const time = document.createElement("time");
  time.textContent = new Date(message.createdAt || Date.now()).toLocaleTimeString([], {
    hour: "2-digit",
    minute: "2-digit"
  });
  header.append(role, time);

  const content = document.createElement("div");
  content.className = "message-content";
  if (message.content) {
    content.innerHTML = md.render(message.content);
  } else if (message.role === "assistant" && busy) {
    content.innerHTML = '<span class="typing"><i></i><i></i><i></i></span>';
  }

  if (Array.isArray(message.attachments) && message.attachments.length) {
    const chips = document.createElement("div");
    chips.className = "message-files";
    message.attachments.forEach(file => {
      const chip = document.createElement("span");
      chip.textContent = "▧ " + file.name;
      chips.appendChild(chip);
    });
    content.prepend(chips);
  }

  body.append(header, content);
  row.append(avatar, body);
  $("messages").appendChild(row);
  return content;
}
function renderConversation() {
  const conversation = currentConversation();
  const hasMessages = Boolean(conversation && conversation.messages.length);
  $("welcome").classList.toggle("hidden", hasMessages);
  $("chatView").classList.toggle("hidden", !hasMessages);
  $("chatTitle").textContent = conversation ? (conversation.title || "New chat") : "New chat";
  $("messages").replaceChildren();

  if (conversation) {
    conversation.messages.forEach(message => addMessageNode(message));
  }
  scrollToBottom();
}
function scrollToBottom() {
  const view = $("chatView");
  view.scrollTop = view.scrollHeight;
}
function renderAttachments() {
  const tray = $("attachmentTray");
  tray.replaceChildren();
  tray.classList.toggle("hidden", pendingFiles.length === 0);

  pendingFiles.forEach((file, index) => {
    const chip = document.createElement("div");
    chip.className = "attachment-chip";
    const name = document.createElement("span");
    name.textContent = file.name;

    const remove = document.createElement("button");
    remove.type = "button";
    remove.textContent = "×";
    remove.title = "Remove attachment";
    remove.addEventListener("click", () => {
      pendingFiles.splice(index, 1);
      renderAttachments();
    });
    chip.append(name, remove);
    tray.appendChild(chip);
  });
}
function setBusy(value) {
  busy = value;
  $("sendButton").disabled = value;
  $("sendButton").classList.toggle("loading", value);
  $("sendButton").textContent = value ? "…" : "↑";
  $("stopButton").classList.toggle("hidden", !value);
  $("attachButton").disabled = value;
}
function titleFrom(text) {
  const clean = String(text || "").replace(/\s+/g, " ").trim();
  return clean.length > 42 ? clean.slice(0, 42) + "…" : clean || "New chat";
}
function cleanupListeners() {
  activeDisposers.forEach(dispose => dispose());
  activeDisposers = [];
}
function connectListeners(onDelta, onComplete, onError, onStopped) {
  cleanupListeners();
  activeDisposers = [
    window.aiApp.onDelta(onDelta),
    window.aiApp.onComplete(onComplete),
    window.aiApp.onError(onError),
    window.aiApp.onStopped(onStopped)
  ];
}
async function sendMessage(text) {
  if (busy || (!String(text || "").trim() && pendingFiles.length === 0)) return;

  let conversation = currentConversation();
  if (!conversation) {
    conversation = {
      id: makeId(),
      title: "New chat",
      updatedAt: Date.now(),
      messages: []
    };
    conversations.push(conversation);
    activeId = conversation.id;
  }

  const attachments = pendingFiles.map(file => ({ ...file }));
  const content = String(text || "").trim();
  const userMessage = {
    role: "user",
    content,
    attachments,
    createdAt: Date.now()
  };
  conversation.messages.push(userMessage);

  if (conversation.title === "New chat") {
    conversation.title = titleFrom(content || attachments[0]?.name || "New chat");
  }
  conversation.updatedAt = Date.now();

  pendingFiles = [];
  $("prompt").value = "";
  $("prompt").style.height = "auto";
  renderAttachments();
  renderHistory();

  $("welcome").classList.add("hidden");
  $("chatView").classList.remove("hidden");
  addMessageNode(userMessage);

  const assistant = {
    role: "assistant",
    content: "",
    attachments: [],
    createdAt: Date.now()
  };
  conversation.messages.push(assistant);
  conversation.updatedAt = Date.now();
  currentAssistantMessage = assistant;
  currentAssistantNode = addMessageNode(assistant);

  setBusy(true);
  scheduleSave();
  scrollToBottom();

  let accumulated = "";
  let errorSeen = false;

  const updateAssistant = () => {
    if (!currentAssistantNode) return;
    currentAssistantNode.innerHTML = accumulated
      ? md.render(accumulated)
      : '<span class="typing"><i></i><i></i><i></i></span>';
    scrollToBottom();
  };

  connectListeners(
    delta => {
      accumulated += delta;
      assistant.content = accumulated;
      updateAssistant();
    },
    info => {
      if (info && info.model) $("modelTag").textContent = info.model;
    },
    error => {
      errorSeen = true;
      assistant.content = (accumulated ? accumulated + "\n\n" : "") + "**Error:** " + error;
      accumulated = assistant.content;
      updateAssistant();
    },
    () => {}
  );

  const requestMessages = conversation.messages.slice(0, -1).map(message => ({
    role: message.role,
    content: message.content,
    attachments: message.attachments || []
  }));

  try {
    await window.aiApp.send(requestMessages);
    if (!accumulated && !errorSeen) {
      assistant.content = "I did not receive a response. Please try again.";
    }
  } catch (error) {
    if (!errorSeen) {
      assistant.content = (accumulated ? accumulated + "\n\n" : "") + "**Error:** " + error.message;
    }
  } finally {
    cleanupListeners();
    if (currentAssistantNode) {
      currentAssistantNode.innerHTML = assistant.content
        ? md.render(assistant.content)
        : "Response stopped.";
    }
    currentAssistantNode = null;
    currentAssistantMessage = null;
    conversation.updatedAt = Date.now();
    setBusy(false);
    scheduleSave();
    renderHistory();
    scrollToBottom();
  }
}
async function loadSettings() {
  config = await window.aiApp.getSettings();
  $("modelTag").textContent = config.model || "gpt-6.3-astra";
  $("webButton").classList.toggle("active", config.webSearch !== false);
}
async function openSettings() {
  config = await window.aiApp.getSettings();
  $("modelInput").value = config.model || "gpt-6.3-astra";
  $("reasoning").value = config.reasoningEffort || "max";
  $("webSearchSetting").checked = config.webSearch !== false;
  $("keyStatus").textContent = config.hasApiKey
    ? "An API key is encrypted and saved on this PC."
    : "No API key saved.";
  $("apiKey").value = "";
  $("apiKey").placeholder = config.hasApiKey
    ? "Enter a new key to replace the saved key"
    : "Paste API key here";
  $("settingsModal").classList.remove("hidden");
}
function closeSettings() {
  $("settingsModal").classList.add("hidden");
}

$("sendButton").addEventListener("click", () => sendMessage($("prompt").value));
$("prompt").addEventListener("keydown", event => {
  if (event.key === "Enter" && !event.shiftKey) {
    event.preventDefault();
    sendMessage($("prompt").value);
  }
});
$("prompt").addEventListener("input", () => {
  $("prompt").style.height = "auto";
  $("prompt").style.height = Math.min($("prompt").scrollHeight, 180) + "px";
});
$("newChat").addEventListener("click", () => {
  if (!busy) newConversation();
});
$("settingsSidebar").addEventListener("click", openSettings);
$("settingsTop").addEventListener("click", openSettings);
$("closeSettings").addEventListener("click", closeSettings);
$("settingsModal").querySelector(".modal-backdrop").addEventListener("click", closeSettings);

$("saveSettings").addEventListener("click", async () => {
  try {
    config = await window.aiApp.saveSettings({
      apiKey: $("apiKey").value,
      model: $("modelInput").value.trim(),
      reasoningEffort: $("reasoning").value,
      webSearch: $("webSearchSetting").checked
    });
    $("apiKey").value = "";
    $("modelTag").textContent = config.model;
    $("webButton").classList.toggle("active", config.webSearch);
    $("keyStatus").textContent = config.hasApiKey ? "API key encrypted and saved." : "No API key saved.";
    closeSettings();
  } catch (error) {
    alert(error.message);
  }
});
$("removeKey").addEventListener("click", async () => {
  await window.aiApp.clearApiKey();
  config.hasApiKey = false;
  $("keyStatus").textContent = "Saved API key removed.";
  $("apiKey").value = "";
});
$("webButton").addEventListener("click", async () => {
  config.webSearch = !config.webSearch;
  $("webButton").classList.toggle("active", config.webSearch);
  try {
    await window.aiApp.saveSettings({
      model: config.model,
      reasoningEffort: config.reasoningEffort,
      webSearch: config.webSearch
    });
  } catch (error) {
    alert(error.message);
  }
});
$("attachButton").addEventListener("click", async () => {
  try {
    const selected = await window.aiApp.chooseFiles();
    pendingFiles.push(...selected);
    pendingFiles = pendingFiles.slice(0, 8);
    renderAttachments();
  } catch (error) {
    alert(error.message);
  }
});
$("stopButton").addEventListener("click", () => window.aiApp.stop());

document.querySelectorAll(".prompt-card").forEach(button => {
  button.addEventListener("click", () => sendMessage(button.dataset.prompt));
});
document.addEventListener("keydown", event => {
  if ((event.ctrlKey || event.metaKey) && event.key.toLowerCase() === "k") {
    event.preventDefault();
    if (!busy) newConversation();
  }
  if (event.key === "Escape" && !$("settingsModal").classList.contains("hidden")) {
    closeSettings();
  }
});

(async function initialize() {
  try {
    conversations = await window.aiApp.loadHistory();
    conversations = Array.isArray(conversations) ? conversations : [];
    conversations.forEach(conversation => {
      conversation.messages = Array.isArray(conversation.messages) ? conversation.messages : [];
    });
    if (conversations.length) {
      conversations.sort((a, b) => (a.updatedAt || 0) - (b.updatedAt || 0));
      activeId = conversations[conversations.length - 1].id;
    } else {
      newConversation();
    }
    renderHistory();
    renderConversation();
    await loadSettings();
  } catch (error) {
    console.error("AI app initialization failed:", error);
  }
})();
