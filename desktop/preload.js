const { contextBridge, ipcRenderer } = require('electron');

contextBridge.exposeInMainWorld('wmt', {
  room: {
    connect: (code, clientId) => ipcRenderer.invoke('room:connect', { code, clientId }),
    send: (obj) => ipcRenderer.send('room:send', obj),
    disconnect: () => ipcRenderer.send('room:disconnect'),
    onMessage: (cb) => ipcRenderer.on('room:message', (_e, msg) => cb(msg)),
    onStatus: (cb) => ipcRenderer.on('room:status', (_e, st) => cb(st))
  },
  library: {
    list: () => ipcRenderer.invoke('library:list'),
    add: () => ipcRenderer.invoke('library:add'),
    remove: (id) => ipcRenderer.invoke('library:remove', id),
    serve: (id) => ipcRenderer.invoke('library:serve', id)
  },
  pickSubtitle: () => ipcRenderer.invoke('dialog:subtitle'),
  pickVideoFile: () => ipcRenderer.invoke('dialog:video'),
  notify: (title, body) => ipcRenderer.send('app:notify', { title, body }),
  openTelegram: (text) => ipcRenderer.invoke('app:openTelegram', text),
  copyText: (text) => ipcRenderer.invoke('app:copy', text),
  openExternal: (url) => ipcRenderer.invoke('app:openExternal', url),
  getInfo: () => ipcRenderer.invoke('app:info')
});
