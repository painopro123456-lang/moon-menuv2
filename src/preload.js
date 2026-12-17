const { contextBridge, ipcRenderer } = require("electron");

function subscribe(channel, callback) {
  const listener = (_event, payload) => callback(payload);
  ipcRenderer.on(channel, listener);
  return () => ipcRenderer.removeListener(channel, listener);
}

contextBridge.exposeInMainWorld("aiApp", {
  getSettings: () => ipcRenderer.invoke("settings:get"),
  saveSettings: values => ipcRenderer.invoke("settings:save", values),
  clearApiKey: () => ipcRenderer.invoke("settings:clear-key"),
  loadHistory: () => ipcRenderer.invoke("history:load"),
  saveHistory: history => ipcRenderer.invoke("history:save", history),
  chooseFiles: () => ipcRenderer.invoke("files:choose"),
  send: messages => ipcRenderer.invoke("chat:send", { messages }),
  stop: () => ipcRenderer.invoke("chat:stop"),
  onDelta: callback => subscribe("chat:delta", callback),
  onComplete: callback => subscribe("chat:complete", callback),
  onError: callback => subscribe("chat:error", callback),
  onStopped: callback => subscribe("chat:stopped", callback)
});
