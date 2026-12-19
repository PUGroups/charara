/*
 * VIEW (web only): the level map. Four chapters, one per room of the palace; each level is a node showing its game type and stars.
 * Kotlin: a ScrollPane of Tables, same data from AL.Data.LEVELS and AL.Store.
 */
var AL = window.AL = window.AL || {};

AL.MapView = (function () {
  const $ = AL.UI.$;
  let ctx = null, wired = false;

  const GLYPH = {
    match3: function () { return AL.Gems.icon(0); },
    words: function () { return '<b class="gl t">أ</b>'; },
    riddle: function () { return '<b class="gl p">؟</b>'; },
    hidden: function () { return '<svg viewBox="0 0 24 24" fill="currentColor"><path d="M15.5 14h-.79l-.28-.27A6.47 6.47 0 0 0 16 9.5 6.5 6.5 0 1 0 9.5 16c1.61 0 3.09-.59 4.23-1.57l.27.28v.79l5 4.99L20.49 19l-4.99-5zm-6 0C7.01 14 5 11.99 5 9.5S7.01 5 9.5 5 14 7.01 14 9.5 11.99 14 9.5 14z"/></svg>'; },
    attic: function () { return '<svg viewBox="0 0 24 24" fill="currentColor"><path d="M12 3L2 12h3v8h5v-6h4v6h5v-8h3z"/></svg>'; }
  };

  function show(store) {
    const L = AL.Data.LEVELS, cur = AL.Campaign.current(store);
    let html = "";
    AL.Data.ROOMS.forEach(function (room, ch) {
      const idx = [];
      L.forEach(function (lv, i) { if (lv.ch === ch) idx.push(i); });
      const got = idx.reduce(function (a, i) { return a + AL.Store.stars(store, L[i].id); }, 0);
      const open = AL.Campaign.unlocked(store, idx[0]);
      html += '<section class="chap' + (open ? "" : " lock") + '"><h2><span>' + room.name + "</span><small>" + AL.UI.icon("star") + got + "/" + idx.length * 3 + "</small></h2><div class=\"nodes\">";
      idx.forEach(function (i) {
        const lv = L[i], st = AL.Store.stars(store, lv.id), un = AL.Campaign.unlocked(store, i);
        html += '<button class="node' + (st ? " done" : "") + (i === cur ? " cur" : "") + (un ? "" : " lock") + '" data-i="' + i + '" aria-label="المرحلة ' + (i + 1) + " " + AL.Data.TYPES[lv.type].label + '">' +
          '<span class="no">' + (i + 1) + '</span>' + AL.UI.icon("lock", "lk") + '<span class="ty">' + (GLYPH[lv.type] || GLYPH.match3)() + "</span>" + AL.UI.starsRow(st, 3, "st") + "</button>";
      });
      html += "</div></section>";
    });
    $("mapBody").innerHTML = html;
    $("mapStars").innerHTML = AL.UI.icon("star") + "<b>" + AL.Store.earned(store) + "</b>";
    const c = $("mapBody").querySelector(".node.cur");
    if (c && c.scrollIntoView) c.scrollIntoView({ block: "center" });
  }

  return {
    init: function (c) {
      ctx = c;
      if (wired) return;
      wired = true;
      $("mapBack").innerHTML = AL.UI.icon("back");
      $("mapBack").addEventListener("click", function () { ctx.onBack(); });
      $("mapBody").addEventListener("click", function (e) {
        const n = e.target.closest(".node");
        if (!n) return;
        if (n.classList.contains("lock")) { AL.Sfx.miss(); AL.UI.toast("أنهِ المرحلة السابقة أولًا."); return; }
        AL.Sfx.tick();
        ctx.onLevel(+n.dataset.i);
      });
    },
    show: show,
    glyph: function (type) { return (GLYPH[type] || GLYPH.match3)(); }
  };
})();
