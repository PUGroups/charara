/*
 * CORE (portable to Kotlin). Rules for everything in js/core and js/data:
 *  - no DOM, no window.*, no Date, no Math.random (time and randomness come in as arguments)
 *  - plain data in, plain data out; state is one object, changed only by AL.Game.dispatch
 * Kotlin mapping: AL.Rng -> class Rng(seed: Int), AL.Text -> object Text.
 */
var AL = window.AL = window.AL || {};

AL.Rng = class Rng {
  constructor(seed) { this.s = seed | 0; }
  /** @returns {number} float in [0,1). Kotlin: Int arithmetic wraps like Math.imul, use ushr for >>> */
  next() {
    this.s = (this.s + 0x6D2B79F5) | 0;
    let t = Math.imul(this.s ^ (this.s >>> 15), 1 | this.s);
    t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t;
    return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
  }
  int(n) { return Math.floor(this.next() * n); }
  shuffle(a) {
    for (let i = a.length - 1; i > 0; i--) {
      const j = this.int(i + 1), t = a[i];
      a[i] = a[j]; a[j] = t;
    }
    return a;
  }
};

AL.Text = {
  /** Comparable Arabic: drops marks and tatweel, unifies alef forms and alef maqsura. */
  norm(s) {
    return s.replace(/[\u064B-\u065F\u0670\u0640]/g, "")
            .replace(/[\u0622\u0623\u0625\u0671]/g, "\u0627")
            .replace(/\u0649/g, "\u064A");
  }
};
