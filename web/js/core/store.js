/*
 * CORE (portable): the star economy. One plain object; nothing here touches the DOM, storage or the clock.
 *   lv  : { levelId: { s: bestStars 0..3, n: plays } }
 *   own : { slotId: variantId }   furniture bought for the palace
 *   spent: stars paid for furniture
 * Kotlin: data class Store + object StoreRules; JSON via kotlinx.serialization.
 */
var AL = window.AL = window.AL || {};

AL.Store = (function () {
  const V = 1;

  function create() { return { v: V, lv: {}, spent: 0, own: {}, room: 0, mute: false }; }

  /** Accepts anything read from storage; returns a clean state (never throws). */
  function restore(o) {
    const s = create();
    if (!o || o.v !== V || typeof o.lv !== "object" || !o.lv) return s;
    Object.keys(o.lv).forEach(function (id) {
      const p = o.lv[id];
      if (p && p.s >= 0 && p.s <= 3) s.lv[id] = { s: p.s | 0, n: Math.max(1, p.n | 0) };
    });
    if (o.own && typeof o.own === "object") Object.keys(o.own).forEach(function (k) { if (typeof o.own[k] === "string") s.own[k] = o.own[k]; });
    s.spent = Math.max(0, o.spent | 0);
    s.room = Math.max(0, o.room | 0);
    s.mute = !!o.mute;
    if (balance(s) < 0) s.spent = earned(s);          // a damaged save must not leave a negative balance
    return s;
  }

  function earned(s) { let n = 0; Object.keys(s.lv).forEach(function (k) { n += s.lv[k].s; }); return n; }
  function balance(s) { return earned(s) - s.spent; }

  /** Records a finished level. Only an improvement earns stars, so replaying cannot farm them. */
  function record(s, id, stars) {
    const st = Math.max(0, Math.min(3, stars | 0)), p = s.lv[id] || (s.lv[id] = { s: 0, n: 0 });
    const gain = Math.max(0, st - p.s);
    p.n++; p.s = Math.max(p.s, st);
    return { gain: gain, first: p.n === 1 };
  }

  function stars(s, id) { return s.lv[id] ? s.lv[id].s : 0; }
  function done(s, id) { return stars(s, id) > 0; }

  /** @returns {{ok:boolean, reason?:string, need?:number}} first purchase of a slot pays; later changes of look are free */
  function buy(s, slot, variantId) {
    if (!slot.variants.some(function (v) { return v.id === variantId; })) return { ok: false, reason: "variant" };
    if (s.own[slot.id]) { s.own[slot.id] = variantId; return { ok: true, free: true }; }
    const b = balance(s);
    if (b < slot.cost) return { ok: false, reason: "stars", need: slot.cost - b };
    s.spent += slot.cost;
    s.own[slot.id] = variantId;
    return { ok: true, free: false };
  }

  function roomProgress(s, room) {
    let n = 0;
    room.slots.forEach(function (sl) { if (s.own[sl.id]) n++; });
    return { owned: n, total: room.slots.length };
  }

  return { create: create, restore: restore, earned: earned, balance: balance, record: record, stars: stars, done: done, buy: buy, roomProgress: roomProgress };
})();
