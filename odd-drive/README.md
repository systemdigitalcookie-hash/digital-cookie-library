# Odd Drive

The phone is a golf club. Point it at the floor, swing, and look up: the ball flies through a forest. Lean the phone to steer. Hold a lean through a corner and the ball drifts. The sparks go white, green, pink, and then it shoots out.

The forest gives way to a sea of flowers, then to snow, and around again. Flowers part around the ball and spring back. Turn hard and petals or powder fly. Each flower plays a note, and its petals come along: the more petals, the faster you go and the more music there is.

You are not alone out there. The ball bounces off sheep. Hit a mushroom and the next one grows where you come down, but off to the side: turn into the light to hit it. Five jumps in a row, each one higher, and you land on an elephant's trunk. He throws you far and fast, at the next mushroom, and it goes round again for as long as you can steer it. Butterflies come along for a while, and penguins stand like bowling pins.

Petals protect you. A tree knocks half of them off, and a tree with almost none left ends the flight. Point the phone down for the next ball.

- `app/src/main/assets/www`: the game. `club.js` feels the swing, `flight.js` is the ball and the course, `range.js` draws them, `game.js` is the rest.
- The app needs no internet. It only asks to vibrate. Movement is read to feel the swing and never leaves the phone.
- In a browser without motion sensors, swipe up, then drag left and right. Swipe down to stop.
