// Things that used to be buttons and now stand in the street: the road sign, the noticeboard, and favors people ask for in person.
const SIGNX = 122, BOARDX = 250;
const roadSign = () => sprite('roadsign', 24, 34, () => { R('#7a4f38', 10, 4, 3, 29); R('#a8743f', 10, 4, 1, 29); [[2, 2, '#4f9a78'], [11, 0, '#d9843a']].forEach(([y, x, c]) => { rbox(c, x, y, 19, 8, 1); R(mix(c, '#ffffff', .35), x + 1, y + 1, 17, 1); R('#fff6e0', x + 4, y + 3, 10, 1); R('#fff6e0', x + 4, y + 5, 6, 1); }); R('#4f9a78', 21, 4, 2, 4); R('#d9843a', 0, 13, 1, 4); });
const noticeBoard = full => sprite('board' + full, 32, 36, () => { R('#5a3c30', 3, 8, 3, 27); R('#5a3c30', 25, 8, 3, 27); for (let j = 0; j < 5; j++) R(j ? '#a8482a' : INK, 5 - j, 1 + j, 21 + j * 2, 1); rbox('#8a5f45', 1, 6, 29, 20, 1); R('#c99b6a', 3, 8, 25, 16); [[5, 9, '#fff6e0'], [14, 10, '#f6e0a0'], [21, 9, '#d9ecec'], [6, 17, '#f6cfcf'], [19, 17, '#fff6e0']].forEach(([x, y, c], i) => { R(c, x, y, 6, 6); R('#8a6a58', x + 1, y + 2, 4, 1); R('#8a6a58', x + 1, y + 4, 3, 1); R('#cf5743', x + 2, y, 2, 1); }); if (full) { rbox('#b98a59', 11, 27, 11, 8, 1); R('#cf5743', 16, 27, 2, 8); R('#cf5743', 11, 30, 11, 1); } });
const parcelWaiting = () => !S.job && S.jobAt !== VT();
const favorHere = () => FAVORS[S.at][S.hearts[S.at]], favorReady = () => { const f = favorHere(); return !!f && (S.goods[f.good] || 0) >= f.n; };
const madeIn = g => Object.keys(TOWNS).find(t => TOWNS[t].goods.includes(g));
const favorTag = k => k == localOf(S.at) && favorHere() && (S.tut >= 9 || favorReady()) ? ' ' + ico(favorHere().good, 17) + (favorReady() ? '!' : '') : '';
const favorLine = () => { const f = favorHere(); return `${Math.min(f.n, S.goods[f.good] || 0)} of ${f.n} ${GOODS[f.good].name.toLowerCase()}, sold in ${TOWNS[madeIn(f.good)].name}. Pays ${f.pay} coins.`; };
function askFavor(k) { const f = favorHere(), p = PEOPLE[k], ready = favorReady(), chat = S.talked[k] !== VT(); sheet(`<div class="flex">${face(p.look, 72)}<div class="speech">${f.ask}</div></div><p>${favorLine()}</p>${ready ? '<button data-do="favor">Hand them over</button>' : ''}${chat ? `<button class="plain" data-do="chatNow" data-v="${k}">Just talk</button>` : ''}${giftButton(k)}<button class="plain" data-do="close">${ready ? 'Not yet' : 'I will bring some'}</button>`); }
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
  if (busy && !l && !give && !canGift(k)) return toast(`${PEOPLE[k].name} has things to do. Try again tomorrow.`);
  const n = locals()[townsfolk().indexOf(k)]; n.wait = 500; n.go = false; n.to = n.x; n.flip = you.x < n.x; walkTo(n.x + (you.x < n.x ? -17 : 17), GY() + 19, reach(() => give || busy && l ? askFavor(k) : busy ? giftSheet(k) : startTalk(k)));
}
const STREET_DO = {
  story: () => walkTo(MAILX + 24, Math.min(mailY(GY()) + 1, H - 5), reach(() => { you.flip = true; questReady() ? DO.quest() : storySheet(); })),
  chat: chatWith, chatNow: k => { closeSheet(); startTalk(k); top0(); },
  travel: () => { const f = () => { tab = 'drive'; dest = null; }; tab == 'home' ? (f(), top0()) : walkTo(SIGNX + 2, GY() + 15, reach(f)); },
  board: () => walkTo(BOARDX + 9, GY() + 14, reach(boardSheet)),
  job: () => { if (!parcelWaiting()) return; S.job = { to: parcelTo(), pay: parcelPay() }; S.jobAt = VT(); Sound.fx('place'); closeSheet(); toast(`Parcel loaded. ${TOWNS[S.job.to].name} is waiting for it.`); },
  toward: () => { const h = $('#spots .hint'); if (h) walkTo((parseFloat(h.style.left) + parseFloat(h.style.width) / 2) / 100 * W - 6, you.y); },
};
const MAILX = 100, mailY = gy => Math.min(gy + 50, H - 3);
const mailbox = full => sprite('mailbox' + full, 22, 28, () => { R('#5a3c30', 9, 14, 4, 13); rbox('#cf5743', 1, 3, 19, 12, 3); R('#e87a5f', 3, 4, 14, 2); rbox('#8a3f38', 2, 6, 7, 8, 2); if (full) { R('#fff6e0', 3, 8, 8, 5); R('#cf5743', 6, 10, 2, 1); R('#f2b632', 16, 0, 2, 6); R('#f2b632', 18, 0, 3, 3); } else R('#8a3f38', 14, 9, 5, 2); });
function storySheet() {
  if (S.quest >= QUESTS.length) return sheet('<h2>The mailbox is empty</h2><p>Every letter has been delivered. The old ones are in your Journal.</p><button data-do="close">Close it gently</button>');
  const q = QUESTS[S.quest], [a, b] = goal(q); sheet(`<h2>${q.t}</h2><p>${q.why}</p>${b > 1 ? meter(a, b) : ''}<p class="where">${q.at}${b > 1 ? `, ${Math.min(a, b)} of ${b}` : ''}</p>${S.tut < 9 ? '' : `<button data-do="showMe">${showMe ? 'Stop showing me' : 'Show me'}</button>`}<button class="plain" data-do="close">Close</button>`);
}
const streetSigns = (c, gy) => [[mailY(gy), () => { const y = mailY(gy), hop = questReady() && T % 50 < 6 ? 1 : 0; R('rgba(28,18,48,.28)', MAILX - c + 5, y - 1, 13, 2); blit(mailbox(questReady()), MAILX - c, y - 27 - hop); }], [gy + 9, () => { R('rgba(28,18,48,.28)', SIGNX - c + 5, gy + 8, 14, 2); blit(roadSign(), SIGNX - c, gy - 25); }], [gy + 7, () => { R('rgba(28,18,48,.28)', BOARDX - c + 1, gy + 6, 29, 2); blit(noticeBoard(parcelWaiting()), BOARDX - c, gy - 28); }]];
const signSpots = gy => spotAt(MAILX - 3, mailY(gy) - 29, 27, 32, 'story', '', questReady() ? 'Letter!' : '', 'high2', 'aria-label="Mailbox, your story"') + spotAt(SIGNX - 2, gy - 27, 27, 38, 'travel', '', 'Drive', 'van drive') + spotAt(BOARDX, gy - 30, 31, 38, 'board', '', S.tut >= 9 && parcelWaiting() ? 'Parcel?' : '', 'high2', 'aria-label="Noticeboard"');

/* ---------- the near side of the road ---------- */
const NEAR = {
  pickle: ['pot', 'buoy', 'bush', 'pot'], dust: ['rock', 'cact', 'rock', 'skull'], maple: ['pump', 'bush', 'logs', 'pump'], fizz: ['mound', 'firlet', 'mound', 'sled'], far: ['lav', 'lav', 'stone', 'lav'],
};
const NEAR_ART = {
  pot() { rbox('#a8743f', 2, 7, 18, 11, 3); for (let i = 0; i < 4; i++) R('#6a4632', 5 + i * 4, 8, 1, 9); R('#6a4632', 3, 12, 16, 1); R('#e2cf9b', 15, 4, 6, 3); }, buoy() { rbox('#cf5743', 6, 5, 10, 12, 4); R('#fff6e0', 6, 9, 10, 3); R(INK, 10, 1, 2, 4); }, bush() { foliage(11, 11, 9, 6, S.at == 'maple' ? 'red' : 'green', 3); },
  rock() { rbox('#c9764f', 2, 8, 18, 10, 4); R('#e79a72', 5, 9, 9, 2); R('#a3553c', 7, 15, 11, 2); }, cact() { rbox('#4c9463', 8, 1, 6, 17, 2); rbox('#4c9463', 2, 6, 4, 7, 1); R('#4c9463', 5, 11, 4, 2); rbox('#4c9463', 16, 4, 4, 7, 1); R('#4c9463', 13, 9, 4, 2); R('#f58fb0', 9, 0, 3, 2); }, skull() { rbox('#fdf3e3', 6, 8, 9, 9, 2); R(INK, 8, 11, 2, 2); R(INK, 12, 11, 2, 2); R('#e6d6b8', 1, 6, 5, 2); R('#e6d6b8', 15, 6, 5, 2); },
  pump() { rbox('#e0813a', 2, 7, 18, 11, 4); R('#b85a28', 7, 8, 1, 9); R('#b85a28', 14, 8, 1, 9); R('#f2b35a', 4, 9, 2, 5); R('#4f7a3a', 10, 3, 2, 5); }, logs() { [[2, 11], [9, 11], [5, 5]].forEach(([x, y]) => { rbox('#8a5a36', x, y, 9, 7, 2); R('#e0b57e', x + 2, y + 2, 5, 3); }); },
  mound() { rbox('#f4f8fb', 1, 9, 20, 9, 5); R('#ffffff', 5, 9, 9, 2); R('#c4d6e6', 4, 16, 15, 1); }, firlet() { pine(11, 18, 17); }, sled() { R('#cf5743', 2, 9, 17, 3); R('#8a3f38', 4, 12, 2, 4); R('#8a3f38', 14, 12, 2, 4); R('#8d95a8', 1, 16, 19, 1); R('#8d95a8', 19, 12, 1, 4); }, lav() { spikes(2, 18, 18, 5); }, stone() { rbox('#b9b4c8', 3, 9, 16, 9, 4); R('#d9d4e4', 6, 10, 7, 2); },
};
const nearSide = (c, gy) => FG ? Array.from({ length: Math.ceil(streetW() / 74) + 1 }, (_, i) => { const x = 20 + i * 74 + hash(i * 3) * 24 - c, y = gy + 47 + Math.floor(hash(i + 5) * (FG - 6)), k = NEAR[S.at][i % 4]; return [y, () => { if (x < -30 || x > W || (x + c > 24 && x + c < 262) || (x + c > 262 && x + c < 348)) return; R('rgba(28,18,48,.2)', x + 1, y - 1, 21, 2); blit(sprite('near' + S.at + k, 23, 20, NEAR_ART[k]), x, y - 18); }]; }) : [];
