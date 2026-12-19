/*
 * VIEW (web only): the palace in real 3D (THREE r149 classic build in vendor/): a garden with four rooms on a terrace.
 * Everything standing in it comes from plain data (AL.Furn, AL.Garden, AL.Data.WORLD, AL.Data.ROOMS); this file only turns it into meshes,
 * lights and a camera. Parts are merged into one mesh per kind of material (vertex colours), so a room costs a handful of draw calls.
 *  - A room is open (tall walls, wall pieces, gold markers) or closed (low walls). In the overview all rooms are closed.
 *  - A locked room is drawn in grey and has no markers.
 * Kotlin/libGDX: the same data built into meshes by core/Palace3D.kt.
 */
var AL = window.AL = window.AL || {};

AL.Palace3D = (function () {
  const D2R = Math.PI / 180, KIND = { matte: "matte", gloss: "gloss", metal: "metal", glow: "glow", water: "water", glass: "glow" };
  let canvas, renderer, scene, camera, hemi, sun, haze, pls = [], lawn, terrace, gardenG;
  let ok = false, running = false, dirty = true, last = 0, aspect = 1, ready3d = false;
  let az = 0.72, el = 0.78, dist = 50, look = null, goal = null, sel = -1, tweens = [], frameCb = null;
  let rooms = [], world = null;
  const geoCache = {}, colCache = {}, matCache = {}, texCache = {};
  const OVER_EL = 0.78, ROOM_EL = 0.6;

  // ---------------------------------------------------------------- colours, materials, geometry
  /** The grey of a locked room: a light plaster tone that keeps the light and dark of the original colour. */
  function grayHex(hex) {
    const n = parseInt(hex.slice(1), 16), l = 0.3 * (n >> 16) + 0.59 * ((n >> 8) & 255) + 0.11 * (n & 255), g = Math.round(38 + 0.66 * l), h = (g < 16 ? "0" : "") + g.toString(16);
    return "#" + h + h + h;
  }
  function col(hex, gray) {
    const k = hex + (gray ? "g" : "");
    return colCache[k] || (colCache[k] = new THREE.Color(gray ? grayHex(hex) : hex));
  }
  function material(kind) {
    if (matCache[kind]) return matCache[kind];
    let m;
    if (kind === "gloss") m = new THREE.MeshPhongMaterial({ vertexColors: true, shininess: 70, specular: 0x444444 });
    else if (kind === "metal") m = new THREE.MeshPhongMaterial({ vertexColors: true, shininess: 90, specular: 0xb8a068 });
    else if (kind === "glow") m = new THREE.MeshBasicMaterial({ vertexColors: true });
    else if (kind === "water") m = new THREE.MeshPhongMaterial({ vertexColors: true, shininess: 120, specular: 0xffffff, transparent: true, opacity: 0.84 });
    else m = new THREE.MeshLambertMaterial({ vertexColors: true });
    return (matCache[kind] = m);
  }
  function geoFor(p) {
    const k = JSON.stringify([p.sh, p.s, p.r, p.h, p.seg, p.cut]);
    if (geoCache[k]) return geoCache[k];
    let g;
    if (p.sh === "box") g = new THREE.BoxGeometry(p.s[0], p.s[1], p.s[2]);
    else if (p.sh === "cyl") g = new THREE.CylinderGeometry(p.r[0], p.r[1], p.h, p.seg || 20);
    else { const sg = p.seg || 20; g = new THREE.SphereGeometry(p.r, sg, Math.max(4, Math.round(sg * 0.7)), 0, Math.PI * 2, 0, p.cut ? Math.PI / 2 : Math.PI); }
    return (geoCache[k] = g);
  }

  const M4 = new THREE.Matrix4(), QQ = new THREE.Quaternion(), EU = new THREE.Euler(), V3 = new THREE.Vector3(), S3 = new THREE.Vector3(1, 1, 1), NM = new THREE.Matrix3(), TMP = new THREE.Vector3();
  function addPart(buckets, p, gray) {
    const kind = KIND[p.m || "matte"] || "matte", b = buckets[kind] || (buckets[kind] = { pos: [], nor: [], col: [], idx: [], n: 0 });
    const g = geoFor(p), ro = p.ro || [0, 0, 0];
    EU.set(ro[0] * D2R, ro[1] * D2R, ro[2] * D2R, "XYZ"); QQ.setFromEuler(EU); V3.set(p.p[0], p.p[1], p.p[2]);
    M4.compose(V3, QQ, S3); NM.getNormalMatrix(M4);
    const pa = g.attributes.position, na = g.attributes.normal, c = col(p.c, gray), k = kind === "glow" && !gray ? 1.2 : 1;
    for (let i = 0; i < pa.count; i++) {
      TMP.fromBufferAttribute(pa, i).applyMatrix4(M4); b.pos.push(TMP.x, TMP.y, TMP.z);
      TMP.fromBufferAttribute(na, i).applyMatrix3(NM).normalize(); b.nor.push(TMP.x, TMP.y, TMP.z);
      b.col.push(Math.min(1, c.r * k), Math.min(1, c.g * k), Math.min(1, c.b * k));
    }
    const ia = g.index.array;
    for (let i = 0; i < ia.length; i++) b.idx.push(ia[i] + b.n);
    b.n += pa.count;
  }
  /** Parts -> a Group with one mesh per kind of material. */
  function merge(parts, gray, shadow) {
    const buckets = {}, grp = new THREE.Group();
    parts.forEach(function (p) { addPart(buckets, p, gray); });
    Object.keys(buckets).forEach(function (kind) {
      const b = buckets[kind], g = new THREE.BufferGeometry();
      g.setAttribute("position", new THREE.Float32BufferAttribute(b.pos, 3));
      g.setAttribute("normal", new THREE.Float32BufferAttribute(b.nor, 3));
      g.setAttribute("color", new THREE.Float32BufferAttribute(b.col, 3));
      g.setIndex(b.n > 65535 ? new THREE.Uint32BufferAttribute(b.idx, 1) : new THREE.Uint16BufferAttribute(b.idx, 1));
      const m = new THREE.Mesh(g, material(kind));
      m.castShadow = shadow !== false && kind !== "glow" && kind !== "water"; m.receiveShadow = kind !== "glow";
      grp.add(m);
    });
    return grp;
  }
  function drop(o) {
    if (!o) return;
    if (o.parent) o.parent.remove(o);
    o.traverse(function (x) { if (x.isMesh && x.geometry && !x.userData.keepGeo) x.geometry.dispose(); });
  }
  function clearGroup(g) { while (g.children.length) drop(g.children[0]); }

  // ---------------------------------------------------------------- textures
  function floorTex(f, gray, rep) {
    const k = JSON.stringify([f, !!gray, rep]);
    if (texCache[k]) return texCache[k];
    const C = function (h) { return gray ? grayHex(h) : h; };
    const c = document.createElement("canvas"); c.width = c.height = 512;
    const g = c.getContext("2d"), n = 4, s = 512 / n;
    for (let i = 0; i < n; i++) for (let j = 0; j < n; j++) {
      const x = i * s, y = j * s, cx = x + s / 2, cy = y + s / 2;
      g.fillStyle = C((i + j) % 2 ? f.b : f.a); g.fillRect(x, y, s, s);
      g.strokeStyle = "rgba(60,36,16,.35)"; g.lineWidth = 3; g.strokeRect(x + 1.5, y + 1.5, s - 3, s - 3);
      g.fillStyle = C(f.c);
      if (f.pat === "star") {
        [0, 45].forEach(function (a) { g.save(); g.translate(cx, cy); g.rotate(a * D2R); g.fillRect(-s * 0.26, -s * 0.26, s * 0.52, s * 0.52); g.restore(); });
        g.fillStyle = C((i + j) % 2 ? f.a : f.b); g.beginPath(); g.arc(cx, cy, s * 0.14, 0, 7); g.fill();
      } else if (f.pat === "check") {
        g.save(); g.translate(cx, cy); g.rotate(45 * D2R); g.fillRect(-s * 0.2, -s * 0.2, s * 0.4, s * 0.4); g.restore();
      }
    }
    const t = new THREE.CanvasTexture(c);
    t.wrapS = t.wrapT = THREE.RepeatWrapping; t.repeat.set(rep || 2, rep || 2); t.encoding = THREE.sRGBEncoding; t.anisotropy = 4;
    return (texCache[k] = t);
  }
  function lawnTex(l) {
    if (texCache.lawn) return texCache.lawn;
    const c = document.createElement("canvas"); c.width = c.height = 256;
    const g = c.getContext("2d");
    g.fillStyle = l.a; g.fillRect(0, 0, 128, 256); g.fillStyle = l.b; g.fillRect(128, 0, 128, 256);
    let s = 7; const rnd = function () { s = (s * 16807) % 2147483647; return s / 2147483647; };
    for (let i = 0; i < 900; i++) { g.fillStyle = rnd() < 0.5 ? "rgba(255,255,220,.05)" : "rgba(0,40,0,.06)"; g.fillRect(rnd() * 256, rnd() * 256, 2 + rnd() * 3, 2 + rnd() * 3); }
    const t = new THREE.CanvasTexture(c);
    t.wrapS = t.wrapT = THREE.RepeatWrapping; t.repeat.set(l.r / l.stripe, l.r / l.stripe / 2); t.encoding = THREE.sRGBEncoding; t.anisotropy = 4;
    return (texCache.lawn = t);
  }

  // ---------------------------------------------------------------- rooms
  const slotOf = function (R, id) { return R.data.slots.filter(function (s) { return s.id === id; })[0]; };
  const wallsSlot = function (R) { return R.data.slots.filter(function (s) { return s.type === "walls"; })[0]; };
  const lookOf = function (slot, variantId) { return (variantId && slot.variants.filter(function (v) { return v.id === variantId; })[0]) || (variantId ? null : slot.base) || null; };

  function buildWalls(R) {
    if (R.wall) Object.keys(R.wall).forEach(function (k) { drop(R.wall[k]); });
    R.wall = {};
    const slot = wallsSlot(R), look = lookOf(slot, R.owned[slot.id] || null);
    if (!look) return;
    const spec = AL.Furn.build(slot, look), by = { fixed: [], tall: [], low: [] };
    spec.parts.forEach(function (p) { by[p.t || "fixed"].push(p); });
    Object.keys(by).forEach(function (k) {
      if (!by[k].length) return;
      const g = merge(by[k], R.locked); g.userData.slot = slot.id; g.userData.room = R.i; R.wall[k] = g; R.root.add(g);
    });
  }
  function buildSlot(R, slot, variantId, opts) {
    const old = R.slots[slot.id];
    if (old) { drop(old.g); delete R.slots[slot.id]; }
    if (R.markers[slot.id]) { drop(R.markers[slot.id]); delete R.markers[slot.id]; }
    const look = lookOf(slot, variantId);
    if (look) {
      const spec = AL.Furn.build(slot, look), g = merge(spec.parts, R.locked);
      g.position.set(slot.pos[0], slot.y || 0, slot.pos[1]); g.rotation.y = (slot.rot || 0) * D2R;
      g.userData.slot = slot.id; g.userData.room = R.i; g.userData.lights = spec.lights;
      R.slots[slot.id] = { g: g, slot: slot }; R.root.add(g);
      if (opts && opts.pop) {
        g.scale.setScalar(0.01);
        tweens.push({ t0: performance.now(), ms: 520, f: function (t) { const c = 1.70158, u = t - 1; g.scale.setScalar(Math.max(0.01, 1 + (c + 1) * u * u * u + c * u * u)); } });
        const w = new THREE.Vector3(); R.root.updateMatrixWorld(true); g.getWorldPosition(w); spark(w);
      }
    }
    if (!variantId && !(opts && opts.noMarker) && !R.locked) { const m = markerFor(slot); m.userData.slot = slot.id; m.userData.room = R.i; R.markers[slot.id] = m; R.root.add(m); }
  }
  function markerFor(slot) {
    const g = new THREE.Group(), gem = new THREE.Mesh(new THREE.OctahedronGeometry(0.2), material("glow").clone());
    gem.material.vertexColors = false; gem.material.color = new THREE.Color("#ffd666"); gem.userData.keepGeo = false;
    let y = 0.95, x = slot.pos[0], z = slot.pos[1];
    if (slot.mk) { x = slot.mk[0]; y = slot.mk[1]; z = slot.mk[2]; }
    else if (slot.tall) { y = (slot.y || 0) + 0.7; z += 0.55; }
    else {
      const d = new THREE.Mesh(new THREE.CylinderGeometry(0.32, 0.32, 0.03, 28), gem.material);
      d.position.set(slot.pos[0], 0.02, slot.pos[1]); g.add(d);
    }
    gem.position.set(x, y, z); g.add(gem); g.userData.gem = gem; g.userData.y0 = y;
    return g;
  }
  function spark(pos) {
    const n = 36, arr = new Float32Array(n * 3), vel = [];
    for (let i = 0; i < n; i++) { arr[i * 3] = pos.x; arr[i * 3 + 1] = pos.y + 0.4; arr[i * 3 + 2] = pos.z; vel.push([(Math.random() - 0.5) * 2.2, 1 + Math.random() * 2.2, (Math.random() - 0.5) * 2.2]); }
    const g = new THREE.BufferGeometry(); g.setAttribute("position", new THREE.BufferAttribute(arr, 3));
    const m = new THREE.PointsMaterial({ color: 0xffd666, size: 0.16, transparent: true, opacity: 1, depthWrite: false });
    const pts = new THREE.Points(g, m); scene.add(pts);
    tweens.push({ t0: performance.now(), ms: 1100, f: function (t) {
      for (let i = 0; i < n; i++) { arr[i * 3] += vel[i][0] * 0.016; arr[i * 3 + 1] += (vel[i][1] - t * 3) * 0.016; arr[i * 3 + 2] += vel[i][2] * 0.016; }
      g.attributes.position.needsUpdate = true; m.opacity = 1 - t;
      if (t >= 1) { scene.remove(pts); g.dispose(); m.dispose(); }
    } });
  }

  function buildRoom(R) {
    clearGroup(R.root);
    R.slots = {}; R.markers = {}; R.wall = null;
    const r = R.data, gray = R.locked;
    R.root.add(merge(AL.Furn.shell(r), gray));
    const top = new THREE.Mesh(new THREE.PlaneGeometry(6.4, 6.4), new THREE.MeshLambertMaterial({ map: floorTex(r.floor, gray, 2) }));
    top.rotation.x = -Math.PI / 2; top.receiveShadow = true; top.userData.keepGeo = false; R.root.add(top);
    buildWalls(R);
    r.slots.forEach(function (s) {
      if (s.type === "walls") { if (!R.owned[s.id] && !R.locked) { const m = markerFor(s); m.userData.slot = s.id; m.userData.room = R.i; R.markers[s.id] = m; R.root.add(m); } return; }
      buildSlot(R, s, R.owned[s.id] || null, {});
    });
    refresh(R);
  }
  /** Which pieces are visible: an open room has tall walls, wall pieces and markers; a closed one has low walls. */
  function refresh(R) {
    const open = sel === R.i;
    if (R.wall && R.wall.tall) R.wall.tall.visible = open;
    if (R.wall && R.wall.low) R.wall.low.visible = !open;
    Object.keys(R.slots).forEach(function (id) { R.slots[id].g.visible = open || !R.slots[id].slot.tall; });
    Object.keys(R.markers).forEach(function (id) { R.markers[id].visible = open && !R.locked; });
  }

  function assignLights() {
    const list = [], R = rooms[sel];
    if (R) {
      R.root.updateMatrixWorld(true);
      Object.keys(R.slots).forEach(function (id) {
        const g = R.slots[id].g;
        (g.userData.lights || []).forEach(function (l) { const v = new THREE.Vector3(l.p[0], l.p[1], l.p[2]); g.localToWorld(v); list.push({ v: v, l: l }); });
      });
    }
    pls.forEach(function (pl, i) {
      const o = list[i];
      if (!o) { pl.intensity = 0; return; }
      pl.position.copy(o.v); pl.color.set(o.l.c); pl.intensity = o.l.i; pl.distance = o.l.d;
    });
  }

  // ---------------------------------------------------------------- camera
  /** The hull (corner points) the camera must keep in view: the terrace for the overview, one cut-away room otherwise. */
  function hullOf(i) {
    if (i < 0) { const h = world.terrace.half + 0.3; return { c: [0, 0.6, 0], p: [[-h, -0.8, -h], [h, -0.8, -h], [-h, -0.8, h], [h, -0.8, h], [-h, 3.0, -h], [h, 3.0, -h], [-h, 3.0, h], [h, 3.0, h]] }; }
    const o = rooms[i].o;
    return { c: [o[0], 1.15, o[1]], p: [[-3.5, -0.8, -3.5], [3.5, -0.8, -3.5], [-3.5, -0.8, 3.5], [3.5, -0.8, 3.5], [-3.5, 3.4, -3.5], [3.5, 3.4, -3.5], [-3.5, 3.4, 3.5]].map(function (q) { return [q[0] + o[0], q[1], q[2] + o[1]]; }) };
  }
  /** The camera distance and look target that put a hull wholly inside the canvas, whatever its shape (phone, tablet, desktop). */
  function fit(i, elv) {
    const hull = hullOf(i), tv = Math.tan(16 * D2R), th = tv * aspect, X = 0.94, YT = 0.78, YB = -0.93;
    const ca = Math.cos(elv), dir = [ca * Math.sin(az), Math.sin(elv), ca * Math.cos(az)], f = [-dir[0], -dir[1], -dir[2]];
    let rx = -f[2], rz = f[0]; const rl = Math.hypot(rx, rz); rx /= rl; rz /= rl;
    const r = [rx, 0, rz], u = [r[1] * f[2] - r[2] * f[1], r[2] * f[0] - r[0] * f[2], r[0] * f[1] - r[1] * f[0]];
    const L0 = hull.c, dot = function (a, b) { return a[0] * b[0] + a[1] * b[1] + a[2] * b[2]; };
    const pts = hull.p.map(function (p) { const q = [p[0] - L0[0], p[1] - L0[1], p[2] - L0[2]]; return [dot(q, r), dot(q, u), dot(q, f)]; });
    function box(d, ox, oy) {
      let x0 = 9, x1 = -9, y0 = 9, y1 = -9;
      pts.forEach(function (p) { const w = p[2] + d, x = (p[0] - ox) / (w * th), y = (p[1] - oy) / (w * tv); x0 = Math.min(x0, x); x1 = Math.max(x1, x); y0 = Math.min(y0, y); y1 = Math.max(y1, y); });
      return [x0, x1, y0, y1];
    }
    let d = 12, ox = 0, oy = 0;
    for (let it = 0; it < 5; it++) {
      let lo = 5, hi = 120;
      for (let k = 0; k < 30; k++) { d = (lo + hi) / 2; const b = box(d, ox, oy); if (b[0] >= -X && b[1] <= X && b[2] >= YB && b[3] <= YT) hi = d; else lo = d; }
      d = hi;
      const b = box(d, ox, oy);
      ox -= (0 - (b[0] + b[1]) / 2) * d * th;
      oy -= ((YT + YB) / 2 - (b[2] + b[3]) / 2) * d * tv;
    }
    if (i < 0) d *= 1.04;                                     // a border of garden around the palace
    return { x: L0[0] + r[0] * ox + u[0] * oy, y: L0[1] + r[1] * ox + u[1] * oy, z: L0[2] + r[2] * ox + u[2] * oy, dist: d, el: elv };
  }
  function viewGoal(i) { return fit(i, i < 0 ? OVER_EL : ROOM_EL); }
  function placeCamera() {
    camera.position.set(look.x + dist * Math.cos(el) * Math.sin(az), look.y + dist * Math.sin(el), look.z + dist * Math.cos(el) * Math.cos(az));
    camera.lookAt(look);
    camera.near = Math.max(0.4, 0.4 * (dist - 8)); camera.far = dist + 90; camera.updateProjectionMatrix();
    if (scene.fog) { scene.fog.near = dist + 4; scene.fog.far = dist + 44; }
  }
  function jump(g) { look.set(g.x, g.y, g.z); dist = g.dist; el = g.el; goal = null; placeCamera(); dirty = true; kick(); }
  function resize() {
    if (!ok) return;
    const w = canvas.clientWidth || 300, h = canvas.clientHeight || 300;
    renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, 2));
    renderer.setSize(w, h, false);
    aspect = w / h; camera.aspect = aspect;
    if (ready3d) jump(viewGoal(sel)); else { camera.updateProjectionMatrix(); }
    dirty = true; kick();
  }

  function frame(now) {
    running = false;
    if (!ok) return;
    const anyMarker = sel >= 0 && rooms[sel] && Object.keys(rooms[sel].markers).length;
    if (!tweens.length && !anyMarker && !goal && !dirty) return;
    if (now - last < 30) { kick(); return; }
    last = now;
    for (let i = tweens.length - 1; i >= 0; i--) {
      const tw = tweens[i], t = Math.min(1, (now - tw.t0) / tw.ms);
      tw.f(t);
      if (t >= 1) tweens.splice(i, 1);
    }
    if (anyMarker) Object.keys(rooms[sel].markers).forEach(function (id) { const m = rooms[sel].markers[id], g = m.userData.gem; g.position.y = m.userData.y0 + Math.sin(now / 420 + id.length) * 0.1; g.rotation.y = now / 700; });
    if (goal) {
      const e = 0.14;
      look.x += (goal.x - look.x) * e; look.y += (goal.y - look.y) * e; look.z += (goal.z - look.z) * e; dist += (goal.dist - dist) * e; el += (goal.el - el) * e;
      if (Math.abs(goal.dist - dist) < 0.02 && Math.abs(goal.x - look.x) < 0.01 && Math.abs(goal.z - look.z) < 0.01 && Math.abs(goal.el - el) < 0.002) { look.set(goal.x, goal.y, goal.z); dist = goal.dist; el = goal.el; goal = null; }
      placeCamera();
    }
    renderer.render(scene, camera);
    dirty = false;
    if (frameCb) frameCb();
    kick();
  }
  function kick() { if (!running && ok) { running = true; requestAnimationFrame(frame); } }

  // ---------------------------------------------------------------- the world
  function buildWorld(rdata) {
    const L = world.lawn, T = world.terrace;
    lawn = new THREE.Mesh(new THREE.PlaneGeometry(L.r * 2, L.r * 2), new THREE.MeshLambertMaterial({ map: lawnTex(L) }));
    lawn.rotation.x = -Math.PI / 2; lawn.position.y = L.y; lawn.receiveShadow = true; scene.add(lawn);
    const slab = merge([{ sh: "box", s: [T.half * 2, T.h - 0.004, T.half * 2], p: [0, L.y + (T.h - 0.004) / 2, 0], c: T.c, m: "matte" }], false);
    scene.add(slab);
    terrace = new THREE.Mesh(new THREE.PlaneGeometry(T.half * 2, T.half * 2), new THREE.MeshLambertMaterial({ map: floorTex({ a: T.a, b: T.b, c: T.c, pat: "check" }, false, T.half * 2 / 3.2) }));
    terrace.rotation.x = -Math.PI / 2; terrace.position.y = T.y; terrace.receiveShadow = true; scene.add(terrace);
    gardenG = merge(AL.Garden.build().parts, false); scene.add(gardenG);
    rooms = rdata.map(function (d, i) {
      const R = { i: i, data: d, o: d.origin, root: new THREE.Group(), slots: {}, markers: {}, wall: null, owned: {}, locked: false };
      R.root.position.set(d.origin[0], 0, d.origin[1]); R.root.userData.room = i; scene.add(R.root);
      return R;
    });
  }

  // ---------------------------------------------------------------- public
  return {
    /** @returns {boolean} false when WebGL is not available (the caller shows its flat fallback) */
    init: function (cv) {
      canvas = cv;
      try {
        if (typeof THREE === "undefined") return false;
        if (THREE.ColorManagement && "legacyMode" in THREE.ColorManagement) THREE.ColorManagement.legacyMode = false;
        renderer = new THREE.WebGLRenderer({ canvas: cv, antialias: true, alpha: false });
      } catch (e) { return false; }
      ok = true;
      world = AL.Data.WORLD;
      renderer.outputEncoding = THREE.sRGBEncoding;
      renderer.shadowMap.enabled = true; renderer.shadowMap.type = THREE.PCFSoftShadowMap;
      scene = new THREE.Scene();
      haze = new THREE.Color(world.sky.horizon); scene.background = haze; scene.fog = new THREE.Fog(haze, 60, 100);
      camera = new THREE.PerspectiveCamera(32, 1, 1, 200); look = new THREE.Vector3(0, 1, 0);
      hemi = new THREE.HemisphereLight(new THREE.Color(world.light.sky), new THREE.Color(world.light.ground), 0.9); scene.add(hemi);
      sun = new THREE.DirectionalLight(new THREE.Color(world.light.sun), 1.0); sun.position.set(11, 19, 13);
      sun.castShadow = true; sun.shadow.mapSize.set(2048, 2048); sun.shadow.bias = -0.0005;
      const sc = sun.shadow.camera; sc.left = -15; sc.right = 15; sc.top = 15; sc.bottom = -15; sc.near = 4; sc.far = 52;
      scene.add(sun);
      for (let i = 0; i < 3; i++) { const pl = new THREE.PointLight(0xffc878, 0, 5, 2); scene.add(pl); pls.push(pl); }
      let sx = 0, sy = 0;
      const pts = {};
      const zoom = function (f) { dist = Math.max(sel < 0 ? 26 : 6.5, Math.min(sel < 0 ? 80 : 18, dist * f)); goal = null; placeCamera(); dirty = true; kick(); };
      cv.addEventListener("pointerdown", function (e) { cv.setPointerCapture(e.pointerId); pts[e.pointerId] = [e.clientX, e.clientY]; sx = e.clientX; sy = e.clientY; });
      cv.addEventListener("pointermove", function (e) {
        if (!pts[e.pointerId]) return;
        const ids = Object.keys(pts);
        if (ids.length === 2) {
          const o = pts[ids[0] === String(e.pointerId) ? ids[1] : ids[0]], d0 = Math.hypot(pts[e.pointerId][0] - o[0], pts[e.pointerId][1] - o[1]), d1 = Math.hypot(e.clientX - o[0], e.clientY - o[1]);
          if (d0 > 0 && d1 > 0) zoom(d0 / d1);
          pts[e.pointerId] = [e.clientX, e.clientY];
          return;
        }
        az = Math.max(0.12, Math.min(1.3, az - (e.clientX - sx) * 0.006));
        el = Math.max(0.3, Math.min(1.25, el + (e.clientY - sy) * 0.004));
        goal = null; sx = e.clientX; sy = e.clientY; pts[e.pointerId] = [sx, sy];
        placeCamera(); dirty = true; kick();
      });
      const up = function (e) { delete pts[e.pointerId]; };
      cv.addEventListener("pointerup", up); cv.addEventListener("pointercancel", up);
      cv.addEventListener("wheel", function (e) { e.preventDefault(); zoom(1 + e.deltaY * 0.001); }, { passive: false });
      if (window.ResizeObserver) new ResizeObserver(resize).observe(cv); else window.addEventListener("resize", resize);
      resize();
      return true;
    },
    ready: function () { return ok; },
    /** Builds the garden and the four (empty, closed) rooms. Called once, with AL.Data.ROOMS. */
    setup: function (rdata) {
      if (!ok || ready3d) return;
      buildWorld(rdata);
      rooms.forEach(buildRoom);
      ready3d = true;
      jump(viewGoal(-1));
    },
    /** A room's state: owned = { slotId: variantId }, locked = still closed (grey). */
    setRoom: function (i, owned, locked) {
      if (!ok || !ready3d) return;
      const R = rooms[i];
      R.owned = owned || {}; R.locked = !!locked;
      buildRoom(R); assignLights(); dirty = true; kick();
    },
    /** Shows one place of one room with a look (variantId) or empty (null); opts: pop, noMarker. */
    setSlot: function (i, slotId, variantId, opts) {
      if (!ok || !ready3d) return;
      const R = rooms[i], slot = slotOf(R, slotId);
      if (!slot) return;
      if (slot.type === "walls") {
        const keep = R.owned[slotId]; R.owned[slotId] = variantId || undefined;
        buildWalls(R); R.owned[slotId] = keep;
        if (R.markers[slotId]) { drop(R.markers[slotId]); delete R.markers[slotId]; }
        if (!variantId && !(opts && opts.noMarker) && !R.locked) { const m = markerFor(slot); m.userData.slot = slotId; m.userData.room = i; R.markers[slotId] = m; R.root.add(m); }
        refresh(R);
        if (opts && opts.pop) { R.root.updateMatrixWorld(true); const w = new THREE.Vector3(slot.mk ? slot.mk[0] : 0, 1.5, slot.mk ? slot.mk[2] : -2.5); R.root.localToWorld(w); spark(w); }
      } else { buildSlot(R, slot, variantId || null, opts); refresh(R); }
      assignLights(); dirty = true; kick();
    },
    /** Opens a room (tall walls, markers) or, with -1, goes back to the overview of the whole palace. */
    select: function (i) {
      if (!ok || !ready3d) return;
      const was = sel;
      sel = i;
      if (was >= 0) refresh(rooms[was]);
      if (i >= 0) refresh(rooms[i]);
      assignLights(); dirty = true; kick();
    },
    /** Moves the camera: to the whole palace (room -1), to a room, or close to one of its places. */
    focus: function (i, slotId, instant) {
      if (!ok || !ready3d) return;
      let g;
      const R = i >= 0 && rooms[i], s = R && slotId && slotOf(R, slotId);
      if (s) {
        const f = viewGoal(i), o = R.o, ax = s.mk && s.type === "walls" ? 0 : s.pos[0], az0 = s.mk && s.type === "walls" ? 0 : s.pos[1];
        g = { x: o[0] + ax * 0.8, y: (s.y || 0) + 0.9, z: o[1] + az0 * 0.8, dist: Math.max(7.2, f.dist * 0.66), el: ROOM_EL };
      } else g = viewGoal(i);
      if (instant) jump(g); else { goal = g; kick(); }
    },
    /** What is under a screen point: { room, slot } (slot may be null), or null for the garden and the sky. Only what is visible counts. */
    pick: function (x, y) {
      if (!ok || !ready3d) return null;
      const rc = canvas.getBoundingClientRect();
      if (!rc.width || !rc.height) return null;
      const ray = new THREE.Raycaster(), meshes = [];
      camera.updateMatrixWorld(); scene.updateMatrixWorld(true);
      rooms.forEach(function (R) {
        R.root.traverse(function (o) {
          if (!o.isMesh) return;
          for (let p = o; p; p = p.parent) if (!p.visible) return;
          meshes.push(o);
        });
      });
      ray.setFromCamera(new THREE.Vector2(((x - rc.left) / rc.width) * 2 - 1, -((y - rc.top) / rc.height) * 2 + 1), camera);
      const hits = ray.intersectObjects(meshes, false);
      if (!hits.length) return null;
      let o = hits[0].object, slot = null, room = null;
      for (; o; o = o.parent) { if (slot === null && o.userData && o.userData.slot) slot = o.userData.slot; if (o.userData && o.userData.room !== undefined) { room = o.userData.room; break; } }
      return room === null ? null : { room: room, slot: slot };
    },
    /** Where the label of a room belongs on the canvas (CSS pixels from its top left), or null when it is off screen. */
    labelPos: function (i) {
      if (!ok || !ready3d) return null;
      const o = rooms[i].o, v = new THREE.Vector3(o[0], 2.2, o[1]);
      camera.updateMatrixWorld(); v.project(camera);
      if (v.z > 1 || v.z < -1) return null;
      return { x: (v.x * 0.5 + 0.5) * canvas.clientWidth, y: (-v.y * 0.5 + 0.5) * canvas.clientHeight };
    },
    onFrame: function (f) { frameCb = f; },
    selected: function () { return sel; },
    resize: resize,
    /** Draws now (for tests and screenshots). */
    draw: function () { if (ok) { dirty = true; frame(performance.now() + 100); } },
    /** Sets the camera directly (tests and screenshots). */
    cam: function (a, e, d) { if (a !== undefined) az = a; if (e !== undefined) el = e; if (d !== undefined) dist = d; goal = null; placeCamera(); dirty = true; kick(); },
    get az() { return az; }, set az(v) { az = v; placeCamera(); dirty = true; kick(); }
  };
})();
