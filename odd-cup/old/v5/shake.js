// Reads how the phone is moving. Numbers are in m/s2, x to the right of the screen, y to its top, z out of it.
const Shake = (() => {
  let g, on = false, cb = {}, q; // q: everything measured since this shake began
  const fresh = () => ({ t0: performance.now(), mv: 0, n: 0, xx: 0, yy: 0, zz: 0, xy: 0, xz: 0, yz: 0, hot: 0, quiet: 0, hit: 0, m: 0, last: performance.now() }); q = fresh();
  function linear(x, y, z, dt, turn = 0) { // movement without gravity
    if (!on || performance.now() - q.t0 < 450) return; const m = Math.hypot(x, y, z), now = performance.now(); q.last = now; q.m += (m - q.m) * Math.min(1, dt * 14); api.ax = x; api.ay = y + z * Math.sign(q.yz || 1); // up and down on the screen: a phone held at a slope moves through its screen, too
    { const k = Math.exp(-dt / 2.5); for (const i of ['n', 'xx', 'yy', 'zz', 'xy', 'xz', 'yz']) q[i] *= k; } // what you did last counts most
   
    if (m > 1.6 || turn > 2.5) { q.mv += dt; q.quiet = 0; q.n++; q.xx += x * x; q.yy += y * y; q.zz += z * z; q.xy += x * y; q.xz += x * z; q.yz += y * z; } else { q.quiet += dt; q.hot = Math.max(0, q.hot - dt * .6); }
    if (q.m > 7 && kind() != 'swirl') q.hot += dt; if (m > 4 && now - q.hit > 105) { q.hit = now; cb.hit?.(Math.min(1, m / 24), Math.abs(x) > Math.hypot(y, z)); }
  }
  function kind() {
    const t = q.xx + q.yy + q.zz; if (q.mv < .35 || !q.n) return 'still'; const rms = Math.sqrt(t / q.n), line = (q.xx ** 2 + q.yy ** 2 + q.zz ** 2 + 2 * (q.xy ** 2 + q.xz ** 2 + q.yz ** 2)) / (t * t || 1); // 1: back and forth on one line. A half: a circle.
    if (rms < 3.2 || line < .64 && rms < 10) return 'swirl'; return q.xx > t * .5 ? 'side' : 'up';
  }
  const api = { ax: 0, ay: 0, gx: 0, gy: 9.8, HOT: 6, kind, linear, get g() { return g; }, get q() { return q; }, get on() { return on; },
    start(c) { cb = c; q = fresh(); on = true; api.ax = api.ay = 0; }, stop() { on = false; q.m = 0; api.ax = api.ay = 0; },
    raw(x, y, z, dt = .02) { if (!g) g = [x, y, z]; const k = dt / (.3 + dt), v = [x, y, z], d = v.map((a, i) => (a - g[i]) * k); g = g.map((a, i) => a + d[i]); api.gx = g[0]; api.gy = g[1]; linear(x - g[0], y - g[1], z - g[2], dt, Math.hypot(...d) / dt); },
    tick(dt) { // called on every picture
      if (!on) return; if (performance.now() - q.last > 60) { q.quiet += dt; q.m *= .85; api.ax *= .7; api.ay *= .7; }
      if (q.hot > api.HOT) { on = false; cb.done?.('boom'); }
    } };
  return api;
})();
let motionAt = 0; window.onMotion = (x, y, z) => { const now = performance.now(), dt = Math.min(.1, Math.max(.005, (now - motionAt) / 1000)); motionAt = now; Shake.raw(x, y, z, dt); }; // the Android app calls this fifty times a second
