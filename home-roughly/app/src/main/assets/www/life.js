// Walking around town, and living in the van: cooking, sleeping, TV, music and small comforts.
const SIGNY = { market: 62, decor: 68, garage: 62, shelter: 60 }, LOT = 124, SHOPX = 372, SHOPW = 58;
const shopsHere = () => FITS[S.at] ? Object.keys(FITS[S.at]) : ['market', 'decor', ...(TOWNS[S.at].garage ? ['garage'] : []), 'shelter'];
const streetW = () => SHOPX + shopsHere().length * SHOPW + 8 + extraStreet(), LOCALX = [158, 300, 270], RIDERX = 212;
const SHOPFRONT = { pickle: ['#e9e0c8', '#8fbcbc', '#d9b27a', '#b9cfa0'], dust: ['#e79a72', '#efd9ae', '#c9a0a0', '#d9b27a'], maple: ['#b98556', '#d9a872', '#a8743f', '#c9a46a'], fizz: ['#e8d2a8', '#bcd3dc', '#c9b3c9', '#e6c0b0'], far: ['#d9d4e4', '#f0e2cc', '#c0bade', '#cfd8c0'] };
const shopRow = (reg, list) => sprite('row' + reg + list, list.length * SHOPW, 100, () => list.forEach((k, i) => {
  const x = i * SHOPW + 5, wall = SHOPFRONT[reg][i], w = 46;
  if (k == 'market') house(x, w, 40, wall, '#3f7f5c', { win: [[4, 19, 20, 12]], door: 30, awn: [2, 11, 42, '#58914e'] });
  if (k == 'decor') { house(x, w, 46, wall, '#8a4a5a', { win: [[4, 20, 22, 17], [6, 5, 9, 8]], door: 31, doorC: '#4d6fa0', awn: [2, 14, 26, '#e0953a'] }); R('#f2b632', x + 11, 80, 7, 4); R('#8a5a36', x + 14, 84, 1, 6); }
  if (k == 'garage') { house(x, w, 42, wall, '#54607c', { flat: 1 }); box('#8d95a8', x + 4, 71, 27, 29); for (let j = 74; j < 98; j += 4) R('#6f778e', x + 5, j, 25, 1); rbox('#7a4436', x + 34, 81, 10, 19, 1); disc(INK, x + 1, 95, 5); disc('#4d4a5c', x + 1, 95, 3); }
  if (k == 'shelter') house(x, w, 38, wall, '#b8574a', { win: [[5, 14, 12, 11]], door: 21, doorC: '#6f9f6a', boxes: 1, chimney: 32 });
  const s = 100 - { market: 40, decor: 46, garage: 42, shelter: 38 }[k]; ctx.save(); ctx.translate(x + 14, s - (k == 'garage' ? 22 : 24)); rbox('#fff6e0', -2, -2, 21, 20, 2); ICON[k](); ctx.restore();
}));

/* ---------- walking in town ---------- */
const you = { x: 134, y: 0, tx: 134, ty: 0, then: null, flip: false }, tail = [], folk = {}; let cam = 0, bubble = null, walked = 0;
const CHAT = {
  pickle: ['The fog and I have an understanding.', 'Lost a boot to the tide. Gained a different boot.', 'If a gull looks at your lunch, it is already gone.', 'My cousin pickled a pear. We do not talk about it.'],
  dust: ['I came for gas in spring. Lovely here, isn\'t it.', 'That tumbleweed has been past twice today.', 'You get used to the pink light. You start to need it.', 'Shade is the local currency. That, and coins.'],
  maple: ['Forty years of leaves. I have one rake.', 'Smell that? That is Hob being patient.', 'I wore a summer hat once. People stared.', 'The squirrels here have savings accounts.'],
  fizz: ['My eyebrows froze. Then the bath. Now I am brand new.', 'The soda is free if you drink it off the rock.', 'Never lend a towel up here. Never.', 'That mountain hums at night. In tune, mostly.'],
  far: ['Shh. It is nearly dark. We are all very excited.', 'I count windmills to fall asleep. There are three.', 'You can hear lavender grow. It sounds like nothing.', 'Somebody saw a comet and somebody else saw it first.'],
};
const strangers = () => { const f = folk[S.at]; if (f?.day === today()) return f; const l = [0, 1, 2].map(i => ({ ...walker([236, 395, 455][i]), i, look: someone(seedOf(S.at) * 3 + i * 17 + today() * 5) })); l.day = today(); return folk[S.at] = l; }; // different faces every day
const say = (text, who) => { bubble = { text, who, until: T + 110 }; $('#say').textContent = text; };
function walkTo(x, y, then) {
  you.tx = Math.max(8, Math.min(streetW() - 20, x)); you.ty = Math.max(GY() + 14, Math.min(H - 5, y ?? you.ty)); you.then = then || null; bubble = null; walked++; you.v = Math.max(2.7, Math.hypot(you.tx - you.x, you.ty - you.y) / 60);
  if (window.FAST) { you.x = you.tx; you.y = you.ty; const f = you.then; you.then = null; f?.(); }
}
// Your feet. Runs between the ordinary steps too, so walking is smooth on fast screens.
const finger = { down: false, on: false, x: 0, y: 0, x0: 0, y0: 0, at: 0, spot: false, used: false }; let stepAt = 0;
const walkable = () => $('#sheet').hidden && S.office == null && (tab == 'town' ? !place ? !S.trip || atSea() : place == 'site' || !!SHOPS[place] : tab == 'home' && !edit && !cook && !tv), onFoot = () => tab == 'town' && !place && !S.trip;
const gliding = () => onFoot() ? S.office == null && (you.moving || finger.on || you.pan) : tab == 'town' && (place == 'site' ? trip1.go : !place && atSea() && !!sea?.moving);
const pace = o => { const now = performance.now(), dt = Math.min(2, (now - (o.at || 0)) / 33.3); o.at = now; return dt; }; // how many steps since last time
function stepYou() {
  const now = performance.now(), dt = Math.min(2, (now - stepAt) / 33.3), k = 1 - Math.pow(.72, dt); stepAt = now;
  if (finger.on || you.gx || you.gy2) { // led by the finger: ease up to speed, ease back down
    let gx = 0, gy = 0; if (finger.on) { const dx = finger.x - (you.x + 6 - cam), dy = finger.y - 6 - you.y, pull = (d, top) => Math.abs(d) < 5 ? 0 : Math.sign(d) * Math.min(top, Math.abs(d) / 13); gx = pull(dx, 4.6); gy = pull(dy, 2.2); } // a thumb near you is a stroll, a thumb far away is a run
    you.gx = (you.gx || 0) + (gx - (you.gx || 0)) * k; you.gy2 = (you.gy2 || 0) + (gy - (you.gy2 || 0)) * k; if (!finger.on && Math.hypot(you.gx, you.gy2) < .25) you.gx = you.gy2 = 0;
    you.x = you.tx = Math.max(8, Math.min(streetW() - 20, you.x + you.gx * dt)); you.y = you.ty = Math.max(GY() + 14, Math.min(H - 5, you.y + you.gy2 * dt)); you.moving = Math.hypot(you.gx, you.gy2) > .4; if (Math.abs(you.gx) > .3) you.flip = you.gx < 0; you.sp = 2;
  } else {
    const dx = you.tx - you.x, dy = you.ty - you.y, d = Math.hypot(dx, dy); you.sp = Math.min(you.v || 2.7, (you.sp || .8) + dt * .5); const v = Math.min(you.sp, d * .3 + .7) * dt; you.moving = d > Math.max(v, .6);
    if (you.moving) { you.x += dx / d * v; you.y += dy / d * v; if (Math.abs(dx) > 1) you.flip = dx < 0; } else { you.x = you.tx; you.y = you.ty; you.sp = 0; if (you.then) { const f = you.then; you.then = null; f(); } }
  }
  S.pets.slice(0, 2).forEach((k, i) => { const a = tail[i] ||= { x: you.x - 20 }, fo = ((S.partner ? 1 : 0) + homeKids().length) * 14, goal = you.x + (you.flip ? 16 + fo + i * 22 : -24 - fo - i * 22); a.go = Math.abs(goal - a.x) > 3; if (a.go) { a.flip = goal < a.x; a.x += Math.sign(goal - a.x) * Math.min(3.2, Math.abs(goal - a.x) * .12 + .4) * dt; } });
  const want = place == 'camera' && shot ? shot.cam : Math.max(0, Math.min(streetW() - W, (chatting() && !atSite ? (you.x + themAt().x) / 2 : you.x) + 6 - W / 2)); cam += (want - cam) * (place == 'camera' ? 1 : 1 - Math.pow(.86, dt)); if (Math.abs(want - cam) < .3) cam = want; you.pan = cam != want;
}
const aimThumb = () => { const b = cv.getBoundingClientRect(); finger.x = (finger.px - b.left) / b.width * W; finger.y = (finger.py - b.top) / b.height * H; };
function leadOn() { if (finger.on || !walkable()) return; finger.on = finger.used = true; aimThumb(); bubble = null; if (onFoot()) { you.then = null; you.gx = you.gx || (you.moving ? (you.flip ? -1.5 : 1.5) : 0); walked++; if (!S.tips.includes('hold')) S.tips.push('hold'); } }
function holdWalk() { // once a step: a long press starts the walk, and indoors the finger leads you left and right
  if (!finger.down) return; if (!walkable()) return thumbUp(); if (!finger.on && performance.now() - finger.at > (finger.spot ? 420 : 190)) leadOn(); if (!finger.on || onFoot()) return; const x = finger.x - 6;
  if (tab == 'home') innWalk(x - room().x, inn.td); else if (place == 'site') siteWalk(x + trip1.cam); else if (place) shopWalk(x); else seaWalk(x + seaYou().cam);
}
const reach = f => () => { f(); save(); draw(); top0(); };
function strollTown() { // one step of everyone on the street
  liveTown();
  if (!you.y) you.y = you.ty = FEET() + 6; if (you.H !== H) { const d = you.H ? GY() - you.gy : 0; you.y += d; you.ty += d; you.H = H; you.gy = GY(); } stepYou(); if (strollTown.t == T) return; strollTown.t = T;
  strangers().forEach(s => { if (bubble?.who === s) { s.wait = 40; s.go = false; return; } if (s.wait-- > 0) { s.go = false; return; } if (Math.abs(s.x - s.to) < 1) { s.to = 150 + Math.random() * (streetW() - 190); s.wait = 60 + Math.random() * 160; } else { s.flip = s.to < s.x; s.x += Math.sign(s.to - s.x) * .6; s.go = true; } });
}
function street() {
  strollTown(); const c = Math.round(cam);
  landscape(S.at, c, true, gy => {
    const vy = FEET(), vx = 14 - c, top = vy - 80, items = [];
    items.push([vy, () => { R('rgba(24,16,44,.35)', vx + 3, vy - 2, 102, 4); blit(rvSprite(PAINTS[S.paint], stats(), S.rider && RIDERS[S.rider.id], false, S.up), vx, top); [21, 85].forEach(a => wheel(vx + a, vy - 7, 0, 7)); }]);
    LIGHTS = LIGHTS.filter(l => l[0] > vx + 100); RV_LIGHTS.forEach(l => LIGHTS.push([vx + l[0], top + 20 + l[1], l[2], l[3]])); if (S.up.loft) [14, 34, 54].forEach(a => LIGHTS.push([vx + a, top + 22, 10, 5]));
    locals().forEach((n, i) => items.push([gy + 17, () => person(n.x - c, gy + 17, lookNow(n.k), T + i * 40, n.go, S.tut < 9 ? you.x < n.x : n.flip)])); items.push(...streetSigns(c, gy), ...nearSide(c, gy), ...park(c), ...leftovers(c, gy), ...epFigure(c, gy), ...(small() ? [] : [campfire(c, gy)]), ...(S.tut < 9 || small() ? [] : [stallDraw(c, gy)]), ...busDraw(c, gy), ...cozyStreet(c, gy), ...clueDraw(c, gy), ...catDraw(c, gy), ...familyOut(c), ...townItems(c, gy));
    if (S.offer) { const o = RIDERS[S.offer]; items.push([gy + 21, () => o.raccoon ? raccoon(RIDERX - c, gy + 21, T) : person(RIDERX - c, gy + 21, o.look, T + 70, false, you.x < RIDERX)]); }
    strangers().forEach(s => items.push([gy + 13 + s.i * 9, () => person(s.x - c, gy + 13 + s.i * 9, collector(s.i) == 'zeb' ? PIM.look : s.look, T + s.i * 30, s.go, s.flip)]));
    S.pets.slice(0, 2).forEach((k, i) => { const a = tail[i]; items.push([you.y - 1 - i, () => pet(k, a.x - c, you.y - 1 + i, T + i * 30, a.go ? 'walk' : 'sit', a.go ? a.flip : you.x < a.x)]); });
    if (S.sur) items.push(surpriseItem(gy, c));
    items.push([you.y, () => person(you.x - c, you.y, YOU, T + 20, you.moving, you.flip)]); items.sort((a, b) => a[0] - b[0]).forEach(i => i[1]()); passersby(c, gy); chatterBubble(c); hugs(c);
    if (you.moving && !you.then && !finger.on && !you.gx) { const q = T % 16 / 16; ctx.globalAlpha = 1 - q; R('#fff3b8', you.tx - c + 5 - q * 4, you.ty, 3 + q * 8, 1); ctx.globalAlpha = 1; }
  });
}
const spotAt = (a, b, w, h, act, v, tag, cls = '', extra = '', mark = '') => `<button class="spot ${cls}" data-do="${act}" data-v="${v}" ${extra} style="left:${a / W * 100}%;top:${b / H * 100}%;width:${w / W * 100}%;height:${h / H * 100}%">${tag ? `<span>${tag}</span>` : ''}${mark ? bang(mark) : ''}</button>`;
// The mark over anything that wants you: red for something new, gold for a favor somebody is still waiting on.
const bang = c => `<em class="bang"><img class="px" alt="" src="${url('bang' + c, () => paintOn(canvas(9, 16), () => { R(INK, 1, 0, 7, 10); R(INK, 2, 10, 5, 6); R(INK, 1, 11, 7, 4); R('#fffaf0', 2, 1, 5, 8); R('#fffaf0', 3, 9, 3, 1); R('#fffaf0', 2, 12, 5, 2); R('#fffaf0', 3, 11, 3, 4); const [a, b] = c == 'red' ? ['#e2503a', '#ff8a6a'] : ['#f2a92a', '#ffd76a']; R(a, 3, 1, 3, 7); R(b, 3, 1, 1, 5); R(a, 3, 12, 3, 2); R(b, 3, 12, 1, 1); }))}"></em>`;
function streetSpots() {
  const gy = GY(), y = FEET(), top = S.up.loft ? 66 : 50; let h = shopsHere().map((k, i) => spotAt(SHOPX + i * SHOPW + 5, gy - Math.min(76, signY(k)), 46, Math.min(76, signY(k)) + 6, 'enter', k, shopName(k), 'shopfront')).join('');
  h += spotAt(14, y - top, 106, top, 'home', '', small() ? 'Your truck' : 'Home', 'van'); strangers().forEach(s => { h += spotAt(s.x - 5, gy + 13 + s.i * 9 - 30, 22, 32, 'hello', s.i, collector(s.i) ? ico('binder', 24) : '', 'stranger', `aria-label="Say hello" data-folk="${s.i}"`); });
  if (!small()) h += spotAt(FIREX - 4, fireY(gy) - 16, 26, 22, 'fire', '', S.tut >= 9 ? 'Fire' : '', '', 'aria-label="Campfire"');
  h += busSpot(gy) + cozySpots(gy) + signSpots(gy); if (epHere()) h += spotAt(EPX - 6, gy - 14, 24, 33, 'episode', '', '', 'high2', `aria-label="${EP[epHere()].title}"`, 'red'); townsfolk().forEach((k, i) => { h += spotAt(locals()[i].x - 5, gy - 14, 22, 33, 'chat', k, PEOPLE[k].name + (isBday(k) && S.tut >= 9 ? ' ' + ico('cake', 17) : '') + (hearts(k) ? ` ${ico('heart', 17)}${hearts(k)}` : ''), S.talked[k] === VT() && !favorMark(k) ? 'quiet' : '', `data-npc="${k}"`, favorMark(k) || (freshStory(k) && !lessonNow()?.who ? 'red' : '')); });
  h += catSpot(gy) + surSpot(gy) + clueSpots(gy) + townSpots(gy); if (S.offer) h += spotAt(RIDERX - 6, gy - 10, 26, 33, 'rider', '', 'Ride?', 'high'); return h;
}
function nearby(box, street) { // only the two things closest to you say what they are
  const px = (street ? you.x : place == 'site' ? trip1.x : seaYou().x) + 6, l = []; box.querySelectorAll('.spot').forEach(e => { if (!e.firstElementChild || e.firstElementChild.tagName != 'SPAN') return; const q = e.style, x = parseFloat(q.left) / 100 * W, w = parseFloat(q.width) / 100 * W, y = (parseFloat(q.top) + parseFloat(q.height)) / 100 * H; l.push([Math.max(0, Math.abs(x + w / 2 - px) - w / 2) + (street ? Math.max(0, Math.abs(y - you.y) - 20) * .4 : 0), e]); });
  l.sort((a, b) => a[0] - b[0]).forEach(([d, e], i) => e.classList.toggle('near', i < 2 && d < 36));
}
function follow() { // keeps the tappable layer, bubble and edge arrow in step with the camera
  const s = cv.getBoundingClientRect().width / W, onStreet = tab == 'town' && (!place || chatting() && !atSite) && !S.trip, box = $('#spots'); if (tab != 'town' || place && place != 'site' || !place && !S.trip?.sea) box.style.transform = onStreet ? `translateX(${-Math.round(cam) * s}px)` : '';
  if (onStreet) strangers().forEach(q => { const e = box.querySelector(`[data-folk="${q.i}"]`); if (e) e.style.left = (q.x - 5) / W * 100 + '%'; }); if (onStreet) locals().forEach(q => { const e = box.querySelector(`[data-npc="${q.k}"]`); if (e) e.style.left = (q.x - 5) / W * 100 + '%'; });
  if (onStreet) box.querySelectorAll('.spot[data-npc],.spot[data-folk]').forEach(e => e.classList.toggle('hush', !!talkers?.p.some(q => q.k ? q.k == e.dataset.npc : q.i == e.dataset.folk) || !!bubble && (bubble.who?.k ? bubble.who.k == e.dataset.npc : bubble.who?.i != null && bubble.who.i == e.dataset.folk)));
  const away = onStreet || tab == 'town' && (place == 'site' || !place && atSea()); box.classList.toggle('shy', away); if (away) nearby(box, onStreet);
  const b = $('#say'); if (bubble && T > bubble.until) bubble = null; const at = bubble && (bubble.who?.sx != null ? SHOPS[place] ? [bubble.who.sx, bubble.who.sy] : null : onStreet && bubble.who !== inn ? [(bubble.who.x ?? you.x) + 6 - cam, GY() - 18] : tab == 'home' && !edit && !cook && !tv && bubble.who === inn ? [room().x + inn.x + 6, inn.sy - 30] : null);
  b.hidden = !at; if (at) { const w = cv.getBoundingClientRect().width; b.style.left = Math.max(100, Math.min(w - 100, at[0] * s)) + 'px'; b.style.top = Math.max(56, at[1] * s) + 'px'; }
  const h = onStreet && $('#spots .hint'), a = $('#arrow'); let side = ''; if (h) { const x = parseFloat(h.style.left) / 100 * W - cam; side = x + parseFloat(h.style.width) / 100 * W < 14 ? 'left' : x > W - 14 ? 'right' : ''; } a.hidden = !side; a.className = side;
}

/* ---------- living in the van ---------- */
let edit = false, cook = null, tv = null, doing = null;
const inn = { x: 96, deck: 0, tx: 96, td: 0, sy: 100, climb: 0, then: null, flip: false };
const USE = {
  shower: ['wash', 'Wash'],
  hob: ['cook', 'Cook'], stove: ['cook', 'Cook'], cot: ['sleep', 'Sleep'], bunk: ['sleep', 'Sleep'], hammock: ['sleep', 'Nap'], tv: ['tv', 'TV'], radio: ['music', 'Radio'], jukebox: ['music', 'Music'], record: ['music', 'Music'],
  armchair: ['rest', '', ['Ahh. This chair knows me.', 'Five minutes. Possibly forty.']], bookcase: ['rest', '', ['Chapter one. The duck had a plan.', 'I have read this one. I was wrong about it.', 'A map falls out. It is of this van.']], tub: ['rest', '', ['Hot water, moving house. Remarkable.', 'I live here now. In the tub.']],
  telescope: ['rest', '', ['That star is winking. Or I am.', 'I can see a cow from here. Hello, cow.']], globe: ['rest', '', ['Spin it. Point. Somewhere in the lavender.']], banjo: ['rest', '', ['Plunk. Plunk. Yes, that is all of it.']], bell: ['rest', '', ['Ding. Nobody comes. Perfect.']], cooler: ['rest', '', ['One soda. For the road. And one for now.']],
  gull: ['rest', '', ['It is judging the curtains.']], clock: ['rest', '', ['Half past nonsense already.']], snowglobe: ['rest', '', ['Shake it. Weather, on demand.']], sorter: ['rest', '', ['Five slots empty. They got where they were going.']], pump: ['rest', '', ['It still thinks petrol is four pence.']], porthole: ['rest', '', ['The world, but round.']],
  cactus: ['rest', '', ['A small sip for you. Good talk.']], fern: ['rest', '', ['Watered. It leaned in, I swear.']], kelp: ['rest', '', ['Do you water kelp? I salted it.']], herbshelf: ['rest', '', ['Smells like a good soup is coming.']], lavpot: ['rest', '', ['Calmer already.']], moonflower: ['rest', '', ['It opens when nobody is looking.']], succulent: ['rest', '', ['One drop. It is thrilled.']],
};
const MEALS = {
  soup: { name: 'Herb soup', need: { herbs: 2 }, does: '25% more coins on arrival', fx: 'coins', c: '#8fae3f' }, toastie: { name: 'Pickle toastie', need: { pickles: 1 }, does: '2 more friendship from every talk', fx: 'friend', c: '#e0a848' },
  pancakes: { name: 'Maple pancakes', need: { syrup: 1 }, does: '1 more find on arrival', fx: 'find', c: '#d9843a' }, popcorn: { name: 'Salty popcorn', need: { salt: 2 }, does: '25% more coins on arrival', fx: 'coins', c: '#f6e6a0' },
  tea: { name: 'Lavender tea', need: { lavender: 1 }, does: 'Your next drive uses half the fuel', fx: 'quick', c: '#a58be0' }, float: { name: 'Fizzy float', need: { soda: 1 }, does: '1 more find on arrival', fx: 'find', c: '#5fc4c8' },
};
const STEPS = ['Chop', 'Stir', 'Serve'], mealFx = k => S.meal && MEALS[S.meal.id].fx == k, rested = () => S.rest === VT(), tempo = () => (rested() ? .7 : 1) * (great() ? .87 : 1);
const DREAMS = ['You dreamed the van had legs. It was very polite about stairs.', 'You dreamed of a town with one door and everybody holding it open.', 'You dreamed you were a road. People kept thanking you.', 'You dreamed of soup the size of a lake. You had the right spoon.', 'You dreamed every sign said YES.', 'You dreamed the moon needed parking help. You got it in first try.'];
function innWalk(x, deck, then) { inn.tx = Math.max(2, Math.min(COLS * C - 16, x)); inn.td = S.up.loft ? deck : 0; inn.then = then || null; bubble = null; doing = null; if (window.FAST) { inn.x = inn.tx; inn.deck = inn.td; inn.climb = 0; const f = inn.then; inn.then = null; f?.(); } }
const LADDER = COLS * C - 15;
function innStep(o) {
  const goal = inn.deck != inn.td ? LADDER : inn.tx, d = goal - inn.x; inn.moving = Math.abs(d) > 1.4; if (inn.moving) { inn.x += Math.sign(d) * 1.4; inn.flip = d < 0; }
  else if (inn.deck != inn.td) { inn.moving = true; inn.climb += .05; if (inn.climb >= 1) { inn.deck = inn.td; inn.climb = 0; } } else { inn.x = goal; if (inn.then) { const f = inn.then; inn.then = null; f(); } }
  const base = k => o.y + (k ? 41 : o.rh + 2); inn.sy = base(inn.deck) + (base(inn.td) - base(inn.deck)) * inn.climb;
}
function drawYou(o) { // you, wherever you are in the van and whatever you are up to
  innStep(o); if (doing && T > doing.until) { const f = doing.end; doing = null; f?.(); }
  if (doing?.kind == 'sleep') { const p = doing.p, d = DECOR[p.id], x = o.x + p.x * C, y = o.y + (p.y + d.h) * C - ({ cot: 11, bunk: 14, hammock: 12 }[p.id]); ctx.save(); ctx.translate(Math.round(x + 3), Math.round(y)); ctx.rotate(-Math.PI / 2); ctx.drawImage(personSprite(YOU, 0, true), 0, 0, 18, 17, -5, 0, 18, 17); ctx.restore(); rbox('#6d78b8', x + 17, y - 8, d.w * C - 20, 10, 2); R('#f2d37a', x + 19, y - 5, d.w * C - 24, 2); for (let i = 0; i < 3; i++) { const q = (T + i * 14) % 42; ctx.globalAlpha = 1 - q / 42; const a = x + 12 + q * .3, b = y - 12 - q * .5, s = 3 + i; R('#fff', a, b, s, 1); R('#fff', a, b + s, s, 1); for (let j = 1; j < s; j++) R('#fff', a + s - j - .5, b + j); ctx.globalAlpha = 1; } return; }
  const sit = doing?.kind == 'rest' && doing.p.id == 'armchair' ? 5 : 0; person(o.x + inn.x, inn.sy - sit, YOU, T, inn.moving, inn.flip);
  if (doing?.kind == 'wash') { const p = doing.p, x = o.x + p.x * C, y = o.y + p.y * C; for (let i = 0; i < 9; i++) R('#bfe6f6', x + 3 + i % 5 * 2, y + 6 + (T * 2 + i * 7) % 22, 1, 3); rbox('#f3e8cf', x + 1, y + 12, 14, 17, 1); for (let i = 0; i < 4; i++) R('#5fb4d8', x + 3 + i * 3, y + 13, 1, 15); for (let i = 0; i < 4; i++) { const q = (T * .5 + i * 9) % 36; ctx.globalAlpha = .7 * (1 - q / 36); disc('#fff', x + 4 + i * 3 + Math.sin(q / 5) * 2, y + 6 - q * .5, 2); ctx.globalAlpha = 1; } }
  if (cook && cook.phase != 'menu') for (let i = 0; i < 5; i++) { const q = (T * .5 + i * 6) % 30; ctx.globalAlpha = .6 * (1 - q / 30); disc('#ffffff', o.x + inn.x + (inn.flip ? -8 : 20) + Math.sin(q / 4 + i) * 2, inn.sy - 24 - q * .7, 1 + Math.floor(q / 12)); ctx.globalAlpha = 1; }
}
const deckOf = p => S.up.loft && p.y + DECOR[p.id].h <= 5 ? 1 : 0;
function useItem(i) {
  const p = S.placed[i], u = USE[p.id] || (potOf(p.id) >= 0 ? ['pot', ''] : null), d = DECOR[p.id]; if (!u) return; const x = p.x * C + d.w * C / 2 - 6;
  innWalk(u[0] == 'cook' || u[0] == 'tv' ? x - d.w * 4 - 5 : x, deckOf(p), reach(() => {
    inn.flip = false; if (u[0] == 'pot') tendPot(potOf(p.id)); else if (u[0] == 'pc') openPc(); else if (u[0] == 'cook') { cook = { phase: 'menu' }; Sound.fx('lift'); } else if (u[0] == 'tv') { tv = { ch: Math.floor(Math.random() * SHOWS.length) }; feed('fun', 25); did('tv'); Sound.fx('tap'); }
    else if (u[0] == 'music') { const l = myTunes(), n = l.indexOf(S.tune || 'home'); S.tune = l[(n + 1) % l.length]; feed('fun', 12); did('music'); say(`Now playing: ${TUNES[S.tune]}`, inn); }
    else if (u[0] == 'sleep') { doing = { kind: 'sleep', p, until: T + 130, end: () => { did('sleep'); const go = !S.trip; if (go) toMorning(); S.rest = VT(); feed('rest', 100); S.queue = S.queue.filter(q => q != 'ledger'); save(); draw(); sheet(`<h2>${go ? dateName() : 'A nap on the move'}</h2>${go ? `<p>${weatherLine()}</p>${houseMorning()}` : ''}<div class="speech">${pick(DREAMS)}</div><p>You are rested, so talking and cooking are easier today.</p>${go ? ledgerHtml() : ''}<button data-do="close">Up you get</button>`); } }; Sound.fx('go2'); }
    else if (u[0] == 'wash') { inn.x = inn.tx = x; doing = { kind: 'wash', p, until: T + 120, end: () => { feed('wash', 100); did('wash'); save(); draw(); say(pick(['New person. Same van.', 'The water was warm the whole time. A miracle.', 'I sang both parts.']), inn); } }; Sound.fx('lift'); }
    else { doing = { kind: 'rest', p, until: T + 100 }; say(pick(u[2]), inn); feed('rest', 6); feed('fun', 6); Sound.fx('tap'); }
  }));
}
const homeSpots = () => { const o = room(); return S.placed.map((p, i) => { const q = potOf(p.id), g = q >= 0 && POTS(q), u = USE[p.id] || (q >= 0 ? ['pot', !g ? 'Plant' : ripe(g) ? 'Pick' : g.wet ? '' : 'Water'] : null), d = DECOR[p.id]; return u ? spotAt(o.x + p.x * C, o.y + p.y * C, d.w * C, d.h * C, 'use', i, u[1], 'use', u[1] ? '' : `aria-label="${d.name}"`) : ''; }).join('') + familySpots(o) + (S.trip ? '' : spotAt(o.x + 161, o.y + o.rh - 18, 22, 26, 'travel', '', unlocked('drive') ? 'Drive' : '', 'use', 'aria-label="Driver seat"')); };
const TUNES = { home: 'Kettle On', road: 'Open Windows', pickle: 'Harbour Waltz', dust: 'Eleven Signs', maple: 'Slow Syrup', fizz: 'Bubbles Up', far: 'Last Light' };

/* ---------- cooking ---------- */
const canCook = m => Object.entries(m.need).every(([g, n]) => haveOf(g) >= n);
const beatZone = w => ({ w, a: 10 + Math.random() * (80 - w), pos: 0, t0: performance.now() });
function startCook(id) { const m = MEALS[id]; if (!canCook(m)) return; for (const g in m.need) useUp(g, m.need[g]); cook = { phase: 'time', id, n: 0, pts: 0, ...beatZone(30) }; }
function cookTap() {
  const off = Math.abs(cook.pos - cook.a - cook.w / 2) / (cook.w / 2), got = off <= .4 ? 2 : off <= 1 ? 1 : 0; cook.pts += got; cook.last = ['A bit rushed.', 'Nice.', 'Perfect!'][got]; Sound.fx(got ? 'coin' : 'no');
  if (++cook.n < 3) { Object.assign(cook, beatZone(30 - cook.n * 4)); return; } cook.phase = 'done'; S.had[cook.id] = 1; S.meal = { id: cook.id, left: cook.pts >= 5 ? 2 : 1 }; gain(4); feed('food', 50); did('cook'); Sound.fx('happy');
}
const beatBar = g => `<div class="beat"><span style="left:${g.a}%;width:${g.w}%"></span><span class="best" style="left:${g.a + g.w * .3}%;width:${g.w * .4}%"></span><i id="beat"></i></div>`;
const plate = (id, s = 48) => `<img class="px" alt="" width="${s}" height="${s}" src="${url('meal' + id, () => sprite('meal' + id, 17, 17, () => { rbox('#fff6e0', 0, 8, 17, 7, 3); rbox(MEALS[id].c, 3, 5, 11, 7, 2); R(mix(MEALS[id].c, '#ffffff', .4), 5, 6, 4, 1); R('#ffffff', 5, 1, 1, 3); R('#ffffff', 10, 0, 1, 3); }))}">`;
function cookPanel() {
  if (cook.phase == 'time') return `<div class="head">${plate(cook.id)}<h2>${MEALS[cook.id].name}</h2><span class="pips">${STEPS.map((_, i) => `<i class="${i < cook.n ? 'on' : ''}"></i>`).join('')}</span></div>${beatBar(cook)}<p>${cook.last || 'Tap when the marker is in the green. Three steps.'}</p><button class="wide" data-do="cookTap">${STEPS[cook.n]}</button>`;
  if (cook.phase == 'done') return `<div class="center">${plate(cook.id, 112)}</div><h2>${MEALS[cook.id].name}, ${cook.pts >= 5 ? 'beautifully done' : cook.pts > 2 ? 'nicely done' : 'eaten bravely'}</h2><p>${MEALS[cook.id].does}. ${S.meal.left > 1 ? 'There are leftovers, so it lasts two trips.' : 'Lasts until your next arrival.'}</p><div class="pair"><button data-do="cookEnd">Wash up</button></div>`;
  return `<p>${S.meal ? `You are full of ${MEALS[S.meal.id].name.toLowerCase()}. A new meal replaces it.` : 'A good meal helps until your next arrival.'}</p>${Object.entries(MEALS).sort((a, b) => canCook(b[1]) - canCook(a[1])).map(([k, m]) => `<div class="card flex">${plate(k)}<div><b>${m.name}</b><p>${m.does}</p><p class="where">${Object.entries(m.need).map(([g, n]) => `${Math.min(n, haveOf(g))} of ${n} ${nameOf(g).toLowerCase()}`).join(', ')}</p></div><button data-do="cookStart" data-v="${k}" ${canCook(m) ? '' : 'disabled'}>Cook</button></div>`).join('')}`;
}

/* ---------- television ---------- */
const SHOWS = [
  { name: 'Market Hour', text: () => { const b = Object.keys(GOODS).filter(g => GOODS[g].buy).flatMap(g => S.open.filter(sameLand).map(t => [GOODS[g].at[t] - GOODS[g].buy, g, t])).filter(q => S.seen.some(t => TOWNS[t].goods.includes(q[1]))).sort((a, b) => b[0] - a[0]), q = b[Math.floor(T / 400) % 3] || b[0]; return `Tonight's tip: ${GOODS[q[1]].name.toLowerCase()} from ${TOWNS[Object.keys(TOWNS).find(t => TOWNS[t].goods.includes(q[1]))].name} fetches ${GOODS[q[1]].at[q[2]]} coins in ${TOWNS[q[2]].name}.`; }, draw(t) { R('#24485a', 0, 0, 96, 60); for (let i = 0; i < 8; i++) R('#2f5a6e', i * 13, 0, 1, 60); for (let i = 0; i < 9; i++) { const h = 8 + Math.sin(i * 1.4 + t / 25) * 6 + i * 2.4; R(i % 2 ? '#f2b632' : '#7fc08a', 40 + i * 6, 44 - h, 4, h); } R('#e9f0e4', 38, 44, 56, 1); blit(personSprite({ hair: '#d9b05a', shirt: '#8a3f58', hat: null, long: 1 }, 0, t % 90 < 5), 12, 22); R('#cf5743', 0, 50, 96, 10); for (let i = 0; i < 12; i++) R('#ffe9a8', ((i * 13 - t * .8) % 156 + 156) % 156 - 20, 54, 8, 2); } },
  { name: 'The Duck Report', text: () => 'Still a pond. Still ducks. We go live to the pond.', draw(t) { ctx.drawImage(gradient('duck', ['#8fd0e8', '#d9f0e4'], 96, 30), 0, 0); R('#5f9a5a', 0, 26, 96, 8); R('#4c93b0', 0, 34, 96, 26); for (let i = 0; i < 12; i++) R('#86bfd2', (hash(i) * 96 + t * .1) % 96, 36 + hash(i + 3) * 22, 6, 1); for (let i = 0; i < 4; i++) { const x = (i * 28 + t * .25) % 120 - 14, y = 40 + (i % 2) * 9 + Math.sin(t / 12 + i) * 1; blit(sprite('duck', 15, 11, () => { rbox('#f6d770', 0, 4, 11, 7, 2); rbox('#f6d770', 7, 0, 6, 6, 1); R('#e8873a', 12, 3, 3, 2); R(INK, 10, 2); }), x, y); } } },
  { name: 'Very Slow Cooking', text: () => 'Hour nine. The onion has begun to consider it.', draw(t) { R('#e6c79a', 0, 0, 96, 60); for (let x = 0; x < 96; x += 8) R('#dbb988', x, 0, 4, 40); R('#8a5a36', 0, 42, 96, 18); rbox('#5b6078', 30, 26, 36, 17, 3); R('#8d95a8', 32, 28, 32, 2); R('#e5622d', 36, 44, 24, 2); for (let i = 0; i < 4; i++) { const q = (t * .2 + i * 7) % 26; ctx.globalAlpha = 1 - q / 26; disc('#fff', 40 + i * 6 + Math.sin(q / 4) * 2, 24 - q, 2); ctx.globalAlpha = 1; } blit(personSprite({ hair: '#f1ede4', shirt: '#ffffff', hat: '#ffffff' }, 0, t % 140 < 40), 74, 18); } },
  { name: 'Mayor of Nowhere', text: () => 'Episode 212. The mayor discovers the town is a hat.', draw(t) { ctx.drawImage(gradient('mayor', ['#46407f', '#d6697f', '#fbbd6b'], 96, 60), 0, 0); for (let j = 0; j < 14; j++) R('#3a2a48', 48 - 10 - j * .4, 28 + j, 20 + j * .8, 1); R('#3a2a48', 18, 42, 60, 4); [0, 1, 2].forEach(i => { R('#ffe08a', 42 + i * 6, 33, 2, 3); }); R('#2b2038', 0, 50, 96, 10); blit(personSprite({ hair: '#6a6478', shirt: '#33264f', hat: '#33264f', beard: '#b9b4c8' }, Math.floor(t / 8) % 4, false), (t * .3) % 110 - 14, 26); } },
  { name: 'Weather, Elsewhere', text: () => 'Sunny in a place you are not. Rain where you were. Mind the frogs.', draw(t) { R('#5f9ec4', 0, 0, 96, 60); foliage(48, 34, 26, 12, 'green', 6); disc('#ffe08a', 24, 18, 6); blit(cloud(1, 'day'), 48, 4); for (let i = 0; i < 9; i++) R('#e6f4ff', 58 + hash(i) * 26, 24 + (hash(i + 3) * 20 + t * .8) % 20, 1, 3); const y = Math.abs(Math.sin(t / 14)) * 8; rbox('#7fc08a', 30, 44 - y, 10, 7, 2); R(INK, 32, 43 - y); R(INK, 37, 43 - y); } },
];
function tvScene() {
  R('#3a2a3c', 0, 0, W, H); for (let x = 0; x < W; x += 12) R('#443147', x, 0, 6, H); R('#5a3c30', 0, H - 26, W, 26); R('#8a5f45', 0, H - 26, W, 2); const x = Math.floor(W / 2 - 62), y = 12;
  blit(sprite('tvset', 126, 104, () => { rbox('#8a4f38', 0, 8, 124, 84, 5); rbox('#2b2438', 7, 14, 102, 68, 4); R('#f2b632', 113, 24, 6, 6); R('#f0dcb0', 113, 36, 6, 6); for (let i = 0; i < 5; i++) R('#5a3024', 112, 52 + i * 4, 8, 1); R(INK, 20, 92, 6, 10); R(INK, 98, 92, 6, 10); for (let i = 0; i < 9; i++) { R('#8d95a8', 60 - i, 8 - i, 1, 1); R('#8d95a8', 64 + i, 8 - i, 1, 1); } }), x, y);
  const big = cached('tvscreen', 96, 60, () => {}); paintOn(big, () => { ctx.globalCompositeOperation = 'source-over'; ctx.globalAlpha = 1; SHOWS[tv.ch].draw(T); if (T < (tv.fuzz || 0)) for (let i = 0; i < 500; i++) R(Math.random() < .5 ? '#e9e6ee' : '#4d4a5c', Math.random() * 96, Math.random() * 60, 2, 1); for (let j = 0; j < 60; j += 2) R('rgba(20,10,40,.1)', 0, j, 96, 1); }); ctx.drawImage(big, x + 10, y + 18); glow(x + 58, y + 48, 80, '#8fb0ff', .05);
  person(x + 48, H + 4, { ...YOU }, T, false); S.pets.slice(0, 2).forEach((k, i) => pet(k, i ? x + 14 : x + 74, H - 2, T, 'sit', !i));
}
const tvPanel = () => `<h2>${SHOWS[tv.ch].name}</h2><div class="speech">${SHOWS[tv.ch].text()}</div><div class="pair"><button data-do="channel">Change channel</button><button class="plain" data-do="tvOff">Turn it off</button></div>`;
const vanStatus = () => (S.meal ? `<div class="card flex">${plate(S.meal.id, 40)}<div><b>${MEALS[S.meal.id].name}</b><p>${MEALS[S.meal.id].does}, ${S.meal.left > 1 ? 'for 2 trips' : 'until you next arrive'}</p></div></div>` : '') + (rested() ? `<div class="card flex">${ico('long', 40)}<div><b>Rested</b><p>Talking and cooking are easier today</p></div></div>` : '');
