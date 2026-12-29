// While he talks, your hands are free. Everything on him answers.
const Poke = (() => {
  const SAY = {
    hat: ['My hat! Do not look at the ears. They are hair.', 'That is how hats get lost.', 'Again. I mean, stop. I mean, again.'], ear: ['Men like this, too. It is well known.', 'A bit to the left. My other left.', 'I am not purring. It is your phone.'],
    whisker: ['Those are for measuring doors.', 'Please. I just had them done.', 'Ah... ah...'], nose: ['Boop yourself.', 'It is wet because I am healthy.', 'You have pressed my button. Nothing happens.'],
    lip: ['It is real. Pull it. Do not pull it.', 'My father had the same one. So did my mother.', 'It is older than me.'], tie: ['Easy. It is a clip-on.', 'I can not breathe. Do it again.', 'This is how they get you at the office.'],
    paw: ['That is a hand.', 'Now mine goes on top. Those are the rules.', 'Do not squeeze. Things come out.'], glass: ['It sings.', 'I could push it. I am only saying.', 'Do not play with my dinner.'] };
  const FACE = { hat: 'wide', ear: 'love', whisker: 'cross', nose: 'shut', lip: 'side', tie: 'wide', paw: 'stare', glass: 'follow' };
  const q = { k: null, at: -999, until: 0, n: {}, hy: 0, hv: 0, hr: 0, hs: 0, fly: false, tw: 0, rub: 0, tie: 0, paw: 0, ring: 0, sneeze: 0, hold: null, x: 0, y: 0 };
  const free = () => mode == 'talk' || mode == 'end' && m > 12, bare = () => acts('bare');
  function zone(x, y) { // what is under the finger
    if (hasGlass()) { const g = hisX(), w = drink == 'ice' ? 16 : 19, h = drink == 'ice' ? 42 : MH + 4; if (x > g - w && x < g + w + (drink == 'ice' ? 0 : 9) && y < CY + 9 && y > CY + 6 - h) return 'glass'; }
    if (who == 'norman') return Norman.zone(x, y);
    const [cx, cy] = catAt, a = x - cx, d = Math.abs(a), h = y - cy + 174; if (h < -4 || h > 176) return null;
    if (h < 34) return d > 24 && d < 46 ? 'ear' : d <= 26 && h > (bare() ? 24 : 2) ? bare() ? 'ear' : 'hat' : null; if (h < 50) return d < 50 ? bare() ? 'ear' : 'hat' : null;
    if (h < 98) { if (d < 9 && h > 64 && h < 79) return 'nose'; if (h > 66 && d >= 27 && d < 60) return 'whisker'; if (h > 77 && d < 27) return 'lip'; return d < 36 ? 'ear' : null; }
    if (d < 12 && h < 146) return 'tie'; return null; }
  function say(k, own, name, face) { const L = own || (who == 'norman' ? Norman.SAY : SAY)[k], n = q.n[who + k] = (q.n[who + k] || 0) + 1, t = L[(n - 1) % L.length]; q.f = face; q.k = k; q.at = T; q.until = T + (own ? 76 : 66); sayEl.className = 'vn live'; sayEl.dataset.who = name || NAME[who]; sayEl.textContent = t; sayEl.hidden = false; if (k != 'air') Snd.talk(k == 'hat' || k == 'tie'); if (!own && !ALL['poked' + who]) { ALL['poked' + who] = 1; save(); } hintEl.hidden = true; return n; }
  function back() { q.until = 0; q.k = null; if (mode == 'talk') showLine(); else sayEl.hidden = true; }
  function touch(k) {
    if (who == 'norman' && k != 'glass') { Norman.touch(k, q.x, q.y); if (q.k == k && T < q.until) { q.until = Math.max(q.until, T + 45); return; } say(k); return; }
    if (k == 'hat') { q.hv = -5.2 - Math.random(); q.hs = (Math.random() - .5) * .22; if (q.fly) { Feel.hit(.35); Snd.boop(500 - q.hy * 6); q.hy -= 1; q.at = T; q.until = Math.max(q.until, T + 50); return; } q.fly = true; Feel.hit(.5); Snd.boop(420); }
    if (k == 'ear') { const on = q.rub > 0; q.rub = Math.min(80, q.rub + 34); if (on) { q.until = Math.max(q.until, T + 40); return; } }
    if (k == 'whisker') { q.tw = 7; Feel.hit(.25); Snd.boop(880); } if (k == 'nose') { Feel.hit(.3); Snd.boop(620); } if (k == 'lip') { Feel.hit(.2); q.tw = 2; } if (k == 'tie') { q.tie = 1; Feel.hit(.55); Snd.boop(180); } if (k == 'paw') { q.paw = 1; Feel.hit(.3); Snd.boop(260); }
    if (k == 'glass') { q.ring = 1; const f = leftNow(); Feel.hit(.4); Snd.ding(drink == 'ice' ? 1500 - f * 500 : 1150 - f * 480); if (q.k == 'glass' && T < q.until) { q.until = T + 50; return; } } // the emptier the glass, the higher it sings
    const n = say(k, k == 'glass' && Mood.notes.length ? Mood.notes : null); if (k == 'whisker' && n % 3 == 0) q.sneeze = T + 26; }
  return { q, zone, touch, say, SAY, free, back,
    get face() { return q.sneeze && T < q.sneeze ? 'shut' : q.rub > 0 ? 'love' : T < q.until ? q.f || FACE[q.k] : null; }, get talking() { return T < q.at + 26 && T < q.until && q.k != 'glass' && q.k != 'air' && T % 8 < 4; },
    clear() { q.until = 0; q.k = null; q.rub = 0; q.hold = null; q.fly = false; q.hy = q.hv = q.hr = q.hs = 0; q.sneeze = 0; q.tw = 0; },
    down(x, y) { if (!free()) return false; const k = zone(x, y); if (!k) return false; q.hold = k; q.x = q.px = x; q.y = q.py = y; touch(k); return true; },
    move(x, y) { if (!q.hold || !free()) return; const d = Math.hypot(x - q.x, y - q.y); q.x = x; q.y = y; const k = zone(x, y); if (who == 'norman') { Norman.move(k, x, y, x - q.px, y - q.py); q.px = x; q.py = y; return; } if (q.hold == 'ear' && k == 'ear') { q.rub = Math.min(80, q.rub + d * .7); if (d > 1) q.until = Math.max(q.until, T + 40); } else if (k == 'whisker' && q.tw < 2 && d > 1) { q.tw = 6; Feel.hit(.18); Snd.boop(840 + Math.random() * 120); } }, // rub him, or play him like a harp
    up() { q.hold = null; },
    step() {
      if (q.fly) { q.hv += .42; q.hy += q.hv; q.hr += q.hs; if (q.hv > 0) q.hr *= .8; if (q.hy >= 0) { Feel.hit(Math.min(.7, .2 + q.hv / 9)); Snd.boop(200); q.hy = 0; q.hr = 0; q.fly = false; } }
      q.tw = q.tw < .3 ? 0 : q.tw * .9; q.tie = q.tie < .04 ? 0 : q.tie * .84; q.paw = q.paw < .04 ? 0 : q.paw * .9; q.ring = q.ring < .04 ? 0 : q.ring * .92; const was = q.rub; q.rub = Math.max(0, q.rub - 1);
      const purring = free() && (q.rub > 0 || acts('purr') && mode == 'talk'); if (was && !q.rub) Snd.purr(acts('purr') && mode == 'talk'); else if (q.rub && !was || q.rub && T % 15 == 0) Snd.purr(1); if (purring && T % 10 == 0) Feel.hum(.24 + .16 * sin(T / 15) + Math.min(.2, q.rub / 300));
      if (q.sneeze && T == q.sneeze) { q.sneeze = 0; q.k = 'nose'; q.at = T; sayEl.textContent = 'ACHOO!'; q.until = T + 40; jolt = 9; Feel.hit(1); Snd.sneeze(); if (!bare()) { q.fly = true; q.hv = -7; q.hs = .2; } for (let i = 0; i < 16; i++) bits.push({ x: catAt[0], y: catAt[1] - 96, vx: (Math.random() - .5) * 7, vy: -Math.random() * 3 + 1, c: '#c8e8ec', n: 22, r: 1 + i % 2 }); }
      if (q.until && T >= q.until && free()) back(); } };
})();
