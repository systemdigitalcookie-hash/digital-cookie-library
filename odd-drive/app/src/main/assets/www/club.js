// What the sensors of the phone tell. A finger hits the ball; leaning the phone steers it. It needs only one thing: which way is down.
const Club = (() => {
  const c = { live: -1e9, speed: 0, tilt: [0, 0, 1], angle: 0, get dir() { return [Math.sin(c.angle), 0, -Math.cos(c.angle)]; } }; // angle: how far the club on the screen is pulled back
  let u = null; const unit = v => { const r = Math.hypot(...v) || 1; return v.map(n => n / r); }, spin = ([a, b, d], x, y, z, dt) => [a - (y * d - z * b) * dt, b - (z * a - x * d) * dt, d - (x * b - y * a) * dt];
  c.reset = () => { u = null; };
  c.move = (x, y, z, gx, gy, gz, dt) => { c.live = performance.now(); if (!(dt > 0) || dt > .1) dt = .005; const w = c.speed = Math.hypot(x, y, z), g = unit([gx, gy, gz]);
    if (!u) u = g; else { u = spin(u, x, y, z, dt); const k = Math.min(1, dt * (w < 1 ? 10 : w < 3 ? 1.5 : 0)); u = unit(u.map((v, i) => v + (g[i] - v) * k)); } c.tilt = u; }; // slow: trust the pull of the earth. Fast: trust the turning
  return c;
})();
window.onSwing = Club.move;
