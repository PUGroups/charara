/*
 * CORE (portable): which level comes next and what is unlocked. Levels live in AL.Data.LEVELS (see data/levels.js):
 *   { id, ch (chapter index), type, ref (index into that type's data), name }
 * A level opens when the one before it has at least one star; a room of the palace opens with its chapter.
 * Kotlin: object Campaign with the same functions over a List<Level>.
 */
var AL = window.AL = window.AL || {};

AL.Campaign = (function () {
  const L = function () { return AL.Data.LEVELS; };

  function unlocked(store, i) { return i === 0 || (i > 0 && i < L().length && AL.Store.done(store, L()[i - 1].id)); }
  function indexOf(id) { for (let i = 0; i < L().length; i++) if (L()[i].id === id) return i; return -1; }
  /** The level to play next: the first one not yet finished. -1 when everything is done. */
  function current(store) {
    for (let i = 0; i < L().length; i++) if (!AL.Store.done(store, L()[i].id)) return i;
    return -1;
  }
  function chapterStart(ch) { for (let i = 0; i < L().length; i++) if (L()[i].ch === ch) return i; return -1; }
  function roomOpen(store, room) { const i = chapterStart(room); return i >= 0 && unlocked(store, i); }
  function totalStars() { return L().length * 3; }

  return { unlocked: unlocked, indexOf: indexOf, current: current, chapterStart: chapterStart, roomOpen: roomOpen, totalStars: totalStars };
})();
