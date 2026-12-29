// The phone is the club. It reads only two things: which way is down, and how fast the phone turns.
// Point it at the floor and hold still: that is the ball. Swing away and come back: where the phone passes the ball again, it hits.
const Club = (() => {
  const c = { state: 'up', live: -1e9, angle: 0, speed: 0, face: 0, on: {} }; // up: not at the ball. still: nearly. ready. back: on the way
  let q, u0, calm = 0, high = 0, fast = 0, top = 0, trail = [], since = 0, low = 9, slow = 0, peek = 0;
  const turnBy = (q, x, y, z, dt) => { const [w, a, b, d] = q, r = Math.hypot(x, y, z) * dt; if (r < 1e-7) return q; const s = Math.sin(r / 2) / r * dt, W = Math.cos(r / 2), X = x * s, Y = y * s, Z = z * s; return [w * W - a * X - b * Y - d * Z, w * X + a * W + b * Z - d * Y, w * Y - a * Z + b * W + d * X, w * Z + a * Y - b * X + d * W]; };
  const spun = (q, [x, y, z]) => { const [w, a, b, d] = q, X = 2 * (b * z - d * y), Y = 2 * (d * x - a * z), Z = 2 * (a * y - b * x); return [x + w * X + b * Z - d * Y, y + w * Y + d * X - a * Z, z + w * Z + a * Y - b * X]; };
  const say = (k, ...a) => c.on[k]?.(...a), here = up => { q = [1, 0, 0, 0]; u0 = up; top = 0; trail = []; since = 0; low = 9; slow = 0; peek = 0; };
  c.reset = () => { c.state = 'up'; calm = 0; };
  c.move = (x, y, z, gx, gy, gz, dt) => {
    c.live = performance.now(); if (!(dt > 0) || dt > .1) dt = .005; const w = Math.hypot(x, y, z), G = Math.hypot(gx, gy, gz) || 9.8; c.speed = w; const down = -gy / G; // 1: the top of the phone points straight at the floor
    if (c.state == 'up' || c.state == 'still') { if (down > .72 && w < .7) { calm += dt; c.state = 'still'; if (calm > .38) { here([gx / G, gy / G, gz / G]); c.state = 'ready'; say('ready'); } } else { calm = 0; c.state = 'up'; } c.angle = 0; return; }
    q = turnBy(q, x, y, z, dt); since += dt; const n = spun(q, u0), cs = n[0] * u0[0] + n[1] * u0[1] + n[2] * u0[2], th = Math.acos(Math.max(-1, Math.min(1, cs))); c.angle = th; if (th > top) { top = th; low = 9; } trail.push([since, w]); while (trail[0][0] < since - .12) trail.shift();
    if (c.state == 'ready') { if (th < .2 && w < .25) { calm += dt; if (calm > .4) { here([gx / G, gy / G, gz / G]); calm = 0; } } else calm = 0; if (th > .42) { c.state = 'back'; low = 9; } }
    else { if (th < top - .2) low = Math.min(low, th); const by = th < .2 || low < 1 && th > low + .05; // it passes the ball, or passes near it
      if (top > .5 && th < top - .2 && by) { const p = Math.max(...trail.map(t => t[1])); if (p > 2.2 && !(peek > .3 && p < 7)) { const t = 2 * Math.atan2(q[1] * u0[0] + q[2] * u0[1] + q[3] * u0[2], q[0]), f = Math.atan2(Math.sin(t), Math.cos(t)); c.face = -f; c.state = 'up'; calm = 0; say('hit', p, -f); return; } if (th < .2 && w < 1.2 || peek > .3 && p < 7) { c.state = 'ready'; here([gx / G, gy / G, gz / G]); return; } } }
    if (w < .9 && down < -.3) peek += dt; slow = w < .9 ? slow + dt : 0; if (slow > .9 && down < .3 || since > 9 && down < 0) { c.state = 'up'; calm = 0; say('lift'); } // you are looking at the screen
  };
  return c;
})();
window.onSwing = Club.move;
