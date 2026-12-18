/*
 * CORE: riddle lock. Plain-data state, static functions.
 * Kotlin: data class LockState(val solved: BooleanArray, val reveal: IntArray); object Lock.
 * A word typed on the wheel solves whichever riddle it answers, in any order (like Kalimat Crash).
 */
var AL = window.AL = window.AL || {};

AL.Lock = {
  create(riddles) {
    return { solved: riddles.map(function () { return false; }), reveal: riddles.map(function () { return 0; }) };
  },
  /** @returns {{r:"solved"|"again"|"wrong"|"short", i:number}} */
  submit(lock, riddles, word) {
    const w = AL.Text.norm(word);
    if (w.length < 3) return { r: "short", i: -1 };
    for (let i = 0; i < riddles.length; i++) {
      if (AL.Text.norm(riddles[i].a) === w) {
        if (lock.solved[i]) return { r: "again", i: i };
        lock.solved[i] = true;
        return { r: "solved", i: i };
      }
    }
    return { r: "wrong", i: -1 };
  },
  done(lock) { return lock.solved.every(Boolean); },
  left(lock) { return lock.solved.filter(function (v) { return !v; }).length; },
  /** Reveals one more letter of riddle i (never the whole word). @returns {number} letters now shown, -1 if none */
  reveal(lock, riddles, i) {
    const len = AL.Text.norm(riddles[i].a).length;
    if (lock.solved[i] || lock.reveal[i] >= len - 1) return -1;
    return ++lock.reveal[i];
  },
  /** First unsolved riddle at or after `from`, wrapping. @returns {number} -1 when all solved */
  nextOpen(lock, from) {
    const n = lock.solved.length;
    for (let k = 0; k < n; k++) {
      const i = (from + k) % n;
      if (!lock.solved[i]) return i;
    }
    return -1;
  }
};
