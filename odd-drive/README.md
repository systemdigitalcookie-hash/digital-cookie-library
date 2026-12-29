# Odd Drive

The phone is a golf club. Point it at the floor, swing, and look up: the ball flies through a forest. Lean the phone to steer.

Flowers open just ahead of you. Each one plays a note, and its petals come along. The more petals, the faster you go, the more music there is, and the further the sky opens. Nothing ends the flight. A tree only scatters some petals. Point the phone down when you want the next ball.

- `app/src/main/assets/www`: the game. `club.js` feels the swing, `flight.js` is the ball and the course, `range.js` draws them, `game.js` is the rest.
- The app needs no internet. It only asks to vibrate. Movement is read to feel the swing and never leaves the phone.
- In a browser without motion sensors, swipe up, then drag left and right. Swipe down to stop.
