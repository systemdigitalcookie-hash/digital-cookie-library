// What can go in the cup, what it does to people, and what happens when the right things meet.
const ING = {
  kopi: { n: 'coffee', c: '#5a3424', adj: 'Sleepless', noun: 'Kopi', say: ['I can hear colors.', 'I have finished tomorrow already.'] },
  tea: { n: 'tea', c: '#b8602c', adj: 'Polite', noun: 'Tea', say: ['Ahh. I forgive everybody.', 'I feel like a quiet lake.'] },
  milk: { n: 'milk', c: '#fff6e6', adj: 'Milky', noun: 'Milk', say: ['Do I have something on my face?', 'I am five years old again.'] },
  condensed: { n: 'sweet milk', c: '#fff0cc', adj: 'Creamy', noun: 'Cream', say: ['I love you. I love the cup also.', 'It is hugging my teeth.'] },
  gula: { n: 'palm sugar', tag: 'sugar', c: '#a8642a', adj: 'Golden', noun: 'Syrup', say: ['I feel a bit rounder.', 'My blood is caramel now.'] },
  lime: { n: 'lime', c: '#a8d04a', adj: 'Sour', noun: 'Limeade', say: ['My face has gone inside.', 'Eeeeeeee.'] },
  chilli: { n: 'chilli', c: '#e2382a', adj: 'Angry', noun: 'Fire', say: ['HOT. HOT. More.', 'I think I saw my grandfather.'] },
  soda: { n: 'soda', c: '#cfeaf2', adj: 'Fizzy', noun: 'Fizz', say: ['Is the floor lower?', 'Hic. I am up here. Hic.'] },
  ginger: { n: 'ginger', c: '#e0b050', adj: 'Steaming', noun: 'Ginger', say: ['My ears are kettles.', 'My cold has left. It took a taxi.'] },
  egg: { n: 'egg', c: '#f7a81e', adj: 'Mighty', noun: 'Egg', say: ['I could carry a cow.', 'Look at my arms. LOOK.'] },
  salt: { n: 'salt', c: '#e8eef4', adj: 'Tiny', noun: 'Salt', say: ['Why is everything so tall?', 'I have become a raisin.'] },
  scoop: { n: 'ice cream', c: '#fff4d8', adj: 'Frozen', noun: 'Float', say: ['B-b-brain. F-f-freeze.', 'I cannot feel my name.'] },
  durian: { n: 'durian', c: '#f0dc6a', adj: 'Forbidden', noun: 'Durian', say: ['It smells of crime. Wonderful crime.', 'Do not open the window. The street will know.'] },
  pea: { n: 'blue flower', tag: 'flower', c: '#5a5ad0', adj: 'Blue', noun: 'Flower', say: ['Is it me, or am I blue?', 'I feel like a very calm sky.'] },
  coco: { n: 'coconut', c: '#f4fbf0', adj: 'Lazy', noun: 'Coconut', say: ['I am on holiday. Do not call.', 'Where did I get these glasses?'] },
  mint: { n: 'mint', c: '#5fbf8a', adj: 'Windy', noun: 'Mint', say: ['There is a mountain in my mouth.', 'Hhhhhh. Look. Hhhhhh.'] },
  rose: { n: 'rose syrup', tag: 'rose', c: '#f0688c', adj: 'Blushing', noun: 'Rose', say: ['Is somebody playing a violin?', 'Yes, I will marry you. Who are you?'] },
  banana: { n: 'banana', c: '#f6dc6a', adj: 'Slippery', noun: 'Banana', say: ['Wheeee.', 'The room went round. It was kind of it.'] },
  butter: { n: 'butter', c: '#f6dc7a', adj: 'Sliding', noun: 'Butter', say: ['I cannot stop.', 'My shoes are gone. My shoes are butter.'] },
  fish: { n: 'dried fish', tag: 'fish', c: '#a89a8a', adj: 'Regrettable', noun: 'Fish', say: ['It looked at me. On the way down.', 'It is still swimming.'] },
  avocado: { n: 'avocado', c: '#9abf5a', adj: 'Sprouting', noun: 'Avocado', say: ['Something is growing. Is it me?', 'Please water me on Sundays.'] },
  honey: { n: 'honey', c: '#f0a82a', adj: 'Buzzing', noun: 'Honey', say: ['Who are these? They like me.', 'Nobody move. I am a flower now.'] },
  malt: { n: 'cocoa', c: '#7a4a30', adj: 'Sleepy', noun: 'Malt', say: ['Zzz. No. I am awake. Zzz.', 'Tell my boss that I am a blanket.'] },
  cinnamon: { n: 'cinnamon', c: '#a85a2a', adj: 'Sneezing', noun: 'Cinnamon', say: ['Ah. Ah. AH.', 'Bless me. Bless me. Bless me.'] },
};
const START = ['kopi', 'tea', 'milk', 'condensed', 'lime', 'gula', 'chilli', 'soda'], LATER = ['ginger', 'scoop', 'fish', 'egg', 'coco', 'pea', 'rose', 'durian', 'mint', 'salt', 'malt', 'banana', 'honey', 'butter', 'cinnamon', 'avocado'];
const key = l => [...l].sort().join('+');
// Drinks that people really drink. [things, name, where, how they dress there, what they say]
const REAL = Object.fromEntries([
  ['kopi condensed', 'Kopi', 'Malaysia', 'my', 'This is it. This is every morning of my life.'], ['tea condensed', 'Teh Tarik', 'Malaysia', 'my', 'Now pour it from very high up. Higher. HIGHER.'], ['tea lime', 'Lime Tea', 'Everywhere warm', 'vn', 'Nobody has ever been angry at this drink.'], ['kopi tea condensed', 'Cham', 'Malaysia and Hong Kong', 'hk', 'Coffee AND tea. My two parents, in one cup.'], ['kopi tea milk', 'Yuenyeung', 'Hong Kong', 'hk', 'Coffee and tea, married. They are very happy.'], ['tea milk gula', 'Three Layer Tea', 'Sarawak', 'my', 'You must not stir it. I always stir it.'], ['kopi soda lime', 'Coffee Tonic', 'Sweden', 'us', 'Three strangers, all shouting. It works!'],
  ['tea condensed ginger', 'Teh Halia', 'Malaysia', 'my', 'For rain. And for people who say they are not sick.'], ['kopi condensed egg', 'Egg Coffee', 'Hanoi', 'vn', 'There was no milk, so somebody used an egg. Genius.'], ['soda condensed egg', 'Egg Soda', 'Vietnam', 'vn', 'A cake that sings! My uncle makes this.'], ['kopi condensed salt', 'Salt Coffee', 'Hue', 'vn', 'It is not salty. It is only more coffee. Nobody can explain it.'], ['soda lime salt', 'Salty Lime Soda', 'Vietnam and India', 'vn', 'Now I have back everything that the sun took.'],
  ['kopi scoop', 'Affogato', 'Italy', 'us', 'The ice cream fell in, and nobody saved it. Good.'], ['coco milk scoop', 'Coconut Shake', 'Melaka', 'my', 'I once stood in line for an hour for this.'], ['soda scoop rose', 'Pink Float', 'Malaysia', 'my', 'It is a birthday, and nobody has to sing.'], ['milk rose', 'Bandung', 'Malaysia and Singapore', 'my', 'So pink! At every wedding, there is a lake of this.'], ['soda condensed rose', 'Soda Gembira', 'Indonesia', 'id', 'It means happy soda. That is the real name!'], ['kopi condensed durian', 'Durian Coffee', 'Malaysia', 'my', 'On purpose! You did this on purpose! Thank you.'], ['kopi avocado condensed', 'Avocado Coffee', 'Indonesia', 'id', 'Green and brown, like home.'], ['malt avocado condensed', 'Avocado Chocolate', 'Indonesia', 'id', 'Yes, it is a fruit. Yes, with chocolate. YES.'],
  ['coco gula ginger', 'Bajigur', 'West Java', 'id', 'A hot cup on a cold mountain. I can see the mountain.'], ['gula ginger cinnamon', 'Bandrek', 'West Java', 'id', 'Somebody put a blanket on my insides.'], ['milk egg honey', 'Honey Egg Milk', 'East Java', 'id', 'My father drank this to be strong. Then he had to sit down.'], ['tea gula mint', 'Mint Tea', 'Morocco', 'my', 'Three glasses! It is rude to leave after two.'], ['kopi cinnamon gula', 'Pot Coffee', 'Mexico', 'us', 'You need a clay pot. The pot is the secret.'], ['malt chilli cinnamon', 'Fire Chocolate', 'Mexico', 'us', 'First it is sweet. Then it has something to say.'], ['soda lime mint', 'Mojito, No Rum', 'Cuba', 'us', 'You will find the mint in your teeth on Tuesday.'], ['kopi butter gula', 'Kopi Gu You', 'Malaysia and Singapore', 'my', 'Butter in coffee! The old uncles were right.'], ['malt milk condensed', 'The Dinosaur', 'Singapore', 'sg', 'Nobody knows why it is a dinosaur. Rawr.'], ['milk banana honey', 'Banana Milk', 'Everywhere', 'my', 'It has fixed the first half of my day.'], ['tea honey lime', 'Honey Lemon Tea', 'Hong Kong', 'hk', 'My throat says thank you. It can say that now.'],
].map(([l, n, w, c, t]) => [key(l.split(' ')), { n, w, c, t }]));
// Two things that should not meet, or should. Something happens to the whole room, and a little of it stays.
const ODD = {
  'chilli+soda': { n: 'The Dragon', t: 'I did not know that I could do that.', hint: 'My uncle can breathe fire. He says it is only something hot, and something with bubbles.' },
  'kopi+soda': { n: 'The Rocket', t: 'I saw my house from there!', hint: 'I want to go UP. What wakes you up? And what has bubbles?' },
  'lime+milk': { n: 'The Lumps', t: 'It is chewing me back.', hint: 'My sister once put something sour in the milk. We still talk about it.' },
  'fish+milk': { n: 'The Cat', t: 'That is not my cat. Is it your cat?', hint: 'I heard a meow outside. What do cats like? Both things.' },
  'chilli+egg': { n: 'The Chick', t: 'Congratulations. You are a mother.', hint: 'My egg is cold and it never opens. It needs something hot.' },
  'egg+ginger': { n: 'The Chick', t: 'It said hello. To YOU.', hint: 'My egg is cold and it never opens. It needs something hot.' },
  'chilli+scoop': { n: 'Two Weathers', t: 'I am half summer.', hint: 'What if something is very hot, and also very frozen?' },
  'lime+pea': { n: 'The Magic Trick', t: 'It was blue. It was BLUE. Did you see?', hint: 'I know a blue flower that is afraid of sour things. It changes color!' },
  'honey+rose': { n: 'The Garden', t: 'I live here now.', hint: 'The bees are looking for a flower, and for their own dinner.' },
  'coco+lime': { n: 'The Holiday', t: 'Was there always a sea in here?', hint: 'I need a holiday. A palm tree, and something green and sour.' },
  'malt+milk': { n: 'The Good Night', t: 'Who turned off the sun?', hint: 'My mother gave me a brown cup at bedtime. It was milk, with something sleepy.' },
  'mint+scoop': { n: 'The Winter', t: 'I have never seen snow before!', hint: 'I have never seen snow. What is the coldest thing? And the second coldest?' },
  'banana+butter': { n: 'The Wrong Shoes', t: 'I am fine. I am in another country, but I am fine.', hint: 'What is the most slippery thing? And if there were two?' },
  'fish+salt': { n: 'The Tide', t: 'Blub. Blub blub.', hint: 'I miss the sea. It is only salt, with somebody living in it.' },
  'durian+soda': { n: 'The Evacuation', t: 'They are closing the street.', hint: 'The king of fruit is quiet. But what if you gave it bubbles?' },
  'avocado+egg': { n: 'The Jungle', t: 'There is a bird in my hair. It pays rent.', hint: 'I planted a green one. It needs something strong, to grow and grow.' },
};
const oddIn = l => { for (let i = 0; i < l.length; i++) for (let j = i + 1; j < l.length; j++) { const k = key([l[i], l[j]]); if (ODD[k]) return k; } };
const nameOf = l => { const o = { fish: 9, chilli: 8, durian: 7 }, q = [...l].sort((a, b) => (o[b] || LATER.indexOf(b) / 20) - (o[a] || LATER.indexOf(a) / 20)); return q.slice(0, -1).map(i => ING[i].adj).join(' ') + ' ' + ING[q[q.length - 1]].noun; };
