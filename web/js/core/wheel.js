/*
 * CORE: letter wheel selection model (swipe or tap), plus its geometry.
 * The view only converts pointer positions into tile ids and calls down/move/up.
 * Kotlin: class Wheel(letters: List<String>) with the same methods; InputAdapter calls down/move/up.
 */
var AL = window.AL = window.AL || {};

AL.Wheel = class Wheel {
  constructor(letters) {
    this.letters = letters.slice();
    this.order = letters.map((_, i) => i); // order[slot] = letter index
    this.sel = [];                         // selected letter indexes, in order
    this.tap = false;                      // true after a single tap: taps now add letters
    this.drag = false;
    this.max = 99;                         // longest selection allowed (a riddle's answer length, for instance)
  }
  word() { return this.sel.map(i => this.letters[i]).join(""); }
  clear() { this.sel = []; this.tap = false; this.drag = false; }
  shuffle(rng) { rng.shuffle(this.order); this.clear(); }

  /** @returns {boolean} true when a drag started */
  down(id) {
    if (this.tap) {
      if (id == null) return false;
      const i = this.sel.indexOf(id);
      if (i === this.sel.length - 1) { this.sel.pop(); if (!this.sel.length) this.tap = false; }
      else if (i < 0 && this.sel.length < this.max) this.sel.push(id);
      return false;
    }
    if (id == null) return false;
    this.drag = true;
    this.sel = [id];
    return true;
  }
  /** @returns {boolean} true when the selection changed */
  move(id) {
    if (!this.drag || id == null) return false;
    const i = this.sel.indexOf(id);
    if (i < 0) { if (this.sel.length >= this.max) return false; this.sel.push(id); return true; }
    if (i === this.sel.length - 2) { this.sel.pop(); return true; }
    return false;
  }
  /** @returns {"submit"|"none"} */
  up() {
    if (!this.drag) return "none";
    this.drag = false;
    if (this.sel.length === 1) { this.tap = true; return "none"; }
    return "submit";
  }
  /** keyboard: add the first unused tile showing this letter (ok(i) can veto a tile, e.g. a locked one) */
  key(ch, ok) {
    if (this.sel.length >= this.max) return false;
    const i = this.letters.findIndex((c, j) => c === ch && !this.sel.includes(j) && (!ok || ok(j)));
    if (i < 0) return false;
    this.tap = true;
    this.sel.push(i);
    return true;
  }
  backspace() { this.sel.pop(); if (!this.sel.length) this.tap = false; }

  tileSize(size) { return size * (this.order.length > 6 ? 0.2 : 0.22); }
  /** @returns {{x:number,y:number}[]} tile centres indexed by letter index */
  centers(size) {
    const n = this.order.length, R = (size - this.tileSize(size)) / 2 - 6, out = new Array(n);
    this.order.forEach((li, k) => {
      const a = -Math.PI / 2 + 2 * Math.PI * k / n;
      out[li] = { x: size / 2 + R * Math.cos(a), y: size / 2 + R * Math.sin(a) };
    });
    return out;
  }
  /** @returns {number|null} letter index under the point */
  tileAt(centers, size, x, y) {
    const lim = this.tileSize(size) * 0.52;
    let best = -1, bd = 1e9;
    centers.forEach((c, i) => { const d = Math.hypot(c.x - x, c.y - y); if (d < lim && d < bd) { bd = d; best = i; } });
    return best < 0 ? null : best;
  }
};
