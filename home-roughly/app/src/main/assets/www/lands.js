// Countries. Each one is a pack in land_xx.js that calls land('xx', {...}); this file merges it into the game's tables.
const LANDS = { us: { name: 'USA', port: 'pickle', towns: ['pickle', 'dust', 'maple', 'fizz', 'far'], first: ['pickle', 'dust', 'maple'], blurb: 'Where the van came from.', line: QUESTS } };
const MID = { pickle: ['#6fb0c2', '#4c93b0', '#37789c', '#58a3b0'], dust: ['#ecbd86', '#dca468'], maple: ['#c08a45', '#cfa552'], fizz: ['#c9d9ea', '#eef4f9'], far: ['#8f7fc4', '#8a9a72'] };
const SMOKE = { pickle: [78, 42], maple: [69, 42], fizz: [71, 46], far: [61, 52] };
const MYST = {}, FEED = [], CAPS = {}, FANS = {};
Object.entries({ pickle: ['#37789c', -16], dust: ['#5f9a94', -146], maple: ['#4a7a72', -126], fizz: ['#6fb4cc', -140], far: ['#6a62a8', -106] }).forEach(([t, [water, thumb]]) => Object.assign(TOWNS[t], { water, thumb, land: 'us', sea: t == 'pickle', garage: t == 'dust' || t == 'fizz' }));
const landOf = t => TOWNS[t].land, here = () => landOf(S.at), sameLand = t => landOf(t) == here(), hot = () => !!LANDS[here()].warm;
const landGoods = l => LANDS[l].towns.flatMap(t => TOWNS[t].goods), seedOf = t => t[2] == '_' ? [...t].reduce((a, c) => a * 3 + c.charCodeAt(0), 0) % 97 : t.charCodeAt(1);
function land(id, p) {
  LANDS[id] = { name: p.name, blurb: p.blurb, port: p.port, towns: Object.keys(p.towns), first: p.first, warm: p.warm, blobs: p.map.blobs, line: p.line };
  for (const [t, q] of Object.entries(p.towns)) {
    TOWNS[t] = { name: q.name, blurb: q.blurb, goods: q.goods, land: id, sea: q.sea, garage: q.garage, water: q.water, thumb: q.thumb, ground: q.ground, grow: q.grow };
    MAP[t] = q.at; MARK[t] = q.mark; PLACES[t] = { far: q.far, side: q.side, town: q.town }; BANK[t] = q.bank; MID[t] = q.mid; SHOP_LOOK[t] = q.shop; SHOPFRONT[t] = q.fronts; TOWN_LIGHTS[t] = q.lights || []; if (q.smoke) SMOKE[t] = q.smoke;
    NEAR[t] = q.near; CHAT[t] = q.chat; NOTES[t] = q.notes; FAVORS[t] = p.favors[t]; MYST[t] = p.mysteries[t]; CAPS[t] = p.captions[t];
  }
  ROADS.push(...p.map.roads); Object.assign(NEAR_ART, p.near); Object.assign(GOODS, p.goods); Object.assign(ICON, p.icons); Object.assign(DECOR, p.decor); Object.assign(DRAW, p.draw); (p.moves || []).forEach(k => MOVES.add(k));
  Object.assign(PEOPLE, p.people); Object.assign(LOVED, p.loved); Object.assign(PETS, p.pets); Object.assign(IT, p.items); Object.assign(MEALS, p.meals); Object.assign(SONGS, p.songs); Object.assign(TUNES, p.tunes); Object.assign(BEASTS, p.beasts); Object.assign(EP, p.episodes); FEED.push(...p.feed); FANS[id] = p.comments;
  Object.keys(p.items).forEach(k => { const q = IT[k]; ICON[k] = q.k == 'fish' ? () => fishArt(...q.c, q.rare) : () => ITEM_ART[q.a](...q.c); });
  for (const t in p.mysteries) EP['m_' + t] = { ...p.mysteries[t].end, town: t, myst: t };
}
function settleLands() { // after every pack: fill in what each town pays for goods from elsewhere
  const all = Object.keys(TOWNS), home = {}; all.forEach(t => TOWNS[t].goods.forEach(g => { home[g] = t; }));
  Object.keys(GOODS).forEach((g, i) => { const q = GOODS[g]; q.at ||= {}; all.forEach((t, j) => { if (q.at[t]) return; const h = hash(i * 7.3 + j * 3.1), b = q.buy || 5; q.at[t] = Math.round(home[g] == t ? b * .6 : home[g] && landOf(home[g]) == landOf(t) ? b * (1.4 + h * .6) : b * (1.9 + h * .8)); }); });
}

/* ---------- the story you are following belongs to the country you are in ---------- */
const lineAt = () => here() == 'us' ? S.quest : S.lines[here()] || 0, lineHere = () => LANDS[here()].line, questNow = () => lineHere()[lineAt()];
// a quest that wants a photo only counts pictures taken after it was given
const stepLine = () => { LANDS[here()].towns.forEach(t => S.shot0[t] = S.shots[t] || 0); here() == 'us' ? S.quest++ : S.lines[here()] = lineAt() + 1; };
const garageTown = () => LANDS[here()].towns.find(t => TOWNS[t].garage && S.open.includes(t));

/* ---------- conversations: SCENES[person] = { story: [4 scenes, one per heart level], small: [short daily ones] } ---------- */
const SCENES = {};
function homeland(p) { // the extras for the country the game starts in
  Object.assign(MYST, p.mysteries); Object.assign(CAPS, p.captions); FEED.push(...p.feed); FANS.us = p.comments; Object.assign(DECOR, p.decor); Object.assign(DRAW, p.draw); (p.moves || []).forEach(k => MOVES.add(k)); Object.assign(BEASTS, p.beasts);
  for (const t in p.mysteries) EP['m_' + t] = { ...p.mysteries[t].end, town: t, myst: t };
}
