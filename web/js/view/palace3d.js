/*
 * VIEW (web only): the palace in real 3D (THREE, r149 classic build in vendor/). One room at a time, cut away like a diorama.
 * What stands in the room comes from AL.Furn (plain data); this file only turns it into meshes, lights and a camera.
 * Kotlin/libGDX: a g3d Screen with a PerspectiveCamera, ModelBatch and one Model per variant (built from the same parts).
 */
var AL = window.AL = window.AL || {};

AL.Palace3D = (function () {
  const D2R = Math.PI / 180;
  let canvas, renderer, scene, camera, rig, roomGroup, hemi, sun, pls = [];
  let room = null, slotG = {}, markers = {}, tweens = [], fx = [], ok = false, running = false, dirty = true, last = 0;
  let az = 0.72, el = 0.58, dist = 12, look = null, home = null, goal = null, aspect = 1, picked = null;
  const matCache = {}, geoCache = {}, texCache = {};

  function mat(m, c) {
    const k = m + c;
    if (matCache[k]) return matCache[k];
    let o;
    if (m === "gloss") o = new THREE.MeshPhongMaterial({ color: c, shininess: 70, specular: 0x444444 });
    else if (m === "metal") o = new THREE.MeshPhongMaterial({ color: c, shininess: 90, specular: 0xb8a068 });
    else if (m === "glow") o = new THREE.MeshLambertMaterial({ color: c, emissive: c, emissiveIntensity: 0.9 });
    else if (m === "water") o = new THREE.MeshPhongMaterial({ color: c, shininess: 120, specular: 0xffffff, transparent: true, opacity: 0.82 });
    else o = new THREE.MeshLambertMaterial({ color: c });
    return (matCache[k] = o);
  }
  function geo(p) {
    const k = JSON.stringify([p.sh, p.s, p.r, p.h, p.seg, p.cut]);
    if (geoCache[k]) return geoCache[k];
    let g;
    if (p.sh === "box") g = new THREE.BoxGeometry(p.s[0], p.s[1], p.s[2]);
    else if (p.sh === "cyl") g = new THREE.CylinderGeometry(p.r[0], p.r[1], p.h, p.seg || 20);
    else g = new THREE.SphereGeometry(p.r, 20, 14, 0, Math.PI * 2, 0, p.cut ? Math.PI / 2 : Math.PI);
    return (geoCache[k] = g);
  }
  function mesh(p, shadow) {
    const m = new THREE.Mesh(geo(p), mat(p.m || "matte", p.c));
    m.position.set(p.p[0], p.p[1], p.p[2]);
    if (p.ro) m.rotation.set(p.ro[0] * D2R, p.ro[1] * D2R, p.ro[2] * D2R);
    m.castShadow = shadow !== false && p.m !== "glow" && p.m !== "water"; m.receiveShadow = true;
    return m;
  }

  function floorTex(f) {
    const k = JSON.stringify(f);
    if (texCache[k]) return texCache[k];
    const c = document.createElement("canvas"); c.width = c.height = 512;
    const g = c.getContext("2d"), n = 4, s = 512 / n;
    for (let i = 0; i < n; i++) for (let j = 0; j < n; j++) {
      const x = i * s, y = j * s, cx = x + s / 2, cy = y + s / 2;
      g.fillStyle = (i + j) % 2 ? f.b : f.a; g.fillRect(x, y, s, s);
      g.strokeStyle = "rgba(60,36,16,.35)"; g.lineWidth = 3; g.strokeRect(x + 1.5, y + 1.5, s - 3, s - 3);
      g.fillStyle = f.c;
      if (f.pat === "star") {
        [0, 45].forEach(function (a) { g.save(); g.translate(cx, cy); g.rotate(a * D2R); g.fillRect(-s * 0.26, -s * 0.26, s * 0.52, s * 0.52); g.restore(); });
        g.fillStyle = (i + j) % 2 ? f.a : f.b; g.beginPath(); g.arc(cx, cy, s * 0.14, 0, 7); g.fill();
      } else {
        g.save(); g.translate(cx, cy); g.rotate(45 * D2R); g.fillRect(-s * 0.2, -s * 0.2, s * 0.4, s * 0.4); g.restore();
      }
    }
    const t = new THREE.CanvasTexture(c);
    t.wrapS = t.wrapT = THREE.RepeatWrapping; t.repeat.set(2, 2); t.encoding = THREE.sRGBEncoding; t.anisotropy = 4;
    return (texCache[k] = t);
  }

  function B(w, h, d, x, y, z, c, m) { return mesh({ sh: "box", s: [w, h, d], p: [x, y + h / 2, z], c: c, m: m || "matte" }); }

  function buildRoom(r) {
    const g = new THREE.Group(), H = r.outdoor ? r.wallH : 3.2;
    const top = new THREE.MeshLambertMaterial({ map: floorTex(r.floor) }), side = mat("matte", "#6b4a2a");
    const floor = new THREE.Mesh(new THREE.BoxGeometry(6.4, 0.3, 6.4), [side, side, top, side, side, side]);
    floor.position.y = -0.15; floor.receiveShadow = true; g.add(floor);
    g.add(B(7.0, 0.32, 7.0, 0, -0.62, 0, "#3a2616"), B(6.8, 0.06, 6.8, 0, -0.32, 0, r.trim, "metal"));
    const wb = B(6.4, H, 0.3, 0, 0, -3.15, r.wall), wl = B(0.3, H, 6.4, -3.15, 0, 0, r.wall);
    g.add(wb, wl);
    g.add(B(6.0, 0.95, 0.06, 0, 0, -2.98, r.band), B(0.06, 0.95, 6.0, -2.98, 0, 0, r.band), B(6.0, 0.05, 0.08, 0, 0.95, -2.97, r.trim, "metal"), B(0.08, 0.05, 6.0, -2.97, 0.95, 0, r.trim, "metal"));
    g.add(B(6.5, 0.1, 0.38, 0, H, -3.15, r.trim, "metal"), B(0.38, 0.1, 6.5, -3.15, H, 0, r.trim, "metal"));
    if (r.outdoor) {
      for (let i = -3; i <= 3; i++) { g.add(B(0.34, 0.26, 0.34, i * 0.95, H + 0.1, -3.15, r.wall), B(0.34, 0.26, 0.34, -3.15, H + 0.1, i * 0.95, r.wall)); }
      [-1, 1].forEach(function (s) { g.add(B(0.7, 1.6, 0.7, s * 3.15, 0, -3.15, r.trim)); });
    } else if (r.window) {
      const w = r.window, y0 = w.y, cz = -2.96;
      g.add(B(w.w + 0.3, w.h + 0.3, 0.08, w.x, y0 - 0.15, cz, r.trim, "metal"));
      g.add(mesh({ sh: "cyl", r: [(w.w + 0.3) / 2, (w.w + 0.3) / 2], h: 0.08, seg: 24, p: [w.x, y0 + w.h - 0.15, cz], ro: [90, 0, 0], c: r.trim, m: "metal" }));
      g.add(B(w.w, w.h, 0.1, w.x, y0, cz + 0.01, r.sky, "glow"));
      g.add(mesh({ sh: "cyl", r: [w.w / 2, w.w / 2], h: 0.1, seg: 24, p: [w.x, y0 + w.h, cz + 0.01], ro: [90, 0, 0], c: r.sky, m: "glow" }));
      g.add(B(0.05, w.h + w.w / 2, 0.12, w.x, y0, cz + 0.03, r.trim, "metal"), B(w.w, 0.05, 0.12, w.x, y0 + w.h * 0.45, cz + 0.03, r.trim, "metal"));
    }
    return g;
  }

  function buildSlot(slot, variant) {
    const g = new THREE.Group(), spec = AL.Furn.build(slot, variant);
    spec.parts.forEach(function (p) { g.add(mesh(p)); });
    g.position.set(slot.pos[0], slot.y || 0, slot.pos[1]); g.rotation.y = (slot.rot || 0) * D2R;
    g.userData.lights = spec.lights;
    return g;
  }

  function assignLights() {
    const list = [];
    Object.keys(slotG).forEach(function (id) {
      const g = slotG[id];
      (g.userData.lights || []).forEach(function (l) {
        const v = new THREE.Vector3(l.p[0], l.p[1], l.p[2]);
        g.localToWorld(v);
        list.push({ v: v, l: l });
      });
    });
    pls.forEach(function (pl, i) {
      const o = list[i];
      if (!o) { pl.intensity = 0; return; }
      pl.position.copy(o.v); pl.color.set(o.l.c); pl.intensity = o.l.i; pl.distance = o.l.d;
    });
  }

  function markerFor(slot) {
    const g = new THREE.Group();
    g.add(mesh({ sh: "cyl", r: [0.32, 0.32], h: 0.03, seg: 28, p: [0, 0.02, 0], c: "#f3cf72", m: "glow" }, false));
    const gem = new THREE.Mesh(new THREE.OctahedronGeometry(0.2), mat("glow", "#ffd666"));
    gem.position.y = 0.95; g.add(gem); g.userData.gem = gem;
    g.position.set(slot.pos[0], slot.y || 0, slot.pos[1]);
    return g;
  }

  function setSlot(slotId, variantId, opts) {
    if (!room) return;
    const slot = room.slots.filter(function (s) { return s.id === slotId; })[0];
    if (!slot) return;
    if (slotG[slotId]) { rig.remove(slotG[slotId]); delete slotG[slotId]; }
    if (markers[slotId]) { rig.remove(markers[slotId]); delete markers[slotId]; }
    const v = variantId && slot.variants.filter(function (x) { return x.id === variantId; })[0];
    if (v) {
      const g = buildSlot(slot, v);
      g.userData.slot = slotId;
      slotG[slotId] = g; rig.add(g);
      if (opts && opts.pop) {
        g.scale.setScalar(0.01);
        tweens.push({ t0: performance.now(), ms: 520, f: function (t) { const c = 1.70158, u = t - 1; g.scale.setScalar(Math.max(0.01, 1 + (c + 1) * u * u * u + c * u * u)); } });
        spark(g.position, slot);
      }
    } else if (!(opts && opts.noMarker)) {
      markers[slotId] = markerFor(slot); markers[slotId].userData.slot = slotId; rig.add(markers[slotId]);
    }
    assignLights(); dirty = true; kick();
  }

  function spark(pos, slot) {
    const n = 36, arr = new Float32Array(n * 3), vel = [];
    for (let i = 0; i < n; i++) { arr[i * 3] = pos.x; arr[i * 3 + 1] = pos.y + 0.4; arr[i * 3 + 2] = pos.z; vel.push([(Math.random() - 0.5) * 2.2, 1 + Math.random() * 2.2, (Math.random() - 0.5) * 2.2]); }
    const g = new THREE.BufferGeometry(); g.setAttribute("position", new THREE.BufferAttribute(arr, 3));
    const m = new THREE.PointsMaterial({ color: 0xffd666, size: 0.16, transparent: true, opacity: 1, depthWrite: false });
    const pts = new THREE.Points(g, m); rig.add(pts);
    tweens.push({ t0: performance.now(), ms: 1100, f: function (t) {
      for (let i = 0; i < n; i++) { arr[i * 3] += vel[i][0] * 0.016; arr[i * 3 + 1] += (vel[i][1] - t * 3) * 0.016; arr[i * 3 + 2] += vel[i][2] * 0.016; }
      g.attributes.position.needsUpdate = true; m.opacity = 1 - t;
      if (t >= 1) { rig.remove(pts); g.dispose(); m.dispose(); }
    } });
  }

  // ---------- camera ----------
  // The cut-away room seen from outside: a 7 x 7 base slab and walls 3.4 high at the back and on the left.
  const HULL = [[-3.5, -0.8, -3.5], [3.5, -0.8, -3.5], [-3.5, -0.8, 3.5], [3.5, -0.8, 3.5], [-3.5, 3.4, -3.5], [3.5, 3.4, -3.5], [-3.5, 3.4, 3.5]];
  /** Camera distance and look target that put the whole room inside the canvas, whatever its shape (phone, tablet, desktop).
   *  Leaves a little more room at the top for the room's name label. Sets `home` (the look target) as a side effect. */
  function fit() {
    const tv = Math.tan(16 * D2R), th = tv * aspect, X = 0.96, YT = 0.80, YB = -0.95;
    const ca = Math.cos(el), dir = [ca * Math.sin(az), Math.sin(el), ca * Math.cos(az)], f = [-dir[0], -dir[1], -dir[2]];
    let rx = -f[2], rz = f[0]; const rl = Math.hypot(rx, rz); rx /= rl; rz /= rl;        // right = normalize(f x up)
    const r = [rx, 0, rz], u = [r[1] * f[2] - r[2] * f[1], r[2] * f[0] - r[0] * f[2], r[0] * f[1] - r[1] * f[0]];
    const L0 = [0, 1.15, 0], dot = function (a, b) { return a[0] * b[0] + a[1] * b[1] + a[2] * b[2]; };
    const pts = HULL.map(function (p) { const q = [p[0] - L0[0], p[1] - L0[1], p[2] - L0[2]]; return [dot(q, r), dot(q, u), dot(q, f)]; });
    function box(d, ox, oy) {
      let x0 = 9, x1 = -9, y0 = 9, y1 = -9;
      pts.forEach(function (p) {
        const w = p[2] + d, x = (p[0] - ox) / (w * th), y = (p[1] - oy) / (w * tv);
        x0 = Math.min(x0, x); x1 = Math.max(x1, x); y0 = Math.min(y0, y); y1 = Math.max(y1, y);
      });
      return [x0, x1, y0, y1];
    }
    let d = 12, ox = 0, oy = 0;
    for (let it = 0; it < 5; it++) {
      let lo = 5, hi = 40;
      for (let k = 0; k < 28; k++) {                      // the nearest distance at which everything fits
        d = (lo + hi) / 2;
        const b = box(d, ox, oy);
        if (b[0] >= -X && b[1] <= X && b[2] >= YB && b[3] <= YT) hi = d; else lo = d;
      }
      d = hi;
      const b = box(d, ox, oy);                           // then centre the room in the free area
      ox -= (0 - (b[0] + b[1]) / 2) * d * th;
      oy -= ((YT + YB) / 2 - (b[2] + b[3]) / 2) * d * tv;
    }
    if (!home) home = { x: 0, y: 0, z: 0 };
    home.x = L0[0] + r[0] * ox + u[0] * oy; home.y = L0[1] + r[1] * ox + u[1] * oy; home.z = L0[2] + r[2] * ox + u[2] * oy;
    return d;
  }
  function placeCamera() {
    camera.position.set(look.x + dist * Math.cos(el) * Math.sin(az), look.y + dist * Math.sin(el), look.z + dist * Math.cos(el) * Math.cos(az));
    camera.lookAt(look);
  }
  function resize() {
    if (!ok) return;
    const w = canvas.clientWidth || 300, h = canvas.clientHeight || 300;
    renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, 2));
    renderer.setSize(w, h, false);
    aspect = w / h; camera.aspect = aspect; camera.updateProjectionMatrix();
    if (!goal) { dist = fit(); look.set(home.x, home.y, home.z); }
    placeCamera(); dirty = true; kick();
  }

  function frame(now) {
    running = false;
    if (!ok) return;
    const busy = tweens.length || Object.keys(markers).length || (goal && (Math.abs(goal.dist - dist) > 0.01));
    if (!busy && !dirty) return;
    if (now - last < 30) { kick(); return; }
    last = now;
    for (let i = tweens.length - 1; i >= 0; i--) {
      const tw = tweens[i], t = Math.min(1, (now - tw.t0) / tw.ms);
      tw.f(t);
      if (t >= 1) tweens.splice(i, 1);
    }
    Object.keys(markers).forEach(function (id) { const m = markers[id]; m.userData.gem.position.y = 0.95 + Math.sin(now / 420 + id.length) * 0.1; m.userData.gem.rotation.y = now / 700; });
    if (goal) {
      look.x += (goal.x - look.x) * 0.14; look.y += (goal.y - look.y) * 0.14; look.z += (goal.z - look.z) * 0.14; dist += (goal.dist - dist) * 0.14;
      placeCamera();
    }
    renderer.render(scene, camera);
    dirty = false;
    kick();
  }
  function kick() { if (!running && ok) { running = true; requestAnimationFrame(frame); } }

  // ---------- public ----------
  return {
    /** @returns {boolean} false when WebGL is not available (the caller shows its flat fallback) */
    init: function (cv) {
      canvas = cv;
      try {
        if (typeof THREE === "undefined") return false;
        if (THREE.ColorManagement && "legacyMode" in THREE.ColorManagement) THREE.ColorManagement.legacyMode = false;
        renderer = new THREE.WebGLRenderer({ canvas: cv, antialias: true, alpha: true });
      } catch (e) { return false; }
      ok = true;
      renderer.outputEncoding = THREE.sRGBEncoding;
      renderer.shadowMap.enabled = true; renderer.shadowMap.type = THREE.PCFSoftShadowMap;
      scene = new THREE.Scene(); rig = new THREE.Group(); scene.add(rig);
      camera = new THREE.PerspectiveCamera(32, 1, 0.1, 80); look = new THREE.Vector3(0, 1.15, 0);
      hemi = new THREE.HemisphereLight(0xfff1d6, 0x8a6a46, 0.95); scene.add(hemi);
      sun = new THREE.DirectionalLight(0xffe3b8, 1.05); sun.position.set(5, 9, 6);
      sun.castShadow = true; sun.shadow.mapSize.set(1024, 1024); sun.shadow.bias = -0.0006;
      const sc = sun.shadow.camera; sc.left = -6; sc.right = 6; sc.top = 6; sc.bottom = -6; sc.near = 1; sc.far = 24;
      scene.add(sun);
      for (let i = 0; i < 3; i++) { const pl = new THREE.PointLight(0xffc878, 0, 5, 2); scene.add(pl); pls.push(pl); }
      let sx = 0, sy = 0, down = false, pinch = null;
      const pts = {};
      cv.addEventListener("pointerdown", function (e) { cv.setPointerCapture(e.pointerId); pts[e.pointerId] = [e.clientX, e.clientY]; sx = e.clientX; sy = e.clientY; down = true; });
      cv.addEventListener("pointermove", function (e) {
        if (!pts[e.pointerId]) return;
        const ids = Object.keys(pts);
        if (ids.length === 2) {
          const o = pts[ids[0] === String(e.pointerId) ? ids[1] : ids[0]], d0 = Math.hypot(pts[e.pointerId][0] - o[0], pts[e.pointerId][1] - o[1]), d1 = Math.hypot(e.clientX - o[0], e.clientY - o[1]);
          if (d0 > 0) { dist = Math.max(6.5, Math.min(18, dist * d0 / d1)); goal = null; placeCamera(); dirty = true; kick(); }
          pts[e.pointerId] = [e.clientX, e.clientY];
          return;
        }
        az = Math.max(0.12, Math.min(1.3, az - (e.clientX - sx) * 0.006));
        el = Math.max(0.3, Math.min(1.0, el + (e.clientY - sy) * 0.004));
        sx = e.clientX; sy = e.clientY; pts[e.pointerId] = [sx, sy];
        placeCamera(); dirty = true; kick();
      });
      const up = function (e) { delete pts[e.pointerId]; down = false; };
      cv.addEventListener("pointerup", up); cv.addEventListener("pointercancel", up);
      cv.addEventListener("wheel", function (e) { e.preventDefault(); dist = Math.max(6.5, Math.min(18, dist * (1 + e.deltaY * 0.001))); goal = null; placeCamera(); dirty = true; kick(); }, { passive: false });
      if (window.ResizeObserver) new ResizeObserver(resize).observe(cv); else window.addEventListener("resize", resize);
      resize();
      return true;
    },
    ready: function () { return ok; },
    /** Builds a room. owned = { slotId: variantId }. */
    show: function (r, owned) {
      if (!ok) return;
      if (roomGroup) rig.remove(roomGroup);
      Object.keys(slotG).forEach(function (k) { rig.remove(slotG[k]); }); Object.keys(markers).forEach(function (k) { rig.remove(markers[k]); });
      slotG = {}; markers = {}; room = r; tweens = [];
      roomGroup = buildRoom(r); rig.add(roomGroup);
      r.slots.forEach(function (s) { setSlot(s.id, owned[s.id] || null, {}); });
      goal = null; dist = fit(); look.set(home.x, home.y, home.z); placeCamera();
      dirty = true; kick();
    },
    setSlot: setSlot,
    /** Moves the camera close to a place (or back to the whole room when slotId is null). */
    focus: function (slotId) {
      if (!ok) return;
      const s = slotId && room && room.slots.filter(function (x) { return x.id === slotId; })[0];
      if (s) goal = { x: s.pos[0] * 0.8, y: (s.y || 0) + 0.9, z: s.pos[1] * 0.8, dist: Math.max(7.2, fit() * 0.66) };
      else { const d = fit(); goal = { x: home.x, y: home.y, z: home.z, dist: d }; }
      kick();
    },
    /** The place under a screen point, or null. Furniture and the gold markers of empty places both count. */
    pick: function (x, y) {
      if (!ok || !room) return null;
      const rc = canvas.getBoundingClientRect();
      if (!rc.width || !rc.height) return null;
      const ray = new THREE.Raycaster();
      camera.updateMatrixWorld();
      rig.updateMatrixWorld(true);
      ray.setFromCamera(new THREE.Vector2(((x - rc.left) / rc.width) * 2 - 1, -((y - rc.top) / rc.height) * 2 + 1), camera);
      const objs = Object.keys(slotG).map(function (k) { return slotG[k]; }).concat(Object.keys(markers).map(function (k) { return markers[k]; }));
      const hits = ray.intersectObjects(objs, true);
      for (let i = 0; i < hits.length; i++) {
        let o = hits[i].object;
        while (o && !(o.userData && o.userData.slot)) o = o.parent;
        if (o) return o.userData.slot;
      }
      return null;
    },
    resize: resize,
    /** Draws now (for tests and screenshots). */
    draw: function () { if (ok) { dirty = true; frame(performance.now() + 100); } },
    get az() { return az; }, set az(v) { az = v; placeCamera(); dirty = true; kick(); }
  };
})();
