// Inside the shops: walking about, regulars, part-time shifts, and the surprises waiting in the street.
Object.assign(ICON, {
  bowl() { rbox('#cf5743', 1, 8, 15, 7, 2); R('#8a5a36', 3, 7, 11, 2); disc('#b07a50', 6, 6, 2); disc('#b07a50', 10, 6, 2); R('#fff6e0', 6, 11, 5, 2); },
  brush() { rbox('#d9843a', 1, 4, 15, 6, 2); for (let i = 0; i < 6; i++) R('#fff6e0', 3 + i * 2, 10, 1, 5); R('#f2b35a', 3, 5, 10, 1); },
  ball() { disc('#d8e04a', 8, 8, 6); for (let i = 0; i < 9; i++) R('#fffbe0', 4 + Math.round(Math.sin(i / 2.6) * 2), 3 + i); R('#a9b02a', 6, 13, 5, 1); },
  job() { rbox('#4d93a0', 2, 5, 13, 11, 1); R(INK, 5, 1, 1, 4); R(INK, 11, 1, 1, 4); R('#fff6e0', 4, 2, 9, 3); R('#f2b632', 6, 9, 5, 4); },
});
const JOBS = {
  market: { name: 'Catch the delivery', how: 'Tap or drag to move. Catch the jars, dodge the old boots.', title: 'Delivery day' },
  decor: { name: 'Fill the orders', how: 'Remember what they ask for, then tap it in the same order.', title: 'Order desk' },
  garage: { name: 'Tighten the nuts', how: 'Tap each nut while it glows yellow. Leave the red hot ones.', title: 'Wheel duty' },
  shelter: { name: 'Look after everyone', how: 'See what each animal is thinking of and give it to them.', title: 'Feeding time' },
};
const RANKS = ['New here', 'Regular', 'Trusted', 'Practically family'], RANK_AT = [3, 8, 15], shifts = k => S.shifts[k] || 0, rank = k => RANK_AT.filter(n => shifts(k) >= n).length;
const topPay = k => Math.round(26 * (1 + (level().n - 1) * .06) * (1 + rank(k) * .2) * (great() ? 1.15 : 1)), free = k => S.shift[k] !== VT();
function jobCard(k) {
  if (S.tut < 9) return ''; const r = rank(k), j = JOBS[k];
  return `<div class="card flex job">${ico('job', 40)}<div><b>Part time: ${j.name.toLowerCase()}</b><p>${free(k) ? `Up to ${topPay(k)} coins a shift` : 'Shift done. There is another tomorrow'}</p><p class="where">${RANKS[r]}${r < 3 ? `, ${RANK_AT[r] - shifts(k)} more ${RANK_AT[r] - shifts(k) == 1 ? 'shift' : 'shifts'} to a raise` : ''}</p></div>${free(k) ? `<button data-do="shift" data-v="${k}">Work</button>` : ''}</div>`;
}

/* ---------- being in a shop ---------- */
const inShop = { x: 8, tx: 8, then: null, flip: false }, SFL = () => H - 34 - FG;
const KEEPER_SAYS = {
  market: ['Everything is fresh. Apart from the pickles, which is the point.', 'Buy it here, sell it far away. That is the whole trick.', 'Do not lean on that shelf. It leans back.'],
  decor: ['If it fits through the door, it fits in a van.', 'That one? It has been watching you too.', 'Everybody buys a lamp eventually.'],
  garage: ['If it rattles, it is alive. If it stops, call me.', 'I have never lost a spanner. They have left me.', 'Good van. Terrible noises. Good van.'],
  shelter: ['They pick you, you know. It is out of my hands.', 'The quiet one is planning something.', 'Sit down for a minute. See who comes over.'],
};
const SHOPPER_SAYS = { market: ['I came for one jar. I have four.', 'Is it rude to sniff the towels?'], decor: ['Would a cactus judge me?', 'I am only looking. I have been only looking since Tuesday.'], garage: ['They say it is the thingy. It is always the thingy.', 'My car made a noise like a duck.'], shelter: ['I am not adopting. I am just holding this one.', 'That cat winked at me.'] };
const PET_SAYS = ['Head bump. You have been approved.', 'A very serious sniff.', 'Tail going like a windmill.', 'They sit on your foot. You live here now.'];
const shopper = k => strangers()[k == 'market' || k == 'garage' ? 0 : 1].look;
const wants = () => { const l = landGoods(here()).filter(g => !TOWNS[S.at].goods.includes(g)); return l[Math.floor(hash(VT() * 5 + S.at.length) * l.length)]; };
const dealOn = k => k == 'market' && unlocked('drive') && S.deal !== VT(), peeking = k => S.tut >= 9 && S.peek !== VT() && hash(VT() * 9 + k.length * 3) < .35;
const shopPets = () => Object.keys(PETS).filter(k => PETS[k].town == S.at && !S.pets.includes(k));
const SHX = k => k == 'shelter' ? W - 86 : W * .36, SAYX = k => ({ sx: k == 'keeper' ? W - 46 : k == 'you' ? inShop.x + 6 : k, sy: SFL() - (k == 'keeper' ? 24 : 14) });
function shopWalk(x, then) { inShop.tx = Math.max(4, Math.min(W - 92, x)); inShop.then = then || null; bubble = null; if (window.FAST) { inShop.x = inShop.tx; const f = inShop.then; inShop.then = null; f?.(); } }
function shopFolk(kind) { // drawn by shopScene, in front of the room
  const fl = SFL(); if (place == 'gig') return gigScene(fl);
  const d = inShop.tx - inShop.x; inShop.go = Math.abs(d) > 2.2; if (inShop.go) { inShop.x += Math.sign(d) * 2.2; inShop.flip = d < 0; } else { inShop.x = inShop.tx; if (inShop.then) { const f = inShop.then; inShop.then = null; f(); } }
  if (peeking(kind)) { const up = Math.min(1, Math.max(0, Math.sin(T / 24) * 1.6 + .6)); ctx.save(); ctx.beginPath(); ctx.rect(0, 0, W, fl - 2); ctx.clip(); blit(raccoonSprite(0, T % 70 < 6), W - 122, fl - 2 - Math.round(up * 13)); ctx.restore(); }
  const sx = SHX(kind); person(sx, fl + 14, shopper(kind), T + 33, false, T % 300 < 150);
  if (S.pets[0]) pet(S.pets[0], inShop.x + (inShop.flip ? 16 : -22), fl + 25, T, inShop.go ? 'walk' : 'sit', inShop.flip); person(inShop.x, fl + 24, YOU, T + 20, inShop.go, inShop.flip);
}
function shopSpots(k) {
  const fl = SFL(); let h = spotAt(W - 60, fl - 26, 32, 34, fit(k) ? 'fitTalk' : 'keeper', k, !fit(k) && S.tut >= 9 && free(k) ? 'Work?' : 'Talk', S.tut >= 9 && free(k) || fit(k) ? 'van' : '');
  h += spotAt(SHX(k) - 5, fl - 16, 22, 32, 'shopper', k, dealOn(k) ? 'Deal?' : '', 'high2', 'aria-label="Talk to the customer"'); if (peeking(k)) h += spotAt(W - 124, fl - 20, 24, 20, 'peek', k, '', '', 'aria-label="Something behind the shelf"');
  if (k == 'shelter') shopPets().forEach((p, i) => { h += spotAt(12 + i * 34, fl - 8, 26, 26, 'stroke', i, PETS[p].name); }); return h;
}

/* ---------- part-time shifts and other mini-games ---------- */
let gig = null; const NUTS = 8;
const petList = () => Object.keys(PETS);
function startShift(k) {
  if (!free(k) || tired(20)) return; S.shift[k] = VT(); bubble = null; gig = { k, title: JOBS[k].title, phase: 'ready', t: 0, pts: 0, max: 12, msg: JOBS[k].how }; place = 'gig';
  if (k == 'market') Object.assign(gig, { x: 50, tx: 50, items: [], made: 0, max: 14, len: 700 });
  if (k == 'decor') { const l = Object.keys(DECOR).filter(d => DECOR[d].town == S.at), m = Object.keys(DECOR).filter(d => DECOR[d].town && DECOR[d].town != S.at); Object.assign(gig, { stock: [...l, ...m].slice(0, 6), round: 0, max: 4 }); }
  if (k == 'garage') Object.assign(gig, { nut: -1, hot: false, seen: 0, done: Array(NUTS).fill(0), spin: 0 });
  if (k == 'shelter') Object.assign(gig, { line: Array.from({ length: 13 }, (_, i) => ({ id: petList()[Math.floor(hash(i + VT()) * petList().length)], want: pick(['bowl', 'brush', 'ball']) })), n: 0, wait: 0, slide: 0 });
}
const ease = () => rested() ? 1.3 : 1;
function newOrder() { gig.order = Array.from({ length: [2, 3, 3, 4][gig.round] }, () => pick(gig.stock)); gig.got = 0; gig.show = Math.round((gig.order.length * 26 + 20) * ease()); gig.msg = 'Remember this order.'; }
function nextNut() { let n; do n = Math.floor(Math.random() * NUTS); while (n == gig.nut); gig.nut = n; gig.hot = gig.seen > 2 && Math.random() < .25; if (!gig.hot) gig.seen++; gig.left = Math.round(Math.max(22, 46 - gig.seen * 2) * ease()); }
function endShift() {
  const k = gig.k, q = Math.max(0, gig.pts) / gig.max, was = rank(k); gig.phase = 'done'; gig.pay = Math.round(topPay(k) * (.3 + q * .7)); gig.q = q; S.coins += gig.pay; S.book.work += gig.pay; S.shifts[k] = shifts(k) + 1; gig.up = rank(k) > was; gain(4 + Math.round(q * 4)); tire(20); did('shift'); advance(1); Sound.fx('happy'); save(); draw(); top0();
}
const nutAt = i => { const a = i / NUTS * 6.283 + gig.spin; return [W * .36 + Math.cos(a) * 25, H * .5 + Math.sin(a) * 25]; };
function gigScene(fl) { // one step and one picture of whatever is being played
  const play = gig.phase == 'play'; if (play) gig.t++;
  if (gig.k == 'market') {
    if (play) {
      const d = gig.tx - gig.x; gig.go = Math.abs(d) > 1; gig.x += Math.max(-4, Math.min(4, d)); if (gig.go) gig.flip = d < 0;
      const every = Math.max(24, 40 - gig.made); if (gig.t % every == 1 && gig.made < 18) { const n = gig.made++; gig.items.push({ x: 8 + Math.random() * (W - 104), y: 6, v: (1 + n * .04) / ease(), boot: n % 5 == 3 && n < 17, c: GOODS[pick(Object.keys(GOODS))].color }); }
      gig.items = gig.items.filter(i => { i.y += i.v; if (i.y > fl - 14 && i.y < fl + 4 && Math.abs(i.x - gig.x) < 14) { if (i.boot) { gig.pts = Math.max(0, gig.pts - 1); gig.msg = 'That was a boot.'; Sound.fx('no'); } else { gig.pts++; gig.msg = pick(['Got it.', 'Safe hands.', 'Lovely.']); Sound.fx('coin'); } draw(); return false; } if (i.y > fl + 22) { if (!i.boot) { gig.msg = 'Crash. Nobody saw.'; draw(); } return false; } return true; }); if (gig.made >= 18 && !gig.items.length) return endShift();
    }
    person(gig.x, fl + 24, YOU, T, gig.go && play, gig.flip); blit(sprite('basket', 26, 11, () => { rbox('#4d93a0', 0, 0, 25, 10, 2); R('#8fd0d8', 1, 1, 23, 2); for (let i = 0; i < 5; i++) R('#33707c', 3 + i * 5, 4, 1, 5); }), gig.x - 7, fl - 9);
    gig.items.forEach(i => i.boot ? blit(sprite('boot', 13, 13, () => { rbox('#6a4632', 1, 0, 6, 11, 1); rbox('#6a4632', 1, 7, 11, 5, 1); R('#2b2038', 1, 11, 11, 1); }), i.x, i.y - 6) : blit(sprite('jar' + i.c, 11, 15, () => { rbox(i.c, 0, 3, 10, 12, 2); R('#f3e8cf', 2, 7, 6, 4); rbox('#d9a83a', 1, 0, 8, 4, 1); }), i.x, i.y - 6));
  } else if (gig.k == 'garage') {
    if (play) { if (gig.nut < 0) nextNut(); if (--gig.left <= 0) { if (!gig.hot) { gig.msg = 'Too slow. It spun away.'; draw(); } if (gig.seen >= gig.max) return endShift(); nextNut(); } }
    const x = W * .36, y = H * .5; blit(cached('bigwheel', 100, 100, () => { disc(INK, 50, 50, 47); disc('#4d4a5c', 50, 50, 45); disc('#33304a', 50, 50, 37); disc('#c9cedb', 50, 50, 35); disc('#9aa2b8', 50, 50, 33); disc('#d9dce6', 50, 50, 12); disc('#8d95a8', 50, 50, 8); }), Math.round(x - 50), Math.round(y - 50));
    for (let i = 0; i < NUTS; i++) { const [a, b] = nutAt(i), on = play && i == gig.nut, c = on ? gig.hot ? '#e2503a' : '#ffe04a' : gig.done[i] ? '#7fc08a' : '#6f778e'; if (on) { ctx.globalAlpha = .5; disc(c, a, b, 10); ctx.globalAlpha = 1; } disc(INK, a, b, 7); disc(c, a, b, 6); R('rgba(20,16,40,.45)', a - 2, b - 2, 5, 5); }
    person(W - 98, fl + 24, YOU, T);
  } else if (gig.k == 'shelter') {
    if (play) { gig.slide = Math.max(0, gig.slide - 3); if (++gig.wait > 100 * ease() - gig.n * 3) { gig.msg = `${PETS[gig.line[gig.n].id].name} wandered off.`; servedPet(); if (!gig || gig.phase == 'done') return; } }
    for (let i = 3; i >= 0; i--) { const p = gig.line[gig.n + i]; if (!p || gig.n + i >= gig.max) continue; const x = W - 124 - i * 32 - gig.slide; pet(p.id, x, fl + 22 - (i % 2) * 5, T + i * 11, gig.slide ? 'walk' : 'sit', false); if (!i && play) { rbox('#fffdf2', x - 1, fl - 28, 25, 23, 3); R('#fffdf2', x + 10, fl - 6, 4, 3); blit(sprite('ico' + p.want, 17, 17, ICON[p.want]), x + 3, fl - 25); } }
    person(W - 96, fl + 24, YOU, T, false, true);
  } else if (gig.k == 'decor') {
    if (play && gig.show > 0 && !--gig.show) { gig.msg = 'Now you. Same order.'; draw(); } if (play && gig.pause > 0 && !--gig.pause) { if (++gig.round >= 4) return endShift(); newOrder(); draw(); }
    person(W - 96, fl + 24, YOU, T, false, true); person(W * .3, fl + 18, strangers()[gig.round % 2].look, T + 30);
  }
  const bar = $('#gigbar'); if (bar) bar.style.width = 100 * (gig.k == 'market' ? gig.made / 18 : gig.k == 'garage' ? gig.seen / gig.max : gig.k == 'shelter' ? gig.n / gig.max : gig.round / 4) + '%';
}
function servedPet() { gig.n++; gig.wait = 0; gig.slide = 32; if (gig.n >= gig.max) return endShift(); draw(); }
function gigTap(x, y, moving) {
  if (gig.k == 'cups') { if (!moving && gig.phase == 'pick') pickCup([0, 1, 2].reduce((a, b) => Math.abs(cupX(b) - x) < Math.abs(cupX(a) - x) ? b : a)); return; } if (gig.phase != 'play') return;
  if (gig.k == 'market') gig.tx = Math.max(2, Math.min(W - 90, x - 6));
  if (gig.k == 'garage' && !moving) { let n = 0; for (let i = 1; i < NUTS; i++) if (Math.hypot(nutAt(i)[0] - x, nutAt(i)[1] - y) < Math.hypot(nutAt(n)[0] - x, nutAt(n)[1] - y)) n = i; if (Math.hypot(nutAt(n)[0] - x, nutAt(n)[1] - y) > 15) return; if (n != gig.nut) return; if (gig.hot) { gig.pts = Math.max(0, gig.pts - 1); gig.msg = 'Hot. Very hot.'; Sound.fx('no'); } else { gig.pts++; gig.done[n] = 1; gig.msg = pick(['Tight.', 'Clunk. Good.', 'That will hold.']); Sound.fx('place'); } if (gig.seen >= gig.max) return endShift(); nextNut(); draw(); }
}
function gigPanel() {
  if (gig.k == 'cups') return gig.phase == 'done' ? `<h2>${gig.won ? 'You found it' : 'Not that one'}</h2><p>${gig.won ? `The raccoon pays up. ${gig.pay} coins, one of them sticky.` : 'The raccoon shrugs, bows, and keeps the pebble.'}</p><button data-do="gigEnd">Take a bow</button>` : `<h2>${gig.phase == 'pick' ? 'Which cup?' : 'Watch the pebble'}</h2><p>${gig.phase == 'pick' ? 'Tap the cup you think it is under.' : 'Keep your eyes on the cup with the shiny pebble.'}</p>`;
  if (gig.phase == 'ready') return `<h2>${JOBS[gig.k].name}</h2><p class="big">${JOBS[gig.k].how}</p><button class="wide go" data-do="gigGo">Start the shift</button>`;
  if (gig.phase == 'done') return `<h2>${gig.q > .85 ? 'Brilliant shift' : gig.q > .5 ? 'Solid shift' : 'You turned up, and that counts'}</h2><p>${Math.round(gig.q * 100)}% done well. You earned ${gig.pay} coins.</p>${gig.up ? `<div class="speech">You are ${RANKS[rank(gig.k)].toLowerCase()} now. Your pay just went up.</div>` : ''}<button data-do="gigEnd">Clock out</button>`;
  const top = `<div class="bar"><i id="gigbar"></i></div><div class="head"><span class="fill">${gig.msg}</span><b>${gig.pts} of ${gig.max}</b></div>`;
  if (gig.k == 'shelter') return `${top}<div class="trio">${[['bowl', 'Food'], ['brush', 'Brush'], ['ball', 'Ball']].map(([k, n]) => `<button class="tile" data-do="care" data-v="${k}">${ico(k, 48)}<span>${n}</span></button>`).join('')}</div>`;
  if (gig.k == 'decor') return `${top}<div class="speech order">${gig.order.map((d, i) => gig.show > 0 || i < gig.got || gig.pause ? decorIcon(d, 40) : '<b>?</b>').join('')}</div><div class="trio">${gig.stock.map(d => `<button class="tile" data-do="fill" data-v="${d}" aria-label="${DECOR[d].name}" ${gig.show > 0 || gig.pause ? 'disabled' : ''}>${decorIcon(d, 46)}</button>`).join('')}</div>`;
  return top;
}

/* ---------- surprises in the street ---------- */
const sur = { x: 0, hop: 0 }, SUR_TAG = { box: '?', cups: 'Game?', hen: 'Bawk!', well: 'Wish?' };
function newSurprise() { const l = ['box', 'cups', 'hen', 'well'].filter(k => k != S.sur?.k); S.sur = !unlocked('odd') ? null : { k: pick(l), x: pick([238, 402, 460]), n: 0 }; sur.x = S.sur?.x || 0; }
function surpriseItem(gy, c) {
  const s = S.sur; if (!sur.x) sur.x = s.x; const run = Math.abs(s.x - sur.x) > 2; if (run) sur.x += Math.sign(s.x - sur.x) * 3.4; const x = Math.round(sur.x - c), y = gy + 25, hop = run ? Math.abs(Math.sin(T / 2)) * 4 : 0;
  return [y, () => {
    R('rgba(28,18,48,.28)', x - 1, y - 1, 18, 2);
    if (s.k == 'box') blit(sprite('surbox', 18, 16, () => { rbox('#d96a8a', 1, 4, 15, 11, 1); R('#fff3dc', 7, 4, 3, 11); R('#fff3dc', 1, 8, 15, 2); disc('#fff3dc', 5, 2, 2); disc('#fff3dc', 11, 2, 2); }), x, y - 15 - (T % 90 < 8 ? 2 : 0));
    if (s.k == 'hen') blit(sprite('hen', 17, 15, () => { rbox('#fdf3e3', 1, 5, 11, 8, 3); rbox('#fdf3e3', 8, 1, 6, 8, 2); R('#cf5743', 9, 0, 4, 2); R('#e8a03a', 14, 4, 2, 2); R(INK, 12, 4); R('#dcc9b0', 3, 8, 5, 3); R('#e8a03a', 5, 13, 1, 2); R('#e8a03a', 9, 13, 1, 2); }), x, y - 15 - hop, run ? s.x < sur.x : T % 200 < 100);
    if (s.k == 'well') blit(sprite('well', 24, 30, () => { for (let j = 0; j < 8; j++) R(j ? '#a8482a' : INK, 11 - j * 1.4, j, 3 + j * 2.8, 1); R('#7a4f38', 3, 8, 2, 12); R('#7a4f38', 19, 8, 2, 12); R(INK, 12, 8, 1, 8); rbox('#9aa0b4', 1, 18, 22, 11, 2); R('#4c93b0', 4, 18, 16, 2); R('#80869c', 5, 23, 5, 1); R('#80869c', 13, 25, 6, 1); }), x - 4, y - 29);
    if (s.k == 'cups') { raccoon(x - 2, y - 3, T); rbox('#b98a59', x - 5, y - 9, 28, 9, 1); [0, 1, 2].forEach(i => rbox('#cf5743', x - 2 + i * 8, y - 14, 6, 6, 1)); }
    if (T % 40 < 20) { const q = T % 40 / 20; R('#fff3b8', x + 18, y - 20 - q * 4, 1, 5); R('#fff3b8', x + 16, y - 18 - q * 4, 5, 1); }
  }];
}
const surSpot = gy => S.sur ? spotAt(S.sur.x - 6, gy + 25 - (S.sur.k == 'well' ? 31 : 22), 30, S.sur.k == 'well' ? 34 : 26, 'surprise', '', SUR_TAG[S.sur.k], 'high2') : '';
const prize = (h, p) => { S.sur = null; feed('fun', 12); did('surprise'); Sound.fx('happy'); save(); draw(); sheet(`<h2>${h}</h2><p>${p}</p><button data-do="close">Lovely</button>`); };
function meetSurprise() {
  const s = S.sur; if (!s) return;
  if (s.k == 'box') { const c = 8 + Math.floor(Math.random() * 14) + level().n * 2, g = pick(TOWNS[S.at].goods), r = Math.random(); if (r < .4) { S.coins += c; return prize('A present for whoever finds it', `Inside are ${c} coins and a note that says "you found it".`); } if (r < .75 && load() < cap()) { const n = add(g, 2); return prize('Somebody packed you lunch, sort of', `Inside: ${n} of ${GOODS[g].name.toLowerCase()}. They are in your van now.`); } gain(12); S.coins += 5; return prize('It is a smaller box', `Inside that is a smaller box. Inside that, 5 coins, and a sense of achievement.`); }
  if (s.k == 'hen') { if (++s.n < 3) { const old = s.x; s.x = pick([250, 330, 400, 470].filter(x => Math.abs(x - old) > 50 && x < streetW() - 30)); say(pick(['It has opinions about that.', 'Fast, for lunch.', 'She feinted left.']), you); Sound.fx('no'); return; } const c = 14 + level().n * 2; S.coins += c; return prize('Hen secured', `She is called Admiral. Her owner cries a bit and gives you ${c} coins.`); }
  if (s.k == 'well') return sheet(`<h2>A wishing well</h2><div class="speech">The sign says: 3 coins. No refunds. Wishes may arrive sideways.</div><button data-do="wish" ${S.coins < 3 ? 'disabled' : ''}>Toss in 3 coins</button><button class="plain" data-do="close">Keep them</button>`);
  S.sur = null; feed('fun', 15); did('surprise'); gig = { k: 'cups', title: 'Raccoon cups', phase: 'show', t: 0, at: [0, 1, 2], pea: Math.floor(Math.random() * 3), swaps: 0 }; place = 'gig';
}
const cupX = i => { const base = s => W / 2 + (s - 1) * 32; if (gig.sw && gig.sw.includes(i)) { const o = gig.sw[0] == i ? gig.sw[1] : gig.sw[0], k = gig.q; return base(gig.at[i]) + (base(gig.at[o]) - base(gig.at[i])) * k; } return base(gig.at[i]); };
function cupsScene() {
  gig.t++; const speed = (.07 + gig.swaps * .012) / ease();
  if (gig.phase == 'show' && gig.t > 55) { gig.phase = 'mix'; } if (gig.phase == 'mix') { if (!gig.sw) { const a = Math.floor(Math.random() * 3); gig.sw = [a, (a + 1 + Math.floor(Math.random() * 2)) % 3]; gig.q = 0; Sound.fx('tap'); } gig.q += speed; if (gig.q >= 1) { const [a, b] = gig.sw; [gig.at[a], gig.at[b]] = [gig.at[b], gig.at[a]]; gig.sw = null; if (++gig.swaps >= 7) { gig.phase = 'pick'; draw(); } } }
  landscape(S.at, 330, true, () => {
    const y = H - 30; person(W / 2 - 74, H - 10, YOU, T); S.pets.slice(0, 1).forEach(k => pet(k, W / 2 + 58, H - 8, T, 'sit', true)); ctx.save(); ctx.translate(W / 2, y + 4); ctx.scale(2, 2); ctx.imageSmoothingEnabled = false; ctx.drawImage(raccoonSprite(0, T % 90 < 5), -14, -26); ctx.restore(); rbox('#b98a59', W / 2 - 52, y, 104, 26, 2); R('#e0b57e', W / 2 - 51, y + 1, 102, 3); for (let i = 0; i < 7; i++) R('#8a6340', W / 2 - 44 + i * 14, y + 6, 1, 18);
    [0, 1, 2].forEach(i => { const x = Math.round(cupX(i)), open = i == gig.pea && (gig.phase == 'show' || gig.phase == 'done') || gig.phase == 'done' && i == gig.pick, back = gig.sw && gig.sw[1] == i, dy = gig.sw && gig.sw.includes(i) ? Math.sin(gig.q * 3.14) * (back ? -5 : 5) : 0, up = open ? gig.phase == 'show' ? Math.min(12, Math.max(0, (50 - gig.t) * .8)) : 12 : 0; if (open && i == gig.pea) { disc('#ffe04a', x, y - 1, 3); R('#fff', x - 1, y - 3); } blit(sprite('cup', 21, 21, () => { for (let j = 0; j < 19; j++) { const w = 6 + j * .2; R(INK, 10 - w, j, w * 2 + 1, 1); R(j < 3 ? '#e87a5f' : j > 14 ? '#f2d37a' : '#cf5743', 11 - w, j, w * 2 - 1, 1); } R('#f0a08a', 6, 3, 2, 11); }), x - 10, y - 16 + dy - up); });
  }); if (isNight()) R('rgba(24,22,84,.2)', 0, 0, W, H);
}
function pickCup(i) { gig.pick = i; gig.phase = 'done'; gig.won = i == gig.pea; gig.pay = 16 + level().n * 2; if (gig.won) { S.coins += gig.pay; gain(4); } Sound.fx(gig.won ? 'happy' : 'no'); save(); draw(); }
const WISHES = [() => { S.coins += 24; return 'Something goes clink. Then clink, clink, clink. 24 coins come back up.'; }, () => { S.rest = VT(); return 'A warm breeze. You feel as if you slept for a week. You are rested.'; }, () => { const k = townsfolk()[0]; S.friends[k] = (S.friends[k] || 0) + 6; return `${PEOPLE[k].name} waves from down the street for no reason at all. Your friendship grew.`; }, () => 'Plop. A small voice says "thank you".'];
const GIG_DO = {
  shift: k => { startShift(k); top0(); }, gigGo: () => { gig.phase = 'play'; if (gig.k == 'decor') newOrder(); top0(); }, gigEnd: () => { leaveGig(); top0(); },
  care: k => { if (gig?.phase != 'play' || gig.slide > 12) return; const p = gig.line[gig.n], ok = k == p.want; if (ok) gig.pts++; gig.msg = ok ? pick(['Very happy.', 'Exactly right.', 'Best day ever.']) : `${PETS[p.id].name} is being polite about it.`; Sound.fx(ok ? 'coin' : 'no'); servedPet(); },
  fill: d => { if (gig?.phase != 'play' || gig.show > 0 || gig.pause) return; if (d == gig.order[gig.got]) { Sound.fx('place'); if (++gig.got == gig.order.length) { gig.pts++; gig.msg = 'Perfect order.'; gig.pause = 34; Sound.fx('coin'); } } else { gig.msg = 'Not quite. They like it anyway.'; gig.pause = 48; Sound.fx('no'); } },
  keeper: k => shopWalk(W - 92, () => { inShop.flip = false; Sound.fx('tap'); const line = pick(KEEPER_SAYS[k]); if (S.tut >= 9 && free(k)) { const l = keeper(k, S.at); sheet(`<div class="flex">${face(l, 72)}<div class="speech">${line} Fancy a shift?</div></div><p>${JOBS[k].name}. ${JOBS[k].how} Pays up to ${topPay(k)} coins.</p><button data-do="hire" data-v="${k}">I can help</button><button class="plain" data-do="close">Not now</button>`); } else say(line, SAYX('keeper')); }),
  hire: k => { closeSheet(); startShift(k); top0(); },
  shopper: k => shopWalk(SHX(k) - 18, () => { inShop.flip = false; Sound.fx('tap'); if (!dealOn(k)) return say(pick(fit(k)?.shoppers || SHOPPER_SAYS[k] || SHOPPER_SAYS.market), SAYX(SHX(k) + 6)); const g = wants(), have = Math.min(2, S.goods[g] || 0), p = Math.max(6, GOODS[g].at[S.at]) * 2; sheet(`<div class="flex">${face(shopper(k), 72)}<div class="speech">I have been looking everywhere for ${GOODS[g].name.toLowerCase()}. I will pay double.</div></div><p>${have ? `You have ${S.goods[g]}. They want ${have}, at ${p} coins each.` : `You are not carrying any. They will be here until you drive off.`}</p>${have ? '<button data-do="deal">Sell to them</button>' : ''}<button class="plain" data-do="close">${have ? 'Keep it' : 'I will look out for some'}</button>`); }),
  deal: () => { const g = wants(), n = Math.min(2, S.goods[g] || 0), p = Math.max(6, GOODS[g].at[S.at]) * 2; if (!n || S.deal === VT()) return; S.goods[g] -= n; S.coins += n * p; S.deal = VT(); Sound.fx('happy'); closeSheet(); toast(`Sold for ${n * p} coins.`); },
  peek: k => { S.peek = VT(); const c = 6 + level().n; S.coins += c; Sound.fx('coin'); say(`A raccoon! It drops ${c} coins and pretends to be a hat.`, SAYX(W - 100)); },
  stroke: i => shopWalk(14 + i * 34 + 16, () => { inShop.flip = true; Sound.fx('happy'); say(pick(PET_SAYS), SAYX(24 + i * 34)); feed('fun', 10); did('pet'); }),
  surprise: () => { if (S.sur) walkTo(S.sur.x + (you.x < S.sur.x ? -18 : 22), GY() + 27, reach(meetSurprise)); },
  wish: () => { if (S.coins < 3 || S.sur?.k != 'well') return; S.coins -= 3; const t = pick(WISHES)(); prize('You made a wish', t); },
};
function leaveGig() { const k = gig.k; gig = null; place = k == 'cups' ? null : k; inShop.x = inShop.tx = W - 92; }
