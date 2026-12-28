// Things that used to be buttons and now stand in the street: the road sign, the noticeboard, and favors people ask for in person.
const SIGNX = 122, BOARDX = 250;
const roadSign = () => sprite('roadsign', 24, 34, () => { R('#7a4f38', 10, 4, 3, 29); R('#a8743f', 10, 4, 1, 29); [[2, 2, '#4f9a78'], [11, 0, '#d9843a']].forEach(([y, x, c]) => { rbox(c, x, y, 19, 8, 1); R(mix(c, '#ffffff', .35), x + 1, y + 1, 17, 1); R('#fff6e0', x + 4, y + 3, 10, 1); R('#fff6e0', x + 4, y + 5, 6, 1); }); R('#4f9a78', 21, 4, 2, 4); R('#d9843a', 0, 13, 1, 4); });
const noticeBoard = full => sprite('board' + full, 32, 36, () => { R('#5a3c30', 3, 8, 3, 27); R('#5a3c30', 25, 8, 3, 27); for (let j = 0; j < 5; j++) R(j ? '#a8482a' : INK, 5 - j, 1 + j, 21 + j * 2, 1); rbox('#8a5f45', 1, 6, 29, 20, 1); R('#c99b6a', 3, 8, 25, 16); [[5, 9, '#fff6e0'], [14, 10, '#f6e0a0'], [21, 9, '#d9ecec'], [6, 17, '#f6cfcf'], [19, 17, '#fff6e0']].forEach(([x, y, c], i) => { R(c, x, y, 6, 6); R('#8a6a58', x + 1, y + 2, 4, 1); R('#8a6a58', x + 1, y + 4, 3, 1); R('#cf5743', x + 2, y, 2, 1); }); if (full) { rbox('#b98a59', 11, 27, 11, 8, 1); R('#cf5743', 16, 27, 2, 8); R('#cf5743', 11, 30, 11, 1); } });
const parcelWaiting = () => !S.job && S.jobAt !== VT();
const favorAt = t => { const n = S.hearts[t], f = FAVORS[t][n]; if (f || S.favAt === VT()) return f; const l = landGoods(landOf(t)).filter(g => !TOWNS[t].goods.includes(g) && S.open.includes(madeIn(g))); if (!l.length) return; const h = hash(n * 5.3 + t.length), good = l[Math.floor(h * l.length)], q = 2 + Math.floor(hash(n * 2.1) * 4), g = GOODS[good].name.toLowerCase(); return { good, n: q, pay: Math.round(q * GOODS[good].buy * 2.3) + level().n * 2, ask: [`Me again. We are out of ${g}. How are we always out of ${g}?`, `There is a supper on, and somebody promised ${g}. It was me. I promised it.`, `If your road goes past any ${g}, think of us.`][n % 3], thanks: ['You never forget. I tell people that about you.', 'Right on time. Sit down a minute before you go.', 'That is supper saved. There is a plate for you.'][n % 3] }; };
const favorHere = () => favorAt(S.at), favorReady = () => { const f = favorHere(); return !!f && (S.goods[f.good] || 0) >= f.n; };
const madeIn = g => Object.keys(TOWNS).find(t => TOWNS[t].goods.includes(g));
const favorMark = k => k == localOf(S.at) && favorHere() && (S.tut >= 9 || favorReady()) ? favorReady() ? 'red' : 'gold' : '';
const favorLine = () => { const f = favorHere(); return `${Math.min(f.n, S.goods[f.good] || 0)} of ${f.n} ${GOODS[f.good].name.toLowerCase()}, sold in ${TOWNS[madeIn(f.good)].name}. Pays ${f.pay} coins.`; };
const busySheet = k => sheet(`<div class="flex">${face(PEOPLE[k].look, 72)}<div class="speech">Back again? Go on, then. What is it?</div></div>${askButton(k)}${giftButton(k)}<button class="plain" data-do="close">Just saying hello</button>`);
function askFavor(k) { const f = favorHere(), p = PEOPLE[k], ready = favorReady(), chat = S.talked[k] !== VT(); sheet(`<div class="flex">${face(p.look, 72)}<div class="speech">${f.ask}</div></div><p>${favorLine()}</p>${ready ? '<button data-do="favor">Hand them over</button>' : ''}${chat ? `<button class="plain" data-do="chatNow" data-v="${k}">Just talk</button>` : ''}${askButton(k)}${giftButton(k)}<button class="plain" data-do="close">${ready ? 'Not yet' : 'I will bring some'}</button>`); }
const favorAside = () => S.tut >= 9 && talk.id == localOf(S.at) && favorHere() ? `<div class="card flex">${ico(favorHere().good, 40)}<div><b>One more thing</b><p>${favorHere().ask}</p><p class="where">${favorLine()}</p></div></div>` : '';
const riderCard = () => { const r = S.rider && RIDERS[S.rider.id]; return r ? `<div class="card flex">${r.raccoon ? ico('odd', 40) : face(r.look, 48)}<div><b>Riding with ${r.name}</b><p>${r.perk}. ${S.rider.left} ${S.rider.left == 1 ? 'trip' : 'trips'} left.</p></div></div>` : ''; };
const parcelCard = () => S.job ? `<div class="card flex">${ico('parcel', 40)}<div><b>Parcel for ${TOWNS[S.job.to].name}</b><p>Pays ${S.job.pay} coins on arrival</p></div></div>` : '';
const NOTES = { pickle: ['LOST: one boot, left. FOUND: one boot, left. Not the same boot.', 'Choir practice cancelled. The fog knows why.'], dust: ['For sale: shade. Serious offers only.', 'Whoever returned my ladder: whose ladder is this?'], maple: ['Leaf raking club meets every day, forever.', 'Squirrel seen with a purse. Be alert.'], fizz: ['Please stop warming your socks in bath two.', 'Echo club on Friday. Friday. Friday.'], far: ['Quiet please, the lavender is asleep.', 'Telescope left pointing at my kitchen. Fine. Wave next time.'] };
function boardSheet() {
  const e = epSeen().filter(k => EP[k].town == S.at), n = e.length && VT() % 2 ? epEnd(e[VT() % e.length]).news : NOTES[S.at][VT() % 2];
  sheet(`<h2>Noticeboard</h2><div class="paper"><small>Pinned at the top</small><b>${n}</b></div>${S.job ? parcelCard() : parcelWaiting() ? `<div class="card flex">${ico('parcel', 40)}<div><b>Parcel to ${TOWNS[parcelTo()].name}</b><p>Pays ${parcelPay()} coins on arrival</p></div></div><button data-do="job">Take the parcel</button>` : '<p>No parcels waiting. There will be a new one tomorrow.</p>'}<button class="plain" data-do="close">Step away</button>`);
}
function chatWith(k) {
  const l = k == localOf(S.at) && favorHere() && S.tut >= 9, busy = S.talked[k] === VT(), give = k == localOf(S.at) && favorReady();
  if (busy && !l && !give && !canGift(k) && !askClue(k)) return toast(`${PEOPLE[k].name} has things to do. Try again tomorrow.`);
  const n = locals()[townsfolk().indexOf(k)]; n.wait = 500; n.go = false; n.to = n.x; n.flip = you.x < n.x; walkTo(n.x + (you.x < n.x ? -17 : 17), GY() + 19, reach(() => give || busy && l ? askFavor(k) : busy && askClue(k) ? busySheet(k) : busy ? giftSheet(k) : startTalk(k)));
}
const STREET_DO = {
  story: () => walkTo(MAILX + 24, Math.min(mailY(GY()) + 1, H - 5), reach(() => { you.flip = true; questReady() ? DO.quest() : storySheet(); })),
  chat: chatWith, chatNow: k => { closeSheet(); startTalk(k); top0(); },
  travel: () => { const f = () => { tab = 'drive'; dest = null; abroad = false; }; tab == 'home' ? (f(), top0()) : walkTo(SIGNX + 2, GY() + 15, reach(f)); },
  board: () => walkTo(BOARDX + 9, GY() + 14, reach(boardSheet)),
  job: () => { if (!parcelWaiting()) return; S.job = { to: parcelTo(), pay: parcelPay() }; S.jobAt = VT(); Sound.fx('place'); closeSheet(); toast(`Parcel loaded. ${TOWNS[S.job.to].name} is waiting for it.`); },
  toward: () => { const h = $('#spots .hint'); if (h) walkTo((parseFloat(h.style.left) + parseFloat(h.style.width) / 2) / 100 * W - 6, you.y); },
};
const MAILX = 100, DEEP = () => Math.max(0, FG - 44), mailY = gy => Math.min(gy + 50 + DEEP() * .1, H - 3);
const mailbox = full => sprite('mailbox' + full, 22, 28, () => { R('#5a3c30', 9, 14, 4, 13); rbox('#cf5743', 1, 3, 19, 12, 3); R('#e87a5f', 3, 4, 14, 2); rbox('#8a3f38', 2, 6, 7, 8, 2); if (full) { R('#fff6e0', 3, 8, 8, 5); R('#cf5743', 6, 10, 2, 1); R('#f2b632', 16, 0, 2, 6); R('#f2b632', 18, 0, 3, 3); } else R('#8a3f38', 14, 9, 5, 2); });
function storySheet() {
  const q = questNow(); if (!q) return sheet('<h2>The mailbox is empty</h2><p>Every letter has been delivered. The old ones are on your phone, under Story.</p><button data-do="close">Close it gently</button>');
  const [a, b] = goal(q); sheet(`<h2>${q.t}</h2><p>${q.why}</p>${b > 1 ? meter(a, b) : ''}<p class="where">${q.at}${b > 1 ? `, ${Math.min(a, b)} of ${b}` : ''}</p>${S.tut < 9 ? '' : `<button data-do="showMe">${showMe ? 'Stop showing me' : 'Show me'}</button>`}<button class="plain" data-do="close">Close</button>`);
}
const streetSigns = (c, gy) => [[mailY(gy), () => { const y = mailY(gy), hop = questReady() && T % 50 < 6 ? 1 : 0; R('rgba(28,18,48,.28)', MAILX - c + 5, y - 1, 13, 2); blit(mailbox(questReady()), MAILX - c, y - 27 - hop); }], [gy + 9, () => { R('rgba(28,18,48,.28)', SIGNX - c + 5, gy + 8, 14, 2); blit(roadSign(), SIGNX - c, gy - 25); }], [gy + 7, () => { R('rgba(28,18,48,.28)', BOARDX - c + 1, gy + 6, 29, 2); blit(noticeBoard(parcelWaiting()), BOARDX - c, gy - 28); }]];
const signSpots = gy => spotAt(MAILX - 3, mailY(gy) - 29, 27, 32, 'story', '', '', '', 'aria-label="Mailbox, your story"', questReady() ? 'red' : '') + spotAt(SIGNX - 2, gy - 27, 27, 38, 'travel', '', 'Drive', 'van drive') + spotAt(BOARDX, gy - 30, 31, 38, 'board', '', '', '', 'aria-label="Noticeboard"', S.tut >= 9 && parcelWaiting() ? 'gold' : '');

/* ---------- the near side of the road ---------- */
// On a tall phone the green goes a long way down, so it has a footpath, lamps, benches and a flower bed.
const parky = () => FG > 70, PATHC = { pickle: '#e6d9b4', dust: '#eed0a0', maple: '#d9bd90', fizz: '#dfe6ea', far: '#dccfe0' };
const parkPath = reg => cached('path' + reg, 240, 17, () => { const m = PATHC[reg] || '#e0d2ae', d = mix(m, INK, .28), l = mix(m, '#ffffff', .35); R(mix(m, INK, .45), 0, 0, 240, 1); R(m, 0, 1, 240, 14); R(d, 0, 15, 240, 1); R('rgba(28,18,48,.16)', 0, 16, 240, 1); for (let r = 0; r < 3; r++) for (let i = 0; i < 16; i++) { const x = i * 15 + (r % 2) * 7; R(d, x, 1 + r * 5, 1, 4); R(l, x + 2, 2 + r * 5, 9 + Math.floor(hash(i + r * 20) * 3), 1); if (r) R(d, x, r * 5, 15, 1); } });
const parkLamp = () => sprite('parklamp' + isNight(), 11, 38, () => { R(INK, 4, 9, 3, 28); R('#5f6a7c', 5, 10, 1, 26); rbox('#3f4a5c', 2, 35, 7, 3, 1); rbox(isNight() ? '#ffe6a0' : '#dfeaf0', 1, 2, 9, 8, 2); R(INK, 3, 0, 5, 2); });
const parkBench = () => sprite('parkbench', 30, 16, () => { R(INK, 3, 5, 2, 11); R(INK, 25, 5, 2, 11); rbox('#b98556', 0, 0, 30, 4, 1); R('#dcae78', 1, 1, 28, 1); rbox('#a8743f', 0, 7, 30, 4, 1); R('#cf9d64', 1, 8, 28, 1); });
const flowerBed = reg => sprite('fbed' + reg, 44, 17, () => { const b = BANK[reg] || BANK.pickle; for (let i = 0; i < 6; i++) { const x = 5 + i * 7, y = 9 - (i % 2) * 2; disc(mix(b[2], INK, .3), x, y + 3, 6); disc(b[2], x, y + 2, 5); R(b[0], x - 2, y - 1, 3, 1); } for (let i = 0; i < 9; i++) { const x = 3 + hash(i + 3) * 36, y = 4 + hash(i + 21) * 6; R(['#fff3d0', '#f58fb0', '#ffd45a'][i % 3], x, y, 3, 2); R('#ffffff', x + 1, y, 1, 1); } });
function park(c) {
  if (!parky()) return []; const out = [], y = H - 41, put = (step, off, w, at, f) => { for (let x = off; x < streetW() + W; x += step) if (x - c > -w && x - c < W) out.push([at, () => f(x - c)]); };
  put(124, 134, 12, y - 1, x => { R('rgba(28,18,48,.28)', x + 1, y - 2, 12, 2); blit(parkLamp(), x, y - 38); LIGHTS.push([x + 2, y - 35, 7, 6, '#ffe6a0']); });
  put(248, 196, 30, y - 2, x => { R('rgba(28,18,48,.28)', x + 1, y - 3, 30, 2); blit(parkBench(), x, y - 18); });
  put(47, 6, 44, H + 8, x => blit(flowerBed(S.at), x, H - 12)); return out;
}

const NEAR = {
  pickle: ['pot', 'buoy', 'bush', 'pot'], dust: ['rock', 'cact', 'rock', 'skull'], maple: ['pump', 'bush', 'logs', 'pump'], fizz: ['mound', 'firlet', 'mound', 'sled'], far: ['lav', 'lav', 'stone', 'lav'],
};
const NEAR_ART = {
  pot() { rbox('#a8743f', 2, 7, 18, 11, 3); for (let i = 0; i < 4; i++) R('#6a4632', 5 + i * 4, 8, 1, 9); R('#6a4632', 3, 12, 16, 1); R('#e2cf9b', 15, 4, 6, 3); }, buoy() { rbox('#cf5743', 6, 5, 10, 12, 4); R('#fff6e0', 6, 9, 10, 3); R(INK, 10, 1, 2, 4); }, bush() { foliage(11, 11, 9, 6, S.at == 'maple' ? 'red' : 'green', 3); },
  rock() { rbox('#c9764f', 2, 8, 18, 10, 4); R('#e79a72', 5, 9, 9, 2); R('#a3553c', 7, 15, 11, 2); }, cact() { rbox('#4c9463', 8, 1, 6, 17, 2); rbox('#4c9463', 2, 6, 4, 7, 1); R('#4c9463', 5, 11, 4, 2); rbox('#4c9463', 16, 4, 4, 7, 1); R('#4c9463', 13, 9, 4, 2); R('#f58fb0', 9, 0, 3, 2); }, skull() { rbox('#fdf3e3', 6, 8, 9, 9, 2); R(INK, 8, 11, 2, 2); R(INK, 12, 11, 2, 2); R('#e6d6b8', 1, 6, 5, 2); R('#e6d6b8', 15, 6, 5, 2); },
  pump() { rbox('#e0813a', 2, 7, 18, 11, 4); R('#b85a28', 7, 8, 1, 9); R('#b85a28', 14, 8, 1, 9); R('#f2b35a', 4, 9, 2, 5); R('#4f7a3a', 10, 3, 2, 5); }, logs() { [[2, 11], [9, 11], [5, 5]].forEach(([x, y]) => { rbox('#8a5a36', x, y, 9, 7, 2); R('#e0b57e', x + 2, y + 2, 5, 3); }); },
  mound() { rbox('#f4f8fb', 1, 9, 20, 9, 5); R('#ffffff', 5, 9, 9, 2); R('#c4d6e6', 4, 16, 15, 1); }, firlet() { pine(11, 18, 17); }, sled() { R('#cf5743', 2, 9, 17, 3); R('#8a3f38', 4, 12, 2, 4); R('#8a3f38', 14, 12, 2, 4); R('#8d95a8', 1, 16, 19, 1); R('#8d95a8', 19, 12, 1, 4); }, lav() { spikes(2, 18, 18, 5); }, stone() { rbox('#b9b4c8', 3, 9, 16, 9, 4); R('#d9d4e4', 6, 10, 7, 2); },
};
const nearSide = (c, gy) => FG ? Array.from({ length: Math.ceil(streetW() / 74 * (parky() ? 2 : 1)) + 1 }, (_, i) => { const x = 20 + i * (parky() ? 37 : 74) + hash(i * 3) * 24 - c, y = gy + 47 + Math.floor(hash(i + 5) * (parky() ? FG - 52 : FG - 6)), k = NEAR[S.at][i % 4]; return [y, () => { if (x < -30 || x > W || (parky() ? x + c < 128 || (x + c > 262 && x + c < 350) : x + c > 24 && x + c < 348)) return; R('rgba(28,18,48,.2)', x + 1, y - 1, 21, 2); blit(sprite('near' + S.at + k, 23, 20, NEAR_ART[k]), x, y - 18); }]; }) : [];
