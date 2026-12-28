// The drinks truck, part one: what is in a drink, what it is called, and who likes it. No drawing of the world in here.
// v: sweet, acid, bitter, heat (spicy), rich, green (fresh), odd
const DV = ['s', 'a', 'b', 'h', 'r', 'g', 'o'];
const ING = {
  kopi: { n: 'Coffee', base: 1, noun: 'Kopi', cost: 1, c: '#5a3424', v: { b: 3, r: 1 } }, tea: { n: 'Tea', base: 1, noun: 'Tea', cost: 1, c: '#b8602c', v: { b: 1, g: 2 } }, milk: { n: 'Milk', base: 1, noun: 'Shake', cost: 1, c: '#fff6e6', v: { r: 3, s: 1 } },
  coco: { n: 'Coconut water', base: 1, noun: 'Coconut', cost: 2, c: '#dff0e4', v: { s: 1, g: 2 } }, soda: { n: 'Soda water', base: 1, noun: 'Fizz', cost: 1, c: '#cfeaf2', v: { g: 1, a: 1 } },
  gula: { n: 'Palm sugar', adj: 'Golden', cost: 1, c: '#a8642a', v: { s: 3, r: 1 } }, condensed: { n: 'Condensed milk', adj: 'Creamy', noun: 'Cream', cost: 1, c: '#fff0cc', v: { s: 2, r: 2 } }, lime: { n: 'Lime', adj: 'Bright', cost: 1, c: '#a8d04a', v: { a: 3, g: 1 } }, ginger: { n: 'Ginger', adj: 'Brave', cost: 1, c: '#e0b050', v: { h: 2, g: 1 } },
  pandan: { n: 'Pandan', adj: 'Green', cost: 1, c: '#6fbf5a', v: { g: 3, s: 1 } }, cocomilk: { n: 'Coconut milk', adj: 'Island', noun: 'Coconut', cost: 2, c: '#ffffff', v: { r: 3 } }, peanut: { n: 'Peanut', adj: 'Crunchy', cost: 1, c: '#c98a4a', v: { r: 2, o: 1 } }, jelly: { n: 'Green jelly', adj: 'Wobbly', cost: 1, c: '#5fae4a', v: { s: 1, r: 1, g: 1 } },
  plum: { n: 'Sour plum', adj: 'Puckered', cost: 1, c: '#b8484a', v: { a: 2, s: 1, o: 1 } }, chilli: { n: 'Chilli', adj: 'Angry', cost: 1, c: '#e2382a', v: { h: 3, o: 1 } }, fish: { n: 'Dried fish', adj: 'Regrettable', cost: 1, c: '#a89a8a', v: { b: 1, o: 4 } },
  nutmeg: { n: 'Nutmeg', adj: 'Old-Fashioned', cost: 1, c: '#c9803a', v: { g: 1, h: 1, a: 1 } }, mango: { n: 'Mango', adj: 'Sunny', cost: 2, c: '#f7b02a', v: { s: 2, a: 1, g: 1 } }, durian: { n: 'Durian', adj: 'Forbidden', cost: 3, c: '#f0dc6a', v: { r: 3, s: 2, o: 3 } }, pine: { n: 'Pineapple', adj: 'Spiky', cost: 1, c: '#f6d23a', v: { a: 2, s: 2 } },
  rose: { n: 'Rose syrup', adj: 'Pink', cost: 1, c: '#f0688c', v: { s: 2, g: 1 } }, pea: { n: 'Blue pea flower', adj: 'Blue', cost: 1, c: '#5a5ad0', v: { g: 2, o: 1 } }, egg: { n: 'Egg yolk', adj: 'Rich', cost: 1, c: '#f7a81e', v: { r: 3, o: 1 } },
};
const TKSTART = ['kopi', 'tea', 'milk', 'gula', 'condensed', 'lime', 'ginger'];
const dkey = (b, l) => b + ':' + [...l].sort().join(), dparts = k => { const [b, l] = k.split(':'); return [b, ...l.split(',')]; };
// Drinks with a name of their own. Many of them are real. q moves the quality on top of what the taste rules say.
const FAMOUS = Object.fromEntries([
  ['kopi', 'condensed', 'gula', 'Kopi', 6, 'Coffee, thick and sweet, the way the whole street drinks it. You can stand a spoon in it.'],
  ['tea', 'condensed', 'gula', 'Teh Tarik', 16, 'Pulled tea. You pour it from one cup to another, very high up, until it has a hat of foam.'],
  ['tea', 'condensed', 'ginger', 'Teh Halia', 16, 'Ginger milk tea. For rain, for a cold, and for people who say that they do not have a cold.'],
  ['tea', 'gula', 'lime', 'Lime Tea', 2, 'Cold, sweet and sour. Nobody has ever been angry at this drink.'],
  ['kopi', 'condensed', 'ginger', 'Kopi Halia', 12, 'It wakes you up twice.'],
  ['milk', 'gula', 'ginger', 'Ginger Milk', 14, 'Your grandmother is not here. This is.'],
  ['kopi', 'gula', 'lime', 'Sunrise Kopi', 10, 'Coffee and lime should not talk to each other. They have been talking all night.'],
  ['milk', 'condensed', 'rose', 'Bandung', 20, 'Rose syrup and milk. It is very pink, and it does not care what you think about that.'], ['milk', 'gula', 'rose', 'Rose Garden', 14, 'It tastes like a wedding next door.'],
  ['milk', 'gula', 'jelly', 'Cendol in a Cup', 22, 'Green jelly, palm sugar, milk. It is a dessert that learned to walk.'], ['milk', 'cocomilk', 'jelly', 'Cendol, No Hurry', 18, 'The rich one. You will need to sit down.'],
  ['tea', 'lime', 'pea', 'Mood Ring', 24, 'Blue, until the lime goes in. Then it is purple. That is real, and people clap.'], ['soda', 'lime', 'pea', 'Purple Rain', 24, 'It changes color, and it fizzes. Children lose their minds.'],
  ['soda', 'lime', 'plum', 'Asam Boi Fizz', 24, 'Lime and sour plum. Your whole face closes, and then it opens again.'], ['tea', 'lime', 'plum', 'Asam Boi Tea', 16, 'It sounds wrong. It fixes everything.'],
  ['soda', 'gula', 'nutmeg', 'Nutmeg Juice', 24, 'This is what Penang tastes like to people who moved away.'], ['soda', 'nutmeg', 'plum', 'Nutmeg and Plum', 22, 'Two old friends on one bench.'],
  ['coco', 'gula', 'pandan', 'Palm Tree', 18, 'You are lying down. You do not remember lying down.'], ['coco', 'lime', 'pine', 'Beach Day', 22, 'It comes with sand. It does not, but you will look for it.'],
  ['milk', 'gula', 'mango', 'Mango Shake', 18, 'A mango that got what it wanted.'], ['milk', 'lime', 'mango', 'Mango Cloud', 26, 'Light, sour, gone.'],
  ['milk', 'condensed', 'durian', 'The Forbidden Shake', 24, 'You cannot take it on a bus. You cannot take it into a hotel. You cannot stop.'], ['kopi', 'condensed', 'durian', 'Durian Kopi', 24, 'Real people drink this, on purpose, and they look happy.'],
  ['kopi', 'condensed', 'egg', 'Egg Kopi', 28, 'It is a custard with a coffee under it. Somebody in Hanoi thought of it first.'], ['milk', 'egg', 'gula', 'Midnight Custard', 18, 'Breakfast, at the wrong time.'],
  ['tea', 'chilli', 'lime', 'Angry Tea', 26, 'Two people hate it. One comes back every day.'], ['kopi', 'chilli', 'gula', 'The Alarm Clock', 24, 'You will be awake on Thursday.'], ['coco', 'chilli', 'pine', 'Rojak in a Cup', 26, 'Sweet, sour, hot. All the arguments at once.'],
  ['milk', 'gula', 'peanut', 'Peanut Shake', 18, 'It sticks to the roof of your mouth, and to your heart.'], ['kopi', 'cocomilk', 'gula', 'Island Kopi', 20, 'Coffee on holiday.'], ['tea', 'cocomilk', 'pandan', 'Green Curtain', 18, 'The smell comes first. Then the queue.'],
  ['milk', 'gula', 'pandan', 'Pandan Milk', 16, 'It is the color of a good idea.'], ['tea', 'rose', 'lime', 'Pink Letter', 18, 'Somebody loves you, and has not said so.'],
  ['kopi', 'fish', 'gula', 'A Mistake', 4, 'The cat likes it.'], ['milk', 'durian', 'fish', 'The Evacuation', 0, 'The street is empty. Only an old man is left, and he wants another.'],
].map(([b, x, y, n, q, t]) => [dkey(b, [x, y]), { n, q, t }]));
const dname = k => { if (FAMOUS[k]) return FAMOUS[k].n; const [b, x, y] = dparts(k), w = i => ING[i].v.o || 0, [p, r] = w(y) > w(x) ? [y, x] : [x, y]; return `${ING[p].adj} ${ING[r].noun || ING[r].n.replace('Sour plum', 'Plum').replace('Dried fish', 'Fish').replace('Green jelly', 'Jelly').replace('Blue pea flower', 'Flower').replace('Egg yolk', 'Egg').replace('Condensed milk', 'Cream')} ${ING[b].noun}`.replace(/(\w+) \1\b/, '$1'); };
const dvec = k => { const o = {}; DV.forEach(d => { o[d] = dparts(k).reduce((a, i) => a + (ING[i].v[d] || 0), 0); }); return o; };
function dqual(k) { // 5 to 96. Sweet needs something to push against, milk hates lime, and odd things have to earn it.
  const v = dvec(k), f = FAMOUS[k]; let q = 24 + Math.min(v.s, v.b) * 4 + Math.min(v.s, v.a) * 5 + Math.min(v.r, v.b) * 3 + Math.min(v.s, v.h) * 3 + Math.min(v.g, 3) * 2 - Math.max(0, v.s - 4) * 6 - Math.max(0, v.a - 3) * 5 - Math.max(0, v.r - 5) * 5 - Math.max(0, v.h - 3) * 6 - (v.s ? 0 : 8) - v.o * 4;
  if (dparts(k)[0] == 'milk' || dparts(k).includes('condensed') || dparts(k).includes('cocomilk')) q -= f ? 0 : v.a * 4; return Math.max(5, Math.min(96, q + (f?.q || 0)));
}
const dcost = (k, hot) => dparts(k).reduce((a, i) => a + ING[i].cost, 0) + (hot ? 0 : 1);
const stars = q => Math.max(1, Math.min(5, Math.ceil(q / 20)));

// Who walks past. like: how much one point of each taste is worth to them. pay: what a good drink is worth to them.
const FOLK5 = {
  student: { n: 'Students', one: 'a student', pay: 8, like: { s: 2, g: .5, o: 1, b: -2, a: .5 }, look: { wear: 'bib', cloth: '#5a7ab8', h: 2 }, loves: 'sweet things', hates: 'bitter things' },
  office: { n: 'Office workers', one: 'an office worker', pay: 13, like: { b: 2.5, a: .5, s: -.5, o: -1.5, r: .5 }, look: { wear: 'suit' }, loves: 'bitter things', hates: 'strange things' },
  elder: { n: 'Aunties and uncles', one: 'an auntie', pay: 9, like: { g: 1.5, h: 1.5, b: .5, s: -.8, o: -2, r: .5 }, look: { hair: '#e4e0da' }, loves: 'ginger and green things', hates: 'very sweet things' },
  tourist: { n: 'Travelers', one: 'a traveler', pay: 15, like: { o: 2, g: 1, a: 1, r: -.5, h: -.5 }, look: { head: 'cap', wear: 'stripes' }, loves: 'strange and sour things', hates: 'heavy things' },
  worker: { n: 'Dock workers', one: 'a dock worker', pay: 9, like: { r: 2, h: 1.5, s: .8, g: -.8, a: -.8 }, look: { wear: 'vest' }, loves: 'rich, strong things', hates: 'light, sour things' },
};
const likeOf = (t, v) => Math.max(-34, Math.min(34, DV.reduce((a, d) => a + (FOLK5[t].like[d] || 0) * (v[d] || 0), 0) * 3.2));
const TKSPOTS = {
  street: { n: 'The street', far: 'Outside the coffee shop', walk: 17, mix: { office: 3, elder: 4, student: 3, worker: 1, tourist: 1 }, fee: 0 },
  jetty: { n: 'The jetty', far: 'Wooden houses over the sea', walk: 21, mix: { worker: 5, elder: 2, tourist: 3 }, fee: 8, need: 1, hint: 'Reach level 2 on the street' },
  beach: { n: 'The beach', far: 'Half an hour along the coast', walk: 27, mix: { tourist: 5, student: 4, elder: 1 }, fee: 20, need: 2, hint: 'Reach level 3 at the jetty' },
};
const TKWX = { hot: ['Hot and bright', 'People want something cold.', 1.1, 20, -20], fair: ['Warm, with a breeze', 'Hot or cold, people are easy today.', 1, 6, 0], cool: ['Gray and cool', 'A hot cup sounds good today.', .95, -10, 14], rain: ['Rain', 'Fewer people, and they are cold.', .65, -18, 18] };
// Where new things come from
const TKGO = {
  lane: { n: 'The market lane', far: 'Loud, wet, and full of baskets', has: ['pandan', 'jelly', 'peanut', 'cocomilk'], from: 1 },
  jetty: { n: 'The jetty shops', far: 'Everything here has been dried', has: ['plum', 'chilli', 'fish', 'soda'], from: 1 },
  hill: { n: 'The hill farms', far: 'Up, behind the city, where it is cool', has: ['nutmeg', 'mango', 'pine', 'durian'], from: 5 },
  garden: { n: 'The flower garden', far: 'Behind the temple. Take your shoes off', has: ['rose', 'pea', 'coco'], from: 8 },
};
const TKUP = {
  slots: { n: 'Longer menu', d: l => `Sell ${l + 3} drinks a day, now ${l + 2}`, cost: [120, 380, 950, 2800], i: 'binder' }, ice: { n: 'Bigger ice box', d: l => `Carry ${TKCUPS[l + 1]} cups, now ${TKCUPS[l]}`, cost: [60, 150, 320, 640, 1200, 2200, 3800, 6000], i: 'drop' },
  brew: { n: 'Better machine', d: () => 'Faster cups, and every drink tastes a little better', cost: [90, 260, 620, 1300, 2600, 5000], i: 'kettle' }, sign: { n: 'Bigger sign', d: () => 'More people stop and read the menu', cost: [80, 220, 520, 1100, 2200, 4200], i: 'coin' }, roof: { n: 'Rain roof', d: () => 'People still come when it rains', cost: [160], i: 'rainroof' },
}, TKCUPS = [20, 30, 42, 56, 74, 96, 125, 160, 200];
const TKDECO = {
  plants: { n: 'Two potted palms', d: 'Aunties and uncles stop to water them', who: 'elder', cost: 70 }, stools: { n: 'Three red stools', d: 'Workers sit down, and then stay', who: 'worker', cost: 90 }, cards: { n: 'Postcard rack', d: 'Travelers cannot walk past one', who: 'tourist', cost: 120 }, radio: { n: 'A loud radio', d: 'Students like it. The neighbors do not', who: 'student', cost: 110 },
  paper: { n: 'Free newspapers', d: 'Office workers read, and drink', who: 'office', cost: 100 }, lamps: { n: 'A string of lanterns', d: 'More people in the evening', who: 'eve', cost: 180 }, neon: { n: 'A neon cup', d: 'You can see it from the bridge', who: 'all', cost: 420 },
};
const TKLV = [10, 30, 60, 110, 180, 280, 420, 600, 850], TKFAME = [12, 35, 75, 140, 240, 380, 560, 800], TKFAN = [8, 25, 60, 120, 210, 340, 520], lvOf = (t, n) => t.filter(x => n >= x).length;
const TKFANGIFT = { student: 'pandan', office: 'soda', elder: 'nutmeg', tourist: 'coco', worker: 'chilli' };
// The drink contest, on the seventh day of every season
const TKCUP = [
  { t: 'Something cold and sour', ok: (k, v) => v.a * 7 - v.r * 2, hot: 0 }, { t: 'Something sweet for children', ok: (k, v) => v.s * 5 - v.b * 5 - v.h * 4, hot: 0 }, { t: 'Something strange', ok: (k, v) => v.o * 7 + (FAMOUS[k] ? 6 : 0) }, { t: 'Something to keep you warm', ok: (k, v) => v.h * 7 + v.r * 2, hot: 1 },
  { t: 'Something green and fresh', ok: (k, v) => v.g * 5 - v.r, hot: 0 }, { t: 'A strong one, to stay awake', ok: (k, v) => v.b * 6 + v.h * 3 - v.s, hot: 1 }, { t: 'Something rich and slow', ok: (k, v) => v.r * 5 },
];
