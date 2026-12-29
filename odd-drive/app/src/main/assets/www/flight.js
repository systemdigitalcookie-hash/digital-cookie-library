// The ball: air, spin, grass, water, wood and sheep. Metres and seconds. z is away from you, x is to the right, y is up.
const Ball = (() => {
  const b = { x: 0, y: .12, z: 0, vx: 0, vy: 0, vz: 0, t: 0, go: false, spin: 0, side: 0, hops: 0, skips: 0, hit: '', on: {}, trail: [] };
  const mid = z => Math.sin(z / 61) * 7 * Math.min(1, z / 60), WIDE = 17, POND = { x: -13, z: 118, rx: 13, rz: 17 }; // where the fairway goes
  const TREES = []; for (let i = 0; i < 46; i++) { const s = i % 2 ? 1 : -1, z = 26 + i * 6.7 + hash(i) * 6; TREES.push({ x: mid(z) + s * (WIDE + 8 + hash(i * 3) * 15), z, h: 7 + hash(i * 7) * 7, k: i % 3, shake: 0 }); }
  const SHEEP = [[5, 38], [-6, 72], [10, 96], [3, 146], [-9, 171], [8, 193], [-2, 222]].map(([x, z], i) => ({ x: mid(z) + x, z, y: 0, vy: 0, i, face: i % 2, home: mid(z) + x, wow: 0 }));
  const say = (k, ...a) => b.on[k]?.(...a), wet = (x, z) => ((x - POND.x) / POND.rx) ** 2 + ((z - POND.z) / POND.rz) ** 2 < 1;
  b.tee = () => { Object.assign(b, { x: 0, y: .12, z: 0, vx: 0, vy: 0, vz: 0, t: 0, go: false, hops: 0, skips: 0, hit: '', sunk: false, steer: 0, push: 0, trail: [] }); };
  b.shoot = (p, face) => { // p: 0 to 1. face: how far the club was turned, in radians. Small mistakes are forgiven
    const f = Math.sign(face) * Math.max(0, Math.abs(face) - .2), s = Math.tanh(f / .75), v = 9 + 53 * p, up = (20 - 5 * p) * Math.PI / 180, dir = s * .1; b.tee(); b.go = true; b.p = p; b.s = s; b.vz = v * Math.cos(up) * Math.cos(dir); b.vx = v * Math.cos(up) * Math.sin(dir); b.vy = v * Math.sin(up); b.spin = 1; b.side = s; };
  b.run = dt => { // small steps
    if (!b.go) return; b.t += dt; const v = Math.hypot(b.vx, b.vy, b.vz), flat = Math.hypot(b.vx, b.vz), air = b.y > .13 || b.vy > .3;
    if (air) { const D = .0032 * v, L = .003 * b.spin * Math.exp(-b.t / 9) * v, S = .0024 * b.side * v; b.vx += (-D * b.vx + S * b.vz) * dt; b.vz += (-D * b.vz - L * b.vy * (b.vz > 0)) * dt; b.vy += (-8.4 - D * b.vy + L * flat) * dt;
      const k = Math.min(1, v / 14), s = b.steer, f = b.push; if (s) { b.side *= 1 - 2 * dt * Math.abs(s); b.vx += (s * 18 - b.vx) * Math.abs(s) ** .5 * 2.1 * k * dt; } if (f) { const F = f > 0 ? f * Math.exp(-b.t / 2.2) : f; if (f > 0 || b.vz > 5) b.vz += F * (f > 0 ? 9 : 11) * k * dt; b.vy += F * (f > 0 ? 3.4 : 5) * k * dt; } } // you, leaning on the air
    else { const rough = Math.abs(b.x - mid(b.z)) > WIDE, a = (rough ? 12 : 6.5) * dt; if (flat <= a) { b.vx = b.vz = b.vy = 0; b.go = false; say('stop'); return; } b.vx -= b.vx / flat * a; b.vz -= b.vz / flat * a; b.vy = 0; b.vx += b.steer * 4 * dt; }
    b.x += b.vx * dt; b.y += b.vy * dt; b.z += b.vz * dt;
    for (const t of TREES) { t.shake *= 1 - 3 * dt; if (Math.abs(b.z - t.z) > 3 || b.lastTree == t) continue; const r = t.h * .24, X = b.x - t.x, Z = b.z - t.z, trunk = b.y < t.h * .3, R1 = trunk ? .35 : r * (1.15 - b.y / t.h * .55); if (b.y < t.h && X * X + Z * Z < R1 * R1) { b.lastTree = t; t.shake = 1; b.hit = 'tree'; b.side = 0; b.spin = 0; const k = trunk ? .4 : .28; b.vz *= trunk ? -k : k; b.vx = b.vx * k + Math.sign(X || 1) * (1 + Math.random() * 3); b.vy = trunk ? 2 : Math.min(1, b.vy * .2); say('tree', t, v); } }
    for (const s of SHEEP) { if (s.y > 0 || s.vy) { s.vy -= 14 * dt; s.y += s.vy * dt; if (s.y < 0) { s.y = 0; s.vy = 0; } } s.wow = Math.max(0, s.wow - dt); if (b.y < 1.5 && Math.hypot(b.x - s.x, b.z - s.z) < 1.5 && s.wow < 1) { s.wow = 3; s.vy = 6; b.hit = 'sheep'; b.vy = 5 + v * .16; b.vx = b.vx * .6 + (Math.random() - .5) * 5; b.vz *= .72; b.y = 1.5; say('sheep', s); } }
    if (b.y < .1) { b.y = .1; if (wet(b.x, b.z)) { if (flat > 13 && -b.vy < flat * .75) { b.skips++; b.vy = -b.vy * .4 + 1.6; b.vx *= .74; b.vz *= .74; say('skip', b.skips); } else { b.hit = 'pond'; b.go = false; b.sunk = true; say('plop'); say('stop'); } return; }
      const hard = -b.vy, rough = Math.abs(b.x - mid(b.z)) > WIDE; if (hard > 1.1) { b.hops++; b.vy = hard * (rough ? .26 : .42); const k = rough ? .55 : .78; b.vx *= k; b.vz *= k; b.side *= .3; b.spin = 0; say('bounce', hard); } else b.vy = 0; } };
  return Object.assign(b, { mid, WIDE, POND, TREES, SHEEP });
})();
