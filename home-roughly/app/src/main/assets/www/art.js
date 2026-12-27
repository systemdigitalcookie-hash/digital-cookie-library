// Every sprite is drawn from rectangles in code, on a low-resolution canvas.
const INK = '#2b2233', C = 8, COLS = 20, ROWS = 8;
let ctx;
const R = (c, x, y, w = 1, h = 1) => { ctx.fillStyle = c; ctx.fillRect(Math.round(x), Math.round(y), w, h); };
const box = (c, x, y, w, h, hi) => { R(INK, x, y, w, h); R(c, x + 1, y + 1, w - 2, h - 2); if (hi) R(hi, x + 1, y + 1, w - 2, 1); };
const hash = n => { const s = Math.sin(n * 127.1 + 11.7) * 43758.5453; return s - Math.floor(s); };
const disc = (c, cx, cy, r) => { for (let y = -r; y <= r; y++) { const w = Math.floor(Math.sqrt(r * r + r * .8 - y * y)); R(c, cx - w, cy + y, w * 2 + 1, 1); } };

const pot = (x, y, w, c = '#b5603c') => { box(c, x, y, w, 7, '#d6845a'); R(INK, x - 1, y, w + 2, 1); R(c, x - 1, y + 1, w + 2, 1); };
const leaf = (x, y, dx, n, c, c2) => { for (let i = 0; i < n; i++) { const yy = y - i + Math.floor(i * i / n / 1.6); R(c, x + dx * i, yy, 1, 2); R(c2, x + dx * i, yy, 1, 1); } };
const legs = (x, y, w, h = 2) => { R(INK, x + 1, y, 2, h); R(INK, x + w - 3, y, 2, h); };

const DRAW = {
  cot(x, y) { box('#7c8a63', x, y + 8, 40, 5, '#98a87a'); box('#e9e3d2', x + 1, y + 4, 10, 5); R('#5f6b4b', x + 14, y + 10, 24, 1); legs(x + 1, y + 13, 38, 3); R(INK, x + 19, y + 13, 2, 3); },
  lantern(x, y, t) { R(INK, x + 3, y, 1, 4); box('#4b5563', x + 1, y + 4, 6, 3); box('#f7cf5e', x + 1, y + 6, 6, 7); R(t % 20 < 10 ? '#fff3c4' : '#ffe08a', x + 3, y + 8, 2, 3); R(INK, x, y + 13, 8, 2); },
  crate(x, y) { box('#b98a59', x, y + 2, 16, 14, '#d6a873'); R('#8a6340', x + 1, y + 6, 14, 1); R('#8a6340', x + 1, y + 11, 14, 1); R('#4f8a97', x + 5, y + 8, 5, 2); R('#4f8a97', x + 10, y + 7, 1, 4); R(INK, x + 6, y + 8); },
  roperug(x, y) { R('#a27c49', x, y + 5, 40, 3); R('#d6b27a', x + 1, y + 5, 38, 1); for (let i = 2; i < 38; i += 4) R('#7d5c33', x + i, y + 6, 2, 1); },
  kelp(x, y, t) { pot(x + 1, y + 17, 6, '#4f7f8c'); for (let i = 0; i < 16; i++) { const s = Math.round(Math.sin(i / 2.4 + t / 14)); R('#2f7a55', x + 3 + s, y + 16 - i, 2, 1); if (i % 4 == 1) R('#58a86f', x + 3 + s + (i % 8 < 4 ? 2 : -2), y + 16 - i, 2, 1); } },
  bell(x, y) { R(INK, x + 2, y + 1, 12, 2); R(INK, x + 7, y + 3, 2, 2); box('#d9a83a', x + 4, y + 4, 8, 7, '#f6d77a'); box('#d9a83a', x + 2, y + 9, 12, 4); R(INK, x + 7, y + 13, 2, 2); },
  porthole(x, y, t, sky) { disc(INK, x + 12, y + 12, 11); disc('#c08f3a', x + 12, y + 12, 10); disc(INK, x + 12, y + 12, 8); disc(sky || '#8fc3d6', x + 12, y + 12, 7); R('#ffffff', x + 8, y + 8, 3, 1); R('#ffffff', x + 7, y + 9, 1, 2); [[2, 12], [22, 12], [12, 2], [12, 22]].forEach(p => R('#f3d58a', x + p[0], y + p[1])); },
  gull(x, y, t) { R(INK, x + 5, y + 13, 1, 3); R(INK, x + 9, y + 13, 1, 3); box('#eceaf0', x + 2, y + 6, 11, 8); R('#9aa3b3', x + 2, y + 8, 7, 4); R(INK, x, y + 9, 3, 2); box('#ffffff', x + 7, y + 1, 7, 7); R('#e8a13a', x + 13, y + 4, 3, 2); R(INK, x + 9, y + 3, 3, 1); if (t % 90 > 5) R(INK, x + 11, y + 4); },
  hammock(x, y) { R(INK, x, y + 2, 2, 22); R(INK, x + 38, y + 2, 2, 22); for (let i = 2; i < 38; i++) { const d = Math.round(9 * Math.sin((i - 2) / 36 * Math.PI)); R('#d6b27a', x + i, y + 4 + d, 1, 5); R('#9a7745', x + i, y + 6 + d + (i % 2), 1, 1); } box('#c9563c', x + 8, y + 9, 9, 5); },
  cactus(x, y) { pot(x + 4, y + 17, 8); box('#4f9a5b', x + 5, y + 2, 6, 16, '#7cc07f'); box('#4f9a5b', x + 1, y + 7, 4, 6); R('#4f9a5b', x + 3, y + 10, 3, 2); box('#4f9a5b', x + 11, y + 5, 4, 6); R('#4f9a5b', x + 10, y + 8, 3, 2); R('#ef7fa3', x + 6, y, 4, 2); for (let i = 5; i < 16; i += 3) R('#d9f0c8', x + 7, y + i); },
  radio(x, y, t) { box('#a8482a', x, y + 4, 16, 11, '#d6704a'); R(INK, x + 12, y, 1, 4); R('#f0dcb0', x + 2, y + 7, 7, 5); for (let i = 0; i < 3; i++) R('#7a5f45', x + 3 + i * 2, y + 7, 1, 5); R('#f2b632', x + 11, y + 7, 3, 2); R(INK, x + 11 + Math.floor(t / 20) % 3, y + 7, 1, 2); R('#f0dcb0', x + 11, y + 11, 2, 2); },
  succulent(x, y) { R(INK, x + 3, y, 1, 7); R(INK, x + 12, y, 1, 7); box('#e2d9c6', x + 2, y + 6, 12, 5); [[2, 5], [5, 7], [9, 6], [13, 4]].forEach(([a, n]) => { R('#4f9a5b', x + a, y + 9, 1, n); R('#8fcf8a', x + a - 1, y + 9 + n - 2, 1, 1); }); R('#6db26f', x + 4, y + 4, 8, 2); R('#8fcf8a', x + 6, y + 3, 4, 1); },
  fan(x, y, t) { const w = [18, 12, 4, 12][Math.floor(t / 3) % 4]; R(INK, x + 19, y, 2, 4); R('#8a6340', x + 20 - w, y + 4, w * 2, 2); R('#c49a63', x + 20 - w, y + 4, w * 2, 1); box('#d9a83a', x + 17, y + 3, 6, 4); },
  neon(x, y, t) { box('#33294a', x, y, 24, 16); const c = t % 80 < 4 ? '#7a3f5e' : '#ff6fa0'; [[11, 2, 2, 3], [4, 5, 16, 1], [6, 6, 2, 2], [16, 6, 2, 2], [7, 8, 2, 2], [15, 8, 2, 2], [6, 10, 2, 3], [10, 10, 4, 1], [16, 10, 1, 1]].forEach(r => R(c, x + r[0], y + r[1], r[2], r[3])); R('#6fe0e0', x + 3, y + 13, 18, 1); },
  skylight(x, y, t, sky) { box(sky || '#8fc3d6', x, y, 32, 7); R(INK, x + 15, y, 2, 7); R('#ffffff', x + 3, y + 2, 5, 1); R('#ffffff', x + 19, y + 2, 3, 1); },
  pump(x, y) { box('#c9563c', x + 1, y + 7, 13, 23, '#e58566'); disc(INK, x + 7, y + 4, 4); disc('#f7ecd0', x + 7, y + 4, 3); R('#c9563c', x + 6, y + 3, 3, 2); box('#f0e6d0', x + 3, y + 10, 9, 6); R(INK, x + 5, y + 12, 5, 1); R('#f0dcb0', x + 2, y + 20, 11, 2); R(INK, x + 14, y + 12, 1, 12); R(INK, x + 0, y + 30, 15, 2); },
  jukebox(x, y, t) { box('#8a3f2f', x + 1, y + 5, 22, 26); box('#8a3f2f', x + 4, y, 16, 8); R('#8a3f2f', x + 5, y + 5, 14, 4); const h = ['#f2b632', '#ff6fa0', '#6fe0e0']; R(h[Math.floor(t / 12) % 3], x + 3, y + 8, 2, 20); R(h[Math.floor(t / 12 + 1) % 3], x + 19, y + 8, 2, 20); R(h[Math.floor(t / 12 + 2) % 3], x + 6, y + 2, 12, 2); box('#f7ecd0', x + 6, y + 7, 12, 8); disc(INK, x + 12, y + 11, 2); box('#5a2a22', x + 6, y + 17, 12, 11); for (let i = 0; i < 4; i++) R('#d9a83a', x + 8 + i * 2, y + 19, 1, 7); },
  fern(x, y) { [[-1, 7], [1, 7]].forEach(([d, n]) => { leaf(x + 8, y + 16, d, n, '#2f7a45', '#58a85f'); leaf(x + 8, y + 12, d, n, '#3f8f4f', '#7cc07f'); leaf(x + 8, y + 8, d, n - 2, '#3f8f4f', '#7cc07f'); }); R('#3f8f4f', x + 7, y + 4, 2, 13); pot(x + 4, y + 17, 8, '#d9c9a6'); },
  leafrug(x, y) { R('#7d3a22', x, y + 5, 48, 3); R('#b5562f', x + 1, y + 5, 46, 2); for (let i = 3; i < 45; i += 6) { R('#f0b04a', x + i, y + 5, 3, 1); R('#f0b04a', x + i + 1, y + 6); } },
  armchair(x, y) { box('#3f7f8c', x + 3, y + 3, 18, 14, '#6aa9b3'); box('#3f7f8c', x, y + 10, 6, 11, '#6aa9b3'); box('#3f7f8c', x + 18, y + 10, 6, 11, '#6aa9b3'); box('#5698a4', x + 5, y + 13, 14, 6, '#86c0c6'); R('#3f7f8c', x + 6, y + 19, 12, 2); box('#f2b632', x + 7, y + 8, 7, 6); legs(x + 1, y + 21, 22, 3); },
  clock(x, y, t) { disc(INK, x + 8, y + 8, 7); disc('#8a5a36', x + 8, y + 8, 6); disc('#f7ecd0', x + 8, y + 8, 4); R(INK, x + 8, y + 5, 1, 4); const a = -t / 60; R('#c9563c', x + 8 + Math.cos(a) * 3, y + 8 + Math.sin(a) * 3); },
  trunk(x, y) { box('#8a5a36', x, y + 4, 24, 12, '#b57f50'); R(INK, x, y + 8, 24, 1); R('#d9a83a', x + 3, y + 5, 2, 10); R('#d9a83a', x + 19, y + 5, 2, 10); box('#f6d77a', x + 10, y + 7, 4, 4); R('#4f8a97', x + 7, y + 12, 3, 2); },
  herbshelf(x, y) { box('#a8743f', x, y + 12, 32, 3, '#c89458'); [2, 12, 22].forEach((a, i) => { box(['#d9c9a6', '#4f7f8c', '#c9563c'][i], x + a, y + 7, 8, 6); R('#3f8f4f', x + a + 1, y + 4, 6, 3); R('#7cc07f', x + a + 2, y + 2 + i % 2, 2, 3); R('#7cc07f', x + a + 5, y + 3, 1, 2); }); },
  bookcase(x, y) { box('#7a4f30', x, y, 24, 32, '#a8743f'); [2, 12, 22].forEach((yy, r) => { R('#3d2a24', x + 2, y + yy, 20, 8); let a = 2; for (let i = 0; a < 19; i++) { const w = 2 + Math.floor(hash(i + r * 9) * 2), h = 5 + Math.floor(hash(i * 3 + r) * 3); R(['#c9563c', '#4f8a97', '#f2b632', '#58763f', '#e9e3d2', '#8a4fa3'][Math.floor(hash(i + r * 5) * 6)], x + a, y + yy + 8 - h, w, h); a += w + (hash(i + r) > .8 ? 2 : 0); } }); },
  record(x, y, t) { box('#8a5a36', x, y + 11, 24, 10, '#b57f50'); R(INK, x + 11, y + 12, 1, 8); legs(x + 1, y + 21, 22, 3); box('#c9563c', x + 2, y + 7, 17, 5, '#e58566'); R(INK, x + 4, y + 5, 12, 2); R(t % 16 < 8 ? '#f2b632' : '#8d86a0', x + 8, y + 5, 3, 1); R('#d9d4e0', x + 17, y + 3, 1, 4); const n = t % 60; if (n < 40) { R(INK, x + 19 + (n > 20 ? 1 : 0), y + 4 - n / 10, 1, 3); R(INK, x + 18 + (n > 20 ? 1 : 0), y + 6 - n / 10, 2, 1); } },
  stove(x, y, t) { R(INK, x + 9, y, 6, 9); R('#5b5f70', x + 10, y, 4, 9); box('#434656', x + 2, y + 8, 20, 21, '#6d7185'); R(INK, x, y + 8, 24, 2); box('#2a1a1a', x + 6, y + 14, 12, 9); const f = Math.floor(t / 6) % 3; R('#e5622d', x + 8, y + 18 - f % 2, 8, 4 + f % 2); R('#f7cf5e', x + 10 + f, y + 19, 3, 3); R('#d9a83a', x + 10, y + 25, 4, 1); legs(x + 3, y + 29, 18, 3); },
  bunk(x, y) { box('#7a4f30', x, y + 2, 4, 22); box('#7a4f30', x + 44, y + 9, 4, 15); box('#a8743f', x + 3, y + 16, 42, 5); box('#f3eee0', x + 4, y + 9, 10, 7, '#ffffff'); box('#6d78b8', x + 13, y + 9, 32, 9); for (let i = 0; i < 7; i++) for (let j = 0; j < 2; j++) R(['#e9c46a', '#c9563c', '#9fb0e0'][(i + j * 2) % 3], x + 15 + i * 4, y + 11 + j * 3, 3, 2); },
  moonflower(x, y, t) { pot(x + 4, y + 17, 8, '#4c5480'); R('#3f8f4f', x + 7, y + 8, 2, 9); R('#7cc07f', x + 4, y + 12, 3, 2); R('#7cc07f', x + 9, y + 10, 3, 2); const o = isNight() ? 5 : 3; disc(INK, x + 8, y + 6, o + 1); disc('#dfe0ff', x + 8, y + 6, o); disc('#f7e28a', x + 8, y + 6, 1); if (isNight() && t % 40 < 20) { R('#fff', x + 2, y + 1); R('#fff', x + 14, y + 3); } },
  banjo(x, y) { R(INK, x + 6, y, 4, 13); R('#a8743f', x + 7, y + 1, 2, 12); R('#f2b632', x + 5, y + 1); R('#f2b632', x + 10, y + 3); disc(INK, x + 8, y + 16, 7); disc('#8a5a36', x + 8, y + 16, 6); disc('#f7ecd0', x + 8, y + 16, 4); R('#8d86a0', x + 8, y + 4, 1, 16); R(INK, x + 6, y + 19, 5, 1); },
  telescope(x, y) { for (let i = 0; i < 18; i++) { R(INK, x + 3 + i, y + 11 - Math.floor(i / 2), 2, 6); } for (let i = 0; i < 17; i++) R(i > 12 ? '#f6d77a' : '#d9a83a', x + 4 + i, y + 12 - Math.floor(i / 2), 1, 4); for (let i = 0; i < 10; i++) { R(INK, x + 11 - i / 2, y + 14 + i); R(INK, x + 12 + i / 2, y + 14 + i); } R(INK, x + 11, y + 13, 2, 11); },
  binlid(x, y) { disc(INK, x + 8, y + 8, 7); disc('#8d95a8', x + 8, y + 8, 6); disc('#b9c0cf', x + 8, y + 8, 4); disc('#8d95a8', x + 8, y + 8, 3); R(INK, x + 5, y + 7, 7, 2); R('#eef1f7', x + 4, y + 3, 3, 1); },
};

function person(x, y, look, t, walking, flip) { // feet at y, 10 x 18
  const s = walking ? Math.floor(t / 5) % 2 : 0, b = walking ? s : (Math.floor(t / 30) % 2);
  R(INK, x + 2, y - 4, 2, 4 - s); R(INK, x + 6, y - 4, 2, 3 + s);
  box(look.shirt, x + 1, y - 11 + b, 8, 8 - b); box('#e8b48c', x + 1, y - 18 + b, 8, 8);
  R(look.hair, x + 1, y - 18 + b, 8, 3); R(look.hair, flip ? x + 7 : x + 1, y - 16 + b, 2, 4);
  const e = flip ? 2 : 5; if (t % 100 > 4) { R(INK, x + e, y - 14 + b); R(INK, x + e + 2, y - 14 + b); }
  if (look.hat) { R(INK, x - 1, y - 17 + b, 12, 1); box(look.hat, x + 1, y - 21 + b, 8, 5); }
}
function raccoon(x, y, t, walking) {
  const s = walking ? Math.floor(t / 4) % 2 : 0;
  for (let i = 0; i < 7; i++) R(i % 2 ? '#3d3a48' : '#a9a7b5', x - 6 + i, y - 8 - (i < 3 ? 2 - i : 0), 1, 4);
  box('#8b8998', x, y - 9, 11, 7); R(INK, x + 2, y - 2, 2, 2 - s); R(INK, x + 7, y - 2, 2, 1 + s);
  box('#a9a7b5', x + 7, y - 13, 9, 8); R(INK, x + 7, y - 15, 2, 2); R(INK, x + 14, y - 15, 2, 2);
  R('#3d3a48', x + 8, y - 10, 7, 2); R('#fff', x + 10, y - 10); R('#fff', x + 13, y - 10); R(INK, x + 12, y - 7, 2, 1);
}

/* ---------- sky and landscapes ---------- */
const hourNow = () => window.DEBUG_HOUR ?? (new Date().getHours() + new Date().getMinutes() / 60);
const isNight = () => hourNow() >= 20.5 || hourNow() < 5.5;
const phase = () => { const h = hourNow(); return isNight() ? 'night' : h < 8 ? 'dawn' : h < 17 ? 'day' : 'dusk'; };
const SKY = { night: ['#191a3a', '#20234a', '#2b2f5c', '#3a3d6d'], dawn: ['#7fa6c9', '#b9bfd0', '#f0c9b8', '#f7dfb0'], day: ['#6fb3d6', '#8cc5de', '#aed8e4', '#d3eae4'], dusk: ['#5a4a86', '#a3598a', '#e07f6a', '#f5b765'] };
function sky(W, hor, t) {
  const p = SKY[phase()], b = Math.ceil(hor / 4);
  p.forEach((c, i) => { R(c, 0, i * b, W, b + 1); if (i) for (let x = 0; x < W; x += 2) R(p[i - 1], x, i * b); });
  const h = hourNow();
  if (isNight()) { for (let i = 0; i < 34; i++) if ((t + i * 13) % 160 > 12) R(i % 5 ? '#aeb4e0' : '#ffffff', hash(i) * W, hash(i + 50) * hor * .8); disc('#f3ecc6', W - 34, 20, 8); disc(p[0], W - 30, 18, 7); }
  else { const f = (h - 5.5) / 15; disc(phase() == 'day' ? '#fff3b8' : '#ffe39a', 16 + f * (W - 32), hor - 10 - Math.sin(f * Math.PI) * (hor - 26), 7); }
  for (let i = 0; i < 4; i++) { const x = ((i * 71 + t * .03 * (1 + i % 2)) % (W + 50)) - 40, y = 12 + hash(i + 7) * hor * .4, c = isNight() ? '#3d416f' : phase() == 'day' ? '#f4faf7' : '#fbe3d4'; R(c, x, y, 28, 3); R(c, x + 5, y - 3, 14, 3); R(c, x + 9, y - 5, 6, 2); }
}
const GROUND = { pickle: ['#8fa86a', '#7c955a'], dust: ['#d9a066', '#c98d55'], maple: ['#b58a45', '#a37a3a'] };
function mapleTree(x, y, s, k) { R('#5b3a2a', x - 1, y - s, 3, s); const c = ['#d8612f', '#e08a34', '#c4432e'][k % 3]; disc(INK, x, y - s - 5, 9); disc(c, x, y - s - 5, 8); R('#f2b356', x - 4, y - s - 10, 4, 1); R('#f2b356', x - 5, y - s - 9, 2, 2); R('#f2b356', x + 2, y - s - 5, 2, 1); }
function hut(x, y, w, h, wall, roof, lit) {
  box(wall, x, y - h, w, h); for (let i = 0; i < 8; i++) R(i == 7 ? INK : roof, x - 3 + i * 0, y - h - i, w + 6 - 0, 1); for (let i = 0; i < 8; i++) { R(INK, x - 3 + i, y - h - i, 1, 1); R(INK, x + w + 2 - i, y - h - i, 1, 1); }
  box('#5b3a2a', x + w - 11, y - 13, 7, 13); LIGHTS.push([x + 4, y - h + 6, 7, 7]); box('#9cc4cf', x + 3, y - h + 5, 9, 9);
}
let LIGHTS = [];
function land(reg, W, hor, gy, sc, t) { // far + mid layers, scrolling by sc
  if (reg == 'pickle') {
    R('#3f7f98', 0, hor - 14, W, gy - hor + 14); R('#8fc3d0', 0, hor - 14, W, 1);
    for (let i = 0; i < 26; i++) R('#74aebf', ((hash(i) * 300 - sc * .1 + Math.sin(t / 30 + i) * 2) % 300 + 300) % 300, hor - 11 + hash(i + 9) * 18, 5, 1);
    for (let i = -1; i < 4; i++) { const x = i * 140 - (sc * .12 % 140); R('#5f7f86', x + 20, hor - 18, 46, 4); R('#6f9188', x + 28, hor - 22, 26, 4); }
  } else if (reg == 'dust') {
    for (let i = -1; i < 5; i++) { const k = i + Math.floor(sc * .12 / 84), x = i * 84 - (sc * .12 % 84), h = 16 + hash(k) * 18, w = 34 + hash(k + 3) * 22; R('#b5654a', x, hor - h, w, h); R('#cf8060', x, hor - h, w, 3); R('#a3553f', x, hor - h * .5, w, 2); R('#b5654a', x - 6, hor - h * .4, w + 12, h * .4 + 1); }
    R('#e0ad74', 0, hor, W, gy - hor);
  } else {
    for (let x = 0; x < W; x++) { const a = x + sc * .1, h = 14 + Math.sin(a / 31) * 7 + Math.sin(a / 13) * 2; R('#a85f3c', x, hor - h, 1, h + 1); }
    for (let x = 0; x < W; x++) { const a = x + sc * .22, h = 6 + Math.sin(a / 23 + 2) * 4 + (hash(Math.floor(a / 4)) * 4); R('#8a4a34', x, hor - h, 1, h + 1); }
    R('#c08f48', 0, hor, W, gy - hor);
  }
}
function roadside(reg, W, gy, sc) {
  for (let i = -1; i < W / 46 + 2; i++) {
    const k = i + Math.floor(sc * .6 / 46), x = i * 46 - (sc * .6 % 46) + hash(k) * 18, r = hash(k + 77);
    if (reg == 'pickle') { if (r < .55) { R('#6b5444', x, gy - 12, 3, 12); R('#6b5444', x + 22, gy - 12, 3, 12); R('#d6b27a', x + 3, gy - 9, 19, 1); } else { disc('#5f7f4a', x + 6, gy - 3, 5); disc('#7c9a5a', x + 13, gy - 2, 4); } }
    else if (reg == 'dust') { if (r < .5) { box('#4f8a55', x, gy - 22, 6, 23); box('#4f8a55', x - 5, gy - 15, 4, 7); R('#4f8a55', x - 3, gy - 11, 4, 2); } else if (r < .8) { box('#a3654a', x, gy - 6, 13, 7, '#cf8060'); } else { R('#6b5444', x, gy - 16, 2, 16); box('#f0dcb0', x - 6, gy - 22, 15, 8); } }
    else mapleTree(x, gy, 10 + r * 8, k & 7);
  }
}
function townSet(reg, cx, gy, t) {
  if (reg == 'pickle') {
    box('#ece6d8', cx - 82, gy - 62, 13, 62); R('#c9563c', cx - 81, gy - 48, 11, 9); R('#c9563c', cx - 81, gy - 28, 11, 9); box('#f7cf5e', cx - 81, gy - 70, 11, 9); R(INK, cx - 83, gy - 73, 15, 3); LIGHTS.push([cx - 79, gy - 68, 7, 5]);
    hut(cx - 60, gy, 34, 24, '#7fa9ad', '#3f5f73'); hut(cx + 34, gy, 38, 26, '#d9b27a', '#a8482a'); box('#8fa33a', cx + 78, gy - 16, 10, 16, '#c0cf7a'); R('#d9d4c8', cx + 77, gy - 18, 12, 3);
  } else if (reg == 'dust') {
    hut(cx - 78, gy, 42, 24, '#e0c9a0', '#8f5a48'); box('#c9563c', cx + 46, gy - 24, 11, 24, '#e58566'); disc('#f7ecd0', cx + 51, gy - 28, 4); R(INK, cx + 74, gy - 58, 3, 58);
    box('#33294a', cx + 58, gy - 64, 35, 16); const c = t % 90 < 5 ? '#7a3f5e' : '#ff6fa0'; ctx.fillStyle = c; ctx.font = '14px Jersey'; ctx.textBaseline = 'middle'; ctx.fillText('GAS?', cx + 63, gy - 56); LIGHTS.push([cx + 60, gy - 62, 31, 12]);
    box('#4f8a55', cx - 26, gy - 30, 7, 30); box('#4f8a55', cx - 20, gy - 22, 6, 9);
  } else {
    mapleTree(cx - 88, gy, 22, 0); hut(cx - 74, gy, 38, 25, '#a8743f', '#5b3a2a'); mapleTree(cx - 26, gy, 18, 1); hut(cx + 30, gy, 36, 28, '#c89a68', '#7a3a2a'); mapleTree(cx + 82, gy, 20, 2);
    for (let i = 0; i < 9; i++) { const f = (t * .3 + hash(i) * 90) % 90; R(['#d8612f', '#f2b356'][i % 2], cx - 95 + hash(i + 4) * 190 + Math.sin(f / 8 + i) * 5, gy - 60 + f * .7, 2, 1); }
  }
}
function rv(x, y, t, moving, paint, st, hasRider, look) { // wheels touch y; 88 wide, cab on the right
  const b = moving ? (Math.floor(t / 7) % 2) : 0, [, main, trim] = paint, Y = y - 46 - b;
  R('rgba(20,16,40,.3)', x + 2, y - 1, 88, 3);
  box('#8a6340', x + 10, Y - 6, 24, 7, '#b98a59'); R('#4f8a97', x + 14, Y - 4, 7, 4); R(INK, x + 6, Y - 1, 44, 1);
  if (st.plant > 1) { disc('#3f8f4f', x + 41, Y - 3, 3); R('#7cc07f', x + 40, Y - 5, 2, 1); }
  box(main, x, Y, 66, 40); box(main, x + 60, Y + 13, 27, 27); R(main, x + 58, Y + 14, 6, 25); box(main, x + 58, Y, 18, 14); R(main, x + 56, Y + 1, 6, 12);
  R('rgba(255,255,255,.35)', x + 1, Y + 1, 74, 2); R(trim, x + 1, Y + 25, 85, 5); R('rgba(255,255,255,.3)', x + 1, Y + 25, 85, 1);
  box('#9cc4cf', x + 6, Y + 8, 18, 13); box('#9cc4cf', x + 30, Y + 8, 12, 13); LIGHTS.push([x + 7, Y + 9, 16, 11], [x + 31, Y + 9, 10, 11]);
  R(trim, x + 7, Y + 9, 3, 6); R(trim, x + 20, Y + 9, 3, 6);
  if (hasRider) { if (hasRider.raccoon) { R('#a9a7b5', x + 11, Y + 14, 8, 6); R('#3d3a48', x + 12, Y + 16, 6, 2); R('#fff', x + 13, Y + 16); R('#fff', x + 16, Y + 16); } else { R('#e8b48c', x + 12, Y + 13, 6, 7); R(hasRider.look.hair, x + 12, Y + 12, 6, 3); R(INK, x + 14, Y + 16); R(INK, x + 16, Y + 16); } }
  box('rgba(255,255,255,.0)', x + 46, Y + 9, 1, 1); box(main, x + 46, Y + 8, 12, 31); box('#9cc4cf', x + 49, Y + 11, 6, 8); R(trim, x + 47, Y + 25, 10, 5); R('#f7ecd0', x + 48, Y + 22, 2, 1);
  box('#9cc4cf', x + 67, Y + 15, 15, 10); if (moving) { R('#e8b48c', x + 71, Y + 18, 6, 6); R(look.hair, x + 71, Y + 16, 6, 3); R(INK, x + 75, Y + 20); }
  R('#fff3b8', x + 84, Y + 31, 3, 4); R('#8d95a8', x + 82, Y + 38, 7, 3); R('#8d95a8', x - 1, Y + 38, 6, 3); R('#c9563c', x, Y + 32, 2, 4);
  [16, 70].forEach(a => { disc(INK, x + a, y - 6, 6); disc('#8d95a8', x + a, y - 6, 3); const r = moving ? t / 4 : 0; R(INK, x + a + Math.cos(r) * 2, y - 6 + Math.sin(r) * 2); R(INK, x + a - Math.cos(r) * 2, y - 6 - Math.sin(r) * 2); });
}
