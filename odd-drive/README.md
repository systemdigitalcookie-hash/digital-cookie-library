# Odd Drive

The phone is a golf club. Point it at the floor, swing, look up, and tilt the phone to steer the ball while it flies. Point down again for the next one.

- `app/src/main/assets/www`: the game. `club.js` feels the swing, `flight.js` is the ball, `range.js` draws the field, `game.js` is the rest.
- The app needs no internet. It only asks to vibrate. Movement is read to feel the swing and never leaves the phone.
- In a browser without motion sensors, swipe up.
