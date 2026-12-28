// Two stories, one for each drink. choose() in bar.js picks one.
let HELLO, ASK, TELL, ENDS, LIVE, POUR, GIFT, COLOR;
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
})(), mix: (() => {
// Gary and the kitchen. What you make is the answer: plain (one bottle), blend (two bottles, one new colour), swirl (the same, but shaken in circles), three (all the bottles), boom (far too long).
// {c} is the colour that is really in the glass. A line that starts with > comes from the street.
const HELLO = { first: [['Good evening. I am a man with a problem.', 'calm'], ['Margaret wants to paint the kitchen. She asked me for a colour.', 'sad'], ['I said: yes.', 'side']],
  plain: [['Good evening. The kitchen is lovely. The paint man sends his regards.', 'happy']], layers: [['Good evening. Margaret painted stripes. I walk along them.', 'proud']], three: [['Good evening. The kitchen has a new colour every time that I blink.', 'side'], ['So I have stopped blinking.', 'stare', 'stare']], swirl: [['Good evening. I stared at the kitchen until Tuesday.', 'happy']], blend: [['Good evening. Margaret has painted the bathroom, too.', 'calm'], ['And the neighbour.', 'side']], boom: [['Good evening. We eat outside now.', 'cross']] };
const ASK = [
  ['First I drink a colour. Then I can describe it to her.', 'I will order from your menu. Something you could cook in.', 'I read your menu through the window. For two days.'],
  ['Between us: I do not really see red. No man in my family does. One more, and I will explain.', 'Another one. I want to talk about red again.', 'One more colour. This one is only for me.'],
  ['She is in the car, with a brush. The kitchen will look exactly like this glass. Take your time.', 'She is in the car again. She has bought a bigger brush. Last glass.', 'Last one. Whatever it is, we will live in it.'],
];
const COLOR = { yellow: ['Yellow. I see that one! It is the colour of the sun, and of my enemy, the canary.', 'Yellow again. Like honey. Like my eyes in a photo.', 'Yellow. She will need sunglasses to make toast.'],
  pink: ['A nice bright grey.', 'Grey again. Everybody is looking at it, so I think it is pink.', 'Is this the one that is grey, or the one that is pink?'],
  blue: ['Blue. Like the sky. I have shouted at the sky.', 'Blue. I know blue. My bowl is blue. My PLATE.', 'Blue. The mouse I do not have has a blue ear.'],
  coral: ['Coral! That is my hair. You have made a drink of my hair.', 'Coral. If I sit in front of it, I am gone.', 'Coral. She will never find me in there. Good.'],
  jade: ['Jade. I eat that when my stomach is sad.', 'Jade. Like the plant that I did not push.', 'Jade. It looks like a very rich lawn. I need to be alone with it.'],
  violet: ['Violet. Kings wear that. Kings and my grandmother.', 'Violet. I see blue with a secret in it.', 'Violet. Very rich. We are not rich.'],
  opal: ['Opal. It changes when I look. It also changes when I do not look. I checked.', 'Opal. I once followed a light like this. On a wall. For a year.', 'Opal. All the colours are in there, and they take turns.'] };
const TELL = [{
  plain: [['One bottle. Nothing else. That is an honest drink.', 'proud'], ['My father was like that. One colour. One word. The word was no.', 'side']],
  layers: [['Wait. They are lying on top of each other. Like cats.', 'wide'], ['The {c}. Nobody pushed. Nobody shook. That is respect.', 'love'], ['I also do not like to be shaken.', 'side']],
  three: [['All three bottles. You did not leave anybody out. That is kind.', 'calm'], ['At my birthday I also invite everybody. Then I sit under the table.', 'side']],
  swirl: [['...', 'stare', 'stare'], ['It is still turning. The {c}. Round and round.', 'stare', 'stare'], ['Sorry. What did you say? What year is it?', 'dizzy']],
  blend: [['There were two of them. They went in, and only one came out.', 'wide'], ['And it is {c}. Where are the others?', 'stare', 'stare'], ['I will not ask again. I will just know.', 'side']],
  boom: [['...', 'shut', 'wet'], ['It is on my shirt. It is {c}, isn\'t it?', 'cross', 'wet'], ['Do not tell me. I want to be surprised at home.', 'cross', 'wet']],
}, {
  plain: [['At school we had to paint a tomato. I painted it grey.', 'sad'], ['The teacher cried. She said it was the saddest tomato that she had ever seen.', 'side'], ['It is in a museum now.', 'proud']],
  layers: [['There is a line in the middle. I can see the line!', 'wide'], ['Up here is one grey, and down there is another grey.', 'proud'], ['It is the best thing that I have seen all year. It is two things.', 'love']],
  three: [['Margaret has a red coat. For nine years I told her that I love the grey one.', 'sad'], ['She thinks that there is another woman.', 'wide'], ['With a grey coat.', 'wide', 'fluff']],
  swirl: [['I know when something is red, because people get excited.', 'calm'], ['So I get excited, too. A little later. AH! RED!', 'wide', 'fluff'], ['Sometimes it was just a door.', 'side']],
  blend: [['But I see things in the dark that you do not.', 'proud'], ['There is a man behind you.', 'stare', 'stare'], ['No. It is a coat. Sorry. A good coat.', 'side'], ['Grey.', 'calm']],
  boom: [['Now my hat is wet, and so are the ears of the hat.', 'cross', 'wet bare'], ['Hats have ears where I come from.', 'side', 'wet bare'], ['I come from a shoe box.', 'proud', 'wet bare']],
}, {
  plain: [['Just {c}, then. All four walls.', 'calm'], ['Margaret! We want {c}!', 'wide'], ['>Which {c}, Gary? There are ninety of them.', 'stare'], ['NINETY?', 'wide', 'fluff'], ['I have to lie down.', 'shut']],
  layers: [['Half {c}. Do you see? Nobody has to win.', 'wide'], ['Margaret! Stripes!', 'happy'], ['>Stripes, Gary? In a kitchen?', 'stare'], ['Then I can find the fridge in the dark. I walk until the line stops.', 'proud'], ['>...That is quite clever.', 'love', 'purr']],
  three: [['Every colour that you have. Then nobody can say that we forgot one.', 'proud'], ['Margaret! {C}! The whole room!', 'happy'], ['>Gary, it is like living in a soap bubble!', 'happy'], ['YES. SO NOBODY TOUCHES THE WALLS.', 'wide', 'fluff'], ['I touched the wall.', 'love', 'purr']],
  swirl: [['It is {c}, and it is dancing.', 'love'], ['Margaret. Hold the brush, and turn round. Slowly.', 'happy'], ['>Gary, I am dizzy!', 'dizzy'], ['GOOD! KEEP GOING!', 'wide', 'fluff'], ['It is the most beautiful wall in the world. She fell over twice.', 'love', 'purr']],
  blend: [['Two colours went in, and they stayed together. Like us.', 'calm'], ['Margaret? It is {c}. I hope that it is {c}.', 'sad'], ['>Gary. You do not see it, do you?', 'sad'], ['...No.', 'sad'], ['>Then I will tell you about it. Every morning. At breakfast.', 'love', 'purr']],
  boom: [['That was the kitchen. You have shown me the kitchen.', 'cross', 'wet bare'], ['MARGARET. PUT THE TIN IN THE MIDDLE OF THE ROOM. AND RUN.', 'wide', 'wet bare fluff'], ['>I love it already!', 'wide', 'wet bare'], ['The oven has not been seen since.', 'side', 'wet bare']],
}];
const ENDS = { plain: ['One Wall', 'They chose number 47. He says that he can see the difference.'], layers: ['The Stripes', 'He finds the fridge every night now. She knows. She counts the ham.'], three: ['The Bubble', 'The kitchen shines all night. He sits in the middle and does not blink.'], swirl: ['The Dance', 'Visitors walk into the kitchen and come out much later.'], blend: ['Breakfast', 'Every morning she tells him the colour. Every morning he is surprised.'], boom: ['The Tin', 'The painter came, looked, and took off his hat.'] };
const LIVE = { up: ['Careful. CAREFUL.', 'The colours are screaming!', 'My ears! My normal ears!'], side: ['Left. Right. Left. I must follow it.', 'They are getting to know each other.', 'You have done this before.'], swirl: ['Round and round...', 'It is chasing itself. I know that game.', 'I want to catch one.'], hot: ['That is enough.', 'THAT IS ENOUGH.', 'IT IS GROWING.'], still: ['Hello?', 'You are just holding it.', 'It is very pretty like this.'] };
const POUR = { right: ['Exactly on the line. I felt that in my whiskers. My mustache.', 'On the line again. Are you a machine?', 'On the line. Good. My paws are shaking. My HANDS.'], spill: ['You are pouring it on the table. I also love to do that.', 'My tie is drinking now.', 'It is on my trousers. I do not wear trousers.'] };
const GIFT = [['Three glasses. Three times on the line.', 'stare'], ['I brought you something. I caught it myself. It is a toy. Do not tell anybody that it is a toy.', 'proud']];

return { HELLO, ASK, TELL, ENDS, LIVE, POUR, GIFT, COLOR };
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
  plain: [['One colour. I started with fewer. I was black and white.', 'calm'], ['Rita had one button then. It said ON. She was very sure of herself.', 'love']],
  layers: [['Bars. Colour bars! That is my face when I sleep.', 'wide'], ['The {c}, one on top of the other. You did not shake it. Thank you.', 'love'], ['Rita keeps a photo of me like that. She says I look peaceful.', 'love']],
  three: [['Every channel at the same time. Nobody has ever let me do that.', 'wide'], ['Rita did, once. She sat on her own buttons.', 'love'], ['It was our best evening.', 'love']],
  swirl: [['Oh. My picture turned like that in 1983. They called a man.', 'side'], ['He hit me on the side, and it stopped. I was sad. It was pretty.', 'sad'], ['Rita saw it. She said: again.', 'love']],
  blend: [['Two colours, and from far away they are one. I do that all day.', 'proud'], ['She knows me from very close. There I am only small dots.', 'love'], ['She says that they are good dots.', 'calm']],
  boom: [['...', 'dizzy', 'wet snow'], ['It is raining inside. In {c}.', 'calm', 'wet'], ['Do not worry. I once stood under a fish tank.', 'calm', 'wet'], ['The fish watched me for nine years. Best audience I ever had.', 'happy']],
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
const COLOR = { yellow: ['Yellow. That is the weather. Sunny, later sunny.'], pink: ['Pink. That is a red light that likes you.'], blue: ['Blue. When nothing is on, I am blue. People think that I am sad.'], coral: ['Coral. All of 1974 was this colour. Also the sofa.'], jade: ['Jade. That is football, but for rich people.'], violet: ['Violet. I can make that. It takes all my strength.'], opal: ['Opal. Somebody once cleaned me with the wrong cloth. I looked like this. I was beautiful.'] };
return { HELLO, ASK, TELL, ENDS, LIVE, POUR, GIFT: [], COLOR };
})() };
