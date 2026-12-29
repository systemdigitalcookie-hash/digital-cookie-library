// The race. The ball floats while you look up, drops, and then skims over a winding course. Metres and seconds.
// z is how far along, u is how far beside the middle of the course, x is where that is in the world, y is up.
const Ball = (() => {
  const b = { on: {}, trail: [] }, WIDE = 11, LOW = .8, C = 96, chunks = [];
  const mid = z => { const e = Math.max(0, Math.min(1, (z - 40) / 220)); return e * e * (3 - 2 * e) * (Math.sin(z / 95) * 26 + Math.sin(z / 41 + 1) * 6); }, slope = z => (mid(z + 2) - mid(z - 2)) / 4, bend = z => (slope(z + 4) - slope(z - 4)) / 8;
  const way = z => Math.sin(z / 47 + 2) * 4.6 + Math.sin(z / 19) * 1.6; // there is always a way through, and it wanders
  const say = (k, ...a) => b.on[k]?.(...a), put = (L, k, z, u, o) => L.push({ k, z, u, x: mid(z) + u, shake: 0, ...o });
  const pond = z => { const i = Math.floor((z - 330) / 460); return i < 0 ? null : { z: 330 + i * 460 + 60, x: mid(330 + i * 460 + 60) + (hash(i + 9) - .5) * 10, rx: 15, rz: 30 }; };
  function chunk(i) { if (i < 0) i = 0; if (chunks[i]) return chunks[i]; const L = chunks[i] = [], n0 = i * 12;
    for (let n = n0; n < n0 + 12; n++) for (const s of [-1, 1]) { const z = n * 8 + 3 + hash(n * 5 + s) * 4; if (z < 14) continue; put(L, 'tree', z, s * (WIDE + 3.5 + hash(n * 3 + s) * 3), { h: 8 + hash(n * 7 + s) * 5, c: (n + (s > 0)) % 2 }); if (n % 2) put(L, 'tree', z + 3, s * (WIDE + 11 + hash(n * 11 + s) * 6), { h: 11 + hash(n + s) * 4, c: n % 4 > 1 ? 1 : 0 }); }
    for (let r = i * 3; r < i * 3 + 3; r++) { const z = r * 32 + 8, q = r - 5; if (q < 0) continue; const t = hash(q * 17.3), c = way(z), g = 8.5 - 3 * Math.min(1, q / 60), after = q > 6 && (ramp(q - 1) || ramp(q - 2)), tall = u => { if (Math.abs(u) < WIDE + 1) put(L, 'tree', z + (hash(u + q) - .5) * 3, u, { h: 12, c: 2, red: true }); };
      if (q % 3 == 0 || hash(q * 5) > .7) put(L, 'pad', z + 16, way(z + 16)); if (after) continue; if (ramp(q)) { put(L, 'ramp', z, c); continue; } const s = hash(q * 3.1) > .5 ? 1 : -1;
      if (q < 4 || t < .28) { tall(c + s * g / 2); if (q > 4) tall(c - s * (g + 3)); } else if (t < .58) { tall(c + g / 2); tall(c - g / 2); } else if (t < .76) { for (let k = 0; k < 4; k++) { tall(c + g / 2 + k * 4.4); tall(c - g / 2 - k * 4.4); } } else for (const o of [-3.2, 3.4, 7]) put(L, 'sheep', z + o, c + o * s, { y: 0, vy: 0, i: q, face: o > 0 ? 1 : 0, wow: 0 }); }
    return L; }
  const ramp = q => q > 5 && q % 9 == 0;
  b.near = (a, z) => { const L = []; for (let i = Math.max(0, Math.floor(a / C)); i <= Math.floor(z / C); i++) for (const o of chunk(i)) if (o.z > a && o.z < z) L.push(o); return L; };
  b.tee = () => { Object.assign(b, { x: 0, u: 0, y: .12, z: 0, v: 0, vy: 0, lat: 0, t: 0, go: false, roll: false, down: false, steer: 0, glow: 0, row: 0, trail: [], hits: 0 }); };
  b.shoot = (p, face) => { b.tee(); b.go = true; b.p = p; b.v = 25 + 23 * p; b.vy = 9.6 + 2.4 * p; b.lat = Math.tanh(Math.sign(face) * Math.max(0, Math.abs(face) - .2)) * 5; };
  const meet = (o, d) => { const X = Math.abs(d);
    if (o.k == 'tree') { if (b.y > 4.4) { if (X < 2.6 && b.y < o.h) { o.shake = 1; say('leaves', o); } } else if (X < .6) { o.shake = 1; b.v *= .62; b.lat = (d < 0 ? -1 : 1) * 9; b.u = o.u + (d < 0 ? -.7 : .7); b.glow = 0; b.row = 0; b.hits++; say('tree', o, b.v); } else if (X < 1.9 && !b.roll) { b.row++; b.v += 2.6; o.shake = .3; say('close', b.row, d); } else if (X < 7) say('pass', X, d); }
    else if (b.roll) return; else if (o.k == 'pad') { if (X < 2.7 && b.y < 2.4) { b.v += 8.5 * Math.max(.25, 1 - Math.max(0, b.v - 44) / 34); b.glow = 1; say('pad'); } }
    else if (o.k == 'ramp') { if (X < 3.4 && b.y < 2) { b.vy = 13; b.v += 4; b.y = 1.9; b.glow = 1; say('ramp'); } }
    else if (o.k == 'sheep' && X < 1.25 && b.y < 1.9) { o.wow = 3; o.vy = 7; b.vy = 7.5; b.v *= .9; say('sheep', o); } };
  b.run = dt => { if (!b.go) return; b.t += dt; b.glow = Math.max(0, b.glow - dt * .9); const rough = Math.abs(b.u) > WIDE, z0 = b.z;
    b.v -= (b.roll ? 9 : 1.3 + b.v * .022 + b.z / 1500 + (rough && b.y < 2 ? 9 : 0)) * dt; b.v = Math.max(b.v, 0); if (b.v < 10 && b.down && !b.roll) { b.roll = true; say('tired'); } if (b.roll && b.v < .5) { b.go = false; say('stop'); return; }
    const grip = Math.min(1, b.v / 22), want = (b.steer * 20 - bend(b.z) * b.v * b.v * .33) * grip; b.lat += (want - b.lat) * Math.min(1, dt * 6.5); b.u += b.lat * dt; b.z += b.v * dt; if (Math.abs(b.u) > WIDE + 9) { b.u = Math.sign(b.u) * (WIDE + 9); b.lat *= -.5; }
    const floor = b.roll ? .14 : LOW; if (b.y > floor || b.vy > 0) { b.vy -= 9.2 * dt; b.y += b.vy * dt; } if (b.y <= floor && b.vy <= 0) { if (b.vy < -3) { say('land', -b.vy, !b.down); b.down = true; } b.vy = 0; b.y += (floor - b.y) * Math.min(1, dt * 9); } b.x = mid(b.z) + b.u;
    for (let i = Math.floor(z0 / C); i <= Math.floor(b.z / C); i++) for (const o of chunk(i)) { if (o.z > z0 && o.z <= b.z) meet(o, b.u - o.u); if (o.shake > .01) o.shake *= 1 - 3 * dt; if (o.vy || o.y > 0) { o.vy -= 14 * dt; o.y += o.vy * dt; if (o.y < 0) { o.y = 0; o.vy = 0; } } if (o.wow > 0) o.wow -= dt; }
    b.trail.push([b.x, b.y, b.z]); if (b.trail.length > 70) b.trail.shift(); };
  b.wet = () => { const p = pond(b.z); return p && ((b.x - p.x) / p.rx) ** 2 + ((b.z - p.z) / p.rz) ** 2 < 1; };
  b.tee(); return Object.assign(b, { mid, slope, bend, way, WIDE, pond, chunk });
})();
