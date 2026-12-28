// Real cities. Every shop is its own place: its own front, room, owner, menu, thing to do, and thing to learn.
const FITS = {}, DAYTRIPS = {}, GUIDE = {}, MG = {}; // FITS[town][slot] = shop. DAYTRIPS[id] = a sight near a town. GUIDE[id] = one true thing.
const fit = (k = place, t = S.at) => FITS[t]?.[k], shopName = k => fit(k)?.n || SHOPS[k], signY = k => fit(k) ? 96 : SIGNY[k];
const guide1 = (id, land, t, p, src) => { GUIDE[id] = { land, t, p }; };
const knowsIt = id => !!S.guide?.[id];
function learn(id) { if (!GUIDE[id] || knowsIt(id)) return false; (S.guide ||= {})[id] = today(); gain(3); return true; }
const factCard = id => { const g = GUIDE[id]; return g ? `<div class="paper"><small>For your Guidebook</small>${g.t}</div><p>${g.p}</p>` : ''; };

/* ---------- drawing kit: what the shops are built from ---------- */
const K = {
  tiles(y0, y1, w, a, b, s = 8) { for (let y = y0; y < y1; y += s) for (let x = 0; x < w; x += s) R((x / s + (y - y0) / s) % 2 ? a : b, x, y, s, Math.min(s, y1 - y)); },
  planks(y0, y1, w, a, b) { R(a, 0, y0, w, y1 - y0); for (let y = y0; y < y1; y += 7) { R(b, 0, y, w, 1); for (let x = (y * 13) % 40; x < w; x += 46) R(b, x, y, 1, 7); } },
  wall(h, w, a, b, base) { R(a, 0, 0, w, h); for (let x = 0; x < w; x += 24) R(b, x, 0, 1, h); if (base) { R(base, 0, h - 22, w, 22); R(mix(base, '#ffffff', .3), 0, h - 22, w, 1); } R(mix(a, INK, .35), 0, h - 2, w, 2); },
  pattern(h, y0, w, a, b, c) { for (let y = y0; y < h; y += 12) for (let x = 0; x < w; x += 12) { R(a, x, y, 12, 12); R(b, x + 5, y + 1, 2, 10); R(b, x + 1, y + 5, 10, 2); R(c, x + 4, y + 4, 4, 4); R(c, x, y, 2, 2); R(c, x + 10, y + 10, 2, 2); } },
  shelf(x, y, w, c = '#a8743f') { R(INK, x, y, w, 4); R(c, x, y, w, 2); R(mix(c, INK, .4), x + 4, y + 4, 2, 4); R(mix(c, INK, .4), x + w - 6, y + 4, 2, 4); },
  jars(x, y, n, cs, w = 9) { for (let i = 0; i < n; i++) { const q = x + i * (w + 2); rbox(cs[i % cs.length], q, y - 12, w, 12, 2); R('#ffffff', q + 1, y - 10, 1, 7); rbox('#d9c08a', q + 1, y - 14, w - 2, 3, 1); } },
  fan(x, t = 0) { R(INK, x, 0, 1, 12); disc(INK, x, 13, 3); R('#8d95a8', x - 20, 12, 41, 2); R('#dfe4ee', x - 20, 12, 41, 1); },
  bulb(x, y, c = '#cf5743') { R(INK, x, 0, 1, y); rbox(c, x - 6, y, 13, 5, 1); R('#ffe9a8', x - 3, y + 5, 7, 2); },
  table(x, y, top = '#f4f0ea', leg = '#5a3a34') { R(INK, x + 11, y + 4, 4, 12); R(leg, x + 12, y + 4, 2, 11); R(INK, x + 5, y + 15, 16, 2); rbox(top, x, y, 26, 5, 2); R('#ffffff', x + 2, y + 1, 20, 1); },
  stool(x, y, c = '#cf5743') { rbox(c, x, y, 9, 4, 1); R(INK, x + 1, y + 4, 1, 7); R(INK, x + 7, y + 4, 1, 7); },
  frame(x, y, w, h, c, f) { box('#7a4f38', x, y, w, h); R('#fffaf0', x + 2, y + 2, w - 4, h - 4); ctx.save(); ctx.beginPath(); ctx.rect(x + 3, y + 3, w - 6, h - 6); ctx.clip(); R(c, x + 3, y + 3, w - 6, h - 6); f?.(x + 3, y + 3, w - 6, h - 6); ctx.restore(); },
  window(x, y, w, h, town) { box('#f3e8cf', x, y, w, h); ctx.save(); ctx.beginPath(); ctx.rect(x + 3, y + 3, w - 6, h - 6); ctx.clip(); ctx.translate(x + 3, y + 3); ctx.drawImage(gradient('sky' + phase(), SKY[phase()], w - 6, 26), 0, 0, w - 6, h - 6); ctx.drawImage(farLayer(town), -20, h - 66); ctx.restore(); R('#f3e8cf', x + Math.floor(w / 2) - 1, y + 1, 2, h - 2); },
  hang(x0, x1, y, f, gap = 14) { R('#5a3c30', x0, y, x1 - x0, 1); for (let x = x0 + 4, i = 0; x < x1 - 6; x += gap, i++) f(x, y + 1, i); },
  text(s, x, y, c, k = 1) { [...s].forEach((ch, i) => { const g = FONT3[ch]; if (g) [...g].forEach((r, j) => { for (let b = 0; b < 3; b++) if (+r >> 2 - b & 1) R(c, x + (i * 4 + b) * k, y + j * k, k, k); }); }); },
};
const FONT3 = { A: '25755', B: '65656', C: '34443', D: '65556', E: '74647', F: '74644', G: '34553', H: '55755', I: '72227', J: '11152', K: '55655', L: '44447', M: '57755', N: '65555', O: '25552', P: '65644', Q: '25563', R: '65655', S: '34216', T: '72222', U: '55557', V: '55552', W: '55775', X: '55255', Y: '55222', Z: '71247', '0': '75557', '1': '26227', '2': '71747', '3': '71717', '4': '55711', '5': '74717', '6': '74757', '7': '71122', '8': '75757', '9': '75717', '.': '00002', '-': '00700', '!': '22202', '&': '25353' };
const FRONT = { // shopfronts, 46 wide, drawn with their feet at y = 100. o: wall, trim, sign, word, dress(x) puts things in the window
  shophouse(x, o) { const y = 100 - 62, w = 46; R(INK, x - 1, y - 7, w + 2, 8); for (let i = 0; i < w; i += 3) { R(o.roof || '#b5603c', x + i, y - 6, 2, 6); R(mix(o.roof || '#b5603c', INK, .3), x + i + 2, y - 6, 1, 6); } box(o.wall, x, y, w, 34); R(mix(o.wall, '#ffffff', .4), x + 1, y + 1, w - 2, 1); [4, 18, 32].forEach(a => { rbox(o.trim, x + a, y + 6, 10, 19, 1); for (let j = 0; j < 14; j += 2) R(mix(o.trim, INK, .3), x + a + 1, y + 9 + j, 8, 1); R('#ffe2a0', x + a + 2, y + 4, 6, 3); R(INK, x + a + 5, y + 7, 1, 17); }); R(mix(o.wall, INK, .2), x + 1, y + 28, w - 2, 1); for (let i = 3; i < w - 3; i += 5) R(o.gem || '#f2c65a', x + i, y + 30, 2, 2); R('#3a2c3c', x, 72, w, 28); R(o.in || '#6a4c48', x + 2, 76, w - 4, 21); o.dress?.(x); [x, x + w - 5].forEach(q => { box(o.wall, q, 72, 5, 28); R(o.trim, q + 1, 92, 3, 6); }); },
  hdb(x, o) { const y = 26; box('#f1ebe0', x, y, 46, 48); if (o.paint) for (let j = 0; j < 4; j++) R(o.paint[j], x + 1, y + 1 + j * 12, 44, 12); for (let j = 0; j < 4; j++) { R(o.paint ? '#fffaf0' : o.trim, x + 1, y + 2 + j * 11, 44, 3); for (let i = 0; i < 4; i++) { R(isNight() && (i + j) % 3 ? '#ffd97a' : '#7f9fb4', x + 4 + i * 10, y + 6 + j * 11, 7, 5); if ((i + j) % 3 == 0) R(['#e0567a', '#4d93a0', '#f2b632'][i % 3], x + 4 + i * 10, y + 11 + j * 11, 5, 3); } } R(INK, x, 74, 46, 26); R(o.in || '#5f6a78', x + 1, 78, 44, 20); o.dress?.(x); [x, x + 42].forEach(q => box('#d9d2c4', q, 74, 4, 26)); },
  mall(x, o) { box(o.wall, x, 40, 46, 60); for (let i = 0; i < 5; i++) R(mix(o.wall, '#ffffff', .35), x + 2 + i * 9, 41, 3, 24); R(o.trim, x + 1, 62, 44, 9); R(INK, x, 71, 46, 1); R('#cfe8ec', x + 2, 73, 42, 26); R('#f2fbfb', x + 5, 74, 2, 24); o.dress?.(x); R(INK, x + 29, 73, 1, 27); },
  stall(x, o) { R(INK, x + 1, 60, 3, 40); R(INK, x + 42, 60, 3, 40); for (let j = 0; j < 12; j++) { const e = Math.floor(j * .4); for (let i = -e; i < 46 + e; i++) R(Math.floor((i + 60) / 6) % 2 ? o.wall : o.trim, x + i, 52 + j, 1, 1); } R(INK, x - 5, 64, 56, 1); R(o.in || '#7a5a50', x + 4, 66, 38, 16); o.dress?.(x); box(o.board || '#a8743f', x, 83, 46, 17); for (let i = 4; i < 44; i += 7) R(mix(o.board || '#a8743f', INK, .25), x + i, 85, 1, 14); },
  hut(x, o) { [4, 22, 40].forEach(a => { R(INK, x + a - 1, 88, 5, 12); R('#8a6a54', x + a, 88, 3, 12); }); box(o.wall, x, 60, 46, 29); for (let i = 4; i < 45; i += 5) R(mix(o.wall, INK, .22), x + i, 61, 1, 27); for (let j = 0; j < 17; j++) { const e = Math.round(j * .6); R(INK, x + 5 - e - 1, 43 + j, 36 + e * 2 + 2, 1); R(j % 3 ? o.roof || '#b98a54' : mix(o.roof || '#b98a54', INK, .25), x + 5 - e, 43 + j, 36 + e * 2, 1); } R(o.in || '#4a3440', x + 5, 65, 22, 13); o.dress?.(x); rbox(o.trim, x + 31, 67, 10, 21, 1); },
  barn(x, o) { box(o.wall, x, 48, 46, 52); for (let i = 0; i < 46; i += 3) R(mix(o.wall, INK, .15), x + i, 49, 1, 22); R(o.trim, x - 2, 44, 50, 8); R(INK, x - 2, 52, 50, 1); R('#3a3440', x + 3, 66, 40, 34); R(o.in || '#5a5468', x + 4, 67, 38, 31); o.dress?.(x); for (let j = 0; j < 4; j++) R('#8d95a8', x + 3, 62 + j, 40, 1); },
};
function fitRow(t) { const l = Object.keys(FITS[t]); return sprite('fit' + t + isNight(), l.length * SHOPW, 100, () => l.forEach((k, i) => { const s = FITS[t][k], x = i * SHOPW + 5; if (typeof s.front == 'function') s.front(x); else { const o = s.front; FRONT[o.kind](x, o); const w = Math.min(44, (o.word || '').length * 4 + 5), y = o.wy || { shophouse: 73, hdb: 75, mall: 63, stall: 66, hut: 54, barn: 45 }[o.kind]; if (o.word) { rbox(o.sign || '#1d6349', x + Math.floor(23 - w / 2), y, w, 9, 1); K.text(o.word, x + Math.floor(23 - w / 2) + 3, y + 2, o.ink || '#fff6e0'); } } })); }

/* ---------- inside ---------- */
function fitScene(k, W, H, t) {
  const s = fit(k), fl = H - 34 - FG; ctx.drawImage(cached(`fit${S.at}${k}${W}${H}${isNight()}`, W, H, () => s.room(fl, W, H)), 0, 0); s.live?.(fl, t, W);
  if (k == 'shelter') shopPets().forEach((p, i) => pet(p, 14 + i * 34 + Math.sin(t / 50 + i) * 5, fl + 14 + i % 2 * 5, t + i * 9, i % 2 ? 'sit' : 'walk', Math.cos(t / 50 + i) < 0));
  const c = s.counter || ['#9c6a48', '#b07a50', '#d9a872']; person(W - 52, fl + 6, ownerOf(k).look, t, false, true);
  ctx.drawImage(cached('fc' + S.at + k + W, 74, 40, () => { ctx.translate(0, 14); rbox(c[0], 2, 4, 72, 22, 1); if (c[3] == 'tiles') for (let x = 4; x < 72; x += 9) { R(c[1], x, 7, 8, 8); R(c[2], x + 3, 10, 2, 2); R(c[1], x, 16, 8, 8); R(c[2], x + 3, 19, 2, 2); } else for (let x = 8; x < 72; x += 12) box(c[1], x, 9, 10, 13); rbox(c[2], 0, 0, 74, 6, 1); s.onCounter?.(); ctx.translate(0, -14); }, true), W - 72, fl - 13);
  shopFolk(k); if (isNight()) R('rgba(30,18,60,.18)', 0, 0, W, H); s.lights?.(fl, W).forEach(([x, y, c]) => glow(x, y, 34, c || '#ffd97a', .08));
}
const ownerOf = k => { const s = fit(k), p = s.who && PEOPLE[s.who]; return p ? { name: p.name, look: p.look } : s.owner; };
const menuCard = k => { const m = fit(k)?.menu; return m ? `<h3>${fit(k).eat || 'Eat here'}</h3>${m.map((d, i) => `<div class="card flex"><div><b>${d[0]}</b><p>${d[3]}</p></div><button data-do="eatHere" data-v="${k}:${i}" ${S.coins < d[1] ? 'disabled' : ''}>${price(d[1])}</button></div>`).join('')}` : ''; };
const gameCard = id => { const g = MG[id], b = S.best?.[id]; return `<div class="card flex job">${ico('job', 40)}<div><b>${g.name}</b><p>${free('g_' + id) ? `Pays up to ${topPay('g_' + id)} coins` : 'Paid for today. Play for fun'}</p>${b != null ? `<p class="where">Your best: ${b}</p>` : ''}</div><button class="${free('g_' + id) ? '' : 'plain'}" data-do="mgOpen" data-v="${id}">${free('g_' + id) ? fit(place)?.game == id ? 'Help out' : 'Play' : 'Play'}</button></div>`; };
const fitCard = k => (fit(k).game ? gameCard(fit(k).game) : '') + menuCard(k);

/* ---------- mini games: one frame, many different games ---------- */
let mg = null; const mgFrom = { p: null };
function mgOpen(id) { const paid = free('g_' + id) && !MG[id].gift; if (paid && tired(15)) return; mgFrom.p = place == 'mg' ? mgFrom.p : place; mg = { id, paid, phase: 'ready', t: 0, pts: 0, max: 10, msg: '' }; place = 'mg'; bubble = null; closeSheet(); MG[id].init(mg); }
function mgEnd() { const g = MG[mg.id], k = 'g_' + mg.id, q = Math.max(0, Math.min(1, mg.pts / mg.max)); mg.phase = 'done'; mg.q = q; const old = S.best?.[mg.id], v = Math.round(Math.max(0, mg.pts)); mg.rec = v > (old ?? 0); (S.best ||= {})[mg.id] = Math.max(old ?? 0, v); if (mg.paid) { mg.pay = Math.round(topPay(k) * (.3 + q * .7)); S.shift[k] = VT(); S.shifts[k] = shifts(k) + 1; S.coins += mg.pay; S.book.work += mg.pay; tire(15); did('shift'); if (g.long) advance(1); } feed('fun', 14); gain(4 + Math.round(q * 5)); if (g.fact) mg.new = learn(g.fact); if (q > .55 && g.card) mg.card = sightCard(g.card); Sound.fx(q > .4 ? 'happy' : 'coin'); save(); draw(); top0(); }
const sightCard = id => { if (!unlocked('cards') || (S.sc ||= {})[id] || !prints()[id]) return null; S.sc[id] = 1; cardGain(id); return id; };
STAGE.mg = {
  title: () => MG[mg.id].title || MG[mg.id].name,
  scene() { const g = MG[mg.id]; if (mg.phase == 'go') { mg.t++; g.step?.(mg); } g.draw(mg); },
  tap(x, y) { if (mg.phase == 'go') MG[mg.id].tap?.(mg, x, y); },
  drag(x, y) { if (mg.phase == 'go') MG[mg.id].drag?.(mg, x, y); }, up() { if (mg?.phase == 'go') MG[mg.id].up?.(mg); },
  panel() { const g = MG[mg.id];
    if (mg.phase == 'ready') return `<h2>${g.name}</h2><p>${g.how}</p>${mgFrom.p == 'site' ? `<p class="where">${free('g_' + mg.id) ? `Pays up to ${topPay('g_' + mg.id)} coins today` : 'Paid for today. Play for fun'}${S.best?.[mg.id] != null ? `. Your best: ${S.best[mg.id]}` : ''}</p>` : ''}<button class="wide" data-do="mgGo">Start</button><button class="wide plain" data-do="mgOut">Not now</button>`;
    if (mg.phase == 'done') return `<h2>${mg.q > .85 ? pick(['Beautiful.', 'Like a local.']) : mg.q > .5 ? 'Not bad at all.' : 'They have seen worse.'}</h2><p>${g.score ? g.score(mg) : `${Math.round(mg.pts)} of ${mg.max}`}${mg.rec && mg.pts > 0 ? '. Your best yet' : ''}.</p>${mg.paid ? `<p>You earned ${mg.pay} coins.</p>` : ''}${mg.card ? `<div class="card flex">${cardPic ? '' : ''}<div><b>A card, for remembering</b><p>${prints()[mg.card].n} is in your Postmarks binder.</p></div></div>` : ''}${mg.new ? factCard(g.fact) : ''}${houseGame(mg.id) && mg.q < .3 ? '<p class="where">The house needs it a little better than that.</p>' : ''}<button class="wide" data-do="mgOut">Done</button>${houseGame(mg.id) && mg.q >= .3 ? '' : `<button class="wide plain" data-do="mgOpen" data-v="${mg.id}">Again${houseGame(mg.id) ? '' : ', for fun'}</button>`}`;
    return `<p class="big">${mg.msg}</p>${g.panel ? g.panel(mg) : ''}`; },
  back() { mgOut(); return true; },
};
function mgOut() { const id = mg.phase == 'done' && mg.q >= .3 && houseGame(mg.id) && mg.id; mg = null; place = mgFrom.p; mgFrom.p = null; if (id) houseAfter(id); if (SHOPS[place]) inShop.x = inShop.tx = W - 92; }
const mgSay = s => { if (mg.msg !== s) { mg.msg = s; if (tab == 'town' && place == 'mg') draw(); } };
const every = n => mg.t % n == 0, lerp = (a, b, k) => a + (b - a) * k;

/* ---------- a day out: sights you walk around ---------- */
let trip1 = null; // where you stand at a sight
const tripsHere = () => Object.keys(DAYTRIPS).filter(k => DAYTRIPS[k].near == S.at);
const site = () => DAYTRIPS[trip1.id], siteFeet = () => H > 290 ? Math.max(Math.floor(H * .5) + 62, H - 104) : Math.min(H - 10, Math.floor(H * .5) + 62);
function siteWalk(x, then) { trip1.tx = Math.max(6, Math.min(site().w - 26, x)); trip1.then = then || null; bubble = null; if (window.FAST) { trip1.x = trip1.tx; const f = trip1.then; trip1.then = null; f?.(); } }
function openSite(id) { if (tired(8)) return; trip1 = { id, x: 20, tx: 34, cam: 0, flip: false, then: null }; place = 'site'; tab = 'town'; dest = null; tire(5); if (!(S.sites ||= {})[id]) { S.sites[id] = today(); gain(12); remember(`Went to see ${DAYTRIPS[id].n}.`); } Sound.fx('go'); }
STAGE.site = {
  title: () => site().n,
  scene() {
    const s = site(), q = trip1, d = q.tx - q.x, dt = pace(q), v = Math.max(2.7, Math.abs(d) / 60, Math.min(4.6, finger.on ? Math.abs(d) / 13 : 0)) * dt, fy = siteFeet(); q.go = Math.abs(d) > Math.max(v, .6); if (q.go) { q.x += Math.sign(d) * v; q.flip = d < 0; } else { q.x = q.tx; if (q.then) { const f = q.then; q.then = null; f(); } }
    const want = Math.max(0, Math.min(Math.max(0, s.w - W), q.x - W / 2)); q.cam += (want - q.cam) * (1 - Math.pow(.86, dt)); const c = Math.round(q.cam); if (tab != 'town' || place != 'site' && !(chatting() && atSite)) return; LIGHTS = [];
    sky(W, fy, T); ctx.drawImage(cached(`site${q.id}${isNight()}${H}`, Math.max(s.w, W), H, () => s.draw(fy, Math.max(s.w, W), H), true), -c, 0); s.live?.(-c, fy, T);
    (s.folk || []).forEach((f, i) => person(f.x - c, fy + (f.y || 0), f.look, T + i * 41, false, q.x < f.x)); (s.boards || []).forEach(([x, id]) => { R('rgba(28,18,48,.28)', x - c, fy - 1, 22, 2); blit(sprite('fact' + knowsIt(id), 22, 26, () => { R('#5a3c30', 4, 12, 2, 13); R('#5a3c30', 15, 12, 2, 13); rbox(knowsIt(id) ? '#4d93a0' : '#1d6349', 0, 0, 21, 14, 2); [4, 7, 10].forEach((j, i) => R('#fff6e0', 3, j - 1, 15 - i * 3, 1)); }), x - c, fy - 25); });
    if (S.pets[0]) pet(S.pets[0], q.x - c + (q.flip ? 18 : -22), fy + 9, T, q.go ? 'walk' : 'sit', q.flip); person(q.x - c, fy + 10, YOU, T, q.go, q.flip); s.fore?.(-c, fy, T); if (isNight()) { R('rgba(24,22,84,.26)', 0, 0, W, H); (s.lamps || []).forEach(([x, y, cl, r]) => glow(x - c, fy - y, r || 30, cl || '#ffd27a', .12)); }
    $('#spots').style.transform = `translateX(${-c * cv.getBoundingClientRect().width / W}px)`;
  },
  tap(x) { siteWalk(x + trip1.cam - 6); },
  spots() { const s = site(), fy = siteFeet(); return (s.boards || []).map(([x, id]) => spotAt(x - 2, fy - 28, 26, 30, 'siteRead', id + ':' + x, knowsIt(id) ? '' : 'Read', '', 'aria-label="Read the sign"')).join('') + (s.folk || []).map((f, i) => spotAt(f.x - 5, fy - 30, 22, 32, 'siteTalk', i, f.tag || '', 'high2', 'aria-label="Talk"')).join('') + (s.acts || []).map((a, i) => spotAt(a.x, fy - a.h, a.w, a.h, 'siteAct', i, a.t, 'van')).join(''); },
  panel() { const s = site(), b = s.boards || [], n = b.filter(q => knowsIt(q[1])).length; return `<p class="big">${s.say}</p><p class="where">${n} of ${b.length} signs read</p>`; },
  back() { trip1 = null; place = null; return true; },
};
const dayCard = id => { const s = DAYTRIPS[id]; return `<div class="card flex"><canvas class="px mini" width="38" height="34" data-view="${s.view || id}"></canvas><div><b>${s.n}</b><p>${s.far}</p></div><button data-do="siteGo" data-v="${id}">Go</button></div>`; };
const dayList = () => tripsHere().length && unlocked('bus') ? `<h3>Day out from ${TOWNS[S.at].name}</h3>${tripsHere().map(dayCard).join('')}` : '';
const paintViews = () => document.querySelectorAll('canvas[data-view]').forEach(c => { if (c.done) return; c.done = 1; paintOn(c, () => { const v = VIEWS[c.dataset.view]; v ? v.call(VIEWS) : R('#cfe0b8', 0, 0, 38, 34); }); });

/* ---------- the bus stop, where days out begin ---------- */
const BUSX = 340, busSprite = () => sprite('busstop', 26, 36, () => { R(INK, 3, 4, 2, 32); rbox('#4d93a0', 0, 0, 14, 11, 2); R('#fff6e0', 3, 3, 8, 4); R('#cf5743', 4, 7, 2, 1); R('#cf5743', 8, 7, 2, 1); rbox('#a8743f', 8, 27, 17, 3, 1); R(INK, 10, 30, 2, 6); R(INK, 21, 30, 2, 6); });
const busDraw = (c, gy) => tripsHere().length && S.tut >= 9 ? [[gy + 8, () => { R('rgba(28,18,48,.28)', BUSX - c, gy + 7, 24, 2); blit(busSprite(), BUSX - c, gy - 28); }]] : [];
const busSpot = gy => tripsHere().length && unlocked('bus') ? spotAt(BUSX - 3, gy - 30, 30, 38, 'bus', '', 'Day out', 'van') : '';

/* ---------- the Guidebook ---------- */
function guidebook() { const ls = Object.keys(LANDS).filter(l => Object.values(GUIDE).some(g => g.land == l)), l = ls.includes(guideAt) ? guideAt : ls.includes(here()) ? here() : ls[0], all = Object.keys(GUIDE).filter(k => GUIDE[k].land == l), got = all.filter(knowsIt); return `${ls.length > 1 && !small() ? segs(ls.map(k => [k, LANDS[k].name]), l, 'gbLand') : ''}${small() ? `<p class="big">${got.length} true ${got.length == 1 ? 'thing' : 'things'} about this place</p>` : `<p class="big">${got.length} of ${all.length} true things about ${LANDS[l].name}</p>${meter(got.length, all.length)}`}<p>Shopkeepers teach you some, if you ask. The rest are on signs, and at the end of a job well done.</p>${got.map(k => `<div class="card"><h3>${GUIDE[k].t}</h3><p>${GUIDE[k].p}</p></div>`).join('')}`; }
let guideAt = '';
Object.assign(ICON, { guidebook() { rbox('#c9563c', 2, 1, 12, 15, 1); R('#fff6e0', 12, 2, 2, 12); R('#8f3a34', 3, 2, 1, 13); disc('#f2c65a', 8, 7, 3); disc('#4d93a0', 8, 7, 2); R('#8fb865', 7, 6, 2, 2); R('#f2c65a', 5, 12, 6, 1); } });

const CITY_DO = {
  mgOpen: id => { mgOpen(id); top0(); }, mgGo: () => { mg.phase = 'go'; mg.t = 0; MG[mg.id].go?.(mg); top0(); }, mgOut: () => { mgOut(); top0(); }, mgBtn: v => { if (mg?.phase == 'go') MG[mg.id].btn(mg, v); },
  eatHere: v => { const [k, i] = v.split(':'), d = fit(k).menu[i]; if (S.coins < d[1]) return no(`${d[0]} is ${d[1]} coins.`); S.coins -= d[1]; feed('food', d[2]); Sound.fx('happy'); did('cook'); toast(d[4] || `${d[0]}. ${pick(['You close your eyes for a second.', 'Gone in four minutes.', 'You will think about this in the van.'])}`); },
  fitTalk: k => shopWalk(W - 92, reach(() => { inShop.flip = false; const s = fit(k), o = ownerOf(k), id = (s.facts || []).find(f => !knowsIt(f)); Sound.fx('tap'); sheet(`<div class="flex">${face(o.look, 72)}<div><h2>${o.name}</h2><p>${s.job || ''}</p></div></div><div class="speech">${pick(s.says)}</div>${s.game ? `<button data-do="mgOpen" data-v="${s.game}">${MG[s.game].ask || 'Can I help?'}</button>` : ''}${askPress(k)}${id ? `<button class="${s.game ? 'plain' : ''}" data-do="fitAsk" data-v="${k}:${id}">${GUIDE[id].ask || 'Tell me something about this place'}</button>` : ''}<button class="plain" data-do="close">Just looking</button>`); })),
  fitAsk: v => { const [k, id] = v.split(':'), o = ownerOf(k); learn(id); feed('social', 10); did('talk'); Sound.fx('coin'); sheet(`<div class="flex">${face(o.look, 72)}<h2>${o.name}</h2></div>${factCard(id)}<button data-do="close">I did not know that</button>`); },
  siteGo: id => { openSite(id); closeSheet(); top0(); }, siteHome: () => { STAGE.site.back(); top0(); },
  siteRead: v => { const [id, x] = v.split(':'); siteWalk(+x + (trip1.x < +x ? -14 : 22), reach(() => { trip1.flip = trip1.x > +x; const n = learn(id); if (n) Sound.fx('coin'); sheet(`<h2>${GUIDE[id].t}</h2><p class="tale">${GUIDE[id].p}</p>${n ? '<p class="where">Copied into your Guidebook</p>' : ''}<button data-do="close">Read on</button>`); })); },
  siteTalk: i => { const f = site().folk[i]; siteWalk(f.x + (trip1.x < f.x ? -18 : 18), reach(() => { trip1.flip = trip1.x > f.x; if (f.npc == 'my_neo') return hotelNeo(); did('hello'); feed('social', 8); Sound.fx('tap'); sheet(`<div class="flex">${face(f.look, 72)}<h2>${f.name}</h2></div><div class="speech">${pick(f.says)}</div><button data-do="close">Nice to meet you</button>`); })); },
  siteAct: i => { const a = site().acts[i]; siteWalk(a.x + a.w / 2 - 6, reach(() => a.game ? mgOpen(a.game) : a.do())); },
  bus: () => walkTo(BUSX - 12, GY() + 14, reach(() => { sheet(`<h2>Where shall we go?</h2>${tripsHere().map(dayCard).join('')}<button class="plain" data-do="close">Stay in town</button>`); paintViews(); })),
  gbLand: l => { guideAt = l; top0(); },
};
