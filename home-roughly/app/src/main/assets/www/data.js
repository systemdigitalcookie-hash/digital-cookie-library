// All game content lives here: towns, goods, decor, riders, postcards, stories.
const TOWNS = {
  pickle: { name: 'Pickle Bay', blurb: 'A foggy fishing village that will brine anything once.', goods: ['pickles', 'rope'],
    local: { name: 'Marn', job: 'jar seller', look: { hair: '#d8d3c4', shirt: '#3f7f8c', hat: '#e2b53c' } } },
  dust: { name: 'Dustwell', blurb: 'One gas pump, eleven neon signs, no explanation.', goods: ['salt', 'bulbs'],
    local: { name: 'Odell', job: 'sign fixer', look: { hair: '#3a2620', shirt: '#c9563c', hat: '#a9825a' } } },
  maple: { name: 'Mapleknock', blurb: 'It has been autumn here for about forty years.', goods: ['syrup', 'quilts'],
    local: { name: 'Fenna', job: 'quilter', look: { hair: '#a8482a', shirt: '#58763f', hat: null } } },
};
// `at` = what each town pays. A good is only sold in its home town, at `buy`.
const GOODS = {
  pickles: { name: 'Pickles', color: '#7fa33a', buy: 6, at: { pickle: 4, dust: 11, maple: 9 } },
  rope: { name: 'Rope', color: '#c9a468', buy: 9, at: { pickle: 6, dust: 13, maple: 16 } },
  salt: { name: 'Desert salt', color: '#e8d5cf', buy: 5, at: { pickle: 10, dust: 3, maple: 8 } },
  bulbs: { name: 'Neon bulbs', color: '#ef5f8e', buy: 12, at: { pickle: 18, dust: 8, maple: 21 } },
  syrup: { name: 'Maple syrup', color: '#b5622a', buy: 8, at: { pickle: 12, dust: 15, maple: 5 } },
  quilts: { name: 'Quilts', color: '#6d78b8', buy: 16, at: { pickle: 28, dust: 23, maple: 11 } },
  herbs: { name: 'Road herbs', color: '#4f9a5b', buy: 0, at: { pickle: 5, dust: 7, maple: 4 } },
};
const ROUTES = [
  { id: 'highway', name: 'Highway', min: 5, finds: 1, coins: 6, blurb: 'Fast and dull' },
  { id: 'scenic', name: 'Scenic road', min: 30, finds: 3, coins: 16, blurb: 'More finds, better views' },
  { id: 'long', name: 'The long way', min: 480, finds: 7, coins: 55, blurb: 'Set off tonight, arrive tomorrow' },
];
// layer: floor items stand on the floor, ceil items hang, wall items go anywhere, rugs sit under things.
// need = friendship hearts with that town's local before the shop stocks it.
const DECOR = {
  cot: { name: 'Old camp cot', w: 5, h: 2, layer: 'floor', cozy: 1 },
  lantern: { name: 'Storm lantern', w: 1, h: 2, layer: 'ceil', cozy: 1, town: 'pickle', price: 15, need: 0 },
  crate: { name: 'Fish crate', w: 2, h: 2, layer: 'floor', store: 2, town: 'pickle', price: 20, need: 0 },
  roperug: { name: 'Rope rug', w: 5, h: 1, layer: 'rug', cozy: 1, town: 'pickle', price: 18, need: 0 },
  kelp: { name: 'Potted kelp', w: 1, h: 3, layer: 'floor', plant: 1, odd: 1, town: 'pickle', price: 24, need: 0 },
  bell: { name: "Ship's bell", w: 2, h: 2, layer: 'wall', music: 1, town: 'pickle', price: 26, need: 1 },
  porthole: { name: 'Porthole', w: 3, h: 3, layer: 'wall', view: 2, town: 'pickle', price: 45, need: 1 },
  gull: { name: 'Judgmental gull', w: 2, h: 2, layer: 'floor', odd: 2, town: 'pickle', price: 40, need: 2 },
  hammock: { name: 'Net hammock', w: 5, h: 3, layer: 'floor', cozy: 2, view: 1, town: 'pickle', price: 60, need: 3 },
  cactus: { name: 'Polite cactus', w: 2, h: 3, layer: 'floor', plant: 1, town: 'dust', price: 16, need: 0 },
  radio: { name: 'Dashboard radio', w: 2, h: 2, layer: 'wall', music: 1, town: 'dust', price: 22, need: 0 },
  succulent: { name: 'Hanging succulent', w: 2, h: 2, layer: 'ceil', plant: 1, town: 'dust', price: 20, need: 0 },
  fan: { name: 'Ceiling fan', w: 5, h: 1, layer: 'ceil', cozy: 1, town: 'dust', price: 28, need: 0 },
  neon: { name: 'Neon almost-star', w: 3, h: 2, layer: 'wall', odd: 1, view: 1, town: 'dust', price: 42, need: 1 },
  skylight: { name: 'Skylight', w: 4, h: 1, layer: 'ceil', view: 2, town: 'dust', price: 48, need: 1 },
  pump: { name: 'Retired gas pump', w: 2, h: 4, layer: 'floor', odd: 2, town: 'dust', price: 55, need: 2 },
  jukebox: { name: 'Jukebox', w: 3, h: 4, layer: 'floor', music: 3, town: 'dust', price: 95, need: 3 },
  fern: { name: 'Big soft fern', w: 2, h: 3, layer: 'floor', plant: 1, cozy: 1, town: 'maple', price: 25, need: 0 },
  leafrug: { name: 'Leaf rug', w: 6, h: 1, layer: 'rug', cozy: 1, town: 'maple', price: 20, need: 0 },
  armchair: { name: 'Armchair', w: 3, h: 3, layer: 'floor', cozy: 2, town: 'maple', price: 38, need: 0 },
  clock: { name: 'Wrong clock', w: 2, h: 2, layer: 'wall', odd: 1, town: 'maple', price: 18, need: 0 },
  trunk: { name: 'Travel trunk', w: 3, h: 2, layer: 'floor', store: 4, town: 'maple', price: 45, need: 1 },
  herbshelf: { name: 'Herb shelf', w: 4, h: 2, layer: 'wall', plant: 2, town: 'maple', price: 44, need: 1 },
  bookcase: { name: 'Bookcase', w: 3, h: 4, layer: 'floor', cozy: 1, store: 1, view: 1, town: 'maple', price: 50, need: 2 },
  record: { name: 'Record player', w: 3, h: 3, layer: 'floor', music: 2, town: 'maple', price: 58, need: 2 },
  stove: { name: 'Pot-bellied stove', w: 3, h: 4, layer: 'floor', cozy: 3, town: 'maple', price: 70, need: 3 },
  bunk: { name: 'Quilted bunk', w: 6, h: 3, layer: 'floor', cozy: 4, town: 'maple', price: 90, need: 3 },
  moonflower: { name: 'Moonflower', w: 2, h: 3, layer: 'floor', plant: 2, view: 1, keep: 1 },
  banjo: { name: "Pim's spare banjo", w: 2, h: 3, layer: 'wall', music: 2, keep: 1 },
  telescope: { name: 'Brass telescope', w: 3, h: 3, layer: 'floor', view: 3, keep: 1 },
  binlid: { name: 'Ceremonial bin lid', w: 2, h: 2, layer: 'wall', odd: 2, store: 1, keep: 1 },
};
const STATS = {
  cozy: { name: 'Cozy', color: '#c9563c', does: 'Earns a little more coin each trip' },
  plant: { name: 'Plant', color: '#3f8f4f', does: 'Grows road herbs while you drive' },
  music: { name: 'Music', color: '#8a4fa3', does: 'Travelers tip you on the way' },
  view: { name: 'View', color: '#2f7fa8', does: 'Every 3 spots one more find' },
  odd: { name: 'Odd', color: '#a8781f', does: 'Attracts a certain kind of guest' },
  store: { name: 'Storage', color: '#5d5a6b', does: 'Carries more goods' },
};
const RIDERS = {
  ivo: { name: 'Ivo', job: 'botanist', stat: 'plant', need: 3, trips: 3, gift: 'moonflower', look: { hair: '#2d2233', shirt: '#4f9a5b', hat: '#d9c27a' },
    ask: 'Is that greenery? In a vehicle? I will sit very quietly beside it.', perk: 'Grows 2 extra herbs a trip', bye: 'It only opens at night. So do I, honestly.' },
  pim: { name: 'Pim', job: 'touring banjoist', stat: 'music', need: 3, trips: 3, gift: 'banjo', look: { hair: '#e0913a', shirt: '#8a4fa3', hat: null },
    ask: 'I heard your place from two streets away. Got room for one more noise?', perk: 'Busks for 10 coins a trip', bye: 'I have four more of these. Please, take it.' },
  sol: { name: 'Sol', job: 'retired stargazer', stat: 'view', need: 4, trips: 3, gift: 'telescope', look: { hair: '#e9e6ee', shirt: '#33508f', hat: null },
    ask: 'You have good windows. Most people waste them on curtains.', perk: 'Spots 1 extra find a trip', bye: 'Point it up. You will work out the rest.' },
  bin: { name: 'Bin', job: 'raccoon', stat: 'odd', need: 3, trips: 5, gift: 'binlid', raccoon: true,
    ask: '(It is already inside. It has chosen a corner.)', perk: 'Drags in 1 extra find, eats 2 coins', bye: '(It leaves at dawn. The lid is spotless.)' },
};
// Each local has three favours in order. Finishing one adds a heart and restocks the shop.
const FAVORS = {
  pickle: [
    { good: 'salt', n: 3, pay: 40, ask: 'Brine is mostly salt, and I am mostly out. Three sacks?', thanks: 'The cucumbers thank you. Quietly.' },
    { good: 'syrup', n: 3, pay: 60, ask: 'I want to try a sweet pickle. Do not tell the harbour.', thanks: 'It is awful. I have sold nine.' },
    { good: 'bulbs', n: 4, pay: 110, ask: 'The lighthouse is dim. Pink would be fine. Pink would be great.', thanks: 'Ships are arriving just to look at it.' }],
  dust: [
    { good: 'pickles', n: 3, pay: 45, ask: 'Nothing here crunches except the road. Bring me three jars.', thanks: 'That is the loudest lunch I have had in years.' },
    { good: 'rope', n: 3, pay: 65, ask: 'My biggest sign is leaning. It says LEAN now. Need rope.', thanks: 'Straight as anything. Shame, people liked it.' },
    { good: 'quilts', n: 3, pay: 115, ask: 'Desert nights are colder than they look. Three quilts, please.', thanks: 'One for me, one for the pump, one spare.' }],
  maple: [
    { good: 'rope', n: 2, pay: 40, ask: 'The leaves keep leaving. I would like to tie a few down.', thanks: 'Got eleven of them. A good day.' },
    { good: 'salt', n: 4, pay: 55, ask: 'Salted syrup is the future. Four sacks and we are in it.', thanks: 'The future is sticky.' },
    { good: 'bulbs', n: 3, pay: 100, ask: 'I am quilting by candle and the quilts are getting strange.', thanks: 'Now I can see them. They are still strange.' }],
};
const POSTCARDS = [
  { t: 'The Second Biggest Spoon', c: ['#8fc3d6', '#d9d4c8', '#7fa35a'] }, { t: 'Fog, Looking North', c: ['#b9c4c9', '#93a4ac', '#5f7780'] },
  { t: 'A Very Long Fence', c: ['#f0c98a', '#9a6b44', '#c98f4f'] }, { t: 'Goat on Municipal Roof', c: ['#a7d0c0', '#e9e4d6', '#a8482a'] },
  { t: 'Lake Probably', c: ['#f2a477', '#3f7f8c', '#2c5866'] }, { t: 'Motel With One Room', c: ['#4a3f73', '#ef5f8e', '#2b2440'] },
  { t: 'Hill Everyone Mentions', c: ['#cfe3ea', '#d8812f', '#a8482a'] }, { t: 'Gift Shop Gift Shop', c: ['#f6dc8c', '#3f8f4f', '#c9563c'] },
  { t: 'Moonrise Over Parking', c: ['#26264d', '#f3ecc6', '#4d4a63'] },
];
const STORIES = [
  'Waved at a tractor. The tractor waved back.', 'Took a wrong turn and found a better one.', 'It rained for exactly one song.',
  'Stopped to let forty ducks cross. Then the forty-first.', 'Ate a sandwich at a lookout with nothing to look at. Lovely.',
  'A drawer opened by itself on a bend and has seemed proud since.', 'Followed a sign for "World Famous". It did not say what.',
  'Swapped directions with a cyclist. Neither of us was lost.', 'The kettle boiled just as the sun came round the hill.',
  'Slept in a lay-by that turned out to be somebody\'s favourite.', 'Found a map of here, drawn by someone who had not been.',
];
const PAINTS = [['Butter', '#f0d48a', '#c9563c'], ['Sea glass', '#9fd0c0', '#2f6f7a'], ['Brick', '#c96a4f', '#f0dcb0'], ['Plum', '#8d6b9e', '#f2b632']];
const WALLS = [['Pine', '#c89a68', '#b98a59'], ['Mint', '#a9cbb4', '#9bbfa7'], ['Rose', '#d9a5a0', '#cd9792'], ['Midnight', '#4c5480', '#434b75']];
const LOOK_PRICE = 25;
