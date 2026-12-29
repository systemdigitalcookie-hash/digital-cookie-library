// The phone is the club. It reads only two things: which way is down, and how fast the phone turns.
// If the phone points down, more or less, you may swing. No holding still, no exact spot: where the swing passes its lowest point, it hits.
const Club = (() => {
  const c = { state: 'up', live: -1e9, angle: 0, speed: 0, seen: 0, hang: 0, tilt: [0, 0, 1], dir: [0, 0, -1], on: {} }; // up: not pointing down. ready. back: on the way
  const DOWN = 1.13, PASS = 1.3; // 65 degrees from straight down is down enough, and a swing may pass 75 degrees beside it
  let n = [1, 0, 0], B = [0, 1], hx = 0, hy = 0, u = null, q = null, u0 = null, held = 0, top = 0, base = 9, rise = 0, low = 9, trail = [], time = 0, slow = 0, peek = 0;
  const unit = v => { const r = Math.hypot(...v) || 1; return v.map(n => n / r); };
  const turnBy = (q, x, y, z, dt) => { const [w, a, b, d] = q, r = Math.hypot(x, y, z) * dt; if (r < 1e-7) return q; const s = Math.sin(r / 2) / r * dt, W = Math.cos(r / 2), X = x * s, Y = y * s, Z = z * s; return [w * W - a * X - b * Y - d * Z, w * X + a * W + b * Z - d * Y, w * Y - a * Z + b * W + d * X, w * Z + a * Y - b * X + d * W]; };
  const dot = (a, b) => a[0] * b[0] + a[1] * b[1] + a[2] * b[2], spin = ([a, b, d], x, y, z, dt) => [a - (y * d - z * b) * dt, b - (z * a - x * d) * dt, d - (x * b - y * a) * dt];
  const say = (k, ...a) => c.on[k]?.(...a);
  c.reset = () => { u = null; c.state = 'up'; held = 0; q = null; top = 0; base = 9; rise = 0; low = 9; peek = slow = 0; };
  c.move = (x, y, z, gx, gy, gz, dt) => {
    c.live = performance.now(); if (!(dt > 0) || dt > .1) dt = .005; time += dt; const w = Math.hypot(x, y, z), g = unit([gx, gy, gz]); c.speed = w;
    if (!u) u = g; else { u = spin(u, x, y, z, dt); const k = Math.min(1, dt * (w < 1 ? 10 : w < 3 ? 1.5 : 0)); u = unit(u.map((v, i) => v + (g[i] - v) * k)); } // slow: trust the pull of the earth. Fast: trust the turning
    n = spin(n, x, y, z, dt); { const k = dot(n, u); n = n.map((v, i) => v - u[i] * k); n = dot(n, n) < .01 ? unit(Math.abs(u[0]) < .8 ? [1 - u[0] * u[0], -u[0] * u[1], -u[0] * u[2]] : [-u[1] * u[0], 1 - u[1] * u[1], -u[1] * u[2]]) : unit(n); } c.tilt = u;
    { const X = n[1], Y = u[2] * n[0] - u[0] * n[2], mx = (X - hx) / dt, my = (Y - hy) / dt, m = Math.hypot(mx, my); hx = X; hy = Y; // where the phone points, seen from above. The way it first swings away is 'back'
      if (c.state != 'up' && rise < .5 && m > 1.4 && X * mx + Y * my > 0 && u[1] < 0) { const k = Math.min(1, dt * 22); B = [B[0] + (mx / m - B[0]) * k, B[1] + (my / m - B[1]) * k]; const r = Math.hypot(...B) || 1; B = [B[0] / r, B[1] / r]; }
      c.dir = [X * B[0] + Y * B[1], X * -B[1] + Y * B[0], u[1]]; } // back, beside, up
    const th = Math.acos(Math.max(-1, Math.min(1, -u[1]))); if (w < 1 && th > 1.2) c.seen += dt; c.hang = th < 1.05 ? c.hang + dt : 0; /* have you looked, and are you pointing down again? */ trail.push([time, w]); while (trail[0][0] < time - .14) trail.shift(); if (q) q = turnBy(q, x, y, z, dt);
    if (th < DOWN && w < 1.5) { q = [1, 0, 0, 0]; u0 = u; } // how you hold it when you start is straight
    if (c.state == 'up') { held = th < DOWN ? held + dt : 0; if (held > .12 && w < 9) { c.state = 'ready'; top = base = th; rise = 0; low = 9; slow = peek = 0; say('ready'); } }
    base = Math.min(base, th); if (th > top) { top = th; rise = th - base; low = 9; } else if (th < top - .2) low = Math.min(low, th);
    c.angle = c.state == 'up' ? 0 : Math.max(0, th - .1); if (c.state == 'ready' && th > .7) c.state = 'back'; else if (c.state == 'back' && th < .5 && w < 1) c.state = 'ready';
    if (top - low > .38 && low < PASS && (th > low + .04 || th < .12)) { // it came down and passes the lowest point
      const p = Math.max(...trail.map(t => t[1])), real = c.state == 'up' ? w > 8 : w > 1.8 && p > 2.8 && !(peek > .3 && p < 7) && (rise > .36 || p > 17); top = base = th; rise = 0; low = 9; peek = 0; // going back past the ball is not a hit: first away, then through
      if (real) { let f = 0; if (q) { const t = 2 * Math.atan2(q[1] * u0[0] + q[2] * u0[1] + q[3] * u0[2], q[0]); f = -Math.atan2(Math.sin(t), Math.cos(t)); } c.reset(); say('hit', p, f); return; } }
    if (w < .9 && th > 1.9) peek += dt; slow = w < .9 && th > DOWN ? slow + dt : 0; if (slow > .9 && c.state != 'up') { c.reset(); say('lift'); } // you are looking at the screen
  };
  return c;
})();
window.onSwing = Club.move;
