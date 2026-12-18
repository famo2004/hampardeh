// Cross-platform voice: 16 kHz mono IMA ADPCM over the room protocol (compatible with Android/Windows).
(function (global) {
  'use strict';
  const SAMPLE_RATE = 24000;
  const CHUNK_SAMPLES = 960; // 40 ms
  const indexTable = [-1, -1, -1, -1, 2, 4, 6, 8, -1, -1, -1, -1, 2, 4, 6, 8];
  const stepTable = [
    7, 8, 9, 10, 11, 12, 13, 14, 16, 17, 19, 21, 23, 25, 28, 31,
    34, 37, 41, 45, 50, 55, 60, 66, 73, 80, 88, 97, 107, 118, 130, 143,
    157, 173, 190, 209, 230, 253, 279, 307, 337, 371, 408, 449, 494, 544, 598, 658,
    724, 796, 876, 963, 1060, 1166, 1282, 1411, 1552, 1707, 1878, 2066, 2272, 2499, 2749, 3024,
    3327, 3660, 4026, 4428, 4871, 5358, 5894, 6484, 7132, 7845, 8630, 9493, 10442, 11487, 12635, 13899,
    15289, 16818, 18500, 20350, 22385, 24623, 27086, 29794, 32767
  ];

  function encodeAdpcm(samples) {
    let pred = 0, index = 0;
    const out = new Uint8Array(Math.ceil(samples.length / 2));
    const encSample = (sample) => {
      const step = stepTable[index];
      let diff = sample - pred;
      let code = 0;
      if (diff < 0) { code = 8; diff = -diff; }
      const delta = Math.min(diff, 32767);
      let d = delta;
      if (d >= step) { code |= 4; d -= step; }
      if (d >= (step >> 1)) { code |= 2; d -= (step >> 1); }
      if (d >= (step >> 2)) { code |= 1; }
      let diff2 = step >> 3;
      if (code & 4) diff2 += step;
      if (code & 2) diff2 += step >> 1;
      if (code & 1) diff2 += step >> 2;
      pred = Math.max(-32768, Math.min(32767, (code & 8) ? pred - diff2 : pred + diff2));
      index = Math.max(0, Math.min(88, index + indexTable[code & 7]));
      return code;
    };
    for (let i = 0, oi = 0; i < samples.length; i += 2, oi++) {
      const c1 = encSample(samples[i]);
      let b = c1 & 0x0F;
      if (i + 1 < samples.length) b |= (encSample(samples[i + 1]) & 0x0F) << 4;
      out[oi] = b;
    }
    return out;
  }

  function decodeAdpcm(data, sampleCount) {
    const count = sampleCount || data.length * 2;
    const out = new Int16Array(count);
    let pred = 0, index = 0, oi = 0;
    const dec = (code) => {
      const step = stepTable[index];
      let diff = step >> 3;
      if (code & 4) diff += step;
      if (code & 2) diff += step >> 1;
      if (code & 1) diff += step >> 2;
      pred = Math.max(-32768, Math.min(32767, (code & 8) ? pred - diff : pred + diff));
      index = Math.max(0, Math.min(88, index + indexTable[code & 7]));
      return pred;
    };
    for (let i = 0; i < data.length && oi < count; i++) {
      const b = data[i];
      out[oi++] = dec(b & 0x0F);
      if (oi < count) out[oi++] = dec((b >> 4) & 0x0F);
    }
    return out;
  }

  function bytesToB64(bytes) {
    let bin = '';
    for (let i = 0; i < bytes.length; i++) bin += String.fromCharCode(bytes[i]);
    return btoa(bin);
  }
  function b64ToBytes(str) {
    const bin = atob(str);
    const out = new Uint8Array(bin.length);
    for (let i = 0; i < bin.length; i++) out[i] = bin.charCodeAt(i);
    return out;
  }

  class VoiceClient {
    constructor(opts) {
      this.onFrame = opts.onFrame || function () {};
      this.onError = opts.onError || function () {};
      this.captureCtx = null;
      this.playCtx = null;
      this.micStream = null;
      this.procNode = null;
      this.sourceNode = null;
      this.playGain = null;
      this.streams = new Map();
      this.muted = false;
      this.running = false;
    }

    ensurePlayback() {
      try {
        if (!this.playCtx) {
          this.playCtx = new (window.AudioContext || window.webkitAudioContext)();
          this.playGain = this.playCtx.createGain();
          this.playGain.gain.value = this.muted ? 0 : 1;
          this.playGain.connect(this.playCtx.destination);
        }
        if (this.playCtx.state === 'suspended') this.playCtx.resume().catch(() => {});
      } catch (_) {}
    }

    async start() {
      if (this.running) return true;
      try {
        if (!navigator.mediaDevices || !navigator.mediaDevices.getUserMedia) throw new Error('microphone not supported');
        this.micStream = await navigator.mediaDevices.getUserMedia({
          audio: { channelCount: 1, echoCancellation: true, noiseSuppression: true, autoGainControl: true }
        });
        this.ensurePlayback();
        this.captureCtx = new (window.AudioContext || window.webkitAudioContext)();
        if (this.captureCtx.state === 'suspended') await this.captureCtx.resume().catch(() => {});
        const src = this.captureCtx.createMediaStreamSource(this.micStream);
        const proc = this.captureCtx.createScriptProcessor(1024, 1, 1);
        const sr = this.captureCtx.sampleRate;
        const ratio = sr / SAMPLE_RATE;
        let inAccum = [];
        let outAccum = [];
        let pos = 0;
        proc.onaudioprocess = (ev) => {
          if (!this.running) return;
          const input = ev.inputBuffer.getChannelData(0);
          for (let i = 0; i < input.length; i++) inAccum.push(input[i]);
          while (true) {
            const idx = Math.floor(pos);
            if (idx + 1 >= inAccum.length) break;
            const frac = pos - idx;
            const s = inAccum[idx] * (1 - frac) + inAccum[idx + 1] * frac;
            outAccum.push(Math.max(-1, Math.min(1, s)));
            pos += ratio;
            if (outAccum.length >= CHUNK_SAMPLES) {
              const pcm = new Int16Array(CHUNK_SAMPLES);
              for (let k = 0; k < CHUNK_SAMPLES; k++) pcm[k] = Math.max(-32768, Math.min(32767, Math.round(outAccum[k] * 32767)));
              outAccum = outAccum.slice(CHUNK_SAMPLES);
              this.onFrame(bytesToB64(encodeAdpcm(pcm)));
            }
          }
          const consumed = Math.floor(pos);
          if (consumed > 0) { inAccum = inAccum.slice(consumed); pos -= consumed; }
          if (inAccum.length > sr * 2) inAccum = inAccum.slice(-Math.floor(sr));
        };
        const zero = this.captureCtx.createGain();
        zero.gain.value = 0;
        src.connect(proc);
        proc.connect(zero);
        zero.connect(this.captureCtx.destination);
        this.sourceNode = src;
        this.procNode = proc;
        this.running = true;
        return true;
      } catch (e) {
        this.onError(String(e && e.message ? e.message : e));
        this.stop();
        return false;
      }
    }

    stop() {
      this.running = false;
      try { if (this.procNode) { this.procNode.onaudioprocess = null; this.procNode.disconnect(); } } catch (_) {}
      try { if (this.sourceNode) this.sourceNode.disconnect(); } catch (_) {}
      try { if (this.micStream) this.micStream.getTracks().forEach(t => t.stop()); } catch (_) {}
      try { if (this.captureCtx) this.captureCtx.close(); } catch (_) {}
      this.micStream = null; this.procNode = null; this.sourceNode = null;
      this.captureCtx = null;
      this.streams.clear();
    }

    setMuted(m) {
      this.muted = !!m;
      try { if (this.playGain) this.playGain.gain.value = this.muted ? 0 : 1; } catch (_) {}
    }

    onRemoteFrame(from, b64) {
      this.ensurePlayback();
      if (!this.playCtx || !this.playGain) return;
      try {
        const bytes = b64ToBytes(b64);
        const pcm = decodeAdpcm(bytes);
        if (!pcm.length) return;
        const ctx = this.playCtx;
        const buf = ctx.createBuffer(1, pcm.length, SAMPLE_RATE);
        const data = buf.getChannelData(0);
        for (let i = 0; i < pcm.length; i++) data[i] = pcm[i] / 32768;
        const node = ctx.createBufferSource();
        node.buffer = buf;
        node.connect(this.playGain);
        let st = this.streams.get(from);
        if (!st) { st = { nextTime: 0 }; this.streams.set(from, st); }
        const now = ctx.currentTime;
        if (st.nextTime < now + 0.01) st.nextTime = now + 0.03;
        // If the stream stalled for a long time, reset its schedule.
        if (st.nextTime > now + 0.6) st.nextTime = now + 0.05;
        node.start(st.nextTime);
        st.nextTime += pcm.length / SAMPLE_RATE;
      } catch (_) {}
    }

    onRemoteStop(from) {
      this.streams.delete(from);
    }
  }

  global.WMTVoice = { SAMPLE_RATE, CHUNK_SAMPLES, encodeAdpcm, decodeAdpcm, bytesToB64, b64ToBytes, VoiceClient };
})(typeof window !== 'undefined' ? window : globalThis);
