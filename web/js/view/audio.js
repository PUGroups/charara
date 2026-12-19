/*
 * VIEW (web only): tiny Web Audio synth, no sound files. Kotlin: SoundPool / libGDX Sound with the same event names.
 */
var AL = window.AL = window.AL || {};

AL.Sfx = (function () {
  let ctx = null, muted = false;
  try { muted = localStorage.getItem("alillya.mute") === "1"; } catch (e) { /* storage can be unavailable */ }

  function ac() {
    if (!ctx) { try { ctx = new (window.AudioContext || window.webkitAudioContext)(); } catch (e) { return null; } }
    if (ctx.state === "suspended") ctx.resume();
    return ctx;
  }
  function tone(f, d, type, vol, delay, to) {
    const c = muted ? null : ac();
    if (!c) return;
    const t = c.currentTime + (delay || 0), o = c.createOscillator(), g = c.createGain();
    o.type = type || "sine";
    o.frequency.setValueAtTime(f, t);
    if (to) o.frequency.exponentialRampToValueAtTime(to, t + d);
    g.gain.setValueAtTime(0.0001, t);
    g.gain.exponentialRampToValueAtTime(vol || 0.12, t + 0.015);
    g.gain.exponentialRampToValueAtTime(0.0001, t + d);
    o.connect(g); g.connect(c.destination);
    o.start(t); o.stop(t + d + 0.02);
  }
  function noise(d, vol, delay, hz) {
    const c = muted ? null : ac();
    if (!c) return;
    const len = Math.floor(c.sampleRate * d), buf = c.createBuffer(1, len, c.sampleRate), data = buf.getChannelData(0);
    for (let i = 0; i < len; i++) data[i] = (Math.random() * 2 - 1) * (1 - i / len);
    const s = c.createBufferSource(), f = c.createBiquadFilter(), g = c.createGain(), t = c.currentTime + (delay || 0);
    f.type = "lowpass"; f.frequency.value = hz || 900;
    g.gain.value = vol || 0.1;
    s.buffer = buf; s.connect(f); f.connect(g); g.connect(c.destination);
    s.start(t);
  }

  return {
    isMuted() { return muted; },
    setMuted(m) { muted = !!m; try { localStorage.setItem("alillya.mute", m ? "1" : "0"); } catch (e) { /* ignore */ } },
    unlock() { ac(); },
    found() { [659, 784, 988, 1319].forEach(function (f, i) { tone(f, 0.22, "triangle", 0.12, i * 0.07); }); },
    miss() { tone(150, 0.12, "sine", 0.1, 0, 90); },
    tick() { tone(900, 0.04, "square", 0.04); },
    snap() { tone(300, 0.07, "square", 0.07, 0, 180); noise(0.06, 0.08, 0, 2400); },
    lift() { tone(520, 0.08, "triangle", 0.07, 0, 760); },
    jam() { tone(110, 0.25, "sawtooth", 0.07, 0, 70); noise(0.2, 0.06, 0, 500); },
    power() { tone(120, 0.9, "sawtooth", 0.06, 0, 420); [392, 523, 659, 784].forEach(function (f, i) { tone(f, 0.4, "triangle", 0.1, 0.5 + i * 0.1); }); },
    letter() { tone(520, 0.07, "sine", 0.08); },
    right() { [523, 659, 784, 1047].forEach(function (f, i) { tone(f, 0.3, "triangle", 0.13, i * 0.08); }); },
    wrong() { tone(200, 0.22, "sawtooth", 0.07, 0, 120); },
    swap() { tone(420, 0.06, "triangle", 0.06, 0, 560); },
    pop(chain) { const b = 520 * Math.pow(1.122, Math.min(8, chain || 1) - 1); tone(b, 0.1, "triangle", 0.1, 0, b * 1.5); noise(0.05, 0.05, 0, 3000); },
    combo() { [392, 523, 659, 880].forEach(function (f, i) { tone(f, 0.18, "square", 0.05, i * 0.05); }); noise(0.25, 0.08, 0, 2200); },
    chime() { [784, 988, 1175, 1568].forEach(function (f, i) { tone(f, 0.5, "sine", 0.1, i * 0.09); }); },
    star(i) { tone(700 + i * 160, 0.35, "triangle", 0.12, 0); tone(1400 + i * 320, 0.3, "sine", 0.05, 0.03); },
    win() { [523, 659, 784, 1047, 1319].forEach(function (f, i) { tone(f, 0.45, "triangle", 0.11, i * 0.1); }); },
    lose() { [330, 262, 196].forEach(function (f, i) { tone(f, 0.4, "sawtooth", 0.05, i * 0.14); }); },
    open() { noise(1.4, 0.12, 0, 380); tone(80, 1.4, "sawtooth", 0.07, 0, 150); [523, 659, 784, 1047, 1319].forEach(function (f, i) { tone(f, 0.7, "triangle", 0.11, 0.9 + i * 0.12); }); }
  };
})();
