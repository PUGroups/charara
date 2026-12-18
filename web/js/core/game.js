/*
 * CORE: the game state machine. One plain state object, changed only by AL.Game.dispatch(state, intent).
 * Intents go in, events come out; the view reacts to events and never edits state itself.
 * Time is passed in (intent.now, ms); randomness comes from AL.Rng seeded by state.seed.
 *
 * Kotlin mapping:
 *   state   -> data class GameState (found: MutableList<String>, placed: IntArray, lock: LockState, ...)
 *   intent  -> sealed interface Intent { Tap(x,y,k,now), Place(peg,r), Word(word,now), Hint(scope,i,now) }
 *   event   -> sealed interface Event  { Found, Miss, Hot, Placed, Machine, Solved, Again, Wrong, Short, Open, Hint, Cool, NoPower }
 *   serialize/restore -> kotlinx.serialization (state is plain data on purpose).
 */
var AL = window.AL = window.AL || {};

AL.Game = {
  VERSION: 1,
  HINT_COOLDOWN: 20000,

  create(seed, now) {
    return {
      v: AL.Game.VERSION, seed: seed | 0,
      found: [],
      placed: AL.Data.BOARD.pegs.map(function () { return 0; }),
      machine: false,
      lock: AL.Lock.create(AL.Data.RIDDLES),
      open: false,
      hintAt: -1e9, hints: 0, misses: 0,
      t0: now || 0, t1: 0
    };
  },

  /** Validates saved data; returns a usable state or null. */
  restore(d) {
    try {
      if (!d || d.v !== AL.Game.VERSION || !Array.isArray(d.found) || !Array.isArray(d.placed)) return null;
      const ids = AL.Data.ITEMS.map(function (i) { return i.id; });
      const s = AL.Game.create(d.seed, d.t0);
      s.found = d.found.filter(function (id, k) { return ids.indexOf(id) >= 0 && d.found.indexOf(id) === k; });
      s.placed = s.placed.map(function (_, i) { return AL.Data.BOARD.radii.indexOf(d.placed[i]) >= 0 ? d.placed[i] : 0; });
      s.machine = !!d.machine;
      if (d.lock && Array.isArray(d.lock.solved) && d.lock.solved.length === s.lock.solved.length) {
        s.lock.solved = d.lock.solved.map(Boolean);
        s.lock.reveal = d.lock.reveal.map(function (n) { return n | 0; });
      }
      s.open = !!d.open && AL.Lock.done(s.lock);
      s.hints = d.hints | 0; s.misses = d.misses | 0; s.t1 = d.t1 || 0;
      return s;
    } catch (e) { return null; }
  },

  item(id) { return AL.Data.ITEMS.filter(function (i) { return i.id === id; })[0]; },
  has(state, id) { return state.found.indexOf(id) >= 0; },
  gears(state) { return AL.Data.ITEMS.filter(function (i) { return i.kind === "gear"; }); },
  /** Radii of the gears picked up so far. */
  gearsFound(state) {
    return AL.Game.gears(state).filter(function (g) { return AL.Game.has(state, g.id); }).map(function (g) { return g.r; });
  },
  /** The wheel: eight tags in fixed order; `have` says which letters are known yet. */
  wheel(state) {
    const tags = AL.Data.ITEMS.filter(function (i) { return i.kind === "tag"; });
    return { letters: tags.map(function (i) { return i.letter; }), have: tags.map(function (i) { return AL.Game.has(state, i.id); }) };
  },
  unfound(state) { return AL.Data.ITEMS.filter(function (i) { return !AL.Game.has(state, i.id); }); },

  /** What the player should do next. @returns {{t:"find"|"machine"|"lock"|"done", left?:number}} */
  objective(state) {
    if (state.open) return { t: "done" };
    const left = AL.Game.unfound(state);
    const gearsLeft = left.filter(function (i) { return i.kind === "gear"; }).length;
    const tagsLeft = left.length - gearsLeft;
    if (!state.machine) return gearsLeft === 0 ? { t: "machine" } : { t: "find", left: left.length };
    return tagsLeft === 0 ? { t: "lock", left: AL.Lock.left(state.lock) } : { t: "find", left: tagsLeft };
  },

  stats(state) {
    const stars = state.hints <= 2 && state.misses <= 10 ? 3 : (state.hints <= 5 && state.misses <= 25 ? 2 : 1);
    return { ms: Math.max(0, state.t1 - state.t0), hints: state.hints, misses: state.misses, stars: stars };
  },

  /** @returns {object[]} events */
  dispatch(state, it) {
    const ev = [], B = AL.Data.BOARD;
    switch (it.t) {
      case "tap": {
        const lim = Math.max(44, 34 / (it.k || 1));
        let best = null, bd = 1e9;
        AL.Data.ITEMS.forEach(function (m) {
          if (AL.Game.has(state, m.id)) return;
          const d = Math.hypot(m.x - it.x, m.y - it.y);
          if (d < lim && d < bd) { bd = d; best = m; }
        });
        if (best) {
          state.found.push(best.id);
          ev.push({ t: "found", id: best.id, kind: best.kind, letter: best.letter || null, left: AL.Game.unfound(state).length });
          if (!AL.Game.unfound(state).length) ev.push({ t: "allFound" });
          return ev;
        }
        const M = AL.Data.HOT.machine, D = AL.Data.HOT.door;
        const inR = function (r) { return it.x >= r.x && it.x <= r.x + r.w && it.y >= r.y && it.y <= r.y + r.h; };
        if (inR(M)) {
          ev.push({ t: "hot", id: "machine", ok: AL.Game.gearsFound(state).length > 0 || state.machine, why: "nogear" });
          return ev;
        }
        if (inR(D)) {
          if (!state.open) ev.push({ t: "hot", id: "door", ok: state.machine, why: "nopower" });
          return ev;
        }
        state.misses++;
        ev.push({ t: "miss", x: it.x, y: it.y });
        return ev;
      }
      case "place": {
        if (state.machine || it.peg < 0 || it.peg >= state.placed.length) return ev;
        if (it.r > 0) {
          if (AL.Game.gearsFound(state).indexOf(it.r) < 0) return ev;
          for (let i = 0; i < state.placed.length; i++) if (state.placed[i] === it.r) state.placed[i] = 0;
        }
        state.placed[it.peg] = it.r;
        const res = AL.Gears.evaluate(B, state.placed);
        ev.push({ t: "placed", peg: it.peg, r: it.r, res: res });
        if (res.solved) { state.machine = true; ev.push({ t: "machine" }); }
        return ev;
      }
      case "word": {
        if (!state.machine) { ev.push({ t: "nopower" }); return ev; }
        if (state.open) return ev;
        const r = AL.Lock.submit(state.lock, AL.Data.RIDDLES, it.word);
        ev.push({ t: r.r, i: r.i });
        if (r.r === "solved" && AL.Lock.done(state.lock)) { state.open = true; state.t1 = it.now; ev.push({ t: "open" }); }
        return ev;
      }
      case "hint": {
        const left = state.hintAt + AL.Game.HINT_COOLDOWN - it.now;
        if (left > 0) { ev.push({ t: "cool", ms: left }); return ev; }
        let h = null;
        if (it.scope === "gears" && !state.machine) {
          const have = AL.Game.gearsFound(state);
          for (let i = 0; i < B.solution.length && !h; i++) {
            if (state.placed[i] !== B.solution[i] && have.indexOf(B.solution[i]) >= 0) h = { t: "hint", kind: "gear", peg: i, r: B.solution[i] };
          }
        } else if (it.scope === "lock" && state.machine && !state.open) {
          const i = it.i >= 0 && !state.lock.solved[it.i] ? it.i : AL.Lock.nextOpen(state.lock, 0);
          const n = i < 0 ? -1 : AL.Lock.reveal(state.lock, AL.Data.RIDDLES, i);
          if (n >= 0) h = { t: "hint", kind: "letter", i: i, n: n };
        }
        if (!h) {
          const un = AL.Game.unfound(state);
          if (un.length) {
            const m = un[new AL.Rng(state.seed + state.hints * 7919).int(un.length)];
            h = { t: "hint", kind: "item", id: m.id, x: m.x, y: m.y };
          } else if (!state.machine) h = { t: "hint", kind: "machine" };
          else if (!state.open) h = { t: "hint", kind: "door" };
        }
        if (h) { state.hintAt = it.now; state.hints++; ev.push(h); }
        else ev.push({ t: "nohint" });
        return ev;
      }
    }
    return ev;
  }
};
