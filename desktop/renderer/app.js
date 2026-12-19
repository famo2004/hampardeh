/* WMT desktop renderer: home, room (sync + chat + subtitles + library), support. */
(function () {
  'use strict';
  const $ = (id) => document.getElementById(id);
  const wmt = window.wmt;
  const ALPHABET = 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789';
  const video = $('video');
  const subTrack = document.createElement('track');
  subTrack.kind = 'subtitles';
  subTrack.label = 'زیرنویس';
  subTrack.srclang = 'fa';
  video.appendChild(subTrack);

  const state = {
    screen: 'home',
    name: localStorage.getItem('wmt_name') || '',
    roomCode: '',
    isHost: false,
    clientId: localStorage.getItem('wmt_client_id') || newClientId(),
    conn: 'disconnected',
    transportReady: false,
    everReady: false,
    peers: new Map(),
    blocked: new Set(),
    source: null,
    playUri: '',
    loaded: false,
    loadedKey: '',
    messages: [],
    unread: 0,
    drawerOpen: false,
    drawerTab: 'chat',
    typingLocal: false,
    lastTypingSent: 0,
    lastLocalAction: 0,
    lastRemoteSeek: 0,
    lastHelloAt: 0,
    lastTickAt: 0,
    library: [],
    externalSub: null,
    subtitlesOff: false,
    controlsVisible: true,
    controlsTimer: null,
    brightness: 1,
    supportMessages: loadSupport(),
    pendingSeek: null,
    bothLocal: false,
    localCopyUrl: '',
    localCopyName: '',
    subSize: Number(localStorage.getItem('wmt_sub_size') || 20),
    subBg: localStorage.getItem('wmt_sub_bg') || 'rgba(0,0,0,1)',
    subOpacity: Number(localStorage.getItem('wmt_sub_opacity') || 0.8),
    subColor: localStorage.getItem('wmt_sub_color') || '#ffffff',
    subBold: localStorage.getItem('wmt_sub_bold') === '1',
    homeTab: 'watch',
    micLocal: false,
    voiceSeq: 0,
    voice: null,
    approved: false,
    joinHostId: '',
    joinRejected: false,
    pendingGuests: {},
    sharing: false,
    shareStream: null,
    shareTimer: null,
    shareVideo: null,
    remoteShareFrom: '',
    hostId: ''
  };
  localStorage.setItem('wmt_client_id', state.clientId);

  function newClientId() {
    const r = new Uint8Array(10);
    crypto.getRandomValues(r);
    return 'hp' + Array.from(r).map(b => b.toString(16).padStart(2, '0')).join('').slice(0, 20);
  }
  function generateCode() {
    const r = new Uint32Array(8);
    crypto.getRandomValues(r);
    let s = '';
    for (let i = 0; i < 8; i++) s += ALPHABET[r[i] % ALPHABET.length];
    return s;
  }
  function normalizeCode(input) {
    return String(input || '').toUpperCase().split('').filter(c => ALPHABET.includes(c)).join('');
  }
  function prettyCode(code) {
    const c = normalizeCode(code);
    return c.length === 8 ? c.slice(0, 4) + '-' + c.slice(4) : c;
  }
  function fmtTime(ms) {
    ms = Math.max(0, Math.floor(Number(ms) || 0));
    const t = Math.floor(ms / 1000);
    const h = Math.floor(t / 3600), m = Math.floor((t % 3600) / 60), s = t % 60;
    const p = (x) => String(x).padStart(2, '0');
    return h > 0 ? `${h}:${p(m)}:${p(s)}` : `${p(m)}:${p(s)}`;
  }
  function parseTime(str) {
    const n = String(str || '').trim()
      .replace(/[۰-۹]/g, d => String('۰۱۲۳۴۵۶۷۸۹'.indexOf(d)))
      .replace(/[٠-٩]/g, d => String('٠١٢٣٤٥٦٧٨٩'.indexOf(d)));
    if (!n) return null;
    const parts = n.split(':');
    if (parts.length > 3) return null;
    const nums = [];
    for (const p of parts) {
      const s = p.trim();
      if (!/^\d+$/.test(s)) return null;
      nums.push(Number(s));
    }
    if (nums.length === 1) return nums[0] * 1000;
    if (nums.length === 2) return nums[1] < 60 ? (nums[0] * 60 + nums[1]) * 1000 : null;
    return (nums[1] < 60 && nums[2] < 60) ? (nums[0] * 3600 + nums[1] * 60 + nums[2]) * 1000 : null;
  }
  function toast(text) {
    const el = $('toast');
    el.textContent = text;
    el.classList.remove('hidden');
    clearTimeout(toast._t);
    toast._t = setTimeout(() => el.classList.add('hidden'), 2600);
  }
  function showScreen(name) {
    state.screen = name;
    for (const id of ['home', 'support', 'room']) {
      $('screen-' + id).classList.toggle('active', id === name);
    }
  }
  function showModal(id, on) { $(id).classList.toggle('hidden', !on); }

  // ---------------------------------------------------------------- video helpers
  let hls = null;
  function destroyHls() { if (hls) { try { hls.destroy(); } catch (_) {} hls = null; } }
  function currentPosMs() { return state.loaded ? Math.round((video.currentTime || 0) * 1000) : 0; }
  function durationMs() { return state.loaded && isFinite(video.duration) ? Math.round(video.duration * 1000) : 0; }
  function wantsPlaying() { return state.loaded && !video.paused && !video.ended; }
  function playVideo() { const p = video.play(); if (p && p.catch) p.catch(() => {}); }
  function pauseVideo() { video.pause(); }
  function seekVideo(ms) {
    if (!state.loaded) return;
    const dur = durationMs();
    let t = Math.max(0, Math.round(ms));
    if (dur > 0) t = Math.min(t, dur);
    try { video.currentTime = t / 1000; } catch (_) {}
  }
  function applyRemoteSync(pos, playing, seek) {
    if (!state.loaded) return;
    try { video.playbackRate = 1; } catch (_) {}
    const diff = Math.abs(currentPosMs() - pos);
    if (seek || diff > 1800) {
      seekVideo(pos);
      state.lastRemoteSeek = Date.now();
    }
    if (playing) playVideo(); else pauseVideo();
  }
  function applyTick(pos, playing) {
    if (!state.loaded) return;
    const now = Date.now();
    if (now - state.lastLocalAction < 900) return;
    const safe = Math.max(0, pos);
    const target = playing ? safe + 120 : safe;
    const ready = video.readyState >= 2 || video.ended;
    if (wantsPlaying() !== playing) {
      try { video.playbackRate = 1; } catch (_) {}
      seekVideo(target);
      if (playing) playVideo(); else pauseVideo();
      state.lastRemoteSeek = now;
      return;
    }
    if (!playing || !ready) {
      try { video.playbackRate = 1; } catch (_) {}
      return;
    }
    const diff = target - currentPosMs();
    const absDiff = Math.abs(diff);
    if (absDiff > 1400) {
      if (now - state.lastRemoteSeek > 1800) {
        try { video.playbackRate = 1; } catch (_) {}
        seekVideo(target);
        state.lastRemoteSeek = now;
      }
    } else if (absDiff > 160) {
      const rate = Math.max(0.92, Math.min(1.08, 1 + diff / 4500));
      try {
        if (Math.abs(video.playbackRate - rate) > 0.01) video.playbackRate = rate;
      } catch (_) {}
    } else {
      try { if (Math.abs(video.playbackRate - 1) > 0.005) video.playbackRate = 1; } catch (_) {}
    }
  }
  video.addEventListener('play', () => updateControls());
  video.addEventListener('pause', () => updateControls());
  video.addEventListener('timeupdate', () => updateTimes());
  video.addEventListener('durationchange', () => updateTimes());
  video.addEventListener('loadedmetadata', () => { applyActiveSubtitle(); updateTimes(); });
  video.addEventListener('error', () => { if (state.loaded) toast('فیلم پخش نشد. لینک یا فایل را بررسی کن.'); });

  function resetSubtitleTrack() {
    try { subTrack.src = ''; if (subTrack.track) subTrack.track.mode = 'disabled'; } catch (_) {}
  }
  function srtToVtt(text) {
    let t = String(text || '').replace(/^\uFEFF/, '').replace(/\r/g, '');
    if (!/^WEBVTT/.test(t.trim())) t = 'WEBVTT\n\n' + t;
    return t.replace(/(\d{2}:\d{2}:\d{2}),(\d{3})/g, '$1.$2');
  }
  function applyActiveSubtitle() {
    try {
      if (state.externalSub && !state.subtitlesOff) {
        if (subTrack.src !== state.externalSub.url) subTrack.src = state.externalSub.url;
        if (subTrack.track) subTrack.track.mode = 'showing';
      } else if (subTrack.track) {
        subTrack.track.mode = 'disabled';
      }
      // Enable embedded subtitle/caption tracks that the browser exposes.
      const tracks = video.textTracks;
      if (tracks) {
        for (let i = 0; i < tracks.length; i++) {
          const t = tracks[i];
          if (t === subTrack.track) continue;
          if (t.kind === 'subtitles' || t.kind === 'captions') {
            t.mode = state.subtitlesOff ? 'disabled' : 'showing';
          }
        }
      }
    } catch (_) {}
  }

  function applySource(src, localUrl) {
    if (!src) return;
    let url = localUrl || src.url || '';
    let dispTitle = src.title || url;
    if (src.kind === 'both') {
      if (localUrl) { state.localCopyUrl = localUrl; }
      else if (state.localCopyUrl) { url = state.localCopyUrl; }
      else {
        state.source = { kind: 'both', title: dispTitle, url: '' };
        state.pendingBothTitle = dispTitle;
        state.loaded = false;
        updateSourceUi();
        $('empty-room').classList.remove('hidden');
        $('empty-prompt').textContent = 'نسخه‌ی فیلم خودت را انتخاب کن' + (dispTitle ? ' (' + dispTitle + ')' : '');
        return;
      }
      if (!localUrl) url = state.localCopyUrl;
      dispTitle = state.localCopyName || dispTitle;
    }
    if (!url) return;
    state.source = { kind: src.kind || 'url', url: src.url || url, title: dispTitle };
    state.playUri = url;
    state.loaded = true;
    state.loadedKey = url;
    destroyHls();
    pauseVideo();
    if (/\.m3u8(\?|$)/i.test(url) && window.Hls && window.Hls.isSupported()) {
      hls = new window.Hls();
      hls.loadSource(url);
      hls.attachMedia(video);
    } else {
      video.src = url;
      video.load();
    }
    seekVideo(0);
    applyActiveSubtitle();
    $('empty-room').classList.add('hidden');
    updateSourceUi();
    updateControls();
  }
  function updateSourceUi() {
    if (state.source) {
      $('empty-room').classList.add('hidden');
    } else {
      $('empty-room').classList.remove('hidden');
    }
  }
  function destroyVideo() {
    destroyHls();
    pauseVideo();
    try { video.removeAttribute('src'); video.load(); } catch (_) {}
    state.loaded = false;
    state.source = null;
    state.playUri = '';
    state.messages = [];
    state.brightness = 1;
    video.style.filter = 'none';
    resetSubtitleTrack();
    updateSourceUi();
  }

  // ---------------------------------------------------------------- transport & protocol
  function me() { return { id: state.clientId, name: state.name || 'کاربر' }; }
  function send(obj) {
    if (!state.transportReady) return;
    if (!obj.from) obj.from = state.clientId;
    if (!obj.name) obj.name = state.name || 'کاربر';
    wmt.room.send(obj);
  }
  function ensureVoice() {
    if (!state.voice) {
      state.voice = new WMTVoice.VoiceClient({
        onFrame: (b64) => { if (state.micLocal) send({ t: 'voice_frame', seq: state.voiceSeq++, data: b64 }); },
        onError: (msg) => { toast('خطای میکروفون: ' + msg); setMic(false); }
      });
    }
    return state.voice;
  }
  async function setMic(on) {
    if (on === state.micLocal) return;
    if (on) {
      pauseForTalk();
      state.micLocal = true;
      const v = ensureVoice();
      v.setMuted(true);
      const ok = await v.start();
      if (!ok) { state.micLocal = false; updateMicButton(); return; }
      sendPresence();
      toast('میکروفون روشن شد؛ فیلم برای همه متوقف شد');
    } else {
      state.micLocal = false;
      try { state.voice?.setMuted(false); state.voice?.stop(); } catch (_) {}
      send({ t: 'voice_stop' });
      sendPresence();
    }
    updateMicButton();
  }
  function updateMicButton() {
    const b = $('btn-mic');
    if (b) { b.textContent = state.micLocal ? '🎙️' : '🎤'; b.classList.toggle('on', state.micLocal); }
  }
  function buildHello() {
    return { t: 'hello', from: state.clientId, name: state.name || 'کاربر', role: state.isHost ? 'host' : 'guest', mic: state.micLocal, typing: state.typingLocal, pending: !state.approved, noapproval: false };
  }
  function sendPresence() { send({ t: 'presence', mic: state.micLocal, typing: state.typingLocal }); }
  function masterId() {
    if (state.isHost) return state.clientId;
    if (state.hostId) return state.hostId;
    const ids = [state.clientId].concat(Array.from(state.peers.keys()));
    ids.sort();
    return ids[0] || state.clientId;
  }
  function isMaster() { return masterId() === state.clientId; }
  function sendStateTo(toId) {
    send({ t: 'state', to: toId, playing: wantsPlaying(), pos: currentPosMs(), source: state.source || null });
  }
  function broadcastSync(pos, playing, seek) {
    send({ t: 'sync', pos: Math.max(0, Math.round(pos)), playing: !!playing, seek: !!seek });
  }
  function peerTalkStarted() {
    if (state.loaded && !video.paused) { pauseVideo(); updateControls(); }
  }
  function pauseForTalk() {
    if (!state.loaded) return;
    if (!video.paused) {
      const pos = currentPosMs();
      pauseVideo();
      state.lastLocalAction = Date.now();
      broadcastSync(pos, false, false);
      updateControls();
    }
  }
  function removePeer(id) {
    if (state.peers.delete(id)) { renderPeople(); renderTyping(); updateStatusUi(); }
  }
  const REACTION_EMOJI = { laugh: '😂', wow: '😮', fire: '🔥', bomb: '💣', cry: '😢' };
  function showReaction(emoji) {
    const layer = document.getElementById('reaction-layer');
    if (!layer || !emoji) return;
    const el = document.createElement('span');
    el.className = 'floating-reaction';
    el.textContent = emoji;
    layer.appendChild(el);
    setTimeout(() => el.remove(), 2900);
  }
  function sendReaction(key) {
    if (!REACTION_EMOJI[key]) return;
    send({ t: 'reaction', emoji: key });
    showReaction(REACTION_EMOJI[key]);
  }
  function sendChat(raw) {
    const text = String(raw || '').trim();
    if (!text) return;
    const cut = text.slice(0, 2000);
    if (state.typingLocal) { state.typingLocal = false; }
    send({ t: 'chat', text: cut });
    addMessage(cut, true, state.name || 'من');
    sendPresence();
  }
  function notifyTyping() {
    const now = Date.now();
    if (!state.typingLocal) {
      state.typingLocal = true;
      state.lastTypingSent = now;
      pauseForTalk();
      sendPresence();
    } else if (now - state.lastTypingSent > 1200) {
      state.lastTypingSent = now;
      sendPresence();
    }
    clearTimeout(notifyTyping._t);
    notifyTyping._t = setTimeout(() => stopTyping(), 2500);
  }
  function stopTyping() {
    clearTimeout(notifyTyping._t);
    if (!state.typingLocal) return;
    state.typingLocal = false;
    sendPresence();
  }

  function kickPeer(id) {
    if (!state.isHost || !id) return;
    if (state.blocked) state.blocked.add(id);
    if (state.pendingGuests) delete state.pendingGuests[id];
    state.peers.delete(id);
    send({ t: 'kick', to: id, name: state.name || 'کاربر' });
    renderPeople();
    renderTyping();
    updateStatusUi();
    if (typeof renderPending === 'function') renderPending();
  }
  function roomShareLink() {
    const code = String(state.roomCode || '').trim();
    return 'https://famo2004.github.io/wmt/?room=' + encodeURIComponent(code);
  }
  function copyRoomLink() {
    const link = roomShareLink();
    if (typeof wmt !== 'undefined' && wmt.copyText) {
      wmt.copyText(link).then(() => toast('لینک اتاق کپی شد'));
      return;
    }
    try {
      if (navigator.clipboard && navigator.clipboard.writeText) {
        navigator.clipboard.writeText(link).then(() => toast('لینک اتاق کپی شد')).catch(() => toast('کپی نشد: ' + link));
        return;
      }
    } catch (_) {}
    toast('لینک اتاق: ' + link);
  }
  function shareRoomLink() {
    const link = roomShareLink();
    const text = 'بیا با هم فیلم ببینیم! کد اتاق: ' + (typeof prettyCode === 'function' ? prettyCode(state.roomCode) : state.roomCode);
    if (navigator.share) {
      navigator.share({ title: 'WMT', text, url: link }).catch(() => copyRoomLink());
    } else {
      copyRoomLink();
    }
  }
  function renderPending() {
    try { if (state.screen === 'room') { /* keep members list updated */ } } catch (_) {}
    const box = $('pending-list');
    if (!box) return;
    const ids = Object.keys(state.pendingGuests || {});
    if (!ids.length) { showModal('pending-dialog', false); return; }
    box.innerHTML = '';
    $('pending-title').textContent = 'درخواست‌های ورود (' + ids.length + ')';
    for (const id of ids) {
      const g = state.pendingGuests[id];
      const row = document.createElement('div');
      row.className = 'pending-row';
      const nm = document.createElement('div');
      nm.className = 'pending-name';
      nm.textContent = g.name || 'کاربر';
      const allow = document.createElement('button');
      allow.className = 'btn primary small';
      allow.textContent = 'اجازه بده';
      allow.addEventListener('click', () => approveGuest(id));
      const rej = document.createElement('button');
      rej.className = 'btn outline small';
      rej.textContent = 'رد کن';
      rej.addEventListener('click', () => rejectGuest(id));
      row.appendChild(nm); row.appendChild(allow); row.appendChild(rej);
      box.appendChild(row);
    }
    showModal('pending-dialog', true);
    try { renderPeople(); } catch (_) {}
  }
  function approveGuest(id) {
    const g = state.pendingGuests[id];
    if (!g) return;
    delete state.pendingGuests[id];
    if (state.peers.size >= 7) {
      send({ t: 'join_reject', to: id, name: state.name || 'کاربر' });
      renderPending();
      return;
    }
    state.peers.set(id, { id, name: g.name || 'کاربر', lastSeen: Date.now(), micOn: false, typing: false, typingUntil: 0 });
    send({ t: 'join_ok', to: id, name: state.name || 'کاربر', role: 'host' });
    sendStateTo(id);
    renderPending();
    renderPeople();
    updateStatusUi();
  }
  function rejectGuest(id) {
    delete state.pendingGuests[id];
    send({ t: 'join_reject', to: id, name: state.name || 'کاربر' });
    renderPending();
  }
  function updateWaitingUi() {
    const ov = $('waiting-overlay');
    if (!ov) return;
    const show = !state.isHost && !state.approved;
    ov.classList.toggle('hidden', !show);
    if (show) {
      $('waiting-code').textContent = typeof prettyCode === 'function' ? prettyCode(state.roomCode) : (typeof R !== 'undefined' ? R.prettyCode(state.roomCode) : state.roomCode);
      $('waiting-title').textContent = state.joinRejected ? 'درخواست شما رد شد' : 'در انتظار تایید میزبان';
      $('waiting-text').textContent = state.joinRejected ? 'میزبان اجازه‌ی ورود نداد. می‌توانید خارج شوید.' : 'لطفاً منتظر بمانید تا میزبان ورود شما را تایید کند...';
    }
  }
  function handleStatus(st) {
    if (state.screen !== 'room') return;
    if (st.phase === 'ready') {
      state.transportReady = true;
      state.everReady = true;
      state.lastHelloAt = 0;
      send(buildHello());
      updateStatusUi();
    } else if (st.phase === 'connecting') {
      state.transportReady = false;
      updateStatusUi();
    }
  }
  function handleMessage(msg) {
    if (!msg || typeof msg !== 'object') return;
    const type = msg.t || '';
    if (type === 'room_full') { showModal('room-full', true); return; }
    if (type === 'room_closed') { toast('میزبان اتاق را بست.'); leaveRoom(); return; }
    const from = msg.from || '';
    if (!from || from === state.clientId) return;
    const to = msg.to || '';
    if (to && to !== state.clientId) return;
    if (state.blocked && state.blocked.has(from)) return;
    const now = Date.now();
    const msgName = String(msg.name || '').trim();
    if (type === 'join_pending') { if (!state.isHost && !state.joinHostId) state.joinHostId = from; return; }
    if (type === 'join_ok') {
      if (state.isHost) return;
      state.joinHostId = from;
      state.hostId = from;
      if (!state.approved) {
        state.approved = true; state.joinRejected = false;
        if (!state.peers.has(from)) state.peers.set(from, { id: from, name: msgName || 'میزبان', lastSeen: Date.now(), micOn: false, typing: false, typingUntil: 0 });
        send(buildHello());
        updateWaitingUi(); renderPeople(); updateStatusUi();
      }
      return;
    }
    if (type === 'kick') { if (!state.isHost && to === state.clientId) { toast('میزبان شما را از اتاق حذف کرد.'); leaveRoom(); } return; }
    if (type === 'join_reject') { if (!state.isHost) { state.joinRejected = true; state.approved = false; updateWaitingUi(); } return; }
    if (!state.isHost && !state.approved) return;
    let peer = state.peers.get(from);
    if (!peer) {
      if (state.isHost && !msg.noapproval) {
        const pend = state.pendingGuests[from];
        if (!pend) {
          state.pendingGuests[from] = { id: from, name: msgName || 'کاربر', lastSeen: now };
          send({ t: 'join_pending', to: from, name: state.name || 'کاربر', role: 'host' });
          renderPending();
          try { wmt.notify('درخواست ورود', (msgName || 'کاربر') + ' می‌خواهد وارد اتاق شود'); } catch (_) {}
        } else { pend.lastSeen = now; if (msgName) pend.name = msgName; }
        return;
      }
      if (state.peers.size >= 7) {
        if (!to) send({ t: 'full', to: from });
        return;
      }
      const roleHost = msg.role === 'host';
      if (roleHost) state.hostId = from;
      peer = { id: from, name: msgName || 'کاربر', lastSeen: now, micOn: false, typing: false, typingUntil: 0, role: roleHost ? 'host' : 'guest' };
      state.peers.set(from, peer);
      if (state.isHost) {
        if (msg.noapproval) send({ t: 'join_ok', to: from, name: state.name || 'کاربر', role: 'host' });
        sendStateTo(from);
      }
      renderPeople();
    } else {
      peer.lastSeen = now;
      if (msg.role === 'host') { peer.role = 'host'; state.hostId = from; }
      if (msgName && msgName !== peer.name) { peer.name = msgName; renderPeople(); renderMessages(); }
      if (state.isHost && msg.pending) {
        // Guest still waiting (join_ok lost): resend approval and room state.
        send({ t: 'join_ok', to: from, name: state.name || 'کاربر', role: 'host' });
        sendStateTo(from);
      }
    }
    if (typeof msg.mic === 'boolean') {
      if (msg.mic && !peer.micOn) { peer.micOn = true; peerTalkStarted(); } else if (!msg.mic) { peer.micOn = false; }
      renderPeople();
    }
    if (typeof msg.typing === 'boolean') {
      peer.typing = msg.typing;
      peer.typingUntil = msg.typing ? now + 4500 : 0;
      if (msg.typing) peerTalkStarted();
      renderTyping(); renderPeople();
    }
    switch (type) {
      case 'hello':
      case 'presence':
        break;
      case 'chat': {
        const text = String(msg.text || '').trim().slice(0, 2000);
        if (text) {
          addMessage(text, false, peer.name);
          wmt.notify(peer.name, text);
        }
        break;
      }
      case 'reaction': showReaction(REACTION_EMOJI[String(msg.emoji || '')]); break;
      case 'sync': applyRemoteSync(Number(msg.pos) || 0, !!msg.playing, !!msg.seek); break;
      case 'tick': if (!isMaster()) applyTick(Number(msg.pos) || 0, !!msg.playing); break;
      case 'source': if (msg.source) applySource(msg.source); break;
      case 'state': {
        if (msg.source) applySource(msg.source);
        if (state.loaded) {
          seekVideo(Math.max(0, Number(msg.pos) || 0));
          if (msg.playing) playVideo(); else pauseVideo();
          state.lastRemoteSeek = Date.now();
        }
        break;
      }
      case 'full': if (to === state.clientId) showModal('room-full', true); break;
      case 'jpeg_cfg': showRemoteShare(from); break;
      case 'jpeg_frame': showRemoteShare(from, String(msg.data || '')); break;
      case 'jpeg_stop': hideRemoteShare(from); break;
      case 'voice_frame': if (state.voice) state.voice.onRemoteFrame(from, String(msg.data || '')); break;
      case 'voice_stop': if (state.voice) state.voice.onRemoteStop(from); break;
      case 'bye': removePeer(from); break;
      default: break;
    }
    updateStatusUi();
    renderPeople();
  }
  wmt.room.onMessage(handleMessage);
  wmt.room.onStatus(handleStatus);

  setInterval(housekeeping, 500);
  function housekeeping() {
    if (state.screen !== 'room' || !state.transportReady) return;
    const now = Date.now();
    if (now - state.lastHelloAt >= 1800) {
      state.lastHelloAt = now;
      send(buildHello());
    }
    let changed = false;
    for (const [id, p] of Array.from(state.peers.entries())) {
      if (now - p.lastSeen > 9000) { state.peers.delete(id); changed = true; continue; }
      if (p.typing && p.typingUntil && now > p.typingUntil) { p.typing = false; p.typingUntil = 0; changed = true; }
    }
    if (state.isHost && state.pendingGuests) {
      let pchanged = false;
      for (const id of Object.keys(state.pendingGuests)) { if (now - state.pendingGuests[id].lastSeen > 120000) { delete state.pendingGuests[id]; pchanged = true; } }
      if (pchanged) renderPending();
    }
    if (changed) { renderPeople(); renderTyping(); updateStatusUi(); }
    if (isMaster() && state.loaded && state.peers.size > 0 && now - state.lastTickAt >= 1000) {
      state.lastTickAt = now;
      send({ t: 'tick', pos: currentPosMs(), playing: wantsPlaying() });
    }
    updateStatusUi();
  }

  // ---------------------------------------------------------------- room entry / exit
  function enterRoom(code, isHost, bothLocal) {
    state.roomCode = code;
    state.isHost = isHost;
    state.bothLocal = !!bothLocal;
    state.localCopyUrl = '';
    state.localCopyName = '';
    state.pendingBothTitle = '';
    state.conn = 'connecting';
    state.transportReady = false;
    state.everReady = false;
    state.approved = isHost;
    state.joinHostId = '';
    state.joinRejected = false;
    state.pendingGuests = {};
    showModal('pending-dialog', false);
    state.peers.clear();
    state.blocked.clear();
    state.messages = [];
    state.unread = 0;
    state.drawerOpen = false;
    state.drawerTab = 'chat';
    state.typingLocal = false;
    state.lastLocalAction = 0;
    state.lastRemoteSeek = 0;
    state.lastHelloAt = 0;
    state.lastTickAt = 0;
    destroyVideo();
    $('chat-input').value = '';
    video.style.filter = 'none';
    wmt.room.connect(code, state.clientId);
    showScreen('room');
    $('empty-code').textContent = prettyCode(code);
    $('empty-actions').innerHTML = '';
    const btn = document.createElement('button');
    btn.className = 'btn primary big';
    btn.textContent = state.bothLocal ? '🎬 انتخاب نسخه‌ی فیلم خودت' : '🔗 انتخاب لینک فیلم';
    btn.addEventListener('click', () => openSourceDialog());
    $('empty-actions').appendChild(btn);
    $('empty-prompt').textContent = state.bothLocal
      ? 'هر دو فیلم را دارید: هر دستگاه نسخه‌ی محلی خودش را پخش می‌کند و فقط کنترل و چت از اینترنت رد می‌شود.'
      : 'کد اتاق را برای بقیه بفرست تا وارد شوند.';
    $('btn-close-room').classList.toggle('hidden', !isHost);
    stopShare();
    hideRemoteShare();
    state.micLocal = false;
    try { state.voice?.stop(); } catch (_) {}
    ensureVoice().ensurePlayback();
    updateMicButton();
    rememberRoom(code, isHost, state.bothLocal);
    updateRoomHeader();
    renderMessages();
    renderPeople();
    renderTyping();
    updateStatusUi();
    updateControls();
    resetControlsTimer();
    renderPending();
    updateWaitingUi();
  }
  function rememberRoom(code, isHost, bothLocal) {
    try {
      let list = loadRecent().filter(r => !(r.code === code && !!r.isHost === !!isHost && !!r.bothLocal === !!bothLocal));
      list.unshift({ code, isHost: !!isHost, bothLocal: !!bothLocal, ts: Date.now() });
      list = list.slice(0, 8);
      localStorage.setItem('wmt_recent_rooms', JSON.stringify(list));
      renderRecent();
    } catch (_) {}
  }
  function loadRecent() {
    try { return JSON.parse(localStorage.getItem('wmt_recent_rooms') || '[]'); } catch (_) { return []; }
  }
  function renderRecent() {
    const card = $('recent-card');
    const list = $('recent-list');
    if (!card || !list) return;
    const rooms = loadRecent();
    card.classList.toggle('hidden', rooms.length === 0);
    list.innerHTML = '';
    for (const r of rooms.slice(0, 5)) {
      const row = document.createElement('div');
      row.className = 'lib-row clickable';
      const info = document.createElement('div');
      info.className = 'lib-info';
      const nm = document.createElement('div');
      nm.className = 'lib-name';
      nm.textContent = prettyCode(r.code);
      const sub = document.createElement('div');
      sub.className = 'lib-size';
      sub.textContent = (r.bothLocal ? 'هر دو فیلم را داریم · ' : '') + (r.isHost ? 'میزبان' : 'مهمان');
      info.appendChild(nm); info.appendChild(sub);
      row.appendChild(info);
      const join = document.createElement('button');
      join.className = 'btn outline small';
      join.textContent = 'ورود دوباره';
      join.addEventListener('click', (ev) => {
        ev.stopPropagation();
        if (!requireName()) return;
        enterRoom(r.code, !!r.isHost, !!r.bothLocal);
      });
      row.appendChild(join);
      const del = document.createElement('button');
      del.className = 'btn ghost small';
      del.textContent = 'حذف';
      del.addEventListener('click', (ev) => {
        ev.stopPropagation();
        const rest = loadRecent().filter(x => !(x.code === r.code && !!x.isHost === !!r.isHost && !!x.bothLocal === !!r.bothLocal));
        localStorage.setItem('wmt_recent_rooms', JSON.stringify(rest));
        renderRecent();
      });
      row.appendChild(del);
      row.addEventListener('click', () => { if (requireName()) enterRoom(r.code, !!r.isHost, !!r.bothLocal); });
      list.appendChild(row);
    }
  }
  function leaveRoom() {
    try { send({ t: 'bye' }); } catch (_) {}
    wmt.room.disconnect();
    state.transportReady = false;
    stopShare();
    hideRemoteShare();
    state.micLocal = false;
    try { state.voice?.stop(); } catch (_) {}
    updateMicButton();
    state.peers.clear();
    state.conn = 'disconnected';
    state.drawerOpen = false;
    destroyVideo();
    state.approved = true;
    updateWaitingUi();
    showModal('pending-dialog', false);
    showScreen('home');
    refreshLibrary();
  }
  function updateRoomHeader() {
    $('code-chip').textContent = prettyCode(state.roomCode);
  }
  function updateStatusUi() {
    const count = 1 + state.peers.size;
    $('people-count').textContent = count + '/8';
    const row = $('status-row');
    row.innerHTML = '';
    if (!state.transportReady) {
      row.appendChild(pill(state.everReady ? 'اتصال قطع شد. دوباره وصل می‌شوم...' : 'در حال اتصال...', true));
      return;
    }
    if (state.peers.size === 0) {
      row.appendChild(pill(state.isHost ? 'منتظر ورود بقیه...' : 'منتظر میزبان...', true));
    } else {
      row.appendChild(pill('متصل', false));
    }
  }
  function pill(text, spinner) {
    const d = document.createElement('div');
    d.className = 'status-pill';
    d.textContent = (spinner ? '⏳ ' : '✓ ') + text;
    return d;
  }

  // ---------------------------------------------------------------- local controls
  function localSync(pos, playing, seek) {
    try { video.playbackRate = 1; } catch (_) {}
    state.lastLocalAction = Date.now();
    broadcastSync(pos, playing, seek);
  }
  function togglePlay() {
    if (!state.loaded) return;
    let pos = currentPosMs();
    let playing;
    let seekFlag = false;
    if (video.ended) { seekVideo(0); pos = 0; playVideo(); playing = true; seekFlag = true; }
    else if (!video.paused) { pauseVideo(); playing = false; }
    else { playVideo(); playing = true; }
    localSync(pos, playing, seekFlag);
    updateControls();
  }
  function seekTo(ms) {
    if (!state.loaded) return;
    const dur = durationMs();
    let t = Math.max(0, Math.round(ms));
    if (dur > 0) t = Math.min(t, dur);
    seekVideo(t);
    localSync(t, wantsPlaying(), true);
    updateControls();
  }
  function skipBy(delta) { if (state.loaded) seekTo(currentPosMs() + delta); }
  function setUrlSource(raw) {
    const url = String(raw || '').trim();
    if (!/^https?:\/\//i.test(url)) return false;
    const title = url.split('?')[0].replace(/\/+$/, '').split('/').pop() || url;
    const src = { kind: 'url', url, title };
    applySource(src);
    send({ t: 'source', source: src });
    return true;
  }
  async function useLibraryFilm(film) {
    const res = await wmt.library.serve(film.id);
    if (!res || res.error) { toast('پخش فیلم ممکن نشد'); return; }
    if (state.bothLocal) {
      state.localCopyUrl = res.url;
      state.localCopyName = film.name;
      const src = { kind: 'both', title: film.name, url: '' };
      applySource(src, res.url);
      send({ t: 'source', source: src });
      return;
    }
    const src = { kind: 'lan', url: res.lanUrl || res.url, title: film.name };
    applySource(src, res.url);
    send({ t: 'source', source: src });
  }

  function updateControls() {
    $('btn-play').textContent = wantsPlaying() ? '⏸' : '▶';
    $('controls-layer').classList.toggle('dim', !state.controlsVisible);
    updateTimes();
    if (wantsPlaying()) resetControlsTimer();
  }
  let sliderDragging = false;
  function updateTimes() {
    const dur = durationMs();
    const cur = sliderDragging ? Number($('seek-slider').value) / 1000 * dur : currentPosMs();
    $('time-cur').textContent = fmtTime(cur);
    $('time-dur').textContent = fmtTime(dur);
    if (!sliderDragging) $('seek-slider').value = dur > 0 ? String(Math.round(cur / dur * 1000)) : '0';
  }
  function updateSubtitleOverlay() {
    const el = $('subtitle-overlay');
    if (!el) return;
    if (state.subtitlesOff) { el.classList.add('hidden'); el.textContent = ''; return; }
    const texts = [];
    try {
      const tracks = video.textTracks;
      if (tracks) {
        for (let i = 0; i < tracks.length; i++) {
          const t = tracks[i];
          if (t.kind !== 'subtitles' && t.kind !== 'captions') continue;
          if (t.mode !== 'showing' || !t.activeCues) continue;
          for (let j = 0; j < t.activeCues.length; j++) {
            const c = t.activeCues[j];
            const txt = String(c.text || '').replace(/<[^>]+>/g, '').trim();
            if (txt) texts.push(txt);
          }
        }
      }
    } catch (_) {}
    const merged = Array.from(new Set(texts)).join('\n').trim();
    if (merged) { el.textContent = merged; el.classList.remove('hidden'); }
    else { el.classList.add('hidden'); el.textContent = ''; }
  }
  setInterval(() => { updateTimes(); updateSubtitleOverlay(); }, 200);
  function showControls() {
    state.controlsVisible = true;
    $('controls-layer').classList.remove('dim');
    resetControlsTimer();
  }
  function resetControlsTimer() {
    clearTimeout(state.controlsTimer);
    state.controlsTimer = setTimeout(() => {
      if (state.loaded && wantsPlaying() && !state.drawerOpen && !document.querySelector('.modal:not(.hidden)')) {
        state.controlsVisible = false;
        $('controls-layer').classList.add('dim');
      }
    }, 4000);
  }
  $('stage').addEventListener('mousemove', () => {
    if (!state.loaded) return;
    if (!state.controlsVisible) showControls(); else resetControlsTimer();
  });

  // ---------------------------------------------------------------- gestures on video
  const stage = $('stage');
  let drag = null;
  let hudTimer = null;
  function showHud(html, keep) {
    const hud = $('hud');
    hud.innerHTML = html;
    hud.classList.remove('hidden');
    clearTimeout(hudTimer);
    if (!keep) hudTimer = setTimeout(() => hud.classList.add('hidden'), 1300);
  }
  function hideHud() { clearTimeout(hudTimer); $('hud').classList.add('hidden'); }
  stage.addEventListener('pointerdown', (e) => {
    if (!state.loaded) return;
    if (e.target.closest('button, input, .panel, .modal, .room-top, .room-bottom')) return;
    const rect = stage.getBoundingClientRect();
    drag = {
      id: e.pointerId, startX: e.clientX - rect.left, startY: e.clientY - rect.top,
      w: rect.width, h: rect.height, dx: 0, dy: 0, mode: 0,
      zone: (e.clientX - rect.left) >= rect.width / 2 ? 'volume' : 'brightness',
      startPos: currentPosMs(),
      startVol: video.volume,
      startBright: state.brightness,
      target: currentPosMs()
    };
    try { stage.setPointerCapture(e.pointerId); } catch (_) {}
  });
  stage.addEventListener('pointermove', (e) => {
    if (!drag || e.pointerId !== drag.id) return;
    drag.dx = e.clientX - (stage.getBoundingClientRect().left + drag.startX);
    drag.dy = e.clientY - (stage.getBoundingClientRect().top + drag.startY);
    if (drag.mode === 0) {
      if (Math.abs(drag.dx) + Math.abs(drag.dy) < 7) return;
      drag.mode = Math.abs(drag.dx) >= Math.abs(drag.dy) ? 'seek' : drag.zone;
    }
    if (drag.mode === 'seek') {
      const dur = durationMs();
      const windowMs = dur > 0 ? Math.min(300000, Math.max(60000, dur * 0.25)) : 120000;
      let target = drag.startPos + (drag.dx / drag.w) * windowMs;
      target = dur > 0 ? Math.max(0, Math.min(dur, target)) : Math.max(0, target);
      drag.target = target;
      state.pendingSeek = target;
      const delta = target - drag.startPos;
      showHud(`<div class="hud-icon">${delta >= 0 ? '⏩' : '⏪'}</div><div class="hud-big">${fmtTime(target)}</div><div class="hud-sub">${delta >= 0 ? '+' : '-'}${fmtTime(Math.abs(delta))}</div>`, true);
    } else if (drag.mode === 'volume') {
      const delta = -(drag.dy / drag.h) * 1.35;
      const v = Math.max(0, Math.min(1, drag.startVol + delta));
      video.volume = v;
      showHud(`<div class="hud-icon">🔊</div><div class="hud-bar"><i style="width:${Math.round(v * 100)}%"></i></div><div class="hud-sub">صدا ${Math.round(v * 100)}%</div>`, true);
    } else if (drag.mode === 'brightness') {
      const delta = -(drag.dy / drag.h) * 1.35;
      const b = Math.max(0.3, Math.min(1.5, drag.startBright + delta));
      state.brightness = b;
      video.style.filter = `brightness(${b})`;
      const percent = Math.round(((b - 0.3) / 1.2) * 100);
      showHud(`<div class="hud-icon">☀️</div><div class="hud-bar"><i style="width:${percent}%"></i></div><div class="hud-sub">نور صفحه ${percent}%</div>`, true);
    }
  });
  function endDrag(e) {
    if (!drag || (e && e.pointerId !== drag.id)) return;
    if (drag.mode === 'seek' && state.pendingSeek != null) {
      const t = state.pendingSeek;
      state.pendingSeek = null;
      seekTo(t);
      const delta = t - drag.startPos;
      showHud(`<div class="hud-icon">${delta >= 0 ? '⏩' : '⏪'}</div><div class="hud-big">${fmtTime(t)}</div><div class="hud-sub">${delta >= 0 ? '+' : '-'}${fmtTime(Math.abs(delta))}</div>`);
    } else if (drag.mode === 'volume' || drag.mode === 'brightness') {
      hideHud();
    }
    drag = null;
  }
  stage.addEventListener('pointerup', endDrag);
  stage.addEventListener('pointercancel', endDrag);
  stage.addEventListener('dblclick', (e) => {
    if (!state.loaded) return;
    if (e.target.closest('button, input, .panel, .modal, .room-top, .room-bottom')) return;
    const rect = stage.getBoundingClientRect();
    const right = (e.clientX - rect.left) >= rect.width / 2;
    const delta = right ? 10000 : -10000;
    skipBy(delta);
    showHud(`<div class="hud-icon">${right ? '⏩' : '⏪'}</div><div class="hud-big">${fmtTime(currentPosMs())}</div><div class="hud-sub">${right ? '+' : '-'}${fmtTime(10000)}</div>`);
  });
  stage.addEventListener('click', (e) => {
    if (!state.loaded) return;
    if (e.target.closest('button, input, .panel, .modal, .room-top, .room-bottom')) return;
    state.controlsVisible = !state.controlsVisible;
    $('controls-layer').classList.toggle('dim', !state.controlsVisible);
    if (state.controlsVisible) showControls();
  });

  // ---------------------------------------------------------------- chat & people UI
  function addMessage(text, mine, senderName) {
    state.messages.push({ text, mine, senderName, ts: Date.now() });
    if (state.messages.length > 300) state.messages.shift();
    if (!mine) {
      state.unread += 1;
      updateUnread();
    }
    renderMessages();
  }
  function updateUnread() {
    const b = $('unread-badge');
    b.textContent = state.unread > 9 ? '9+' : String(state.unread);
    b.classList.toggle('hidden', state.unread <= 0);
  }
  function renderMessages() {
    const box = $('messages');
    box.innerHTML = '';
    if (!state.messages.length) {
      const empty = document.createElement('div');
      empty.className = 'empty-chat';
      empty.textContent = 'هنوز پیامی نیست. سلام کن!';
      box.appendChild(empty);
      return;
    }
    for (const m of state.messages) {
      const wrap = document.createElement('div');
      wrap.className = 'msg ' + (m.mine ? 'mine' : 'theirs');
      if (!m.mine) {
        const name = document.createElement('div');
        name.className = 'msg-name';
        name.textContent = m.senderName || 'کاربر';
        wrap.appendChild(name);
      }
      const bubble = document.createElement('div');
      bubble.className = 'bubble';
      const text = document.createElement('div');
      text.textContent = m.text;
      bubble.appendChild(text);
      const time = document.createElement('div');
      time.className = 'msg-time';
      const d = new Date(m.ts);
      time.textContent = String(d.getHours()).padStart(2, '0') + ':' + String(d.getMinutes()).padStart(2, '0');
      bubble.appendChild(time);
      wrap.appendChild(bubble);
      box.appendChild(wrap);
    }
    box.scrollTop = box.scrollHeight;
  }
  function renderTyping() {
    const names = Array.from(state.peers.values()).filter(p => p.typing && p.typingUntil > Date.now()).map(p => p.name);
    const row = $('typing-row');
    const banner = $('typing-banner');
    if (!names.length) {
      row.classList.add('hidden'); row.textContent = '';
      if (banner) { banner.classList.add('hidden'); banner.textContent = ''; }
    } else {
      const text = names.join('، ') + ' در حال نوشتن است...';
      row.classList.remove('hidden'); row.textContent = text;
      if (banner) { banner.textContent = '✏️ ' + text; banner.classList.remove('hidden'); }
    }
  }
  function renderPeople() {
    const list = $('people-list');
    list.innerHTML = '';
    const people = [{ id: state.clientId, name: state.name || 'تو', isMe: true, isMaster: isMaster(), micOn: false }]
      .concat(Array.from(state.peers.values()).map(p => ({ id: p.id, name: p.name, isMe: false, isMaster: masterId() === p.id, micOn: p.micOn })));
    for (const p of people) {
      const row = document.createElement('div');
      row.className = 'person';
      const avatar = document.createElement('div');
      avatar.className = 'avatar';
      avatar.textContent = (p.name || '?').trim().slice(0, 1).toUpperCase() || '?';
      const info = document.createElement('div');
      info.className = 'person-info';
      const nm = document.createElement('div');
      nm.className = 'person-name';
      nm.textContent = p.name;
      if (p.isMe || p.isMaster) {
        const tag = document.createElement('span');
        tag.className = 'tag';
        tag.textContent = p.isMaster ? 'میزبان' : 'تو';
        nm.appendChild(tag);
      }
      const sub = document.createElement('div');
      sub.className = 'person-sub';
      sub.textContent = p.micOn ? 'میکروفن روشن' : 'میکروفن خاموش';
      info.appendChild(nm);
      info.appendChild(sub);
      row.appendChild(avatar);
      row.appendChild(info);
      if (state.isHost && !p.isMe) {
        const kick = document.createElement('button');
        kick.className = 'btn ghost small';
        kick.textContent = 'حذف';
        kick.addEventListener('click', () => kickPeer(p.id));
        row.appendChild(kick);
      }
      list.appendChild(row);
    }
    if (state.isHost && state.pendingGuests && Object.keys(state.pendingGuests).length) {
      const title = document.createElement('div');
      title.className = 'muted small';
      title.textContent = 'درخواست‌های ورود (' + Object.keys(state.pendingGuests).length + ')';
      list.appendChild(title);
      for (const id of Object.keys(state.pendingGuests)) {
        const g = state.pendingGuests[id];
        const row = document.createElement('div');
        row.className = 'pending-row';
        const nm = document.createElement('div');
        nm.className = 'pending-name';
        nm.textContent = g.name || 'کاربر';
        const allow = document.createElement('button');
        allow.className = 'btn primary small';
        allow.textContent = 'اجازه بده';
        allow.addEventListener('click', () => approveGuest(id));
        const rej = document.createElement('button');
        rej.className = 'btn outline small';
        rej.textContent = 'رد کن';
        rej.addEventListener('click', () => rejectGuest(id));
        row.appendChild(nm); row.appendChild(allow); row.appendChild(rej);
        list.appendChild(row);
      }
    }
    $('people-count').textContent = people.length + '/8';
  }
  function openDrawer(tab) {
    state.drawerOpen = true;
    state.drawerTab = tab;
    $('panel').classList.add('open');
    $('film-area').classList.add('shrunk');
    $('tab-chat').classList.toggle('active', tab === 'chat');
    $('tab-people').classList.toggle('active', tab === 'people');
    $('pane-chat').classList.toggle('hidden', tab !== 'chat');
    $('pane-people').classList.toggle('hidden', tab !== 'people');
    if (tab === 'chat') { state.unread = 0; updateUnread(); $('messages').scrollTop = $('messages').scrollHeight; }
    renderPeople();
  }
  function closeDrawer() {
    state.drawerOpen = false;
    $('panel').classList.remove('open');
    $('film-area').classList.remove('shrunk');
  }

  // ---------------------------------------------------------------- library
  async function refreshLibrary() {
    try { state.library = await wmt.library.list(); } catch (_) { state.library = []; }
    renderLibrary();
  }
  function fmtSize(bytes) { return bytes > 0 ? (bytes / 1048576).toFixed(1) + ' MB' : ''; }
  function renderLibrary() {
    const targets = [$('home-library'), $('src-library')];
    for (const target of targets) {
      if (!target) continue;
      target.innerHTML = '';
      if (!state.library.length) {
        const empty = document.createElement('div');
        empty.className = 'muted small';
        empty.textContent = 'هنوز فیلمی در حافظه‌ی برنامه ذخیره نشده.';
        target.appendChild(empty);
        continue;
      }
      for (const film of state.library) {
        const row = document.createElement('div');
        row.className = 'lib-row';
        const icon = document.createElement('span');
        icon.className = 'lib-icon';
        icon.textContent = '🎬';
        const info = document.createElement('div');
        info.className = 'lib-info';
        const nm = document.createElement('div');
        nm.className = 'lib-name';
        nm.textContent = film.name;
        const sz = document.createElement('div');
        sz.className = 'lib-size';
        sz.textContent = fmtSize(film.size);
        info.appendChild(nm);
        info.appendChild(sz);
        const del = document.createElement('button');
        del.className = 'btn ghost small';
        del.textContent = 'حذف';
        del.addEventListener('click', async (ev) => {
          ev.stopPropagation();
          state.library = await wmt.library.remove(film.id);
          renderLibrary();
        });
        row.appendChild(icon);
        row.appendChild(info);
        row.appendChild(del);
        if (target.id === 'src-library') {
          row.classList.add('clickable');
          row.addEventListener('click', () => { showModal('dialog-source', false); useLibraryFilm(film); });
        }
        target.appendChild(row);
      }
    }
  }
  async function addFilmToLibrary() {
    toast('در حال کپی فیلم...');
    const res = await wmt.library.add();
    if (res && res.list) state.library = res.list;
    renderLibrary();
    if (res && res.error) toast('فیلم ذخیره نشد: ' + res.error);
    else if (res && !res.canceled) toast('فیلم در حافظه‌ی برنامه ذخیره شد');
    return res;
  }

  // ---------------------------------------------------------------- source / subtitle / jump dialogs
  function openSourceDialog() {
    $('src-url-box').classList.add('hidden');
    $('url-error').classList.add('hidden');
    $('url-input').value = '';
    refreshLibrary().then(() => showModal('dialog-source', true));
  }
  function renderSubsDialog() {
    const list = $('subs-list');
    list.innerHTML = '';
    const offRow = document.createElement('button');
    offRow.className = 'subs-row' + (state.subtitlesOff || !state.externalSub ? ' selected' : '');
    offRow.textContent = 'خاموش';
    offRow.addEventListener('click', () => {
      state.subtitlesOff = true;
      applyActiveSubtitle();
      renderSubsDialog();
    });
    list.appendChild(offRow);
    if (state.externalSub) {
      const row = document.createElement('button');
      row.className = 'subs-row' + (!state.subtitlesOff ? ' selected' : '');
      row.textContent = state.externalSub.name;
      row.addEventListener('click', () => {
        state.subtitlesOff = false;
        applyActiveSubtitle();
        renderSubsDialog();
      });
      list.appendChild(row);
      const rem = document.createElement('button');
      rem.className = 'btn ghost small';
      rem.textContent = 'حذف زیرنویس';
      rem.addEventListener('click', () => {
        if (state.externalSub) URL.revokeObjectURL(state.externalSub.url);
        state.externalSub = null;
        state.subtitlesOff = true;
        try { subTrack.src = ''; if (subTrack.track) subTrack.track.mode = 'disabled'; } catch (_) {}
        renderSubsDialog();
      });
      list.appendChild(rem);
    }
    $('subs-name').textContent = state.externalSub ? 'فایل فعلی: ' + state.externalSub.name : '';
  }

  // ---------------------------------------------------------------- support
  function loadSupport() {
    try { return JSON.parse(localStorage.getItem('wmt_support') || '[]'); } catch (_) { return []; }
  }
  function saveSupport() { localStorage.setItem('wmt_support', JSON.stringify(state.supportMessages.slice(-200))); }
  function renderSupport() {
    const box = $('support-chat');
    box.innerHTML = '';
    const add = (text, mine) => {
      const d = document.createElement('div');
      d.className = 'support-msg ' + (mine ? 'mine' : 'system');
      if (!mine) { const a = document.createElement('span'); a.className = 'support-avatar'; a.textContent = '💬'; d.appendChild(a); }
      const b = document.createElement('div');
      b.className = 'bubble';
      b.textContent = text;
      d.appendChild(b);
      box.appendChild(d);
    };
    add('سلام! سؤال یا مشکلت را اینجا بنویس. پیامت در تلگرام برای @famo2004 باز می‌شود و باید آنجا دکمه‌ی ارسال را بزنی.', false);
    for (const m of state.supportMessages) add(m.text, true);
    box.scrollTop = box.scrollHeight;
  }
  function sendSupport() {
    const input = $('support-input');
    const text = input.value.trim();
    if (!text) return;
    state.supportMessages.push({ text, ts: Date.now() });
    saveSupport();
    input.value = '';
    renderSupport();
    wmt.openTelegram(text).then(ok => toast(ok ? 'تلگرام با متن پیام باز شد؛ آنجا ارسال را بزن.' : 'تلگرام باز نشد. متن پیام را کپی کن.'));
  }

  // ---------------------------------------------------------------- events wiring
  $('name-input').value = state.name;
  $('name-input').addEventListener('input', (e) => {
    state.name = e.target.value.slice(0, 24);
    localStorage.setItem('wmt_name', state.name);
    $('name-error').classList.add('hidden');
  });
  function requireName() {
    if (!state.name.trim()) {
      $('name-error').classList.remove('hidden');
      $('name-input').focus();
      return false;
    }
    return true;
  }
  $('btn-create').addEventListener('click', () => { if (requireName()) enterRoom(generateCode(), true, $('both-local').checked); });
  $('btn-join').addEventListener('click', () => {
    if (!requireName()) return;
    $('join-code').value = '';
    $('join-error').classList.add('hidden');
    showModal('dialog-join', true);
  });
  $('join-cancel').addEventListener('click', () => showModal('dialog-join', false));
  $('join-ok').addEventListener('click', () => {
    const code = normalizeCode($('join-code').value);
    if (code.length !== 8) { $('join-error').classList.remove('hidden'); return; }
    showModal('dialog-join', false);
    enterRoom(code, false, $('both-local').checked);
  });
  $('btn-home-add').addEventListener('click', () => addFilmToLibrary());
  $('support-back').addEventListener('click', () => { switchMainTab(state.homeTab || 'watch'); refreshLibrary(); });
  $('support-send').addEventListener('click', sendSupport);
  $('support-input').addEventListener('keydown', (e) => { if (e.key === 'Enter') sendSupport(); });

  $('btn-leave').addEventListener('click', leaveRoom);
  if ($('btn-copy-link')) $('btn-copy-link').addEventListener('click', copyRoomLink);
  if ($('btn-share-link')) $('btn-share-link').addEventListener('click', shareRoomLink);
  if ($('btn-share')) $('btn-share').addEventListener('click', () => { if (state.sharing) stopShare(); else startShare(); });
    // Screen sharing (JPEG frames over the room protocol; works between Web and Windows, viewable on Android)
  function updateShareButton() {
    const b = $('btn-share');
    if (b) { b.textContent = state.sharing ? '⏹️' : '🖥️'; b.classList.toggle('on', !!state.sharing); }
  }
  async function startShare() {
    try {
      if (!navigator.mediaDevices || !navigator.mediaDevices.getDisplayMedia) { toast('اشتراک صفحه در این دستگاه پشتیبانی نمی‌شود'); return; }
      const stream = await navigator.mediaDevices.getDisplayMedia({ video: true, audio: false });
      state.shareStream = stream;
      state.sharing = true;
      const v = document.createElement('video');
      v.muted = true;
      v.srcObject = stream;
      await v.play().catch(() => {});
      state.shareVideo = v;
      const canvas = document.createElement('canvas');
      const ctx = canvas.getContext('2d');
      send({ t: 'jpeg_cfg' });
      state.shareTimer = setInterval(() => {
        if (!state.sharing) return;
        const vw = v.videoWidth, vh = v.videoHeight;
        if (!vw || !vh) return;
        const W = 480, H = Math.max(1, Math.round(vh * W / vw));
        if (canvas.width !== W) canvas.width = W;
        if (canvas.height !== H) canvas.height = H;
        try { ctx.drawImage(v, 0, 0, W, H); } catch (_) { return; }
        const data = canvas.toDataURL('image/jpeg', 0.55).split(',')[1];
        if (data) send({ t: 'jpeg_frame', data });
      }, 600);
      const track = stream.getVideoTracks()[0];
      if (track) track.addEventListener('ended', stopShare);
      updateShareButton();
      toast('اشتراک صفحه شروع شد');
    } catch (e) {
      toast('اشتراک صفحه شروع نشد');
      stopShare();
    }
  }
  function stopShare() {
    const was = state.sharing || state.shareStream;
    state.sharing = false;
    if (state.shareTimer) { clearInterval(state.shareTimer); state.shareTimer = null; }
    try { if (state.shareStream) state.shareStream.getTracks().forEach(t => t.stop()); } catch (_) {}
    state.shareStream = null;
    state.shareVideo = null;
    if (was) { try { send({ t: 'jpeg_stop' }); } catch (_) {} }
    updateShareButton();
  }
  function showRemoteShare(from, b64) {
    state.remoteShareFrom = from;
    const el = $('remote-share');
    if (!el) return;
    el.classList.remove('hidden');
    if (b64) {
      const img = $('remote-share-img');
      if (img) img.src = 'data:image/jpeg;base64,' + b64;
    }
    const peer = state.peers.get(from);
    const label = $('remote-share-label');
    if (label) label.textContent = (peer && peer.name ? peer.name : 'کاربر') + ' در حال اشتراک صفحه است';
  }
  function hideRemoteShare(from) {
    if (from && state.remoteShareFrom && state.remoteShareFrom !== from) return;
    state.remoteShareFrom = '';
    const el = $('remote-share');
    if (el) el.classList.add('hidden');
    const img = $('remote-share-img');
    if (img) img.removeAttribute('src');
  }

  updateShareButton();
  if ($('waiting-leave')) $('waiting-leave').addEventListener('click', leaveRoom);
  if ($('pending-close')) $('pending-close').addEventListener('click', () => showModal('pending-dialog', false));
  if ($('btn-mic')) $('btn-mic').addEventListener('click', () => setMic(!state.micLocal));
  $('btn-close-room').addEventListener('click', () => {
    if (!state.isHost) return;
    if (!confirm('اتاق برای همه بسته شود؟')) return;
    try { send({ t: 'room_closed' }); } catch (_) {}
    toast('اتاق برای همه بسته شد.');
    leaveRoom();
  });
  // AI film picker (offline recommender + in-app DeepSeek window)
  const aiMy = new Set(JSON.parse(localStorage.getItem('wmt_ai_my') || '[]'));
  const aiPartner = new Set(JSON.parse(localStorage.getItem('wmt_ai_partner') || '[]'));
  function renderAiChips() {
    const AI = window.WMTWebAI;
    if (!AI) return;
    const build = (el, set) => {
      el.innerHTML = '';
      for (const g of AI.GENRES) {
        const b = document.createElement('button');
        b.className = 'chip' + (set.has(g) ? ' on' : '');
        b.textContent = AI.GENRE_FA[g] || g;
        b.addEventListener('click', () => { if (set.has(g)) set.delete(g); else set.add(g); saveAi(); renderAiChips(); });
        el.appendChild(b);
      }
    };
    build($('ai-my-genres'), aiMy);
    build($('ai-partner-genres'), aiPartner);
  }
  function saveAi() {
    localStorage.setItem('wmt_ai_my', JSON.stringify(Array.from(aiMy)));
    localStorage.setItem('wmt_ai_partner', JSON.stringify(Array.from(aiPartner)));
    localStorage.setItem('wmt_ai_liked', $('ai-liked').value || '');
  }
  function runAiRecommend() {
    const AI = window.WMTWebAI;
    if (!AI) return;
    saveAi();
    const likedIds = AI.matchLikedIds($('ai-liked').value);
    const recs = AI.recommend(aiMy, aiPartner, likedIds);
    const box = $('ai-results');
    box.innerHTML = '';
    if (!recs.length) {
      const d = document.createElement('div');
      d.className = 'muted small';
      d.textContent = 'چند ژانر انتخاب کن تا پیشنهاد بدهیم.';
      box.appendChild(d);
      return;
    }
    for (const r of recs) {
      const m = r.movie;
      const d = document.createElement('div');
      d.className = 'ai-result';
      const img = document.createElement('img');
      img.className = 'ai-poster';
      img.loading = 'lazy';
      img.alt = m.title;
      img.src = 'posters/' + m.id + '.jpg';
      const info = document.createElement('div');
      info.className = 'ai-info';
      const b = document.createElement('b');
      b.textContent = m.title + ' (' + m.year + ')';
      const sm = document.createElement('small');
      sm.textContent = (m.type === 'series' ? 'سریال' : 'فیلم') + ' · ' + m.genres.map(g => AI.GENRE_FA[g] || g).join('، ');
      const p2 = document.createElement('p');
      p2.textContent = m.descFa;
      info.appendChild(b); info.appendChild(sm); info.appendChild(p2);
      d.appendChild(img); d.appendChild(info);
      box.appendChild(d);
    }
  }
  function openAiTab() {
    $('ai-liked').value = localStorage.getItem('wmt_ai_liked') || '';
    renderAiChips();
    switchMainTab('ai');
  }
  function switchMainTab(tab) {
    if (tab === 'support') { showScreen('support'); renderSupport(); return; }
    state.homeTab = tab === 'ai' ? 'ai' : 'watch';
    showScreen('home');
    $('tab-watch').classList.toggle('hidden', tab !== 'watch');
    $('tab-ai').classList.toggle('hidden', tab !== 'ai');
    $('main-tab-watch').classList.toggle('active', tab !== 'ai');
    $('main-tab-ai').classList.toggle('active', tab === 'ai');
    if (tab === 'ai') {
      $('ai-liked').value = localStorage.getItem('wmt_ai_liked') || '';
      renderAiChips();
    }
  }
  if ($('main-tab-watch')) $('main-tab-watch').addEventListener('click', () => switchMainTab('watch'));
  if ($('main-tab-ai')) $('main-tab-ai').addEventListener('click', () => openAiTab());
  if ($('main-tab-support')) $('main-tab-support').addEventListener('click', () => switchMainTab('support'));
  if ($('ai-recommend')) $('ai-recommend').addEventListener('click', runAiRecommend);
  async function doUpload(service) {
    const status = $('upload-status');
    status.textContent = 'انتخاب فایل...';
    let res;
    try { res = await wmt.uploadFile(service); } catch (e) { res = { ok: false, error: String(e) }; }
    if (!res || res.canceled) { status.textContent = ''; return; }
    if (res.ok) {
      status.textContent = 'لینک آماده شد: ' + res.url;
      setUrlSource(res.url);
      toast('آپلود تمام شد و لینک به عنوان فیلم اتاق تنظیم شد.');
    } else {
      status.textContent = 'آپلود نشد: ' + (res.error || '');
      toast('آپلود نشد. سرویس دیگر یا ربات تلگرام را امتحان کن.');
    }
  }
  if (wmt.onUploadProgress) wmt.onUploadProgress((p) => { const st = $('upload-status'); if (st) st.textContent = 'در حال آپلود... ' + p + '%'; });
  if ($('src-upload-pomf')) $('src-upload-pomf').addEventListener('click', () => doUpload('pomf2.lain.la'));
  $('code-chip').addEventListener('click', () => wmt.copyText(prettyCode(state.roomCode)).then(() => toast('کد اتاق کپی شد')));
  $('btn-chat').addEventListener('click', () => { if (state.drawerOpen && state.drawerTab === 'chat') closeDrawer(); else openDrawer('chat'); });
  $('people-chip').addEventListener('click', () => { if (state.drawerOpen && state.drawerTab === 'people') closeDrawer(); else openDrawer('people'); });
  $('panel-close').addEventListener('click', closeDrawer);
  $('tab-chat').addEventListener('click', () => openDrawer('chat'));
  $('tab-people').addEventListener('click', () => openDrawer('people'));
  $('btn-source').addEventListener('click', openSourceDialog);
  $('btn-subs').addEventListener('click', () => { renderSubsDialog(); showModal('dialog-subs', true); });
  $('subs-close').addEventListener('click', () => showModal('dialog-subs', false));
  $('subs-add-btn').addEventListener('click', async () => {
    const res = await wmt.pickSubtitle();
    if (!res) return;
    let text = res.text;
    let type = 'text/vtt';
    if (/\.srt$/i.test(res.name)) { text = srtToVtt(text); }
    if (state.externalSub) URL.revokeObjectURL(state.externalSub.url);
    const url = URL.createObjectURL(new Blob([text], { type }));
    state.externalSub = { name: res.name, url };
    state.subtitlesOff = false;
    applyActiveSubtitle();
    renderSubsDialog();
  });
  $('src-close').addEventListener('click', () => showModal('dialog-source', false));
  $('src-url-btn').addEventListener('click', () => { $('src-url-box').classList.toggle('hidden'); $('url-input').focus(); });
  $('url-ok').addEventListener('click', () => {
    if (setUrlSource($('url-input').value)) { showModal('dialog-source', false); toast('فیلم برای همه تنظیم شد'); }
    else $('url-error').classList.remove('hidden');
  });
  $('src-add-btn').addEventListener('click', async () => {
    const res = await addFilmToLibrary();
    if (res && res.film) { showModal('dialog-source', false); useLibraryFilm(res.film); }
  });
  $('btn-play').addEventListener('click', togglePlay);
  $('btn-back10').addEventListener('click', () => skipBy(-10000));
  $('btn-fwd10').addEventListener('click', () => skipBy(10000));
  $('btn-jump').addEventListener('click', () => { $('jump-input').value = ''; $('jump-error').classList.add('hidden'); showModal('dialog-jump', true); $('jump-input').focus(); });
  $('jump-cancel').addEventListener('click', () => showModal('dialog-jump', false));
  $('jump-ok').addEventListener('click', () => {
    const ms = parseTime($('jump-input').value);
    if (ms == null) { $('jump-error').classList.remove('hidden'); return; }
    showModal('dialog-jump', false);
    seekTo(ms);
  });
  $('jump-input').addEventListener('keydown', (e) => { if (e.key === 'Enter') $('jump-ok').click(); });
  $('btn-fullscreen').addEventListener('click', () => {
    if (!document.fullscreenElement) document.documentElement.requestFullscreen().catch(() => {});
    else document.exitFullscreen().catch(() => {});
  });
  $('full-ok').addEventListener('click', () => { showModal('room-full', false); leaveRoom(); });
  $('seek-slider').addEventListener('input', () => { sliderDragging = true; updateTimes(); });
  $('seek-slider').addEventListener('change', () => {
    sliderDragging = false;
    const dur = durationMs();
    if (dur > 0) seekTo(Number($('seek-slider').value) / 1000 * dur);
  });
  document.querySelectorAll('.reaction-btn').forEach((btn) => btn.addEventListener('click', () => sendReaction(btn.dataset.reaction)));
  $('chat-send').addEventListener('click', () => { const t = $('chat-input').value; $('chat-input').value = ''; sendChat(t); });
  $('chat-input').addEventListener('keydown', (e) => {
    if (e.key === 'Enter') { e.preventDefault(); const t = $('chat-input').value; $('chat-input').value = ''; sendChat(t); }
  });
  $('chat-input').addEventListener('input', () => {
    if ($('chat-input').value.trim()) notifyTyping(); else stopTyping();
  });
  document.addEventListener('keydown', (e) => {
    if (state.screen !== 'room' || e.target.matches('input, textarea')) return;
    if (e.code === 'Space') { e.preventDefault(); togglePlay(); }
    else if (e.code === 'ArrowRight') { e.preventDefault(); skipBy(5000); }
    else if (e.code === 'ArrowLeft') { e.preventDefault(); skipBy(-5000); }
  });

  function cueBackground() {
    const m = String(state.subBg || '').match(/rgba?\(\s*(\d+)\s*,\s*(\d+)\s*,\s*(\d+)(?:\s*,\s*([\d.]+))?\s*\)/);
    if (!m) return state.subBg;
    const baseA = m[4] === undefined ? 1 : Number(m[4]);
    const alpha = Math.max(0, Math.min(1, baseA * state.subOpacity));
    return 'rgba(' + m[1] + ',' + m[2] + ',' + m[3] + ',' + alpha.toFixed(3) + ')';
  }
  function applySubSettings() {
    document.documentElement.style.setProperty('--cue-size', state.subSize + 'px');
    document.documentElement.style.setProperty('--cue-bg', cueBackground());
    document.documentElement.style.setProperty('--cue-color', state.subColor);
    document.documentElement.style.setProperty('--cue-weight', state.subBold ? '800' : '500');
    if ($('sub-size')) $('sub-size').value = String(state.subSize);
    if ($('sub-size-val')) $('sub-size-val').textContent = String(state.subSize);
    if ($('sub-bg')) $('sub-bg').value = state.subBg;
    if ($('sub-opacity')) $('sub-opacity').value = String(Math.round(state.subOpacity * 100));
    if ($('sub-opacity-val')) $('sub-opacity-val').textContent = String(Math.round(state.subOpacity * 100));
    if ($('sub-color')) $('sub-color').value = state.subColor;
    if ($('sub-bold')) $('sub-bold').checked = !!state.subBold;
  }
  if ($('sub-size')) $('sub-size').addEventListener('input', (e) => {
    state.subSize = Number(e.target.value) || 20;
    localStorage.setItem('wmt_sub_size', String(state.subSize));
    applySubSettings();
  });
  if ($('sub-bg')) $('sub-bg').addEventListener('change', (e) => {
    state.subBg = e.target.value;
    localStorage.setItem('wmt_sub_bg', state.subBg);
    applySubSettings();
  });
  if ($('sub-opacity')) $('sub-opacity').addEventListener('input', (e) => {
    state.subOpacity = Math.max(0, Math.min(1, Number(e.target.value) / 100));
    localStorage.setItem('wmt_sub_opacity', String(state.subOpacity));
    applySubSettings();
  });
  if ($('sub-color')) $('sub-color').addEventListener('change', (e) => {
    state.subColor = e.target.value;
    localStorage.setItem('wmt_sub_color', state.subColor);
    applySubSettings();
  });
  if ($('sub-bold')) $('sub-bold').addEventListener('change', (e) => {
    state.subBold = !!e.target.checked;
    localStorage.setItem('wmt_sub_bold', state.subBold ? '1' : '0');
    applySubSettings();
  });
  applySubSettings();
  renderRecent();

  // Update banner (GitHub releases)
  let updateInfo = null;
  function checkAppUpdate() {
    if (!wmt.checkUpdate) return;
    wmt.checkUpdate().then((res) => {
      if (!res || !res.updateAvailable) return;
      updateInfo = res;
      const key = (res.androidTag || '') + '|' + (res.windowsTag || '');
      if (localStorage.getItem('wmt_update_dismissed') === key) return;
      $('update-banner').classList.remove('hidden');
      $('update-text').textContent = 'نسخه‌ی ' + (res.androidVersion || res.windowsVersion || '') + ' آماده‌ی دانلود است.' + (res.publishedAt ? ' · 📅 ' + res.publishedAt : '');
      if (res.apkUrl) $('update-apk').classList.remove('hidden'); else $('update-apk').classList.add('hidden');
      if (res.windowsUrl) $('update-win').classList.remove('hidden'); else $('update-win').classList.add('hidden');
      if (localStorage.getItem('wmt_update_notified') !== key) {
        localStorage.setItem('wmt_update_notified', key);
        try { wmt.notify('نسخه‌ی جدید WMT در دسترس است', 'نسخه‌ی ' + (res.androidVersion || res.windowsVersion) + ' آماده‌ی دانلود است.'); } catch (_) {}
      }
    }).catch(() => {});
  }
  if ($('update-apk')) $('update-apk').addEventListener('click', () => {
    if (updateInfo && updateInfo.apkUrl) { wmt.downloadUpdate(updateInfo.apkUrl); toast('دانلود APK شروع شد...'); }
  });
  if ($('update-win')) $('update-win').addEventListener('click', () => {
    if (updateInfo && updateInfo.windowsUrl) { wmt.downloadUpdate(updateInfo.windowsUrl); toast('دانلود نسخه‌ی ویندوز شروع شد...'); }
  });
  if ($('update-web')) $('update-web').addEventListener('click', () => {
    wmt.openExternal((updateInfo && updateInfo.webUrl) || 'https://famo2004.github.io/wmt/');
  });
  if ($('update-dismiss')) $('update-dismiss').addEventListener('click', () => {
    $('update-banner').classList.add('hidden');
    if (updateInfo) localStorage.setItem('wmt_update_dismissed', (updateInfo.androidTag || '') + '|' + (updateInfo.windowsTag || ''));
  });
  if (wmt.onUpdateDownloaded) wmt.onUpdateDownloaded((name) => toast('دانلود کامل شد: ' + name));
  checkAppUpdate();
  setInterval(checkAppUpdate, 30 * 60 * 1000);
  document.addEventListener('visibilitychange', () => { if (!document.hidden) checkAppUpdate(); });
  wmt.getInfo().then(info => { $('version-label').textContent = 'v' + info.version + ' • Windows'; }).catch(() => {});
  refreshLibrary();
  renderSupport();
  updateControls();
  updateUnread();
})();
