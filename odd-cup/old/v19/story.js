// Two stories, one for each drink. choose() in bar.js picks one.
let HELLO, ASK, TELL, ENDS, LIVE, POUR, GIFT;
const STORY = { beer: (() => {
// Gary again, another night, three beers. The FOAM is your answer: flat (none), nice (a neat head), foam (half a glass), cloud (nearly all of it), spill (on the bar).
// A line is [what he says, his face, what he does]. A line that starts with > comes from the street.
const HELLO = { first: [['Good evening. I am still a man.', 'proud'], ['Tonight I will have a beer. Men have beer.', 'calm'], ['I looked it up.', 'side']],
  flat: [['Good evening. I have been promoted. I said nothing, for a week. It works.', 'proud']], nice: [['Good evening. Mr. Henderson says hello. He says it very loudly, at the door.', 'happy']], foam: [['Good evening. We play golf now. I hide the ball. He finds it.', 'proud']], cloud: [['Good evening. I am the boss now.', 'proud'], ['Nobody knows how. I was in a cloud.', 'side']], spill: [['Good evening. My trousers are dry again.', 'calm'], ['I still do not wear trousers.', 'side']] };
const ASK = [
  ['One beer. They say the white part is the best part. Or the worst part. You decide.', 'One beer, please. With as much white as you think I need.', 'A beer. Hold the glass the way you would hold me. If I let you.'],
  ['I have a new boss. Mr. Henderson. One more beer, and I will tell you.', 'Mr. Henderson again. Pour first. It is a long story, with a short tail.', 'One more. This one is about the office.'],
  ['He is outside. Tied to the lamp post. He says it is for his back. What do I say to him? This beer decides.', 'He is outside again. I must tell him what I know. Pour, and I will do it like the beer.', 'Last one. Mr. Henderson is waiting. He is very good at waiting.'],
];
const TELL = [{
  flat: [['There is no white part.', 'stare'], ['It is just... yellow. In a glass.', 'stare'], ['I have seen this before. At the doctor.', 'side'], ['Cheers.', 'sad']],
  nice: [['Oh. A small, clean hat on it.', 'happy', 'foamy'], ['Is there something on my face?', 'calm', 'foamy'], ['No. That is my mustache. I now have two.', 'proud', 'foamy'], ['This one is for the evening.', 'love', 'foamy purr']],
  foam: [['That is a lot of white. It looks soft.', 'wide'], ['I want to put my paw in it. My HAND.', 'side'], ['...', 'stare', 'stare'], ['I put my face in it. Tell nobody.', 'happy', 'foamy']],
  cloud: [['You have poured me a cloud.', 'wide'], ['Where is the beer? Is it under there? IS IT HIDING?', 'wide', 'fluff'], ['I must catch it.', 'cross', 'foamy'], ['It was gone when I bit it. Like most things.', 'sad', 'foamy']],
  spill: [['It is running over the bar. Slowly.', 'follow'], ['I have watched this for nine minutes.', 'love'], ['Best evening of my life.', 'happy', 'purr'], ['The glass would like to go down, too. May I?', 'side', 'push']],
}, {
  flat: [['Mr. Henderson. He never smiles with his mouth.', 'calm'], ['He smiles with his whole back half.', 'side'], ['On Monday he brought me the newspaper. In his mouth.', 'stare'], ['I said: thank you, sir. I will read it later. It was wet.', 'calm']],
  nice: [['He is a good boss. When you do good work, he tells you.', 'happy', 'foamy'], ['He says it to everybody. GOOD BOY. GOOD BOY. GOOD BOY.', 'wide', 'foamy'], ['I think that he is hoping that somebody will say it back.', 'sad', 'foamy']],
  foam: [['We had a big meeting. Forty people. Then somebody rang the doorbell.', 'calm', 'foamy'], ['He was at the door before the meeting was.', 'wide', 'foamy'], ['He shouted at the postman for an hour. We lost the postman.', 'side', 'foamy'], ['He got a prize for it.', 'cross', 'foamy']],
  cloud: [['HE CHASED ME ROUND THE OFFICE.', 'wide', 'foamy fluff'], ['I did nothing! I only ran!', 'wide', 'foamy fluff'], ['Later he said that he is very sorry. That it is stronger than him.', 'side', 'foamy'], ['I sat on top of the printer until Thursday.', 'proud', 'foamy']],
  spill: [['Last week he had an accident on the carpet.', 'side'], ['He looked at it. Then he looked at ME.', 'cross'], ['I am a gentleman. I looked at the plant.', 'calm'], ['They have fired the plant.', 'sad']],
}, {
  flat: [['No foam. Then no fuss.', 'calm'], ['Mr. Henderson. You are a dog.', 'calm'], ['>Yes.', 'stare'], ['>You are a cat.', 'wide'], ['Yes.', 'calm'], ['>Good meeting.', 'happy']],
  nice: [['Neat. And friendly. All right.', 'happy', 'foamy'], ['Mr. Henderson! You are a very... GOOD... BOY!', 'wide', 'foamy'], ['>...', 'stare', 'foamy'], ['>Nobody has ever said that to me at work.', 'sad', 'foamy'], ['He is crying. The lamp post is going round and round.', 'love', 'foamy purr']],
  foam: [['A lot of nothing with a bit of truth under it. So, like the office.', 'proud', 'foamy'], ['Mr. Henderson! I also have... a condition! With a tail!', 'side', 'foamy tail'], ['>YOU TOO? DOES YOURS ALSO DO THINGS ON ITS OWN?', 'wide', 'foamy tail'], ['We are starting a club.', 'happy', 'foamy']],
  cloud: [['He cannot see me behind all this white. This is my chance.', 'side', 'foamy'], ['MR. HENDERSON. THIS IS GOD. GIVE GARY A CHAIR IN THE SUN.', 'wide', 'foamy fluff'], ['>YES, GOD. RIGHT AWAY, GOD. IS IT ABOUT THE CARPET?', 'stare', 'foamy'], ['IT IS ALWAYS ABOUT THE CARPET.', 'proud', 'foamy']],
  spill: [['Look at it go. Out of the door. Down the step.', 'follow'], ['>GARY! THERE IS BEER OUT HERE! ON THE GROUND! FOR FREE!', 'wide'], ['He is drinking the pavement.', 'stare'], ['I went out and helped him. We did not need to talk.', 'love', 'purr']],
}];
const ENDS = { flat: ['Good Meeting', 'They never spoke of it again. The company doubled.'], nice: ['Good Boy', 'Gary says it every morning now. Nobody has ever worked so hard.'], foam: ['The Club', 'Four members. One is a parrot. He is the accountant.'], cloud: ['The Voice', 'Gary has a chair in the sun. God calls every Monday.'], spill: ['The Pavement', 'The street has never been so clean.'] };
const LIVE = { idle: ['Hello? The tap is up there.', 'I can wait. I waited for a mouse once. Two days.', 'Is it a very shy beer?'], crash: ['It is snowing in there!', 'It is growing.', 'So much white.'], glide: ['Oh. Down the side. Very smooth.', 'You have done this before.', 'It does not even wake up.'], high: ['It is coming up. IT IS COMING UP.', 'It is looking at me over the edge.', 'Is it always this tall?'], shake: ['Why are you shaking it?', 'IT DOES NOT LIKE THAT.', 'You have made it angry.'], over: ['It is getting out!', 'Run, little beer!', 'The bar is having one, too.'] };
const POUR = { less: ['One sip. Are you saving the rest for somebody?', 'A beer for a mouse.', 'So little, for such a big talk.'] };

return { HELLO, ASK, TELL, ENDS, LIVE, POUR };
})(), ice: (() => {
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

return { HELLO, ASK, TELL, ENDS, LIVE, POUR, GIFT };
})(), norman: (() => {
// Norman, a television. Three drinks: a beer, something with ice, and a beer. The last one decides what he shows her.
const HELLO = { first: [['Good evening. Please, do not get up. People always get up, to change me.', 'calm'], ['I am Norman. I am fifty, and I have no mouth.', 'proud'], ['You will see how I do it.', 'side']],
  flat: [['Good evening. We sat in the dark all week. It was wonderful.', 'happy']], nice: [['Good evening. She is still watching.', 'love'], ['I did not even show anything good.', 'side']], foam: [['Good evening. We are a repeat now. The happy kind.', 'happy']], cloud: [['Good evening. She pointed at the door, so I went through it.', 'proud']], spill: [['Good evening. I have been off and on. I feel new.', 'happy']] };
const ASK = [
  ['One beer. I do not really drink. I just like to hold something that is also made of glass.', 'A beer, please. The usual channel.', 'A beer. Pour it slowly. I like to watch, for once.'],
  ['Now something with ice. I get warm when I talk about her.', 'Something cold, please. I want to tell you about Rita again.', 'Ice, please. I am going to say her name.'],
  ['She is outside, under the lamp. Yes. She is a remote control. What did you think? This beer decides what I show her.', 'She is outside again. One beer. I will show her whatever is in it.', 'Rita is under the lamp. Last beer. Make it a good programme.'],
];
const TELL = [{
  flat: [['No foam. That is me, after midnight.', 'calm'], ['We used to stop, you know. A small dot, and then nothing.', 'off'], ['People slept so well.', 'sad']],
  nice: [['A small white line on top. That is good reception.', 'happy'], ['I have been a television since 1974. Before that I was sand.', 'proud'], ['The family is nice. They hang their socks on me.', 'calm']],
  foam: [['Snow.', 'calm', 'snow'], ['We had so much snow in the eighties. Between the channels.', 'happy', 'snow'], ['Nobody goes between the channels now.', 'sad']],
  cloud: [['I have lost the picture.', 'wide', 'snow'], ['Hit me on the side. Not hard. Like a father does.', 'calm', 'snow'], ['You have good hands.', 'happy']],
  spill: [['It is in my back. That is where the hot parts are.', 'wide', 'smoke'], ['I can taste the news.', 'dizzy', 'smoke'], ['It tastes like 1991.', 'side']],
}, {
  up: [['IT IS VERY LOUD IN HERE.', 'wide'], ['That is how she did it. Volume up. Up. UP.', 'love'], ['The whole street knew every song about soap.', 'happy'], ['I miss the street.', 'sad']],
  side: [['Left, right. Next, next, next.', 'side'], ['She never stayed on one channel. I was never good enough at nine.', 'sad'], ['So I made my own programme. I was the detective. And the body.', 'proud']],
  swirl: [['Oh. That is soft. Like her thumb... button.', 'love'], ['Her number five had a tiny bump, so you could find it in the dark.', 'love'], ['I still think about the five.', 'side']],
  still: [['You did not shake it. You only looked.', 'calm'], ['That is my whole life, from the other side.', 'calm'], ['She used to sleep in the sofa. INSIDE the sofa. I could hear her.', 'sad']],
  boom: [['...', 'dizzy', 'wet snow'], ['It is raining inside.', 'calm', 'wet'], ['Do not worry. I once stood under a fish tank.', 'calm', 'wet'], ['The fish watched me for nine years. Best audience I ever had.', 'happy']],
}, {
  flat: [['Nothing, then. A clean, dark screen.', 'off'], ['She can see herself in me.', 'calm'], ['>Oh. I look nice tonight.', 'wide'], ['You always do. I just never turned off.', 'love']],
  nice: [['A clear picture. Good.', 'proud'], ['Rita! I only have one channel now. It is you.', 'wide'], ['>Click.', 'wide'], ['She pressed play.', 'love'], ['I did not know that I had a play.', 'love']],
  foam: [['Snow, then. All of it.', 'calm', 'snow'], ['>Norman. There is nothing on.', 'sad', 'snow'], ['Look closer.', 'calm', 'snow'], ['>...Is that us? In the snow?', 'happy', 'snow'], ['It is a repeat. It is my favourite.', 'love']],
  cloud: [['I can not see her. It is all white.', 'wide', 'snow'], ['RITA. I AM HERE. I AM THE BIG SQUARE ONE.', 'wide', 'snow'], ['>I know where you are. I have always pointed at you.', 'happy'], ['That is the nicest thing that infrared ever said.', 'love']],
  spill: [['Something in me went bang.', 'dizzy', 'smoke'], ['>Norman, you are smoking.', 'wide', 'smoke'], ['I gave that up in 1988. This is new.', 'side', 'smoke'], ['>Stay there. I will press the big one.', 'wide', 'smoke'], ['...', 'off'], ['Oh. Good morning.', 'love']],
}];
const ENDS = { flat: ['The Mirror', 'They sit in the dark and look at each other. It is the best thing on.'], nice: ['Channel One', 'One channel. One viewer. Very good ratings.'], foam: ['The Repeat', 'Every winter they show it again. Nobody else is invited.'], cloud: ['The Signal', 'She points. He comes. It works through walls.'], spill: ['Off and On', 'Once a week she turns him off. He says it is like a holiday.'] };
const LIVE = { idle: ['I can wait. I have shown golf.', 'The tap is the gold thing. I know it from the adverts.', 'We will be right back. That is what we say.'], crash: ['Snow. We have snow.', 'That is a lot of weather.', 'White noise. I speak a little of that.'], glide: ['Oh. Slow motion.', 'Very smooth. No adverts.', 'This should be on late at night.'], high: ['The picture is rising.', 'It is looking out of the glass.', 'Somebody should film this.'], shake: ['EARTHQUAKE. Channel six.', 'Please hold the camera still.', 'I feel a repair coming.'], over: ['FLOOD. LIVE.', 'It is leaving the picture!', 'Bring towels. And a reporter.'],
  up: ['VOLUME. VOLUME!', 'My antennas!', 'Is this sport?'], side: ['Next channel. Next channel.', 'Tick. Tock. A programme about clocks.', 'I follow it. I have no neck, but I follow it.'], swirl: ['A washing machine. I love that channel.', 'Round and round. Did I win something?', 'So calm. Like the test picture.'], hot: ['That is a lot of programme.', 'PLEASE STAND BACK.', 'DO NOT ADJUST YOUR SET.'], still: ['Is this a still picture?', 'Did you freeze?', 'I also freeze. People hit my side.'] };
const POUR = { right: ['', 'Exactly on the line. You would make a good signal.', ''], less: ['So little. Is this the advert?', 'A very short programme.', 'A small one. For a small chance.'], more: ['', 'Over the line. I have shown many floods. They start like this.', ''], spill: ['', 'You are pouring next to it. I also miss things. Mostly people.', ''] };
return { HELLO, ASK, TELL, ENDS, LIVE, POUR, GIFT: [] };
})() };
