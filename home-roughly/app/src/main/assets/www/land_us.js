// The extras for the home country: five mysteries, what turns up on the photo channel, and the things people give you.
homeland({
  mysteries: {
    pickle: { title: 'One long, two short', kind: 'ghost', gift: 'us_foghorn',
      hook: `On still nights the old foghorn sounds across the harbor. It was taken down and sold for scrap sixty years ago.`,
      clues: [
        { how: 'look', when: 'night', x: 455, hint: `Somebody walks along the harbor road after dark. Look for wet footprints.`, say: `(Boot prints, wet, smelling of lamp oil. They start at nothing, go as far as a square of old concrete where something heavy was once bolted down, and stop. There is no set going back.)` },
        { how: 'ask', who: 'marn', hint: `Marn has been here the longest. Ask about the foghorn.`, say: `"Old Amos Finch. He nodded off at it once, ten minutes, with a boat still out. He packed and left before it was light. He never heard that they got in. When the horn stopped they could smell the bakery, so they steered for that. Juno's gran was on it."` },
        { how: 'photo', when: 'night', hint: `Take a photo of the harbor at night. See what the camera saw.`, say: `(There is a man in your photo, on the concrete square, in oilskins. He is working a wooden box with a horn on it, with his whole back. He is staring at the water as though he has not blinked for a very long time.)` },
      ],
      end: { title: 'One long, two short', when: 'night', who: { name: 'Amos Finch', job: 'horn keeper', art: 'us_keeper' }, nodes: {
        start: { say: [`(One long, two short. You feel it in your teeth. He does not look round.)`, `Mind the wet. There is one still out.`, `Five aboard. I only shut my eyes.`], opts: [['Which boat is it?', 'boat'], ['How long have you been doing this?', 'long'], ['You look tired', 'tired']] },
        long: { say: [`Since I woke up.`, `(He says it as if that were tonight. There is no shine left on his boots. You can see the harbor lights through his coat.)`], opts: [['Which boat is still out?', 'boat']] },
        tired: { say: [`I have HAD my sleep. I had ten minutes of it, and look.`, `(He nods at the dark. There is nothing out there but more of it.)`], opts: [['Which boat is still out?', 'boat']] },
        boat: { say: [`The Second Helping. She is only small. The skipper, three hands, and a girl of nineteen who went along to see what it was like.`, `They had the fog, and they had me. And I had been up for two nights, and it was warm in the hut, and I sat down.`], opts: [['They got in, Amos', 'in'], ['Let me take a turn on the bellows', 'turn'], ['Did nobody ever tell you?', 'told']] },
        turn: { say: [`(He does not want to. His hands do. It is like pumping up a house. One long, two short.)`, `(He stands next to you with nothing to hold. He keeps looking at his own arms.)`, `You are rushing the second short. ...No. That is good. That is very good.`], opts: [['They got in, Amos', 'in'], ['Did nobody ever tell you?', 'told']] },
        told: { say: [`Tell me what? I did not stop to be told. I saw the clock, and I saw the water, and I went.`, `I could not have stood on that quay in the morning. Not with the mothers there.`], opts: [['There was nobody on the quay. They got in', 'in']] },
        in: { say: [`(The bellows go down by themselves, with one long breath, and do not come up.)`, `You are not to say that to be kind. People say things to be kind.`], opts: [['The horn stopped, and they smelled bread', 'bread'], ['The girl has a grandchild now', 'girl']] },
        bread: { say: [`me: It went quiet. And in the quiet they could smell the bakery, so they steered for that. They came up on the slipway. Nobody even got wet feet.`, `Bread?`, `(He breathes in. Down the hill, somebody has just opened an oven.)`, `...I never noticed that. All this time. I was making such a noise.`], opts: [['Sit down. I will take the watch', 'watch'], ['Sound it one more time: all in', 'allin']] },
        girl: { say: [`me: She learned the way in, that night. She ran the ferry for years. Her grandchild has it now, and still steers by the smell of the bakery.`, `That one? She was sick over the side before they were out of the harbor!`, `(He laughs. It is not a big laugh. It has not been used for some time.)`], opts: [['Sit down. I will take the watch', 'watch'], ['Sound it one more time: all in', 'allin']] },
        watch: { say: [`I could not. Suppose that there was...`, `me: Then I will wake you up.`, `(He looks at you, and at the water, and at the bollard. He sits down on it a bit at a time, like somebody getting into a cold sea.)`, `(He is asleep before you have done the second short. You keep it going until it gets light. When you look round there is only the horn, and a dry patch the shape of a man.)`], end: { life: `Took the watch for a horn keeper, so that he could sleep.`, coins: 45, friend: 'marn' } },
        allin: { say: [`There is a call for that. I have never sounded it. You only sound it when they are all home.`, `(Three long, going up. It goes out over the whole bay, and comes back. Lamps come on. Up the hill, Marn stands at a window, and does not know why.)`, `(Amos Finch takes his hat off to the water. "Morning," he says to it, very politely. And by the time he has said it, it is.)`], end: { life: `Heard the call for "all in". It had been waiting for sixty years.`, coins: 45, friend: 'marn' } } } } },

    dust: { title: 'The woman on the bench', kind: 'traveler', gift: 'us_birdsign',
      hook: `An old woman sits on the bench by the gas pump. Nobody ever sees her arrive. She says that she is waiting for a van.`,
      clues: [
        { how: 'look', when: 'night', x: 430, hint: `Somebody sits by the pump after dark. Look on the ground, under the bench.`, say: `(A coin. It has Flagstaff on it, with all the signs, and a clock tower that is not there. The date is seventy years from now. It has been in somebody's pocket for so long that it is nearly smooth.)` },
        { how: 'ask', who: 'odell', hint: `Odell has had all eleven signs open. Ask what is inside them.`, say: `"Nobody saw them go up. One every few years, overnight. The parts are better than anything you can buy. And inside every single one, where nobody would look, somebody has scratched a small bird, and an arrow. They all point at where you park."` },
        { how: 'photo', when: 'dusk', hint: `Photograph the town in the evening. Look at the bench.`, say: `(There is an old woman in your photo who was not there when you took it. She is looking straight at you, and holding something up: a photograph, gone soft with age. You need a magnifying glass to be sure. It is this photograph.)` },
      ],
      end: { title: 'It is another ten minutes', when: 'night', who: { name: 'Miss Alberta', job: 'early, as usual', look: { hair: '#f1ede4', shirt: '#3f7f8c', hat: null, long: 1, skin: '#8f5a3f', glasses: 1, scarf: '#f2b632' } }, nodes: {
        start: { say: [`You are right on time. You always are. Sit down, it is another ten minutes.`, `(She has a flask, and three cups. She has put them out in a row.)`], opts: [['Ten minutes until what?', 'what'], ['It was you. The signs', 'signs'], ['Do I know you?', 'know']] },
        know: { say: [`Not yet. You are always so nice about that.`, `(She moves up, to make room. There was plenty of room.)`], opts: [['You put up the signs', 'signs']] },
        what: { say: [`Until you do something that you will not think twice about.`, `I have thought about it more than twice. I have thought about it for seventy-one years.`], opts: [['You put up the signs', 'signs']] },
        signs: { say: [`All eleven. One for each time that I came back. The first time, I stood out there on the road, and I thought: what if they are tired, and it is dark, and they just drive past?`, `So I put up a light. And then I went home, and I worried that it was not enough.`], opts: [['Came back to when?', 'when'], ['You could have said hello', 'shy']] },
        shy: { say: [`I got as far as that cactus. Twice. What do you say? "You will not remember this, because you have not done it yet."`], opts: [['Done what?', 'when']] },
        when: { say: [`Tonight. It is my favorite. I have seen the comet come back, and I have seen them open the bridge to the islands. And I always end up at a gas pump, on a weekday.`, `Hush, now. Here I come.`], opts: [['Look where she is looking', 'child']] },
        child: { say: [`(A girl of about eight is coming down the road with a school bag on. She sits at the far end of the bench and looks straight ahead, the way you do when you are not crying.)`, `("Is this where the bus goes from?" she says. There is no bus until Thursday.)`, `(Beside you, the old woman has stopped breathing.)`], opts: [['Ask her where she is headed', 'where'], ['Pass her the third cup', 'cup']] },
        where: { say: [`("Away," says the girl. "I have a sandwich.")`, `me: I went away once. I did not even have a sandwich.`, `(She thinks about that. The old woman's lips are moving. She knows all of the words.)`], opts: [['I will sit here with you, then', 'sit'], ['Tell her what leaving was like', 'leave']] },
        cup: { say: [`(She takes it in both hands. It is soup. It is too hot, and she drinks it anyway. Nobody says anything. The signs buzz.)`, `("Nobody will even be looking for me," she says, into the cup.)`], opts: [['I will sit here until somebody is', 'sit'], ['Tell her what leaving was like', 'leave']] },
        sit: { say: [`("What if it takes all night?")`, `me: Then it takes all night. I have nowhere to be on Wednesday.`, `("Okay," says the girl. A while later there is a head against your arm. It weighs about as much as a coat.)`], opts: [['Do not move your arm', 'lights']] },
        leave: { say: [`me: I was scared all the way down the stairs. And then it was raining, and I was still me.`, `("Is it good? Where you went?")`, `me: It is. But I said goodbye first. I think that was the important bit.`, `(The girl looks at her school bag for a long time. Then she leans on you, as if you were a wall.)`], opts: [['Be a wall', 'lights']] },
        lights: { say: [`(Close to dawn there are headlights, going much too fast. A man in slippers is out of the truck before it has stopped. "BIRDIE!" he is shouting. "BIRDIE!")`, `(She is running. Then she stops, halfway, and turns round. "I do not know your name," she says to you.)`], opts: [['Tell her your name', 'told'], ['"Just somebody with a van"', 'just']] },
        told: { say: [`me: {name}.`, `("{name}," says the girl, to try it out. Then she disappears into a very large hug.)`, `So THAT is what it was. I was so upset that I forgot it. Seventy-one years! I have been calling you "the Van".`, `(She pats your hand, and hers is warm, and then it is not there. On the bench is a very small neon bird, still buzzing. It is the twelfth.)`], end: { life: `Sat up all night with a girl called Birdie. She came back to say thank you.`, coins: 50, friend: 'odell' } },
        just: { say: [`("Okay, Somebody," says the girl. Then she disappears into a very large hug.)`, `Eleven times I have sat here, and I could always have asked you. Do you know, I never do? I like to have something left to wonder about.`, `Thank you for tonight, Somebody. It turned out to be a very long life. I liked nearly all of it.`, `(There are three cups on the bench, and nobody. Next to them is a very small neon bird, still buzzing. It is the twelfth.)`], end: { life: `Sat up all night with a girl called Birdie. She had a very long life.`, coins: 50, friend: 'odell' } } } } },

    maple: { title: 'Where the winters went', kind: 'place', gift: 'us_colddoor',
      hook: `There is a door in the old orchard wall, with only more orchard behind it. At night somebody knocks on it. From the inside.`,
      clues: [
        { how: 'look', when: 'night', x: 470, hint: `There is a door in the old wall, down the street. Go after dark.`, say: `(The handle is so cold that it burns. Through the keyhole there is only white, and a very small sound, like a great many people being careful not to make one. And then, politely: knock, knock, knock.)` },
        { how: 'ask', who: 'fenna', hint: `Fenna was here when the autumn began. Ask her how it began.`, say: `"The doctor told a woman in this lane that she would not live to see the winter. Forty years ago." She bites off a thread. "So nobody brought it up. And neither did the weather."` },
        { how: 'photo', when: 'night', hint: `Photograph the lane by the old wall, at night.`, say: `(In your photo there is snow on the lane. There is none on the real one. A line of small slipper prints goes up to the door, and comes back again, and goes up, and comes back, so many times that it has worn a path.)` },
      ],
      end: { title: 'Knock, knock, knock', when: 'night', who: { name: 'Behind the door', job: 'waiting to be asked', art: 'us_door' }, nodes: {
        start: { say: [`(Knock, knock, knock.)`, `Is this a bad time? I can come back. I have been coming back for a while.`, `(It is a voice like a street after snow has fallen on it.)`], opts: [['Who is it?', 'who'], ['How long have you been waiting?', 'long']] },
        who: { say: [`Winter. There are forty of me in here. We take it in turns to knock. It is rather a squash.`], opts: [['Why did you stay in there?', 'why']] },
        long: { say: [`Forty years. I was coming over the hill, the way that I always do. And there they all were, out in the lane, and nobody said a word. They only shook their heads at me.`, `So I stepped in here. Just until it was convenient.`], opts: [['Why did they do that?', 'why']] },
        why: { say: [`There was a lady. Hob's Winnie. They said that she would not live to see me. I did not want to be a thing that somebody did not live to see.`, `So I waited. I can wait. It is most of what I do.`], opts: [['Winnie died, nine years ago', 'died'], ['May I come in?', 'in']] },
        died: { say: [`Yes. We heard it go quiet. But nobody came to say that we could come out. It did not seem right to ask.`, `She had thirty-one years more than they gave her, and every one of them was October. I was proud of that. It is the only thing I ever did for anybody, and I did it by NOT coming.`], opts: [['May I come in?', 'in']] },
        in: { say: [`(The door opens as wide as one person. Inside it is night, and snow, the whole orchard deep in it, forty years of it, without a mark. You have never heard such a quiet.)`, `(No. There is one mark. Somebody has lain down by the wall and moved their arms. A snow angel. A small one. And next to it there is another. And another, all the way along.)`], opts: [['Count them', 'count'], ['Who made these?', 'made']] },
        count: { say: [`(Thirty-one. One for every winter. The last is a bit crooked. After that the snow is clean.)`], opts: [['Winnie made these', 'made']] },
        made: { say: [`She found the door in the very first year. She came every December, in her slippers. She lay down and laughed, and then she went home, and told them that she had been out to see to the hens.`, `She knew what they had all done for her. She did not want them to know that she knew. They had gone to such trouble.`], opts: [['Fetch Hob', 'hob'], ['Come out. Just for tonight', 'out']] },
        hob: { say: [`(He comes in his nightshirt and his hat. He stands at the end of the row for so long that it settles on his shoulders.)`, `("Hens," says Hob. "We never HAD any hens.")`, `(Then he gets down, which takes him a while, and lies back in the snow, next to the crooked one, and moves his arms.)`], opts: [['Leave the door open behind you', 'open'], ['Help him up, and shut it gently', 'shut']] },
        open: { say: [`May I? Only the one night?`, `(It comes down the lane on tiptoe. In the morning there is snow on every roof in the lane, and everyone is out in the street with their faces up and their mouths open, like children.)`, `(By noon it has gone, and it is autumn. All but a little, underneath the oldest tree. It is not in anybody's way.)`], end: { life: `Found Winnie's snow angels. Hob made one next to them.`, coins: 50, friend: 'hob' } },
        shut: { say: [`Thank you for coming to tell me. I do not think that I need to go anywhere. I only wanted somebody to say.`, `(All the way home Hob does not speak. At his gate he says, "Thirty-one." And then he says, "The little LIAR," and you have never heard anybody say a word with so much love in it.)`], end: { life: `Found Winnie's snow angels. There were thirty-one of them.`, coins: 50, friend: 'hob' } },
        out: { say: [`Will they mind?`, `me: I think they have been wanting to thank you.`, `(So it snows on the lane until morning, so softly that it does not wake anybody but Hob. You see his lamp go on. Then you see him in the lane, in his nightshirt and his hat.)`, `(There is a line of small slipper prints in the new snow. He follows them up to the wall.)`], end: { life: `Asked the winter in, for one night. It was very careful with everyone.`, coins: 50, friend: 'hob' } } } } },

    fizz: { title: 'The guest in bath two', kind: 'visitor', gift: 'us_yesbead',
      hook: `Somebody has been in bath two for six weeks. They tip in perfect glass beads. Nobody has seen them get out.`,
      clues: [
        { how: 'ask', who: 'bram', hint: `Bram keeps the guest book. Ask who is in bath two.`, say: `"Signed in as A. PERSON. Lovely manners. Thanks the tap. I held out a towel, and a hand came out of the steam and took it. I count fingers, to see who is getting pruned." He folds something. "I have decided that it is not my business. It was not five."` },
        { how: 'look', when: 'dusk', x: 425, hint: `Look at the snow outside the baths, in the evening.`, say: `(Bath slippers have been out here. Two left feet, then two right feet, then two more. They go as far as the spring and stop, very close together, for a long time. Somebody has stood here, listening to it.)` },
        { how: 'photo', when: 'night', hint: `Photograph the spring at night. Look hard at the bubbles.`, say: `(The flash has caught every bubble in the spring. They ought to be scattered about. They are not. They are in rows, short ones and long ones, with gaps in between, all the way down. It looks like a page.)` },
      ],
      end: { title: 'Good evening, I am a person', when: 'night', who: { name: 'A. Person', job: 'guest, bath two', art: 'us_guest' }, nodes: {
        start: { say: [`Good evening. I am a person. I am here for the hot water, as a person would be.`, `(Three robes, one on top of another. Six slippers. Where there would be a face, there is something like a lamp, seen through a glass of water.)`], opts: [['Good evening. So am I', 'too'], ['What are you listening to?', 'listen']] },
        too: { say: [`Are you? It is such hard WORK! The KNEES!`, `(The lamp goes a very relieved sort of yellow.)`], opts: [['Is that the spring you are listening to?', 'listen']] },
        listen: { say: [`Yes. It is talking. It has been talking for nine thousand years. Do you not hear it? Pop. Pop pop. Pop.`, `It is our language. We do not know how. But it is very clear. It only ever says one thing.`], opts: [['What does it say?', 'what']] },
        what: { say: [`"Is anybody there?"`, `Over and over, all day and all night. We heard it at home, and we all stopped what we were doing. We thought: how lonely that is. And how patient. Somebody must go.`, `I was the nearest. It took three hundred years.`], opts: [['You came all that way to answer?', 'answer'], ['It is only bubbles', 'bubbles']] },
        answer: { say: [`They gave me one word to bring. I practiced it the whole way. It is "yes".`, `(The lamp goes down a little.)`, `But I have been here for six weeks, saying yes to a rock. And it only asks me again.`], opts: [['It cannot hear you. It is only bubbles', 'bubbles'], ['Say it to me instead', 'me']] },
        bubbles: { say: [`(It is quiet. The slippers all turn in, one after another.)`, `Only bubbles. Then nobody asked?`, `Three hundred years. I shall have to put that in the report. "Nobody asked."`], opts: [['Somebody asked. We ask it all the time', 'all'], ['Nobody asked, and you came anyway', 'anyway']] },
        all: { say: [`me: I used to ask it at my desk. Not out loud. Bram asks it, I think, when he folds the towels.`, `(The lamp comes up slowly, one color at a time.)`, `So the rock was only passing it on?`], opts: [['Something like that', 'word']] },
        anyway: { say: [`(It turns this over. You can see it turning, a small light going round and round.)`, `We have no word for that. For when nobody asked you, and you come anyway. Do you?`, `me: Visiting.`, `Visiting! Oh, I am going to put THAT in the report.`], opts: [['Did you still want to use your word?', 'word']] },
        me: { say: [`To you? But you did not...`, `(It leans in and looks at you, with all of its light. It smells of snow and pennies.)`, `Oh. You do. You do it, too. It is really quite loud, once you know what to listen for.`], opts: [['I did not know that anybody could hear', 'word']] },
        word: { say: [`I would like to do it properly. I have come a long way. Would you ask me? Out loud?`], opts: [['"Is anybody there?"', 'yes'], ['Fetch Bram, and let him ask', 'bram']] },
        yes: { say: [`(It feels foolish for about half a second. And then it feels like standing at the top of the stairs, in the dark, when you were small, and calling down.)`, `Yes.`, `(That is all. It is a very small word. It has three hundred years of practice in it.)`, `(In the morning bath two is empty, and the robes are folded. There is a glass bead on top. If you hold it up to your ear, it is still saying it.)`], end: { life: `Asked if anybody was there. Somebody was.`, coins: 55, friend: 'bram' } },
        bram: { say: [`(Bram comes, with a towel. He listens to it all. Then he clears his throat. "Is anybody there?" he says, to the steam, like a man who has said it to the steam before.)`, `Yes.`, `("Ah," says Bram, after a while. "Good." And he sits down on the edge of the bath, and the two of them stay there until it gets light, not saying another thing.)`, `(It leaves you a glass bead. If you hold it up to your ear, it is still saying it.)`], end: { life: `Bram asked the steam a question. This time the steam said yes.`, coins: 55, friend: 'bram' } } } } },

    far: { title: 'One too many', kind: 'unnamed', gift: 'us_keptchair',
      hook: `Whenever people at the canyon sit down together and count, there is one more than there ought to be. Nobody minds. Nobody can say who.`,
      clues: [
        { how: 'ask', who: 'tam', hint: `Tam sets the table up at the dome. Ask about the cups.`, say: `"I put out three. There is Wick, and there is me." Tam looks at the third cup. "I have washed that one up every night for years. It is always warm. I never thought about it until you asked." They put it back on the table. "It would feel rude to stop."` },
        { how: 'ask', who: 'wick', hint: `Wick counts everything. Ask about the last meteor night.`, say: `"Nineteen of us, on the hill. I counted, for the blankets. I have the list, and there are eighteen names on it. I did not write down 'ghost'. It was not like that. It was as if somebody were saving a seat."` },
        { how: 'look', when: 'dusk', x: 500, hint: `There is a bench where the road ends. Go in the evening, and sit by it.`, say: `(The lavender has grown up all around the bench, except in one place, where it leans to one side, as it would for somebody's knees. The wood is warm there. The bench does not face the view. It faces the road in.)` },
      ],
      end: { title: 'The end of the road', when: 'dusk', who: { name: 'Nobody can say', job: 'sitting where the road ends', art: 'us_place' }, nodes: {
        start: { say: [`(You count the people on the bench. There is you. You count again. Two.)`, `(It is about the size of a person. The evening goes through it a little more slowly than it goes through everything else.)`, `Oh, good. You are early. No. You are just when you are.`], opts: [['What are you?', 'what'], ['Were you waiting for me?', 'wait']] },
        what: { say: [`People try words. "Draft." "Memory." One lady said "Sunday", and that was quite close.`, `There is not one. I have looked. I fall down the gap between two others.`], opts: [['Then what do you do?', 'do']] },
        wait: { say: [`Not waiting. When you wait, you want something. I was only here.`], opts: [['And what do you do here?', 'do']] },
        do: { say: [`When somebody goes away, they leave a place. At a table. On a stair. And it starts to close, you know. Places do. Everybody shuffles up a bit. They mean no harm by it.`, `So I sit in it. That is all. I keep it open, so that if they come back, there is somewhere to come back TO.`], opts: [['Did you keep one for Tam?', 'tam'], ['Is there one for me?', 'mine']] },
        tam: { say: [`A crate, a ladder, a bath, and one half of a gate. Nine years. I have never had to hold any so hard.`, `They were all so cross. And not one of them ever sat in it.`], opts: [['Is there one for me?', 'mine']] },
        mine: { say: [`At your mother's table. The chair next to the radiator. She puts the mail on it, so that it will not look empty. I do not mind the mail.`, `There was one at a desk, too. But that one closed up behind you like water. I do not think that it was ever yours.`], opts: [['Does Mum know that you are there?', 'mum'], ['Then whose place is this one?', 'here']] },
        mum: { say: [`Some evenings she puts out one plate too many. And she laughs at herself, and puts it back.`, `I always think, oh, leave it. It looks so nice.`], opts: [['And this one, here? Whose is it?', 'here']] },
        here: { say: [`This is an odd one. Nobody left it. It was here when I came, at the end of the last road, facing the wrong way, and it did not have anybody's shape.`, `I thought, somebody is going to want that. So I sat down. I have been keeping it warm for years and years. And then there you were, coming up the hill in second gear.`], opts: [['It is mine?', 'yours']] },
        yours: { say: [`If you like. I can get up.`, `(It is not much of a bench. You can see every road that you took to get here.)`], opts: [['Sit down in it', 'sit'], ['Keep it for me. I am not done yet', 'keep']] },
        sit: { say: [`(It gets up. You move over, about a foot, and you fit. The lavender leans against your knee. It has been expecting a knee.)`, `There. So that is what it looks like. I never get to stay and see.`, `(You count. One. It is the right number. After a while Tam comes down the path with two cups, as though somebody had mentioned it.)`], end: { life: `There was a place at the end of the road. I sat down in it.`, coins: 60, friend: 'tam' } },
        keep: { say: [`Good. I did hope so. I am better at this than I would be at anything else.`, `me: What if I am gone a long time?`, `Then it will be very warm.`, `(You look back once, from the bend. The bench is empty, the way that a chair is empty when there is a coat on it, and somebody has only gone to put the kettle on.)`], end: { life: `Somebody is keeping my place, at the end of the road.`, coins: 60, friend: 'tam' } } } } },
  },

  captions: {
    pickle: ['The fog lifted for nine seconds. I got four of them.', 'Everything here smells of vinegar and bread. I have stopped noticing. I miss noticing.', 'A gull looked at my lunch. This is a photo of where my lunch was.', 'There is always one lamp on, up the hill. You could steer by it.', 'Woke up to the sea. I had been worried that it might not be there.', 'The boats go out. The boats come back. I could watch that for a living.'],
    dust: ['Eleven signs, and every one of them is buzzing in a different key.', 'I waited an hour for a tumbleweed. It came past twice. Show-off.', 'The pink is real. I have not touched the pink.', 'The ladder is moving. There is a man on it. He is fine.', 'You can see tomorrow coming from here. It takes ages.', 'Somebody left a light on for no reason. I drove toward it.'],
    maple: ['It has been October in Hob\'s lane for forty years. Nobody is tired of it.', 'I found a leaf. I know. But look at it.', 'The whole town smells of pancakes. I came for an hour. That was Tuesday.', 'Somebody has knitted a hat for the mailbox.', 'The oldest tree in the wood. You can lean on her. She does not mind.', 'Bread at four in the morning, on the step, with the mist. That is the photo.'],
    fizz: ['My camera has steamed up. So have I.', 'Hair: frozen. Feet: boiling. Would recommend.', 'You can drink the mountain. It tickles.', 'I asked for a towel and got the best minute of my week.', 'Snow on the roof, soda in the pipes, nobody in a hurry.', 'The mountain hummed all night. I think it only knows the one song.'],
    far: ['The last town on the map. After this, the paper is just blue.', 'No filter. That is only what the sky does here when it thinks it is alone.', 'Three windmills and one very serious cat.', 'You can see every road I took to get here. They look so easy, from above.', 'Everybody goes quiet at the same minute. Then somebody says, "There."', 'I turned the headlights off. It took a while. Then there were all of them.'],
  },

  comments: ['Is that a pickle barrel or a small house? I would live in either.', 'Dana here. I showed this to my fern.', 'I have been to that town! My sandwich has not been seen since.', 'You can almost smell it. I mean that kindly.', 'Showed this to my mother. She has gone very quiet and started packing.', 'My bus is late and now I do not mind.', 'Who is the person in the background, and are they all right?', 'I used to get letters from that van.', 'Zoomed in on the cat. The cat was zoomed in on me.', 'This is my lunch break every day. Please do not stop.', 'It is your mother. Where is your COAT.', 'Printed this out and put it over the photocopier. Nobody has said anything.', 'I drove past there once, and never stopped. I think I will go back.', 'I like that you left the thumb in.'],

  feed: [
    ['marn', 'New jars in. The old jars are also in. They are getting along.'], ['marn', 'Whoever told me the one about the duck and the pharmacy: come back. You did not finish.'],
    ['tilly', 'Fog today. Painted it. Fog moved. Painted that.'], ['tilly', 'If you see a gull with a small landscape under its wing, please do not chase it. It is only going to want to talk about the frame.'],
    ['juno', 'The 6:10 will leave at 6:14, because somebody is running, and she has nearly made it.'], ['juno', 'Crossed the bay. Turned round. It looks completely different from that side, every single time.'],
    ['odell', 'The E is out on the motel again. It says MOT L. Two people have asked me what a motl is. I said it was better.'], ['odell', 'Found: one very good sign, lying face down by the road. It says THIS WAY UP.'],
    ['rue', 'Somebody asked if their car was "supposed" to do that. I have been thinking about it all day. What is anybody supposed to do?'], ['rue', 'New map, two coins. It has one more gate on it than the last one.'],
    ['ines', 'Tonight: the moon, some trumpets, and what I can see from the window. It is mostly Odell.'], ['ines', 'To whoever rang at ten past two and did not say anything: it was a good one. Same time next week.'],
    ['fenna', 'Whoever left a bag of buttons on my gate: thank you. The gate says thank you, too. It hardly ever gets anything.'], ['fenna', 'I do not do "cute". The owl on the blue one is not cute. He is tired.'],
    ['hob', 'Batch forty is ready. It would have been ready sooner, but you cannot rush it, and also I was attached to a tree.'], ['hob', 'Tansy says I have to post a picture. This is my thumb. Behind it there is a very nice picture.'],
    ['mateo', 'Good night, everybody. The bread is on the side.'], ['mateo', 'Gerald has doubled in size, and has opinions. Come early.'],
    ['bram', 'Lost, in bath one: a ring. Found, in bath one: a ring, and the nerve to say so.'], ['bram', 'To the guest who asked if we have "anything less wet": we have a bench.'],
    ['pia', 'NEW! It tastes like finding money in an old coat! It costs exactly as much as you find!'], ['pia', 'Batch nine has been seen on the roof. DO NOT CLAP. It thinks that is about it.'],
    ['tam', 'Clear tonight. You can see all of the roads. Somebody down there still has their lights on. Good.'], ['tam', 'Put the kettle on for two. There were three cups out. There generally are.'],
    ['wick', 'Correction: the object I reported on Monday was a moth. It was a very good moth.'], ['wick', 'If you are up at nine, look above the windmill, a little to the left. She is not very big. That is all.'],
  ],

  decor: {
    us_foghorn: { name: "Keeper's foghorn", w: 3, h: 2, layer: 'floor', music: 2, odd: 1, keep: 1 }, us_birdsign: { name: 'The twelfth sign', w: 3, h: 2, layer: 'wall', view: 2, odd: 2, keep: 1 },
    us_colddoor: { name: 'Small cold door', w: 2, h: 3, layer: 'floor', odd: 3, view: 1, keep: 1 }, us_yesbead: { name: 'Bead that says yes', w: 2, h: 2, layer: 'floor', cozy: 2, music: 1, keep: 1 },
    us_keptchair: { name: 'The kept chair', w: 2, h: 3, layer: 'floor', cozy: 4, keep: 1 }, us_smallad: { name: 'The small ad, framed', w: 2, h: 2, layer: 'wall', cozy: 2, keep: 1 },
    us_ninetyone: { name: 'Number ninety-one', w: 3, h: 2, layer: 'wall', view: 3, keep: 1 }, us_backsoon: { name: 'Back soon flag', w: 3, h: 2, layer: 'wall', view: 1, cozy: 1, keep: 1 },
    us_spareo: { name: 'A spare O', w: 2, h: 2, layer: 'wall', odd: 1, view: 2, keep: 1 }, us_ruemap: { name: "Rue's map, so far", w: 3, h: 2, layer: 'wall', view: 2, cozy: 1, keep: 1 },
    us_onair: { name: 'Old studio light', w: 3, h: 1, layer: 'wall', music: 3, keep: 1 }, us_sampler: { name: 'A bit of everybody', w: 3, h: 3, layer: 'wall', cozy: 4, keep: 1 },
    us_firstjar: { name: "Tansy's first jar", w: 1, h: 2, layer: 'floor', cozy: 2, view: 1, keep: 1 }, us_goggles: { name: "Rafa's goggles", w: 2, h: 2, layer: 'wall', odd: 1, cozy: 1, keep: 1 },
    us_robe: { name: "Next guest's robe", w: 2, h: 3, layer: 'wall', cozy: 3, keep: 1 }, us_snowbottle: { name: 'Bottle of opening day', w: 1, h: 2, layer: 'floor', odd: 1, view: 2, keep: 1 },
    us_postcap: { name: "Tam's post cap", w: 2, h: 2, layer: 'wall', store: 2, cozy: 1, keep: 1 }, us_kitchenlens: { name: 'Kitchen window lens', w: 2, h: 3, layer: 'wall', view: 3, keep: 1 },
  },

  draw: {
    us_foghorn(x, y) { // a pump box, its handle, and a brass horn
      R('#5a3c30', x + 15, y, 8, 2); R(INK, x + 18, y + 2, 2, 4); R('#8d95a8', x + 18, y + 1, 2, 5);
      box('#8a4a3a', x + 12, y + 5, 12, 10, '#b8705a'); for (let j = 0; j < 3; j++) R('#6a342a', x + 13, y + 7 + j * 2, 10, 1); R('#d9a83a', x + 13, y + 13, 10, 1);
      R(INK, x + 13, y + 15, 2, 1); R(INK, x + 21, y + 15, 2, 1);
      for (let i = 0; i < 12; i++) { const h = i > 8 ? 2 : Math.round(6 - i * .55); R(INK, x + i, y + 8 - h, 1, h * 2 + 1); R(i % 4 == 3 ? '#b98a2a' : '#e0b04a', x + i, y + 9 - h, 1, h * 2 - 1); if (h > 2) R('#ffe9a0', x + i, y + 9 - h, 1, 1); }
      R('#5a3a1a', x + 1, y + 4, 1, 9);
    },
    us_birdsign(x, y, t) { // a neon bird, looking back over its shoulder
      rbox('#33294a', x, y, 24, 16, 2); const on = t % 97 > 4, a = on ? '#ffd84a' : '#7a6a3a', b = on ? '#ff7fa8' : '#7a4058', c = on ? '#6fe0e0' : '#3f6a72';
      [[6, 3, 4, 1], [5, 4, 1, 3], [10, 4, 1, 2], [6, 7, 1, 2], [7, 9, 1, 2], [8, 11, 6, 1], [11, 6, 5, 1], [16, 7, 1, 2], [14, 10, 2, 1]].forEach(r => R(a, x + r[0], y + r[1], r[2], r[3]));
      [[17, 6, 2, 1], [19, 5, 2, 1], [17, 9, 3, 1]].forEach(r => R(a, x + r[0], y + r[1], r[2], r[3]));
      R(b, x + 3, y + 5, 2, 1); R(b, x + 8, y + 5); [[10, 8, 3, 1], [13, 9, 1, 1]].forEach(r => R(b, x + r[0], y + r[1], r[2], r[3])); R(c, x + 4, y + 13, 16, 1); R(a, x + 9, y + 12); R(a, x + 12, y + 12);
    },
    us_colddoor(x, y, t) { // light round the edges, and a drift on the step
      const k = t % 150, j = (k < 3 || k > 9 && k < 12 || k > 18 && k < 21) ? 1 : 0;
      rbox('#7f8496', x, y, 16, 23, 2); R('#a4a9b8', x + 1, y + 5, 2, 3); R('#a4a9b8', x + 13, y + 11, 2, 3); R('#646a7e', x + 1, y + 12, 2, 1); R('#646a7e', x + 13, y + 7, 2, 1);
      R('#dff2ff', x + 3, y + 2, 10, 20); R('#8a5a3c', x + 4 + j, y + 3, 8, 18); R('#a8744f', x + 4 + j, y + 3, 1, 18); R('#6a4230', x + 6 + j, y + 3, 1, 18); R('#6a4230', x + 9 + j, y + 3, 1, 18); R('#4d5266', x + 4 + j, y + 6, 8, 1); R('#4d5266', x + 4 + j, y + 17, 8, 1); R('#f2d37a', x + 10 + j, y + 12, 1, 2);
      R('#ffffff', x + 1, y + 21, 14, 2); R('#ffffff', x + 3, y + 20, 7, 1); R('#cfe2f4', x, y + 23, 16, 1);
      for (let i = 0; i < 3; i++) R('#ffffff', x + 2 + (hash(i) * 12 + Math.sin(t / 14 + i) * 2 + 12) % 12, y + 14 + (t / 12 + i * 3) % 8);
    },
    us_yesbead(x, y, t) { // a glass bead on a folded towel
      rbox('#f3ece0', x, y + 12, 16, 4, 1); R('#5fa8b0', x + 11, y + 13, 2, 2); R('#d9cdb9', x + 1, y + 14, 14, 1);
      const p = t % 80 < 12 ? 2 : t % 80 < 20 ? 1 : 0; disc(INK, x + 7, y + 6, 6); disc(['#7fb8d8', '#a9d8c8', '#ffe6a0'][p], x + 7, y + 6, 5); disc(['#a8d4e8', '#d4f0d0', '#fff6d0'][p], x + 6, y + 5, 3); R('#ffffff', x + 4, y + 3, 2, 1); R('#ffffff', x + 4, y + 4); R(['#d8b0e8', '#ffd0a0', '#ffffff'][p], x + 9, y + 8, 2, 2);
    },
    us_keptchair(x, y, t) { // somebody has only gone to put the kettle on
      [1, 13].forEach(a => { R(INK, x + a - 1, y, 4, 24); R('#a8743f', x + a, y + 1, 2, 22); }); R(INK, x + 3, y + 1, 10, 4); R('#c08a50', x + 3, y + 2, 10, 2);
      R('#8f7fc4', x + 3, y + 2, 6, 11); R('#b4a4e4', x + 3, y + 2, 6, 1); R('#f2d37a', x + 3, y + 5, 6, 1); R('#f2d37a', x + 3, y + 9, 6, 1); [3, 5, 7].forEach(a => R('#b4a4e4', x + a, y + 12, 1, 1)); R(INK, x + 9, y + 3, 1, 10);
      rbox('#c08a50', x, y + 13, 16, 4, 1); R('#e0b070', x + 1, y + 14, 14, 1); R(INK, x + 3, y + 20, 10, 1);
      rbox('#fff3dc', x + 10, y + 10, 4, 4, 1); const q = Math.floor(t / 10) % 3; R('#ffffff', x + 11 + q % 2, y + 7 - q, 1, 2);
    },
    us_smallad(x, y) { // one line, circled
      box('#8a5a36', x, y, 16, 16, '#b57f50'); R('#efe6cc', x + 2, y + 2, 12, 12); R('#6a6258', x + 3, y + 3, 10, 1); [[3, 5, 4], [3, 7, 4], [9, 5, 4], [3, 11, 4], [9, 12, 4], [3, 13, 3]].forEach(([a, b, w]) => R('#a89f8c', x + a, y + b, w, 1)); R('#cf4a3f', x + 7, y + 7, 6, 1); R('#cf4a3f', x + 7, y + 10, 6, 1); R('#cf4a3f', x + 6, y + 8, 1, 2); R('#cf4a3f', x + 13, y + 8, 1, 2); R('#4a4440', x + 8, y + 8, 4, 1); R('#4a4440', x + 8, y + 9, 3, 1);
    },
    us_ninetyone(x, y) { // Tilly, and behind her, finally, the harbor
      box('#c79a3f', x, y, 24, 16, '#f0cf7a'); R('#c3ced2', x + 2, y + 2, 20, 12); R('#a9bac2', x + 2, y + 5, 20, 2); R('#7f9ca6', x + 14, y + 4, 8, 3); R('#5f8a94', x + 2, y + 8, 20, 6); R('#86b8a4', x + 2, y + 8, 20, 1); R('#8fb0ae', x + 14, y + 11, 6, 1);
      R('#e9e0c8', x + 17, y + 5, 2, 2); R('#cf5743', x + 17, y + 4, 2, 1); R('#5a4038', x + 17, y + 9, 4, 1); R('#fdf6ea', x + 18, y + 7, 1, 2);
      R('#cf6a3c', x + 4, y + 3, 7, 10); R('#e58a58', x + 5, y + 3, 4, 1); R('#eab98f', x + 6, y + 5, 4, 5); R('#5fa8b0', x + 6, y + 5, 2, 1); R('#33223a', x + 7, y + 6); R('#33223a', x + 9, y + 6); R('#c95a4a', x + 7, y + 8, 2, 1); R('#e9e3d2', x + 4, y + 11, 8, 3); R('#cf5743', x + 5, y + 10, 5, 1);
    },
    us_backsoon(x, y, t) { // a signal flag on its bit of rope
      R('#c9a468', x + 1, y, 1, 16); R(INK, x, y + 1, 3, 1); R(INK, x, y + 14, 3, 1);
      for (let i = 0; i < 20; i++) { const s = Math.round(Math.sin(i / 3.4 - t / 9) * (i / 14)), n = i > 15 ? i - 15 : 0; [[2, 6], [8, 6]].forEach(([b, h], r) => { const top = y + b + s + (r ? n : 0), hh = h - n; if (hh > 0) { R(INK, x + 3 + i, top - (r ? 0 : 1), 1, hh + 1); R((i < 8) == !r ? '#f2c23a' : '#3f6fa8', x + 3 + i, top, 1, hh); } }); }
    },
    us_spareo(x, y, t) { // he was excited
      const f = Math.floor(t / 6) % 3, on = (a, b, rx, ry) => ((a - 7.5) / rx) ** 2 + ((b - 7.5) / ry) ** 2 <= 1;
      for (let b = 0; b < 16; b++) for (let a = 1; a < 15; a++) if (on(a, b, 6.6, 7.6) && !on(a, b, 2.1, 3.1)) R(!on(a, b, 5.8, 6.8) || on(a, b, 2.9, 3.9) ? INK : a < 6 && b < 6 ? '#ff8aa8' : '#e0507c', x + a, y + b, 1, 1);
      for (let i = 0; i < 12; i++) { const a = i / 12 * 6.283; R(i % 3 == f ? '#fffbe0' : '#ffc0d0', x + 7.5 + Math.cos(a) * 4.4 | 0, y + 7.5 + Math.sin(a) * 5.4 | 0, 1, 1); }
    },
    us_ruemap(x, y) { // crowded in the middle, and a great deal of clean white paper
      R(INK, x, y + 1, 24, 14); R('#f6ecd0', x + 1, y + 2, 22, 12); R('#e2d2a8', x + 1, y + 13, 22, 1); [[1, 1], [22, 1]].forEach(([a, b]) => R('#cf5743', x + a, y + b, 2, 2));
      R('#b5653f', x + 2, y + 9, 11, 1); R('#b5653f', x + 6, y + 4, 1, 9); R('#b5653f', x + 3, y + 5, 7, 1); [[3, 3], [8, 3], [4, 7], [9, 7], [3, 11], [8, 11], [10, 4]].forEach(([a, b], i) => R(['#5f7a4a', '#4d7f98', '#cf5743'][i % 3], x + a, y + b, 2, 1));
      for (let j = 0; j < 9; j++) R('#8a6a58', x + 13 + (j % 4 > 1 ? 1 : 0), y + 3 + j, 1, 1); R('#b5653f', x + 14, y + 9, 3, 1); R('#5a4038', x + 17, y + 7, 1, 3); R('#5a4038', x + 20, y + 7, 1, 3); R('#5a4038', x + 17, y + 8, 4, 1); R('#33223a', x + 18, y + 11, 2, 1); R('#33223a', x + 18, y + 12);
    },
    us_onair(x, y, t) { // it only hums a bit
      rbox('#3a3444', x, y, 24, 8, 1); const on = t % 130 > 3; R(on ? '#d8302f' : '#7a2f33', x + 1, y + 1, 22, 6); const c = on ? '#fff3d8' : '#a8686a';
      ['### #  #  ### # ##.', '# # ## #  # # # # #', '# # # ##  ### # ## ', '### #  #  # # # # #'].forEach((l, j) => [...l].forEach((h, i) => { if (h == '#') R(c, x + 3 + i, y + 2 + j, 1, 1); }));
    },
    us_sampler(x, y) { // one patch from every stop, and one gray one
      R('#5a3c30', x, y + 1, 24, 2); R('#a8743f', x, y + 1, 24, 1); R('#f2b632', x, y); R('#f2b632', x + 23, y); R(INK, x + 1, y + 3, 22, 21); R('#f3ead6', x + 2, y + 3, 20, 20);
      const P = ['#e88fa8', '#5fa8b0', '#e08a34', '#f2d37a', '#4d6fa0', '#8a9098', '#7fa35a', '#b56592', '#c9563c']; P.forEach((c, i) => { const a = x + 3 + i % 3 * 6, b = y + 4 + Math.floor(i / 3) * 6; R(c, a, b, 6, 6); const d = mix(c, i % 2 ? '#ffffff' : INK, .3); if (i == 4) { R('#2f4a78', a + 1, b + 1, 4, 4); R('#7f9ed0', a + 2, b + 2, 2, 2); } else if (i % 3 == 0) { R(d, a + 2, b, 1, 6); R(d, a + 4, b, 1, 6); } else if (i % 3 == 1) { R(d, a + 1, b + 1, 2, 2); R(d, a + 3, b + 3, 2, 2); } else { R(d, a, b + 2, 6, 1); R(d, a + 2, b, 1, 6); } });
      for (let i = 0; i < 9; i++) R('#fffbe8', x + 4 + i * 2, y + 10); for (let i = 0; i < 9; i++) R('#fffbe8', x + 4 + i * 2, y + 16); R('#f2b632', x + 19, y + 20, 2, 2);
    },
    us_firstjar(x, y, t) { // amber, with the sun in it
      rbox('#c9702a', x, y + 4, 8, 12, 2); R('#e8993f', x + 2, y + 6, 4, 8); R(t % 60 < 30 ? '#ffd27a' : '#ffe6a8', x + 2, y + 6, 1, 6); R('#fff6e0', x + 2, y + 10, 5, 3); R('#cf5743', x + 3, y + 11, 3, 1); rbox('#cf5743', x, y + 1, 8, 4, 1); R('#fff3dc', x + 2, y + 2); R('#fff3dc', x + 5, y + 2); R('#fff3dc', x + 1, y + 5, 6, 1);
    },
    us_goggles(x, y) { // on a nail, with a bit of June still in them
      R(INK, x + 7, y, 2, 3); R('#d9dce6', x + 7, y + 1, 2, 1); for (let i = 0; i < 6; i++) { R('#6a4230', x + 6 - i, y + 2 + i, 2, 2); R('#6a4230', x + 8 + i, y + 2 + i, 2, 2); }
      [3, 12].forEach(a => { disc(INK, x + a, y + 10, 4); disc('#a8743f', x + a, y + 10, 3); disc('#8fd0e0', x + a, y + 10, 2); R('#ffffff', x + a - 1, y + 9, 1, 1); R('#5f9ab0', x + a + 1, y + 11, 1, 1); }); R(INK, x + 7, y + 9, 2, 3); R('#d9a83a', x + 7, y + 10, 2, 1);
    },
    us_robe(x, y) { // on the hook, for whoever comes next
      R('#8a5a36', x + 3, y, 10, 2); R('#d9a83a', x + 7, y + 1, 2, 3); rbox('#f6f0e4', x + 2, y + 3, 12, 20, 3); rbox('#f6f0e4', x, y + 5, 5, 12, 2); rbox('#f6f0e4', x + 11, y + 5, 5, 12, 2); R('#f6f0e4', x + 4, y + 5, 8, 10);
      for (let i = 0; i < 5; i++) { R('#5fa8b0', x + 4 + Math.floor(i / 2), y + 4 + i * 2, 1, 2); R('#5fa8b0', x + 11 - Math.floor(i / 2), y + 4 + i * 2, 1, 2); } R('#5fa8b0', x + 3, y + 13, 10, 2); R('#3f8a94', x + 6, y + 13, 2, 7); R('#d9cfbc', x + 8, y + 15, 1, 7); R('#5fa8b0', x + 1, y + 14, 3, 1); R('#5fa8b0', x + 12, y + 14, 3, 1);
    },
    us_snowbottle(x, y, t) { // it tastes like snow
      R(INK, x + 2, y, 4, 7); R('#cfe6f2', x + 3, y + 2, 2, 5); R('#c9a468', x + 3, y, 2, 2); rbox('#a8d0ea', x, y + 5, 8, 11, 2); R('#dff0fa', x + 1, y + 13, 6, 2); R('#ffffff', x + 2, y + 12, 3, 1); R('#ffffff', x + 1, y + 7, 1, 4); for (let i = 0; i < 4; i++) R('#ffffff', x + 2 + Math.floor(hash(i) * 5), y + 7 + (hash(i + 5) * 6 + t / 12) % 6);
    },
    us_postcap(x, y) { // their ears are free now
      R('#5a3c30', x + 1, y, 14, 2); R('#d9a83a', x + 7, y + 1, 2, 3); rbox('#3f5288', x + 1, y + 3, 14, 8, 3); R('#5a70a8', x + 3, y + 4, 9, 1); R('#2f3c68', x + 1, y + 9, 14, 2); R('#cf5743', x + 2, y + 8, 12, 1); rbox('#26304f', x, y + 11, 13, 3, 1); rbox('#e8b83f', x + 5, y + 5, 5, 4, 1); R('#fff3c0', x + 6, y + 6, 2, 1);
    },
    us_kitchenlens(x, y, t) { // over the sink, facing north, nine o'clock
      box('#f0e6d0', x, y + 1, 16, 22, '#ffffff'); R('#232a58', x + 2, y + 3, 12, 18); [[4, 5], [11, 17], [4, 18], [12, 6], [8, 19]].forEach(([a, b], i) => R((t + i * 30) % 120 < 14 ? '#6a74a8' : '#e8ecff', x + a, y + b));
      disc('#d9a83a', x + 8, y + 12, 5); disc('#3a4684', x + 8, y + 12, 4); for (let i = 0; i < 5; i++) { R(i > 3 ? '#fffbe0' : i > 1 ? '#bfe0ff' : '#7f9ede', x + 5 + i, y + 9 + i, 1, 1); R(i > 2 ? '#bfe0ff' : '#6a86c8', x + 6 + i, y + 9 + i, 1, 1); } R('#ffffff', x + 9, y + 13, 2, 2); R('#ffe9a0', x + 10, y + 14);
      R('#e88f80', x + 1, y + 2, 14, 3); for (let i = 0; i < 7; i++) R(i % 2 ? '#f6b8a8' : '#e88f80', x + 1 + i * 2, y + 5, 2, 1); R('#c9b896', x, y + 22, 16, 1);
    },
  },
  moves: ['us_birdsign', 'us_colddoor', 'us_yesbead', 'us_keptchair', 'us_backsoon', 'us_spareo', 'us_onair', 'us_firstjar', 'us_snowbottle', 'us_kitchenlens'],

  beasts: {
    us_keeper() { // oilskins, sea-colored light, and a horn that has not stopped for sixty years
      const p = '#a9cfd0', q = '#7fa9b4', d = '#557f92', l = '#d8f0e6';
      R(INK, 21, 31, 6, 6); R(INK, 28, 31, 6, 6); R(d, 22, 31, 4, 5); R(d, 29, 31, 4, 5); R(q, 21, 35, 5, 1); R(q, 28, 35, 5, 1);
      for (let j = 0; j < 19; j++) { const w = 5 + j * .24; R(INK, 27 - w - 1, 14 + j, w * 2 + 3, 1); R(p, 27 - w, 14 + j, w * 2 + 1, 1); R(q, 27 + w * .4, 14 + j, w * .6 + 1, 1); } R(d, 26, 17, 1, 15); [19, 23, 27].forEach(j => R(l, 24, j, 1, 1)); R(l, 22, 16, 1, 8);
      rbox('#d8e8dc', 21, 6, 12, 10, 3); R('#33475a', 23, 9, 2, 3); R('#33475a', 27, 9, 2, 3); R('#f4fff8', 23, 9); R('#f4fff8', 27, 9); R('#a8c4c4', 22, 12, 9, 1); R('#eef8f0', 21, 13, 10, 3); R('#eef8f0', 22, 16, 7, 2); R('#7f9aa4', 24, 14, 3, 1);
      rbox(q, 20, 1, 13, 5, 2); R(INK, 17, 5, 19, 3); R(p, 18, 5, 17, 2); R(l, 20, 5, 8, 1);
      rbox('#7a5444', 9, 22, 11, 14, 1); [25, 28, 31].forEach(j => R('#563a34', 10, j, 9, 1)); R('#c99a4a', 10, 34, 9, 1); R(INK, 13, 17, 3, 5); R('#b8c4cc', 14, 17, 1, 5); R('#8a5a3c', 10, 16, 9, 2);
      R(INK, 15, 17, 9, 5); R(p, 16, 18, 8, 3); R('#d8e8dc', 14, 17, 3, 3);
      for (let i = 0; i < 10; i++) { const h = i > 6 ? 2 : 7 - i * .75; R(INK, i, 27 - h, 1, h * 2 + 1); R(i % 4 == 2 ? '#b98a3a' : '#e0b85a', i, 28 - h, 1, h * 2 - 1); } R('#4a3428', 1, 23, 1, 8);
      [[2, 14], [5, 10], [36, 24]].forEach(([a, b]) => R('#d8f0e6', a, b, 2, 1));
    },
    us_door() { // the other side of it is forty winters deep
      rbox('#7f8496', 2, 0, 34, 37, 4); [[3, 6, 5], [30, 4, 5], [2, 16, 4], [31, 19, 4], [3, 27, 5], [30, 30, 5], [12, 1, 7], [22, 1, 6]].forEach(([a, b, w], i) => { R(i % 2 ? '#9a9fb0' : '#6c7186', a + 1, b, w - 1, 3); R('#5c6076', a + 1, b + 3, w, 1); });
      R('#c04a34', 3, 1, 3, 2); R('#e08a34', 6, 3, 3, 2); R('#d9a83a', 30, 1, 3, 2); R('#c04a34', 33, 8, 2, 3); R('#e08a34', 2, 11, 2, 3);
      R(INK, 7, 5, 24, 32); R('#e6f6ff', 8, 6, 22, 30); R('#bfe0f6', 8, 6, 2, 30);
      R(INK, 13, 6, 18, 30); R('#8a5a3c', 14, 7, 16, 29); [18, 22, 26].forEach(a => R('#6a4230', a, 7, 1, 29)); R('#a8744f', 14, 7, 1, 29); [10, 30].forEach(j => { R('#454a60', 15, j, 14, 2); R('#6d728a', 15, j, 14, 1); }); disc('#454a60', 17, 21, 2); disc('#f2d37a', 17, 21, 1);
      R('#dff2ff', 14, 7, 5, 1); R('#dff2ff', 14, 8, 2, 2); R('#dff2ff', 28, 7, 2, 1);
      R('#a8c8e0', 0, 36, 38, 2); R('#ffffff', 1, 35, 36, 1); R('#ffffff', 4, 34, 24, 1); R('#ffffff', 7, 33, 13, 1); R('#ffffff', 8, 31, 5, 2); [[9, 12], [11, 18], [10, 25], [9, 29], [4, 24], [5, 14]].forEach(([a, b]) => R('#ffffff', a, b, 1 + b % 2, 1)); [[3, 34], [26, 34]].forEach(([a, b]) => R('#d6e6f4', a, b, 3, 1));
    },
    us_guest() { // three robes, six slippers, and a lamp behind a glass of water
      [[6, 0], [11, 1], [16, 0], [21, 1], [26, 0], [31, 1]].forEach(([a, o]) => { rbox(o ? '#ef8fa6' : '#5fa8b0', a - 1, 33, 6, 4, 1); R('#fff3dc', a + 1, 33, 2, 1); R('#9fc8d8', a + 1, 31, 2, 2); });
      for (let j = 0; j < 9; j++) { const w = 12 + j * .45; R(INK, 19 - w - 1, 23 + j, w * 2 + 3, 1); R(j > 6 ? '#e88fa4' : '#f6ece0', 19 - w, 23 + j, w * 2 + 1, 1); R('#d9cbb9', 19 + w * .5, 23 + j, w * .5, 1); }
      for (let j = 0; j < 9; j++) { const w = 9 + j * .6; R(INK, 19 - w - 1, 17 + j, w * 2 + 3, 1); R(j > 6 ? '#3f8a94' : '#8fcad0', 19 - w, 17 + j, w * 2 + 1, 1); R('#6fb0b8', 19 + w * .4, 17 + j, w * .6, 1); }
      for (let j = 0; j < 6; j++) { const w = 6 + j * .8; R(INK, 19 - w - 1, 14 + j, w * 2 + 3, 1); R('#fbf4e8', 19 - w, 14 + j, w * 2 + 1, 1); } R('#e88fa4', 17, 15, 1, 16); R('#e88fa4', 21, 15, 1, 16); R('#5fa8b0', 9, 25, 21, 2); R('#3f8a94', 13, 26, 3, 5);
      [[3, 19, 7], [28, 19, 7], [1, 25, 7], [30, 25, 7]].forEach(([a, b, w], i) => { rbox(i < 2 ? '#8fcad0' : '#f6ece0', a, b, w, 5, 1); R('#c4ecf4', i % 2 ? a + w - 1 : a - 1, b + 1, 2, 2); });
      disc(INK, 19, 8, 8); disc('#7fc4dc', 19, 8, 7); disc('#a8e0e8', 18, 7, 5); disc('#ffe08a', 19, 9, 3); disc('#fffbe0', 19, 9, 1); R('#ffffff', 14, 4, 3, 1); R('#ffffff', 13, 5, 1, 3); R('#c9a8ee', 23, 11, 2, 2); R('#f2a0b8', 15, 12, 2, 1); rbox('#fbf4e8', 13, 0, 13, 4, 2); R('#e88fa4', 14, 2, 11, 1);
    },
    us_place() { // about the size of a person, with the evening going through it a little more slowly
      const C2 = ['#fff0c0', '#ffd890', '#fbb87a', '#ee9a80', '#d07f98', '#a470ac', '#7a68b4', '#5a5aa0'], row = (cx, w, j) => { R('#fff3c8', cx - w - 1, j, w * 2 + 3, 1); R(C2[Math.min(7, Math.floor(j / 4.4))], cx - w, j, w * 2 + 1, 1); };
      [9, 28].forEach(a => { R(INK, a - 1, 26, 4, 11); R('#8a5a3c', a, 26, 2, 10); }); rbox('#b07a4a', 1, 24, 36, 4, 1); R('#d6a064', 2, 25, 34, 1); rbox('#b07a4a', 2, 12, 34, 4, 1); R('#d6a064', 3, 13, 32, 1); [5, 31].forEach(a => { R(INK, a - 1, 16, 4, 8); R('#8a5a3c', a, 16, 2, 8); });
      for (let j = 0; j < 9; j++) row(18, Math.round(Math.sqrt(1 - ((j - 4.5) / 5) ** 2) * 4.4), 3 + j); for (let j = 0; j < 14; j++) row(18, 3 + Math.min(4, j * 1.4), 12 + j); R('#fff3c8', 12, 25, 14, 1); R('#7a68b4', 12, 26, 13, 3); R('#fff3c8', 11, 26, 1, 10); R('#fff3c8', 16, 29, 1, 7); R('#5a5aa0', 12, 29, 4, 7); R('#fff3c8', 25, 26, 1, 10); R('#fff3c8', 20, 29, 1, 7); R('#5a5aa0', 21, 29, 4, 7);
      [[16, 6], [20, 9], [14, 17], [21, 19], [17, 22], [13, 31], [23, 33]].forEach(([a, b]) => R('#fffbe6', a, b)); rbox('#fff6e4', 9, 20, 5, 4, 1); R('#ffffff', 11, 16, 1, 3);
      [[1, 27], [4, 24], [33, 25], [36, 28], [30, 30], [7, 30]].forEach(([a, b], i) => { R('#5f8f5a', a, b + 4, 1, 37 - b - 4); R('#8a70cc', a - (i % 2), b, 2, 5); R('#cdb6f4', a - (i % 2), b, 1, 2); });
    },
  },
});
