// All sound is made here, live. You can not see the screen while you swing, so your ears and your hand get everything.
const Snd = (() => {
  let ac, out, noise, wind, night; const A = { get ac() { return ac; } };
  const env = (g, t, a, v, d) => { g.gain.setValueAtTime(.0001, t); g.gain.linearRampToValueAtTime(v, t + a); g.gain.exponentialRampToValueAtTime(.0001, t + a + d); };
  function tone(f, t, d, v, type = 'sine', to = f, a = .003) { const o = ac.createOscillator(), g = ac.createGain(); o.type = type; o.frequency.setValueAtTime(f, t); if (to != f) o.frequency.exponentialRampToValueAtTime(to, t + d); env(g, t, a, v, d); o.connect(g).connect(out); o.start(t); o.stop(t + a + d + .02); }
  function hiss(t, d, v, f, qq = 1, to = f, type = 'bandpass', a = .002) { const s = ac.createBufferSource(), b = ac.createBiquadFilter(), g = ac.createGain(); s.buffer = noise; s.loop = true; b.type = type; b.Q.value = qq; b.frequency.setValueAtTime(f, t); if (to != f) b.frequency.exponentialRampToValueAtTime(to, t + d); env(g, t, a, v, d); s.connect(b).connect(g).connect(out); s.start(t, Math.random()); s.stop(t + a + d + .02); }
  const loop = (f, qq, type, v = 0) => { const s = ac.createBufferSource(), b = ac.createBiquadFilter(), g = ac.createGain(); s.buffer = noise; s.loop = true; b.type = type; b.frequency.value = f; b.Q.value = qq; g.gain.value = v; s.connect(b).connect(g).connect(out); s.start(); g.f = b; return g; };
  A.wake = () => { try { if (!ac) { ac = new (window.AudioContext || webkitAudioContext)(); const lim = ac.createDynamicsCompressor(); lim.threshold.value = -9; lim.ratio.value = 8; lim.connect(ac.destination); out = ac.createGain(); out.gain.value = 1.5; out.connect(lim); noise = ac.createBuffer(1, ac.sampleRate * 2, ac.sampleRate); const d = noise.getChannelData(0); for (let i = 0; i < d.length; i++) d[i] = Math.random() * 2 - 1; wind = loop(700, 1.4, 'bandpass'); night = loop(420, .4, 'lowpass', .012); } if (ac.state != 'running') ac.resume(); } catch { } };
  A.sleep = () => { try { ac?.suspend(); } catch { } };
  const now = fn => (...a) => { if (ac && ac.state != 'suspended') fn(ac.currentTime + .004, ...a); };
  A.wind = (v, f) => { if (!ac) return; const t = ac.currentTime; wind.gain.setTargetAtTime(v, t, .02); wind.f.frequency.setTargetAtTime(f, t, .03); }; // the club in the air, and then the ball
  A.ready = now(t => { tone(660, t, .06, .16, 'triangle'); tone(990, t + .1, .14, .16, 'triangle'); });
  A.crack = now((t, p) => { hiss(t, .05, .5 + .5 * p, 3200, .8, 1400); hiss(t, .012, .9, 6000, .7); tone(1500 + 900 * p, t, .16 + .3 * p, .22 + .2 * p, 'triangle', 1150 + 700 * p); tone(190, t, .1, .7, 'sine', 70); }); // tock. The better the hit, the longer it rings
  A.thump = now((t, v) => { tone(150, t, .09, .6 * v, 'sine', 55); hiss(t, .06, .22 * v, 900, .8, 400); });
  A.knock = now((t, v) => { tone(420, t, .07, .5 * v, 'triangle', 260); tone(860, t, .04, .2 * v, 'square', 600); hiss(t + .02, .4, .14 * v, 4200, .6, 2600); });
  A.plip = now((t, k) => tone(700 + k * 160, t, .1, .3, 'sine', 1500 + k * 200)); A.plop = now(t => { tone(320, t, .16, .6, 'sine', 90); hiss(t, .35, .4, 1500, .7, 500); tone(500, t + .2, .1, .2, 'sine', 1100); });
  A.baa = now(t => { const o = ac.createOscillator(), l = ac.createOscillator(), lg = ac.createGain(), b = ac.createBiquadFilter(), g = ac.createGain(); o.type = 'sawtooth'; o.frequency.setValueAtTime(420, t); o.frequency.linearRampToValueAtTime(330, t + .55); l.frequency.value = 15; lg.gain.value = 40; l.connect(lg).connect(o.frequency); b.type = 'bandpass'; b.frequency.value = 1100; b.Q.value = 1.6; env(g, t, .04, .5, .55); o.connect(b).connect(g).connect(out); o.start(t); l.start(t); o.stop(t + .7); l.stop(t + .7); });
  A.count = now((t, n) => tone(520 * 2 ** (n * 3 / 12), t, .3, .2, 'triangle')); // one for every fifty metres
  A.star = now(t => [0, 4, 7, 12, 16].forEach((n, i) => tone(660 * 2 ** (n / 12), t + i * .08, .4, .16, 'triangle')));
  A.talk = now(t => { for (let i = 0; i < 4; i++) tone(250 + Math.random() * 130, t + i * .075, .055, .07, 'triangle', 230 + Math.random() * 150); });
  A.tick = now(t => tone(1800, t, .02, .1, 'square', 1200));
  return A;
})();
