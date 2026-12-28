// Odd Cup, version four: shaken. One man at the bar. The way you shake the drink is what you say to him.
const el = i => document.getElementById(i), cv = el('c'), sayEl = el('say'), hintEl = el('hint'), cardEl = el('card'), KEY = 'odd-cup-v4', sin = Math.sin;
let S; try { S = JSON.parse(localStorage.getItem(KEY)); } catch { } S ||= { nights: 0, ends: [], last: null };
const save = () => { try { localStorage.setItem(KEY, JSON.stringify(S)); } catch { } };
let W, H, SC, D, CY, CX, T = 0;
function fit() { D = devicePixelRatio || 1; const w = innerWidth * D, h = innerHeight * D; SC = Math.max(1, Math.floor(Math.min(w / 168, h / 330))); W = Math.ceil(w / SC); H = Math.ceil(h / SC); cv.width = W; cv.height = H; cv.style.width = W * SC / D + 'px'; cv.style.height = H * SC / D + 'px'; ctx = cv.getContext('2d'); ctx.imageSmoothingEnabled = false; CY = H - Math.min(150, Math.round(H * .34)); CX = Math.round(W / 2); }

/* ---------- the night ---------- */
let mode, m = 0, round = 0, lines = [], li = 0, after, style = null, how = [], sx = 0, sy = 0, vx = 0, vy = 0, bits = [], jolt = 0, cat = { face: 'calm', act: '' }, liveAt = 0, liveN = 0, heldAt = 0;
const phone = window.Phone, set = k => { mode = k; m = 0; }, acts = k => (cat.act || '').split(' ').includes(k);
function begin() { round = 0; how = []; cardEl.hidden = true; const v = HELLO[S.last] && S.nights ? S.last : 'first'; Snd.mood(''); cat = { face: 'calm', act: '' }; set('enter'); lines = [...HELLO[v], [ASK[0][S.nights % 3], 'calm', acts0(v)]]; after = shakeTime; }
const acts0 = v => v == 'side' ? 'two' : '';
function line() { const [t, face, act = ''] = lines[li], st = t[0] == '>', txt = st ? t.slice(1) : t; cat = { face, act, at: T }; sayEl.textContent = txt; sayEl.className = st ? 'street' : ''; sayEl.hidden = false; set('talk'); const loud = txt == txt.toUpperCase() && /[A-Z]{3}/.test(txt);
  if (st) Snd.street(); else if (txt != '...') Snd.talk(loud); if (loud) jolt = 6; Snd.purr(acts('purr')); if (acts('meow')) Snd.meow(); if (acts('zoom')) Snd.zoom(); if (acts('push')) setTimeout(() => { Snd.crash(); jolt = 7; for (let i = 0; i < 26; i++) bits.push({ x: CX + 62, y: CY - 3, vx: (Math.random() - .4) * 5, vy: -2 - Math.random() * 5, c: i % 3 ? '#dff4f4' : '#ffffff', n: 60 + Math.random() * 40, r: 1 + i % 3 }); }, 620); }
function shakeTime() { set('shake'); Snd.purr(0); sayEl.hidden = true; style = null; liveAt = 0; liveN = 0; heldAt = 0; iceIn(); Snd.lid(); Snd.mood('shake'); cat = { face: 'calm', act: '' }; hintEl.hidden = false; hintEl.textContent = phone ? 'Shake your phone. Any way you like.' : 'Shake it with your finger. Any way you like.'; try { phone?.motion(true); } catch { }
  Shake.start({ hit: (v, side) => { Snd.rattle(v, side); jolt = Math.max(jolt, v * 3); try { phone?.buzz(12); } catch { } for (let i = 0; i < 3; i++) bits.push({ x: CX + sx, y: H - 160 + sy, vx: (Math.random() - .5) * 4, vy: -2 - Math.random() * 3, c: '#e8f8ff', n: 18 }); }, done: poured }); }
function poured(k) { style = k; how.push(k); Shake.stop(); Snd.slosh(0); try { phone?.motion(false); } catch { } hintEl.hidden = true; sayEl.hidden = true; if (k == 'boom') { set('boom'); Snd.boom(); try { phone?.buzz(260); } catch { } jolt = 16; for (let i = 0; i < 110; i++) { const a = Math.random() * 6.3, v = 2 + Math.random() * 8; bits.push({ x: CX, y: CY + 20, vx: Math.cos(a) * v, vy: Math.sin(a) * v - 4, c: pickC('boom', i), n: 40 + Math.random() * 30, r: 2 + i % 3 }); } } else { set('pour'); Snd.pour(); } Snd.mood(k == 'swirl' || k == 'still' ? 'soft' : ''); }
function react() { lines = TELL[round][style].slice(); li = 0; round++; if (round < 3) lines.push([ASK[round][S.nights % 3], round == 2 ? 'sad' : 'calm']); after = round < 3 ? shakeTime : finish; line(); }
function finish() { const e = style; Snd.purr(0); S.nights++; S.last = e; if (!S.ends.includes(e)) S.ends.push(e); save(); sayEl.hidden = true; const [a, b] = ENDS[e]; cardEl.children[0].textContent = a; cardEl.children[1].textContent = b; cardEl.hidden = false; set('end'); Snd.end(); }
const HUE = { up: ['#ff5a4a', '#ffb05a'], side: ['#f2b632', '#ffe9a0'], swirl: ['#5a8ae8', '#a8d8ff'], still: ['#c9b8d8', '#e8def0'], boom: ['#ff5a4a', '#ffe08a'] }, pickC = (k, i) => HUE[k][i % 2];
function step() {
  T++; m++; jolt *= .82; Shake.tick(1 / 30);
  if (mode == 'enter' && m > 34) { li = 0; line(); }
  if (mode == 'shake') { iceStep(); const q = Shake.q, k = Shake.kind(), hot = q.hot > 3.4, secs = (performance.now() - q.t0) / 1000; Snd.slosh(Math.min(1, q.m / 7)); if (hot && T % 9 == 0) Snd.creak(Math.min(1, (q.hot - 3.4) / 2.6));
    const key = hot ? 'hot' : k; cat.face = hot ? 'wide' : k == 'up' ? 'wide' : k == 'side' ? 'follow' : k == 'swirl' ? 'dizzy' : secs > 5 ? 'stare' : 'calm'; if (q.mv > .2) hintEl.hidden = true;
    if (T > liveAt && (q.mv > .7 || secs > 5 && k == 'still')) { const L = LIVE[key]; sayEl.className = ''; sayEl.textContent = L[key == 'hot' ? Math.min(2, Math.floor((q.hot - 3.4) / .85)) : liveN++ % 3]; sayEl.hidden = false; Snd.talk(hot || k == 'up'); liveAt = T + (hot ? 24 : 80); }
    if (secs > 14 && k == 'still' && mode == 'shake') poured('still'); }
  if (mode == 'pour' && m == 44) Snd.slide(); if (mode == 'pour' && m == 66) { set('drink'); Snd.gulp(); } if (mode == 'drink' && m == 34) react(); if (mode == 'boom' && m == 48) react();
  const ax = Math.max(-26, Math.min(26, Shake.ax * 1.7)), ay = Math.max(-22, Math.min(22, -Shake.ay * 1.7)); vx += (ax - sx) * .5; vy += (ay - sy) * .5; vx *= .55; vy *= .55; sx += vx; sy += vy;
  bits = bits.filter(b => { b.x += b.vx; b.y += b.vy; b.vy += .35; if (b.y > CY + 1 && b.y < CY + 9 && b.vy > 0 && b.r) { b.y = CY + 1; b.vy *= -.45; b.vx *= .7; } return --b.n > 0; });
}

/* ---------- the ice: real little bodies that fall, bounce and knock on the glass ---------- */
let ice = [], clinkAt = 0; const IW = 15, IT = -54, IB = -4, IR = 4; // the inside of the shaker, and half a cube
const iceIn = () => { ice = [0, 1, 2, 3].map(i => ({ x: -9 + i * 6 + Math.random() * 3, y: -16 - i * 10 - Math.random() * 4, vx: Math.random() * 2 - 1, vy: 0, a: i })); };
function iceStep() {
  const fx = -(Shake.gx + Shake.ax * 1.6) * .05, fy = (Math.max(3, Shake.gy) + Shake.ay * 1.6) * .05; let knock = 0;
  for (let n = 0; n < 3; n++) { ice.forEach(c => { c.vx = (c.vx + fx / 1.5) * .985; c.vy = (c.vy + fy / 1.5) * .985; const v = Math.hypot(c.vx, c.vy); if (v > 5) { c.vx *= 5 / v; c.vy *= 5 / v; } c.x += c.vx; c.y += c.vy; c.a += c.vx * .05;
      if (Math.abs(c.x) > IW - IR) { c.x = Math.sign(c.x) * (IW - IR); knock = Math.max(knock, Math.abs(c.vx)); c.vx *= -.6; } if (c.y > IB - IR) { c.y = IB - IR; knock = Math.max(knock, Math.abs(c.vy)); c.vy *= -.5; c.vx *= .9; } if (c.y < IT + IR) { c.y = IT + IR; knock = Math.max(knock, Math.abs(c.vy)); c.vy *= -.6; } });
    for (let i = 0; i < ice.length; i++) for (let j = 0; j < i; j++) { const a = ice[i], b = ice[j], dx = a.x - b.x || .01, dy = a.y - b.y, d = Math.hypot(dx, dy); if (d >= IR * 2.1) continue; const nx = dx / d, ny = dy / d, o = (IR * 2.1 - d) / 2, rv = (a.vx - b.vx) * nx + (a.vy - b.vy) * ny; a.x += nx * o; a.y += ny * o; b.x -= nx * o; b.y -= ny * o; if (rv < 0) { const p = -rv * .8; a.vx += nx * p; a.vy += ny * p; b.vx -= nx * p; b.vy -= ny * p; knock = Math.max(knock, -rv * .8); } } }
  ice.forEach(c => { c.x = Math.max(IR - IW, Math.min(IW - IR, c.x)); c.y = Math.max(IT + IR, Math.min(IB - IR, c.y)); }); if (knock > 1.1 && T - clinkAt > 1) { clinkAt = T; Snd.clink(Math.min(1, knock / 4)); }
}

/* ---------- the man (he is a man) ---------- */
const O = '#e0953a', OD = '#b8702a', CR = '#fff0d8';
function catPic(f, talk, blink, a) { // 60 by 72
  const bare = a.includes('bare'), wet = a.includes('wet'), fl = a.includes('fluff'), lk = f == 'side' ? 2 : f == 'fl' ? -2 : f == 'fr' ? 2 : 0; if (lk && f != 'side') f = 'calm';
  return sprite(['cat', f, talk, blink, a, lk].join('|'), 64, 76, () => {
    const c = wet ? '#c27a34' : O, d = wet ? '#965a26' : OD;
    rbox('#c9a872', 9, 46, 46, 34, 5); R('#a8864e', 31, 52, 1, 24); R('#e8cc98', 15, 47, 12, 3); R('#e8cc98', 37, 47, 12, 3); for (let i = 0; i < 9; i++) { R('#e8cc98', 20 + i, 49 + i, 5, 2); R('#e8cc98', 39 - i, 49 + i, 5, 2); } R('#ffffff', 28, 48, 8, 6); R('#a8485a', 30, 49, 4, 3); R('#a8485a', 31, 52, 2, 9); [62, 69].forEach(y => { R(INK, 35, y, 3, 3); }); R('#a8864e', 14, 58, 1, 18); R('#a8864e', 49, 58, 1, 18); // coat, shirt, tie
    if (fl) for (let i = 0; i < 9; i++) { R(INK, 6 + i % 2, 18 + i * 3, 4, 3); R(INK, 54 - i % 2, 18 + i * 3, 4, 3); R(c, 7 + i % 2, 18 + i * 3, 4, 2); R(c, 53 - i % 2, 18 + i * 3, 4, 2); }
    [[12, 1], [41, -1]].forEach(([x, s]) => { for (let i = 0; i < 13; i++) { const w = 3 + i * .8 | 0, X = s > 0 ? x : x + 11 - w; R(INK, X - 1, 3 + i, w + 2, 1); R(c, X, 3 + i, w, 1); if (i > 3 && w > 5) R('#f0a090', X + 2, 3 + i, w - 5, 1); } R(INK, s > 0 ? x : x + 8, 2, 3, 1); });
    rbox(c, 9, 13, 46, 35, 9); [24, 31, 38].forEach((x, i) => R(d, x, 15, 3, i == 1 ? 9 : 6)); [[10, 32], [10, 37], [48, 32], [48, 37]].forEach(([x, y]) => R(d, x, y, 6, 2)); rbox(CR, 20, 33, 24, 13, 5); R(CR, 24, 32, 16, 3);
    const eye = (x, s) => { const Y = 24, g = '#a8d04a'; if (blink || f == 'shut') { R(INK, x, Y + 4, 9, 2); return; } if (f == 'happy' || f == 'love') { R(INK, x, Y + 4, 2, 2); R(INK, x + 1, Y + 2, 2, 2); R(INK, x + 3, Y + 1, 3, 2); R(INK, x + 6, Y + 2, 2, 2); R(INK, x + 7, Y + 4, 2, 2); return; } R(INK, x, Y - 1, 9, 10); R(INK, x - 1, Y + 1, 11, 6);
      if (f == 'wide') { R('#ffffff', x, Y, 9, 8); R(INK, x + 2, Y + 1, 5, 6); R('#ffffff', x + 2, Y + 1, 2, 2); } else if (f == 'dizzy') { R('#ffffff', x, Y, 9, 8); R(INK, x + 2, Y + 2, 5, 1); R(INK, x + 6, Y + 2, 1, 4); R(INK, x + 2, Y + 5, 5, 1); R(INK, x + 2, Y + 4, 1, 2); R(INK, x + 4, Y + 4, 1, 1); } else { R(g, x, Y, 9, 8); const w = f == 'stare' ? 1 : f == 'sad' ? 5 : 3; R(INK, x + 4 - (w >> 1) + lk, Y, w, 8); R('#ffffff', x + 2 + lk, Y + 1, 2, 2); if (f == 'calm' || f == 'proud' || f == 'side') { const n = f == 'proud' ? 4 : 2; R(c, x - 1, Y - 1, 11, n); R(INK, x - 1, Y - 2 + n, 11, 1); } if (f == 'cross') for (let i = 0; i < 9; i++) { const n = Math.round((s > 0 ? i : 8 - i) * .5); R(c, x + i, Y - 1, 1, n + 1); R(INK, x + i, Y + n, 1, 2); } if (f == 'sad') for (let i = 0; i < 9; i++) { const n = Math.round((s > 0 ? 8 - i : i) * .4); R(c, x + i, Y - 1, 1, n + 1); R(INK, x + i, Y + n - 1, 1, 1); } } };
    eye(16, 1); eye(39, -1); if (f == 'love' || f == 'happy') { R('#f08a80', 13, 33, 6, 3); R('#f08a80', 45, 33, 6, 3); }
    R('#e0707a', 29, 33, 6, 3); R('#e0707a', 31, 36, 2, 1); R('#ffffff', 1, 34, 14, 1); R('#ffffff', 3, 38, 12, 1); R('#ffffff', 49, 34, 14, 1); R('#ffffff', 49, 38, 12, 1);
    if (talk) { rbox('#8a2f40', 27, 38, 10, 7, 2); R('#f08a90', 29, 42, 6, 2); R('#ffffff', 28, 39, 2, 2); R('#ffffff', 34, 39, 2, 2); } else if (f == 'cross' || f == 'sad') { R(INK, 29, 41, 6, 1); R(INK, 27, 42, 2, 1); R(INK, 35, 42, 2, 1); } else { R(INK, 31, 37, 2, 3); R(INK, 27, 40, 4, 1); R(INK, 33, 40, 4, 1); R(INK, 26, 39); R(INK, 37, 39); }
    if (!wet) { R(INK, 21, 37, 9, 3); R(INK, 34, 37, 9, 3); R(INK, 19, 35, 4, 3); R(INK, 41, 35, 4, 3); R('#5a4a48', 22, 37, 7, 1); R('#5a4a48', 35, 37, 7, 1); } else { R(INK, 40, 40, 3, 8); R(INK, 37, 38, 5, 3); [14, 22, 48].forEach((x, i) => { R('#8ad0f0', x, 44 + i * 6, 2, 4); }); for (let i = 0; i < 6; i++) R(d, 14 + i * 7, 13, 3, 7); } // the mustache is his own. He says.
    if (!bare) { rbox('#5a4a72', 14, 0, 34, 15, 3); R('#7a68a0', 17, 2, 14, 2); R('#cf5743', 15, 10, 32, 3); rbox('#5a4a72', 5, 13, 54, 5, 2); R('#7a68a0', 9, 14, 24, 1); R(INK, 43, 2, 8, 1); for (let i = 0; i < 9; i++) { R(c, 45, 3 + i, 1 + i * .7 | 0, 1); } }
  });
}
function tail(x, y, scarf, n = 0) { for (let i = 0; i < 46; i++) { const X = x - i * .55 - sin(T / 14 + i / 11 + n) * i * .35, Y = y - i; R(INK, X - 1, Y, 10, 1); R(scarf ? i % 10 < 5 ? '#cf3a4a' : '#ffe9ae' : i % 11 < 7 ? O : OD, X, Y, 8, 1); } }
function drawCat() {
  let x = CX, y = CY + 4, rot = 0, a = cat.act || '', f = cat.face, z = 2, t = T - (cat.at || 0); if (mode == 'end') a = lines[lines.length - 1][2] || '';
  if (mode == 'enter') { x = CX + (1 - Math.min(1, m / 28)) * (W / 2 + 70); y -= Math.abs(sin(m / 3)) * 5; }
  if (mode == 'boom' && m > 3) { a = 'wet' + (round == 2 ? ' bare' : ''); f = 'stare'; }
  if (mode == 'shake') { const k = Shake.kind(), q = Shake.q; if (k == 'up') { y += 5 + Math.random() * 2; } if (k == 'side') { f = sx < -3 ? 'fl' : sx > 3 ? 'fr' : 'calm'; x += sx * .5; } if (k == 'swirl') { rot = sin(T / 9) * .07; x += sin(T / 9) * 6; } if (q.hot > 3.4) y += 22; }
  if (a.includes('zoom')) { const p = t / 7; if (t < 88) { x = CX + sin(p) * (W * .75); y -= Math.abs(sin(t / 2)) * 8; } }
  if (a.includes('fluff') && t < 14) y -= sin(t / 14 * 3.14) * 16; if (a.includes('stare')) y += 0;
  const up = a.includes('lamp'); if (up) { y = 170 + (H > 420 ? 16 : 0); rot = sin(T / 26) * .06; }
  const talking = mode == 'talk' && sayEl.className != 'street' && sayEl.textContent != '...' && t < Math.min(60, sayEl.textContent.length * 1.5) && t % 8 < 4, P = catPic(f == 'follow' ? 'calm' : f, talking, T % 130 < 4, a);
  if (!up) { tail(x - 34, y - 8, false); if (a.includes('two')) tail(x - 40, y - 4, true, 2); if (a.includes('tail') && t < 40) tail(x - 30, y - 14, false, 1); }
  ctx.save(); ctx.translate(Math.round(x), Math.round(y)); if (rot) ctx.rotate(rot); if (a.includes('purr')) ctx.translate(T % 2, 0); ctx.drawImage(P, -32 * z, -76 * z + 0, 64 * z, 76 * z); ctx.restore();
  if (a.includes('purr') || f == 'love') for (let i = 0; i < 3; i++) { const k = (T + i * 22) % 66, X = Math.round(x + 40 + i * 9 + sin(k / 8) * 4), Y = Math.round(y - 90 - k); R('#ff7a9a', X, Y, 3, 3); R('#ff7a9a', X + 4, Y, 3, 3); R('#ff7a9a', X, Y + 2, 7, 2); R('#ff7a9a', X + 2, Y + 4, 3, 2); }
  return [x, y];
}

/* ---------- the bar ---------- */
function win() { // the street, the rain, and Margaret's car
  const x = 10, w = Math.min(70, Math.round(W * .36)), y = 66, h = 76, a = cat.act || ''; rbox('#6a4632', x - 4, y - 4, w + 8, h + 8, 1); R('#1c2048', x, y, w, h); R('#2a3068', x, y + 30, w, h - 30);
  ctx.save(); ctx.beginPath(); ctx.rect(x, y, w, h); ctx.clip(); [[0, 34, 18], [16, 22, 16], [34, 40, 20], [52, 28, 20]].forEach(([b, t, q], i) => { R('#151838', x + b, y + t, q, h); for (let r = 0; r < 4; r++) for (let c = 0; c < 2; c++) if (hash(i * 9 + r * 3 + c) > .45) R('#f2c860', x + b + 4 + c * 7, y + t + 5 + r * 8, 3, 4); });
  R('#3a3a58', x, y + h - 10, w, 10); if (round >= 2 || mode == 'end') { const X = x + 14, Y = y + h - 22; rbox('#c04a5a', X, Y + 5, 42, 12, 2); rbox('#c04a5a', X + 9, Y - 3, 22, 10, 2); R('#ffe9ae', X + 12, Y - 1, 7, 6); R('#ffe9ae', X + 21, Y - 1, 7, 6); R(INK, X + 6, Y + 14, 8, 6); R(INK, X + 28, Y + 14, 8, 6); R('#ffe9ae', X + 39, Y + 8, 3, 3); R('#8a6a9a', X + 22, Y, 4, 5);
    if (a.includes('ducks')) [0, 1, 2].forEach(i => { const q = Math.round(sin(T / 8 + i * 2)); disc('#f2d23a', X + 10 + i * 10, Y - 9 - i * 0 + q, 4); R('#f28a2a', X + 14 + i * 10, Y - 9 + q, 3, 2); R(INK, X + 11 + i * 10, Y - 11 + q, 1, 2); }); }
  for (let i = 0; i < 16; i++) { const k = (T * 3 + hash(i) * 90) % 90; R('#6a80c0', x + hash(i + 40) * w, y + k - 8, 1, 6); } ctx.restore(); R('#6a4632', x + (w >> 1) - 1, y, 3, h); R('#6a4632', x, y + 34, w, 2);
}
function shaker(x, y, k, hot) { // a glass one, so that you can see what you are doing
  const w = 34, h = 58, live = mode == 'shake' ? Shake.q.m : 0, g = Math.max(-7, Math.min(7, sx * .5 - Shake.gx * .5)), b = hot ? 2 + sin(T * 1.7) * 2 * hot + hot * 5 : 0; ctx.save(); ctx.translate(Math.round(x), Math.round(y)); if (sx) ctx.rotate(Math.max(-.35, Math.min(.35, sx * .012)));
  const X = -w / 2 - b / 2, ww = Math.round(w + b); rbox('#dff4f4', X, -h, ww, h, 3); const [c1, c2] = HUE[k == 'still' ? 'still' : hot ? 'boom' : k], top = 20 - Math.min(9, live * .5);
  for (let i = 0; i < ww - 4; i++) { const u = i - (ww - 4) / 2, wv = g * u / 17 + (k == 'swirl' ? sin(T / 4 + i / 5) * 2.5 : sin(T / 3 + i / 3) * Math.min(5, live * .35)), Y = Math.round(-h + top + wv); R(c1, X + 2 + i, Y, 1, -3 - Y); R(c2, X + 2 + i, Y, 1, 2); }
  ice.forEach(q => { const o = Math.round(sin(q.a * 3)); R('#8ac4e0', q.x - 4, q.y - 4, 8, 8); R('#f4feff', q.x - 4 + (o > 0), q.y - 4, 7, 7); R('#c8ecf4', q.x - 2 + o, q.y - 1, 4, 3); }); if (k == 'up' || hot) for (let i = 0; i < 9; i++) R(c2, X + 5 + hash(i) * (ww - 10), -6 - (T * 2 + hash(i + 5) * 40) % 32, 2, 2);
  R('#ffffff', X + 4, -h + 8, 2, 34); rbox('#c9cbd8', X - 1, -h - 12, ww + 2, 14, 3); R('#ffffff', X + 3, -h - 9, 10, 2); rbox('#a8aabc', -7, -h - 20 - (hot ? T % 2 * 2 : 0), 14, 10, 2); ctx.restore();
}
const glass = (x, y, c, fill) => { rbox('#dff4f4', x - 9, y - 24, 18, 24, 2); if (fill > 0) { const h = Math.round(18 * fill); R(c[0], x - 7, y - 3 - h, 14, h); R(c[1], x - 7, y - 3 - h, 14, 2); } R('#ffffff', x - 6, y - 20, 1, 14); };
const POLAX = i => W - 96 + i % 3 * 31 + (i > 2 ? 15 : 0), ORD = ['up', 'side', 'swirl', 'still', 'boom'];
function draw() {
  ctx.save(); if (jolt > .6) ctx.translate(Math.round((Math.random() - .5) * jolt), Math.round((Math.random() - .5) * jolt)); R('#4a2f4a', -20, -20, W + 40, H + 40); for (let i = 0; i < W; i += 16) R('#523654', i, 0, 8, CY); R('#3a2440', 0, CY - 34, W, 40); R('#6a4660', 0, CY - 35, W, 1);
  win(); ORD.forEach((e, i) => { const x = POLAX(i), y = 62 + (i > 2 ? 36 : 0), on = S.ends.includes(e); if (!on) { rbox('#40284a', x, y, 26, 31, 1); return; } rbox('#fff3dc', x, y, 26, 31, 1); R(mix(HUE[e][0], '#4a2f4a', .35), x + 2, y + 2, 22, 21); const p = catPic({ up: 'wide', side: 'sad', swirl: 'love', still: 'shut', boom: 'cross' }[e], false, false, { up: 'bare fluff', side: 'two', swirl: 'bare', still: 'bare', boom: 'wet bare' }[e]); ctx.drawImage(p, 6, 0, 52, 50, x + 2, y + 2, 22, 21); }); // one photo for each way the night can end
  const lx = CX, ly = 38; R(INK, lx - 1, -10, 2, ly); ctx.globalAlpha = .1 + sin(T / 40) * .01; ctx.fillStyle = '#ffd98a'; [1, .72].forEach(k => { ctx.beginPath(); ctx.moveTo(lx - 14, ly); ctx.lineTo(lx + 14, ly); ctx.lineTo(lx + 105 * k, CY + 6); ctx.lineTo(lx - 105 * k, CY + 6); ctx.fill(); }); ctx.globalAlpha = 1; for (let i = 0; i < 11; i++) R(i < 9 ? '#cf5743' : '#ffe9ae', lx - 6 - i * 1.6, ly - 11 + i, 12 + i * 3.2, 1);
  const lampCat = (cat.act || '').includes('lamp') && mode != 'boom'; if (!lampCat) drawCat();
  R(INK, -20, CY, W + 40, 1); R('#c4925a', -20, CY + 1, W + 40, 3); R('#a8743f', -20, CY + 4, W + 40, 8); R('#6a3f2e', -20, CY + 12, W + 40, H); R('#4f2d28', -20, CY + 12, W + 40, 3); for (let i = CX % 34; i < W; i += 34) R('#5a3428', i, CY + 15, 1, H);
  const rx = W - 40; rbox('#8a4a3a', rx, CY - 22, 34, 24, 3); R('#5a2f2a', rx + 4, CY - 17, 15, 14); for (let i = 0; i < 4; i++) R('#a8685a', rx + 5, CY - 16 + i * 3, 13, 1); disc(Snd.radio ? '#ffe08a' : '#5a4a48', rx + 26, CY - 14, 3); R('#ffe9ae', rx + 22, CY - 7, 8, 2); if (Snd.radio && Snd.ac) { const k = T % 50; if (k < 34) { R('#ffe08a', rx + 12 + sin(k / 5) * 3, CY - 30 - k * .6, 3, 3); R('#ffe08a', rx + 15 + sin(k / 5) * 3, CY - 38 - k * .6, 1, 9); } }
  if (lampCat) drawCat();
  const by = CY + 92 + (H - CY - 150) / 2, k = mode == 'shake' ? Shake.kind() : style || 'still';
  if (mode == 'shake') { ctx.save(); ctx.translate(CX + Math.round(sx * 1.3), H - 12 + Math.round(sy)); ctx.scale(2, 2); shaker(0, 0, k, Math.max(0, Math.min(1, (Shake.q.hot - 3.2) / 2.6))); ctx.restore(); if (Shake.q.m > 3) for (let i = 0; i < 3; i++) R('#ffe9ae', CX + sx * -.8 + (i - 1) * 40, H - 178 + sy * -.8, 3, 9); }
  if (mode == 'pour') { const q = Math.min(1, Math.max(0, (m - 8) / 28)), out = Math.max(0, Math.min(1, (m - 38) / 8)), go = Math.max(0, Math.min(1, (m - 44) / 14)), zz = 2 - go; ctx.save(); ctx.translate(CX + 14, by); ctx.scale(zz, zz); ctx.translate(-CX - 14, -by); glass(CX + 20, by - go * (by - CY - 6), HUE[k], q); ctx.save(); ctx.translate(CX - 26, by - 34 - out * 0); ctx.globalAlpha = 1 - out; const r = Math.min(1, m / 8) * 1.1; ctx.rotate(r); const ox = sx; sx = 0; shaker(0, 24, k, 0); sx = ox; ctx.restore(); if (m > 9 && m < 38) R(HUE[k][0], CX + 18, by - 44, 3, 40 - q * 14); ctx.restore(); }
  if (mode == 'drink') { const q = Math.min(1, m / 8), dn = Math.max(0, (m - 26) / 8); glass(CX + 20 - q * 16 + dn * 26, CY + 6 - (q - dn) * 50, HUE[k], 1 - Math.min(1, Math.max(0, (m - 8) / 16))); }
  if (mode == 'talk' && round && li < lines.length) { const t = T - cat.at, p = (cat.act || '').includes('push'); if (!p || t < 19) { const X = CX + 46 + (p ? Math.min(1, t / 14) * 18 : 0), Y = CY + 8 + (p && t > 14 ? (t - 14) ** 2 * 3 : 0); if (!pushed()) glass(Math.min(X, W - 50 + (p ? 20 : 0)), Y, HUE[k], 0); } if (p && t < 20) { rbox(O, CX + 20 + Math.min(1, t / 14) * 14, CY - 14, 16, 10, 4); } }
  bits.forEach(b => R(b.c, b.x, b.y, b.r || 2, b.r || 2)); ctx.restore(); place();
}
const pushed = () => lines.slice(0, li).some(l => (l[2] || '').includes('push'));
function place() { const s = SC / D; if (!sayEl.hidden) { const st = sayEl.className == 'street', hh = sayEl.offsetHeight, ww = sayEl.offsetWidth / 2 + 6, lamp = (cat.act || '').includes('lamp') && mode == 'talk'; let y = (CY - 156) * s; if (y - hh < 52) y = Math.max(hh + 52, y); if (lamp || (CY - 156) * s < hh + 30) y = (CY + 22) * s + hh; if (mode == 'shake' && Shake.q.hot > 3.4) y = Math.max(y, hh + 60); sayEl.style.left = Math.max(ww, Math.min(innerWidth - ww, (st ? 60 : CX) * s)) + 'px'; sayEl.style.top = y + 'px'; } if (!hintEl.hidden) hintEl.style.top = 62 * s + 'px'; if (!cardEl.hidden) cardEl.style.top = (CY + 18) * s + 'px'; }

/* ---------- hands ---------- */
let drag = null; const at = e => [e.clientX * D / SC, e.clientY * D / SC];
cv.addEventListener('pointerdown', e => { Snd.wake(); const [x, y] = at(e); if (x > W - 46 && y > CY - 30 && y < CY + 6 && mode != 'shake') { Snd.tune(); return; }
  if (mode == 'shake') { drag = { x: e.clientX, y: e.clientY, t: e.timeStamp, go: 0, down: performance.now() }; try { cv.setPointerCapture(e.pointerId); } catch { } return; }
  if (mode == 'talk' && m > 6) { li++; if (li < lines.length) line(); else after(); } else if (mode == 'end' && m > 40) begin(); });
cv.addEventListener('pointermove', e => { if (!drag || mode != 'shake') return; const dt = Math.max(4, e.timeStamp - drag.t), dx = e.clientX - drag.x, dy = e.clientY - drag.y; drag.x = e.clientX; drag.y = e.clientY; drag.t = e.timeStamp; drag.go += Math.hypot(dx, dy); if (drag.go > 10) Shake.linear(dx / dt * 7, -dy / dt * 7, 0, Math.min(.05, dt / 1000)); });
const up = () => { if (drag && drag.go < 10 && mode == 'shake' && performance.now() - Shake.q.t0 > 700) poured(Shake.kind()); drag = null; }; cv.addEventListener('pointerup', up); cv.addEventListener('pointercancel', () => { drag = null; }); // a plain tap on the shaker: just hand it over
addEventListener('resize', fit); window.onHide = () => { save(); Snd.sleep(); try { phone?.motion(false); } catch { } }; window.onShow = () => { if (Snd.ac) Snd.wake(); if (mode == 'shake') shakeTime(); }; document.addEventListener('visibilitychange', () => document.hidden ? onHide() : onShow());
let last = 0; function loop(now) { requestAnimationFrame(loop); if (now - last < 30) return; last = now - (now - last) % 4; step(); draw(); } fit(); begin(); if (phone) Snd.wake(); requestAnimationFrame(loop);
