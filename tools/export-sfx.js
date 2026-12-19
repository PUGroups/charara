/*
 * Renders the web game's synthesised sound effects (web/js/view/audio.js) to 16-bit mono WAV files, with the same
 * oscillators, envelopes and noise filter, in an OfflineAudioContext. The Kotlin game plays these with libGDX Sound.
 *
 *   node tools/export-sfx.js assets/sfx
 */
const fs = require("fs"), path = require("path");
let chromium;
try { chromium = require("playwright").chromium; } catch (e) { chromium = require("/opt/npm-tools/node_modules/playwright").chromium; }
const OUT = path.resolve(process.argv[2] || "assets/sfx");
fs.mkdirSync(OUT, { recursive: true });
const RATE = 22050;
// the web synth plays at gains of 0.04..0.13; on a phone the sound has to carry itself, so every file gets the same boost
const GAIN = 5;

// name: [seconds, steps]; a step is ["t", freq, dur, type, vol, delay, to] or ["n", dur, vol, delay, hz]
const T = function (f, d, type, vol, delay, to) { return ["t", f, d, type || "sine", vol || 0.12, delay || 0, to || 0]; };
const N = function (d, vol, delay, hz) { return ["n", d, vol || 0.1, delay || 0, hz || 900]; };
const SFX = {
  found: [0.6, [659, 784, 988, 1319].map(function (f, i) { return T(f, 0.22, "triangle", 0.12, i * 0.07); })],
  miss: [0.25, [T(150, 0.12, "sine", 0.1, 0, 90)]],
  tick: [0.12, [T(900, 0.04, "square", 0.04)]],
  snap: [0.2, [T(300, 0.07, "square", 0.07, 0, 180), N(0.06, 0.08, 0, 2400)]],
  lift: [0.2, [T(520, 0.08, "triangle", 0.07, 0, 760)]],
  jam: [0.4, [T(110, 0.25, "sawtooth", 0.07, 0, 70), N(0.2, 0.06, 0, 500)]],
  power: [1.5, [T(120, 0.9, "sawtooth", 0.06, 0, 420)].concat([392, 523, 659, 784].map(function (f, i) { return T(f, 0.4, "triangle", 0.1, 0.5 + i * 0.1); }))],
  letter: [0.2, [T(520, 0.07, "sine", 0.08)]],
  right: [0.7, [523, 659, 784, 1047].map(function (f, i) { return T(f, 0.3, "triangle", 0.13, i * 0.08); })],
  wrong: [0.4, [T(200, 0.22, "sawtooth", 0.07, 0, 120)]],
  swap: [0.2, [T(420, 0.06, "triangle", 0.06, 0, 560)]],
  combo: [0.6, [392, 523, 659, 880].map(function (f, i) { return T(f, 0.18, "square", 0.05, i * 0.05); }).concat([N(0.25, 0.08, 0, 2200)])],
  chime: [1.0, [784, 988, 1175, 1568].map(function (f, i) { return T(f, 0.5, "sine", 0.1, i * 0.09); })],
  win: [1.1, [523, 659, 784, 1047, 1319].map(function (f, i) { return T(f, 0.45, "triangle", 0.11, i * 0.1); })],
  lose: [0.9, [330, 262, 196].map(function (f, i) { return T(f, 0.4, "sawtooth", 0.05, i * 0.14); })],
  open: [2.4, [N(1.4, 0.12, 0, 380), T(80, 1.4, "sawtooth", 0.07, 0, 150)].concat([523, 659, 784, 1047, 1319].map(function (f, i) { return T(f, 0.7, "triangle", 0.11, 0.9 + i * 0.12); }))]
};
for (let c = 1; c <= 8; c++) {
  const b = 520 * Math.pow(1.122, c - 1);
  SFX["pop" + c] = [0.3, [T(b, 0.1, "triangle", 0.1, 0, b * 1.5), N(0.05, 0.05, 0, 3000)]];
}
for (let i = 0; i < 3; i++) SFX["star" + i] = [0.6, [T(700 + i * 160, 0.35, "triangle", 0.12, 0), T(1400 + i * 320, 0.3, "sine", 0.05, 0.03)]];

function wav(samples) {
  const n = samples.length, buf = Buffer.alloc(44 + n * 2);
  buf.write("RIFF", 0); buf.writeUInt32LE(36 + n * 2, 4); buf.write("WAVEfmt ", 8); buf.writeUInt32LE(16, 16);
  buf.writeUInt16LE(1, 20); buf.writeUInt16LE(1, 22); buf.writeUInt32LE(RATE, 24); buf.writeUInt32LE(RATE * 2, 28);
  buf.writeUInt16LE(2, 32); buf.writeUInt16LE(16, 34); buf.write("data", 36); buf.writeUInt32LE(n * 2, 40);
  for (let i = 0; i < n; i++) buf.writeInt16LE(Math.max(-32768, Math.min(32767, Math.round(samples[i] * GAIN * 32767))), 44 + i * 2);
  return buf;
}

(async function () {
  const browser = await chromium.launch();
  const page = await browser.newPage();
  await page.setContent("<!doctype html><body></body>");
  for (const name of Object.keys(SFX)) {
    const spec = SFX[name];
    const data = await page.evaluate(async function (a) {
      let seed = 1234567;
      const rnd = function () { seed = (seed * 1664525 + 1013904223) >>> 0; return seed / 4294967296; };
      const c = new OfflineAudioContext(1, Math.ceil(a.rate * a.sec), a.rate);
      a.steps.forEach(function (s) {
        if (s[0] === "t") {
          const f = s[1], d = s[2], type = s[3], vol = s[4], delay = s[5], to = s[6];
          const t = delay, o = c.createOscillator(), g = c.createGain();
          o.type = type; o.frequency.setValueAtTime(f, t);
          if (to) o.frequency.exponentialRampToValueAtTime(to, t + d);
          g.gain.setValueAtTime(0.0001, t);
          g.gain.exponentialRampToValueAtTime(vol, t + 0.015);
          g.gain.exponentialRampToValueAtTime(0.0001, t + d);
          o.connect(g); g.connect(c.destination); o.start(t); o.stop(t + d + 0.02);
        } else {
          const d = s[1], vol = s[2], delay = s[3], hz = s[4];
          const len = Math.floor(c.sampleRate * d), buf = c.createBuffer(1, len, c.sampleRate), arr = buf.getChannelData(0);
          for (let i = 0; i < len; i++) arr[i] = (rnd() * 2 - 1) * (1 - i / len);
          const src = c.createBufferSource(), f = c.createBiquadFilter(), g = c.createGain();
          f.type = "lowpass"; f.frequency.value = hz; g.gain.value = vol;
          src.buffer = buf; src.connect(f); f.connect(g); g.connect(c.destination); src.start(delay);
        }
      });
      const out = await c.startRendering();
      return Array.from(out.getChannelData(0));
    }, { rate: RATE, sec: spec[0], steps: spec[1] });
    // trim trailing silence
    let end = data.length;
    while (end > 1 && Math.abs(data[end - 1]) < 0.0005) end--;
    fs.writeFileSync(path.join(OUT, name + ".wav"), wav(data.slice(0, Math.min(data.length, end + 200))));
  }
  console.log("wrote", Object.keys(SFX).length, "sounds to", OUT);
  await browser.close();
})().catch(function (e) { console.error(e); process.exit(1); });
