// What the drink does to him. No words: he drinks, and his body answers. Every move you made is one habit, and habits mix.
const Mood = (() => {
  let on = {}, k = 0, at = 0, hop = 0, hopAt = 0, air = [], pal = [], notes = [];
  const LEN = 58, tt = () => T - late, age = () => tt() - at, busy = () => mode == 'feel' || mode == 'talk' && round > 0, has = n => on[n] || 0;
  const HEAD = [[-30, -96], [-9, -127], [30, -97], [9, -122], [-22, -150], [14, -158], [1, -112], [-2, -146]], BODY = [[-36, -44], [33, -58], [44, -30], [-47, -26], [27, -32]], COAT2 = [[-27, -40], [25, -52], [30, -28]], TV = [[-40, -126], [-41, -92], [36, -84], [-20, -134], [10, -134], [-12, -104], [8, -114]];
  function set() { // the drink decides
    on = {}; at = T; k = 1; hop = 0; hopAt = T + 8; air = []; notes = [];
    if (drink == 'ice') { const d = Ice.did, n = v => v >= .3 ? .55 + .45 * Math.min(1, v) : 0; pal = Ice.colors(); if (style == 'boom') on = { wet: 1 }; else { on = { cold: n(d.hard), shine: n(d.side), hic: n(d.up), spin: n(d.swirl), dots: n(d.push), wave: n(d.lie) }; if (!Object.values(on).some(v => v)) on[style == 'layers' ? 'calm' : 'bounce'] = 1; } }
    else { pal = ['#f8c05a', '#fff8ea']; on = { [{ flat: 'droop', nice: 'bounce', foam: 'puff', cloud: 'jump', spill: 'peek' }[style]]: 1 }; }
    notes = drink == 'ice' ? Ice.notes() : brew.fill < .4 ? [POUR.less[round]] : [];
    if (has('shine')) [0, 1, 2].forEach(i => setTimeout(() => mode == 'feel' && Snd.ding(1100 + i * 330), i * 90)); if (has('wave')) Snd.boing(); if (has('calm') || on.bounce && style == 'nice') Snd.purr(1); if (has('jump')) { Snd.boing(); Feel.hit(.8); } if (has('droop')) { Snd.boop(210); Feel.hit(.3); }
  }
  function clear() { on = {}; k = 0; air = []; notes = []; }
  function hic() { const [x, y] = catAt; hop = 1; Feel.hit(.55); Snd.boop(640 + Math.random() * 160); if (who == 'gary' && !acts('bare') && !Poke.q.fly && has('hic') > .7) { Poke.q.fly = true; Poke.q.hv = -3.4; Poke.q.hs = (Math.random() - .5) * .1; } for (let i = 0; i < 2 + (mode == 'feel'); i++) air.push({ x: x + 4 + i * 4, y: y - 86 - i * 5, r: 2 + Math.random() * 4 | 0, s: Math.random() * 6, v: .8 + Math.random() * .7, n: 34 + Math.random() * 30 }); }
  function step() {
    if (!busy()) { if (k) clear(); return; } const a = T - at, big = mode == 'feel'; k += ((big ? 1 : .34) - k) * .12; hop *= .74; if (hop < .03) hop = 0;
    if (has('hic') && T >= hopAt) { hic(); hopAt = T + (big ? 17 : 80 + Math.random() * 50 | 0); }
    if (has('cold') && (big ? a > 4 && T % 2 == 0 : T % 90 < 12 && T % 2 == 0)) { Feel.hit(big ? .16 : .06); if (T % 4 == 0) Snd.clink(big ? .22 : .08, .8); }
    if (has('cold') && big && who == 'norman') Norman.q.snow = .4;
    if (has('spin') && big && a % 20 == 6) { Feel.hit(.2); Snd.boop(420 - a * 3); }
    if (has('dots') && big && a % 4 == 2 && a / 4 < HEAD.length + BODY.length) { Snd.pop(1); Feel.hit(.14); }
    if (has('wave') && big && a % 12 == 0) Feel.hit(.18); if ((has('calm') || has('bounce')) && big && T % 10 == 0) Feel.hum(.24);
    if (has('puff') && a == 26) { jolt = 6; Feel.hit(.9); Snd.sneeze(); for (let i = 0; i < 26; i++) bits.push({ x: catAt[0], y: catAt[1] - 94, vx: (Math.random() - .5) * 8, vy: -Math.random() * 4, c: i % 3 ? '#fff8ea' : '#e2caa0', n: 26 + Math.random() * 14, r: 1 + i % 3 }); }
    if (has('wet') && big && a > 9 && a < 40 && a % 2 == 0) { Feel.hit(.3); Snd.pop(.6); for (let i = 0; i < 5; i++) { const s = i % 2 ? 1 : -1; bits.push({ x: catAt[0] + s * 34, y: catAt[1] - 100 - Math.random() * 40, vx: s * (3 + Math.random() * 5), vy: -2 - Math.random() * 3, c: pal[i % pal.length] || '#8fd0e0', n: 24, r: 2 }); } }
    air = air.filter(b => { b.y -= b.v; b.x += sin(T / 6 + b.s) * .5; if (--b.n > 0) return true; Snd.pop(.5); return false; });
  }
  const pose = () => { const p = { x: 0, y: 0, rot: 0, hx: 0, hy: 0, hr: 0 }; if (!k || !busy()) return p; const t = age(), up = Math.min(1, t / 7) * k, s = Math.sin; let v;
    if (v = has('cold') * up) { p.x += Math.round(s(t * 2.6) * 1.6 * v); p.y += 4 * v; p.hy += 5 * v; p.hx += Math.round(s(t * 2.6 + 2) * 1.6 * v); }
    if (v = has('spin') * up) { const a = t * .19; p.hx += Math.cos(a) * 11 * v; p.hy += s(a) * 5 * v; p.hr += Math.cos(a) * .17 * v; p.x += Math.cos(a - .7) * 6 * v; p.rot += Math.cos(a - .7) * .05 * v; }
    if (v = has('shine') * up) { p.y -= 4 * v; p.hy -= 3 * v; p.rot += s(t / 8) * .035 * v; p.hr += s(t / 8 + .6) * .05 * v; }
    if (v = has('wave') * up) p.x += s(t * .16) * 3 * v; if (v = has('dots') * up) p.hr += s(t / 7) * .1 * v;
    if (v = has('calm') * up) { p.hy += 2 + s(t / 11) * 2 * v; p.y += s(t / 11) * 1.5; p.hr += .05 * v; } if (v = has('bounce') * up) { p.y -= Math.abs(s(t * .24)) * 7 * v; p.rot += s(t * .24) * .045 * v; p.hr -= s(t * .24) * .06 * v; }
    if (v = has('droop') * up) { p.hy += 9 * v; p.hr += .13 * v; p.y += 3 * v; } if (v = has('peek') * up) { p.hx += 12 * v; p.hy += (5 + s(t / 6) * 2) * v; p.hr += .16 * v; } if (has('jump')) { const u = Math.min(1, t / 15); p.y -= s(u * Math.PI) * 10; p.hy -= s(u * Math.PI) * 8; }
    if (has('puff') && t < 26) { const u = ease(t / 24); p.hy -= u * 6; p.hr -= u * .1; } else if (has('puff')) { const u = Math.max(0, 1 - (t - 26) / 12); p.hy += u * 10; p.hr += u * .14; }
    if (has('wet') && t > 9 && t < 42) { const u = Math.min(1, (t - 9) / 5) * Math.min(1, (42 - t) / 7); p.hr += s(t * 1.7) * .3 * u; p.hx += s(t * 1.7) * 7 * u; p.x -= s(t * 1.7 - .8) * 4 * u; }
    if (hop) { p.y -= hop * 5; p.hy -= hop * 8; } return p; };
  const bend = y => { const v = has('wave') * k; return v ? Math.round(sin(y * .085 + tt() * .3) * 7 * v * Math.min(1, Math.max(0, -y) / 70)) : 0; }; // he is water, from the collar up
  function img(c, x, y) { if (!busy() || !has('wave') || k < .05) { ctx.drawImage(c, x, y); return; } const n = c.height; for (let a = 0; a < n;) { let b = a + 1; const d = bend(y + a); while (b < n && bend(y + b) == d) b++; ctx.drawImage(c, 0, a, c.width, b - a, x + d, y + a, c.width, b - a); a = b; } }
  const spot = ([x, y], i) => { const g = Math.min(1, Math.max(0, (age() - 2 - i * 4) / 5)); if (!g) return; const r = Math.round((3 + i % 3) * (g < 1 ? g * 1.35 : 1)), c = pal[i % pal.length] || NEON; disc(DARK, x, y, r + 1); disc(c, x, y, r); R('#ffffff', x - (r >> 1), y - (r >> 1), Math.max(1, r >> 1), 1); };
  const spots = part => { if (!busy() || !has('dots')) return; const L = who == 'norman' ? part ? TV : COAT2 : part ? HEAD : BODY; L.forEach((q, i) => spot(q, part ? i : i + 6)); };
  const star = (x, y, r, c) => { x = Math.round(x); y = Math.round(y); R(c, x - r, y, r * 2 + 1, 1); R(c, x, y - r, 1, r * 2 + 1); if (r > 1) R('#ffffff', x, y); }, ring = (x, y, r) => { for (let i = 0; i < 20; i++) R('#d8f4ff', x + Math.cos(i * .314) * r, y + sin(i * .314) * r, 1, 1); R('#ffffff', x - r * .4, y - r * .5, Math.max(1, r / 3 | 0), 1); };
  const orbit = (x, y, front) => { const v = has('spin'); if (!v) return; for (let i = 0; i < 5; i++) { const a = tt() * .15 + i * 1.257, z = sin(a); if ((z > 0) != front) continue; star(x + Math.cos(a) * 52, y - 138 + z * 11, (z > 0 ? 4 : 2), i % 2 ? '#ffe08a' : pal[i % pal.length] || NEON); } };
  function behind(x, y) { if (!busy()) return; const v = has('shine') * (.35 + .65 * k); if (v) { ctx.save(); ctx.globalCompositeOperation = 'lighter'; const c = pal[0] || '#ffe08a', r = Math.max(W, 180); for (let i = 0; i < 9; i++) { const a = i * .698 + tt() * .012, b = a + .16; ctx.globalAlpha = .17 * v * (i % 2 ? 1 : .7); ctx.fillStyle = i % 2 ? c : '#ffe6a8'; ctx.beginPath(); ctx.moveTo(x, y - 95); ctx.lineTo(x + Math.cos(a) * r, y - 95 + sin(a) * r); ctx.lineTo(x + Math.cos(b) * r, y - 95 + sin(b) * r); ctx.fill(); } ctx.restore(); Ice.halo(x, y - 95, 96, c, .75 * v); } if (k > .5) orbit(x, y, false); }
  function front(x, y) { if (!busy()) return; const t = tt(); let v; if (k > .5) orbit(x, y, true);
    if (v = has('shine')) for (let i = 0; i < 7; i++) { const u = (t + i * 13) % 40; if (u < 14) star(x + (hash(i * 7 + ((t + i * 13) / 40 | 0)) - .5) * 124, y - 20 - hash(i * 3 + ((t + i * 13) / 40 | 0) * 5) * 140, 1 + Math.round(sin(u / 14 * 3.14) * 3), i % 2 ? '#fff4c0' : pal[0] || NEON); }
    if (v = has('cold')) for (let i = 0; i < 4; i++) { const u = (t + i * 12) % 48; if (age() < i * 12) continue; ctx.globalAlpha = .85 * (1 - u / 48); for (const [a, b, r] of [[0, 0, 3], [5, -3, 2], [-4, 2, 2]]) disc('#e6f6fb', Math.round(x + 12 + u * .9 + a), Math.round(y - 84 - u * .45 + b + sin(u / 6 + i) * 2), r + (u / 8 | 0)); ctx.globalAlpha = 1; }
    if (v) for (let i = 0; i < 10; i++) { const u = (t * .8 + hash(i) * 150) % 150; R('#ffffff', x - 62 + hash(i + 20) * 124 + sin(t / 9 + i) * 4, y - 165 + u, 1 + i % 2, 1 + i % 2); }
    if (has('droop') && age() > 12 && mode == 'feel') { const u = (age() - 12) % 26; R('#8fd0e0', x + 44, y - 128 + u * 1.2, 3, 5); R('#ffffff', x + 44, y - 127 + u * 1.2, 1, 2); }
    air.forEach(b => ring(Math.round(b.x), Math.round(b.y), b.r)); }
  const face = () => { if (mode != 'feel') return null; const a = T - at; return has('wet') ? a < 10 ? 'stare' : 'shut' : hop > .35 ? 'shut' : has('spin') ? 'dizzy' : has('shine') ? 'star' : has('cold') ? 'wide' : has('hic') ? 'stare' : has('dots') ? a / 12 & 1 ? 'fl' : 'fr' : has('wave') ? 'happy' : has('calm') || has('bounce') ? 'love' : has('droop') ? 'sad' : has('puff') ? a < 26 ? 'shut' : 'happy' : has('jump') ? 'wide' : 'follow'; };
  const act = () => !busy() ? '' : (has('cold') ? ' brr' : '') + (mode != 'feel' ? '' : (has('cold') ? ' blue' : '') + (has('wet') ? ' wet' + (round == 2 ? ' bare' : '') : '') + (has('puff') && T - at < 26 || has('bounce') && style == 'nice' || has('jump') ? ' foamy' : '') + (has('jump') ? ' fluff' : ''));
  return { LEN, set, clear, step, pose, bend, img, spots, behind, front, face, act, get jaw() { return busy() && has('cold') && (mode == 'feel' || T % 90 < 14) && T % 4 < 2; }, get notes() { return notes; }, get on() { return on; }, get k() { return k; } };
})();
