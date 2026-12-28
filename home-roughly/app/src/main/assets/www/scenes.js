// Conversations, told like a visual novel, and the mysteries of each town.
const MOODS = {
  happy() { R('#f2b632', 3, 6, 3, 1); R('#f2b632', 11, 6, 3, 1); R('#f2b632', 2, 7, 1, 2); R('#f2b632', 6, 7, 1, 2); R('#f2b632', 10, 7, 1, 2); R('#f2b632', 14, 7, 1, 2); R('#cf5743', 6, 11, 5, 1); R('#cf5743', 5, 10, 1, 1); R('#cf5743', 11, 10, 1, 1); },
  sad() { rbox('#5fa8d8', 5, 6, 7, 8, 3); R('#5fa8d8', 7, 3, 3, 4); R(INK, 8, 2, 1, 1); R('#bfe2f6', 6, 9, 2, 2); }, shy() { [[4, 0], [11, 0]].forEach(([x]) => { R('#f58fb0', x - 1, 9, 4, 1); R('#f58fb0', x - 2, 11, 4, 1); R(INK, x, 5, 1, 2); }); },
  surprised() { R('#e8a03a', 7, 2, 3, 8); R('#e8a03a', 7, 12, 3, 3); }, angry() { [[4, 4, 1], [10, 4, -1], [4, 11, -1], [10, 11, 1]].forEach(([x, y, d]) => { R('#cf3f3a', x, y, 3, 1); R('#cf3f3a', d > 0 ? x + 2 : x, y - (y > 8 ? 0 : 2) , 1, 3); }); },
  thinking() { [3, 7, 11].forEach(x => R('#8d8a98', x, 9, 3, 3)); }, love() { ICON.heart(); },
};
const linesOf = n => (Array.isArray(n.say) ? n.say : [n.say]).map(t => { t = t.replace(/\{name\}/g, you1()); return t.startsWith('me: ') ? { by: 'me', t: t.slice(4) } : /^\([^()]*\)$/.test(t) ? { by: '', t: t.slice(1, -1) } : { by: 'them', t }; });
const vn = () => ep || talk, vnNode = () => ep ? EP[ep.id].nodes[ep.node] : talk?.scene?.nodes[talk.node], vnWho = () => ep ? EP[ep.id].who : PEOPLE[talk.id];
const vnLine = () => { const v = vn(), l = linesOf(vnNode()); return l[Math.min(v.line || 0, l.length - 1)]; }, vnLast = () => (vn().line || 0) >= linesOf(vnNode()).length - 1;
const vnTyped = () => window.FAST || vn().full || T - (vn().from || 0) > vnLine().t.length / 1.7;
const vnReady = () => vnLast() && vnTyped();
function vnBox() { // one line of the scene. Tap to finish it, tap again for the next
  const l = vnLine(), n = vnWho().name; return `<button class="vn ${l.by || 'tale'}" data-do="vnNext"><span class="name">${l.by == 'me' ? you1() : l.by ? n : ''}</span><span class="line"><span id="typed">${vnTyped() ? l.t : ''}</span><span id="untyped">${vnTyped() ? '' : l.t}</span></span><i class="${vnReady() ? 'off' : ''}"></i></button>`;
}
function vnStep() { // called every frame: lets the words arrive
  const v = vn(), a = $('#typed'); if (!v || !a || v.phase == 'time' || v.full || !vnNode()) return; if (vnTyped()) { v.full = 1; return draw(); } const t = vnLine().t, n = Math.floor((T - v.from) * 1.7); a.textContent = t.slice(0, n); $('#untyped').textContent = t.slice(n);
}
const vnTo = (v, node) => Object.assign(v, { node, line: 0, from: T, full: 0 });

/* ---------- who has what to say ---------- */
const oldTalk = k => { const [, a, b] = pick(PEOPLE[k].talks || [['ask', '...', '...']]); return { nodes: { start: { say: [a], opts: [{ t: 'Tell me more', to: 'z', pts: 2 }, { t: 'I know the feeling', to: 'z', pts: 2 }] }, z: { say: [b], end: { pts: 3 } } } }; };
function sceneFor(k) { const s = SCENES[k], n = S.story[k] || 0; if (!s) return { scene: oldTalk(k), kind: 'small' }; return n < s.story.length && hearts(k) >= n ? { scene: s.story[n], kind: 'story' } : { scene: s.small[Math.floor(hash(VT() * 3.7 + k.length) * s.small.length)], kind: 'small' }; }
const freshStory = k => S.tut >= 9 && SCENES[k] && S.talked[k] !== VT() && (S.story[k] || 0) < SCENES[k].story.length && hearts(k) >= (S.story[k] || 0);
function startTalk(id) { talk = { id, ...sceneFor(id), pts: 0, phase: 'say' }; vnTo(talk, 'start'); place = 'talk'; }
function endTalk() {
  const k = talk.id, e = vnNode().end, b = hearts(k); talk.phase = 'done'; talk.pts += (e.pts || 0) + (mealFx('friend') ? 2 : 0); talk.got = []; S.friends[k] = (S.friends[k] || 0) + talk.pts; S.talked[k] = VT(); if (talk.kind == 'story') S.story[k] = (S.story[k] || 0) + 1;
  feed('social', 30); did('talk'); reward(e, talk.got, k); const a = hearts(k); talk.tells = PEOPLE[k].tells.slice(b, a); let c = 0; for (let i = b; i < a; i++) c += FRIEND_GIFT[i]; if (c) { S.coins += c; talk.got.push(`${c} coins, for a friend`); } gain(talk.pts + (a - b) * 15); Sound.fx(a > b || talk.got.length ? 'happy' : 'arrive'); save();
}
function reward(e, out, by) { // what a scene can leave you with
  if (e.flag) S.flags[e.flag] = by || 1; if (e.life) remember(e.life); if (e.gift) { S.bag.push(e.gift); out.push(`${DECOR[e.gift].name}, for your van`); } if (e.item) { pocket(e.item); out.push(IT[e.item].n); }
  if (e.song && !S.songs.includes(e.song)) { S.songs.push(e.song); out.push(`The song "${TUNES[e.song]}"`); } if (e.coins && by) { S.coins += e.coins; out.push(`${e.coins} coins`); }
}
function talkPanel() {
  const k = talk.id, p = PEOPLE[k], head = `<div class="head"><span class="fill">${p.job[0].toUpperCase() + p.job.slice(1)}</span>${heartRow(hearts(k))}</div>`;
  if (talk.phase == 'done') return `${head}<h2>${talk.kind == 'story' && talk.scene.title ? talk.scene.title : `A chat with ${p.name}`}</h2><p>${talk.pts} friendship${talk.kind == 'story' && S.story[k] == 4 ? '. That is a story you will keep' : ''}.</p>${hearts(k) < 3 ? meter(S.friends[k], FRIEND_AT[hearts(k)]) : ''}${talk.tells.map(t => `<div class="speech">${t}</div>`).join('')}${talk.got.length ? `<ul class="list">${talk.got.map(g => `<li>${g}</li>`).join('')}</ul>` : ''}${favorAside()}<div class="pair"><button data-do="leave">Say goodbye</button>${askButton(k)}${giftButton(k)}</div>`;
  const n = vnNode(), box = vnBox(); if (!vnReady()) return head + box; if (n.end) return `${head}${box}<button class="wide" data-do="vnEnd">Finish</button>`;
  return `${head}${box}${n.opts.map((o, i) => o.need && !S.flags[o.need] ? '' : `<button class="plain choice" data-do="vnPick" data-v="${i}"><span>${o.t}</span>${o.need ? `<small>${PEOPLE[S.flags[o.need]] ? `because of ${PEOPLE[S.flags[o.need]].name}` : 'because of what you know'}</small>` : ''}</button>`).join('')}`;
}
const SCENE_DO = {
  vnNext: () => { const v = vn(); if (!v || v.phase == 'time' || v.phase == 'done') return; if (!vnTyped()) { v.full = 1; return; } if (!vnLast()) { v.line = (v.line || 0) + 1; v.from = T; v.full = 0; Sound.fx('tap'); } else if (talk && !ep && vnNode().end) endTalk(); },
  vnEnd: () => { if (talk?.phase == 'say' && vnNode().end) { endTalk(); top0(); } },
  vnPick: i => { const o = vnNode()?.opts?.[i]; if (!o || !talk || !vnReady()) return; talk.pts += o.pts || 0; talk.felt = o.pts >= 3 ? 'love' : o.pts === 0 ? 'thinking' : null; if (o.flag) S.flags[o.flag] = talk.id; vnTo(talk, o.to); Sound.fx(o.pts >= 3 ? 'coin' : 'tap'); top0(); },
};

/* ---------- mysteries: three clues each, then something comes to meet you ---------- */
const mystAt = (t = S.at) => S.tut >= 9 && S.trips > 1 ? MYST[t] : null, solved = t => !!S.saga['m_' + t], clues = t => S.myst[t] || [0, 0, 0], clueCount = t => clues(t).filter(Boolean).length;
const clueNow = c => !c.when || (c.when == 'night' ? part() == 3 : c.when == 'dusk' ? part() == 2 : wet());
const cluesHere = how => { const m = mystAt(); return m && !solved(S.at) ? m.clues.map((c, i) => [c, i]).filter(([c, i]) => c.how == how && !clues(S.at)[i] && clueNow(c)) : []; };
const whenWord = w => ({ night: 'at night', dusk: 'in the evening', rain: 'when it rains or snows' }[w] || '');
function foundClue(i, pic) {
  const t = S.at, m = MYST[t]; (S.myst[t] ||= [0, 0, 0])[i] = 1; gain(10); feed('fun', 10); Sound.fx('happy'); save(); const n = clueCount(t);
  sheet(`<div class="center">${pic || ico('clue', 72)}</div><small>${m.title}, ${n} of 3</small><p class="tale">${m.clues[i].say}</p>${pips(n, 3)}<p class="where">${n == 3 ? `That is all three. Be in ${TOWNS[t].name} ${whenWord(m.end.when)}.` : 'It is in your notebook now.'}</p><button data-do="close">${n == 3 ? 'I will be there' : 'Keep looking'}</button>`);
}
const pips = (n, of) => `<span class="pips big">${Array.from({ length: of }, (_, i) => `<i class="${i < n ? 'on' : ''}"></i>`).join('')}</span>`;
const askClue = k => cluesHere('ask').find(([c]) => c.who == k), askButton = k => askClue(k) ? `<button class="plain" data-do="askMyst" data-v="${k}">${ico('clue', 22)}Ask about it</button>` : '';
ICON.clue = () => { disc(INK, 7, 7, 6); disc('#bfe2e6', 7, 7, 5); disc('#eaf7f8', 6, 6, 2); for (let i = 0; i < 5; i++) R('#8a5a36', 11 + i, 11 + i, 3, 2); };
const clueX = c => Math.min(c.x, streetW() - 24);
const clueDraw = (c, gy) => cluesHere('look').map(([q]) => [gy + 15, () => { const x = clueX(q) - c, y = gy + 8; for (let i = 0; i < 4; i++) { const f = (T + i * 13) % 52 / 52, a = i * 1.7 + T / 40; ctx.globalAlpha = Math.sin(f * 3.14); R(i % 2 ? '#fff6c0' : '#c9b8ff', x + 7 + Math.cos(a) * 8, y + 4 - f * 14, 2, 2); R('#ffffff', x + 7 + Math.cos(a) * 8, y + 4 - f * 14); ctx.globalAlpha = 1; } R('rgba(40,26,70,.35)', x + 2, y + 6, 12, 2); R('#ffffff', x + 7, y + 2 + Math.floor(T / 20) % 2, 1, 3); R('#ffffff', x + 6, y + 3 + Math.floor(T / 20) % 2, 3, 1); }]);
const clueSpots = gy => cluesHere('look').map(([q, i]) => spotAt(clueX(q) - 3, gy - 12, 24, 32, 'clue', i, '', '', 'aria-label="Something odd"', 'red')).join('');
Object.assign(SCENE_DO, {
  clue: i => { const q = cluesHere('look').find(c => c[1] == i); if (q) walkTo(clueX(q[0]) - 12, GY() + 18, reach(() => foundClue(+i))); },
  askMyst: k => { const q = askClue(k); if (!q) return; place = talk = null; closeSheet(); foundClue(q[1], face(PEOPLE[k].look, 72)); },
});
function mysteryBook() {
  const l = LANDS[here()].towns.filter(t => MYST[t]), out = l.map(t => { const m = MYST[t], c = clues(t); if (!S.seen.includes(t)) return `<div class="card flex locked">${ico('lock', 34)}<div><b>${S.open.includes(t) ? TOWNS[t].name : 'Somewhere else'}</b><p>You have not been there yet.</p></div></div>`;
    if (solved(t)) return `<div class="card"><div class="flex">${decorIcon(m.gift, 48)}<div><small>${TOWNS[t].name}, solved</small><h3>${m.title}</h3></div></div><p>${EP['m_' + t].nodes[S.saga['m_' + t]].end.life}</p></div>`;
    return `<div class="card"><small>${TOWNS[t].name}</small><h3>${m.title}</h3><p>${m.hook}</p>${pips(clueCount(t), 3)}${m.clues.map((q, i) => `<div class="clue ${c[i] ? 'got' : ''}">${ico({ look: 'clue', ask: 'chat', photo: 'camera' }[q.how], 26)}<span>${c[i] ? q.say : q.hint}${!c[i] && q.when ? ` <em>Only ${whenWord(q.when)}.</em>` : ''}</span></div>`).join('')}<p class="where">${clueCount(t) == 3 ? `Be there ${whenWord(m.end.when)}.` : `Solve it for ${DECOR[m.gift].name.toLowerCase()}`}</p></div>`; });
  return `<p>Every town has something it cannot explain. Three clues, and it will come and find you.</p>${out.join('')}`;
}
