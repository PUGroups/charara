/*
 * CORE (portable to Kotlin): riddle levels. Each level is a few riddles answered one at a time on a letter wheel.
 * The wheel of a riddle holds the answer's letters plus a few decoys; the player forms the answer, hints reveal letters in the slots.
 * Plain data in, plain data out; no DOM, no clock; decoys come from a seeded AL.Rng so a riddle always shows the same wheel.
 * Level data (AL.Data.QUIZ[i]): { name, riddles:[{ q, a, note }] }
 * Kotlin mapping: data class Riddle; class QuizState(var at: Int, val solved: BooleanArray, val reveal: IntArray, var wrong: Int, var hints: Int); object Quiz.
 */
var AL = window.AL = window.AL || {};

AL.Quiz = {
  POOL: "ابتثجحخدذرزسشصضطظعغفقكلمنهوي",
  MAX_RING: 8,

  create(level) {
    return { at: 0, solved: level.riddles.map(function () { return false; }), reveal: level.riddles.map(function () { return 0; }), wrong: 0, hints: 0 };
  },

  answer(level, i) { return AL.Text.norm(level.riddles[i].a); },

  /** The wheel of riddle i: the answer's letters plus decoys, in a fixed order. @returns {string[]} */
  ring(level, i) {
    const ans = Array.from(AL.Quiz.answer(level, i));
    let seed = 7 + i * 131;
    ans.forEach(function (ch) { seed = (seed * 31 + ch.charCodeAt(0)) | 0; });
    const rng = new AL.Rng(seed), pool = Array.from(AL.Quiz.POOL).filter(function (ch) { return ans.indexOf(ch) < 0; });
    rng.shuffle(pool);
    const decoys = Math.max(2, 6 - ans.length), out = ans.concat(pool.slice(0, Math.min(decoys, AL.Quiz.MAX_RING - ans.length)));
    rng.shuffle(out);
    return out;
  },

  /** @returns {{r:"right"|"wrong"|"short"|"again", i:number}} */
  submit(state, level, word) {
    const i = state.at, w = AL.Text.norm(word);
    if (state.solved[i]) return { r: "again", i: i };
    if (w.length < 2) return { r: "short", i: i };
    if (w === AL.Quiz.answer(level, i)) { state.solved[i] = true; return { r: "right", i: i }; }
    state.wrong++;
    return { r: "wrong", i: i };
  },

  /** Shows one more letter of the current answer (never the whole word). @returns {{i:number,k:number,ch:string}|null} */
  hint(state, level) {
    const i = state.at, ans = Array.from(AL.Quiz.answer(level, i));
    if (state.solved[i] || state.reveal[i] >= ans.length - 1) return null;
    const k = state.reveal[i]++;
    state.hints++;
    return { i: i, k: k, ch: ans[k] };
  },

  /** Moves to the next unsolved riddle. @returns {number} its index, -1 when all are solved */
  next(state) {
    const n = state.solved.length;
    for (let k = 1; k <= n; k++) {
      const i = (state.at + k) % n;
      if (!state.solved[i]) { state.at = i; return i; }
    }
    return -1;
  },

  done(state) { return state.solved.every(Boolean); },
  mistakes(state) { return state.wrong + state.hints; },
  /** Stars the player can still reach: 3 up to one mistake or hint, 2 up to four, then 1. */
  potential(state) { const m = AL.Quiz.mistakes(state); return m <= 1 ? 3 : m <= 4 ? 2 : 1; },
  stars(state) { return AL.Quiz.done(state) ? AL.Quiz.potential(state) : 0; },

  /** Data check for tests. @returns {string[]} */
  validate(level) {
    const errs = [], seen = {};
    if (level.riddles.length < 3) errs.push("fewer than three riddles");
    level.riddles.forEach(function (r, i) {
      const tag = "riddle " + i + " " + r.a + ": ";
      const a = AL.Text.norm(r.a);
      if (a !== r.a) errs.push(tag + "answer not normalised");
      if (/[\u0621\u0624\u0626\u0649\u0622\u0623\u0625]/.test(r.a)) errs.push(tag + "answer has a hamza or alef maqsura");
      if (a.length < 3 || a.length > 6) errs.push(tag + "answer length " + a.length);
      if (AL.Text.norm(r.q).indexOf(a) >= 0) errs.push(tag + "the clue contains the answer");
      if (!r.q || !r.note) errs.push(tag + "missing clue or note");
      if (seen[a]) errs.push(tag + "duplicate answer");
      seen[a] = 1;
      const ring = AL.Quiz.ring(level, i), m = {};
      ring.forEach(function (ch) { m[ch] = (m[ch] || 0) + 1; });
      Array.from(a).forEach(function (ch) { m[ch] = (m[ch] || 0) - 1; });
      if (Object.keys(m).some(function (k) { return m[k] < 0; })) errs.push(tag + "the wheel cannot spell the answer");
      if (ring.length > AL.Quiz.MAX_RING || ring.length < 5) errs.push(tag + "wheel size " + ring.length);
    });
    return errs;
  }
};
