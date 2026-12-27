// Pixel renderer: sprite shading, skies, landscapes, towns, people and the RV. Everything is original and drawn in code.
const INK = '#2b2233', C = 8, COLS = 20, ROWS = 8;
let ctx;
const R = (c, x, y, w = 1, h = 1) => { ctx.fillStyle = c; ctx.fillRect(Math.round(x), Math.round(y), w, h); };
const box = (c, x, y, w, h, hi) => { R(INK, x, y, w, h); R(c, x + 1, y + 1, w - 2, h - 2); if (hi) R(hi, x + 1, y + 1, w - 2, 1); };
const rbox = (c, x, y, w, h, r = 1) => { for (let i = 0; i < r; i++) { const k = r - i; R(INK, x + k, y + i, w - k * 2, 1); R(INK, x + k, y + h - 1 - i, w - k * 2, 1); } R(INK, x, y + r, w, h - r * 2); for (let i = 1; i <= r; i++) { const k = r - i + 1; R(c, x + k, y + i, w - k * 2, 1); R(c, x + k, y + h - 1 - i, w - k * 2, 1); } R(c, x + 1, y + r, w - 2, h - r * 2); };
const hash = n => { const s = Math.sin(n * 127.1 + 11.7) * 43758.5453; return s - Math.floor(s); };
const disc = (c, cx, cy, r) => { for (let y = -r; y <= r; y++) { const w = Math.floor(Math.sqrt(r * r + r * .8 - y * y)); R(c, cx - w, cy + y, w * 2 + 1, 1); } };
const rgb = h => [1, 3, 5].map(i => parseInt(h.slice(i, i + 2), 16));
const hex = a => '#' + a.map(v => Math.max(0, Math.min(255, Math.round(v))).toString(16).padStart(2, '0')).join('');
const mix = (a, b, f) => { a = rgb(a); b = rgb(b); return hex(a.map((v, i) => v + (b[i] - v) * f)); };
const canvas = (w, h) => { const c = document.createElement('canvas'); c.width = w; c.height = h; return c; };
const paintOn = (c, fn) => { const old = ctx; ctx = c.getContext('2d'); fn(); ctx = old; return c; };

/* ---------- sprite cache and shading ---------- */
// Light comes from the top left: lit edges warm up, far edges cool down, and outlines take the colour they surround.
function shade(c) {
  const g = c.getContext('2d'), w = c.width, h = c.height, im = g.getImageData(0, 0, w, h), s = new Uint8ClampedArray(im.data), d = im.data;
  const kind = (x, y) => { if (x < 0 || y < 0 || x >= w || y >= h) return 0; const i = (y * w + x) * 4; return s[i + 3] < 40 ? 0 : s[i] == 43 && s[i + 1] == 34 && s[i + 2] == 51 ? 1 : 2; };
  for (let y = 0; y < h; y++) for (let x = 0; x < w; x++) {
    const k = kind(x, y), i = (y * w + x) * 4; if (!k) continue;
    if (k == 1) { let n = 0, a = [0, 0, 0]; for (const [p, q] of [[1, 0], [-1, 0], [0, 1], [0, -1], [1, 1], [-1, -1]]) if (kind(x + p, y + q) == 2) { const j = ((y + q) * w + x + p) * 4; a = a.map((v, m) => v + s[j + m]); n++; } if (n) [38, 26, 52].forEach((b, m) => { d[i + m] = a[m] / n * .3 + b * .6; }); }
    else { const lit = kind(x, y - 1) < 2 || kind(x - 1, y) < 2, dim = kind(x, y + 1) < 2 || kind(x + 1, y) < 2; if (lit && !dim) { d[i] = s[i] * .8 + 54; d[i + 1] = s[i + 1] * .8 + 49; d[i + 2] = s[i + 2] * .82 + 36; } else if (dim && !lit) { d[i] = s[i] * .76 + 6; d[i + 1] = s[i + 1] * .72 + 4; d[i + 2] = s[i + 2] * .8 + 14; } }
  }
  g.putImageData(im, 0, 0); return c;
}
const cache = new Map();
function cached(key, w, h, fn, lit) { let c = cache.get(key); if (!c) { if (cache.size > 900) cache.clear(); c = paintOn(canvas(w, h), fn); if (lit) shade(c); cache.set(key, c); } return c; }
const sprite = (key, w, h, fn) => cached(key, w, h, fn, true);
const silhouette = (key, c) => cached('sh' + key, c.width, c.height, () => { ctx.drawImage(c, 0, 0); ctx.globalCompositeOperation = 'source-in'; R('#1c1230', 0, 0, c.width, c.height); });
const blit = (c, x, y, flip) => { x = Math.round(x); y = Math.round(y); if (flip) { ctx.save(); ctx.translate(x + c.width, y); ctx.scale(-1, 1); ctx.drawImage(c, 0, 0); ctx.restore(); } else ctx.drawImage(c, x, y); };
const tile = (c, off, y, W) => { off = Math.round(off) % c.width; for (let x = -off; x < W; x += c.width) ctx.drawImage(c, x, Math.round(y)); };
const MOVES = new Set(['hob', 'tv', 'lantern', 'kelp', 'gull', 'radio', 'fan', 'neon', 'jukebox', 'record', 'stove', 'clock', 'moonflower', 'snowglobe', 'tub', 'starlamp', 'globe']);
function decorSprite(id, t, sk) { const d = DECOR[id], f = MOVES.has(id) ? Math.floor(t / 3) * 3 % 240 : 30, key = `${id}|${f}|${id == 'porthole' || id == 'skylight' ? sk : ''}|${id == 'moonflower' && isNight()}`; return [sprite(key, d.w * C + 6, d.h * C + 6, () => DRAW[id](3, 3, f, sk)), key]; }
function drawDecor(id, x, y, t, sk) {
  const d = DECOR[id], [c, key] = decorSprite(id, t, sk), dy = d.layer == 'rug' ? 4 : 0;
  if (d.layer == 'floor') { R('rgba(28,18,48,.28)', x + 1, y + d.h * C, d.w * C, 2); R('rgba(28,18,48,.14)', x - 1, y + d.h * C + 1, d.w * C + 5, 1); }
  if (d.layer != 'rug') { ctx.globalAlpha = .2; blit(silhouette(key, c), x - 1, y - 2); ctx.globalAlpha = 1; }
  blit(c, x - 3, y - 3 + dy);
}

/* ---------- sky ---------- */
const hourNow = () => window.DEBUG_HOUR ?? (new Date().getHours() + new Date().getMinutes() / 60);
const isNight = () => hourNow() >= 20.5 || hourNow() < 5.5;
const phase = () => { const h = hourNow(); return isNight() ? 'night' : h < 8 ? 'dawn' : h < 17 ? 'day' : 'dusk'; };
const PHASE_NAME = { night: 'Night', dawn: 'Morning', day: 'Daytime', dusk: 'Evening' };
const SKY = {
  night: ['#12122e', '#171a3d', '#1f2450', '#2a3163', '#3b4379', '#54568c'], dawn: ['#6d8fc0', '#8fa6cc', '#b9b7d0', '#e3c0c2', '#f6cdaf', '#fce3b4'],
  day: ['#4b97cf', '#62abdb', '#7fc0e4', '#9fd2ea', '#c0e2ec', '#dff0ea'], dusk: ['#46407f', '#6e4a8e', '#a35590', '#d6697f', '#f08d68', '#fbbd6b'],
};
const CLOUD = { night: ['#454b80', '#353b6c', '#2a2f5b'], dawn: ['#fff1e2', '#f3cfca', '#cfb0c6'], day: ['#ffffff', '#e3eff6', '#b9d5e8'], dusk: ['#ffd9b0', '#f09d8c', '#b56592'] };
const BAYER = [0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5];
function dither(cols, w, h) { // smooth vertical gradient from a handful of colours
  const im = ctx.createImageData(w, h), p = cols.map(rgb), n = cols.length - 1;
  for (let y = 0; y < h; y++) { const v = y / Math.max(1, h - 1) * n, i = Math.min(n - 1, Math.floor(v)), f = Math.max(0, Math.min(1, (v - i - .5) * 1.7 + .5)); for (let x = 0; x < w; x++) { const c = p[f > (BAYER[(y & 3) * 4 + (x & 3)] + .5) / 16 ? i + 1 : i], k = (y * w + x) * 4; im.data[k] = c[0]; im.data[k + 1] = c[1]; im.data[k + 2] = c[2]; im.data[k + 3] = 255; } }
  return im;
}
const gradient = (key, cols, w, h) => cached(`${key}|${w}|${h}`, w, h, () => ctx.putImageData(dither(cols, w, h), 0, 0));
function cloud(k, ph) {
  return cached(`cloud${k}${ph}`, 64, 24, () => {
    const [a, b, c] = CLOUD[ph], P = [[[14, 16, 6], [24, 12, 8], [36, 10, 9], [47, 15, 7]], [[12, 17, 4], [20, 14, 6], [30, 15, 6]], [[10, 17, 5], [20, 14, 7], [32, 15, 6], [43, 13, 8], [53, 17, 5]]][k];
    P.forEach(q => disc(c, ...q)); P.forEach(q => disc(b, q[0] - 1, q[1] - 1, q[2] - 1)); P.forEach(q => disc(a, q[0] - 2, q[1] - 3, Math.max(1, q[2] - 3)));
    ctx.clearRect(0, 19, 64, 5); for (let x = 0; x < 64; x += 2) if (ctx.getImageData(x, 18, 1, 1).data[3]) R(c, x, 18);
  });
}
const sunPos = (W, hor) => { const f = Math.max(0, Math.min(1, (hourNow() - 5.5) / 15)); return isNight() ? [W - 34, 22] : [16 + f * (W - 32), hor - 6 - Math.sin(f * Math.PI) * (hor - 30)]; };
function sky(W, hor, t) {
  const ph = phase(); ctx.drawImage(gradient('sky' + ph, SKY[ph], W, hor), 0, 0); const [sx, sy] = sunPos(W, hor);
  if (isNight()) {
    for (let i = 0; i < 60; i++) { const x = hash(i) * W, y = hash(i + 50) * hor * .85, tw = (t + i * 13) % 170; R(tw < 10 ? '#5a62a0' : i % 6 ? '#8d95cc' : '#fffbe6', x, y); if (i % 15 == 0 && tw > 60) { R('#8d95cc', x - 1, y, 3, 1); R('#8d95cc', x, y - 1, 1, 3); R('#fff', x, y); } }
    ctx.globalAlpha = .1; disc('#c9d0ff', sx, sy, 17); disc('#c9d0ff', sx, sy, 13); ctx.globalAlpha = 1;
    blit(cached('moon', 21, 21, () => { disc('#f6efcf', 10, 10, 8); disc('#ddd3b4', 13, 12, 2); disc('#ddd3b4', 7, 7, 1); disc('#ddd3b4', 8, 14, 1); ctx.globalCompositeOperation = 'destination-out'; disc('#000', 15, 6, 7); }), sx - 10, sy - 10);
  } else { ctx.globalAlpha = .13; [21, 16, 12].forEach(r => disc('#fff2b0', sx, sy, r)); ctx.globalAlpha = 1; disc(ph == 'day' ? '#ffe98f' : '#ffd27a', sx, sy, 8); disc('#fff7cf', sx - 1, sy - 1, 6); }
  for (let i = 0; i < 5; i++) blit(cloud(i % 3, ph), ((i * 67 + t * .025 * (1 + i % 3)) % (W + 70)) - 66, 2 + hash(i + 7) * hor * .45);
  if (!isNight()) for (let i = 0; i < 3; i++) { const x = (t * .3 + i * 11 + 40) % (W + 160) - 20, y = hor * .4 + Math.sin(t / 40 + i) * 4 + i * 3, f = Math.floor(t / 7 + i) % 2, c = ph == 'day' ? '#4b6b8a' : '#5a3f66'; R(c, x, y); R(c, x - 2, y - 1 + f, 2, 1); R(c, x + 1, y - 1 + f, 2, 1); }
}

/* ---------- plants and scenery parts ---------- */
const LEAF = { pine: ['#1f3f4a', '#2f6358', '#4a8a68', '#e8f4f4'], lavender: ['#4b3f78', '#6f5bb0', '#9a80d8', '#cdb6f4'], green: ['#2c4f3c', '#3f7448', '#649a50', '#a0c768'], sage: ['#3f5a4a', '#5f7f58', '#86a466', '#b9cc86'], red: ['#6e2433', '#a83a35', '#d85f3a', '#f29a4e'], orange: ['#7c3328', '#c4562f', '#e98a38', '#fbc662'], gold: ['#7d4a26', '#c28130', '#e9b040', '#fbe07c'] };
function foliage(cx, cy, rx, ry, pal, seed = 1) {
  const p = LEAF[pal], pts = []; const n = Math.ceil(rx * ry / 3.2);
  for (let i = 0; i < n; i++) { const a = hash(i + seed * 31) * 6.283, r = Math.sqrt(hash(i * 3 + seed * 17)); pts.push([Math.cos(a) * r * rx, Math.sin(a) * r * ry]); }
  const s = rx > 7 ? 3 : 2;
  pts.forEach(([x, y]) => disc(p[0], cx + x, cy + y + 1, s)); pts.forEach(([x, y]) => disc(p[1], cx + x, cy + y, s - 1));
  pts.forEach(([x, y]) => { if (x / rx + y / ry * 1.5 < .25) disc(p[2], cx + x - 1, cy + y - 1, s - 2 || 1); }); pts.forEach(([x, y], i) => { if (x / rx + y / ry * 1.6 < -.35) R(p[3], cx + x - 1, cy + y - 2, 1 + i % 2, 1); });
}
function tree(x, y, s, pal, seed) { R('#3f2a30', x - 2, y - s, 5, s); R('#7a5240', x - 1, y - s, 3, s); R('#9b6d4c', x - 1, y - s, 1, s); R('#3f2a30', x - 4, y - 1, 9, 1); foliage(x, y - s - s * .35, s * .62, s * .5, pal, seed); R('#3f2a30', x + 3, y - s + 1, 3, 1); }
function cactus(x, y, h) { rbox('#4c9463', x, y - h, 7, h + 1, 2); rbox('#4c9463', x - 6, y - h * .7, 5, h * .38, 1); R('#4c9463', x - 3, y - h * .4, 5, 3); rbox('#4c9463', x + 8, y - h * .85, 5, h * .36, 1); R('#4c9463', x + 5, y - h * .58, 5, 3); for (let i = 3; i < h - 2; i += 3) { R('#a9d59a', x + 2, y - h + i); R('#2f6b50', x + 4, y - h + i + 1); } R('#f58fb0', x + 2, y - h - 2, 3, 2); }
const tuft = (x, y, c, k) => { R(c, x, y - 2 - k % 2, 1, 3 + k % 2); R(c, x + 2, y - 1, 1, 2); R(c, x - 2, y - 1, 1, 2); };
const BANK = { fizz: ['#f4f8fb', '#d3e2ee', '#a9c0d8', '#8fc7cf'], far: ['#a9b878', '#7f9466', '#5f7358', '#a58be0'], pickle: ['#a5c06b', '#7da355', '#5b8049', '#e2cf9b'], dust: ['#f0c98a', '#d9a066', '#b87a4d', '#f6dba4'], maple: ['#d5b255', '#b58a45', '#8a6238', '#e9793a'] };

function farLayer(reg) {
  return cached('far' + reg, 480, 60, () => {
    if (PLACES[reg]) return PLACES[reg].far();
    const wave = (a, b, c, k = 0) => x => a * Math.sin((x * b + k) / 480 * 6.283) + c * Math.sin((x * (b * 2 + 3) + k * 3) / 480 * 6.283);
    if (reg == 'pickle') { const f = wave(9, 3, 4), g = wave(6, 4, 3, 90); for (let x = 0; x < 480; x++) { const h = f(x) + 3, k = g(x) - 2; if (h > 0) { R('#7fa3b5', x, 60 - h, 1, h); R('#a3c0c6', x, 60 - h, 1, 1); } if (k > 0) { R('#52807f', x, 60 - k, 1, k); R('#7ba58b', x, 60 - k, 1, 2); } } [70, 250, 400].forEach(x => { R('#f7f2e2', x, 50, 1, 7); for (let i = 0; i < 6; i++) R(i % 2 ? '#e8ddc8' : '#fffaf0', x + 1, 51 + i, i, 1); R('#8a4a3f', x - 3, 57, 9, 2); }); }
    else if (reg == 'dust') {
      [[10, 74, 30, 0], [150, 54, 42, 0], [260, 96, 26, 0], [390, 60, 38, 0], [70, 60, 20, 1], [215, 48, 28, 1], [335, 66, 22, 1]].forEach(([x, w, h, near]) => { const a = near ? ['#b9593f', '#d97e52', '#8f4038', '#f0a868'] : ['#c9837a', '#dc9f88', '#ad6f72', '#ecbb9a'];
        for (let i = 0; i < h; i++) { const e = Math.floor(i / h * 7 + hash(Math.floor(i / 3) + x) * 2) + (i > h * .6 ? Math.floor((i - h * .6) * 1.1) : 0); R(a[0], x - e, 60 - h + i, w + e * 2, 1); R(a[1], x - e, 60 - h + i, w * .3 + e, 1); R(a[2], x + w * .78, 60 - h + i, w * .22 + e, 1); if (i % 7 == 4) R(a[2], x - e + 2, 60 - h + i, w + e - 4, 1); } R(a[3], x, 60 - h, w, 1); for (let i = 0; i < 5; i++) R(a[2], x + 6 + hash(i + x) * (w - 12), 60 - h + 3, 1, 5 + hash(i) * h * .3); });
    } else { const f = wave(9, 2, 5), g = wave(6, 3, 4, 60); for (let x = 0; x < 480; x++) { const h = f(x) + 30; R('#9a7a92', x, 60 - h, 1, h); R('#b797a0', x, 60 - h, 1, 1 + (x % 2)); if ((x * 7 + Math.floor(h)) % 5 == 0) R('#846a86', x, 63 - h, 1, 4); } for (let x = 2; x < 478; x += 3) { const h = g(x) + 13; foliage(x, 60 - h, 4, 3.4, ['red', 'orange', 'gold', 'orange'][Math.floor(hash(x) * 4)], x); } for (let x = 0; x < 480; x++) R('#7c4030', x, 60 - g(x) - 9, 1, g(x) + 10); for (let x = 4; x < 476; x += 5) { const h = g(x) + 5; if (h > 0) foliage(x, 60 - h, 5, 3.6, ['orange', 'red', 'green'][Math.floor(hash(x + 9) * 3)], x + 5); } }
  });
}
function roadside(reg) {
  return cached('side' + reg, 640, 84, () => {
    if (PLACES[reg]) return PLACES[reg].side();
    for (let i = 0; i < 11; i++) { const x = 20 + i * 56 + hash(i) * 14, r = hash(i + 77);
      if (reg == 'pickle') { if (r < .4) tree(x, 82, 20 + r * 20, r < .2 ? 'green' : 'sage', i); else foliage(x, 77, 9, 5, i % 2 ? 'green' : 'sage', i); if (i % 3 == 1) for (let j = 0; j < 4; j++) { rbox('#a57f5d', x + 10 + j * 11, 68, 5, 15, 1); if (j < 3) for (let k = 0; k < 7; k++) R(k % 2 ? '#e8cd97' : '#c4a06c', x + 15 + j * 11 + k, 72 + Math.round(Math.sin(k / 6 * 3.14) * 2), 1, 2); } }
      else if (reg == 'dust') { if (r < .55) cactus(x, 82, 20 + r * 24); else { foliage(x, 80, 6, 3, 'sage', i); rbox('#b8705a', x + 12, 75, 13, 9, 2); rbox('#cf8a6a', x + 21, 78, 8, 6, 2); } }
      else tree(x, 82, 24 + r * 16, ['red', 'orange', 'gold'][i % 3], i);
    }
    if (reg == 'dust') for (let i = 0; i < 4; i++) { const x = 40 + i * 160; R('#5a3c38', x, 22, 3, 61); R('#96684e', x, 22, 1, 61); R('#5a3c38', x - 6, 27, 15, 2); for (let k = 0; k < 160; k++) R('rgba(60,40,56,.7)', (x + 1 + k) % 640, 27 + Math.round(Math.sin(k / 160 * 3.14) * 9)); }
  });
}
function bank(reg) { // verge + road + front verge, 240 wide
  const b = BANK[reg];
  return cached('bank' + reg, 240, 64, () => {
    R(b[1], 0, 0, 240, 10); for (let i = 0; i < 150; i++) R(b[hash(i) < .5 ? 0 : 2], hash(i + 3) * 238, hash(i + 5) * 8, 1 + i % 2, 1); R(b[0], 0, 0, 240, 1); for (let i = 0; i < 22; i++) tuft(4 + hash(i + 40) * 230, 3 + hash(i) * 4, b[i % 2 ? 0 : 2], i); for (let i = 0; i < 9; i++) R(['#fff3d0', '#f58fb0', b[3]][i % 3], hash(i + 60) * 236, 1 + hash(i + 8) * 5, 2, 1);
    R(b[2], 0, 9, 240, 1); R('#8f8a98', 0, 10, 240, 1); R('#514c62', 0, 11, 240, 24); for (let i = 0; i < 260; i++) R(hash(i) < .5 ? '#5d586f' : '#464158', hash(i + 13) * 239, 12 + hash(i + 29) * 22, 1 + i % 2, 1); R('#b9b2b4', 0, 13, 240, 1); for (let i = 0; i < 30; i++) R('#514c62', hash(i + 90) * 238, 13, 2, 1);
    for (let x = 0; x < 240; x += 30) { R('#f6d070', x, 27, 15, 2); R('#c79a4c', x, 28, 15, 1); R('#514c62', x + 4 + x % 7, 27, 1, 1); }
    R('#3a354b', 0, 34, 240, 1); R(b[0], 0, 35, 240, 1); R(b[1], 0, 36, 240, 28); for (let i = 0; i < 260; i++) R(b[hash(i + 2) < .5 ? 0 : 2], hash(i + 70) * 238, 36 + hash(i + 33) * 27, 1 + i % 2, 1); for (let i = 0; i < 26; i++) tuft(4 + hash(i + 140) * 230, 38 + hash(i + 99) * 22, b[i % 3 ? 2 : 0], i);
  });
}

/* ---------- towns ---------- */
function windowPane(x, y, w, h, frame = '#f3e8cf') { box(frame, x, y, w, h); R('#6f9fb8', x + 2, y + 2, w - 4, h - 4); R('#a7cdd6', x + 2, y + 2, w - 4, Math.ceil((h - 4) / 2)); R('#e9f6f2', x + 3, y + 3, 1, 2); if (w > 9) R(frame, x + Math.floor(w / 2), y + 2, 1, h - 4); R(INK, x - 1, y + h, w + 2, 1); }
function house(x, w, h, wall, roof, o = {}) { // base at y=100
  const y = 100 - h, wd = mix(wall, '#4a3050', .22), wl = mix(wall, '#fff6da', .3), rd = mix(roof, '#2b2233', .35), rl = mix(roof, '#ffe0b0', .3), rh = o.rh || 13;
  if (o.chimney) { rbox('#a8634f', x + o.chimney, y - rh - 3, 7, 16); R('#6e3f3f', x + o.chimney + 1, y - rh + 2, 5, 1); }
  box(wall, x, y, w, h); if (o.brick) for (let j = 2; j < h - 1; j += 3) for (let i = 1 + (j % 2) * 3; i < w - 4; i += 7) R(hash(i + j * 9) < .3 ? wl : wd, x + i, y + j, 5, 1); else for (let j = 3; j < h - 1; j += 4) { R(wd, x + 1, y + j, w - 2, 1); R(wl, x + 1, y + j + 1, w - 2, 1); }
  R('rgba(40,24,60,.3)', x + 1, y + 1, w - 2, 3);
  if (o.flat) { box(roof, x - 2, y - 5, w + 4, 7); R(rl, x - 1, y - 4, w + 2, 1); }
  else for (let j = 0; j < rh; j++) { const e = Math.floor((rh - 1 - j) * .7) - 4, xx = x + e, ww = w - e * 2; R(INK, xx - 1, y - rh + j + 1, ww + 2, 1); R(j == 0 ? rl : roof, xx, y - rh + j + 1, ww, 1); if (j % 3 == 2) R(rd, xx, y - rh + j + 1, ww, 1); else for (let i = (Math.floor(j / 3) % 2) * 3; i < ww; i += 6) R(rd, xx + i, y - rh + j + 1); if (j == rh - 1) R(INK, xx - 1, y + 1, ww + 2, 1); }
  (o.win || []).forEach(([a, b, c, d]) => { windowPane(x + a, y + b, c, d); if (o.boxes) { R('#7a4a38', x + a, y + b + d + 1, c, 2); for (let i = 0; i < c; i += 2) R(i % 4 ? '#f58fb0' : '#7fb05a', x + a + i, y + b + d, 1, 1); } });
  if (o.door) { const d = o.door; rbox(o.doorC || '#7a4436', x + d, 81, 11, 19, 1); R('#a7cdd6', x + d + 3, 84, 5, 4); R('#f6d070', x + d + 8, 91); R('#b9a48c', x + d - 1, 99, 13, 1); }
  if (o.awn) { const [a, b, c, k] = o.awn; for (let j = 0; j < 6; j++) for (let i = 0; i < c; i++) R(Math.floor(i / 3) % 2 ? '#fff3dc' : k, x + a + i, y + b + j); R(INK, x + a, y + b - 1, c, 1); for (let i = 0; i < c; i += 3) R(INK, x + a + i, y + b + 6, 2, 1); }
}
function gasSign(x, y, c) { [['111', '100', '101', '101', '111'], ['111', '101', '111', '101', '101'], ['111', '100', '111', '001', '111'], ['111', '001', '011', '000', '010']].forEach((g, k) => g.forEach((r, j) => [...r].forEach((b, i) => { if (b == '1') R(c, x + k * 8 + i * 2, y + j * 2, 2, 2); }))); }
const TOWN_LIGHTS = {
  pickle: [[27, 22, 9, 6], [55, 66, 6, 5], [73, 66, 6, 5], [163, 69, 9, 5]], dust: [[20, 77, 16, 7], [142, 62, 7, 6], [157, 62, 7, 6], [211, 28, 1, 11, '#ff6fa0']], maple: [[43, 68, 7, 6], [61, 68, 7, 6], [142, 60, 8, 6], [159, 60, 8, 6]] };
function townSprite(reg) { // 240 x 100, base line at the bottom, centre 120
  return sprite('town' + reg, 240, 100, () => {
    if (PLACES[reg]) return PLACES[reg].town();
    if (reg == 'pickle') {
      for (let j = 0; j < 70; j++) { const w = 13 + Math.floor(j / 14); R(INK, 31 - w / 2 - 1, 30 + j, w + 2, 1); R(Math.floor(j / 13) % 2 ? '#cf5743' : '#f4ecda', 31 - w / 2, 30 + j, w, 1); } windowPane(28, 48, 7, 8); rbox('#cf5743', 27, 88, 9, 12, 1); rbox('#4d5a72', 21, 28, 21, 4, 1); box('#ffe08a', 26, 20, 11, 9); R(INK, 31, 20, 1, 9); for (let j = 0; j < 7; j++) R(j ? '#cf5743' : INK, 31 - j, 13 + j, j * 2 + 1, 1); R(INK, 31, 10, 1, 4);
      house(48, 38, 42, '#8fbcbc', '#45647d', { win: [[6, 7, 10, 9], [23, 7, 10, 9]], door: 6, chimney: 26, boxes: 1 });
      R(INK, 101, 42, 2, 58); R('#8a6048', 101, 42, 1, 58); R(INK, 92, 50, 20, 1); for (let i = 0; i < 6; i++) { R(['#f6d070', '#cf5743', '#fff3dc'][i % 3], 104, 44 + i, 10 - i, 1); }
      house(128, 48, 40, '#e6b980', '#b04a38', { win: [[33, 7, 13, 9]], door: 6, chimney: 34, awn: [2, 6, 26, '#3f8f96'] });
      rbox('#a57f5d', 184, 80, 34, 20, 1); R('#c9a178', 185, 84, 32, 1); for (let i = 0; i < 4; i++) { rbox('#8fae3f', 186 + i * 8, 71, 7, 10, 1); R('#f3e8cf', 187 + i * 8, 71, 5, 2); R('#cfe07e', 187 + i * 8, 75, 1, 3); } R(INK, 184, 56, 1, 24); R(INK, 217, 56, 1, 24); for (let i = 0; i < 38; i++) { R(Math.floor(i / 4) % 2 ? '#fff3dc' : '#e2b53c', 182 + i, 53, 1, 7); if (Math.floor(i / 4) % 2) R('#fff3dc', 182 + i, 60, 1, 1); }
    } else if (reg == 'dust') {
      house(14, 58, 32, '#efd9ae', '#c9563c', { flat: 1, win: [[4, 7, 20, 11]], door: 38, doorC: '#3f8f96', awn: [2, 4, 32, '#c9563c'] }); rbox('#3f8f96', 24, 50, 34, 13, 2); for (let i = 0; i < 6; i++) R('#ffe9a8', 28 + i * 5, 53 + (i % 2) * 3, 3, 2);
      [84, 104].forEach(x => { R(INK, x, 52, 2, 48); }); for (let i = 0; i < 20; i++) { R('#8a6048', 85 + i, 60 + i, 1, 1); R('#8a6048', 104 - i, 60 + i, 1, 1); } rbox('#b8785a', 80, 30, 30, 23, 2); for (let i = 84; i < 108; i += 5) R('#94584a', i, 32, 1, 19); R('#d9b080', 81, 36, 28, 1); R('#d9b080', 81, 46, 28, 1); for (let j = 0; j < 7; j++) R(j ? '#7a6a78' : INK, 95 - j * 2.4, 24 + j, j * 4.8 + 1, 1);
      house(134, 40, 48, '#e79a72', '#8f4b48', { flat: 1, win: [[7, 9, 9, 9], [22, 9, 9, 9], [26, 28, 9, 9]], door: 8 });
      rbox('#cf5743', 180, 74, 13, 26, 1); disc(INK, 186, 70, 5); disc('#f8efd6', 186, 70, 4); R('#cf5743', 184, 69, 5, 2); box('#f8efd6', 182, 77, 9, 6); R(INK, 184, 79, 5, 1); R(INK, 194, 78, 1, 14); R('#b9b2b4', 178, 99, 18, 1);
      R(INK, 203, 42, 4, 58); R('#8d8798', 204, 42, 1, 58); rbox('#33264f', 175, 24, 38, 19, 2); R('#6fe0e0', 178, 26, 32, 1); R('#6fe0e0', 178, 40, 32, 1); gasSign(179, 28, '#ff6fa0'); cactus(222, 100, 26);
    } else {
      tree(26, 100, 36, 'red', 3); house(36, 42, 42, '#b07a4a', '#5f3b3f', { win: [[6, 8, 11, 9], [24, 8, 11, 9]], door: 15, chimney: 30, boxes: 1 });
      R(INK, 86, 50, 2, 50); R('#8a6048', 86, 50, 1, 50); R(INK, 124, 50, 2, 50); R('#8a6048', 124, 50, 1, 50); for (let i = 0; i < 37; i++) R('#e9dcc0', 88 + i, 53 + Math.round(Math.sin(i / 36 * 3.14) * 3)); [[91, '#6d78b8', '#f6d070'], [107, '#c9563c', '#fff3dc']].forEach(([x, a, b]) => { box(a, x, 55, 14, 13); for (let i = 0; i < 4; i++) for (let j = 0; j < 4; j++) if ((i + j) % 2) R(b, x + 1 + i * 3, 56 + j * 3, 3, 3); });
      house(134, 44, 50, '#d9a872', '#8a3f38', { win: [[7, 9, 12, 10], [24, 9, 12, 10], [28, 28, 11, 10]], door: 9, doorC: '#58763f', awn: [4, 25, 20, '#e08a34'] });
      tree(204, 100, 40, 'orange', 8); tree(228, 100, 28, 'gold', 5); [[178, 5], [188, 4], [184, 3]].forEach(([x, r]) => { disc(INK, x, 100 - r, r); disc('#e9813a', x, 100 - r, r - 1); R('#b85a2f', x, 101 - r * 2, 1, r * 2 - 2); R('#58763f', x, 99 - r * 2, 2, 2); });
    }
  });
}

/* ---------- people ---------- */
function personSprite(look, f, blink) {
  return sprite(`p${look.hair}${look.shirt}${look.hat}|${f}|${blink}`, 18, 30, () => {
    const b = f == 1 || f == 3 ? 1 : 0, sk = look.skin || '#eab98f', y = 5 + b, step = [0, 2, 0, -2][f] || 0, pants = look.pants || '#46507a';
    R(pants, 5, 20 + b, 8, 4); R(INK, 5 + Math.min(0, step), 23, 4, 4); R(pants, 5 + Math.min(0, step), 23, 3, 3); R(INK, 9 + Math.max(0, step), 23, 4, 4); R(pants, 10 + Math.max(0, step), 23, 3, 3); R('#5a3a36', 5 + Math.min(0, step), 26, 4, 2); R('#5a3a36', 10 + Math.max(0, step), 26, 4, 2);
    if (look.long) rbox(look.hair, 2, y + 3, 10, 15, 2);
    rbox(look.shirt, 4, y + 10, 10, 8, 1); R(mix(look.shirt, '#ffffff', .25), 8, y + 12, 1, 4);
    rbox(look.shirt, 3 - (step > 0 ? 1 : 0), y + 11, 4, 6, 1); R(sk, 4 - (step > 0 ? 1 : 0), y + 16, 2, 2); rbox(look.shirt, 12 + (step < 0 ? 1 : 0), y + 11, 3, 6, 1); R(sk, 13 + (step < 0 ? 1 : 0), y + 16, 2, 2);
    rbox(sk, 3, y, 12, 11, 2); R(look.hair, 4, y + 1, 10, 3); R(look.hair, 5, y - 1, 8, 2); R(look.hair, 4, y + 2, 3, 6); R(look.hair, 11, y + 4, 2, 1); R(mix(look.hair, '#ffffff', .35), 7, y, 4, 1); R(sk, 6, y + 6, 1, 2);
    if (blink) { R('#5a3a46', 9, y + 7, 2, 1); R('#5a3a46', 12, y + 7, 2, 1); } else { R('#33223a', 9, y + 5, 1, 2); R('#33223a', 12, y + 5, 1, 2); } R('#e88f80', 8, y + 8, 1, 1); R('#e88f80', 13, y + 8); R('#a85c50', 10, y + 9, 2, 1);
    if (look.glasses) { R('#5a4a66', 8, y + 5, 1, 2); R('#5a4a66', 11, y + 5, 1, 1); R('#5a4a66', 8, y + 7, 6, 1); }
    if (look.beard) { R(look.beard, 7, y + 8, 7, 3); R(look.beard, 9, y + 11, 4, 1); R('#a85c50', 10, y + 8, 2, 1); }
    if (look.scarf) { R(look.scarf, 5, y + 10, 9, 2); R(look.scarf, 5, y + 12, 2, 4); }
    if (look.hat) { rbox(look.hat, 4, y - 4, 10, 6, 2); R(INK, 1, y + 1, 16, 2); R(look.hat, 2, y + 1, 14, 1); R(mix(look.hat, INK, .45), 5, y - 1, 8, 1); }
  });
}
function person(x, y, look, t, walking, flip) { R('rgba(28,18,48,.28)', x, y - 1, 12, 2); blit(personSprite(look, walking ? Math.floor(t / 5) % 4 : Math.floor(t / 34) % 2 ? 4 : 0, t % 110 < 5), x - 3, y - 28 + (!walking && Math.floor(t / 34) % 2 ? 0 : 0), flip); }
function raccoonSprite(f, blink) {
  return sprite(`rac${f}${blink}`, 30, 22, () => {
    const s = f % 2; for (let i = 0; i < 9; i++) { R(INK, 1 + i, 7 - Math.min(i, 3) + (i > 5 ? i - 4 : 0), 1, 7); R(i % 4 < 2 ? '#4d4a5c' : '#b5b2c2', 1 + i, 8 - Math.min(i, 3) + (i > 5 ? i - 4 : 0), 1, 5); }
    rbox('#918ea0', 8, 8, 14, 10, 3); R('#c9c6d2', 11, 14, 8, 3); R('#4d4a5c', 10 + s, 17, 3, 4); R('#4d4a5c', 18 - s, 17, 3, 4);
    rbox('#918ea0', 16, 1, 5, 5, 1); rbox('#918ea0', 24, 1, 5, 5, 1); R('#e8b5b0', 18, 3, 1, 2); R('#e8b5b0', 26, 3, 1, 2); rbox('#b5b2c2', 15, 3, 14, 11, 3); R('#4d4a5c', 16, 7, 5, 3); R('#4d4a5c', 23, 7, 5, 3); R('#f7f4ee', 21, 6, 2, 5); R('#f7f4ee', 19, 10, 7, 2); if (!blink) { R('#fff', 19, 8); R('#fff', 24, 8); } R(INK, 21, 10, 2, 1);
  });
}
const raccoon = (x, y, t, walking, flip) => { R('rgba(28,18,48,.28)', x - 2, y - 1, 24, 2); blit(raccoonSprite(walking ? Math.floor(t / 4) % 2 : 0, t % 90 < 5), x - 6, y - 21, flip); };

/* ---------- the RV ---------- */
function wheel(cx, cy, a, r = 8) { blit(sprite(`wheel${r}|${a}`, r * 2 + 3, r * 2 + 3, () => { const c = r + 1; disc('#3a3448', c, c, r); disc('#26203a', c, c, r - 2); disc('#c9cbd8', c, c, r - 3); disc('#8a8ca4', c, c, r - 5); for (let k = 0; k < 5; k++) { const q = a / 4 * 1.257 + k * 1.257; R('#565872', c + Math.cos(q) * (r - 4), c + Math.sin(q) * (r - 4)); } R('#f4f4f8', c, c); }), cx - r - 1, cy - r - 1); }
function rvSprite(paint, st, rd, driver, up) { // 108 x 80, wheels touch the bottom
  const [name, main, trim] = paint, lo = mix(main, '#5a3a60', .2), hi = mix(main, '#ffffff', .4);
  return sprite(`rv${name}|${st.plant > 1}|${st.music > 2}|${rd ? rd.name : ''}|${driver}|${up.engine}${up.rack}${up.solar}${up.loft}`, 108, 80, () => {
    ctx.translate(0, 20); const lift = up.loft ? -17 : 0; ctx.translate(0, lift);
    // roof gear
    R(INK, 8, 12, 48, 1); [10, 30, 50].forEach(x => R(INK, x, 12, 1, 3)); rbox('#a86f45', 12, 4, 17, 9, 1); R('#d9a066', 13, 7, 15, 1); R('#f6d070', 19, 7, 3, 3); rbox('#4d93a0', 30, 6, 10, 7, 2); R('#e9f0e4', 34, 7, 1, 5);
    rbox('#d3d2dc', 58, 9, 14, 6, 1); [60, 63, 66, 69].forEach(x => R('#9896aa', x, 11, 1, 2)); if (st.plant > 1) { foliage(46, 9, 6, 4, 'green', 4); R(INK, 40, 12, 12, 3); R('#b5603c', 41, 13, 10, 2); } if (st.music > 2) { R('#6a6880', 77, 6, 2, 8); disc(INK, 81, 6, 4); disc('#d9a83a', 81, 6, 3); disc(INK, 82, 6, 1); }
    if (up.rack > 0) { rbox('#8a4a3a', 13, -1, 13, 6, 1); R('#d9a066', 18, 0, 2, 4); } if (up.rack > 1) { rbox('#58763f', 2, 6, 10, 7, 2); R('#a9cf8f', 4, 8, 6, 1); } if (up.rack > 2) { R(INK, 26, 0, 1, 5); rbox('#5fa8b0', 24, -6, 20, 4, 1); }
    for (let k = 0; k < up.solar; k++) { box('#2f4f8f', 41 + k * 10, 10, 10, 4); R('#8fb0e8', 42 + k * 10, 11, 8, 1); }
    ctx.translate(0, -lift);
    if (up.loft) { rbox(main, 5, -3, 72, 22, 4); R(hi, 9, -1, 62, 1); R(lo, 6, 12, 70, 2); R(trim, 6, 9, 70, 2); [12, 32, 52].forEach(x => { rbox('#fff6e0', x, -1, 14, 10, 1); R('#84b5c6', x + 2, 1, 10, 6); R('#b9dde2', x + 2, 1, 10, 3); R(trim, x + 2, 1, 10, 1); }); }
    // shell
    rbox(main, 2, 14, 76, 41, 4); rbox(main, 60, 14, 34, 17, 5); R(main, 58, 15, 12, 15); rbox(main, 72, 26, 20, 29, 1); rbox(main, 84, 38, 20, 17, 3); R(main, 70, 27, 8, 27); R(main, 80, 39, 12, 15); R(INK, 74, 30, 17, 1);
    R(hi, 6, 16, 80, 1); R(lo, 3, 21, 90, 1); R(lo, 3, 50, 99, 3); R(hi, 3, 34, 68, 1); R(trim, 3, 38, 100, 6); R(mix(trim, '#ffffff', .4), 3, 38, 100, 1); R(mix(trim, INK, .3), 3, 43, 100, 1); R(trim, 3, 46, 100, 1);
    // windscreen and cab door
    for (let j = 0; j < 9; j++) { const w = 13 + Math.floor(j * .7); R(INK, 77, 29 + j, w + 2, 1); if (j && j < 8) { R(j < 4 ? '#b9dde2' : '#84b5c6', 78, 29 + j, w, 1); if (j < 6) R('#eefaf6', 87 - j, 29 + j, 2, 1); } }
    if (driver) { R('#eab98f', 80, 32, 6, 5); R('#5b3a2a', 79, 31, 6, 2); R('#5b3a2a', 79, 32, 2, 3); R('#33223a', 84, 34); R('#33223a', 89, 35, 1, 2); }
    R(lo, 75, 38, 1, 14); R(lo, 90, 38, 1, 14); R('#6a5a70', 77, 45, 3, 1);
    // living windows with curtains
    [[8, 24], [36, 14]].forEach(([x, w]) => { rbox('#fff6e0', x, 20, w, 15, 1); R('#84b5c6', x + 2, 22, w - 4, 11); R('#b9dde2', x + 2, 22, w - 4, 5); if (rd && x == 8) { if (rd.raccoon) { R('#b5b2c2', 16, 26, 9, 7); R('#918ea0', 16, 24, 2, 2); R('#918ea0', 23, 24, 2, 2); R('#4d4a5c', 17, 28, 7, 2); R('#fff', 18, 28); R('#fff', 22, 28); } else { R(rd.look.skin || '#eab98f', 17, 25, 7, 6); R(rd.look.hair, 16, 23, 8, 3); R(rd.look.hair, 16, 25, 2, 4); R('#33223a', 20, 28); R('#33223a', 23, 28); R(rd.look.shirt, 16, 31, 9, 2); if (rd.look.hat) R(rd.look.hat, 15, 23, 11, 2); } } else for (let k = 0; k < 5; k++) R('#eefaf6', x + w - 6 - k, 23 + k, 1, 2);
      R(trim, x + 2, 22, w - 4, 2); for (let k = 0; k < 7; k++) { const c = k % 2 ? trim : mix(trim, '#ffffff', .3), q = Math.max(1, 5 - Math.floor(k * .7)); R(c, x + 2, 24 + k, q, 1); R(c, x + w - 2 - q, 24 + k, q, 1); } });
    for (let i = 0; i < 46; i++) R(Math.floor(i / 4) % 2 ? '#fff6e0' : trim, 6 + i, 16, 1, 3); R(INK, 6, 19, 46, 1);
    // door, lamp, step
    rbox(hi, 54, 19, 14, 36, 2); rbox('#84b5c6', 57, 22, 8, 10, 1); R('#eefaf6', 59, 24, 1, 4); R('#eefaf6', 60, 23, 1, 2); R(trim, 55, 38, 12, 6); R('#6a5a70', 64, 36, 2, 1); R('#ffe08a', 51, 22, 2, 3); rbox('#8a8ca4', 55, 55, 12, 3, 1);
    if (up.engine) { R(INK, 91, 22, 4, 17); R('#d9dce6', 92, 23, 2, 15); } if (up.engine > 1) { R('#f2b632', 88, 47, 12, 1); R('#f2b632', 88, 49, 12, 1); } if (up.engine > 2) { rbox('#d9dce6', 93, 35, 7, 5, 1); }
    // ladder, lights, bumpers, arches
    R('#6a6880', 0, 18, 1, 28); [20, 26, 32, 38, 44].forEach(y => R('#a9a8ba', 0, y, 4, 1)); R('#e5483d', 3, 47, 3, 5); rbox('#fff3b8', 100, 42, 5, 6, 1); R('#f29a4e', 101, 48, 3, 2); rbox('#b9bccb', 95, 51, 12, 5, 1); rbox('#b9bccb', 0, 52, 9, 4, 1); [21, 85].forEach(x => { disc(INK, x, 53, 10); }); ctx.clearRect(0, 57, 54, 3); ctx.clearRect(68, 57, 40, 3);
  });
}
const RV_LIGHTS = [[10, 22, 20, 11], [38, 22, 10, 11], [59, 24, 5, 6]];
