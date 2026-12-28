// All sound is made here, live. No recordings. The tune is our own: a slow, late bar.
const Snd = (() => {
  let ac, out, mus, fx, slosh, fizz, stream, purr, rain, noise, wah, timer, next = 0, step = 0, mood = '';
  const A = { get ac() { return ac; }, radio: true };
  const env = (g, t, a, v, d) => { g.gain.setValueAtTime(0.0001, t); g.gain.linearRampToValueAtTime(v, t + a); g.gain.exponentialRampToValueAtTime(.0001, t + a + d); };
  function tone(f, t, d, v, type = 'sine', to = f, dest = fx, a = .004) { const o = ac.createOscillator(), g = ac.createGain(); o.type = type; o.frequency.setValueAtTime(f, t); if (to != f) o.frequency.exponentialRampToValueAtTime(to, t + d); env(g, t, a, v, d); o.connect(g).connect(dest); o.start(t); o.stop(t + a + d + .02); }
  function hiss(t, d, v, f, qq = 1, to = f, dest = fx, type = 'bandpass', a = .003) { const s = ac.createBufferSource(), b = ac.createBiquadFilter(), g = ac.createGain(); s.buffer = noise; s.loop = true; b.type = type; b.Q.value = qq; b.frequency.setValueAtTime(f, t); if (to != f) b.frequency.exponentialRampToValueAtTime(to, t + d); env(g, t, a, v, d); s.connect(b).connect(g).connect(dest); s.start(t, Math.random()); s.stop(t + a + d + .02); }
  const loop = (f, qq, type) => { const s = ac.createBufferSource(), b = ac.createBiquadFilter(), g = ac.createGain(); s.buffer = noise; s.loop = true; b.type = type; b.frequency.value = f; b.Q.value = qq; g.gain.value = 0; s.connect(b).connect(g).connect(out); s.start(); g.f = b; return g; };
  A.build = c => { // c: a real or an offline audio context
    ac = c; const lim = ac.createDynamicsCompressor(); lim.threshold.value = -10; lim.ratio.value = 8; lim.connect(ac.destination); out = ac.createGain(); out.gain.value = .9; out.connect(lim); fx = ac.createGain(); fx.gain.value = 3; fx.connect(out); mus = ac.createGain(); mus.gain.value = A.radio ? 1.5 : 0; wah = ac.createBiquadFilter(); wah.type = 'lowpass'; wah.frequency.value = 2600; mus.connect(wah).connect(out);
    noise = ac.createBuffer(1, ac.sampleRate * 2, ac.sampleRate); const d = noise.getChannelData(0); for (let i = 0; i < d.length; i++) d[i] = Math.random() * 2 - 1;
    slosh = loop(500, 1.2, 'bandpass'); stream = loop(900, 3, 'bandpass'); fizz = loop(6200, .5, 'highpass'); rain = loop(900, .4, 'lowpass'); rain.gain.value = .02;
    purr = ac.createGain(); purr.gain.value = 0; const am = ac.createGain(), o = ac.createOscillator(), l = ac.createOscillator(), lg = ac.createGain(); o.type = 'sawtooth'; o.frequency.value = 52; l.type = 'square'; l.frequency.value = 24; am.gain.value = .5; lg.gain.value = .5; l.connect(lg).connect(am.gain); const lp = ac.createBiquadFilter(); lp.frequency.value = 420; o.connect(am).connect(lp).connect(purr).connect(out); o.start(); l.start(); next = ac.currentTime + .15; };
  A.wake = () => { try { if (!ac) { A.build(new (window.AudioContext || webkitAudioContext)()); timer = setInterval(() => { if (ac.state == 'running') A.play(ac.currentTime + .35); }, 90); } if (ac.state != 'running') ac.resume(); } catch { } };
  A.sleep = () => { try { ac?.suspend(); } catch { } };
  A.tune = () => { A.radio = !A.radio; if (ac) mus.gain.setTargetAtTime(A.radio ? 1.5 : 0, ac.currentTime, .1); };
  A.mood = m => { mood = m; if (ac) { wah.frequency.setTargetAtTime(m == 'shake' ? 900 : m == 'soft' ? 1500 : 2600, ac.currentTime, .3); } };
  /* the tune: eight bars, two chords in some of them, swung */
  const hz = n => 440 * 2 ** ((n - 69) / 12), CH = [[41, [57, 60, 64, 67]], [41, [57, 60, 64, 67]], [40, [55, 59, 62, 66]], [45, [55, 61, 64, 70]], [38, [53, 57, 60, 64]], [38, [53, 57, 60, 64]], [36, [51, 55, 58, 62]], [41, [51, 57, 60, 62]], [46, [57, 60, 62, 65]], [46, [57, 60, 62, 65]], [46, [56, 60, 61, 65]], [39, [55, 58, 61, 65]], [45, [55, 60, 64, 67]], [38, [54, 60, 63, 65]], [43, [53, 58, 62, 65]], [36, [52, 58, 62, 64]]]; // one for each half bar
  const BEAT = 60 / 74;
  A.play = until => { while (next < until) { const s = step % 64, eighth = s % 2, h = Math.floor(s / 4) % 16, in4 = s % 4, [b, c] = CH[h], round = Math.floor(step / 64), r = k => hash(step * 3.1 + k), t = next, soft = mood == 'soft';
      if (in4 == 0 || in4 == 3 && r(1) < .35) c.forEach((n, i) => { tone(hz(n), t + i * .012, 1.5, .05, 'sine', undefined, mus, .012); tone(hz(n) * 2, t + i * .012, .5, .012, 'triangle', undefined, mus, .006); });
      if (!eighth) { const n = in4 == 0 ? b : r(2) < .5 ? b + 7 : CH[(h + 1) % 16][0] + (r(3) < .5 ? 1 : -1); tone(hz(n), t, .55, .17, 'triangle', undefined, mus, .012); }
      if (!soft) { hiss(t, .07, eighth ? .014 : .022, 6500, .6, 6500, mus, 'highpass'); if (in4 == 2) hiss(t, .2, .035, 2600, .5, 1800, mus, 'bandpass', .03); }
      if (round % 3 != 2 && r(5) < (eighth ? .2 : .32)) { const n = c[Math.floor(r(6) * 4)] + 12 + (r(7) < .2 ? 2 : 0); tone(hz(n), t, .9, .05, 'sine', undefined, mus, .01); tone(hz(n) * 3, t, .16, .008, 'sine', undefined, mus); }
      next += BEAT * (eighth ? .38 : .62); step++; } };
  /* the bar */
  const now = fn => (...a) => { if (!ac || ac.state == 'suspended' && !A.test) return; fn(ac.currentTime + .005, ...a); };
  A.rattle = now((t, v, side) => { const k = side ? .8 : 1.15; for (let i = 0; i < 3; i++) { const u = t + i * .018 + Math.random() * .012; hiss(u, .05, .22 * v, (3200 + Math.random() * 2600) * k, 3); tone((1900 + Math.random() * 1700) * k, u, .06, .06 * v, 'sine'); } hiss(t, .1, .2 * v, 480 * k, 1.2); });
  A.clink = now((t, v) => { const f = 2100 + Math.random() * 1900; tone(f, t, .07, .07 * v, 'sine'); tone(f * 1.52, t, .04, .03 * v, 'sine'); hiss(t, .025, .1 * v, 5000, 2); }); // one ice cube on the glass
  A.slosh = v => { if (!ac) return; const t = ac.currentTime; slosh.gain.setTargetAtTime(v * .4, t, .08); slosh.f.frequency.setTargetAtTime(420 + Math.sin(t * 5) * 160, t, .05); };
  A.stream = (v, full) => { if (!ac) return; const t = ac.currentTime; stream.gain.setTargetAtTime(v * .55, t, .04); stream.f.frequency.setTargetAtTime(500 + full * 1500 + Math.random() * 160, t, .03); if (v > .1 && Math.random() < .5) tone(300 + full * 420 + Math.random() * 90, t, .05, .035, 'sine', 460 + full * 600); }; // the note climbs as the glass fills, like a real one
  A.fizz = v => { if (!ac) return; fizz.gain.setTargetAtTime(v * .05, ac.currentTime, .15); if (Math.random() < v * .6) tone(2600 + Math.random() * 3800, ac.currentTime, .012, .018, 'sine'); }; // foam: thousands of small bubbles, bursting
  A.right = now(t => { [1568, 2093, 2637].forEach((f, i) => tone(f, t + i * .07, .5, .07, 'sine')); });
  A.purr = on => { if (ac) purr.gain.setTargetAtTime(on ? .3 : 0, ac.currentTime, .25); };
  A.lid = now(t => { tone(1500, t, .05, .12, 'triangle', 900); hiss(t, .04, .12, 2400, 2); tone(210, t + .03, .09, .2, 'sine', 120); });
  A.pour = now(t => { hiss(t, .95, .1, 700, 2.5, 1700); for (let i = 0; i < 9; i++) tone(300 + i * 45 + Math.random() * 60, t + .06 + i * .095, .07, .07, 'sine', 520 + i * 50); tone(2300, t + 1.05, .12, .05, 'sine'); });
  A.slide = now(t => { hiss(t, .28, .09, 900, 1, 500); tone(1750, t + .28, .16, .07, 'sine'); tone(170, t + .28, .08, .16, 'sine', 110); });
  A.gulp = now(t => { for (let i = 0; i < 3; i++) tone(170, t + i * .24, .12, .22, 'sine', 330); });
  A.talk = now((t, loud) => { for (let i = 0; i < 4; i++) tone((250 + Math.random() * 130 + (loud ? 120 : 0)) * (A.low ? .5 : 1), t + i * .075, .055, loud ? .06 : .035, 'triangle', 230 + Math.random() * 150); });
  A.street = now(t => { for (let i = 0; i < 4; i++) tone(440 + Math.random() * 160, t + i * .085, .06, .03, 'sine'); });
  A.meow = now(t => { const o = ac.createOscillator(), b = ac.createBiquadFilter(), g = ac.createGain(); o.type = 'sawtooth'; o.frequency.setValueAtTime(430, t); o.frequency.linearRampToValueAtTime(760, t + .22); o.frequency.linearRampToValueAtTime(390, t + .8); b.type = 'bandpass'; b.Q.value = 2.5; b.frequency.setValueAtTime(700, t); b.frequency.linearRampToValueAtTime(1700, t + .3); b.frequency.linearRampToValueAtTime(600, t + .8); env(g, t, .07, .4, .75); o.connect(b).connect(g).connect(fx); o.start(t); o.stop(t + .9); });
  A.boom = now(t => { tone(120, t, .5, .5, 'sine', 40); hiss(t, .5, .45, 1200, .5, 300); hiss(t + .1, 1.6, .16, 5200, .6, 7500, fx, 'highpass'); for (let i = 0; i < 8; i++) tone(500 + Math.random() * 900, t + .5 + i * .12, .07, .06, 'sine', 300); });
  A.crash = now(t => { hiss(t, .3, .35, 4200, .8, 6500); for (let i = 0; i < 9; i++) tone(1800 + Math.random() * 3200, t + i * .035, .18, .07, 'sine'); });
  A.zoom = now(t => { for (let i = 0; i < 12; i++) hiss(t + i * .07, .04, .16, 700 + i % 2 * 300, 2); });
  A.end = now(t => { [60, 64, 67, 71, 74].forEach((n, i) => tone(hz(n), t + i * .13, 1.4, .1, 'triangle')); });
  A.glug = now((t, k) => { tone(170 * k + 60 + Math.random() * 40, t, .11, .2, 'sine', 330 * k + 60); });
  A.click = now(t => { hiss(t, .012, .3, 3400, 3); tone(1250, t, .018, .12, 'square', 700); });
  A.crackle = now((t, v) => { for (let i = 0; i < 4; i++) hiss(t + Math.random() * .07, .006 + Math.random() * .012, .22 * v, 3000 + Math.random() * 5000, 2); });
  A.thud = now(t => { tone(130, t, .16, .5, 'sine', 55); hiss(t, .05, .35, 700, 1); tone(900, t + .02, .12, .03, 'triangle', 860); });
  A.boing = now(t => { for (let i = 0; i < 5; i++) tone(420 + (i % 2) * 130, t + i * .06, .07, .07 / (1 + i * .5), 'triangle', 480); });
  A.heart = now((t, v) => { tone(66, t, .2, .55 * v, 'sine', 42); tone(132, t, .08, .12 * v, 'sine', 80); });
  A.ding = now((t, f) => { tone(f, t, .9, .09, 'sine'); tone(f * 2.76, t, .4, .035, 'sine'); hiss(t, .012, .08, 5200, 2); });
  A.tok = now((t, v) => { tone(190, t, .09, .34 * v, 'sine', 90); tone(620, t, .03, .1 * v, 'triangle', 300); hiss(t, .03, .16 * v, 1300, 1.4); }); // glass on wood
  A.boop = now((t, f) => tone(f, t, .09, .1, 'triangle', f * 1.5));
  A.sneeze = now(t => { hiss(t, .22, .4, 2600, .7, 900); tone(520, t, .2, .16, 'sawtooth', 190); });
  A.creak = now((t, k) => tone(260 + k * 700, t, .09, .05, 'sawtooth', 300 + k * 900));
  return A;
})();
