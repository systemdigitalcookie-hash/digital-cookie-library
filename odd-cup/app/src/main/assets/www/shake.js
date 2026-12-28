// Reads how the phone is moving. Numbers are in m/s2, x to the right of the screen, y to its top, z out of it.
const Shake = (() => {
  const CALM = 1.5; let g, on = false, cb = {}, q; // q: everything measured since this shake began
  const fresh = () => ({ t0: performance.now(), mv: 0, n: 0, xx: 0, yy: 0, zz: 0, xy: 0, xz: 0, yz: 0, cx: 0, cy: 0, cz: 0, ca: 0, lx: 0, ly: 0, lz: 0, uu: 0, hh: 0, dd: 0, pow: 0, lie: 0, mid: 0, sway: 0, hard: 0, flat: 0, hot: 0, quiet: 0, hit: 0, m: 0, lev: 0, last: performance.now() }); q = fresh();
  function linear(x, y, z, dt, turn = 0) { // movement without gravity
    if (!on || performance.now() - q.t0 < 450) return; const m = Math.hypot(x, y, z), now = performance.now(); q.last = now; q.m += (m - q.m) * Math.min(1, dt * 14); api.ax = x; api.ay = y + z * Math.sign(q.yz || 1); // up and down on the screen: a phone held at a slope moves through its screen, too
    { const k = Math.exp(-dt / .55); for (const i of ['uu', 'hh', 'dd', 'n', 'xx', 'yy', 'zz', 'xy', 'xz', 'yz', 'cx', 'cy', 'cz', 'ca']) q[i] *= k; } // what you did last counts most
    const w = way(x, y, z); api.az += (w[2] - api.az) * Math.min(1, dt * 30); q.pow += (m - q.pow) * Math.min(1, dt / .3); q.hard = q.pow > (q.hard ? 11.5 : 15.5) ? 1 : 0; q.lie += (w[3] - q.lie) * Math.min(1, dt / .3); q.mid += (w[4] - q.mid) * Math.min(1, dt / .8); q.sway += (Math.abs(w[4] - q.mid) - q.sway) * Math.min(1, dt / .3); q.flat = q.lie > (q.flat ? .58 : .7) || now - Hand.live < 300 && Hand.up && q.sway > (q.flat ? .27 : .36) ? 1 : 0; // lying on its side, or swung from side to side like a steering wheel
    q.lev += ((now - Hand.live < 60 && Hand.up ? Math.min(m, Hand.push) : m) - q.lev) * Math.min(1, dt / .2); if (q.lev < CALM) { q.quiet += dt; q.hot = Math.max(0, q.hot - dt * .6); } else q.quiet = Math.max(0, q.quiet - dt * 5); // a hand is never quite still: a twitch or a slow tilt does not count, a shake does
    if (q.lev >= CALM && (m > 1.6 || turn > 2.5)) { q.mv += dt; q.n++; q.uu += w[0] * w[0]; q.hh += w[1] * w[1]; q.dd += w[2] * w[2]; q.xx += x * x; q.yy += y * y; q.zz += z * z; q.xy += x * y; q.xz += x * z; q.yz += y * z; { const s = Math.min(1, dt * 22); const a = q.lx, b = q.ly, c = q.lz; q.lx += (x - a) * s; q.ly += (y - b) * s; q.lz += (z - c) * s; const X = b * q.lz - c * q.ly, Y = c * q.lx - a * q.lz, Z = a * q.ly - b * q.lx; q.cx += X; q.cy += Y; q.cz += Z; q.ca += Math.hypot(X, Y, Z); } } // does the push turn round, always the same way? Then it is a circle
    if (q.hard) q.hot += dt; else q.hot = Math.max(0, q.hot - dt * .5); // only a very hard shake makes it explode
    if (m > 4 && now - q.hit > 105) { q.hit = now; cb.hit?.(Math.min(1, m / 24), Math.abs(x) > Math.hypot(y, z)); }
  }
  function way(x, y, z) { // the push, as a person would say it: up, to the right, away from you. And how far the phone lies on its side (1: flat on it)
    const g = api.g; if (!g) return [y, x, z, 0, 0]; const G = Math.hypot(g[0], g[1], g[2]) || 1, a = g[0] / G, b = g[1] / G, c = g[2] / G, s = Math.abs(a); if (s > .9) return [x * a + y * b + z * c, y, z, s, a];
    const n = Math.sqrt(1 - a * a), rx = n, ry = -a * b / n, rz = -a * c / n, yx = -ry, yy = Math.sqrt(Math.max(0, 1 - ry * ry)); let px = a + (yx * 0), py = b + yy, pz = c; const k = px * rx + py * ry + pz * rz; px -= k * rx; py -= k * ry; pz -= k * rz; const m = Math.hypot(px, py, pz) || 1; px /= m; py /= m; pz /= m; // up: half way between the sky and the top of the phone, because a phone is held at a slope
    return [x * px + y * py + z * pz, x * rx + y * ry + z * rz, x * (ry * pz - rz * py) + y * (rz * px - rx * pz) + z * (rx * py - ry * px), s, a];
  }
  function kind() {
    const t = q.xx + q.yy + q.zz; if (q.mv < .35 || !q.n) return 'still'; const rms = Math.sqrt(t / q.n), line = (q.xx ** 2 + q.yy ** 2 + q.zz ** 2 + 2 * (q.xy ** 2 + q.xz ** 2 + q.yz ** 2)) / (t * t || 1); // 1: back and forth on one line. A half: a circle.
    if (q.hard) return 'hard'; if (q.flat) return 'lie'; const round = Math.hypot(q.cx, q.cy, q.cz) / (q.ca || 1); if (round > .6 && line < .8 && rms < 16) return 'swirl'; return q.hh >= q.uu && q.hh >= q.dd ? 'side' : q.uu >= q.dd ? 'up' : 'push';
  }
  const api = { ax: 0, ay: 0, az: 0, gx: 0, gy: 9.8, HOT: 6, kind, linear, get g() { return performance.now() - Hand.live < 300 && Hand.up || g; }, get q() { return q; }, get on() { return on; },
    start(c) { cb = c; q = fresh(); on = true; api.ax = api.ay = 0; }, stop() { on = false; q.m = 0; api.ax = api.ay = 0; },
    raw(x, y, z, dt = .02) { if (!g) g = [x, y, z]; const k = dt / (.3 + dt), v = [x, y, z], d = v.map((a, i) => (a - g[i]) * k); g = g.map((a, i) => a + d[i]); { const u = performance.now() - Hand.live < 300 && Hand.up || g; api.gx = u[0]; api.gy = u[1]; if (u == g) { Hand.move(x - g[0], y - g[1], z - g[2], ...g, dt); Hand.live = 0; } } linear(x - g[0], y - g[1], z - g[2], dt, Math.hypot(...d) / dt); },
    tick(dt) { // called on every picture
      if (!on) return; if (performance.now() - q.last > 60) { q.quiet += dt; q.m *= .85; q.lev *= .8; api.ax *= .7; api.ay *= .7; }
      if (q.hot > api.HOT) { on = false; cb.done?.('boom'); }
    } };
  return api;
})();
let motionAt = 0; window.onMotion = (x, y, z) => { const now = performance.now(), dt = Math.min(.1, Math.max(.005, (now - motionAt) / 1000)); motionAt = now; Shake.raw(x, y, z, dt); }; // the Android app calls this fifty times a second

// Where the hand is, in meters from where it began. The phone feels pushes, not places: add the pushes up to get a speed,
// add the speeds up to get a place. Small errors pile up in that, so it forgets slowly, and it stops when the hand stops.
const Hand = { push: 0, x: 0, y: 0, vx: 0, vy: 0, calm: 0, e: 0, sx: 0, sy: 0, bu: 0, bh: 0, known: 0, win: [], up: null, live: 0,
  reset() { this.x = this.y = this.vx = this.vy = this.calm = this.e = 0; this.win = []; // the error of the sensor is remembered from drink to drink
    },
  move(ax, ay, az, gx, gy, gz, dt) { // a: the push without gravity. g: gravity, which points up out of the ground
    this.live = performance.now(); this.push = Math.hypot(ax, ay, az); this.up = [gx, gy, gz]; const G = Math.hypot(gx, gy, gz) || 9.8, P = Math.hypot(gx, gy), dx = P > 3 ? gx / P : 0, dy = P > 3 ? gy / P : 1; // d: up, as seen on the screen
    let u = (ax * gx + ay * gy + az * gz) / G, h = ax * dy - ay * dx; const q = Math.min(1, dt / .05); this.sx += (h - this.sx) * q; this.sy += (u - this.sy) * q; 
    // Every phone's sensor is a little wrong, always in the same direction, and that would sink the shaker for ever. A hand that is still pushes evenly: whatever is left then is the error.
    const w = this.win; w.push([this.sx, this.sy, dt]); let T = 0, i = w.length; while (i > 0 && T < .4) T += w[--i][2]; w.splice(0, i); const span = k => Math.max(...w.map(v => v[k])) - Math.min(...w.map(v => v[k])), even = T >= .38 && span(0) < .17 && span(1) < .17 && Math.hypot(this.sx, this.sy) < 1.2;
    if (even) this.known = 1; const kb = Math.min(1, dt / (even ? .12 : this.known ? 12 : 2.5)); this.bh += (Math.max(-1.2, Math.min(1.2, h)) - this.bh) * kb; this.bu += (Math.max(-1.2, Math.min(1.2, u)) - this.bu) * kb; h -= this.bh; u -= this.bu;
    this.e += (Math.hypot(u, h) - this.e) * Math.min(1, dt / .3); this.calm = even || Math.hypot(this.sx - this.bh, this.sy - this.bu) < .2 ? this.calm + dt : 0; // u: up from the floor, however the phone is held. h: sideways
    const X = u * dx + h * dy, Y = u * dy - h * dx, still = even || this.calm > .26, mem = Aim.on() ? .3 : .4 + 2.6 / (1 + (this.e / 2) ** 2), kv = Math.exp(-dt / (still ? .05 : mem)), kp = Math.exp(-dt / (still ? 5 : mem)); // a wild shake is forgotten quickly, a slow move is remembered
    this.vx = (this.vx + X * dt) * kv; this.vy = (this.vy + Y * dt) * kv; this.x = (this.x + this.vx * dt) * kp; this.y = (this.y + this.vy * dt) * kp; } };
try { const e = JSON.parse(localStorage.getItem('odd-cup-hand')); if (e && isFinite(e[0]) && isFinite(e[1])) { [Hand.bu, Hand.bh] = e; Hand.known = 1; } } catch { }
Hand.keep = () => { try { if (Hand.known) localStorage.setItem('odd-cup-hand', JSON.stringify([Hand.bu, Hand.bh])); } catch { } }; // this phone's own error, for the next time

// Where the phone points, like a cardboard VR headset. The gyroscope and gravity together know this without drifting, so this
// carries the shaker. However you hold the phone when the shake begins is the middle. Lift a phone while you look at it, and it
// turns to face you: its back points up. So pointing follows the hand quite naturally.
const Aim = { ref: null, x: 0, y: 0, live: 0, on() { return performance.now() - this.live < 300; }, reset() { this.ref = null; this.x = this.y = 0; },
  pose(m) { // m: nine numbers, the directions of the screen's x, y and z in the room, one row for each direction of the room
    this.live = performance.now(); if (!this.ref) this.ref = m; const r = this.ref, d = [-m[2], -m[5], -m[8]], v = [0, 1, 2].map(j => r[j] * d[0] + r[j + 3] * d[1] + r[j + 6] * d[2]); // where the back points now, as seen from the first pose
    this.x = Math.atan2(v[0], Math.max(.05, -v[2])) * 57.3; this.y = Math.atan2(v[1], Math.max(.05, Math.hypot(v[0], v[2]) * Math.sign(-v[2] || 1))) * 57.3; } };
window.onHand = (ax, ay, az, gx, gy, gz, dt, pose) => { if (pose) Aim.pose(pose); Hand.move(ax, ay, az, gx, gy, gz, Math.min(.06, Math.max(.002, dt))); };
