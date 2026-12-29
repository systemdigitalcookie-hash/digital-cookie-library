# Odd Drive

The phone is a golf club. Point it at the floor, swing, and look up: the ball races through a forest. Lean the phone to steer it between the trees. Light on the ground and close shaves make it faster. Ramps carry it over lakes and sand; a fast ball skips on water, a slow one sinks, and sand holds it. Point down again for the next one.

- `app/src/main/assets/www`: the game. `club.js` feels the swing, `flight.js` is the ball and the course, `range.js` draws them, `game.js` is the rest.
- The app needs no internet. It only asks to vibrate. Movement is read to feel the swing and never leaves the phone.
- In a browser without motion sensors, swipe up, then drag left and right.
