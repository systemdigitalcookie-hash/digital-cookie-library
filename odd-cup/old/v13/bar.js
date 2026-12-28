// Odd Cup, version thirteen: beer. The phone is an empty glass. How you hold it while the beer runs in decides the foam, and the foam is what you say to him.
const el = i => document.getElementById(i), cv = el('c'), sayEl = el('say'), hintEl = el('hint'), cardEl = el('card'), KEY = 'odd-cup-v13', sin = Math.sin;
let S; try { S = JSON.parse(localStorage.getItem(KEY)); } catch { } S ||= { nights: 0, ends: [], last: null };
const save = () => { try { localStorage.setItem(KEY, JSON.stringify(S)); } catch { } };
let W, H, SC, D, CY, CX, T = 0;
function fit() { D = devicePixelRatio || 1; const w = innerWidth * D, h = innerHeight * D; SC = Math.max(1, Math.floor(Math.min(w / 168, h / 330))); W = Math.ceil(w / SC); H = Math.ceil(h / SC); cv.width = W; cv.height = H; cv.style.width = W * SC / D + 'px'; cv.style.height = H * SC / D + 'px'; ctx = cv.getContext('2d'); ctx.imageSmoothingEnabled = false; CY = H - Math.min(150, Math.round(H * .34)); CX = Math.round(W / 2); }

/* ---------- the night ---------- */
let mode, m = 0, round = 0, lines = [], li = 0, after, style = null, how = [], sx = 0, sy = 0, vx = 0, vy = 0, pr, score = 0, bits = [], jolt = 0, cat = { face: 'calm', act: '' }, liveAt = 0, liveN = 0, heldAt = 0;
const phone = window.Phone, set = k => { mode = k; m = 0; }, acts = k => (cat.act || '').split(' ').includes(k);
function begin() { if (!Hand.known) try { phone?.motion(true); } catch { } round = 0; how = []; score = 0; cardEl.hidden = true; const v = HELLO[S.last] && S.nights ? S.last : 'first'; Snd.mood(''); cat = { face: 'calm', act: '' }; set('enter'); lines = [...HELLO[v], [ASK[0][S.nights % 3], 'calm']]; after = beerTime; }
function line() { const [t, face, act = ''] = lines[li], st = t[0] == '>', txt = st ? t.slice(1) : t; cat = { face, act, at: T }; sayEl.textContent = txt; sayEl.className = st ? 'street' : ''; sayEl.hidden = false; set('talk'); const loud = txt == txt.toUpperCase() && /[A-Z]{3}/.test(txt);
  if (st) Snd.street(); else if (txt != '...') Snd.talk(loud); if (loud) jolt = 6; Snd.purr(acts('purr')); if (acts('meow')) Snd.meow(); if (acts('zoom')) Snd.zoom(); if (acts('push')) setTimeout(() => { Snd.crash(); jolt = 7; for (let i = 0; i < 26; i++) bits.push({ x: CX + 62, y: CY - 3, vx: (Math.random() - .4) * 5, vy: -2 - Math.random() * 5, c: i % 3 ? '#dff4f4' : '#ffffff', n: 60 + Math.random() * 40, r: 1 + i % 3 }); }, 620); }
let brew = null, shot = null, tilt = 0; const AMBER = ['#e08a1c', '#ffc65a'], ease = t => t < 0 ? 0 : t > 1 ? 1 : t * t * (3 - 2 * t);
function beerTime() { set('beer'); Snd.purr(0); sayEl.hidden = true; style = null; liveAt = T + 90; liveN = 0; drag = null; brew = { flow: 0, hold: false, rest: 0, high: 0, fill: 0, foam: 0, seen: 0, over: 0 }; tilt = 0; Beer.empty(W, H); Hand.reset(); Aim.reset(); Snd.lid(); Snd.mood('shake'); cat = { face: 'calm', act: '' }; hintEl.hidden = false; hintEl.textContent = phone ? 'Hold the screen to pour. Tilt your glass to keep the foam down.' : 'Hold to pour. Slide sideways to tilt the glass and keep the foam down.'; try { phone?.motion(true); } catch { } Shake.HOT = 1e9; Shake.start({}); }
const kindOf = () => { const f = Beer.foam() / Math.max(1, Beer.n); return Beer.lost > Beer.full * .15 ? 'spill' : f < .035 ? 'flat' : f < .22 ? 'nice' : f < .57 ? 'foam' : 'cloud'; };
function served() { style = kindOf(); how.push(style); brew.fill = Math.min(1, Beer.n / Beer.full); brew.foam = Beer.foam() / Math.max(1, Beer.n); brew.hold = false; Shake.stop(); Snd.stream(0, 0); Snd.fizz(0); Snd.slosh(0); hintEl.hidden = true; sayEl.hidden = true; shot = paintOn(canvas(W, H), () => { ctx.drawImage(Beer.paint(...AMBER, .9), 0, 0); glassFront(false, 0); }); set('serve'); Snd.slide(); cat = { face: 'follow', act: '' }; Snd.mood(style == 'nice' || style == 'flat' ? 'soft' : ''); }
function react() { lines = TELL[round][style].slice(); li = 0; if (brew.fill < .4) lines.unshift([POUR.less[round], 'stare']); round++; if (round < 3) lines.push([ASK[round][S.nights % 3], round == 2 ? 'side' : 'calm']); after = round < 3 ? beerTime : finish; line(); }
function finish() { const e = style; Snd.purr(0); S.nights++; S.last = e; if (!S.ends.includes(e)) S.ends.push(e); save(); sayEl.hidden = true; const [a, b] = ENDS[e]; cardEl.children[0].textContent = a; cardEl.children[1].textContent = b; cardEl.hidden = false; set('end'); Snd.end(); }
const HUE = { flat: ['#e0a040'], nice: ['#f2c860'], foam: ['#f0dcb0'], cloud: ['#c8d8f0'], spill: ['#c08a4a'] };
function step() {
  T++; m++; jolt *= .82; Shake.tick(1 / 30); if (mode == 'enter' && m > 34) { li = 0; line(); } if (mode == 'beer') beerStep();
  if (mode == 'serve' && m > 24) { set('drink'); Snd.gulp(); } if (mode == 'drink' && m == 34) react();
  bits = bits.filter(b => { b.x += b.vx; b.y += b.vy; b.vy += .35; if (b.y > CY + 1 && b.y < CY + 9 && b.vy > 0 && b.r) { b.y = CY + 1; b.vy *= -.45; b.vx *= .7; } return --b.n > 0; });
}
function beerStep() { // what he sees, what you hear, and when it is done
  const P = brew, q = Shake.q, n = Beer.n, full = n / Beer.full, foam = n ? Beer.foam() / n : 0, side = Math.abs(sin(tilt)) > .22, was = P.flow, shaking = q.m > 4 && n > 40; if (P.flow > .3 && full > .12) hintEl.hidden = true;
  Snd.stream(P.flow * (side ? .45 : 1), Math.min(1, full)); Snd.fizz(Math.min(1, foam * 1.6 * Math.min(1, n / 500) + (P.flow > .3 && !side ? .35 : 0))); Snd.slosh(n > 60 ? Math.min(1, q.m / 8) : 0);
  if (!P.high && full > .8) P.high = T; if (Beer.lost > 12 && !P.over) { P.over = T; try { phone?.buzz(30); } catch { } }
  const key = P.over && T - P.over < 90 ? 'over' : shaking ? 'shake' : P.high && foam > .12 ? 'high' : P.flow > .3 ? side ? 'glide' : 'crash' : 'idle'; cat.face = { over: 'wide', shake: 'dizzy', high: 'wide', glide: 'love', crash: 'wide', idle: m > 200 ? 'stare' : 'calm' }[key];
  if (T > liveAt && (key != 'idle' || n < 40 && m > 200) && (n > 60 || key == 'idle')) { sayEl.className = ''; sayEl.textContent = LIVE[key][liveN++ % 3]; sayEl.hidden = false; Snd.talk(key == 'over' || key == 'high'); liveAt = T + 85; } else if (T > liveAt - 15 && T < liveAt) sayEl.hidden = key != 'idle' ? sayEl.hidden : n > 40;
  P.rest = !P.hold && P.flow < .05 && q.lev < 1.5 && Math.abs(tilt) < 1.2 && n > Beer.full * .08 ? P.rest + 1 : Math.max(0, P.rest - 3); if (P.rest > (full > .4 ? 66 : 105) || Beer.lost > Beer.full * .45 || (n < Beer.lost * .3 && Beer.lost > 150)) served();
}
function flow(dt) { // everything in the glass, as often as the screen can show it
  const P = brew, g = phone && Shake.g, a = drag?.tilt || 0; let gx = Shake.gx, gy = Shake.gy; if (!g) { gx = sin(a) * 9.8; gy = Math.cos(a) * 9.8; } const flat = Math.hypot(gx, gy) < 2 ? 3 : 0; gy += flat; const to = Math.atan2(gx, gy); let d = to - tilt; d -= Math.round(d / 6.2832) * 6.2832; tilt += d * Math.min(1, dt * 16);
  P.flow += ((P.hold && m > 10 ? 1 : 0) - P.flow) * Math.min(1, dt * (P.hold ? 7 : 14)); if (P.flow < .03) P.flow = 0; const s = Math.hypot(Shake.ax, Shake.ay), k = 1.05 * s / (s + .8), dx = -sin(tilt), dy = Math.cos(tilt);
  Beer.run(dt, -(gx + Shake.ax * k) * .11, (gy + Shake.ay * k) * .11, dy > .1 ? { x: CX + dx * 26, y: 26 * dy - 2, dx, dy, flow: P.flow } : null, s);
}
function drawTap() { ctx.save(); ctx.translate(CX, -4); ctx.rotate(tilt); const o = brew.flow > .1 ? 1 : 0; rbox('#d8a838', -9, -14, 18, 26, 2); R('#ffe08a', -6, -14, 3, 24); rbox('#b8862a', -6, 10, 12, 17 + o, 2); R('#ffe08a', -4, 12, 2, 13); rbox('#e8c060', -8, 9, 16, 5, 1); ctx.restore(); }
function mug(x, y, fill, foam) { x = Math.round(x); y = Math.round(y); rbox('#dff4f4', x + 9, y - 21, 7, 14, 2); R('#8a6a7a', x + 11, y - 18, 3, 8); rbox('#dff4f4', x - 11, y - 28, 22, 28, 2); if (fill > .02) { const h = Math.max(2, Math.round(23 * fill)), w = Math.round(h * foam), top = y - 3 - h; R(AMBER[0], x - 9, top, 18, h); R(AMBER[1], x - 9, top + w, 18, 1); if (w > 0) { R('#fff4d8', x - 9, top, 18, w); R('#e8c98a', x - 5, top + (w >> 1), 3, 1); } if (foam > .2 && fill > .7) { rbox('#fff4d8', x - 12, y - 31, 24, 6, 2); R('#fff4d8', x + 6, y - 27, 4, 7); } } R('#ffffff', x - 8, y - 24, 1, 17); }

/* ---------- the man (he is a man) ---------- */
const O = '#e0953a', OD = '#b8702a', CR = '#fff0d8';
function catPic(f, talk, blink, a) { // 60 by 72
  const bare = a.includes('bare'), wet = a.includes('wet'), foamy = a.includes('foamy'), fl = a.includes('fluff'), lk = f == 'side' ? 2 : f == 'fl' ? -2 : f == 'fr' ? 2 : 0; if (lk && f != 'side') f = 'calm';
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
    if (!wet) { R(INK, 21, 37, 9, 3); R(INK, 34, 37, 9, 3); R(INK, 19, 35, 4, 3); R(INK, 41, 35, 4, 3); R('#5a4a48', 22, 37, 7, 1); R('#5a4a48', 35, 37, 7, 1); } else { R(INK, 40, 40, 3, 8); R(INK, 37, 38, 5, 3); [14, 22, 48].forEach((x, i) => { R('#8ad0f0', x, 44 + i * 6, 2, 4); }); for (let i = 0; i < 6; i++) R(d, 14 + i * 7, 13, 3, 7); } if (foamy) { const B = '#7a5a4a', M = [[13, 32, 5, 4], [16, 34, 7, 5], [20, 35, 11, 6], [33, 35, 11, 6], [41, 34, 7, 5], [46, 32, 5, 4], [26, 36, 12, 5]]; M.forEach(([x, y, w, h]) => R(B, x - 1, y - 1, w + 2, h + 2)); M.forEach(([x, y, w, h]) => R('#ffffff', x, y, w, h)); [[22, 39, 4], [36, 39, 4], [29, 39, 5], [17, 37, 3], [44, 37, 3]].forEach(([x, y, w]) => R('#cfe0f0', x, y, w, 1)); R('#e0707a', 29, 32, 6, 3); } // the mustache is his own. The white one is new.
    if (!bare) { rbox('#5a4a72', 14, 0, 34, 15, 3); R('#7a68a0', 17, 2, 14, 2); R('#cf5743', 15, 10, 32, 3); rbox('#5a4a72', 5, 13, 54, 5, 2); R('#7a68a0', 9, 14, 24, 1); R(INK, 43, 2, 8, 1); for (let i = 0; i < 9; i++) { R(c, 45, 3 + i, 1 + i * .7 | 0, 1); } }
  });
}
function tail(x, y, scarf, n = 0) { for (let i = 0; i < 46; i++) { const X = x - i * .55 - sin(T / 14 + i / 11 + n) * i * .35, Y = y - i; R(INK, X - 1, Y, 10, 1); R(scarf ? i % 10 < 5 ? '#cf3a4a' : '#ffe9ae' : i % 11 < 7 ? O : OD, X, Y, 8, 1); } }
function drawCat() {
  let x = CX, y = CY + 4, rot = 0, a = cat.act || '', f = cat.face, z = 2, t = T - (cat.at || 0); if (mode == 'end') a = lines[lines.length - 1][2] || '';
  if (mode == 'enter') { x = CX + (1 - Math.min(1, m / 28)) * (W / 2 + 70); y -= Math.abs(sin(m / 3)) * 5; }
  if (mode == 'beer' && brew) { const q = Shake.q; if (q.m > 4) { f = 'dizzy'; x += sin(T / 3) * 2; } if (brew.high) y += Math.min(14, (T - brew.high) * .5); }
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
  R('#3a3a58', x, y + h - 10, w, 10); if (round >= 2 || mode == 'end') { const X = x + 40, Y = y + h - 10, wag = Math.round(sin(T / 2.5) * 2), o = '#d8b078'; R('#4a4a68', X + 14, Y - 48, 3, 50); disc('#ffe9ae', X + 15, Y - 50, 4); R('#cf5743', X - 4, Y - 13, 19, 1); // Mr. Henderson, for his back
      R(INK, X - 25 + wag, Y - 18, 3, 8); R(o, X - 24 + wag, Y - 17, 2, 7); rbox(o, X - 23, Y - 13, 19, 10, 3); [-21, -16, -11, -7].forEach(q => { R(INK, X + q - 1, Y - 5, 4, 6); R(o, X + q, Y - 5, 2, 5); }); rbox(o, X - 9, Y - 23, 14, 12, 3); rbox('#f0dcb8', X + 1, Y - 18, 8, 6, 2); R(INK, X + 7, Y - 18, 3, 2); R(INK, X - 1, Y - 20, 2, 3); rbox('#a87848', X - 10, Y - 23, 5, 10, 2); R('#3a5aa8', X - 3, Y - 11, 3, 8); }
  for (let i = 0; i < 16; i++) { const k = (T * 3 + hash(i) * 90) % 90; R('#6a80c0', x + hash(i + 40) * w, y + k - 8, 1, 6); } ctx.restore(); R('#6a4632', x + (w >> 1) - 1, y, 3, h); R('#6a4632', x, y + 34, w, 2);
}
function glassFront(lid, hot) { // you hold it in front of you: its walls are the edges of the screen
  const b = hot ? Math.round(1 + hot * 3 + sin(T * 1.7) * hot * 2) : 0; [[0, 1], [W, -1]].forEach(([x, s]) => { R('#dff4f4', s > 0 ? x : x - 5 - b, 0, 5 + b, H); R(INK, s > 0 ? x + 5 + b : x - 6 - b, 0, 1, H); }); R('#dff4f4', 0, H - 8, W, 8); R(INK, 5, H - 9, W - 10, 1); R('#dff4f4', 6, H - 13, 4, 5); R('#dff4f4', W - 10, H - 13, 4, 5); ctx.globalAlpha = .5; R('#ffffff', 12, 50, 4, H * .5); R('#ffffff', 19, 50, 2, H * .28); R('#ffffff', W - 15, H * .55, 2, H * .3); ctx.globalAlpha = 1;
}
const POLAX = i => W - 96 + i % 3 * 31 + (i > 2 ? 15 : 0), ORD = ['flat', 'nice', 'foam', 'cloud', 'spill'];
function draw() {
  ctx.save(); if (jolt > .6) ctx.translate(Math.round((hash(T * 3) - .5) * jolt), Math.round((hash(T * 3 + 1) - .5) * jolt)); R('#4a2f4a', -20, -20, W + 40, H + 40); for (let i = 0; i < W; i += 16) R('#523654', i, 0, 8, CY); R('#3a2440', 0, CY - 34, W, 40); R('#6a4660', 0, CY - 35, W, 1);
  win(); ORD.forEach((e, i) => { const x = POLAX(i), y = 62 + (i > 2 ? 36 : 0), on = S.ends.includes(e); if (!on) { rbox('#40284a', x, y, 26, 31, 1); return; } rbox('#fff3dc', x, y, 26, 31, 1); R(mix(HUE[e][0], '#4a2f4a', .35), x + 2, y + 2, 22, 21); const p = catPic({ flat: 'stare', nice: 'love', foam: 'happy', cloud: 'wide', spill: 'shut' }[e], false, false, { flat: '', nice: 'foamy', foam: 'foamy', cloud: 'foamy fluff', spill: '' }[e]); ctx.drawImage(p, 6, 0, 52, 50, x + 2, y + 2, 22, 21); }); // one photo for each way the night can end
  const lx = CX, ly = 38; R(INK, lx - 1, -10, 2, ly); ctx.globalAlpha = .1 + sin(T / 40) * .01; ctx.fillStyle = '#ffd98a'; [1, .72].forEach(k => { ctx.beginPath(); ctx.moveTo(lx - 14, ly); ctx.lineTo(lx + 14, ly); ctx.lineTo(lx + 105 * k, CY + 6); ctx.lineTo(lx - 105 * k, CY + 6); ctx.fill(); }); ctx.globalAlpha = 1; for (let i = 0; i < 11; i++) R(i < 9 ? '#cf5743' : '#ffe9ae', lx - 6 - i * 1.6, ly - 11 + i, 12 + i * 3.2, 1);
  drawCat();
  R(INK, -20, CY, W + 40, 1); R('#c4925a', -20, CY + 1, W + 40, 3); R('#a8743f', -20, CY + 4, W + 40, 8); R('#6a3f2e', -20, CY + 12, W + 40, H); R('#4f2d28', -20, CY + 12, W + 40, 3); for (let i = CX % 34; i < W; i += 34) R('#5a3428', i, CY + 15, 1, H);
  const rx = W - 40; rbox('#8a4a3a', rx, CY - 22, 34, 24, 3); R('#5a2f2a', rx + 4, CY - 17, 15, 14); for (let i = 0; i < 4; i++) R('#a8685a', rx + 5, CY - 16 + i * 3, 13, 1); disc(Snd.radio ? '#ffe08a' : '#5a4a48', rx + 26, CY - 14, 3); R('#ffe9ae', rx + 22, CY - 7, 8, 2); if (Snd.radio && Snd.ac) { const k = T % 50; if (k < 34) { R('#ffe08a', rx + 12 + sin(k / 5) * 3, CY - 30 - k * .6, 3, 3); R('#ffe08a', rx + 15 + sin(k / 5) * 3, CY - 38 - k * .6, 1, 9); } }
  if (S.gift) { const x = CX - 68, y = CY + 5; rbox('#b8b4c8', x, y - 9, 17, 9, 3); disc('#f0a8b0', x + 12, y - 10, 2); R(INK, x + 14, y - 6, 1, 1); for (let i = 0; i < 9; i++) R('#f0a8b0', x - i, y - 3 + Math.round(sin(i / 2) * 1.5), 1, 1); R('#ffe08a', x + 5, y - 13, 3, 3); }
  if (mode == 'beer') { const f = Math.max(0, 1 - m / 11); ctx.save(); ctx.translate(0, Math.round(f * f * H)); ctx.drawImage(Beer.paint(...AMBER, .8), 0, 0); glassFront(false, 0); ctx.restore(); drawTap(); }
  if (mode == 'serve') { const z = ease(m / 15), h = Math.round(H + (30 - H) * z), w = Math.round(W + (22 - W) * z), x = CX + 24 * z, y = H / 2 + (CY - 9 - H / 2) * z; if (z < 1) { ctx.drawImage(shot, x - w / 2, y - h / 2, w, h); } else mug(CX + 24, CY + 6, brew.fill, brew.foam); }
  if (mode == 'drink') { const q = Math.min(1, m / 8), dn = Math.max(0, (m - 26) / 8), left = 1 - Math.min(1, Math.max(0, (m - 8) / 16)); mug(CX + 24 - (q - dn) * 20, CY + 6 - (q - dn) * 46, brew.fill * left, brew.foam); }
  if (mode == 'talk' && round && li < lines.length) { const t = T - cat.at, p = (cat.act || '').includes('push'); if (!p || t < 19) { const X = CX + 46 + (p ? Math.min(1, t / 14) * 18 : 0), Y = CY + 8 + (p && t > 14 ? (t - 14) ** 2 * 3 : 0); if (!pushed()) mug(Math.min(X, W - 50 + (p ? 20 : 0)), Y, 0, 0); } if (p && t < 20) { rbox(O, CX + 20 + Math.min(1, t / 14) * 14, CY - 14, 16, 10, 4); } }
  bits.forEach(b => R(b.c, b.x - b.vx * late, b.y - b.vy * late, b.r || 2, b.r || 2)); ctx.restore(); place();
}
const pushed = () => lines.slice(0, li).some(l => (l[2] || '').includes('push'));
function place() { const s = SC / D; if (!sayEl.hidden) { const st = sayEl.className == 'street', hh = sayEl.offsetHeight, ww = sayEl.offsetWidth / 2 + 6, lamp = st; let y = (CY - 156) * s; if (y - hh < 52) y = Math.max(hh + 52, y); if (lamp || (CY - 156) * s < hh + 30) y = (CY + 22) * s + hh; sayEl.style.left = Math.max(ww, Math.min(innerWidth - ww, (st ? 60 : CX) * s)) + 'px'; sayEl.style.top = y + 'px'; } if (!hintEl.hidden) hintEl.style.top = 62 * s + 'px'; if (!cardEl.hidden) cardEl.style.top = (CY + 18) * s + 'px'; }

/* ---------- hands: hold to pour ---------- */
let drag = null; const at = e => [e.clientX * D / SC, e.clientY * D / SC];
cv.addEventListener('pointerdown', e => { Snd.wake(); const [x, y] = at(e); if (mode == 'beer') { if (drag) return; drag = { id: e.pointerId, x0: e.clientX - (drag?.tilt || 0), tilt: 0 }; brew.hold = true; Snd.lid(); try { cv.setPointerCapture(e.pointerId); phone?.buzz(12); } catch { } return; }
  if (x > W - 46 && y > CY - 30 && y < CY + 6) { Snd.tune(); return; } if (mode == 'talk' && m > 6) { li++; if (li < lines.length) line(); else after(); } else if (mode == 'end' && m > 40) begin(); });
cv.addEventListener('pointermove', e => { if (drag && e.pointerId == drag.id) drag.tilt = Math.max(-1.4, Math.min(1.4, (e.clientX - drag.x0) / 130)); });
const up = e => { if (drag && e.pointerId != drag.id) return; if (brew?.hold && mode == 'beer') Snd.lid(); if (brew) brew.hold = false; drag = null; }; cv.addEventListener('pointerup', up); cv.addEventListener('pointercancel', up);
addEventListener('resize', () => { fit(); if (mode == 'beer') beerTime(); }); window.onHide = () => { save(); Snd.stream(0, 0); Snd.fizz(0); Snd.sleep(); try { phone?.motion(false); } catch { } }; window.onShow = () => { if (Snd.ac) Snd.wake(); if (mode == 'beer') beerTime(); }; document.addEventListener('visibilitychange', () => document.hidden ? onHide() : onShow());
let last = 0, acc = 0, late = 0, skip = 0; // late: how far the picture is behind the last step, 0 to 1
function frame(dt) { // the people move 30 times a second. The water, the ice and the picture as often as the screen allows
  acc = Math.min(acc + dt * 30, 3); let n = 0; while (acc >= 1) { acc--; n++; step(); } const live = mode == 'beer', t0 = performance.now(); late = 1 - acc; if (live) flow(dt); else if (mode != 'serve' && !n && !bits.length) return;
  const m0 = m; m = Math.max(0, m - late); draw(); m = m0; if (live) Beer.load(performance.now() - t0, dt);
}
function loop(now) { requestAnimationFrame(loop); const dt = Math.min(.1, (now - last) / 1000); if (dt < .003) return; if (dt < .0125 && Beer.ms > 6 && !skip) { skip = 1; return; } skip = 0; last = now; frame(dt); } fit(); begin(); try { phone?.fast?.(); } catch { } if (phone) Snd.wake(); requestAnimationFrame(loop);
