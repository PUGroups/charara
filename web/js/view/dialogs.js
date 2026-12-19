/*
 * VIEW (web only): intro, menu and ending cards. No browser dialogs (confirm/alert are not available in artifacts).
 */
var AL = window.AL = window.AL || {};

AL.Dialogs = (function () {
  const $ = function (id) { return document.getElementById(id); };
  const STAR = '<svg viewBox="0 0 24 24"><path d="M12 2l2.9 6.9 7.5.6-5.7 4.9 1.8 7.3L12 17.8 5.5 21.7l1.8-7.3L1.6 9.5l7.5-.6z"/></svg>';
  function fmt(ms) { const s = Math.round(ms / 1000), m = Math.floor(s / 60); return m + ":" + (s % 60 < 10 ? "0" : "") + (s % 60); }
  function on(id, fn) { const b = $(id); if (b) b.addEventListener("click", fn); }

  return {
    intro: function (o) {
      const m = $("intro");
      m.innerHTML = '<div class="mcard"><h1 class="big">العلّية</h1><p class="sub">غرفة منسيّة فوق البيت، وبابٌ موصد.<br>ابحث، شغّل، ثم افتح.</p>' +
        '<ol class="steps"><li><b>١</b><span>اسحب الغرفة وابحث عن الأشياء الضائعة: مفتاح، كرسي، مصباح... وعلى كلٍّ منها حرف.</span></li>' +
        '<li><b>٢</b><span>ركّب التروس لتشغّل الآلة القديمة.</span></li>' +
        '<li><b>٣</b><span>اجمع الحروف على العجلة وحلّ الألغاز لتفتح الباب.</span></li></ol>' +
        '<div class="col">' + (o.hasSave ? '<button class="btn main" id="inCont">تابع من حيث توقفت</button><button class="btn" id="inNew">ابدأ من جديد</button>' : '<button class="btn main" id="inNew">ابدأ</button>') + "</div></div>";
      m.hidden = false;
      on("inCont", function () { m.hidden = true; o.onContinue(); });
      on("inNew", function () { m.hidden = true; o.onNew(); });
    },
    menu: function (o) {
      const m = $("intro");
      m.innerHTML = '<div class="mcard"><h1 class="big" style="font-size:36px">القائمة</h1><p class="sub">يُحفظ تقدّمك تلقائيًا على هذا الجهاز.</p>' +
        '<div class="col"><button class="btn main" id="mnBack">متابعة اللعب</button>' + (o.onExit ? '<button class="btn" id="mnExit">' + (o.exitLabel || "العودة إلى الخريطة") + "</button>" : "") + '<button class="btn" id="mnNew">' + (o.newLabel || "إعادة المرحلة من البداية") + '</button></div></div>';
      m.hidden = false;
      on("mnBack", function () { m.hidden = true; });
      on("mnExit", function () { m.hidden = true; o.onExit(); });
      on("mnNew", function () {
        const b = $("mnNew");
        if (!b.dataset.sure) { b.dataset.sure = "1"; b.textContent = "اضغط مرة أخرى للتأكيد"; return; }
        m.hidden = true; o.onNew();
      });
    },
    ending: function (st, o) {
      const m = $("ending");
      let stars = "";
      for (let i = 0; i < 3; i++) stars += STAR.replace("<svg", i < st.stars ? '<svg class="on"' : "<svg");
      m.innerHTML = '<div class="mcard"><h1 class="big" style="font-size:42px">انفتح الباب!</h1><p class="sub">خرجتَ من العلّية إلى النور، بعدما جمعتَ الأشياء وشغّلتَ الآلة وحللتَ الألغاز.</p>' +
        '<div class="stars">' + stars + '</div><div class="stat"><span><b>' + fmt(st.ms) + '</b>الوقت</span><span><b>' + st.hints + '</b>التلميحات</span><span><b>' + st.misses + '</b>الأخطاء</span></div>' +
        '<div class="col"><button class="btn main" id="enAgain">العب من جديد</button><button class="btn" id="enView">أرِني الباب المفتوح</button></div></div>';
      m.hidden = false;
      on("enAgain", function () { m.hidden = true; o.onAgain(); });
      on("enView", function () { m.hidden = true; });
    }
  };
})();
