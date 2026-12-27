const $ = s => document.querySelector(s), KEY = 'home-roughly-1';
const fresh = () => ({ v: 1, coins: 60, at: 'pickle', trip: null, trips: 0, goods: {}, bag: ['armchair'], placed: [{ id: 'cot', x: 1, y: 6 }, { id: 'lantern', x: 9, y: 0 }],
  hearts: { pickle: 0, dust: 0, maple: 0 }, rider: null, met: {}, offer: null, cards: [], log: [], paint: 0, wall: 0, paints: [0], walls: [0], fast: false, report: null });
const valid = s => s && s.v === 1 && typeof s.coins === 'number' && TOWNS[s.at] && Array.isArray(s.placed) && Array.isArray(s.bag) && s.placed.every(p => DECOR[p.id]) && s.bag.every(i => DECOR[i]);
let S; try { const s = JSON.parse(localStorage.getItem(KEY)); S = valid(s) ? Object.assign(fresh(), s) : fresh(); } catch { S = fresh(); }
const save = () => localStorage.setItem(KEY, JSON.stringify(S));

let tab = 'drive', routeId = 'scenic', sel = -1, drag = null, T = 0;
const stats = () => { const o = { cozy: 0, plant: 0, music: 0, view: 0, odd: 0, store: 0 }; S.placed.forEach(p => { for (const k in o) o[k] += DECOR[p.id][k] || 0; }); return o; };
const cap = () => 8 + stats().store, load = () => Object.values(S.goods).reduce((a, b) => a + b, 0);
const add = (g, n) => { n = Math.min(n, cap() - load()); if (n > 0) S.goods[g] = (S.goods[g] || 0) + n; return Math.max(n, 0); };
const pick = a => a[Math.floor(Math.random() * a.length)];
const dur = m => m >= 60 ? `${m / 60} hours` : `${m} min`;

/* ---------- travel ---------- */
function depart(to) {
  const r = ROUTES.find(r => r.id == routeId), ms = r.min * 60000 / (S.fast ? 60 : 1);
  S.trip = { from: S.at, to, route: r.id, start: Date.now(), end: Date.now() + ms }; S.offer = null; save(); draw();
}
function arrive() {
  const r = ROUTES.find(r => r.id == S.trip.route), st = stats(), rd = S.rider && RIDERS[S.rider.id], out = [];
  S.at = S.trip.to; S.trip = null; S.trips++;
  const scale = r.id == 'long' ? 3 : r.id == 'scenic' ? 1.5 : .5;
  const coins = r.coins + Math.round((st.cozy + st.music * 2) * scale) + (S.rider?.id == 'pim' ? 10 : 0) - (S.rider?.id == 'bin' ? 2 : 0);
  S.coins += coins; out.push(`${coins} coins from odd jobs and tips`);
  const herbs = add('herbs', Math.ceil(st.plant * scale / 1.5) + (S.rider?.id == 'ivo' ? 2 : 0)); if (herbs) out.push(`${herbs} road herbs grown on the way`);
  let finds = r.finds + Math.floor(st.view / 3) + (['sol', 'bin'].includes(S.rider?.id) ? 1 : 0);
  while (finds-- > 0) {
    const k = Math.random(), left = POSTCARDS.map((_, i) => i).filter(i => !S.cards.includes(i));
    if (k < .3 && left.length) { const c = pick(left); S.cards.push(c); out.push(`New postcard: ${POSTCARDS[c].t}`); }
    else if (k < .7) { const g = pick(Object.keys(GOODS)); if (add(g, 1)) out.push(`${GOODS[g].name}, left at the roadside`); else { S.coins += 3; out.push('3 coins, as the hold was full'); } }
    else { const c = 3 + Math.floor(Math.random() * 6); S.coins += c; out.push(`${c} coins under a picnic table`); }
  }
  const story = pick(STORIES); S.log.unshift({ to: S.at, story }); S.log.length = Math.min(S.log.length, 20);
  let bye = null;
  if (rd && --S.rider.left <= 0) { S.bag.push(rd.gift); S.met[S.rider.id] = 2; bye = S.rider.id; S.rider = null; }
  S.report = { out, story, bye }; findRider(); save();
}
function findRider() {
  const st = stats(); S.offer = null; if (S.rider || S.trip) return;
  S.offer = Object.keys(RIDERS).find(k => S.met[k] !== 2 && st[RIDERS[k].stat] >= RIDERS[k].need) || null;
}
function report() {
  const { out, story, bye } = S.report, b = bye && RIDERS[bye];
  sheet(`<h2>You made it to ${TOWNS[S.at].name}</h2><p>${story}</p><h3>Picked up on the way</h3>${out.map(o => `<div class="row"><div>${o}</div></div>`).join('')}
  ${b ? `<h3>${b.name} got off here</h3><p>${b.bye}</p><p><b>${DECOR[b.gift].name}</b> is in your decor box.</p>` : ''}<button data-do="closeReport">Look around</button>`);
}

/* ---------- decorating ---------- */
const snap = (id, x, y) => { const d = DECOR[id]; x = Math.max(0, Math.min(COLS - d.w, x)); y = d.layer == 'ceil' ? 0 : d.layer == 'floor' || d.layer == 'rug' ? ROWS - d.h : Math.max(0, Math.min(ROWS - d.h - 1, y)); return { x, y }; };
const fits = (id, x, y, skip = -1) => { const d = DECOR[id]; return !S.placed.some((p, i) => { if (i == skip) return false; const e = DECOR[p.id]; if ((e.layer == 'rug') != (d.layer == 'rug')) return false; return x < p.x + e.w && p.x < x + d.w && y < p.y + e.h && p.y < y + d.h; }); };
function place(i) {
  const id = S.bag[i], d = DECOR[id];
  for (let y = d.layer == 'wall' ? 1 : 0; y < ROWS; y++) for (let x = 0; x <= COLS - d.w; x++) { const s = snap(id, x, y); if (fits(id, s.x, s.y)) { S.bag.splice(i, 1); S.placed.push({ id, ...s }); sel = S.placed.length - 1; findRider(); save(); return draw(); } }
  toast('No room for that. Move or box something first.');
}
function stow() {
  const id = S.placed[sel].id, s = DECOR[id].store || 0;
  if (load() > cap() - s) return toast('That is holding your goods. Sell some first.');
  S.bag.push(id); S.placed.splice(sel, 1); sel = -1; findRider(); save(); draw();
}

/* ---------- canvas ---------- */
const cv = $('#scene'); let W = 200, H = 142, SC = 2;
const thumb = {}; // cached sprite icons
function icon(id) {
  if (!thumb[id]) { const d = DECOR[id], c = document.createElement('canvas'); c.width = d.w * C; c.height = d.h * C; const old = ctx; ctx = c.getContext('2d'); DRAW[id](0, 0, 30); ctx = old; thumb[id] = [c.toDataURL(), Math.min(2, 56 / c.width) * c.width]; }
  return `<img alt="" src="${thumb[id][0]}" style="image-rendering:pixelated;width:${thumb[id][1]}px">`;
}
function resize() {
  const w = document.body.clientWidth, dpr = window.devicePixelRatio || 1; SC = Math.max(1, Math.floor(w * dpr / 184)); W = Math.ceil(w * dpr / SC);
  H = Math.min(150, Math.floor(innerHeight * dpr * .42 / SC)); cv.width = W; cv.height = H; cv.style.width = W * SC / dpr + 'px'; cv.style.height = H * SC / dpr + 'px'; ctx = cv.getContext('2d');
}
const room = () => ({ x: Math.floor((W - 182) / 2) + 4, y: Math.max(10, Math.floor((H - 64) / 2) - 2) });
const me = { x: 60, to: 60, wait: 60 }, guest = { x: 110, to: 110, wait: 20 };
const stroll = (a, w) => { if (a.wait-- > 0) return false; if (Math.abs(a.x - a.to) < 1) { a.to = 6 + Math.random() * (COLS * C - w - 12); a.wait = 80 + Math.random() * 200; return false; } a.x += Math.sign(a.to - a.x) * .5; return true; };
const YOU = { hair: '#5b3a2a', shirt: '#f2b632', hat: null };

function outside() {
  LIGHTS = []; const gy = H - 34, hor = gy - 16, tr = S.trip; sky(W, hor, T);
  let reg = S.at, p = 0, sc = 0;
  if (tr) { p = (Date.now() - tr.start) / (tr.end - tr.start); reg = p < .5 ? tr.from : tr.to; sc = T * 2; }
  land(reg, W, hor, gy, sc, T); R(GROUND[reg][0], 0, gy - 4, W, 8); if (tr) roadside(reg, W, gy, sc); else townSet(reg, Math.floor(W / 2), gy, T);
  R(GROUND[reg][1], 0, gy + 1, W, 3); R('#4d4a5c', 0, gy + 4, W, 24); R('#6b687a', 0, gy + 4, W, 1); for (let x = -(sc % 24); x < W; x += 24) R('#f2d37a', x, gy + 20, 12, 1);
  R(GROUND[reg][1], 0, gy + 28, W, H - gy); R(GROUND[reg][0], 0, gy + 28, W, 1);
  const x = Math.floor(W / 2) - 44, rd = S.rider && RIDERS[S.rider.id];
  LIGHTS = LIGHTS.filter(l => l[0] + l[2] < x || l[0] > x + 88 || l[1] + l[3] < gy - 32); // the RV hides windows behind it
  rv(x, gy + 14, T, !!tr, PAINTS[S.paint], stats(), rd, YOU);
  if (!tr) { person(x + 98, gy + 14, YOU, T, false, true); person(x - 18, gy + 11, TOWNS[S.at].local.look, T + 40); if (S.offer) { const o = RIDERS[S.offer]; o.raccoon ? raccoon(x - 42, gy + 13, T) : person(x - 36, gy + 13, o.look, T + 70); } }
  if (isNight()) { R('rgba(22,22,72,.42)', 0, 0, W, H); LIGHTS.forEach(l => R('#ffd97a', ...l)); if (tr) for (let i = 0; i < 40; i++) R(`rgba(255,240,170,${.32 - i * .008})`, x + 88 + i, gy + 3 - i * .1, 1, 6 + i * .22); }
  if (tr) { const d = Math.abs((p - .5) * (tr.end - tr.start)); if (d < 900) R(`rgba(24,20,40,${1 - d / 900})`, 0, 0, W, H); }
}
function inside() {
  LIGHTS = []; const o = room(), rw = COLS * C, rh = ROWS * C, wl = WALLS[S.wall], pt = PAINTS[S.paint], sk = SKY[phase()], reg = S.trip ? ((Date.now() - S.trip.start) / (S.trip.end - S.trip.start) < .5 ? S.trip.from : S.trip.to) : S.at, b = S.trip ? Math.floor(T / 9) % 2 : 0;
  sky(W, o.y + rh - 4, T); R(GROUND[reg][0], 0, o.y + rh - 4, W, 40); R('#4d4a5c', 0, o.y + rh + 12, W, H); for (let x = -(S.trip ? T * 2 % 24 : 0); x < W; x += 24) R('#f2d37a', x, o.y + rh + 24, 12, 1);
  o.y -= b;
  box(pt[1], o.x - 4, o.y - 5, rw + 8, rh + 14); box(pt[1], o.x + rw + 1, o.y + 22, 21, rh - 13); R(pt[2], o.x - 3, o.y + rh + 4, rw + 23, 3); box(sk[2], o.x + rw + 6, o.y + 26, 13, 15);
  [24, 134].forEach(a => { disc(INK, o.x + a, o.y + rh + 11 + b, 8); disc('#8d95a8', o.x + a, o.y + rh + 11 + b, 4); disc(INK, o.x + a, o.y + rh + 11 + b, 1); });
  R(INK, o.x - 1, o.y - 1, rw + 2, rh + 4); R(wl[1], o.x, o.y, rw, rh); for (let x = 0; x < rw; x += 8) R(wl[2], o.x + x, o.y, 4, rh); R('rgba(255,255,255,.18)', o.x, o.y, rw, 1);
  R('rgba(43,34,51,.25)', o.x, o.y + rh - 6, rw, 1); R('#7a4f30', o.x, o.y + rh - 2, rw, 5); R('#a8743f', o.x, o.y + rh - 2, rw, 1);
  if (tab == 'home' && (drag || sel >= 0)) for (let y = 0; y <= ROWS; y++) for (let x = 0; x <= COLS; x++) R('rgba(255,255,255,.4)', o.x + x * C, o.y + y * C - (y == ROWS ? 1 : 0));
  const order = S.placed.map((p, i) => i).sort((a, b) => (DECOR[S.placed[b].id].layer == 'rug') - (DECOR[S.placed[a].id].layer == 'rug'));
  for (const i of order) if (!drag || drag.i != i) { const p = S.placed[i]; DRAW[p.id](o.x + p.x * C, o.y + p.y * C, T, sk[1]); }
  const w1 = stroll(me, 12); if (!S.trip || S.rider) { if (!S.trip) person(o.x + me.x, o.y + rh, YOU, T, w1, me.to < me.x); }
  if (S.rider) { const w2 = stroll(guest, 16), r = RIDERS[S.rider.id]; r.raccoon ? raccoon(o.x + guest.x, o.y + rh, T, w2) : person(o.x + guest.x, o.y + rh, r.look, T + 50, w2, guest.to < guest.x); }
  if (S.trip) { R('#e8b48c', o.x + rw + 8, o.y + 32, 7, 7); R(YOU.hair, o.x + rw + 8, o.y + 30, 7, 3); R(INK, o.x + rw + 13, o.y + 35); }
  if (isNight()) S.placed.forEach(p => { if (['lantern', 'neon', 'stove', 'jukebox'].includes(p.id)) { const d = DECOR[p.id]; ctx.globalAlpha = .1; disc(p.id == 'neon' ? '#ff6fa0' : '#ffe08a', o.x + (p.x + d.w / 2) * C, o.y + (p.y + d.h / 2) * C, 14); ctx.globalAlpha = 1; } });
  const q = drag || S.placed[sel]; if (q) {
    const d = DECOR[q.id], X = o.x + q.x * C, Y = o.y + q.y * C, ok = !drag || fits(q.id, q.x, q.y, drag.i); if (drag) DRAW[q.id](X, Y, T, sk[1]);
    const c = ok ? '#ffe08a' : '#ff4d4d'; if (!ok) R('rgba(255,60,60,.35)', X, Y, d.w * C, d.h * C); R(c, X - 1, Y - 1, d.w * C + 2, 1); R(c, X - 1, Y + d.h * C, d.w * C + 2, 1); R(c, X - 1, Y, 1, d.h * C); R(c, X + d.w * C, Y, 1, d.h * C);
  }
}
const cell = e => { const r = cv.getBoundingClientRect(), o = room(); return [((e.clientX - r.left) / r.width * W - o.x) / C, ((e.clientY - r.top) / r.height * H - o.y) / C]; };
cv.onpointerdown = e => {
  if (tab != 'home') return; const [x, y] = cell(e); let hit = -1;
  S.placed.forEach((p, i) => { const d = DECOR[p.id]; if (x >= p.x && x < p.x + d.w && y >= p.y && y < p.y + d.h && (hit < 0 || d.layer != 'rug')) hit = i; });
  sel = hit; if (hit >= 0) { const p = S.placed[hit]; drag = { i: hit, id: p.id, x: p.x, y: p.y, dx: x - p.x, dy: y - p.y }; try { cv.setPointerCapture(e.pointerId); } catch {} } draw();
};
cv.onpointermove = e => { if (drag) { const [x, y] = cell(e); Object.assign(drag, snap(drag.id, Math.round(x - drag.dx), Math.round(y - drag.dy))); } };
cv.onpointerup = () => { if (drag) { if (fits(drag.id, drag.x, drag.y, drag.i)) { S.placed[drag.i].x = drag.x; S.placed[drag.i].y = drag.y; save(); } else toast('Something is already there.'); drag = null; } };
cv.onpointercancel = () => { drag = null; };

/* ---------- panels ---------- */
const chips = d => Object.keys(STATS).filter(k => d[k]).map(k => `<span class="stat" style="color:${STATS[k].color}">${STATS[k].name} +${d[k]}</span>`).join('');
const dot = g => `<i style="display:inline-block;width:12px;height:12px;background:${GOODS[g].color};border:2px solid #24352f;margin-right:8px"></i>`;
const left = () => { const s = Math.max(0, Math.ceil((S.trip.end - Date.now()) / 1000)), h = Math.floor(s / 3600), m = Math.floor(s / 60) % 60; return h ? `${h}h ${m}m` : m ? `${m}m ${s % 60}s` : `${s}s`; };
const roadNote = () => `<h2>On the road</h2><p>The shops can wait until you reach ${TOWNS[S.trip.to].name}.</p>`;
const VIEW = {
  drive() {
    const rd = S.rider && RIDERS[S.rider.id], ride = rd ? `<h3>Riding with ${rd.name}, ${rd.job}</h3><p>${rd.perk}. Getting off in ${S.rider.left} ${S.rider.left == 1 ? 'trip' : 'trips'}.</p>` : '';
    if (S.trip) return `<h2>Heading to ${TOWNS[S.trip.to].name}</h2><div class="bar"><i id="bar"></i></div><p><span id="left"></span> to go. You can close the app and the RV keeps driving.</p>${ride}<div class="pair"><button data-tab="home">Decorate while you wait</button></div>`;
    const r = ROUTES.find(r => r.id == routeId);
    return `<h2>Where to next?</h2><div class="choice">${ROUTES.map(q => `<button data-do="route" data-v="${q.id}" aria-pressed="${q.id == routeId}">${q.name}</button>`).join('')}</div><p>${r.blurb}. ${dur(r.min)}${S.fast ? ', sped up for testing' : ''}.</p><div style="height:12px"></div>
    ${Object.keys(TOWNS).filter(t => t != S.at).map(t => `<div class="row"><div><b>${TOWNS[t].name}</b><p>${TOWNS[t].blurb}</p></div><button data-do="go" data-v="${t}">Drive</button></div>`).join('')}${ride}`;
  },
  home() {
    const st = stats(), p = S.placed[sel], d = p && DECOR[p.id];
    return `${d ? `<h2>${d.name}</h2><p>${chips(d)}</p><p>Drag it to move it.</p><div class="pair"><button data-do="stow">Put in box</button><button class="plain" data-do="unsel">Done</button></div>` : `<h2>Decorate</h2><p>Tap or drag anything in the RV.</p>`}
    <h3>Decor box</h3>${S.bag.length ? `<div class="tray">${S.bag.map((id, i) => `<button data-do="place" data-v="${i}">${icon(id)}<span>${DECOR[id].name}</span></button>`).join('')}</div>` : '<p>Empty. Each town sells different things.</p>'}
    <h3>What your home does</h3>${Object.keys(STATS).map(k => `<div class="row"><div><b style="color:${STATS[k].color}">${STATS[k].name}</b><p>${STATS[k].does}</p></div><b>${st[k]}</b></div>`).join('')}
    <h3>Paint</h3><div class="pair">${PAINTS.map((q, i) => `<button class="swatch" data-do="paint" data-v="${i}" aria-label="${q[0]} paint" aria-pressed="${i == S.paint}" style="background:linear-gradient(${q[1]} 65%,${q[2]} 65%)"></button>`).join('')}</div>
    <h3>Wallpaper</h3><div class="pair">${WALLS.map((q, i) => `<button class="swatch" data-do="wall" data-v="${i}" aria-label="${q[0]} wallpaper" aria-pressed="${i == S.wall}" style="background:repeating-linear-gradient(90deg,${q[1]} 0 8px,${q[2]} 8px 16px)"></button>`).join('')}</div><p>New colors cost ${LOOK_PRICE} coins once, then they are yours.</p>`;
  },
  town() {
    if (S.trip) return roadNote();
    const t = TOWNS[S.at], h = S.hearts[S.at], f = FAVORS[S.at][h], o = S.offer && RIDERS[S.offer];
    const stock = Object.keys(DECOR).filter(k => DECOR[k].town == S.at);
    return `<h2>${t.name}</h2><p>${t.blurb}</p>
    ${o ? `<h3>${o.name}, ${o.job}, wants a ride</h3><p>${o.ask}</p><p>${o.perk}, for ${o.trips} trips.</p><div class="pair"><button data-do="ride">Welcome aboard</button></div>` : ''}
    <h3>${t.local.name}, ${t.local.job} <span style="color:#c9563c">${'♥'.repeat(h)}</span></h3>${f ? `<p>${f.ask}</p><div class="pair"><button data-do="favor" ${(S.goods[f.good] || 0) < f.n ? 'disabled' : ''}>Give ${f.n} ${GOODS[f.good].name.toLowerCase()} (have ${S.goods[f.good] || 0})</button></div><p>Pays ${f.pay} coins and brings new stock to the shop.</p>` : '<p>Nothing needed today. Good to see you, though.</p>'}
    <h3>Market, hold ${load()} of ${cap()}</h3>
    ${t.goods.map(g => `<div class="row"><div>${dot(g)}<b>${GOODS[g].name}</b><p>Made here. Sells for more elsewhere.</p></div><button data-do="buy" data-v="${g}" ${S.coins < GOODS[g].buy || load() >= cap() ? 'disabled' : ''}>Buy ${GOODS[g].buy}</button></div>`).join('')}
    ${Object.keys(S.goods).filter(g => S.goods[g] > 0).map(g => `<div class="row"><div>${dot(g)}<b>${GOODS[g].name} x${S.goods[g]}</b></div><button class="plain" data-do="sell" data-v="${g}">Sell ${GOODS[g].at[S.at]}</button></div>`).join('')}
    <h3>Decor shop</h3>${stock.filter(k => DECOR[k].need <= h).map(k => `<div class="row"><span style="width:58px;text-align:center">${icon(k)}</span><div><b>${DECOR[k].name}</b><p>${chips(DECOR[k])}</p></div><button data-do="decor" data-v="${k}" ${S.coins < DECOR[k].price ? 'disabled' : ''}>${DECOR[k].price}</button></div>`).join('')}
    ${stock.some(k => DECOR[k].need > h) ? `<p>Help ${t.local.name} to see more.</p>` : ''}`;
  },
  journal() {
    return `<h2>Postcards, ${S.cards.length} of ${POSTCARDS.length}</h2><div style="height:10px"></div>${S.cards.length ? `<div class="cards">${S.cards.map(i => `<div><canvas data-card="${i}" width="48" height="32"></canvas>${POSTCARDS[i].t}</div>`).join('')}</div>` : '<p>They turn up along the road. Longer routes have more.</p>'}
    <h3>Passengers</h3>${Object.keys(RIDERS).map(k => { const r = RIDERS[k]; return `<div class="row"><div><b>${S.met[k] ? `${r.name}, ${r.job}` : 'Someone new'}</b><p>${S.met[k] == 2 ? `Left you the ${DECOR[r.gift].name.replace(/^Pim's/, '')}` : S.met[k] ? 'On board now' : `Likes a home with ${STATS[r.stat].name} ${r.need}`}</p></div></div>`; }).join('')}
    <h3>Travel log</h3>${S.log.length ? S.log.map(l => `<div class="row"><div><b>To ${TOWNS[l.to].name}</b><p>${l.story}</p></div></div>`).join('') : '<p>Nothing yet. Go somewhere.</p>'}
    <h3>Settings</h3><div class="row"><div><b>Speed up trips</b><p>For testing. A 30 minute drive takes 30 seconds.</p></div><button class="${S.fast ? '' : 'plain'}" data-do="fast" aria-pressed="${S.fast}">${S.fast ? 'On' : 'Off'}</button></div>
    <div class="row"><div><b>Backup</b><p>Copy your save, or paste one in.</p></div><button class="plain" data-do="backup">Open</button></div>
    <div class="row"><div><b>Start over</b><p>Erases everything on this phone.</p></div><button class="plain" data-do="reset">Erase</button></div>`;
  },
};
function postcard(c) { const g = c.getContext('2d'), i = +c.dataset.card, q = POSTCARDS[i].c, f = (k, ...r) => { g.fillStyle = k; g.fillRect(...r); }; f(q[0], 0, 0, 48, 32); f('#fff6d6', 6 + hash(i) * 32, 5, 5, 5);
  for (let x = 0; x < 48; x++) { const h = 9 + Math.sin(x / (4 + i) + i * 2) * 4; f(q[2], x, 32 - h, 1, h); }
  if (i == 0) { f(q[1], 23, 10, 3, 18); f(q[1], 20, 4, 9, 9); } else if (i == 2) for (let x = 0; x < 48; x += 5) { f(q[1], x, 17, 2, 9); f(q[1], x, 19, 5, 1); } else if (i == 3) { f(q[2], 10, 14, 26, 12); f(q[1], 19, 8, 9, 4); f(q[1], 27, 5, 4, 4); f(q[1], 20, 12, 1, 2); f(q[1], 26, 12, 1, 2); } else if (i == 5) { f(q[1], 14, 14, 20, 11); f('#ffe08a', 21, 18, 4, 7); } else if (i == 7) { f(q[2], 10, 13, 28, 13); f(q[1], 10, 10, 28, 4); f('#fff', 20, 17, 8, 9); } else for (let y = 0; y < 3; y++) f(q[1], 0, 17 + y * 3, 48, 1 + y % 2); }
function draw() {
  $('#place').textContent = S.trip ? `${TOWNS[S.trip.from].name} to ${TOWNS[S.trip.to].name}` : TOWNS[S.at].name; $('#purse').textContent = `${S.coins} coins`;
  const m = $('#panel'), y = m.scrollTop, x = $('.tray')?.scrollLeft || 0; m.innerHTML = VIEW[tab](); m.scrollTop = y; if ($('.tray')) $('.tray').scrollLeft = x;
  $('#tabs').innerHTML = [['drive', 'Drive'], ['home', 'Home'], ['town', S.offer && !S.trip ? 'Town !' : 'Town'], ['journal', 'Journal']].map(([k, n]) => `<button data-tab="${k}" ${k == tab ? 'aria-current="page"' : ''}>${n}</button>`).join('');
  document.querySelectorAll('[data-card]').forEach(postcard); progress();
}
function progress() { if (S.trip && $('#bar')) { $('#bar').style.width = Math.max(0, Math.min(100, (Date.now() - S.trip.start) / (S.trip.end - S.trip.start) * 100)) + '%'; $('#left').textContent = left(); } }
const sheet = h => { $('#card').innerHTML = h; $('#sheet').hidden = false; }, closeSheet = () => { $('#sheet').hidden = true; if (S.report) { S.report = null; save(); } draw(); };
let tt; const toast = m => { $('#toast').textContent = m; $('#toast').classList.add('on'); clearTimeout(tt); tt = setTimeout(() => $('#toast').classList.remove('on'), 2200); };
const recolor = (key, own, i) => { if (!S[own].includes(i)) { if (S.coins < LOOK_PRICE) return toast(`That costs ${LOOK_PRICE} coins.`); S.coins -= LOOK_PRICE; S[own].push(i); } S[key] = i; };
const DO = {
  route: v => { routeId = v; }, go: v => { sel = -1; depart(v); }, place: v => place(+v), stow, unsel: () => { sel = -1; },
  paint: v => recolor('paint', 'paints', +v), wall: v => recolor('wall', 'walls', +v),
  buy: g => { if (S.coins >= GOODS[g].buy && load() < cap()) { S.coins -= GOODS[g].buy; add(g, 1); } },
  sell: g => { if (S.goods[g] > 0) { S.goods[g]--; S.coins += GOODS[g].at[S.at]; } },
  decor: k => { if (S.coins >= DECOR[k].price) { S.coins -= DECOR[k].price; S.bag.push(k); toast(`${DECOR[k].name} is in your decor box.`); } },
  favor: () => { const f = FAVORS[S.at][S.hearts[S.at]]; if (f && S.goods[f.good] >= f.n) { S.goods[f.good] -= f.n; S.coins += f.pay; S.hearts[S.at]++; sheet(`<h2>${TOWNS[S.at].local.name} is delighted</h2><p>${f.thanks}</p><p>${f.pay} coins earned, and there is new decor in the shop.</p><button data-do="close">Lovely</button>`); } },
  ride: () => { const k = S.offer; if (k) { S.rider = { id: k, left: RIDERS[k].trips }; S.met[k] = 1; S.offer = null; toast(`${RIDERS[k].name} is on board.`); } },
  fast: () => { S.fast = !S.fast; },
  backup: () => sheet(`<h2>Backup</h2><p>Copy this text somewhere safe. To restore, replace it with a saved one.</p><textarea id="dump" aria-label="Save data">${btoa(JSON.stringify(S))}</textarea><button data-do="restore">Restore from this text</button><button class="plain" data-do="close">Close</button>`),
  restore: () => { try { const s = JSON.parse(atob($('#dump').value.trim())); if (!valid(s)) throw 0; S = Object.assign(fresh(), s); sel = -1; closeSheet(); toast('Save restored.'); } catch { toast('That text is not a complete save.'); } },
  reset: () => sheet('<h2>Erase this game?</h2><p>Your RV, decor and postcards will be gone for good.</p><button data-do="wipe">Erase and start over</button><button class="plain" data-do="close">Keep playing</button>'),
  wipe: () => { S = fresh(); sel = -1; tab = 'drive'; closeSheet(); }, close: closeSheet, closeReport: () => { tab = 'town'; closeSheet(); $('#panel').scrollTop = 0; },
};
document.addEventListener('click', e => {
  const b = e.target.closest('button'); if (!b || b.disabled) return;
  if (b.dataset.tab) { tab = b.dataset.tab; sel = -1; draw(); $('#panel').scrollTop = 0; } else if (b.dataset.do) { DO[b.dataset.do](b.dataset.v); save(); draw(); }
});
window.onBack = () => { if (!$('#sheet').hidden) { closeSheet(); return true; } if (tab != 'drive') { tab = 'drive'; sel = -1; draw(); return true; } return false; }; // called by the Android back button

let last = 0, sec = 0;
function frame(now) {
  requestAnimationFrame(frame); if (now - last < 32) return; last = now; T++;
  if (S.trip && Date.now() >= S.trip.end) { arrive(); drag = null; draw(); }
  if (S.report && $('#sheet').hidden) report();
  tab == 'home' ? inside() : outside();
  if (now - sec > 500) { sec = now; progress(); }
}
addEventListener('resize', () => { resize(); });
resize(); draw(); requestAnimationFrame(frame);
