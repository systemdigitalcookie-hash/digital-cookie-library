const $ = s => document.querySelector(s), KEY = 'home-roughly-1';
settleLands(); landEvents();
const townZero = () => Object.fromEntries(Object.keys(TOWNS).map(t => [t, 0]));
const fresh = () => ({ v: 1, pm: {}, coins: 120, at: 'my_port', trip: null, trips: 0, goods: { herbs: 2 }, bag: [], small: 1, un: {}, step: 0, stepDay: 0, placed: [{ id: 'cot', x: 0, y: 6 }, { id: 'lantern', x: 8, y: 0 }, { id: 'hob', x: 14, y: 5 }, { id: 'tv', x: 11, y: 1 }, { id: 'shower', x: 18, y: 4 }], kit: true, kit2: true, energy: 90, wants: null, saga: {}, epAt: -1, shift: {}, shifts: {}, sur: null, deal: -1, peek: -1, meal: null, rest: -1,
  hearts: townZero(), rider: null, met: {}, offer: null, cards: [], log: [], paint: 0, wall: 0, paints: [0], walls: [0], fast: false, report: null,
  seen: ['my_port'], open: [...LANDS.my.first], friends: {}, talked: {}, quest: 0, xp: 0, pets: [], bond: {}, petted: {}, up: { engine: 0, rack: 0, solar: 0, loft: 0 }, job: null, jobAt: -1, jobs: 0, rides: 0, music: true, sfx: true, tut: 9, tutSeen: false, tips: ['hold', 'walk', 'decor', 'garden', 'shelter'],
  clock: 1, office: 0, officeYears: 0, name: '', left: 0, queue: [], broke: 0, flags: {}, roads: [], life: [], bill: null, nightAt: -1, partner: null, since: 0, wed: 0, kissed: -1, kids: [], kidWay: null,
  pack: {}, seeds: { radish: 3 }, plots: [null, null, null], found: {}, forage: null, lures: null, gifted: {}, likes: {}, fest: -1,
  stall: {}, gear: { stall: 0, soil: 0, rod: 0, basket: 0 }, book: { last: 120, in: 0, out: 0, work: 0, market: 0 }, ledger: null,
  lines: {}, myst: {}, story: {}, songs: [], tune: null, had: {}, fans: 10, posts: [], posted: null, shots: {}, shot0: {}, brief: null, briefs: 0, trophies: {}, favAt: -1, crossed: 0, landed: ['my'], miles: 0, kinds: {}, liked: {} });
const valid = s => s && s.v === 1 && typeof s.coins === 'number' && TOWNS[s.at] && Array.isArray(s.placed) && Array.isArray(s.bag) && s.placed.every(p => DECOR[p.id]) && s.bag.every(i => DECOR[i]);
function migrate(s) { if (s.un === undefined && s.office != null && s.at == 'pickle') return Object.assign(fresh(), { name: clean(s.name, '') }); if (!s.seen) { s.seen = [...new Set(['pickle', s.at, ...(s.log || []).map(l => l.to)])]; s.rides = Object.values(s.met || {}).filter(v => v == 2).length; } const o = Object.assign(fresh(), s); if (s.small === undefined) o.small = 0; if (s.un === undefined) { o.un = null; o.step = 99; if (!s.landed) o.landed = ['us']; if (!s.open) o.open = ['pickle', 'dust', 'maple']; if (o.tut < 9) o.queue.push('lookout'); } o.tut = Math.max(9, o.tut); if (!s.kit2) o.bag.push('shower'); if (!s.kit) { o.bag.push('hob', 'tv'); if (o.quest == 0) o.goods.herbs = (o.goods.herbs || 0) + 2; } if (s.tut === undefined && (o.trips || o.quest || o.trip)) o.tut = 9; o.hearts = Object.assign(townZero(), s.hearts); o.up = Object.assign(fresh().up, s.up); (o.landed || []).forEach(l => LANDS[l]?.first.forEach(t => { if (!o.open.includes(t)) o.open.push(t); }));
  if (s.clock === undefined) { const d = o.trips || 0; Object.assign(o, { clock: d * 4 + 1, left: d, office: null, name: 'Theo', life: [{ day: d + 1, t: 'Looked in the mirror and thought: I really did leave that job.' }], talked: {}, petted: {}, wants: null, epAt: -1, rest: -1, deal: -1, jobAt: -1 }); if (o.trip) { o.trip.start = Date.now(); o.trip.end = Date.now() + 8000; } if (s.tut === undefined || o.tut >= 9) o.tut = 9; }
  if (!s.book) o.book.last = o.coins; if (s.landed === undefined) { if (o.tut >= 9) o.queue.push('lookout'); [...o.bag, ...o.placed.map(p => p.id), ...o.pets].forEach(k => { o.had[k] = 1; }); }
  if (typeof s.energy != 'number') o.energy = 80; delete o.needs; delete o.needAt;
  o.name = clean(o.name, ''); o.kids.forEach(k => { k.name = clean(k.name, 'Robin'); }); return o; }
let S; try { const s = JSON.parse(localStorage.getItem(KEY)); S = valid(s) ? migrate(s) : fresh(); } catch { S = fresh(); }
const save = () => { tally(); localStorage.setItem(KEY, JSON.stringify(S)); };

let tab = 'town', place = null, seg = 'home', talk = null, showMe = false, dest = null, routeId = 'scenic', sel = -1, drag = null, T = 0;
const stats = () => { const o = { cozy: 0, plant: 0, music: 0, view: 0, odd: 0, store: 0 }; S.placed.forEach(p => { for (const k in o) o[k] += DECOR[p.id][k] || 0; }); S.pets.forEach(p => { if (PETS[p].kind == 'cat') o.cozy += bonded(p) ? 3 : 2; }); return o; };
const bonded = p => (S.bond[p] || 0) >= 5, rows = () => S.up.loft ? 13 : 8, petCap = () => S.up.loft ? 4 : 2;
const level = () => { let n = 1, x = S.xp; while (x >= 50 * n) { x -= 50 * n; n++; } return { n, x, of: 50 * n }; };
function gain(xp) { const a = level().n; S.xp += xp; const b = level().n; if (b > a) { let c = 0; for (let i = a + 1; i <= b; i++) c += i * 5; S.coins += c; setTimeout(() => { toast(`Road level ${b}. ${c} coins from grateful regulars.`); Sound.fx('happy'); }, 500); } }
const hearts = p => FRIEND_AT.filter(n => (S.friends[p] || 0) >= n).length, localOf = t => Object.keys(PEOPLE).find(k => PEOPLE[k].town == t);
const GOAL = { placed: n => [S.placed.length, n], visit: t => [S.seen.includes(t) ? 1 : 0, 1], favors: (t, n) => [S.hearts[t], n], friend: (p, n) => [hearts(p), n], cozy: n => [stats().cozy, n], pet: n => [S.pets.length, n], up: (k, n) => [S.up[k], n], rides: n => [S.rides, n], allfavors: n => [Object.values(S.hearts).reduce((a, b) => a + b, 0), n], found: k => [S.found[k] ? 1 : 0, 1], mystery: t => [solved(t) ? 1 : 0, 1], photo: t => [(S.shots[t] || 0) - (S.shot0[t] || 0), 1], own: k => [S.had[k] || S.bag.includes(k) || S.placed.some(p => p.id == k) ? 1 : 0, 1], flag: k => [S.flags[k] ? 1 : 0, 1],
  allfriends: n => [Object.keys(PEOPLE).reduce((a, p) => a + hearts(p), 0), n] };
const goal = q => GOAL[q.goal[0]](...q.goal.slice(1)), questReady = () => { const q = questNow(); if (!q || !unlocked('mail')) return false; const [a, b] = goal(q); return a >= b; };
const cap = () => 8 + stats().store + S.up.rack * 4, load = () => Object.values(S.goods).reduce((a, b) => a + b, 0);
const add = (g, n) => { S.had[g] = 1; n = Math.min(n, cap() - load()); if (n > 0) S.goods[g] = (S.goods[g] || 0) + n; return Math.max(n, 0); };
const pick = a => a[Math.floor(Math.random() * a.length)];

/* ---------- travel ---------- */
function depart(to) {
  const r = ROUTES.find(r => r.id == routeId); S.coins -= Math.min(S.coins, S.tut < 9 ? 0 : fuel(r));
  S.trip = { from: S.at, to, route: r.id, start: Date.now(), end: Date.now() + r.secs * 1000 }; S.offer = null; place = null; talk = null; Sound.fx('go'); save(); draw();
}
function arrive() {
  const r = routeOf(S.trip.route), st = stats(), rd = S.rider && RIDERS[S.rider.id], out = [];
  S.at = S.trip.to; S.trip = null; S.trips++; firstLanding(here()); if (!S.seen.includes(S.at)) S.seen.push(S.at); tire(r.parts ? r.parts * 7 : 18); r.parts ? advance(r.parts) : toMorning(); trail.length = 0;
  const scale = r.id == 'long' ? 3 : r.id == 'scenic' ? 1.5 : .5;
  const coins = Math.round((r.coins + (st.cozy + st.music * 2) * scale) * (1 + S.up.solar * .2) * (mealFx('coins') ? 1.25 : 1)) + (S.rider?.id == 'pim' ? 10 : 0) - (S.rider?.id == 'bin' ? 2 : 0);
  S.coins += coins; out.push(`${coins} coins from odd jobs and tips`);
  if (S.job?.to == S.at) { S.coins += S.job.pay; S.jobs++; out.push(`Parcel delivered: ${S.job.pay} coins`); S.job = null; gain(20); }
  if (r.id == 'bridge') learn('sg_bridge'); gain({ highway: 8, scenic: 20, long: 45, ferry: 40, bridge: 15 }[r.id]);
  const herbs = add('herbs', Math.ceil(st.plant * scale / 1.5) + (S.rider?.id == 'ivo' ? 2 : 0)); if (herbs) out.push(`${herbs} road herbs grown on the way`);
  let finds = r.finds + (mealFx('find') ? 1 : 0) + Math.floor(st.view / 3) + (['sol', 'bin'].includes(S.rider?.id) ? 1 : 0) + S.pets.reduce((a, p) => a + (PETS[p].kind == 'dog' ? bonded(p) ? 2 : 1 : 0), 0);
  while (finds-- > 0) {
    const k = Math.random(), left = POSTCARDS.map((_, i) => i).filter(i => !S.cards.includes(i));
    if (k < .3 && left.length) { const c = pick(left); S.cards.push(c); out.push(`New postcard: ${POSTCARDS[c].t}`); }
    else if (k < .7) { const g = pick([...landGoods(here()), 'herbs']); if (add(g, 1)) out.push(`${GOODS[g].name}, left at the roadside`); else { S.coins += 3; out.push('3 coins, as the hold was full'); } }
    else { const c = 3 + Math.floor(Math.random() * 6); S.coins += c; out.push(`${c} coins under a picnic table`); }
  }
  const story = pick(r.id == 'ferry' ? SEA_STORIES : STORIES); S.log.unshift({ to: S.at, story }); S.log.length = Math.min(S.log.length, 20);
  let bye = null;
  if (rd && --S.rider.left <= 0) { S.bag.push(rd.gift); S.met[S.rider.id] = 2; S.rides++; bye = S.rider.id; S.rider = null; }
  S.report = { out, story, bye }; if (S.meal && --S.meal.left <= 0) S.meal = null; you.x = you.tx = 134; you.then = null; cam = 0; findRider(); newSurprise(); newWants(); save();
}
function findRider() {
  const st = stats(); S.offer = null; if (S.rider || S.trip || !unlocked('rides')) return;
  S.offer = Object.keys(RIDERS).find(k => S.met[k] !== 2 && st[RIDERS[k].stat] >= RIDERS[k].need) || null;
}
function report() {
  const { out, story, bye } = S.report, b = bye && RIDERS[bye];
  sheet(`<h2>You made it to ${TOWNS[S.at].name}</h2><p>${story}</p><ul class="list">${out.map(o => `<li>${o}</li>`).join('')}</ul>
  ${b ? `<div class="card flex">${b.raccoon ? '' : face(b.look)}<div><b>${b.name} got off here</b><p>${b.bye} The ${DECOR[b.gift].name.replace(/^Pim's /, '')} is in your decor box.</p></div></div>` : ''}${S.report.lesson ??= roadLesson()}<button data-do="closeReport">Look around</button>`); Sound.fx('arrive');
}

/* ---------- decorating ---------- */
const snap = (id, x, y) => { // with an upper deck, items belong to whichever floor they are nearest
  const d = DECOR[id], up = S.up.loft && y + d.h / 2 < 5, base = S.up.loft && !up ? 5 : 0, tall = up ? 5 : 8; x = Math.max(0, Math.min(COLS - d.w, x));
  return { x, y: d.layer == 'ceil' ? base : d.layer == 'floor' || d.layer == 'rug' ? base + tall - d.h : Math.max(base, Math.min(base + tall - d.h - 1, y)) };
};
const fits = (id, x, y, skip = -1) => { const d = DECOR[id]; return !S.placed.some((p, i) => { if (i == skip) return false; const e = DECOR[p.id]; if ((e.layer == 'rug') != (d.layer == 'rug')) return false; return x < p.x + e.w && p.x < x + d.w && y < p.y + e.h && p.y < y + d.h; }); };
function place2(i) {
  const id = S.bag[i], d = DECOR[id];
  for (let y = d.layer == 'wall' ? 1 : 0; y < rows(); y++) for (let x = 0; x <= COLS - d.w; x++) { const s = snap(id, x, y); if (fits(id, s.x, s.y)) { S.bag.splice(i, 1); S.placed.push({ id, ...s }); sel = S.placed.length - 1; Sound.fx('place'); findRider(); save(); return draw(); } }
  no('No room for that. Move or box something first.');
}
function stow() {
  const id = S.placed[sel].id, s = DECOR[id].store || 0;
  if (load() > cap() - s) return no('That is holding your goods. Sell some first.');
  S.bag.push(id); S.placed.splice(sel, 1); sel = -1; Sound.fx('lift'); findRider(); save(); draw();
}
const no = m => { Sound.fx('no'); toast(m); };

/* ---------- canvas ---------- */
const cv = $('#scene'); let W = 200, H = 150, SC = 2, world;
const decorIcon = (id, max = 60) => { const d = DECOR[id], s = Math.min(2, max / (d.w * C), max / (d.h * C)); return `<img class="px" alt="" src="${url('d' + id, () => { const c = decorSprite(id, 30, '#8fc3d6')[0]; return paintOn(canvas(d.w * C + 2, d.h * C + 1), () => ctx.drawImage(c, -2, -3)); })}" width="${Math.round((d.w * C + 2) * s)}" height="${Math.round((d.h * C + 1) * s)}">`; };
let FG = 0, big = null; const inNine = () => tab == 'town' && place == 'house' && S.office == null, roomy = () => tab == 'town' && (!place || place == 'site') && S.office == null, chatting = () => tab == 'town' && (place == 'talk' && !!talk || place == 'ep' && !!ep) && S.office == null, scale = () => chatting() ? atSite && trip1 ? 'site' : 'walk' : roomy() ? place ? 'site' : S.trip && !S.trip.sea ? 'ride' : 'walk' : inNine() ? 'room' : ''; // scenes that fill the whole screen
let bare = null; const barless = () => S.office == null && (tab == 'home' && !edit && !cook && !tv || tab == 'town' && !!place && (!!SHOPS[place] || !!fit() || place == 'truck')); // rooms and chats, with the picture right up to the top edge
function resize() { // three layouts: phone, wide (unfolded or tablet) and side (wide, turned sideways)
  const dpr = window.devicePixelRatio || 1, B = document.body, beside = place == 'truck' && tab == 'town' && innerWidth > innerHeight, wide = beside || Math.min(innerWidth, innerHeight) >= 540, side = wide && innerWidth > innerHeight * 1.05, flat = !wide && innerWidth > innerHeight; big = scale(); bare = barless(); B.classList.toggle('bare', bare); FG = 0;
  B.classList.toggle('wide', wide); B.classList.toggle('side', side && !big); B.classList.toggle('full', !!big); B.classList.toggle('slim', !wide && !!big); B.classList.toggle('ride', big == 'ride');
  const st = $('#stage'), w = wide ? st.clientWidth || (side && !big ? B.clientWidth * .6 : B.clientWidth) : B.clientWidth; SC = Math.max(1, Math.floor(w * dpr / (wide && !(side && !big) ? 222 : 184))); W = Math.ceil(w * dpr / SC);
  B.classList.toggle('room9', big == 'room'); if (big) { if (!wide) { SC = Math.max(1, Math.floor(flat ? Math.min(w * dpr / 222, st.clientHeight * dpr / 140) : w * dpr / 150)); W = Math.ceil(w * dpr / SC); } H = Math.max(128, Math.ceil(st.clientHeight * dpr / SC)); FG = Math.max(0, Math.min(big == 'ride' ? 44 : 136, Math.floor((H - 128) * .54))); } // the town fills the screen, with the ground at the bottom under your thumb
  else if (side) { H = Math.max(128, Math.ceil((innerHeight - st.offsetTop) * dpr / SC)); FG = Math.max(0, Math.min(60, Math.floor((H - 150) * .5))); }
  else { H = Math.min(bare ? 186 : 150, Math.max(128, Math.floor(innerHeight * dpr * (bare ? .5 : .42) / SC))); }
  cv.width = W; cv.height = H; [cv, $('#spots')].forEach(e => { e.style.width = W * SC / dpr + 'px'; e.style.height = H * SC / dpr + 'px'; }); ctx = cv.getContext('2d'); world = canvas(W, H);
}
const GY = () => H - 44 - FG, FEET = () => H - 14 - FG;
const room = () => { const rh = rows() * C; return { x: Math.floor((W - 182) / 2) + 4, y: Math.max(8, GY() - rh + 3), rh }; };
const walker = x => ({ x, to: x, wait: 40 + x % 60 }), guest = walker(110), petWalk = {};
const stroll = (a, w, v = .5) => { if (a.wait-- > 0) return false; if (Math.abs(a.x - a.to) < 1) { a.to = 6 + Math.random() * (COLS * C - w - 12); a.wait = 90 + Math.random() * 260; return false; } a.x += Math.sign(a.to - a.x) * v; return true; };
const tripNow = () => { const p = ((S.trip.hold || Date.now()) - S.trip.start) / (S.trip.end - S.trip.start); return [p, p < .5 ? S.trip.from : S.trip.to]; };
const TINT = { night: 'rgba(24,22,84,.5)', dawn: 'rgba(250,160,150,.13)', dusk: 'rgba(214,84,84,.17)', day: 'rgba(0,0,0,0)' };
function landscape(reg, sc, town, front) { // everything outdoors; `front` draws what stands on the road
  const gy = GY(), hor = gy - 26, main = ctx; sky(W, hor, T); LIGHTS = []; ctx = world.getContext('2d'); ctx.globalCompositeOperation = 'source-over'; ctx.clearRect(0, 0, W, H);
  tile(farLayer(reg), sc * .1 + 60, hor - 59, W); if (town && typeof SKYLINE != 'undefined') SKYLINE[reg]?.(sc, hor); ctx.drawImage(gradient('mid' + reg, MID[reg], W, 30), 0, hor);
  if (TOWNS[reg].sea) { for (let i = 0; i < 34; i++) { const y = hash(i + 9) * 24, k = (T + i * 17) % 90; if (k < 60) R(k < 30 ? '#a8d8e0' : '#7fbccb', ((hash(i) * 300 - sc * (.1 + y * .008)) % 300 + 300) % 300, hor + 1 + y, 2 + y / 5, 1); } const [sx] = sunPos(W, hor); for (let i = 0; i < 12; i++) R(isNight() ? '#c9d0ff' : '#fff0b8', sx - 5 + Math.sin(T / 12 + i * 2) * 3 + i / 3, hor + 1 + i * 2, 9 - i / 2, 1); }
  else for (let i = 0; i < 26; i++) R(BANK[reg][i % 2 ? 0 : 3], ((hash(i) * 340 - sc * .3) % 340 + 340) % 340, hor + 3 + hash(i + 4) * 20, 3, 1);
  if (!TOWNS[reg].sea && S.office == null) R(washNow(), 0, hor, W, 30);
  const tx = LOT - Math.round(sc); if (town) { const l = shopsHere(); ctx.drawImage(roadside(reg), 0, 0, LOT + 8, 84, -sc, gy - 80, LOT + 8, 84); blit(FITS[reg] ? fitRow(reg) : shopRow(reg, l), SHOPX - sc, gy - 96); l.forEach((k, i) => { if (!FITS[reg] && k != 'garage') LIGHTS.push([SHOPX - sc + i * SHOPW + (k == 'shelter' ? 12 : 11), gy - 96 + { market: 81, decor: 76, shelter: 78 }[k], k == 'shelter' ? 8 : 14, 6]); }); blit(townSprite(reg), tx, gy - 96); townExtra(reg, Math.round(sc), gy); TOWN_LIGHTS[reg].forEach(([x, y, w, h, c]) => LIGHTS.push([tx + x, gy - 96 + y, w, h, c])); } else tile(roadside(reg), sc * .6, gy - 80, W);
  tile(bank(reg), sc, gy, W); if (FG) { ctx.save(); ctx.beginPath(); ctx.rect(0, gy + 62, W, H); ctx.clip(); for (let y = gy + 62, i = 1; y < H; y += 26, i++) { ctx.save(); ctx.beginPath(); ctx.rect(0, y, W, 26); ctx.clip(); tile(bank(reg), sc + i * 70, y - 37, W); ctx.restore(); } ctx.restore(); } if (town && parky()) tile(parkPath(reg), sc, H - 41, W); seasonGround(gy); if (town) { smoke(reg, tx, gy); if (typeof LIVE != 'undefined') LIVE[reg]?.(tx, gy); } front(gy); if (town) bunting(sc, gy);
  ctx.globalCompositeOperation = 'source-atop'; R(TINT[phase()], 0, 0, W, H); ctx.globalCompositeOperation = 'source-over'; ctx = main; ctx.drawImage(world, 0, 0);
  if (isNight()) LIGHTS.forEach(([x, y, w, h, c]) => { R(c || '#ffd97a', x, y, w, h); glow(x + w / 2, y + h / 2, 13, c || '#ffb84a', .09); });
  if (reg == 'maple') for (let i = 0; i < 9; i++) { const f = (T * .35 + hash(i) * 120) % 120; R(['#d85f3a', '#fbc662', '#e98a38'][i % 3], (hash(i + 4) * W + Math.sin(f / 9 + i) * 8 - sc * .8 % W + W * 9) % W, f * .95, 2, 1); }
  if (reg == 'fizz') for (let i = 0; i < 26; i++) { const f = (T * (.3 + hash(i) * .3) + hash(i) * H) % H; R('#ffffff', (hash(i + 4) * W + Math.sin(f / 14 + i) * 6 - sc * .8 % W + W * 9) % W, f); }
  if (reg == 'far' && phase() != 'day') for (let i = 0; i < 12; i++) if ((T + i * 23) % 70 < 40) { const x = hash(i) * W + Math.sin(T / 30 + i) * 9, y = gy - 24 + hash(i + 3) * 26; R('#f7f3a0', x, y); }
  seasonAir();
}
function smoke(reg, tx, gy) { const s = SMOKE[reg]; if (s) for (let i = 0; i < 5; i++) { const f = (T * .22 + i * 6) % 30; ctx.globalAlpha = .5 * (1 - f / 30); disc('#f3f0f4', tx + s[0] + Math.sin(f / 5) * 2 + f * .3, gy - 96 + s[1] - f, 1 + Math.floor(f / 11)); ctx.globalAlpha = 1; } if (reg == 'fizz') for (let i = 0; i < 6; i++) { const f = (T * .3 + i * 7) % 26; ctx.globalAlpha = .55 * (1 - f / 26); disc('#ffffff', tx + 94 + i * 6, gy - 10 - f, 2); ctx.globalAlpha = 1; } }
const townsfolk = () => Object.keys(PEOPLE).filter((k, i) => PEOPLE[k].town == S.at && !awayNow(k) && k !== S.partner && !(PEOPLE[k].love && EP[epHere()]?.love == k) && (S.tut >= 9 || !PEOPLE[k].love));
function spots() { // tappable things in the scene, as real buttons over the canvas
  if (S.office != null) return tab == 'town' ? officeSpots() : '';
  if (tab == 'drive') return abroad ? worldSpots() : mapSpots(); if (tab == 'home') return edit || cook || tv ? '' : homeSpots(); if (tab == 'town' && SHOPS[place]) return shopSpots(place); if (tab == 'town' && STAGE[place]?.spots) return STAGE[place].spots(); if (place || tab == 'journal') return ''; if (!S.trip) return streetSpots(); if (atSea()) return ferrySpots(); const x = Math.floor(W / 2) - (S.trip ? 54 : 48), y = FEET(), top = S.up.loft ? 66 : 50;
  const at = (a, b, w, h, act, v, tag, cls = '') => `<button class="spot ${cls}" data-do="${act}" data-v="${v}" style="left:${a / W * 100}%;top:${b / H * 100}%;width:${w / W * 100}%;height:${h / H * 100}%"><span>${tag}</span></button>`;
  let h = at(x, y - top, 106, top, 'home', '', S.trip ? 'Go inside' : 'Home', 'van'); return h;
}
function outside() {
  if (!S.trip) return street(); if (S.trip.route == 'ferry') return ferryScene(); if (onBridge()) return causeway();
  const tr = S.trip, [p, reg] = tr ? tripNow() : [0, S.at], x = Math.floor(W / 2) - (tr ? 54 : 48), y = FEET(), rd = S.rider && RIDERS[S.rider.id], b = tr && T % 14 < 7 ? 1 : 0, top = y - 80 - b;
  landscape(reg, tr ? T * 2 : 0, !tr, gy => {
    R('rgba(24,16,44,.35)', x + 3, y - 2, 102, 4); LIGHTS = LIGHTS.filter(l => l[0] + l[2] < x + 2 || l[0] > x + 96 || l[1] + l[3] < top + (S.up.loft ? 16 : 34));
    blit(rvSprite(PAINTS[S.paint], stats(), rd, !!tr, S.up), x, top); [21, 85].forEach(a => wheel(x + a, y - 7, tr ? Math.floor(T / 2) % 4 : 0, 7)); RV_LIGHTS.forEach(l => LIGHTS.push([x + l[0], top + 20 + l[1], l[2], l[3]])); if (S.up.loft) [14, 34, 54].forEach(a => LIGHTS.push([x + a, top + 22, 10, 5]));
    if (tr) { for (let i = 0; i < 4; i++) { const f = (T + i * 6) % 24; ctx.globalAlpha = .4 * (1 - f / 24); disc('#d9d4e0', x - 2 - f, y - 5 - f * .3, 1 + Math.floor(f / 9)); ctx.globalAlpha = 1; } }
  });
  if (isNight() && tr) { ctx.globalCompositeOperation = 'lighter'; for (let i = 0; i < 46; i++) R(`rgba(255,226,140,${.3 * (1 - i / 46)})`, x + 106 + i, y - 17 - i * .16, 1, 7 + i * .4); ctx.globalCompositeOperation = 'source-over'; }
  if (tr) { const d = Math.abs((p - .5) * (tr.end - tr.start)); if (d < 900) R(`rgba(24,20,40,${1 - d / 900})`, 0, 0, W, H); }
}
function inside() {
  const o = room(), rw = COLS * C, rh = o.rh, wl = WALLS[S.wall], pt = PAINTS[S.paint], sk = SKY[phase()], tr = S.trip, b = tr ? Math.floor(T / 9) % 2 : 0; tr?.route == 'ferry' ? seaBack() : landscape(tr ? tripNow()[1] : S.at, tr ? T * 2 : 0, !tr, () => {});
  R('rgba(24,16,44,.35)', o.x - 2, o.y + rh + 23, rw + 24, 4); o.y -= b;
  ctx.drawImage(cached(`shell${pt[0]}${wl[0]}${rh}`, rw + 40, rh + 32, () => {
    const x = 8, y = 8, lo = mix(pt[1], '#5a3a60', .2); rbox(pt[1], x + rw - 8, y + rh - 42, 31, 54, 4); rbox(pt[1], x - 5, y - 6, rw + 10, rh + 18, 4); R(pt[1], x + rw + 3, y + rh - 20, 6, 30); R(pt[2], x - 4, y + rh + 6, rw + 26, 3); R(lo, x - 4, y + rh + 9, rw + 26, 1); rbox('#84b5c6', x + rw + 7, y + rh - 36, 13, 16, 2); R('#b9dde2', x + rw + 9, y + rh - 34, 9, 6); rbox('#fff3b8', x + rw + 18, y + rh - 4, 5, 6, 1);
    R(INK, x - 1, y - 1, rw + 2, rh + 6); R(wl[1], x, y, rw, rh); for (let a = 0; a < rw; a += 8) R(wl[2], x + a, y, 4, rh);
    const m = mix(wl[1], '#ffffff', .25); for (let a = 2; a < rw; a += 16) for (let q = 5; q < rh - 12; q += 12) { const s = a + (q % 24 == 5 ? 0 : 8); R(m, x + s, y + q); R(m, x + s - 1, y + q + 1, 3, 1); R(m, x + s, y + q + 2); }
    const deck = f => { R(mix(wl[2], '#5a3040', .3), x, f - 11, rw, 10); R(mix(wl[1], '#ffffff', .2), x, f - 12, rw, 1); for (let a = 5; a < rw; a += 10) R(mix(wl[2], '#5a3040', .5), x + a, f - 10, 1, 9); }; deck(y + rh);
    if (rh > 70) { deck(y + 40); R(INK, x, y + 39, rw, 4); R('#a8743f', x, y + 40, rw, 2); R('#d6a064', x, y + 40, rw, 1); }
    if (rh > 70) { for (let q = y + 26; q < y + rh; q += 5) { R(INK, x + rw - 13, q, 9, 2); R('#d6a064', x + rw - 13, q, 9, 1); } R('#8a5a36', x + rw - 14, y + 24, 2, rh - 24); R('#8a5a36', x + rw - 5, y + 24, 2, rh - 24); } R('rgba(40,20,60,.22)', x, y, rw, 2); R('#a8743f', x, y + rh - 1, rw, 6); R('#d6a064', x, y + rh - 1, rw, 1); for (let a = 9; a < rw; a += 17) R('#7a4f30', x + a, y + rh, 1, 5); R('#7a4f30', x, y + rh + 2, rw, 1);
  }), o.x - 8, o.y - 8);
  [26, 134].forEach(a => wheel(o.x + a, o.y + rh + 17 + b, tr ? Math.floor(T / 2) % 4 : 0, 8));
  if (tab == 'home' && (drag || sel >= 0 || edit)) for (let y = 0; y <= rows(); y++) for (let x = 0; x <= COLS; x++) R('rgba(255,255,255,.45)', o.x + x * C, o.y + y * C - (y == rows() ? 1 : 0));
  S.placed.map((p, i) => i).sort((a, b) => (DECOR[S.placed[b].id].layer == 'rug') - (DECOR[S.placed[a].id].layer == 'rug')).forEach(i => { if (drag?.i != i) { const p = S.placed[i]; drawDecor(p.id, o.x + p.x * C, o.y + p.y * C, T, sk[1]); } });
  const fy = o.y + rh + 2;
  if (S.rider) { const w2 = stroll(guest, 18), r = RIDERS[S.rider.id]; r.raccoon ? raccoon(o.x + guest.x, fy, T, w2, guest.to < guest.x) : person(o.x + guest.x, fy, r.look, T + 50, w2, guest.to < guest.x); }
  S.pets.forEach((k, i) => { const a = petWalk[k] ||= { ...walker(20 + i * 34), hop: 0 }, w = stroll(a, 24, .7), up = S.up.loft && i % 2, y = (up ? o.y + 41 : fy) - (a.hop > 0 ? Math.abs(Math.sin(a.hop / 4)) * 5 : 0); a.y = y - o.y; pet(k, o.x + a.x, y, T + i * 20, w ? 'walk' : isNight() || a.wait > 200 ? 'sleep' : 'sit', a.to < a.x); if (a.hop-- > 0) { ctx.globalAlpha = Math.min(1, a.hop / 12); R('#ff6f7f', o.x + a.x + 8, y - 26 + a.hop / 4, 2, 2); R('#ff6f7f', o.x + a.x + 11, y - 26 + a.hop / 4, 2, 2); R('#ff6f7f', o.x + a.x + 8, y - 24 + a.hop / 4, 5, 2); R('#ff6f7f', o.x + a.x + 10, y - 22 + a.hop / 4, 1, 1); ctx.globalAlpha = 1; } });
  familyIn(o); drawYou(o); if (doing?.kind == 'sleep') R(`rgba(20,16,60,${Math.min(.45, (T - doing.until + 130) / 60)})`, 0, 0, W, H);
  if (isNight()) { R('rgba(30,18,72,.3)', o.x, o.y, rw, rh + 4); S.placed.forEach(p => { const c = { lantern: '#ffc860', neon: '#ff6fa0', stove: '#ff9a4a', jukebox: '#ffb060', starlamp: '#ffe08a', moonflower: '#b9c0ff' }[p.id], d = DECOR[p.id]; if (c) glow(o.x + (p.x + d.w / 2) * C, o.y + (p.y + d.h / 2) * C, 26, c, .085); }); }
  const q = drag || S.placed[sel]; if (q && tab == 'home') {
    const d = DECOR[q.id], X = o.x + q.x * C, Y = o.y + q.y * C, ok = !drag || fits(q.id, q.x, q.y, drag.i); if (drag) drawDecor(q.id, X, Y, T, sk[1]);
    const c = ok ? '#fff0a8' : '#ff4d4d'; if (!ok) R('rgba(255,60,60,.35)', X, Y, d.w * C, d.h * C); [[-2, -2], [d.w * C - 3, -2], [-2, d.h * C - 3], [d.w * C - 3, d.h * C - 3]].forEach(([a, e], k) => { R(c, X + a, Y + (k < 2 ? e : e + 4), 5, 1); R(c, X + (k % 2 ? a + 4 : a), Y + e, 1, 5); });
  }
}
const cell = e => { const r = cv.getBoundingClientRect(), o = room(); return [((e.clientX - r.left) / r.width * W - o.x) / C, ((e.clientY - r.top) / r.height * H - o.y) / C]; };
cv.onpointerdown = e => { if (tab == 'town' && STAGE[place]) { if (STAGE[place].tap) { STAGE[place].tap(...canvasAt(e)); } return; }
  if (S.office != null) return;
  if (place == 'fish') return; if (place == 'talk' || place == 'ep') return; if (place == 'camera') return camDown(e);
  if (tab == 'town' && place) { const [x, y] = canvasAt(e); return place == 'gig' ? gigTap(x, y) : shopWalk(x - 6); }
  if (tab == 'town' && !place && atSea()) return seaWalk(canvasAt(e)[0] + seaYou().cam - 6); if (tab == 'town' && !place && !S.trip) { const b = cv.getBoundingClientRect(); return walkTo((e.clientX - b.left) / b.width * W + cam - 6, (e.clientY - b.top) / b.height * H); }
  if (tab != 'home' || cook || tv) return; const [x, y] = cell(e); let hit = -1;
  const pt = sel < 0 && S.pets.find(k => { const a = petWalk[k]; return a && x * C > a.x - 3 && x * C < a.x + 23 && y * C > a.y - 21 && y * C < a.y + 3; });
  if (pt) { petWalk[pt].hop = 40; petWalk[pt].wait = 120; Sound.fx('happy'); if (S.petted[pt] !== VT()) { S.petted[pt] = VT(); S.bond[pt] = (S.bond[pt] || 0) + 1; toast(S.bond[pt] == 5 ? `${PETS[pt].name} has decided you are family.` : `${PETS[pt].name} leans into it.`); save(); } return draw(); }
  if (!edit) return innWalk(x * C - 6, S.up.loft && y < 5 ? 1 : 0);
  S.placed.forEach((p, i) => { const d = DECOR[p.id]; if (x >= p.x && x < p.x + d.w && y >= p.y && y < p.y + d.h + (d.layer == 'rug' ? .7 : 0) && (hit < 0 || d.layer != 'rug')) hit = i; });
  if (hit >= 0 && hit != sel) Sound.fx('lift'); sel = hit; if (hit >= 0) { const p = S.placed[hit]; drag = { i: hit, id: p.id, x: p.x, y: p.y, dx: x - p.x, dy: y - p.y }; try { cv.setPointerCapture(e.pointerId); } catch {} } draw();
};
const canvasAt = e => { const b = cv.getBoundingClientRect(); return [(e.clientX - b.left) / b.width * W, (e.clientY - b.top) / b.height * H]; };
cv.onpointerup = cv.onpointercancel = () => STAGE.mg.up(); cv.onpointermove = e => { if (place == 'mg' && tab == 'town' && e.buttons) return STAGE.mg.drag(...canvasAt(e)); if (place == 'gig' && e.buttons) gigTap(...canvasAt(e), true); if (drag) { const [x, y] = cell(e); Object.assign(drag, snap(drag.id, Math.round(x - drag.dx), Math.round(y - drag.dy))); } };
cv.onpointerup = () => { if (drag) { const p = S.placed[drag.i]; if (!fits(drag.id, drag.x, drag.y, drag.i)) no('Something is already there.'); else if (p.x != drag.x || p.y != drag.y) { p.x = drag.x; p.y = drag.y; Sound.fx('place'); save(); } drag = null; } };
cv.onpointercancel = () => { drag = null; };

const PACE = () => .06 * tempo();

/* ---------- panels ---------- */
const stat = (k, n) => `<span class="stat">${ico(k, 17)}${n}</span>`, chips = d => Object.keys(STATS).filter(k => d[k]).map(k => stat(k, '+' + d[k])).join('');
const left = () => S.trip.hold ? 'Pulled over' : tripNow()[0] < .5 ? `Leaving ${TOWNS[S.trip.from].name} behind` : `${TOWNS[S.trip.to].name} is over the next hill`;
const heartRow = n => `<span class="hearts">${[0, 1, 2].map(i => ico(i < n ? 'heart' : 'heartoff', 17)).join('')}</span>`;
const price = n => `${ico('coin', 17)}${n}`, meter = (a, b) => `<div class="bar"><i style="width:${Math.min(100, a / b * 100)}%"></i></div>`;
const thumb = t => `<img class="px thumb" alt="" src="${url('t' + t + phase(), () => paintOn(canvas(74, 56), () => { ctx.drawImage(gradient('sky' + phase(), SKY[phase()], 74, 42), 0, 0); ctx.drawImage(farLayer(t), -30, -16); ctx.drawImage(gradient('mid' + t, MID[t], 74, 30), 0, 38); ctx.drawImage(townSprite(t), TOWNS[t].thumb ?? -80, -46); ctx.drawImage(bank(t), 0, 50); }))}">`;
function questCard() {
  const q = questNow(); if (!q) return ''; const [a, b] = goal(q), ok = a >= b;
  return `<section class="card quest">${ico('letter', 34)}<div><small>${q.ch}</small><h3>${q.t}</h3>${ok ? '' : `<p>${q.why}</p>${b > 1 ? meter(a, b) : ''}<p class="where">${q.at}${b > 1 ? `, ${Math.min(a, b)} of ${b}` : ''}</p>`}${ok ? '<button data-do="quest">Continue the story</button>' : S.trip || S.tut < 9 ? '' : `<button class="${showMe ? '' : 'plain'} sm" data-do="showMe" aria-pressed="${showMe}">${showMe ? 'Stop showing me' : 'Show me'}</button>`}</div></section>`;
}
const parcelTo = () => { const o = S.open.filter(t => t != S.at && sameLand(t) && (t != 'fizz' && t != 'far' || S.seen.includes(t))); return o[Math.floor(hash(VT() * 7 + 3) * o.length)]; }, parcelPay = () => 14 + level().n * 4 + Math.floor(hash(VT()) * 8);
const SHOPS = { market: 'Market', decor: 'Decor', garage: 'Garage', shelter: 'Pets', craft: 'Workshop' };
const back = () => '';
const PLACE = {
  gig: () => gigPanel(), fish: () => fishPanel(), ep: () => epPanel(), camera: () => camPanel(),
  market() {
    if (small() && hs().st != 3) return packShop() + (unlocked('garden') ? seedShop() : '') + (unlocked('stall') ? gearShop() : ''); const t = TOWNS[S.at], own = Object.keys(S.goods).filter(g => S.goods[g] > 0); return `${back('Market')}${small() ? '' : `<p>You are carrying ${load()} of ${cap()}.</p>${meter(load(), cap())}`}
    ${small() ? hs().st == 3 ? `<h3>For the kiln men</h3>${coffeeSack()}` : '' : unlocked('drive') || hs().st >= 3 ? `<h3>Made in ${t.name}</h3>${t.goods.map(g => `<div class="card flex">${ico(g, 40)}<div><b>${GOODS[g].name}</b><p>Sells for more elsewhere</p></div><button data-do="buy" data-v="${g}" ${S.coins < GOODS[g].buy || load() >= cap() ? 'disabled' : ''}>${price(GOODS[g].buy)}</button></div>`).join('')}
    <h3>Sell from your van</h3><p>The more of one thing you sell in a day, the less it fetches.</p>${own.length ? own.map(g => `<div class="card flex">${ico(g, 40)}<div><b>${GOODS[g].name}</b><p>You have ${S.goods[g]}</p></div><button class="plain" data-do="sell" data-v="${g}">${price(pays(g))}</button></div>`).join('') : '<p>Nothing to sell yet.</p>'}` : ''}${packShop() + (unlocked('cards') ? cardCounter() : '') + (unlocked('garden') ? seedShop() : '') + (unlocked('stall') ? gearShop() : pcShop())}`;
  },
  decor() {
    if (!unlocked('decor')) return ''; const sm = small(), h = sm ? hearts('my_neo') : S.hearts[S.at], stock = Object.keys(DECOR).filter(k => DECOR[k].town == S.at), l = PEOPLE[localOf(S.at)].name; return `${back('Home shop')}<div class="grid">${stock.map(k => { const d = DECOR[k], ok = d.need <= h; return `<div class="card item ${ok ? '' : 'locked'}"><span class="pic">${decorIcon(k)}</span><b>${d.name}</b><div>${chips(d)}</div>${ok ? `<button data-do="decor" data-v="${k}" ${S.coins < d.price ? 'disabled' : ''}>${price(d.price)}</button>` : `<p>${sm ? `${d.need} ${d.need == 1 ? 'heart' : 'hearts'} with Swee Neo` : `${d.need} ${d.need == 1 ? 'favor' : 'favors'} for ${l}`}</p>`}</div>`; }).join('')}</div>`;
  },
  garage() {
    return `${back('Garage')}<p>Every upgrade shows on the outside too.</p>${Object.keys(UPGRADES).map(k => { const u = UPGRADES[k], n = S.up[k], max = n >= u.cost.length, lv = u.level[n]; return `<div class="card flex">${ico(k, 40)}<div><b>${u.name}</b> <span class="pips">${u.cost.map((_, i) => `<i class="${i < n ? 'on' : ''}"></i>`).join('')}</span><p>${u.does}</p></div>${max ? '<b>Done</b>' : level().n < lv ? `<span class="lock">${ico('lock', 22)}Level ${lv}</span>` : `<button data-do="upgrade" data-v="${k}" ${S.coins < u.cost[n] ? 'disabled' : ''}>${price(u.cost[n])}</button>`}</div>`; }).join('')}`;
  },
  shelter() {
    if (!unlocked('pets')) return ''; const l = Object.keys(PETS).filter(k => PETS[k].town == S.at && !S.pets.includes(k)), c = stats().cozy; return `${back('Shelter')}<p>They choose a home by how cozy it feels. Yours is at ${c}. Room for ${petCap() - S.pets.length} more.</p>${l.length ? l.map(k => { const p = PETS[k]; return `<div class="card flex">${petFace(k)}<div><b>${p.name}</b><p>${p.about}</p><p class="where">${p.kind == 'cat' ? 'Adds 2 Cozy' : 'Fetches an extra find each trip'}. Wants Cozy ${p.cozy}</p></div><button data-do="adopt" data-v="${k}" ${c < p.cozy || S.pets.length >= petCap() ? 'disabled' : ''}>Adopt</button></div>`; }).join('') : '<p>Everyone here has a home. Try another town.</p>'}`;
  },
  talk: () => talkPanel(),
};
const petCards = () => `${S.pets.length ? `<h3>Pets</h3>${S.pets.map(k => `<div class="card flex">${petFace(k, 62)}<div><b>${PETS[k].name}</b>${bonded(k) ? ' <small>Family</small>' : meter(S.bond[k] || 0, 5)}<p>${S.petted[k] === VT() ? 'Happy for now' : 'Tap them in the van to say hello'}</p></div></div>`).join('')}` : ''}`;
const segs = (list, cur, act) => `<div class="segs">${list.map(([k, n]) => `<button data-do="${act}" data-v="${k}" aria-pressed="${k == cur}">${n}</button>`).join('')}</div>`;
const VIEW = {
  drive: () => abroad ? worldPanel() : routePick(),
  home() {
    if (cook) return cookPanel(); if (tv) return tvPanel();
    if (!edit) return `${unlocked('decor') ? `<button class="wide go" data-do="decorate">${ico('decor', 32)}Decorate</button>` : ''}<p>Tap the floor to walk. Tap the stove, bed or TV to use them.</p>${wantsCard()}<p>Living costs ${living()} coins a day${S.partner ? `, and ${inLove().name} brings in 9` : ''}.</p>${riderCard()}${parcelCard()}${vanStatus()}${petCards()}`;
    const st = stats(), p = S.placed[sel], d = p && DECOR[p.id];
    return `${d ? `<div class="card flex">${decorIcon(p.id, 48)}<div><b>${d.name}</b><div>${chips(d)}</div></div><button data-do="stow">Box it</button><button class="plain" data-do="unsel">Done</button></div>` : ''}
    <h2>Decor box</h2>${S.bag.length ? `<div class="tray">${S.bag.map((id, i) => `<button class="tile" data-do="place" data-v="${i}"><span class="pic">${decorIcon(id, 52)}</span><span>${DECOR[id].name}</span></button>`).join('')}</div>` : `<p>Empty. ${small() ? 'The tile house sells more.' : 'Each town has a home shop with its own things.'}</p>`}
    ${small() ? `<p>Cozy ${st.cozy}. Pets like a cozy home.</p>` : `<h3>What your home does</h3><div class="grid">${Object.keys(STATS).map(k => `<div class="card statcard">${ico(k, 34)}<b>${st[k]}</b><div>${STATS[k].name}<small>${STATS[k].does}</small></div></div>`).join('')}</div>`}
    <h3>Paint</h3><div class="pair">${PAINTS.map((q, i) => `<button class="swatch" data-do="paint" data-v="${i}" aria-label="${q[0]} paint" aria-pressed="${i == S.paint}" style="background:linear-gradient(${q[1]} 60%,${q[2]} 60%)"></button>`).join('')}</div>
    <h3>Wallpaper</h3><div class="pair">${WALLS.map((q, i) => `<button class="swatch" data-do="wall" data-v="${i}" aria-label="${q[0]} wallpaper" aria-pressed="${i == S.wall}" style="background:repeating-linear-gradient(90deg,${q[1]} 0 8px,${q[2]} 8px 16px)"></button>`).join('')}</div><p>A new color costs ${LOOK_PRICE} coins once.</p>`;
  },
  town() {
    if (S.office != null) return officePanel(); if (place) return STAGE[place] ? STAGE[place].panel() : small() && fit() ? `<p class="big">${fit().n}</p><p>${fit().job || 'Tap the counter to talk.'}</p><p class="where">People here talk about drinks, if you are kind to them.</p>` : fit() ? fitCard(place) + (PLACE[place]?.() || '') : (SHOPS[place] ? jobCard(place) : '') + PLACE[place]();
    if (atSea()) return ferryPanel(); if (S.trip) return `<canvas id="route" class="px" width="176" height="38"></canvas><p><b id="left"></b></p>${riderCard()}${parcelCard()}`;
    return `${wantsCard()}`;
  },
  journal: () => phoneView(),
};
function postcard(c) { paintOn(c, () => { const i = +c.dataset.card, q = POSTCARDS[i].c; ctx.putImageData(dither([q[0], mix(q[0], '#fff1c4', .6)], 60, 40), 0, 0); disc('#fff6d6', 10 + hash(i) * 38, 9, 4);
  for (let x = 0; x < 60; x++) { const h = 17 + Math.sin(x / 9 + i) * 4; R(mix(q[2], q[0], .45), x, 40 - h, 1, h); } for (let x = 0; x < 60; x++) { const h = 10 + Math.sin(x / (6 + i) + i * 2) * 4; R(q[2], x, 40 - h, 1, h); R(mix(q[2], '#ffffff', .3), x, 40 - h, 1, 1); }
  blit(sprite('pc' + i, 60, 40, () => { if (i == 0) { rbox(q[1], 28, 14, 5, 23, 1); rbox(q[1], 24, 4, 13, 14, 4); } else if (i == 2) for (let x = 1; x < 58; x += 7) { rbox(q[1], x, 20, 4, 14, 1); R(q[1], x + 3, 24, 5, 2); } else if (i == 3) { box(q[2], 12, 20, 34, 16); rbox(q[1], 22, 11, 12, 7, 1); rbox(q[1], 31, 7, 7, 7, 1); R(INK, 24, 17, 2, 4); R(INK, 31, 17, 2, 4); } else if (i == 5) { box(q[1], 16, 17, 28, 17); box('#ffe08a', 26, 23, 7, 11); R(q[1], 14, 13, 32, 4); } else if (i == 7) { box(q[2], 12, 18, 36, 18); rbox(q[1], 10, 12, 40, 7, 1); box('#fff', 25, 24, 10, 12); } else if (i == 6) foliage(30, 24, 9, 6, 'orange', 3); }), 0, 0);
  if ([1, 4, 8].includes(i)) for (let y = 0; y < 5; y++) R(q[1], 4 + y * 3, 26 + y * 3, 46 - y * 2, 1); }); }
function drawRoute() { const c = $('#route'); if (!c || !S.trip) return; const [p] = tripNow(), Y = x => 21 + Math.sin(x / 176 * 9.4) * 7; paintOn(c, () => { ctx.clearRect(0, 0, 176, 38); const wet1 = S.trip.route == 'ferry'; R(wet1 ? '#6fb0c8' : '#cfe0b8', 0, 0, 176, 38); for (let i = 0; i < 24; i++) R(wet1 ? '#8fc6d8' : '#b9cf9f', hash(i) * 172, hash(i + 5) * 36, 4, 2); for (let x = 14; x < 162; x++) { if (!wet1) R('#6a6478', x, Y(x) - 2, 1, 5); if (x % 6 < 3) R(x / 176 < p ? '#f2b632' : '#d9d4e0', x, Y(x)); } [[8, S.trip.from], [160, S.trip.to]].forEach(([x], i) => blit(sprite('pin' + i, 13, 17, () => { rbox(i ? '#cf5743' : '#1d6349', 0, 0, 12, 12, 3); R(INK, 4, 11, 4, 3); R(INK, 5, 14, 2, 2); R('#fff', 4, 4, 4, 4); }), x - 4, Y(x + 4) - 15)); const x = 16 + Math.min(1, Math.max(0, p)) * 136, m = PAINTS[S.paint]; blit(wet1 ? boat() : sprite('mini' + S.paint, 21, 14, () => miniVan(m)), x - 9, Y(x) - 11 - T % 20 / 14); }); }
function arrival() { // the name of a place comes up as you get there, and then leaves you alone with it
  const shop = bare && place && place != 'truck' ? place + S.at : ''; if (shop != arrival.s) { arrival.s = shop; if (shop) { const e = $('#arrive'); e.innerHTML = `<b>${shopName(place)}</b>`; e.className = ''; void e.offsetWidth; e.className = 'on'; } }
  const k = inNine() ? 'nine' : !roomy() ? '' : place ? 'site' + trip1.id : S.trip ? 'trip' + S.trip.start : 'town' + S.at; if (!k || arrival.k === k) return; arrival.k = k; const e = $('#arrive'), [a, b] = inNine() ? [STAGE.house.title(), hs().st >= 8 ? 'Printers of small things.' : 'An old house, one day at a time.'] : place ? [site().n, site().say] : S.trip ? [`To ${TOWNS[S.trip.to].name}`, atSea() ? 'Walk about. When you want it to be morning, ask the captain.' : ''] : [TOWNS[S.at].name, `${dateName()}, ${PARTS[part()].toLowerCase()}`];
  e.innerHTML = `<b>${a}</b>${b ? `<span>${b}</span>` : ''}`; e.className = ''; void e.offsetWidth; e.className = 'on';
}
function draw() {
  document.body.classList.toggle('chat', chatting()); if (chatting()) $('#arrive').className = '';
  { const on = tab == 'journal', was = document.body.classList.contains('onphone'); document.body.classList.toggle('onphone', on); if (big !== scale() || bare !== barless() || was && !on) resize(); }
  if (S.tut >= 9 && roomy() && !place && !S.trip && questReady() && S.told !== here() + lineAt()) { S.told = here() + lineAt(); toast('Something has arrived in the mailbox by your van.'); }
  const tr = S.trip, sub = tab != 'town' || place; $('#place').textContent = tab == 'home' ? cook ? 'Kitchen' : tv ? 'Television' : edit ? 'Decorate' : 'Your van' : tab == 'journal' ? seg == 'home' ? 'Your phone' : APPS.find(a => a[0] == seg)[1] : place == 'camera' ? 'Camera' : S.office != null ? 'The office' : tab == 'drive' ? 'Where to?' : place == 'talk' ? PEOPLE[talk.id].name : place == 'gig' ? gig.title : place == 'fish' ? 'Fishing' : place == 'ep' ? EP[ep.id].who.name : place ? STAGE[place]?.title() || shopName(place) : tr ? `To ${TOWNS[tr.to].name}` : TOWNS[S.at].name;
  $('#when').textContent = S.office != null ? 'Day 2,190 of the job' : sub ? dateName() : atSea() ? `${dateName()}, on the water` : `${dateName()}, ${PARTS[part()].toLowerCase()}`; $('#coins').textContent = S.coins; $('#book').innerHTML = ico('phone', 34); $('#book').style.visibility = tab == 'journal' || S.office != null || place == 'camera' ? 'hidden' : ''; $('#back').hidden = !sub || place == 'truck' && tab == 'town' && tkp == 'open'; $('#spots').innerHTML = spots();
  const m = $('#panel'), y = m.scrollTop, x = $('.tray')?.scrollLeft || 0; m.innerHTML = VIEW[tab](); m.scrollTop = y; if (chatting()) freshWords(); if ($('.tray')) $('.tray').scrollLeft = x;
  if (tab != draw.tab) { draw.tab = tab; $('#arrive').className = ''; } arrival(); document.querySelectorAll('[data-card]').forEach(postcard); paintViews(); progress(); if (window.guideReady) coach();
}
function progress() { { const b = $('#snapbtn'); b.hidden = !unlocked('camera') || S.office != null || !!S.trip || tab != 'town' || !!place; if (!b.innerHTML) b.innerHTML = ico('camera', 34); } $('#energy').hidden = S.office != null || small() || S.trip || tab == 'journal' || tab == 'drive' || place == 'talk' || place == 'ep' || place == 'camera' || !!cook || !!tv; $('#energy i').style.height = S.energy + '%'; if (Math.abs(S.energy - (progress.e ?? 100)) > .9) { progress.e = S.energy; progress.t = Date.now(); } $('#energy').className = S.energy < 25 ? 'low' : Date.now() - (progress.t || 0) > 3500 ? 'rested' : ''; $('#energy').setAttribute('aria-label', `Energy ${Math.round(S.energy)} of 100`); if (S.trip && $('#left')) { $('#left').textContent = left(); drawRoute(); } }
const sheet = h => { you.then = null; you.tx = you.x; you.ty = you.y; $('#card').innerHTML = h; $('#sheet').hidden = false; }, closeSheet = () => { $('#sheet').hidden = true; if (S.report) { S.report = null; save(); } draw(); };
let tt; const toast = m => { $('#toast').textContent = m; $('#toast').classList.add('on'); clearTimeout(tt); tt = setTimeout(() => $('#toast').classList.remove('on'), 2400); };
const recolor = (key, own, i) => { if (!S[own].includes(i)) { if (S.coins < LOOK_PRICE) return no(`That costs ${LOOK_PRICE} coins.`); S.coins -= LOOK_PRICE; S[own].push(i); } S[key] = i; Sound.fx('place'); };
const top0 = () => setTimeout(() => { $('#panel').scrollTop = 0; });
const DO = {
  ...GIG_DO, ...EP_DO, ...STREET_DO, ...DAY_DO, ...HEART_DO, ...COZY_DO, ...BOOK_DO, ...SCENE_DO, ...PHONE_DO, ...SEA_DO, ...CARD_DO, ...PC_DO, ...HATCH_DO, ...FIRST_DO, ...FERRY_DO, ...CITY_DO, ...LIVE_DO, ...TRUCK_DO,
  route: v => { routeId = v; }, seg: v => { seg = v; who = null; top0(); }, go: v => { const [t, q] = v.split(':'); if (S.open.includes(t) && t != S.at && !S.trip) { sel = -1; routeId = q; tab = 'town'; depart(t); top0(); } }, pick: t => { if (t == S.at) return toast('You are parked here.'); if (!S.open.includes(t)) return no('Follow the letters to open this road.'); dest = t; Sound.fx('lift'); top0(); }, home: () => { if (small()) return DO.truck(); const f = () => { tab = 'home'; edit = false; cook = tv = doing = null; inn.x = inn.tx = 98; inn.deck = inn.td = inn.climb = 0; inn.then = null; sel = -1; }; S.trip ? (f(), top0()) : walkTo(70, FEET() + 5, reach(f)); },
  enter: k => { const i = shopsHere().indexOf(k); walkTo(SHOPX + i * SHOPW + ({ market: 38, decor: 39, garage: 38, shelter: 29 }[k] || 34) - 4, GY() + 14, reach(() => { place = k; inShop.x = -10; inShop.tx = 22; inShop.then = null; })); }, hello: i => { const f = strangers()[i], has = collector(i); walkTo(f.x + (you.x < f.x ? -16 : 16), GY() + 18 + f.i * 9, () => { you.flip = you.x > f.x; f.flip = you.x < f.x; { const g = gossip(); say(g.length && Math.random() < .45 ? pick(g) : pick(CHAT[S.at]), f); } if (has) { bubble = null; meetCards(i); Sound.fx('tap'); return; } f.met !== VT() && feed('social', 8); f.met = VT(); did('hello'); Sound.fx('tap'); }); },
  use: i => useItem(+i), decorate: () => { edit = true; doing = null; bubble = null; top0(); }, cookStart: k => { startCook(k); top0(); }, cookTap, cookEnd: () => { cook = null; top0(); }, channel: () => { tv = { ch: (tv.ch + 1) % SHOWS.length, fuzz: T + 9 }; feed('fun', 8); }, tvOff: () => { tv = null; }, journal: () => { tab = 'journal'; seg = 'home'; who = null; shot = null; place = talk = null; sel = -1; top0(); }, back: () => { onBack(); top0(); }, place: v => { edit = true; place2(+v); }, stow, unsel: () => { sel = -1; }, leave: () => { ep = null; place = atSite && trip1 ? 'site' : null; atSite = false; talk = null; top0(); },
  paint: v => recolor('paint', 'paints', +v), wall: v => recolor('wall', 'walls', +v),
  buy: g => { if (S.coins >= GOODS[g].buy && load() < cap()) { S.coins -= GOODS[g].buy; add(g, 1); Sound.fx('coin'); } }, sell: g => { if (S.goods[g] > 0) { S.goods[g]--; S.book.market += pays(g); S.coins += pays(g); if (S.sold?.at !== VT()) S.sold = { at: VT() }; S.sold[g] = (S.sold[g] || 0) + 1; Sound.fx('coin'); } },
  decor: k => { if (S.coins >= DECOR[k].price) { S.coins -= DECOR[k].price; S.bag.push(k); Sound.fx('coin'); toast(`${DECOR[k].name} is in your decor box.`); } },
  upgrade: k => { const u = UPGRADES[k], n = S.up[k]; if (n >= u.cost.length || S.coins < u.cost[n] || level().n < u.level[n]) return; S.coins -= u.cost[n]; S.up[k]++; if (k == 'loft') S.placed.forEach(p => { p.y += 5; }); Sound.fx('happy'); toast(k == 'loft' ? 'Your van has an upstairs now.' : `${u.name} is now level ${S.up[k]}.`); },
  adopt: k => { const p = PETS[k]; if (S.pets.includes(k) || S.pets.length >= petCap() || stats().cozy < p.cozy) return; S.pets.push(k); gain(20); Sound.fx('happy'); sheet(`<div class="center">${petFace(k, 156)}</div><h2>${p.name} is coming with you</h2><p>${p.about}</p><p>Find ${p.name} in your van and tap to say hello.</p><button data-do="close">Welcome home</button>`); },
  favor: () => { const f = favorHere(), l = PEOPLE[localOf(S.at)]; if (f && S.goods[f.good] >= f.n) { DO.leave(); popHearts(localOf(S.at), 9); if (S.hearts[S.at] > 2) S.favAt = VT(); S.goods[f.good] -= f.n; S.coins += f.pay; S.hearts[S.at]++; gain(25); Sound.fx('happy'); sheet(`<div class="flex">${face(l.look, 72)}<h2>${l.name} is delighted</h2></div><div class="speech">${f.thanks}</div><p>${f.pay} coins earned, and new things in the home shop.</p><button data-do="close">Lovely</button>`); } },
  quest: () => { if (!questReady()) return; const q = questNow(); stepLine(); showMe = false; S.coins += q.coins; if (q.opens && !S.open.includes(q.opens)) S.open.push(q.opens); if (q.gift) S.bag.push(q.gift); gain(30); Sound.fx('happy'); const n = questNow(); sheet(`<small>${q.ch}</small><h2>${q.t}</h2>${q.letter ? `<div class="letter">${q.letter}</div>` : ''}<p>${q.end}</p><p class="where">${q.coins} coins${q.gift ? `, and ${DECOR[q.gift].name}` : ''}${q.opens ? `, and the road to ${TOWNS[q.opens].name}` : ''}</p>${n ? `<div class="card"><small>Next</small><h3>${n.t}</h3><p>${n.why}</p></div>` : ''}<button data-do="close">${n ? 'Onwards' : 'The end, roughly'}</button>`); top0(); },
  rider: () => { const o = RIDERS[S.offer]; if (o) walkTo(RIDERX - 18, GY() + 22, () => sheet(`<div class="flex">${o.raccoon ? ico('odd', 64) : face(o.look, 72)}<h2>${o.name}, ${o.job}</h2></div><div class="speech">${o.ask}</div><p class="where">${o.perk}, for ${o.trips} trips. Leaves you a gift at the end.</p><button data-do="ride">Welcome aboard</button><button class="plain" data-do="close">Not today</button>`)); },
  ride: () => { const k = S.offer; if (k) { S.rider = { id: k, left: RIDERS[k].trips }; S.met[k] = 1; S.offer = null; Sound.fx('happy'); closeSheet(); toast(`${RIDERS[k].name} is on board.`); } },
  fast: () => { S.fast = !S.fast; }, music: () => { S.music = !S.music; audio(); }, sfx: () => { S.sfx = !S.sfx; audio(); },
  backup: () => sheet(`<h2>Backup</h2><p>Copy this text somewhere safe. To restore, replace it with a saved one.</p><textarea id="dump" aria-label="Save data">${btoa(JSON.stringify(S))}</textarea><button data-do="restore">Restore from this text</button><button class="plain" data-do="close">Close</button>`),
  restore: () => { let s; try { s = JSON.parse(atob($('#dump').value.trim())); } catch {} if (!valid(s)) return no('That text is not a complete save.'); S = migrate(s); sel = -1; place = talk = null; closeSheet(); audio(); toast('Save restored.'); },
  reset: () => sheet('<h2>Start a new game?</h2><p>Your game now is kept. You can go back to it in Settings, until you start another new one.</p><button data-do="wipe">Start a new game</button><button class="plain" data-do="close">Keep playing</button>'),
  wipe: () => { oldGame()?.posts?.forEach(p => { if (!S.posts.some(q => q.id == p.id)) localStorage.removeItem(picKey(p.id)); }); localStorage.setItem(KEY + '-old', JSON.stringify(S)); rod = null; shot = null; abroad = false; S = fresh(); sel = -1; place = talk = null; tab = 'town'; closeSheet(); audio(); nameSheet(); }, close: closeSheet, closeReport: () => { if (tab != 'home') { tab = 'town'; place = null; } closeSheet(); top0(); },
};
const audio = () => { Sound.music = S.music; Sound.sfx = S.sfx; };
document.addEventListener('click', e => {
  Sound.resume(); const b = e.target.closest('button'); if (!b || b.disabled) return;
  if (b.dataset.do) { if (['route', 'seg', 'visit', 'leave', 'choose', 'next', 'chat', 'close', 'closeReport', 'unsel', 'travel', 'home', 'journal', 'back', 'decorate', 'channel', 'tvOff', 'cookEnd', 'camera', 'self', 'leaveCam', 'again', 'glLand', 'glKind', 'entry', 'words', 'vnEnd', 'shift', 'hire', 'gigGo', 'gigEnd'].includes(b.dataset.do)) Sound.fx('tap'); DO[b.dataset.do](b.dataset.v); save(); draw(); }
});
// When there is only one thing to do next, a tap anywhere does it.
let sheetAt = 0; new MutationObserver(() => { sheetAt = performance.now(); }).observe($('#sheet'), { attributes: true, childList: true, subtree: true });
document.addEventListener('click', e => {
  if (e.target.closest('button,input,textarea,select,a,label')) return; const live = q => [...document.querySelectorAll(q)].filter(b => !b.disabled && b.getClientRects().length);
  if (!$('#sheet').hidden) { if (performance.now() - sheetAt < 350 || $('#card input,#card textarea')) return; const l = live('#card button'), shut = l.filter(b => b.dataset.do == 'close'); if (l.length == 1 && !l[0].querySelector('img')) l[0].click(); else if (shut.length && !e.target.closest('#card')) shut[shut.length - 1].click(); return; }
  if (tab != 'town' || place != 'talk' && place != 'ep' || !e.target.closest('#stage,#panel')) return; const l = live('#panel button:not(.vn)'), v = live('#panel .vn')[0];
  if (v && !chatReady()) v.click(); else if (l.length == 1) l[0].click(); else if (!l.length && v) v.click(); else if (!v && e.target.closest('#stage')) l.find(b => b.dataset.do == 'leave')?.click();
});
window.onBack = () => { if (!$('#sheet').hidden) { if (shot?.pic) { shot = null; place = null; } closeSheet(); return true; } if (place == 'camera') { DO.leaveCam(); return true; } if (STAGE[place] && tab == 'town') { STAGE[place].back(); draw(); return true; } if (place == 'gig') { leaveGig(); draw(); return true; } if (chatting()) { DO.leave(); draw(); return true; } if (place) { place = talk = ep = rod = null; draw(); return true; } if (tab == 'home' && (cook || tv || edit)) { if (cook?.phase == 'time') for (const g in MEALS[cook.id].need) giveBack(g, MEALS[cook.id].need[g]); cook = tv = null; edit = false; sel = -1; draw(); return true; } if (tab == 'journal' && who) { who = null; draw(); return true; } if (tab == 'journal' && seg != 'home') { seg = 'home'; draw(); return true; } if (tab == 'drive' && abroad) { DO.world(); draw(); return true; } if (tab != 'town') { tab = 'town'; sel = -1; draw(); return true; } return false; }; // called by the Android back button
window.onHide = () => Sound.pause(); window.onShow = () => { Sound.resume(); draw(); }; // called by the Android app
document.addEventListener('visibilitychange', () => document.hidden ? Sound.pause() : Sound.ac && Sound.resume());

// Pixel frames for buttons and cards, drawn once and used as border images.
function frame9(name, edge, face, hi, lo) { const c = paintOn(canvas(9, 9), () => { R(edge, 1, 0, 7, 9); R(edge, 0, 1, 9, 7); R(face, 1, 1, 7, 7); R(hi, 1, 1, 7, 1); R(lo, 1, 7, 7, 1); R(edge, 1, 1); R(edge, 7, 1); R(edge, 1, 7); R(edge, 7, 7); }); document.documentElement.style.setProperty('--f-' + name, `url(${c.toDataURL()})`); }
frame9('btn', '#12382b', '#23755a', '#5fb58f', '#175240'); frame9('press', '#12382b', '#175240', '#12382b', '#23755a'); frame9('off', '#a7b096', '#c6cdb2', '#d6dcc4', '#b4bca0'); frame9('plain', '#1d6349', '#fbfcf3', '#ffffff', '#d3dabd'); frame9('card', '#b3bd98', '#fbfcf3', '#ffffff', '#e2e7cd'); frame9('quest', '#8a5a2a', '#ffe9ae', '#fff8dc', '#eec46c'); frame9('speech', '#2b2233', '#ffffff', '#ffffff', '#e4e0ea'); frame9('on', '#8a5a2a', '#f2b632', '#ffe08a', '#c98a24');

// Hold a thumb anywhere on the ground and you walk towards it. A quick tap still walks you to the spot.
$('#stage').addEventListener('pointerdown', e => { finger.used = false; if (!e.isPrimary || !walkable()) return; const b = e.target.closest('button'); if (b && !b.classList.contains('spot')) return; Object.assign(finger, { down: true, on: false, spot: !!b, x0: e.clientX, y0: e.clientY, at: performance.now(), px: e.clientX, py: e.clientY }); });
addEventListener('pointermove', e => { if (finger.down && e.isPrimary) { finger.px = e.clientX; finger.py = e.clientY; if (Math.hypot(e.clientX - finger.x0, e.clientY - finger.y0) > (finger.spot ? 16 : 9)) leadOn(); if (finger.on) aimThumb(); } });
const thumbUp = () => { finger.down = finger.on = false; }; ['pointerup', 'pointercancel', 'blur'].forEach(n => addEventListener(n, thumbUp));
document.addEventListener('click', e => { if (finger.used && e.target.closest('#stage')) { e.stopPropagation(); e.preventDefault(); } finger.used = false; }, true);

let last = 0, sec = 0, between = 0;
function frame(now) {
  requestAnimationFrame(frame); if (now - last < 32) { if (now - between > 14 && gliding()) { between = now; place == 'site' ? STAGE.site.scene() : outside(); follow(); } return; } last = between = now; T++; holdWalk(); if (big !== scale() || bare !== barless()) draw();
  roadEvent(); if (S.trip?.hold && !S.queue.length) S.trip.hold = 0; if (lifeReady()) showLife(); if (S.trip && !S.trip.hold && Date.now() >= S.trip.end) { arrive(); drag = null; draw(); }
  if (S.report && $('#sheet').hidden) report(); if (T % 60 == 0) trophyCheck();
  Sound.want = S.tune || (tab == 'home' ? 'home' : S.trip ? 'road' : S.at);
  if (S.office != null && tab == 'town') officeScene(); else if (tab == 'home') tv ? tvScene() : inside(); else if (tab == 'drive') abroad ? worldScene() : mapScene(); else if (place == 'camera' && shot) { street(); camOverlay(); } else if (tab == 'town' && !S.trip && place) place == 'fish' ? fishScene() : chatting() ? atSite && trip1 ? STAGE.site.scene() : street() : STAGE[place] ? STAGE[place].scene() : place == 'gig' && gig.k == 'cups' ? cupsScene() : fit() ? fitScene(place, W, H, T) : shopScene(place == 'gig' ? gig.k : place, S.at, W, H, T); else outside();
  const g = cook?.phase == 'time' ? cook : ep?.phase == 'time' ? ep : null; if (g && $('#beat')) { const k = (now - g.t0) * PACE() % 200; g.pos = k > 100 ? 200 - k : k; $('#beat').style.left = g.pos + '%'; }
  vnStep(); follow(); if (chatting()) placeWords();
  if (now - sec > 250) { sec = now; progress(); if (window.guideReady) coach(); }
}
$('#arrive').addEventListener('animationend', e => { e.currentTarget.className = ''; }); // shown once, and never again by itself
addEventListener('resize', () => { resize(); draw(); });
audio(); window.guideReady = false; $('#coinpic').src = url('icoin', () => sprite('icocoin', 17, 17, ICON.coin)); resize(); hangPots(); draw(); requestAnimationFrame(frame);
