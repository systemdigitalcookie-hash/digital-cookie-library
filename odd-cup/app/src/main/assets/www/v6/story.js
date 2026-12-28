// One man, one night, three drinks. HOW you shake is your answer: up (hard), side (smooth), swirl (gentle), still (not at all), boom (far too long).
// A line is [what he says, his face, what he does]. A line that starts with > comes from the street.
const HELLO = { first: [['Good evening. I am a man.', 'proud'], ['One drink, please. In a glass. Not in a bowl.', 'calm'], ['Please forget the bowl part.', 'side']],
  up: [['Good evening. I am a cat.', 'proud'], ['But at night I still like to be a man. It is my hobby.', 'happy']], side: [['Good evening. I am a man with two scarves.', 'proud', 'two'], ['One of them got stuck in the door. I felt it. In the scarf.', 'sad', 'two']], swirl: [['Good evening. My wives say hello. All three.', 'love'], ['We do not go to the lake any more. They get ideas.', 'side']], still: [['Good evening.', 'calm'], ['...', 'calm'], ['See? I am learning.', 'happy']], boom: [['Good evening. I came down from the lamp.', 'cross'], ['Only because it was dinner.', 'side']] };
const ASK = [
  ['Make it the way you feel. I can read people. I cannot read.', 'I will have the usual. Surprise me with it.', 'Your hands. I want to know what they are thinking.'],
  ['My wife is called Margaret. Today she asked me something. Another drink, and I will tell you.', 'Margaret again. She has a new question. Pour first.', 'One more. This one is about Margaret.'],
  ['She is outside in the car. I want to tell her what I am. How you make this one, that is how I will do it.', 'She is in the car again. Last drink. Tell me what to do with it.', 'Last one. She is waiting. I will do it exactly the way you shake it.'],
];
const TELL = [{
  up: [['THIS IS A VERY GOOD DRINK.', 'wide', 'fluff'], ['I have to run now. It is a business thing.', 'wide', 'zoom'], ['At the office they say: Gary, get off the printer.', 'cross'], ['I say: IT IS WARM UP HERE.', 'wide', 'fluff']],
  side: [['Mm. Smooth. Like me.', 'proud'], ['I am a lawyer. Last week I had a very big case.', 'proud'], ['I sat in it. Perfect size.', 'happy'], ['What tail? That is a belt. It is a long belt.', 'side', 'tail']],
  swirl: [['Oh. That is a kind drink.', 'happy'], ['I was very small once. I lived in a shoe shop. Size nine.', 'sad'], ['A lady came in for boots. She went home with me.', 'love', 'purr'], ['I mean, we met in a shoe shop. As adults.', 'side']],
  still: [['You did not shake it.', 'calm'], ['No, it is fine. I also like to just look at people.', 'calm'], ['...', 'stare', 'stare'], ['You win. Nobody ever wins.', 'wide']],
  boom: [['...', 'shut', 'wet'], ['I am wet.', 'cross', 'wet'], ['Do you know what I do to people who make me wet?', 'cross', 'wet'], ['I sit at their door and I shout. ALL NIGHT.', 'wide', 'wet meow']],
}, {
  up: [['SHE ASKED ABOUT THE HAIR ON THE SOFA.', 'wide', 'fluff'], ['I said: it is YOUR hair, Margaret. Margaret is grey. The sofa is ORANGE.', 'wide', 'fluff'], ['So I got scared, and I pushed the vase off the table. Like this.', 'side', 'push'], ['Sorry. That was your glass. It was too near the edge.', 'proud']],
  side: [['She asked where I go at night.', 'calm'], ['I said: to the gym. I lift things. Birds, mostly.', 'proud'], ['She said: bring me something nice from the gym.', 'calm'], ['So I put it on her pillow. She screamed with joy.', 'happy']],
  swirl: [['She asked if I am happy.', 'sad'], ['Nobody ever asks a cat that.', 'sad'], ['A MAN. Nobody asks a man that.', 'wide', 'fluff'], ['I said yes. Then my stomach made this noise for an hour.', 'love', 'purr']],
  still: [['You are very quiet tonight.', 'calm'], ['She is quiet, too. At dinner she puts my plate on the floor.', 'side'], ['She never says why. I never ask.', 'calm'], ['Do you think that she knows?', 'sad']],
  boom: [['Now my hat is full of drink.', 'cross', 'wet bare'], ['Those are not ears. That is my hair. It is from Milan.', 'side', 'wet bare'], ['Margaret does my nails, too. She holds me in a towel.', 'calm', 'wet bare'], ['As wives do.', 'proud', 'wet bare']],
}, {
  up: [['LOUD. YES. OF COURSE.', 'wide', 'fluff bare'], ['MARGARET! I AM A CAT!', 'wide', 'fluff bare meow'], ['>I know, Gary.', 'stare', 'bare'], ['...', 'stare', 'bare'], ['SHE KNOWS.', 'wide', 'bare fluff'], ['>Dinner is at seven. It is fish.', 'love', 'bare purr']],
  side: [['A lie, then. A beautiful one.', 'proud'], ['Margaret! The tail is a scarf!', 'happy', 'tail'], ['>Oh, how lovely! Wait there!', 'proud', 'tail'], ['She has knitted me a second one.', 'wide', 'two'], ['Now I have two.', 'sad', 'two']],
  swirl: [['Gently, then. First, the hat.', 'sad', 'bare'], ['Margaret? There is something under my hat.', 'sad', 'bare'], ['>Gary. There is something under my coat.', 'wide', 'bare'], ['She is three ducks.', 'stare', 'bare ducks'], ['I have never loved her more. Them. I have never loved THEM more.', 'love', 'bare ducks purr']],
  still: [['You say nothing. Then I will say nothing, too.', 'calm'], ['I will just sit on the car. It is still warm.', 'calm'], ['>Is there room for me up there?', 'happy', 'bare'], ['She did the thing behind my ear.', 'shut', 'bare purr'], ['Best talk that we ever had.', 'love', 'bare purr']],
  boom: [['YOU ARE A MONSTER.', 'cross', 'wet bare fluff'], ['I live on this lamp now. I am not coming down.', 'wide', 'wet bare lamp'], ['Tell Margaret.', 'cross', 'wet bare lamp'], ['>There is a broom behind the door. It is what I use.', 'stare', 'wet bare lamp']],
}];
const ENDS = { up: ['The Shout', 'Gary still goes to the office. As a cat. They pay him more.'], side: ['The Scarf', 'Gary has four scarves now. He falls over a lot.'], swirl: ['The Coat', 'They never fight. The ducks just vote.'], still: ['The Warm Car', 'They sold the house. They kept the car.'], boom: ['The Lamp', 'Gary lives here now. He pays the rent in mice.'] };
const LIVE = { up: ['Careful. CAREFUL.', 'The glasses are jumping!', 'My ears! My normal ears!'], side: ['Left. Right. Left. I must follow it.', 'Oh, that is very smooth.', 'You have done this before.'], swirl: ['Round and round...', 'My eyes are going with it.', 'So soft. Like a sock.'], hot: ['That is enough.', 'THAT IS ENOUGH.', 'IT IS GROWING.'], still: ['Hello?', 'You are just holding it.', 'Are you angry with me?'] };
// What he thinks of the pour, before anything else. One for each round.
const POUR = {
  right: ['Exactly on the line. I felt that in my whiskers. My mustache.', 'On the line again. Are you a machine?', 'On the line. Good. My paws are shaking. My HANDS.'],
  less: ['Is this a drink, or did you cry in a glass?', 'So little. Is it for my mouse? I do not have a mouse.', 'Half a drink, for the biggest talk of my life.'],
  more: ['Over the line. I will start at the top, with my tongue. Like a man.', 'Very full. I can see my own face. Handsome.', 'So full. You are nervous, too.'],
  spill: ['You are pouring it on the table. I also love to do that.', 'My tie is drinking now.', 'It is on my trousers. I do not wear trousers.'],
};
const GIFT = [['Three glasses. Three times on the line.', 'stare'], ['I brought you something. I caught it myself. It is a toy. Do not tell anybody that it is a toy.', 'proud']];
