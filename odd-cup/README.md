# Odd Cup

A very small game, made to find out what is fun. One scene: put two or three things in a cup, give it to somebody, and see what happens.

Every ingredient does one thing to the person who drinks it, and the effects add up. Some drinks are real, and go up on the shelf. Some pairs change the whole room, and leave something behind.

Rules for this project: one scene, no menus, and one new idea at a time.

Build: `gradle assembleDebug`. The game itself is in `app/src/main/assets/www` (open `index.html` in a browser).

## Versions

Every version stays playable in its own folder (`assets/www/v1`, `v2`, ...) and keeps its own save.
Never change an old one. For a new one: copy the newest folder, give it a new save key in `cup.js`
and a new `VERSION` in its `index.html`, then add a note at the top of `versions.js`
(the question, what was added, what was learned).
The same files run in a browser and in the Android app.
