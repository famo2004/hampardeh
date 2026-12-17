const { app, BrowserWindow, ipcMain, dialog, shell, Notification, clipboard } = require('electron');
const path = require('path');
const fs = require('fs');
const os = require('os');
const http = require('http');
const crypto = require('crypto');
const { RoomConnection, normalizeCode } = require('./room');

let win = null;
let conn = null;
let server = null;
let serverPort = 0;
let servePath = null;
let libDir = '';
let libMeta = '';

function createWindow() {
  win = new BrowserWindow({
    width: 1280,
    height: 800,
    minWidth: 980,
    minHeight: 620,
    backgroundColor: '#070B18',
    title: 'WMT',
    webPreferences: {
      preload: path.join(__dirname, 'preload.js'),
      contextIsolation: true,
      nodeIntegration: false
    }
  });
  win.setMenuBarVisibility(false);
  win.loadFile(path.join(__dirname, 'renderer', 'index.html'));
}

function sendToRenderer(channel, data) {
  if (win && !win.isDestroyed()) win.webContents.send(channel, data);
}

function initLibrary() {
  libDir = path.join(app.getPath('userData'), 'films');
  fs.mkdirSync(libDir, { recursive: true });
  libMeta = path.join(app.getPath('userData'), 'films.json');
}

function libList() {
  try {
    const arr = JSON.parse(fs.readFileSync(libMeta, 'utf8'));
    return arr.filter(f => fs.existsSync(f.path));
  } catch (_) {
    return [];
  }
}

function libSave(arr) {
  try { fs.writeFileSync(libMeta, JSON.stringify(arr)); } catch (_) {}
}

function lanIp() {
  const ifs = os.networkInterfaces();
  for (const name of Object.keys(ifs)) {
    for (const a of ifs[name] || []) {
      if (a.family === 'IPv4' && !a.internal && a.address.startsWith('192.168.')) return a.address;
    }
  }
  for (const name of Object.keys(ifs)) {
    for (const a of ifs[name] || []) {
      if (a.family === 'IPv4' && !a.internal) return a.address;
    }
  }
  return null;
}

function startVideoServer() {
  if (server && serverPort) return Promise.resolve(serverPort);
  return new Promise((resolve) => {
    const tryPort = (p) => {
      const s = http.createServer((req, res) => {
        if (!req.url.startsWith('/video') || !servePath || !fs.existsSync(servePath)) {
          res.writeHead(404);
          res.end('not found');
          return;
        }
        const total = fs.statSync(servePath).size;
        const range = req.headers.range;
        let start = 0;
        let end = total - 1;
        let partial = false;
        if (range && range.startsWith('bytes=')) {
          const parts = range.replace('bytes=', '').split('-');
          if (parts[0] === '') {
            start = Math.max(0, total - (parseInt(parts[1] || '0', 10) || 0));
          } else {
            start = parseInt(parts[0], 10) || 0;
            if (parts[1]) end = parseInt(parts[1], 10) || total - 1;
          }
          end = Math.min(end, total - 1);
          start = Math.max(0, start);
          partial = true;
          if (start > end) {
            res.writeHead(416, { 'Content-Range': 'bytes */' + total });
            res.end();
            return;
          }
        }
        const headers = {
          'Content-Type': 'video/mp4',
          'Accept-Ranges': 'bytes',
          'Content-Length': end - start + 1,
          'Access-Control-Allow-Origin': '*'
        };
        if (partial) headers['Content-Range'] = `bytes ${start}-${end}/${total}`;
        res.writeHead(partial ? 206 : 200, headers);
        if (req.method === 'HEAD') { res.end(); return; }
        fs.createReadStream(servePath, { start, end }).pipe(res);
      });
      s.on('error', () => {
        if (p < 8790) tryPort(p + 1);
        else resolve(0);
      });
      s.listen(p, '0.0.0.0', () => {
        server = s;
        serverPort = p;
        resolve(p);
      });
    };
    tryPort(8766);
  });
}

app.whenReady().then(() => {
  try { app.setAppUserModelId('com.famo2004.wmt.desktop'); } catch (_) {}
  initLibrary();
  createWindow();
  app.on('activate', () => {
    if (BrowserWindow.getAllWindows().length === 0) createWindow();
  });
});

app.on('window-all-closed', () => {
  if (conn) conn.close();
  if (server) { try { server.close(); } catch (_) {} }
  app.quit();
});

ipcMain.handle('room:connect', (_e, { code, clientId }) => {
  if (conn) { conn.close(); conn = null; }
  conn = new RoomConnection(normalizeCode(code), clientId,
    (msg) => sendToRenderer('room:message', msg),
    (st) => sendToRenderer('room:status', st)
  );
  return true;
});

ipcMain.on('room:send', (_e, obj) => {
  if (conn) conn.send(obj);
});

ipcMain.on('room:disconnect', () => {
  if (conn) { conn.close(); conn = null; }
});

ipcMain.handle('library:list', () => libList());

ipcMain.handle('library:add', async () => {
  const res = await dialog.showOpenDialog(win, {
    title: 'انتخاب فیلم',
    properties: ['openFile'],
    filters: [{ name: 'ویدیو', extensions: ['mp4', 'm4v', 'webm', 'mov', 'mkv'] }]
  });
  if (res.canceled || !res.filePaths.length) return { canceled: true, list: libList() };
  const src = res.filePaths[0];
  try {
    const name = path.basename(src);
    const ext = (path.extname(src).replace('.', '') || 'mp4').toLowerCase().slice(0, 5);
    const id = crypto.randomUUID().replace(/-/g, '').slice(0, 12);
    const dest = path.join(libDir, id + '.' + ext);
    await fs.promises.copyFile(src, dest);
    const film = { id, name, path: dest, size: fs.statSync(dest).size, addedAt: Date.now() };
    libSave(libList().concat([film]));
    return { canceled: false, film, list: libList() };
  } catch (e) {
    return { canceled: false, error: e.message || 'copy failed', list: libList() };
  }
});

ipcMain.handle('library:remove', (_e, id) => {
  const list = libList();
  const film = list.find(f => f.id === id);
  if (film) { try { fs.unlinkSync(film.path); } catch (_) {} }
  libSave(list.filter(f => f.id !== id));
  return libList();
});

ipcMain.handle('library:serve', async (_e, id) => {
  const list = libList();
  const film = list.find(f => f.id === id);
  if (!film) return { error: 'not found' };
  servePath = film.path;
  const port = await startVideoServer();
  if (!port) return { error: 'no port' };
  const ip = lanIp();
  return {
    url: `http://127.0.0.1:${port}/video`,
    lanUrl: ip ? `http://${ip}:${port}/video` : null,
    title: film.name
  };
});

ipcMain.handle('dialog:subtitle', async () => {
  const res = await dialog.showOpenDialog(win, {
    title: 'انتخاب فایل زیرنویس',
    properties: ['openFile'],
    filters: [{ name: 'زیرنویس', extensions: ['srt', 'vtt'] }]
  });
  if (res.canceled || !res.filePaths.length) return null;
  const p = res.filePaths[0];
  try {
    const text = await fs.promises.readFile(p, 'utf8');
    return { name: path.basename(p), text };
  } catch (e) {
    return null;
  }
});

ipcMain.handle('dialog:video', async () => {
  const res = await dialog.showOpenDialog(win, {
    title: 'انتخاب فیلم',
    properties: ['openFile'],
    filters: [{ name: 'ویدیو', extensions: ['mp4', 'm4v', 'webm', 'mov', 'mkv'] }]
  });
  if (res.canceled || !res.filePaths.length) return null;
  return res.filePaths[0];
});

ipcMain.on('app:notify', (_e, { title, body }) => {
  try {
    if (Notification.isSupported()) new Notification({ title, body }).show();
  } catch (_) {}
});

ipcMain.handle('app:openTelegram', async (_e, text) => {
  try {
    const url = 'https://t.me/famo2004' + (text ? '?text=' + encodeURIComponent(text) : '');
    await shell.openExternal(url);
    return true;
  } catch (_) {
    return false;
  }
});

ipcMain.handle('app:openExternal', async (_e, url) => {
  try { await shell.openExternal(url); return true; } catch (_) { return false; }
});

ipcMain.handle('app:copy', (_e, text) => {
  try { clipboard.writeText(String(text || '')); return true; } catch (_) { return false; }
});

ipcMain.handle('app:info', () => ({ version: app.getVersion(), platform: process.platform }));
