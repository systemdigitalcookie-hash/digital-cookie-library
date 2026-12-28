// All game content lives here: towns, goods, decor, riders, postcards, stories.
const TOWNS = {
  pickle: { name: 'San Francisco', blurb: 'Steep streets, cold fog, and a harbor that will brine anything once.', goods: ['pickles', 'rope'] },
  dust: { name: 'Flagstaff', blurb: 'Pines, trains, eleven neon signs, and a very dark sky.', goods: ['salt', 'bulbs'] },
  maple: { name: 'Burlington', blurb: 'A brick town on a long lake, and one lane where it is always October.', goods: ['syrup', 'quilts'] },
  fizz: { name: 'Yellowstone', blurb: 'The ground is hot, the air is cold, and the bison go first.', goods: ['soda', 'towels'] },
  far: { name: 'Grand Canyon', blurb: 'The last stop on the map. The road ends, and so does the ground.', goods: ['lavender', 'lenses'] },
};
// `at` = what each town pays. A good is only sold in its home town, at `buy`.
const GOODS = {
  pickles: { name: 'Pickles', color: '#7fa33a', buy: 6, at: { pickle: 4, dust: 11, maple: 9, fizz: 10, far: 12 } },
  rope: { name: 'Rope', color: '#c9a468', buy: 9, at: { pickle: 6, dust: 13, maple: 16, fizz: 17, far: 13 } },
  salt: { name: 'Desert salt', color: '#e8d5cf', buy: 5, at: { pickle: 10, dust: 3, maple: 8, fizz: 9, far: 11 } },
  bulbs: { name: 'Neon bulbs', color: '#ef5f8e', buy: 12, at: { pickle: 18, dust: 8, maple: 21, fizz: 17, far: 24 } },
  syrup: { name: 'Maple syrup', color: '#b5622a', buy: 8, at: { pickle: 12, dust: 15, maple: 5, fizz: 16, far: 14 } },
  quilts: { name: 'Quilts', color: '#6d78b8', buy: 16, at: { pickle: 28, dust: 23, maple: 11, fizz: 34, far: 27 } },
  soda: { name: 'Spring soda', color: '#5fc4c8', buy: 10, at: { pickle: 15, dust: 22, maple: 17, fizz: 7, far: 19 } },
  towels: { name: 'Warm towels', color: '#f0e4d2', buy: 14, at: { pickle: 26, dust: 20, maple: 22, fizz: 9, far: 25 } },
  lavender: { name: 'Lavender', color: '#a58be0', buy: 12, at: { pickle: 20, dust: 24, maple: 19, fizz: 23, far: 8 } },
  lenses: { name: 'Star lenses', color: '#8fd0f0', buy: 22, at: { pickle: 40, dust: 34, maple: 33, fizz: 37, far: 15 } },
  herbs: { name: 'Road herbs', color: '#4f9a5b', buy: 0, at: { pickle: 5, dust: 7, maple: 4, fizz: 8, far: 9 } },
};
const ROUTES = [ // parts: how much of the day it takes (0 means until morning), secs: how long you watch
  { id: 'highway', name: 'Highway', parts: 1, secs: 8, fuel: 10, finds: 1, coins: 6, blurb: 'Fast and dull' },
  { id: 'scenic', name: 'Scenic road', parts: 2, secs: 14, fuel: 5, finds: 3, coins: 14, blurb: 'Things happen on the way' },
  { id: 'long', name: 'The long way', parts: 0, secs: 20, fuel: 2, finds: 6, coins: 30, blurb: 'Through the night, under the stars' },
];
// layer: floor items stand on the floor, ceil items hang, wall items go anywhere, rugs sit under things.
// need = friendship hearts with that town's local before the shop stocks it.
const DECOR = {
  cot: { name: 'Old camp cot', w: 5, h: 2, layer: 'floor', cozy: 1 },
  hob: { name: 'Camp kitchen', w: 2, h: 3, layer: 'floor', cozy: 1 },
  shower: { name: 'Tiny shower', w: 2, h: 4, layer: 'floor', cozy: 1 },
  tv: { name: 'Little TV', w: 3, h: 2, layer: 'wall', cozy: 1 },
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
  petbed: { name: 'Pet bed', w: 3, h: 1, layer: 'floor', cozy: 1, town: 'pickle', price: 18, need: 0 },
  snowglobe: { name: 'Snow globe', w: 2, h: 2, layer: 'floor', odd: 1, view: 1, town: 'fizz', price: 34, need: 0 },
  cooler: { name: 'Soda fridge', w: 2, h: 4, layer: 'floor', store: 3, odd: 1, town: 'fizz', price: 65, need: 1 },
  tub: { name: 'Barrel hot tub', w: 4, h: 3, layer: 'floor', cozy: 4, odd: 1, town: 'fizz', price: 120, need: 2 },
  lavpot: { name: 'Lavender pot', w: 2, h: 3, layer: 'floor', plant: 2, cozy: 1, town: 'far', price: 48, need: 0 },
  starlamp: { name: 'Star lamp', w: 2, h: 2, layer: 'ceil', view: 1, cozy: 2, town: 'far', price: 60, need: 0 },
  globe: { name: 'Star globe', w: 3, h: 3, layer: 'floor', view: 3, town: 'far', price: 110, need: 1 },
  sorter: { name: "Tam's letter rack", w: 4, h: 3, layer: 'wall', store: 3, cozy: 2, keep: 1 },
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
  ivo: { name: 'Ivo', job: 'botanist', stat: 'plant', need: 3, trips: 3, gift: 'moonflower', look: { hair: '#2d2233', shirt: '#4f9a5b', hat: '#d9c27a', glasses: 1 },
    ask: 'Is that greenery? In a vehicle? I will sit very quietly beside it.', perk: 'Grows 2 extra herbs a trip', bye: 'It only opens at night. So do I, honestly.' },
  pim: { name: 'Pim', job: 'touring banjoist', stat: 'music', need: 3, trips: 3, gift: 'banjo', look: { hair: '#e0913a', shirt: '#8a4fa3', hat: null, long: 1 },
    ask: 'I heard your place from two streets away. Got room for one more noise?', perk: 'Busks for 10 coins a trip', bye: 'I have four more of these. Please, take it.' },
  sol: { name: 'Sol', job: 'retired stargazer', stat: 'view', need: 4, trips: 3, gift: 'telescope', look: { hair: '#e9e6ee', shirt: '#33508f', hat: null, skin: '#8f5a3f', glasses: 1, scarf: '#e9c46a' },
    ask: 'You have good windows. Most people waste them on curtains.', perk: 'Spots 1 extra find a trip', bye: 'Point it up. You will work out the rest.' },
  bin: { name: 'Bin', job: 'raccoon', stat: 'odd', need: 3, trips: 5, gift: 'binlid', raccoon: true,
    ask: '(It is already inside. It has chosen a corner.)', perk: 'Drags in 1 extra find, eats 2 coins', bye: '(It leaves at dawn. The lid is spotless.)' },
};
// Each local has three favours in order. Finishing one adds a heart and restocks the shop.
const FAVORS = {
  pickle: [
    { good: 'salt', n: 3, pay: 40, ask: 'Brine is mostly salt, and I am mostly out. Three sacks?', thanks: 'The cucumbers thank you. Quietly.' },
    { good: 'syrup', n: 3, pay: 60, ask: 'I want to try a sweet pickle. Do not tell the harbor.', thanks: 'It is awful. I have sold nine.' },
    { good: 'bulbs', n: 4, pay: 110, ask: 'The lighthouse is dim. Pink would be fine. Pink would be great.', thanks: 'Ships are arriving just to look at it.' }],
  dust: [
    { good: 'pickles', n: 3, pay: 45, ask: 'Nothing here crunches except the road. Bring me three jars.', thanks: 'That is the loudest lunch I have had in years.' },
    { good: 'rope', n: 3, pay: 65, ask: 'My biggest sign is leaning. It says LEAN now. Need rope.', thanks: 'Straight as anything. Shame, people liked it.' },
    { good: 'quilts', n: 3, pay: 115, ask: 'Desert nights are colder than they look. Three quilts, please.', thanks: 'One for me, one for the pump, one spare.' }],
  maple: [
    { good: 'rope', n: 2, pay: 40, ask: 'The leaves keep leaving. I would like to tie a few down.', thanks: 'Got eleven of them. A good day.' },
    { good: 'salt', n: 4, pay: 55, ask: 'Salted syrup is the future. Four sacks and we are in it.', thanks: 'The future is sticky.' },
    { good: 'bulbs', n: 3, pay: 100, ask: 'I am quilting by candle and the quilts are getting strange.', thanks: 'Now I can see them. They are still strange.' }],
  fizz: [
    { good: 'quilts', n: 2, pay: 85, ask: 'Guests keep leaving the baths warm and arriving home cold.', thanks: 'Wrapped up like dumplings, the pair of them.' },
    { good: 'pickles', n: 5, pay: 95, ask: 'I am working on a pickle soda. Do not look at me like that.', thanks: 'Batch one is illegal in the valley. Batch two is delicious.' },
    { good: 'bulbs', n: 4, pay: 150, ask: 'Steam, but pink. Picture it. Four bulbs.', thanks: 'People are calling it romantic. I am calling it plumbing.' }],
  far: [
    { good: 'towels', n: 3, pay: 120, ask: 'Dew on the big lens every morning. Something soft, please.', thanks: 'Clear as a bell. I can see your van from here.' },
    { good: 'syrup', n: 5, pay: 130, ask: 'Long nights need pancakes. Long nights need syrup.', thanks: 'Stay up with me one night. There is batter.' },
    { good: 'soda', n: 5, pay: 170, ask: 'Meteor night is coming and we have nothing to toast with.', thanks: 'To things that fall and are lovely about it.' }],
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
  'Slept in a lay-by that turned out to be somebody\'s favorite.', 'Found a map of here, drawn by someone who had not been.',
];
const PAINTS = [['Butter', '#f0d48a', '#c9563c'], ['Sea glass', '#9fd0c0', '#2f6f7a'], ['Brick', '#c96a4f', '#f0dcb0'], ['Plum', '#8d6b9e', '#f2b632']];
const WALLS = [['Pine', '#c89a68', '#b98a59'], ['Mint', '#a9cbb4', '#9bbfa7'], ['Rose', '#d9a5a0', '#cd9792'], ['Midnight', '#4c5480', '#434b75']];
const LOOK_PRICE = 25;
