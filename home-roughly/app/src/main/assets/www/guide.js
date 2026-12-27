// The tutorial, one-time tips, and "Show me" for story goals. All three point at the next thing to tap.
const btn = (d, v) => `#panel [data-do="${d}"]${v ? `[data-v="${v}"]` : ''}`, hub = () => tab == 'town' && !place;
const toVan = () => hub() ? '#spots .van' : '#back', onHub = target => hub() ? target : '#back';
const inTown = (p, target) => S.trip ? null : place == p ? target : onHub(`#spots [data-do="enter"][data-v="${p}"]`), driveTo = t => tab == 'drive' ? dest == t ? btn('go', t + ':scenic') : `#spots [data-v="${t}"]` : onHub('#spots [data-do="travel"]');
const armchairIn = () => S.placed.some(p => p.id == 'armchair');
const LESSONS = [
  { say: () => 'This van is your home. Tap it to go inside.', at: toVan, done: () => tab == 'home' || armchairIn() },
  { say: () => tab == 'home' ? edit ? 'Your spare things wait in the decor box. Tap the armchair to place it.' : 'You can walk around in here. For now, tap Decorate.' : 'Go back into the van to place the armchair.', at: () => tab == 'home' ? edit ? btn('place') : btn('decorate') : toVan(), done: armchairIn },
  { say: () => 'Drag the armchair wherever you like. Tap Done when you are happy.', at: () => btn('unsel'), done: () => sel < 0 && !drag },
  { say: () => hub() ? 'The mailbox keeps your story. Something has arrived, so take a look.' : 'That finished your first goal. Tap Back to step outside.', at: () => onHub('#spots [data-do="story"]'), done: () => S.quest > 0 },
  { say: () => !talk ? 'Time to meet someone. Tap Marn and you will walk over.' : talk.phase == 'pick' ? 'Read what Marn says, then pick the reply that fits the mood.' : talk.phase == 'time' ? 'Tap when the marker is in the green. The dark middle is best.' : talk.phase == 'said' ? 'Good timing earns more friendship. Carry on.' : 'Friendship fills hearts. You can talk to someone once a day.',
    at: () => talk ? talk.phase == 'pick' ? '.replies' : btn({ time: 'say', said: 'next', done: 'leave' }[talk.phase]) : S.trip ? null : onHub('#spots [data-v="marn"]'), done: () => S.talked.marn !== undefined && !talk },
  { say: () => `Goods sell for more in other towns. Buy 3 pickles at the Market, down the street. Tap the arrow to walk there. You have ${S.goods.pickles || 0}.`, at: () => inTown('market', btn('buy', 'pickles')), done: () => (S.goods.pickles || 0) >= 3 },
  { say: () => tab != 'drive' ? 'Someone in Dustwell wants those pickles. Tap the Drive sign next to your van.' : dest ? 'Now pick a road. Longer ones find more things on the way.' : 'This is your map. Tap Dustwell.', at: () => driveTo('dust'), done: () => S.trip || S.trips > 0 },
  { say: () => 'You are on your way. Watch the road, or tap the van to go inside. Each drive uses up part of the day.', at: () => null, done: () => S.trips > 0 && !S.trip },
  { say: () => 'You made it. Odell wants those pickles. Tap Odell to hand them over. Favors pay well and bring new things to the shops.', at: () => S.trip ? null : onHub('#spots [data-v="odell"]'), done: () => S.hearts.dust > 0 || S.at != 'dust' || (S.goods.pickles || 0) < 3 },
];
const TIPS = {
  board: ['Parcels wait at the noticeboard in the street. If somebody wants a favor, it shows next to their name.', () => hub() && !S.trip && S.trips > 0],
  ep: ['Somebody has a red mark over their head. Strange stories happen once, and what you choose changes the town.', () => hub() && !S.trip && epHere()],
  needs: ['Your five needs are in the van. Cook, sleep, shower, relax and talk to people to feel great. Nothing bad happens if they run low.', () => tab == 'home' && !edit && !cook && !tv && S.trips > 0],
  work: ['Tap the shopkeeper to work a part-time shift. A shift takes part of the day, and regulars earn more.', () => SHOPS[place] && S.trips > 1],
  sur: ['Something odd is in the street today. Look for a pink tag. There is a new one every day.', () => hub() && !S.trip && S.sur],
  day: ['Driving, working and sitting by the fire use up the day. Sleep in the van to start a new one. Every morning costs some coins.', () => hub() && !S.trip],
  eve: ['Evening. If someone here has grown fond of you, this is when they might come and find you. Sit by the fire until night to see what else comes out.', () => hub() && !S.trip && part() == 2],
  walk: ['Tap the road to walk along the street. Tap shop doors to go in, and say hello to people passing by.', () => hub() && !S.trip],
  van: ['Tap the floor to walk. Cook for a boost, sleep to feel rested, or see what is on TV.', () => tab == 'home' && !edit && !cook && !tv],
  decor: ['Icons show what each item does for your home. Greyed items unlock when you do favors in this town.', () => place == 'decor'],
  garage: ['Upgrades need coins and a road level. You level up by driving, talking, delivering parcels and doing favors.', () => place == 'garage'],
  shelter: ['Raise your Cozy score with beds, rugs and chairs until a pet wants to move in.', () => place == 'shelter'],
  ride: ['Someone wants a ride. Tap them to hear more. Passengers help on each trip and leave a gift when they get off.', () => tab == 'town' && !place && S.offer && !S.trip],
  journal: ['Your Journal keeps the letters, friends and postcards. How to play is under Settings.', () => tab == 'journal'],
};
let tip = null, aimed = '';
function goalTarget() { // the next tap towards the current story goal
  if (S.quest >= QUESTS.length || S.trip) return null; if (questReady()) return onHub('#spots [data-do="story"]');
  const [k, a] = QUESTS[S.quest].goal, go = t => S.at == t ? null : driveTo(t), away = () => driveTo(dest || S.open.find(t => t != S.at));
  const meet = p => { const t = PEOPLE[p].town; if (S.at != t) return go(t); if (S.talked[p] === VT()) return away(); return place == 'talk' ? null : onHub(`#spots [data-v="${p}"]`); };
  if (k == 'placed') return tab != 'home' ? toVan() : edit ? btn('place') : btn('decorate'); if (k == 'visit') return go(a); if (k == 'friend') return meet(a);
  if (k == 'favors' || k == 'allfavors') { const t = k == 'favors' ? a : S.at, f = FAVORS[t][S.hearts[t]]; if (!f) return away(); if ((S.goods[f.good] || 0) >= f.n) return S.at != t ? go(t) : onHub(`#spots [data-v="${localOf(t)}"]`); const src = Object.keys(TOWNS).find(q => TOWNS[q].goods.includes(f.good)); return S.at == src ? inTown('market', btn('buy', f.good)) : S.open.includes(src) ? go(src) : away(); }
  if (k == 'cozy') return S.bag.some(i => DECOR[i].cozy) ? tab != 'home' ? toVan() : !edit ? btn('decorate') : btn('place', S.bag.findIndex(i => DECOR[i].cozy)) : inTown('decor', null);
  if (k == 'pet') return inTown('shelter', '#panel [data-do="adopt"]:not(:disabled)'); if (k == 'up') return ['dust', 'fizz'].includes(S.at) ? inTown('garage', btn('upgrade', a)) : go('dust');
  if (k == 'rides') return S.offer ? onHub('#spots .high') : S.rider ? away() : tab != 'home' ? toVan() : null;
  const p = townsfolk().find(q => S.talked[q] !== VT() && hearts(q) < 3); return p ? meet(p) : away();
}
function coach() { // runs after every redraw and a few times a second
  if (S.office != null) { $('#coach').hidden = true; document.querySelectorAll('#panel .hint').forEach(e => e.classList.remove('hint')); return; } const box = $('#coach'), open = !$('#sheet').hidden; let say = '', at = null, kind = '';
  if (!open) while (S.tut < LESSONS.length && LESSONS[S.tut].done()) { S.tut++; save(); if (S.tut == LESSONS.length) return finishTutorial(); }
  if (S.tut < LESSONS.length) { const l = LESSONS[S.tut]; say = l.say(); at = l.at(); kind = 'skipTut'; }
  else { if (tip && !TIPS[tip][1]()) tip = null; if (!tip && S.tut < 99) tip = Object.keys(TIPS).find(k => !S.tips.includes(k) && TIPS[k][1]()) || null; if (tip) { say = TIPS[tip][0]; kind = 'gotTip'; } if (showMe) at = goalTarget(); }
  document.querySelectorAll('.hint').forEach(e => e.classList.remove('hint')); box.hidden = open || !say;
  if (!box.hidden) { const h = `<span>${say}</span><button class="plain sm" data-do="${kind}">${kind == 'gotTip' ? 'Got it' : 'Skip'}</button>`; if (box.dataset.h != h) { box.dataset.h = h; box.innerHTML = h; } const st = $('#stage'); box.style.top = st.offsetTop + (hub() && !(at || '').startsWith('#panel') ? st.offsetHeight : 0) + 'px'; }
  const el = !open && at && $(at); if (el) { el.classList.add('hint'); if (aimed != S.tut + at) { aimed = S.tut + at; if (at.startsWith('#panel') || at[0] == '.') el.scrollIntoView({ block: 'center' }); } } else aimed = '';
}
function finishTutorial() { S.coins += 30; gain(10); save(); Sound.fx('happy'); draw(); sheet(`<h2>You know the ropes</h2><p>Here are 30 coins for the road.</p><ul class="list"><li>The <b>mailbox</b> by your van holds your next story goal. Tap <b>Show me</b> there if you are not sure how.</li><li>Before each drive, buy local goods and take a parcel from the noticeboard. Both pay when you arrive.</li><li><b>Sit by the fire</b> to let the day pass. Some things only come out at night.</li></ul><button data-do="close">Hit the road</button>`); }
const welcome = () => sheet(`<div class="center"><img class="px" alt="" width="216" height="160" src="${url('welcome', () => paintOn(canvas(108, 80), () => { ctx.drawImage(rvSprite(PAINTS[0], stats(), null, false, S.up), 0, 0); [21, 85].forEach(a => wheel(a, 73, 0, 6)); }))}"></div><h2>It is yours</h2><p>It is older than the advert said. It smells of stamps. The key sticks, and then it turns, and nobody in the whole world knows where you are.</p><p>A two minute tour will show you how. Just tap whatever is glowing.</p><button data-do="startTut">Show me around</button><button class="plain" data-do="skipTut">I will work it out</button>`);
const helpSheet = () => sheet(`<h2>How to play</h2>${[['drive', 'Drive', 'Tap the Drive sign by your van, pick a town on the map, then a road. Drives cost fuel and use up part of the day.'], ['long', 'Days', 'Driving, shifts and the campfire move the day along. Sleep to start a new one. Living costs a few coins each morning, more with a family.'], ['heart', 'Love and family', 'Become close to Juno, Ines or Mateo, then look for them in the evening. A shared van can lead to a wedding, and to children who grow up on the road.'], ['odd', 'Night creatures', 'Each town has one. They only come out at night, and their story continues each time you meet.'], ['home', 'Decorate', 'Tap your van to go inside, then Decorate. Each one adds to a score that helps you on the road.'], ['drive', 'Walk', 'Tap the road to walk. Tap people, doors and your van to go to them.'], ['cozy', 'Live in the van', 'Cook for a boost, sleep to feel rested, watch TV or play music.'], ['want', 'Strange stories', 'Look for the red mark. Your choices end up in the paper, on TV and in the street.'], ['fork', 'Feeling great', 'Look after your five needs in the van for easier games and better pay.'], ['job', 'Work part time', 'Tap a shopkeeper for a shift. Every shop has its own game, and raises come with practice.'], ['odd', 'Surprises', 'Pink tags in the street or in shops mean something unusual.'], ['market', 'Trade', 'Buy goods where they are made and sell them in another town.'], ['parcel', 'Parcels and favors', 'Parcels wait at the noticeboard in the street. When somebody wants something, it shows next to their name. Favors also unlock new decor.'], ['joke', 'Talk', 'Tap someone in the street. Match the reply to the mood, then stop the marker in the green. Once a day.'], ['shelter', 'Pets', 'They move in when your van is cozy enough. Cats add Cozy, dogs fetch finds.'], ['garage', 'Upgrades', 'Garages are in Dustwell and Upper Fizz. You need coins and road levels.'], ['letter', 'Story', 'The mailbox by your van has your next goal. Show me points the way.']].map(([i, t, p]) => `<div class="card flex">${ico(i, 40)}<div><b>${t}</b><p>${p}</p></div></div>`).join('')}<button data-do="close">Got it</button>`);
Object.assign(DO, {
  startTut: () => { S.tutSeen = true; closeSheet(); }, skipTut: () => { S.tutSeen = true; S.tut = LESSONS.length; closeSheet(); toast('How to play is in Journal, under Settings.'); },
  gotTip: () => { S.tips.push(tip); tip = null; }, help: helpSheet, showMe: () => { showMe = !showMe; if (!$('#sheet').hidden) closeSheet(); if (showMe && tab == 'journal') { tab = 'town'; top0(); } if (showMe && !goalTarget()) toast(QUESTS[S.quest].goal[0] == 'rides' ? 'Raise a decor score. Journal, People shows who likes what.' : QUESTS[S.quest].at); },
});
window.guideReady = true; draw();
if (S.office != null) { if (!S.name) nameSheet(); } else if (S.tut == 0 && !S.tutSeen) welcome();
coach();
