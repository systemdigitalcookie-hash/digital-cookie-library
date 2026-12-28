// The people book, and the money loop: gather, put it on the stall, wake up to the ledger, invest, earn more.
ICON.cake = () => { rbox('#fff0e0', 2, 8, 13, 7, 1); R('#e0567a', 3, 8, 11, 2); R('#e0567a', 5, 10, 1, 2); R('#e0567a', 10, 10, 1, 2); R('#8fc3f0', 8, 4, 1, 4); R('#ffb84a', 8, 2, 1, 2); };
ICON.gift = () => { rbox('#5fa8b0', 2, 6, 13, 10, 1); R('#f2b632', 7, 6, 3, 9); R('#f2b632', 3, 9, 11, 1); R('#f2b632', 5, 3, 2, 3); R('#f2b632', 10, 3, 2, 3); };
ICON.chat = () => { rbox('#ffffff', 1, 2, 15, 10, 3); R('#ffffff', 4, 11, 4, 3); R(INK, 5, 6, 1, 2); R(INK, 8, 6, 1, 2); R(INK, 11, 6, 1, 2); };

/* ---------- people book ---------- */
let who = null;
const folks = () => Object.keys(PEOPLE).filter(k => !small() || PEOPLE[k].town == S.at), knows = k => !!(S.friends[k] || S.talked[k] !== undefined || S.partner == k);
const bday = k => { const i = folks().indexOf(k); return [i % 4, [2, 6, 3, 7, 1, 4][Math.floor(i / 4) % 6]]; }, isBday = k => bday(k)[0] == season() && bday(k)[1] == seasonDay();
const bond = k => S.partner == k ? S.wed ? 'Married to you' : 'Lives with you' : PEOPLE[k].love && !S.partner && hearts(k) ? 'Something in the air' : ['Just met', 'Friend', 'Good friend', 'Like family'][hearts(k)];
const FIND_AT = { market: 'Often at the market', decor: 'Often at the home shop', garage: 'Runs the garage' };
const personRow = k => { const p = PEOPLE[k], m = knows(k); return m ? `<button class="tile who" data-do="who" data-v="${k}">${face(p.look, 54)}<span><b>${p.name}${isBday(k) ? ' ' + ico('cake', 20) : ''}</b>${heartRow(hearts(k))}<small>${bond(k)}</small></span><span class="ticks"><i class="${S.talked[k] === VT() ? '' : 'off'}">${ico('chat', 24)}</i><i class="${S.gifted[k] === VT() ? '' : 'off'}">${ico('gift', 24)}</i></span></button>` : `<div class="tile who unmet">${face(p.look, 54)}<span><b>???</b><small>${S.open.includes(p.town) ? `Somebody in ${TOWNS[p.town].name}` : 'Somebody, somewhere'}</small></span></div>`; };
function peopleBook() {
  if (who) return personPage(who); const l = folks().filter(k => S.landed.includes(landOf(PEOPLE[k].town)));
  return `<h2>People, ${l.filter(knows).length} of ${l.length}</h2><p class="legend">${ico('chat', 20)} talked today ${ico('gift', 20)} gift today</p>${S.kids.map(k => `<div class="card flex">${kidFace(k).replace('width="64" height="96"', 'width="36" height="54"')}<div><b>${k.name}</b><p>${k.grown ? 'On the road, in a van that smells of fish' : stage(k) == 'baby' ? 'New here' : 'Your kid'}</p></div></div>`).join('')}${Object.keys(LANDS).filter(q => q == here() || S.landed.includes(q)).sort((x, y) => (y == here()) - (x == here())).map(q => `<h3>${LANDS[q].name}</h3>${l.filter(k => landOf(PEOPLE[k].town) == q && (knows(k) || S.open.includes(PEOPLE[k].town))).map(personRow).join('')}${(n => n ? `<p>And ${n} more, somewhere further on.</p>` : '')(l.filter(k => landOf(PEOPLE[k].town) == q && !knows(k) && !S.open.includes(PEOPLE[k].town)).length)}`).join('')}<h3>Travelers</h3>${Object.keys(RIDERS).map(k => { const r = RIDERS[k]; return `<div class="card flex">${S.met[k] && !r.raccoon ? face(r.look) : ico(r.stat, 40)}<div><b>${S.met[k] ? `${r.name}, ${r.job}` : 'Someone new'}</b><p>${S.met[k] == 2 ? 'Reached their stop' : S.met[k] ? 'On board now' : `Will ask for a ride when ${STATS[r.stat].name} is ${r.need}`}</p></div></div>`; }).join('')}`;
}
function personPage(k) {
  const p = PEOPLE[k], h = hearts(k), b = bday(k), love = LOVED[k][0], known = S.likes[k] || [];
  return `<button class="plain sm" data-do="who" data-v="">All people</button><div class="flex page">${face(p.look, 108)}<div><h2>${p.name}</h2><p>${p.job[0].toUpperCase() + p.job.slice(1)}, ${TOWNS[p.town].name}</p>${heartRow(h)}<p class="where">${bond(k)}</p></div></div>
  ${h < 3 ? `${meter(S.friends[k] || 0, FRIEND_AT[h])}<p>${Math.max(0, FRIEND_AT[h] - (S.friends[k] || 0))} more friendship to the next heart</p>` : ''}
  <div class="card flex">${ico('cake', 34)}<div><b>Birthday</b><p>${isBday(k) ? 'Today! Gifts count three times.' : `${SEASONS[b[0]]} ${b[1]}`}</p></div></div><h3>Loves</h3><div class="notes two">${love.map(i => `<div class="${known.includes(i) ? '' : 'unknown'}">${ico(i, 40)}<small>${known.includes(i) ? IT[i].n : 'Not found out yet'}</small></div>`).join('')}</div>
  ${SCENES[k] ? `<h3>Their story</h3><p>${S.story[k] ? SCENES[k].story.slice(0, S.story[k]).map(c => c.title).join(', ') : 'Not a word yet.'}${(S.story[k] || 0) < SCENES[k].story.length ? `. ${4 - (S.story[k] || 0)} more to hear` : '. All of it'}.</p>` : ''}${p.runs && FIND_AT[p.runs] ? `<p>${FIND_AT[p.runs]}.</p>` : ''}${h ? `<h3>What they have told you</h3>${p.tells.slice(0, h).map(t => `<div class="speech">${t}</div>`).join('')}` : '<p>You do not know much about them yet.</p>'}`;
}

/* ---------- the money loop ---------- */
const GEAR = {
  stall: { n: 'Bigger stall', i: 'coin', cost: [50, 140, 320], does: l => `Holds ${stallCap(l + 1)} things a night, now ${stallCap(l)}` },
  soil: { n: 'Good compost', i: 'seedbag', cost: [45, 130, 300], does: l => `What you grow sells for ${(l + 1) * 25}% more` },
  rod: { n: 'Better rod', i: 'rod', cost: [55, 150, 340], does: l => `Easier to reel, and fish sell for ${(l + 1) * 20}% more` },
  basket: { n: 'Sharp eyes', i: 'view', cost: [70, 220], does: l => `One more thing to find each day, now ${3 + l}` },
};
const stallCap = (l = S.gear.stall) => 4 + l * 4, stocked = () => Object.values(S.stall).reduce((a, b) => a + b, 0);
const worth = k => Math.round(IT[k].p * (1 + (IT[k].k == 'crop' ? S.gear.soil * .25 : IT[k].k == 'fish' ? S.gear.rod * .2 : 0))), stallPay = k => Math.round(worth(k) * 1.25);
const nextGear = () => Object.keys(GEAR).filter(k => S.gear[k] < GEAR[k].cost.length).sort((a, b) => GEAR[a].cost[S.gear[a]] - GEAR[b].cost[S.gear[b]])[0];
function tally() { const b = S.book, d = S.coins - b.last; if (d > 0) b.in += d; else b.out -= d; b.last = S.coins; } // called on every save
const shut = () => { tally(); const b = S.book, sold = Object.entries(S.stall).map(([k, n]) => [k, n, n * stallPay(k)]), st = sold.reduce((a, q) => a + q[2], 0); S.coins += st; b.last = S.coins; S.stall = {}; S.ledger = { sold, stall: st, work: b.work, market: b.market, other: Math.max(0, b.in - b.work - b.market), spent: b.out }; Object.assign(b, { in: 0, out: 0, work: 0, market: 0 }); };
const openBook = () => { S.book.last = S.coins; S.ledger.living = S.bill.c; S.ledger.partner = S.bill.earn; S.ledger.page = S.bill.page || 0; S.queue = S.queue.filter(q => q != 'ledger'); S.queue.unshift('ledger'); };
function ledgerHtml() {
  const l = S.ledger; if (!l) return ''; const net = l.stall + l.work + l.market + l.other + l.partner + (l.page || 0) - l.spent - l.living, row = (t, n) => n ? `<div class="row"><span>${t}</span><b class="${n < 0 ? 'neg' : ''}">${n > 0 ? '+' : ''}${n}</b></div>` : '', g = nextGear();
  return `<div class="ledger">${l.sold.length ? `<div class="soldrow">${l.sold.map(([k, n]) => `<span>${ico(k, 28)}${n > 1 ? n : ''}</span>`).join('')}</div>` : ''}${row('Stall, overnight', l.stall)}${row('Shifts', l.work)}${row('Sold at the market', l.market)}${row(small() ? 'Tips and thanks' : 'Tips, parcels and favors', l.other)}${l.partner ? row(inLove()?.name || 'Partner', l.partner) : ''}${row('Lookout', l.page)}${row('Shopping and fuel', -l.spent)}${row('Food and upkeep', -l.living)}<div class="row total"><span>Yesterday</span><b class="${net < 0 ? 'neg' : ''}">${net > 0 ? '+' : ''}${net}</b></div></div>${g ? `<p>Next: ${GEAR[g].n.toLowerCase()}, at any market</p>${meter(S.coins, GEAR[g].cost[S.gear[g]])}<p class="where">${Math.min(S.coins, GEAR[g].cost[S.gear[g]])} of ${GEAR[g].cost[S.gear[g]]} coins</p>` : ''}`;
}
const morningSheet = () => sheet(`<h2>${dateName()}</h2><p>${weatherLine()}</p>${houseMorning()}${ledgerHtml()}<button data-do="close">Start the day</button>`);
const gearShop = () => `${pcShop()}<h3>Earn more</h3>${Object.keys(GEAR).map(k => { const g = GEAR[k], l = S.gear[k], c = g.cost[l]; return `<div class="card flex">${ico(g.i, 40)}<div><b>${g.n}</b> <span class="pips">${g.cost.map((_, i) => `<i class="${i < l ? 'on' : ''}"></i>`).join('')}</span><p>${c ? g.does(l) : 'As good as it gets'}</p></div>${c ? `<button data-do="gear" data-v="${k}" ${S.coins < c ? 'disabled' : ''}>${price(c)}</button>` : ''}</div>`; }).join('')}`;
const STALLX = 66, stallY = gy => Math.min(gy + 58 + DEEP() * .3, H - 4);
const stallArt = n => sprite('stall' + n + S.gear.stall, 32, 34, () => { R('#7a4f38', 2, 10, 2, 23); R('#7a4f38', 27, 10, 2, 23); for (let i = 0; i < 6; i++) rbox(i % 2 ? '#fff6e0' : ['#5fa8b0', '#58914e', '#cf5743', '#8a6ac0'][S.gear.stall], 1 + i * 5, 3, 5, 8, 1); rbox('#a8743f', 1, 20, 29, 11, 1); R('#d6a064', 2, 21, 27, 1); R('#fff6e0', 10, 24, 11, 5); R('#6a5a5a', 12, 26, 7, 1); });
const stallDraw = (c, gy) => [stallY(gy), () => { const y = stallY(gy), x = STALLX - c, l = Object.keys(S.stall).flatMap(k => Array(S.stall[k]).fill(k)).slice(0, 4); R('rgba(28,18,48,.24)', x + 1, y - 1, 30, 2); blit(stallArt(l.length ? 1 : 0), x, y - 33); l.forEach((k, i) => { ctx.save(); ctx.translate(Math.round(x + 2 + i * 7), y - 22); ctx.scale(.5, .5); ctx.drawImage(sprite('ico' + k, 17, 17, ICON[k]), 0, 0); ctx.restore(); }); }];
function stallSheet() {
  const own = Object.keys(S.pack), full = stocked() >= stallCap();
  sheet(`${hatchCard()}<h2>Your stall</h2><p>An honesty box and a hand-painted sign. Whatever you leave here sells overnight, for more than the market pays.</p>${meter(stocked(), stallCap())}<p class="where">${stocked()} of ${stallCap()} out${stocked() ? `, worth ${Object.entries(S.stall).reduce((a, [k, n]) => a + n * stallPay(k), 0)} coins by morning` : ''}</p>${Object.keys(S.stall).map(k => `<div class="card flex">${ico(k, 34)}<div><b>${IT[k].n}</b><p>${S.stall[k]} out, ${stallPay(k)} each</p></div><button class="plain" data-do="unstock" data-v="${k}">Take back</button></div>`).join('')}${own.length ? `<h3>In your basket</h3>${own.map(k => `<div class="card flex">${ico(k, 34)}<div><b>${IT[k].n}</b><p>You have ${S.pack[k]}, ${stallPay(k)} each</p></div><button data-do="stock" data-v="${k}" ${full ? 'disabled' : ''}>Put out</button></div>`).join('')}${full ? '' : '<button class="plain" data-do="stockAll">Put out everything that fits</button>'}` : '<p>Your basket is empty. Grow, fish, or look for what sparkles in the grass.</p>'}<button class="plain" data-do="close">Done</button>`);
}
const putOut = k => { if (!(S.pack[k] > 0) || stocked() >= stallCap()) return false; take(k); S.stall[k] = (S.stall[k] || 0) + 1; return true; };
const keepScroll = f => { const y = $('#card').scrollTop; f(); $('#card').scrollTop = y; };
const BOOK_DO = {
  who: k => { who = k || null; top0(); }, stall: () => walkTo(STALLX + 10, Math.min(stallY(GY()) + 3, H - 3), reach(stallSheet)),
  stock: k => { if (putOut(k)) { Sound.fx('place'); keepScroll(stallSheet); } }, stockAll: () => { Object.keys(S.pack).sort((a, b) => worth(b) - worth(a)).forEach(k => { while (putOut(k)); }); Sound.fx('place'); stallSheet(); },
  unstock: k => { if (!(S.stall[k] > 0)) return; if (--S.stall[k] <= 0) delete S.stall[k]; S.pack[k] = (S.pack[k] || 0) + 1; Sound.fx('lift'); keepScroll(stallSheet); },
  gear: k => { const c = GEAR[k].cost[S.gear[k]]; if (!c || S.coins < c) return; S.coins -= c; S.gear[k]++; gain(15); Sound.fx('happy'); toast(`${GEAR[k].n}. That will pay for itself.`); },
};
