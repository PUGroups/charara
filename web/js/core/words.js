/*
 * CORE (portable to Kotlin): the word wheel with a small crossword, in the spirit of Kalimat Crash.
 * The player forms words from the ring's letters; a word that belongs to the crossword is written into the grid,
 * any other word the ring can spell and the list accepts is a bonus word. Plain data in, plain data out; no DOM, no clock.
 *
 * Level data (AL.Data.WORDS[i]): { name, letters:[ring], w, h, words:[{w, r, c, d}], accept:[bonus words] }
 *   d "h" runs along +c, d "v" runs along +r. The view mirrors columns for right-to-left text (x = (w-1-c) * cell), the core never does.
 * Kotlin mapping: data class WordsLevel / PlacedWord; class WordsState(val found: BooleanArray, val hinted: MutableSet<Int>, ...);
 * object Words with the same functions; cell keys are Ints (r * 32 + c).
 */
var AL = window.AL = window.AL || {};

AL.Words = {
  MIN_LEN: 3,
  key(r, c) { return r * 32 + c; },

  create(level) {
    return { found: level.words.map(function () { return false; }), hinted: {}, bonus: [], hints: 0, wrong: 0 };
  },

  /** The grid cells of word i, first letter first. @returns {{r:number,c:number,ch:string}[]} */
  cells(level, i) {
    const x = level.words[i], out = [], L = Array.from(x.w);
    for (let k = 0; k < L.length; k++) out.push({ r: x.r + (x.d === "v" ? k : 0), c: x.c + (x.d === "h" ? k : 0), ch: L[k] });
    return out;
  },

  /** Letters visible right now: key -> letter. A cell is visible when a found word or a hint wrote it. */
  shown(state, level) {
    const out = {};
    level.words.forEach(function (x, i) {
      AL.Words.cells(level, i).forEach(function (p) {
        const k = AL.Words.key(p.r, p.c);
        if (state.found[i] || state.hinted[k]) out[k] = p.ch;
      });
    });
    return out;
  },

  /** A word whose cells are all visible counts as found (its letters came from crossing words or hints). @returns {number[]} words newly found */
  sweep(state, level) {
    const auto = [];
    let again = true;
    while (again) {
      again = false;
      const sh = AL.Words.shown(state, level);
      level.words.forEach(function (x, i) {
        if (state.found[i]) return;
        if (AL.Words.cells(level, i).every(function (p) { return sh[AL.Words.key(p.r, p.c)] != null; })) { state.found[i] = true; auto.push(i); again = true; }
      });
    }
    return auto;
  },

  /**
   * A word was formed on the wheel.
   * @returns {{r:"word"|"bonus"|"again"|"short"|"no", i:number, auto:number[]}}
   *   word = a crossword word (i = its index, auto = other words completed by its letters), bonus = an accepted extra word,
   *   again = already found, short = fewer than 3 letters, no = not a word of this level
   */
  submit(state, level, word) {
    const w = AL.Text.norm(word), res = { r: "no", i: -1, auto: [] };
    if (w.length < AL.Words.MIN_LEN) { res.r = "short"; return res; }
    for (let i = 0; i < level.words.length; i++) {
      if (AL.Text.norm(level.words[i].w) !== w) continue;
      if (state.found[i]) { res.r = "again"; res.i = i; return res; }
      state.found[i] = true;
      res.r = "word"; res.i = i; res.auto = AL.Words.sweep(state, level);
      return res;
    }
    for (let j = 0; j < level.accept.length; j++) {
      if (AL.Text.norm(level.accept[j]) !== w) continue;
      if (state.bonus.indexOf(w) >= 0) { res.r = "again"; return res; }
      state.bonus.push(w);
      res.r = "bonus";
      return res;
    }
    state.wrong++;
    return res;
  },

  /**
   * Writes one hidden letter into the grid: the cell crossed by the most unfound words, ties by word order then position.
   * @returns {{r:number,c:number,ch:string,auto:number[]}|null} null when nothing is hidden
   */
  hint(state, level) {
    const sh = AL.Words.shown(state, level), cover = {};
    level.words.forEach(function (x, i) {
      if (state.found[i]) return;
      AL.Words.cells(level, i).forEach(function (p) { const k = AL.Words.key(p.r, p.c); cover[k] = (cover[k] || 0) + 1; });
    });
    let best = null;
    level.words.forEach(function (x, i) {
      if (state.found[i]) return;
      AL.Words.cells(level, i).forEach(function (p, pos) {
        const k = AL.Words.key(p.r, p.c);
        if (sh[k] != null) return;
        const score = cover[k] * 100 - i * 4 - pos * 0.01;
        if (!best || score > best.score) best = { score: score, p: p, k: k };
      });
    });
    if (!best) return null;
    state.hinted[best.k] = true;
    state.hints++;
    return { r: best.p.r, c: best.p.c, ch: best.p.ch, auto: AL.Words.sweep(state, level) };
  },

  done(state) { return state.found.every(Boolean); },
  left(state) { return state.found.filter(function (v) { return !v; }).length; },

  /** 0 until finished; 1 star for finishing, 2 with at most one hint, 3 with at most one hint and two bonus words (or all of them if fewer). */
  stars(state, level) {
    if (!AL.Words.done(state)) return 0;
    if (state.hints > 1) return 1;
    return state.bonus.length >= Math.min(2, level.accept.length) ? 3 : 2;
  },

  /** Data check used by the tests and by the generator. @returns {string[]} problems, empty when the level is sound */
  validate(level) {
    const errs = [], W = level.w, H = level.h, cnt = {}, grid = {};
    level.letters.forEach(function (ch) { cnt[ch] = (cnt[ch] || 0) + 1; });
    function spell(w) {
      const m = {};
      return Array.from(w).every(function (ch) { m[ch] = (m[ch] || 0) + 1; return m[ch] <= (cnt[ch] || 0); });
    }
    if (level.letters.length < 4 || level.letters.length > 7) errs.push("ring size " + level.letters.length);
    const seen = {};
    level.words.forEach(function (x, i) {
      const tag = "word " + i + " " + x.w + ": ";
      if (Array.from(x.w).length < AL.Words.MIN_LEN) errs.push(tag + "too short");
      if (AL.Text.norm(x.w) !== x.w) errs.push(tag + "not normalised");
      if (!spell(x.w)) errs.push(tag + "not spellable from the ring");
      if (seen[x.w]) errs.push(tag + "duplicate");
      seen[x.w] = 1;
      if (x.d !== "h" && x.d !== "v") errs.push(tag + "bad direction");
      AL.Words.cells(level, i).forEach(function (p) {
        if (p.r < 0 || p.c < 0 || p.r >= H || p.c >= W) { errs.push(tag + "outside the grid"); return; }
        const k = AL.Words.key(p.r, p.c);
        if (grid[k] && grid[k] !== p.ch) errs.push(tag + "clashes at " + p.r + "," + p.c);
        grid[k] = p.ch;
      });
    });
    // every run of two or more letters in a line must be exactly one placed word (no accidental words, no overlaps, no touching words)
    function runs(dir) {
      const out = [];
      for (let a = 0; a < (dir === "h" ? H : W); a++) {
        let start = -1;
        for (let b = 0; b <= (dir === "h" ? W : H); b++) {
          const r = dir === "h" ? a : b, c = dir === "h" ? b : a;
          const has = r < H && c < W && grid[AL.Words.key(r, c)] != null;
          if (has && start < 0) start = b;
          if (!has && start >= 0) {
            if (b - start >= 2) out.push({ a: a, start: start, len: b - start });
            start = -1;
          }
        }
      }
      return out;
    }
    ["h", "v"].forEach(function (dir) {
      const placed = level.words.filter(function (x) { return x.d === dir; });
      const rs = runs(dir);
      rs.forEach(function (run) {
        const ok = placed.some(function (x) {
          const a = dir === "h" ? x.r : x.c, s = dir === "h" ? x.c : x.r;
          return a === run.a && s === run.start && Array.from(x.w).length === run.len;
        });
        if (!ok) errs.push("unplanned " + dir + " run at line " + run.a + " from " + run.start + " length " + run.len);
      });
      placed.forEach(function (x) {
        const a = dir === "h" ? x.r : x.c, s = dir === "h" ? x.c : x.r;
        if (!rs.some(function (run) { return a === run.a && s === run.start && Array.from(x.w).length === run.len; })) errs.push("word " + x.w + " is not a whole run");
      });
    });
    // one connected picture
    if (level.words.length) {
      const adj = level.words.map(function (x, i) {
        const mine = AL.Words.cells(level, i).map(function (p) { return AL.Words.key(p.r, p.c); });
        return level.words.map(function (y, j) { return i !== j && AL.Words.cells(level, j).some(function (p) { return mine.indexOf(AL.Words.key(p.r, p.c)) >= 0; }); });
      });
      const reach = { 0: true }, queue = [0];
      while (queue.length) { const i = queue.pop(); adj[i].forEach(function (v, j) { if (v && !reach[j]) { reach[j] = true; queue.push(j); } }); }
      if (Object.keys(reach).length !== level.words.length) errs.push("the crossword is not connected");
    }
    // every ring letter is used by a placed word
    level.letters.forEach(function (ch) { if (!level.words.some(function (x) { return x.w.indexOf(ch) >= 0; })) errs.push("ring letter " + ch + " is unused"); });
    // bonus words
    const bs = {};
    level.accept.forEach(function (b) {
      const tag = "bonus " + b + ": ";
      if (AL.Text.norm(b) !== b) errs.push(tag + "not normalised");
      if (Array.from(b).length < AL.Words.MIN_LEN) errs.push(tag + "too short");
      if (!spell(b)) errs.push(tag + "not spellable from the ring");
      if (seen[b]) errs.push(tag + "is also a crossword word");
      if (bs[b]) errs.push(tag + "duplicate");
      bs[b] = 1;
    });
    return errs;
  }
};
