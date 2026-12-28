// Odd Cup, version sixteen: a new look. The same night as version fifteen, drawn again. The nozzle is inside the glass, and the glass leans on it. Tap to start, tap to stop, and the foam is what you say to him.
const el = i => document.getElementById(i), cv = el('c'), sayEl = el('say'), hintEl = el('hint'), cardEl = el('card'), KEY = 'odd-cup-v16', sin = Math.sin;
let S; try { S = JSON.parse(localStorage.getItem(KEY)); } catch { } if (!S) { try { S = JSON.parse(localStorage.getItem('odd-cup-v15')); } catch { } } S ||= { nights: 0, ends: [], last: null };
const save = () => { try { localStorage.setItem(KEY, JSON.stringify(S)); } catch { } };
let W, H, SC, D, CY, CX, T = 0;
function fit() { D = devicePixelRatio || 1; const w = innerWidth * D, h = innerHeight * D; SC = Math.max(1, Math.floor(Math.min(w / 168, h / 330))); W = Math.ceil(w / SC); H = Math.ceil(h / SC); cv.width = W; cv.height = H; cv.style.width = W * SC / D + 'px'; cv.style.height = H * SC / D + 'px'; ctx = cv.getContext('2d'); ctx.imageSmoothingEnabled = false; CY = H - Math.min(150, Math.round(H * .34)); CX = Math.round(W / 2); }

/* ---------- the night ---------- */
let mode, m = 0, round = 0, lines = [], li = 0, after, style = null, how = [], sx = 0, sy = 0, vx = 0, vy = 0, pr, score = 0, bits = [], jolt = 0, cat = { face: 'calm', act: '' }, liveAt = 0, liveN = 0, heldAt = 0;
const phone = window.Phone, set = k => { mode = k; m = 0; }, acts = k => (cat.act || '').split(' ').includes(k);
function begin() { if (!Hand.known) try { phone?.motion(true); } catch { } round = 0; how = []; score = 0; cardEl.hidden = true; const v = HELLO[S.last] && S.nights ? S.last : 'first'; Snd.mood(''); cat = { face: 'calm', act: '' }; set('enter'); lines = [...HELLO[v], [ASK[0][S.nights % 3], 'calm']]; after = beerTime; }
function line() { const [t, face, act = ''] = lines[li], st = t[0] == '>', txt = st ? t.slice(1) : t; cat = { face, act, at: T }; sayEl.textContent = txt; sayEl.className = st ? 'vn street' : 'vn'; sayEl.dataset.who = st ? 'Mr. Henderson' : 'Gary'; sayEl.hidden = false; set('talk'); const loud = txt == txt.toUpperCase() && /[A-Z]{3}/.test(txt);
  if (st) Snd.street(); else if (txt != '...') Snd.talk(loud); if (loud) jolt = 6; Snd.purr(acts('purr')); if (acts('meow')) Snd.meow(); if (acts('zoom')) Snd.zoom(); if (acts('push')) setTimeout(() => { Snd.crash(); jolt = 7; for (let i = 0; i < 26; i++) bits.push({ x: CX + 62, y: CY - 3, vx: (Math.random() - .4) * 5, vy: -2 - Math.random() * 5, c: i % 3 ? '#8fbab2' : '#ffffff', n: 60 + Math.random() * 40, r: 1 + i % 3 }); }, 620); }
let brew = null, shot = null, tilt = 0, tilt0 = 0; const AMBER = ['#dc8622', '#ffd982'], ease = t => t < 0 ? 0 : t > 1 ? 1 : t * t * (3 - 2 * t);
function beerTime() { set('beer'); Snd.purr(0); sayEl.hidden = true; style = null; liveAt = T + 90; liveN = 0; drag = null; brew = { flow: 0, hold: false, rest: 0, high: 0, fill: 0, foam: 0, seen: 0, over: 0, x: 0, y: 0, vx: 0, vy: 0, press: 0, spill: 0, pan: 0, mx: CX, my: 0, at: 0, drops: [], pud: 0 }; tilt = 0; tilt0 = 0; fingerTilt = 0; fitGlass(); lean(brew, 1); Beer.empty(GW, GH + RIM, RIM); Hand.reset(); Aim.reset(); Snd.lid(); Snd.mood('shake'); cat = { face: 'calm', act: '' }; hintEl.hidden = false; hintEl.textContent = 'Tap to start the beer. Tap again to stop.'; try { phone?.motion(true); } catch { } Shake.HOT = 1e9; Shake.start({}); }
const kindOf = () => { const f = Beer.foam() / Math.max(1, Beer.n); return Beer.lost + (brew.miss || 0) > Beer.full * .15 ? 'spill' : f < .03 ? 'flat' : f < .22 ? 'nice' : f < .5 ? 'foam' : 'cloud'; };
function served() { style = kindOf(); how.push(style); brew.fill = Math.min(1, Beer.n / Beer.full); brew.foam = Beer.foam() / Math.max(1, Beer.n); brew.hold = false; Shake.stop(); Snd.stream(0, 0); Snd.fizz(0); Snd.slosh(0); hintEl.hidden = true; sayEl.hidden = true; shot = glassPic(); brew.from = [brew.mx + brew.x, brew.my + brew.y, tilt]; set('serve'); Snd.slide(); cat = { face: 'follow', act: '' }; Snd.mood(style == 'nice' || style == 'flat' ? 'soft' : ''); }
function react() { lines = TELL[round][style].slice(); li = 0; if (brew.fill < .4) lines.unshift([POUR.less[round], 'stare']); round++; if (round < 3) lines.push([ASK[round][S.nights % 3], round == 2 ? 'side' : 'calm']); after = round < 3 ? beerTime : finish; line(); }
function finish() { const e = style; Snd.purr(0); S.nights++; S.last = e; if (!S.ends.includes(e)) S.ends.push(e); save(); sayEl.hidden = true; const [a, b] = ENDS[e]; cardEl.children[0].textContent = a; cardEl.children[1].textContent = b; cardEl.hidden = false; set('end'); Snd.end(); }
const HUE = { flat: ['#e0a040'], nice: ['#f2c860'], foam: ['#f0dcb0'], cloud: ['#c8d8f0'], spill: ['#c08a4a'] };
function step() {
  T++; m++; jolt *= .82; Shake.tick(1 / 30); if (mode == 'enter' && m > 34) { li = 0; line(); } if (mode == 'beer') beerStep();
  if (mode == 'serve' && m > 24) { set('drink'); Snd.gulp(); } if (mode == 'drink' && m == 34) react();
  bits = bits.filter(b => { b.x += b.vx; b.y += b.vy; b.vy += .35; if (b.y > CY + 1 && b.y < CY + 9 && b.vy > 0 && b.r) { b.y = CY + 1; b.vy *= -.45; b.vx *= .7; } return --b.n > 0; });
}
function beerStep() { // what he sees, what you hear, and when it is done
  const P = brew, q = Shake.q, n = Beer.n, full = n / Beer.full, foam = n ? Beer.foam() / n : 0, side = Math.abs(sin(tilt)) > .3, was = P.flow, shaking = q.m > 4 && n > 40; if (P.flow > .3) { hintEl.hidden = full > .3; if (!hintEl.hidden) hintEl.textContent = phone ? 'Tilt the glass to keep the foam down.' : 'Slide sideways to tilt the glass and keep the foam down.'; } else if (full > .08) hintEl.hidden = true;
  Snd.stream(P.flow * (side ? .45 : 1), Math.min(1, full)); Snd.fizz(Math.min(1, foam * 1.6 * Math.min(1, n / 500) + (P.flow > .3 && !side ? .35 : 0))); Snd.slosh(n > 60 ? Math.min(1, q.m / 8) : 0);
  if (!P.high && full > .8) P.high = T; if (Beer.lost + (P.miss || 0) > 12 && !P.over) { P.over = T; try { phone?.buzz(30); } catch { } }
  const key = P.over && T - P.over < 90 ? 'over' : shaking ? 'shake' : P.high && foam > .12 ? 'high' : P.flow > .3 ? side ? 'glide' : 'crash' : 'idle'; cat.face = { over: 'wide', shake: 'dizzy', high: 'wide', glide: 'love', crash: 'wide', idle: m > 200 ? 'stare' : 'calm' }[key];
  if (T > liveAt && (key != 'idle' || n < 40 && m > 200) && (n > 60 || key == 'idle')) { sayEl.className = ''; sayEl.textContent = LIVE[key][liveN++ % 3]; sayEl.hidden = false; Snd.talk(key == 'over' || key == 'high'); liveAt = T + 85; } else if (T > liveAt - 15 && T < liveAt) sayEl.hidden = key != 'idle' ? sayEl.hidden : n > 40;
  P.rest = !P.hold && P.flow < .05 && q.lev < 1.5 && Math.abs(tilt) < 1.2 && n > Beer.full * .08 ? P.rest + 1 : Math.max(0, P.rest - 3); if (P.rest > (full > .4 ? 66 : 105) || (Beer.lost + (P.miss || 0)) > Beer.full * .45 || (n < Beer.lost * .3 && Beer.lost > 150)) served();
}
const RIM = 32; let GW = 92, GH = 146, MY = 300, TX = 140; // the glass: how wide, how high. Its mouth is at MY, under the tap. The machine stands at TX
function fitGlass() { MY = CY - 12; GH = Math.min(H - 16 - MY, Math.round(W * .68)); GW = Math.round(GH * .62); TX = Math.min(W - 27, CX + 88); }
const IN = 13; // how deep the nozzle hangs in the glass
function lean(P, k) { // the glass is held against the nozzle: the more it tilts, the closer the nozzle is to its lower side
  const cs = Math.cos(tilt), sn = sin(tilt), e = ease(Math.abs(tilt) / .7), X = Math.sign(tilt) * e * (GW / 2 - 13), Y = IN; P.nx = X; const far = -(X * cs - Y * sn) - sn * GH * .5; // where the middle of the glass is, sideways
  P.pan += (Math.max(-26, Math.min(12, -far * .5)) - P.pan) * k; P.mx = CX + P.pan - (X * cs - Y * sn); P.my = MY + 3 - (X * sn + Y * cs);
}
function flow(dt) { // everything in the glass, as often as the screen can show it
  const P = brew, g = phone && Shake.g; let roll = fingerTilt; if (g) roll = Math.abs(Shake.gx) + Math.abs(Shake.gy) < 1.5 ? tilt / 1.5 : Math.atan2(-Shake.gx, Math.max(.6, Shake.gy)); const to = Math.max(-2.2, Math.min(2.2, roll * (g ? 1.5 : 1))); tilt += (to - tilt) * Math.min(1, dt * 16); // as you turn, so it turns, a little more
  const s = Math.hypot(Shake.ax, Shake.ay), k = 1.05 * s / (s + .8), ax = Shake.ax * k, ay = Shake.ay * k, damp = Math.exp(-dt * 5); // a shake moves the glass, and a spring brings it back under the tap
  P.vx = (P.vx + (ax * 620 - P.x * 70) * dt) * damp; P.vy = (P.vy + (-ay * 620 - P.y * 70) * dt) * damp; P.x = Math.max(-40, Math.min(40, P.x + P.vx * dt)); P.y = Math.max(-34, Math.min(16, P.y + P.vy * dt));
  lean(P, Math.min(1, dt * 9)); P.flow += ((P.hold && m > 14 ? 1 : 0) - P.flow) * Math.min(1, dt * (P.hold ? 7 : 14)); if (P.flow < .03) P.flow = 0;
  const cs = Math.cos(tilt), sn = sin(tilt), X = -P.x, Y = -P.y, x = GW / 2 + P.nx + cs * X + sn * Y, y = RIM + IN - sn * X + cs * Y, into = cs > .12 && x > 7 && x < GW - 7 && y > -4 && y < GH, fx = -ax * .11, fy = 9 * .11 + ay * .11; // where the tap is, seen from the glass
  Beer.run(dt, fx * cs + fy * sn, -fx * sn + fy * cs, into ? { x, y: Math.max(1, y), dx: sn, dy: cs, flow: P.flow } : null, s);
  if (P.flow && !into) { P.spill += P.flow * dt * 60; while (P.spill > 1) { P.spill--; P.miss = (P.miss || 0) + 1; P.drops.push({ x: CX + P.pan + (Math.random() - .5) * 4, y: MY + 3, vx: (Math.random() - .5) * .4, vy: 2, r: 3, c: AMBER[0] }); } } // it misses the glass
  for (const [a, b, u, v, f] of Beer.out) { const X = a - GW / 2, Y = b - RIM; P.drops.push({ x: P.mx + P.x + X * cs - Y * sn, y: P.my + P.y + X * sn + Y * cs, vx: (u * cs - v * sn) * 1.6 + Math.sign(X) * .5, vy: (u * sn + v * cs) * 1.6, r: f ? 3 : 2, c: f ? '#f6ead0' : AMBER[0], f }); } Beer.out.length = 0;
  P.press += ((P.hold ? 1 : 0) - P.press) * Math.min(1, dt * 22); const q = dt * 30; P.drops = P.drops.filter(d => { d.vy = Math.min(d.f ? 3 : 14, d.vy + (d.f ? .3 : 1) * q); d.x += d.vx * q; d.y += d.vy * q; if (d.y > H - 7) { P.pud = Math.min(1, P.pud + .004); return false; } return true; }); if (P.drops.length > 260) P.drops.splice(0, 60);
}
let GP; function glassPic() { // the glass and what is in it, standing straight
  if (!GP || GP.width != GW + 26 || GP.height != GH + RIM) GP = canvas(GW + 26, GH + RIM); GP.getContext('2d').clearRect(0, 0, GP.width, GP.height); return paintOn(GP, () => { const b = GH + RIM, hy = RIM + Math.round(GH * .24), hh = Math.round(GH * .46);
    R(INK, GW - 1, hy - 1, 22, hh + 2); R('#a9cfc6', GW, hy, 20, hh); R(INK, GW + 1, hy + 6, 13, hh - 12); ctx.clearRect(GW + 1, hy + 7, 12, hh - 14); R('#ffffff', GW + 16, hy + 3, 1, hh - 10); R(NEON, GW + 18, hy + 2, 1, hh - 6); // handle
    ctx.globalAlpha = .2; R('#8fbab2', 3, RIM, GW - 6, GH - 4); ctx.globalAlpha = 1; ctx.drawImage(Beer.paint(...AMBER, .9, '#f6ead0', '#cdb08c'), 0, 0);
    R(INK, 0, RIM, 1, GH); R(INK, GW - 1, RIM, 1, GH); R('#a9cfc6', 1, RIM, 3, GH - 1); R('#a9cfc6', GW - 4, RIM, 3, GH - 1); R('#8fbab2', 1, b - 8, GW - 2, 7); R('#ffffff', 4, b - 6, GW - 20, 1); R(INK, 0, b - 1, GW, 1); R('#ffffff', 0, RIM - 1, 4, 2); R('#ffffff', GW - 4, RIM - 1, 4, 2);
    ctx.globalAlpha = .45; R('#ffffff', 9, RIM + 8, 4, GH - 40); R('#ffffff', 15, RIM + 8, 1, GH - 70); ctx.globalAlpha = .16; for (let i = 0; i < 4; i++) R('#ffffff', Math.round(GW * (.32 + i * .17)), RIM + 20, 2, GH - 34); ctx.globalAlpha = 1; });
}
function putGlass(P, x, y, a, z = 1) { ctx.save(); ctx.translate(Math.round(x), Math.round(y)); if (Math.abs(a) > .012) ctx.rotate(a); ctx.drawImage(P, -GW / 2 * z, -RIM * z, P.width * z, P.height * z); ctx.restore(); } // it turns round the middle of its mouth, so that it stays under the tap
function machine() { // brass, a lever, and no manual
  const P = brew, y = MY - 9, on = P.flow > .1 || P.hold, X = TX; rbox('#2a2630', -6, H - 9, W + 12, 14, 1); for (let i = 4; i < W; i += 7) R('#121118', i, H - 7, 4, 2); if (P.pud) { const w = 30 + P.pud * W * .7; ctx.globalAlpha = .8; R(AMBER[0], CX - w / 2, H - 9, w, 2); R(AMBER[1], CX - w / 2 + 4, H - 9, w - 14, 1); ctx.globalAlpha = 1; }
  rbox('#6d4a2c', X - 13, y - 34, 26, H - y + 26, 3); R('#a8763e', X - 9, y - 30, 5, H - y + 18); R('#ffd9a0', X - 8, y - 30, 1, H - y + 18); R('#3f2a24', X + 7, y - 30, 4, H - y + 18); rbox('#8a5f38', X - 17, H - 24, 34, 16, 2);
  rbox('#8a5f38', CX - 7, y - 28, X - CX + 2, 11, 2); R('#ffd9a0', CX - 3, y - 26, X - CX - 10, 2); rbox('#a8763e', CX - 8, y - 29, 16, 15, 3); rbox('#6d4a2c', CX - 5, y - 16, 10, 16, 1); R('#ffd9a0', CX - 3, y - 14, 2, 12); rbox('#8fa0a0', CX - 3, y - 1, 7, 14, 1); R('#ffffff', CX - 1, y, 1, 11); // arm and tap
  rbox('#d9ceb4', X - 10, y + 14, 20, 20, 3); R('#8c2f43', X - 5, y + 24, 10, 6); [[-7, 20], [-3, 17], [2, 17], [6, 20]].forEach(([a, b]) => R('#8c2f43', X + a - (a > 0 ? 1 : 0), y + b, 3, 4)); // a paw. The brand is a paw.
  R(NEON, X + 11, y - 30, 1, H - y + 18); R(TEAL, X - 12, y - 28, 1, H - y + 10); // neon on one side, night on the other
  ctx.save(); ctx.translate(X, y - 34 + Math.round(P.press * 17)); rbox('#121118', -3, -34, 6, 38, 1); rbox(on ? '#ff6a7e' : '#a8304a', -9, -58, 18, 30, 5); R('#ffb8c4', -5, -53, 3, 18); if (!on && hintEl.hidden == false && T % 30 < 15) { ctx.globalAlpha = .5; R('#ffffff', -6, -55, 12, 24); ctx.globalAlpha = 1; } ctx.restore(); rbox('#8a5f38', X - 9, y - 39, 18, 9, 3);
}
function stream() { const P = brew; P.drops.forEach(d => { R(d.c, d.x, d.y, d.r, d.r + (d.vy > 4 ? 3 : 0)); if (d.f) R('#cdb08c', d.x, d.y + d.r - 1, 1, 1); }); }

function mug(x, y, fill, foam) { x = Math.round(x); y = Math.round(y); rbox('#8fbab2', x + 9, y - 21, 7, 14, 2); R('#8a6a7a', x + 11, y - 18, 3, 8); rbox('#8fbab2', x - 11, y - 28, 22, 28, 2); if (fill > .02) { const h = Math.max(2, Math.round(23 * fill)), w = Math.round(h * foam), top = y - 3 - h; R(AMBER[0], x - 9, top, 18, h); R(AMBER[1], x - 9, top + w, 18, 1); if (w > 0) { R('#f6ead0', x - 9, top, 18, w); R('#cdb08c', x - 5, top + (w >> 1), 3, 1); } if (foam > .2 && fill > .7) { rbox('#f6ead0', x - 12, y - 31, 24, 6, 2); R('#f6ead0', x + 6, y - 27, 4, 7); } } R('#ffffff', x - 8, y - 24, 1, 17); }

/* ---------- the man (he is a man) ---------- */
function tail(x, y, scarf, n = 0) { const at = i => [x - i * .5 - sin(T / 14 + i / 11 + n) * i * .3, y - i, 4 - i / 20]; for (let i = 0; i < 54; i++) { const [X, Y, r] = at(i); R(DARK, X - r - 1, Y - 1, r * 2 + 2, 3); } for (let i = 0; i < 53; i++) { const [X, Y, r] = at(i), c = i > 44 || i % 13 < 4 ? FUR[0] : FUR[1]; R(c, X - r, Y, r * 2, 1); R(FUR[2], X + r - 2, Y, 1, 1); R(TEAL, X - r, Y, 1, 1); } }
function drawCat() {
  let x = CX, y = CY + 4, rot = 0, a = cat.act || '', f = cat.face, z = 2, t = T - (cat.at || 0); if (mode == 'end') a = lines[lines.length - 1][2] || '';
  if (mode == 'enter') { x = CX + (1 - Math.min(1, m / 28)) * (W / 2 + 70); y -= Math.abs(sin(m / 3)) * 5; }
  if (mode == 'beer' && brew) { const q = Shake.q; if (q.m > 4) { f = 'dizzy'; x += sin(T / 3) * 2; }  }
  if (a.includes('zoom')) { const p = t / 7; if (t < 88) { x = CX + sin(p) * (W * .75); y -= Math.abs(sin(t / 2)) * 8; } }
  if (a.includes('fluff') && t < 14) y -= sin(t / 14 * 3.14) * 16; if (a.includes('stare')) y += 0;
  const up = a.includes('lamp'); if (up) { y = 170 + (H > 420 ? 16 : 0); rot = sin(T / 26) * .06; }
  const talking = mode == 'talk' && !sayEl.classList.contains('street') && sayEl.textContent != '...' && t < Math.min(60, sayEl.textContent.length * 1.5) && t % 8 < 4, hf = f == 'follow' ? 'calm' : f, P = headPic(hf, talking, T % 130 < 4, a), nod = Math.round(sin(T / 19) * 1.1 + (talking ? -1 : 0));
  if (!up) { tail(x - 34, y - 8, false); if (a.includes('two')) tail(x - 40, y - 4, true, 2); if (a.includes('tail') && t < 40) tail(x - 30, y - 14, false, 1); }
  ctx.save(); ctx.translate(Math.round(x), Math.round(y)); if (rot) ctx.rotate(rot); if (a.includes('purr')) ctx.translate(T % 2, 0); ctx.drawImage(bodyPic(), -75, -90); ctx.drawImage(P, -60, -174 + nod); ctx.restore();
  if (a.includes('purr') || f == 'love') for (let i = 0; i < 3; i++) { const k = (T + i * 22) % 66, X = Math.round(x + 40 + i * 9 + sin(k / 8) * 4), Y = Math.round(y - 90 - k); R(NEON, X, Y, 3, 3); R(NEON, X + 4, Y, 3, 3); R(NEON, X, Y + 2, 7, 2); R(NEON, X + 2, Y + 4, 3, 2); }
  return [x, y];
}

/* ---------- the bar ---------- */
const POLAX = i => W - 96 + i % 3 * 31 + (i > 2 ? 15 : 0), ORD = ['flat', 'nice', 'foam', 'cloud', 'spill'];
const photo = e => { const k = 'ph' + e; let c = keepPic.get(k); if (!c) { const [f, a] = { flat: ['stare', ''], nice: ['love', 'foamy'], foam: ['happy', 'foamy'], cloud: ['wide', 'foamy fluff'], spill: ['shut', ''] }[e], h = headPic(f, false, false, a); c = canvas(22, 21); const g = c.getContext('2d'); g.fillStyle = mix(HUE[e][0], '#2a3a3c', .45); g.fillRect(0, 0, 22, 21); g.imageSmoothingQuality = 'high'; g.drawImage(h, 8, 0, 104, 100, 0, 0, 22, 21); keepPic.set(k, c); } return c; };
let warm; function glowing(x, y) { // the beer is the lamp of this place
  if (!warm) { warm = canvas(190, 190); const g = warm.getContext('2d'); for (let j = 0; j < 190; j++) for (let i = 0; i < 190; i++) { const e = 1 - Math.hypot(i - 95, j - 95) / 95, q = Math.floor(e * e * 5 + dith(i, j)) / 5; if (e > 0 && q > 0) { g.fillStyle = `rgba(255,170,70,${q * .4})`; g.fillRect(i, j, 1, 1); } } }
  ctx.globalAlpha = Math.min(1, Beer.n / Beer.full); ctx.drawImage(warm, Math.round(x - 95), Math.round(y - 95)); ctx.globalAlpha = 1; }
function draw() {
  ctx.save(); if (jolt > .6) ctx.translate(Math.round((hash(T * 3) - .5) * jolt), Math.round((hash(T * 3 + 1) - .5) * jolt)); R('#15161d', -20, -20, W + 40, H + 40); drawScene();
  ORD.forEach((e, i) => { const x = POLAX(i), y = 72 + (i > 2 ? 36 : 0); if (!S.ends.includes(e)) { ctx.globalAlpha = .5; R('#0f1315', x, y, 26, 1); R('#0f1315', x, y + 30, 26, 1); R('#0f1315', x, y, 1, 31); R('#0f1315', x + 25, y, 1, 31); ctx.globalAlpha = 1; return; } R('#0f1315', x - 1, y - 1, 28, 33); R('#d9ceb4', x, y, 26, 31); R('#f2e8cc', x, y, 26, 1); ctx.drawImage(photo(e), x + 2, y + 2); R('#a33a4c', x + 12, y - 2, 3, 3); }); // one photo for each way the night can end
  const front = scene(); drawCat(); ctx.drawImage(front, 0, CY, W, H - CY, 0, CY, W, H - CY);
  if (mode != 'beer' && mode != 'serve') { const rx = W - 40; R(DARK, rx - 1, CY - 22, 35, 24); R('#4a2c33', rx, CY - 21, 33, 22); R('#7c4a48', rx, CY - 21, 33, 1); R('#241a20', rx + 3, CY - 17, 16, 14); for (let i = 0; i < 5; i++) R('#5d3a40', rx + 4, CY - 16 + i * 3, 14, 1); disc(Snd.radio ? '#ffd890' : '#5a4a48', rx + 26, CY - 14, 3); R('#ffd890', rx + 22, CY - 6, 8, 1); R(NEON, rx + 33, CY - 21, 1, 20); if (Snd.radio && Snd.ac) { const k = T % 50; if (k < 34) { R('#ffd890', rx + 12 + sin(k / 5) * 3, CY - 30 - k * .6, 3, 3); R('#ffd890', rx + 15 + sin(k / 5) * 3, CY - 38 - k * .6, 1, 9); } } }
  if (S.gift) { const x = CX - 68, y = CY + 5; rbox('#b8b4c8', x, y - 9, 17, 9, 3); disc('#f0a8b0', x + 12, y - 10, 2); R(INK, x + 14, y - 6, 1, 1); for (let i = 0; i < 9; i++) R('#f0a8b0', x - i, y - 3 + Math.round(sin(i / 2) * 1.5), 1, 1); R('#ffe08a', x + 5, y - 13, 3, 3); }
  if (mode == 'beer') { const f = Math.max(0, 1 - m / 12), d = f * f; ctx.save(); ctx.translate(Math.round(d * (W - TX + 170) + brew.pan), 0); machine(); ctx.restore(); stream(); glowing(brew.mx, brew.my + GH * .55); putGlass(glassPic(), brew.mx + brew.x, brew.my + brew.y + d * H * .6, tilt); }
  if (mode == 'serve') { const z = ease((m - 4) / 16), a = ease(m / 6), [x, y, t] = brew.from, d = ease((m - 2) / 12); ctx.save(); ctx.translate(Math.round(d * (W - TX + 170) + brew.pan), 0); machine(); ctx.restore(); const k = 1 + (.2 - 1) * z; if (z < 1) putGlass(shot, x + (CX + 24 - x) * z, y + (CY + 6 - GH * .2 - y) * z, t * (1 - a), k); else mug(CX + 24, CY + 6, brew.fill, brew.foam); }
  if (mode == 'drink') { const q = Math.min(1, m / 8), dn = Math.max(0, (m - 26) / 8), left = 1 - Math.min(1, Math.max(0, (m - 8) / 16)); mug(CX + 24 - (q - dn) * 20, CY + 6 - (q - dn) * 46, brew.fill * left, brew.foam); }
  if (mode == 'talk' && round && li < lines.length) { const t = T - cat.at, p = (cat.act || '').includes('push'); if (!p || t < 19) { const X = CX + 46 + (p ? Math.min(1, t / 14) * 18 : 0), Y = CY + 8 + (p && t > 14 ? (t - 14) ** 2 * 3 : 0); if (!pushed()) mug(Math.min(X, W - 50 + (p ? 20 : 0)), Y, 0, 0); } if (p && t < 20) { const px = Math.round(CX + 6 + Math.min(1, t / 14) * 22); rbox(COAT[1], px - 26, CY - 15, 30, 13, 4); R(COAT[3], px - 22, CY - 14, 22, 1); rbox(FUR[2], px, CY - 14, 16, 11, 4); R(FUR[3], px + 4, CY - 13, 8, 2); R(FUR[0], px + 11, CY - 9, 1, 4); } }
  bits.forEach(b => R(b.c, b.x - b.vx * late, b.y - b.vy * late, b.r || 2, b.r || 2)); ctx.restore(); place();
}
const pushed = () => lines.slice(0, li).some(l => (l[2] || '').includes('push'));
function place() { const s = SC / D; if (sayEl.classList.contains('vn')) { sayEl.style.left = '50%'; sayEl.style.top = (CY + 30) * s + 'px'; } else if (!sayEl.hidden) { const st = false, hh = sayEl.offsetHeight, ww = sayEl.offsetWidth / 2 + 6, lamp = st; let y = (CY - 174) * s; if (y - hh < 52) y = Math.max(hh + 52, y); if (lamp || y < hh + 40) y = (CY + 22) * s + hh; sayEl.style.left = Math.max(ww, Math.min(innerWidth - ww, (st ? 60 : CX) * s)) + 'px'; sayEl.style.top = y + 'px'; } if (!hintEl.hidden) hintEl.style.top = 62 * s + 'px'; if (!cardEl.hidden) cardEl.style.top = (CY + 18) * s + 'px'; }

/* ---------- hands: hold to pour ---------- */
let drag = null, fingerTilt = 0; const at = e => [e.clientX * D / SC, e.clientY * D / SC], tapped = () => { const P = brew, now = performance.now(); if (now - P.at < 140) return; P.at = now; P.hold = !P.hold; Snd.lid(); try { phone?.buzz(14); } catch { } };
cv.addEventListener('pointerdown', e => { Snd.wake(); const [x, y] = at(e); if (mode == 'beer') { if (drag) return; const real = phone && Shake.g; drag = { id: e.pointerId, x0: e.clientX, was: fingerTilt, go: 0, done: real }; if (real) tapped(); try { cv.setPointerCapture(e.pointerId); } catch { } return; }
  if (x > W - 46 && y > CY - 30 && y < CY + 6) { Snd.tune(); return; } if (mode == 'talk' && m > 6) { li++; if (li < lines.length) line(); else after(); } else if (mode == 'end' && m > 40) begin(); });
cv.addEventListener('pointermove', e => { if (!drag || e.pointerId != drag.id) return; const d = e.clientX - drag.x0; drag.go = Math.max(drag.go, Math.abs(d)); if (drag.go > 9) fingerTilt = Math.max(-1.4, Math.min(1.4, drag.was + d / 130)); });
const up = e => { if (!drag || e.pointerId != drag.id) return; if (!drag.done && drag.go <= 9 && mode == 'beer') tapped(); drag = null; }; cv.addEventListener('pointerup', up); cv.addEventListener('pointercancel', () => { drag = null; }); // with a finger instead of a phone: a tap is the lever, a slide is the glass
addEventListener('resize', () => { fit(); if (mode == 'beer') beerTime(); }); window.onHide = () => { save(); Snd.stream(0, 0); Snd.fizz(0); Snd.sleep(); try { phone?.motion(false); } catch { } }; window.onShow = () => { if (Snd.ac) Snd.wake(); if (mode == 'beer') beerTime(); }; document.addEventListener('visibilitychange', () => document.hidden ? onHide() : onShow());
let last = 0, acc = 0, late = 0, skip = 0; // late: how far the picture is behind the last step, 0 to 1
function frame(dt) { // the people move 30 times a second. The water, the ice and the picture as often as the screen allows
  acc = Math.min(acc + dt * 30, 3); let n = 0; while (acc >= 1) { acc--; n++; step(); } const live = mode == 'beer', t0 = performance.now(); late = 1 - acc; if (live) flow(dt); else if (mode != 'serve' && !n && !bits.length) return;
  const m0 = m; m = Math.max(0, m - late); draw(); m = m0; if (live) Beer.load(performance.now() - t0, dt);
}
function loop(now) { requestAnimationFrame(loop); const dt = Math.min(.1, (now - last) / 1000); if (dt < .003) return; if (dt < .0125 && Beer.ms > 6 && !skip) { skip = 1; return; } skip = 0; last = now; frame(dt); } fit(); begin(); try { phone?.fast?.(); } catch { } if (phone) Snd.wake(); requestAnimationFrame(loop);
