# Odd Drive

Swipe up and the ball flies. Lean the phone to steer, or drag a finger. Hold a lean through a corner and the ball drifts. The sparks go white, green, pink, and then it shoots out.

There are two maps, and you pick one on the tee.

**Sabah.** Every stage ends at a portal that sucks the ball into the next one.

- Tanjung Aru beach at sunset. Ride on a sea turtle, and watch out for coconuts.
- Kota Kinabalu at night, until the power goes. In the blackout you steer by the ball's own light, the reflectors on the poles and the flowers. Fly through fireflies and you see further. Cars bounce you, and go beep.
- Gunung Kinabalu. A proboscis monkey bounces you off his nose, an orangutan swings you, a hornbill carries you over the trees, and a rafflesia smells so bad that the screen goes green. Then it goes around the mountain, faster and faster, up to the top at 4095 m, and off the peak into the portal back to the beach.

**Forest.** The forest gives way to a sea of flowers, then to snow, and around again. Flowers part around the ball and spring back. Turn hard and petals or powder fly.

Each flower plays a note, and its petals come along: the more petals, the faster you go and the more music there is.

You are not alone out there. The ball bounces off sheep. Hit a mushroom and the next one grows where you come down, but off to the side: turn into the light to hit it. Five jumps in a row, each one higher, and you land on an elephant's trunk. He throws you far and fast, at the next mushroom, and it goes round again for as long as you can steer it. Butterflies come along for a while, and penguins stand like bowling pins.

Petals protect you. A tree knocks half of them off, and a tree with almost none left ends the flight. Tap for the next ball, or swipe down to stop.

- `app/src/main/assets/www`: the game. `flight.js` is the ball and the maps, `range.js` draws them, `sabah.js` has the pictures for Sabah, `club.js` reads how the phone leans, `game.js` is the rest.
- The app needs no internet. It only asks to vibrate. Movement is read to steer and never leaves the phone.
- It runs in a browser too: open `index.html`.
