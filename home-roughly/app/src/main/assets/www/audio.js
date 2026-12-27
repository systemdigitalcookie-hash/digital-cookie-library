// Original music and sounds, composed for this game and synthesised live. No samples or recordings are used.
// Melody notation: note.length, in eighth notes. '-' is a rest. One string per bar.
const SONGS = {
  road: { bpm: 108, beats: 4, lead: 'pluck', style: 'drive', chords: 'G D Em C G D C D Em C G D C D G G', tune: ['B4.2 D5.1 B4.1 A4.1 G4.1 B4.2', 'A4.3 F#4.1 A4.2 D5.2', 'E5.2 D5.1 B4.1 G4.2 B4.2', 'C5.1 B4.1 A4.1 G4.1 E4.4', 'B4.2 D5.1 B4.1 A4.1 G4.1 D5.2', 'F#5.3 E5.1 D5.2 A4.2', 'E5.2 D5.1 C5.1 B4.2 C5.2', 'A4.6 -.2', 'G5.3 F#5.1 E5.2 B4.2', 'E5.3 D5.1 C5.2 G4.2', 'D5.2 B4.1 G4.1 B4.2 D5.2', 'A4.1 B4.1 A4.1 F#4.1 D4.4', 'E4.1 G4.1 C5.2 E5.2 D5.1 C5.1', 'F#5.2 E5.1 D5.1 A4.2 F#4.2', 'G4.2 B4.1 D5.1 G5.4', '-.8'] },
  pickle: { bpm: 96, beats: 3, lead: 'reed', style: 'waltz', chords: 'D A Bm G D G A A G A D Bm Em A D D', tune: ['F#4.2 A4.2 D5.2', 'C#5.4 A4.2', 'B4.2 D5.2 F#5.2', 'E5.2 D5.2 B4.2', 'A4.3 B4.1 A4.2', 'G4.2 B4.2 D5.2', 'C#5.2 B4.2 A4.2', 'E5.4 -.2', 'D5.2 G5.2 F#5.2', 'E5.4 C#5.2', 'D5.2 A4.2 F#4.2', 'B4.4 D5.2', 'G4.2 B4.2 E5.2', 'C#5.2 D5.2 E5.2', 'D5.6', '-.6'] },
  dust: { bpm: 78, beats: 4, lead: 'pluck', style: 'dusty', swing: .16, chords: 'Am Am Dm Am F G Am Am Dm Am F E Am G Am Am', tune: ['A4.3 C5.1 E5.4', 'D5.1 C5.1 A4.4 -.2', 'F5.3 E5.1 D5.2 A4.2', 'C5.2 A4.6', 'A4.2 C5.2 F5.2 E5.2', 'D5.3 B4.1 G4.4', 'A4.1 B4.1 C5.2 E5.4', '-.8', 'F5.2 D5.2 A4.2 D5.2', 'E5.3 C5.1 A4.4', 'C5.2 A4.2 F4.2 A4.2', 'G#4.4 B4.4', 'C5.2 B4.1 A4.1 E4.4', 'G4.2 B4.2 D5.4', 'A4.8', '-.8'] },
  maple: { bpm: 84, beats: 4, lead: 'flute', style: 'pick', chords: 'F C Dm Bb F Bb C C Bb C Am Dm Gm C F F', tune: ['C5.3 A4.1 F4.2 A4.2', 'G4.4 C5.2 E5.2', 'F5.3 E5.1 D5.4', 'D5.1 C5.1 Bb4.2 F4.4', 'A4.2 C5.2 F5.2 C5.2', 'D5.4 Bb4.4', 'C5.2 G4.2 E4.2 G4.2', 'C5.6 -.2', 'D5.2 F5.2 Bb4.4', 'E5.3 D5.1 C5.4', 'C5.2 E5.2 A4.4', 'D5.2 A4.2 F4.4', 'G4.2 Bb4.2 D5.4', 'E5.2 D5.2 C5.1 Bb4.1 G4.2', 'F4.2 A4.2 F5.4', '-.8'] },
  fizz: { bpm: 112, beats: 4, lead: 'keys', style: 'pick', chords: 'C Am F G C Am F G F G Em Am F G C C', tune: ['G4.1 C5.1 E5.2 D5.1 C5.1 E5.2', 'A4.1 C5.1 E5.2 C5.4', 'A4.1 C5.1 F5.2 E5.1 D5.1 C5.2', 'D5.2 B4.2 G4.4', 'G4.1 C5.1 E5.2 D5.1 C5.1 E5.2', 'C5.2 E5.2 A5.4', 'F5.2 E5.1 C5.1 A4.4', 'B4.2 D5.2 G5.4', 'A5.3 G5.1 F5.2 C5.2', 'G5.3 F5.1 D5.2 B4.2', 'E5.2 G5.2 B4.4', 'C5.2 B4.1 A4.1 E5.4', 'F5.2 C5.2 A4.2 C5.2', 'D5.2 E5.1 D5.1 B4.4', 'C5.8', '-.8'] },
  far: { bpm: 66, beats: 4, lead: 'flute', style: 'lofi', chords: 'Gmaj7 Em7 Cmaj7 D7 Gmaj7 Bm7 Cmaj7 D7 Em7 Bm7 Cmaj7 Gmaj7 Am7 D7 Gmaj7 Gmaj7', tune: ['D5.4 B4.4', 'G4.2 B4.2 E5.4', 'E5.3 D5.1 C5.4', 'A4.8', 'B4.2 D5.2 G5.4', 'F#5.3 D5.1 B4.4', 'C5.2 E5.2 G4.4', 'F#4.4 A4.4', 'G5.4 E5.4', 'D5.2 F#5.2 B4.4', 'E5.3 D5.1 C5.2 G4.2', 'B4.8', 'C5.2 E5.2 A4.4', 'D5.2 C5.2 A4.2 F#4.2', 'G4.8', '-.8'] },
  home: { bpm: 72, beats: 4, lead: 'keys', style: 'lofi', swing: .14, chords: 'Cmaj7 Am7 Dm7 G7 Em7 Am7 Fmaj7 G7 Fmaj7 Em7 Dm7 Cmaj7 Fmaj7 G7 Cmaj7 Cmaj7', tune: ['E5.3 D5.1 B4.4', 'C5.2 A4.2 E4.4', 'F4.2 A4.2 D5.4', 'B4.6 -.2', 'G4.2 B4.2 E5.4', 'C5.3 B4.1 A4.4', 'A4.2 C5.2 E5.2 C5.2', 'D5.8', 'C5.2 A4.2 F4.4', 'B4.2 G4.2 E4.4', 'A4.2 F4.2 D5.4', 'E5.4 G4.4', 'A4.1 C5.1 E5.2 A5.4', 'G5.2 F5.2 D5.4', 'E5.8', '-.8'] },
};
const PC = { C: 0, 'C#': 1, D: 2, 'D#': 3, E: 4, F: 5, 'F#': 6, G: 7, 'G#': 8, A: 9, Bb: 10, B: 11 };
const midi = n => { const m = n.match(/^([A-G][#b]?)(\d)$/); return PC[m[1]] + 12 * (+m[2] + 1); };
const freq = m => 440 * 2 ** ((m - 69) / 12);
function chord(c) { const m = c.match(/^([A-G][#b]?)(m(?!aj))?(maj7|7)?$/), r = PC[m[1]], n = [0, m[2] ? 3 : 4, 7]; if (m[3]) n.push(m[3] == 'maj7' ? 11 : 10); return { root: 36 + r + (r < 4 ? 12 : 0), notes: n.map(i => { let q = 48 + r + i; while (q < 52) q += 12; while (q > 65) q -= 12; return q; }).sort((a, b) => a - b) }; }

class Band {
  constructor(ac, out) {
    this.ac = ac; this.strings = {}; this.tone = ac.createBiquadFilter(); this.tone.type = 'lowpass'; this.tone.frequency.value = 5200;
    const comp = ac.createDynamicsCompressor(); comp.threshold.value = -16; comp.ratio.value = 3; this.tone.connect(comp); comp.connect(out);
    const len = ac.sampleRate * 1.6, ir = ac.createBuffer(2, len, ac.sampleRate); for (let c = 0; c < 2; c++) { const d = ir.getChannelData(c); for (let i = 0; i < len; i++) d[i] = (Math.random() * 2 - 1) * (1 - i / len) ** 3; }
    this.verb = ac.createConvolver(); this.verb.buffer = ir; const wet = ac.createGain(); wet.gain.value = .5; this.verb.connect(wet); wet.connect(this.tone);
    this.noise = ac.createBuffer(1, ac.sampleRate, ac.sampleRate); const n = this.noise.getChannelData(0); for (let i = 0; i < n.length; i++) n[i] = Math.random() * 2 - 1;
  }
  string(m) { // plucked string, Karplus-Strong
    if (this.strings[m]) return this.strings[m]; const sr = this.ac.sampleRate, p = sr / freq(m) - .5, N = Math.floor(p), len = Math.floor(sr * 1.8), b = this.ac.createBuffer(1, len, sr), d = b.getChannelData(0), fr = p - N, damp = m > 70 ? .992 : .996;
    let low = 0; for (let i = 0; i <= N; i++) { low = low * .55 + (Math.random() * 2 - 1) * .45; d[i] = low; } for (let i = N + 2; i < len; i++) { const a = d[i - N] * (1 - fr) + d[i - N - 1] * fr, c = d[i - N - 1] * (1 - fr) + d[i - N - 2] * fr; d[i] = (a + c) * .5 * damp; }
    let pk = 0; for (const v of d) pk = Math.max(pk, Math.abs(v)); for (let i = 0; i < len; i++) d[i] = d[i] / pk * Math.min(1, (len - i) / 4000); return this.strings[m] = b;
  }
  env(bus, t, dur, vol, a, r, send = .3) { const g = this.ac.createGain(); g.gain.setValueAtTime(0, t); g.gain.linearRampToValueAtTime(vol, t + a); g.gain.setValueAtTime(vol, Math.max(t + a, t + dur - .02)); g.gain.exponentialRampToValueAtTime(.0005, t + Math.max(a, dur) + r); g.connect(bus.dry); const s = this.ac.createGain(); s.gain.value = send; g.connect(s); s.connect(bus.wet); return g; }
  osc(type, f, t, end, dest, det = 0) { const o = this.ac.createOscillator(); o.type = type; o.frequency.value = f; o.detune.value = det; o.connect(dest); o.start(t); o.stop(end); return o; }
  play(kind, bus, m, t, dur, vol) {
    const f = freq(m);
    if (kind == 'pluck') { const s = this.ac.createBufferSource(); s.buffer = this.string(m); s.connect(this.env(bus, t, Math.min(dur + .5, 1.5), vol * 1.5, .002, .25, .35)); s.start(t); s.stop(t + 1.8); }
    else if (kind == 'bell') { const g = this.env(bus, t, .05, vol * .9, .003, 1.6, .5); this.osc('sine', f, t, t + 1.8, g); const h = this.env(bus, t, .02, vol * .35, .002, .5, .5); this.osc('sine', f * 2.76, t, t + .7, h); this.osc('sine', f * 2, t, t + .7, h, 4); }
    else if (kind == 'bass') { const g = this.env(bus, t, dur * .85, vol, .012, .12, .04); this.osc('triangle', f, t, t + dur + .3, g); this.osc('sine', f, t, t + dur + .3, g); }
    else if (kind == 'keys') { const g = this.env(bus, t, dur * .5, vol, .006, 1.1, .35), md = this.ac.createGain(), c = this.osc('sine', f, t, t + dur + 1.4, g); md.gain.setValueAtTime(f * 1.1, t); md.gain.exponentialRampToValueAtTime(f * .05, t + .5); md.connect(c.frequency); this.osc('sine', f * 2, t, t + dur + 1.4, md); }
    else { const g = this.env(bus, t, dur * .92, vol * (kind == 'reed' ? .34 : .8), .05, .16, .5), lf = this.ac.createGain(), e = t + dur + .4; lf.gain.value = kind == 'reed' ? 4 : 9; const os = kind == 'reed' ? [this.osc('sawtooth', f, t, e, g, -5), this.osc('square', f, t, e, g, 6)] : [this.osc('sine', f, t, e, g), this.osc('triangle', f, t, e, g, 3)]; os.forEach(o => lf.connect(o.detune)); this.osc('sine', 5.1, t, e, lf); }
  }
  hit(bus, t, type, vol) {
    if (type == 'kick') { const g = this.env(bus, t, .03, vol, .002, .16, 0), o = this.osc('sine', 110, t, t + .3, g); o.frequency.exponentialRampToValueAtTime(42, t + .12); return; }
    const s = this.ac.createBufferSource(), q = this.ac.createBiquadFilter(); s.buffer = this.noise; q.type = type == 'hat' ? 'highpass' : 'bandpass'; q.frequency.value = type == 'hat' ? 6500 : 1900; q.Q.value = .6; s.connect(q); q.connect(this.env(bus, t, .01, vol, .002, type == 'hat' ? .05 : .13, .15)); s.start(t, Math.random() * .6); s.stop(t + .3);
  }
  // Schedules one bar. `pass` counts loops, so each time round the arrangement changes.
  bar(name, bus, i, pass, t) {
    const s = SONGS[name], e = 30 / s.bpm, n = s.beats * 2, ch = chord(s.chords.split(' ')[i]), nx = ch.notes, at = k => t + k * e + (k % 2 ? (s.swing || 0) * e : 0), v = pass % 3, B = (m, k, d, g = .26) => this.play('bass', bus, m, at(k), d * e, g), H = (k, ty, g) => this.hit(bus, at(k), ty, g * (.85 + Math.random() * .3));
    if (s.style == 'drive') { B(ch.root, 0, 3); B(ch.root + 7, 4, 2, .22); B(ch.root, 6, 2, .2); for (const k of [2, 3, 5, 6, 7]) nx.forEach((m, j) => this.play('pluck', bus, m, at(k) + j * .012, e, k % 2 ? .06 : .09)); H(0, 'kick', .4); H(4, 'kick', .34); H(2, 'snare', .13); H(6, 'snare', .14); for (let k = 0; k < 8; k++) H(k, 'hat', k % 2 ? .035 : .055); }
    if (s.style == 'waltz') { B(i % 2 ? ch.root + 7 : ch.root, 0, 2); for (const k of [2, 4]) nx.forEach(m => this.play('pluck', bus, m + 12, at(k), e, .07)); H(0, 'kick', .22); H(2, 'hat', .05); H(4, 'hat', .05); }
    if (s.style == 'dusty') { B(ch.root, 0, 3); B(ch.root + 7, 5, 2, .2); [0, 1, 2, 1, 2, 0].forEach((j, k) => this.play('pluck', bus, nx[j % nx.length], at(k + 1), e * 2, .1)); H(0, 'kick', .3); H(4, 'snare', .1); H(3, 'hat', .04); H(7, 'hat', .05); }
    if (s.style == 'pick') { B(ch.root, 0, 4, .22); B(ch.root, 4, 3, .17); [0, 1, 2, 1, 0, 2, 1, 2].forEach((j, k) => this.play('pluck', bus, nx[j] + (k == 5 ? 12 : 0), at(k), e * 2, k ? .1 : .13)); if (v) { H(2, 'hat', .035); H(6, 'hat', .04); } }
    if (s.style == 'lofi') { B(ch.root, 0, 3, .27); B(ch.root, 5, 2, .2); nx.forEach((m, j) => { this.play('keys', bus, m, at(0) + j * .02, e * 4, .055); if (i % 2) this.play('keys', bus, m, at(5) + j * .015, e * 2, .035); }); H(0, 'kick', .38); H(5, 'kick', .28); H(4, 'snare', .11); for (let k = 0; k < 8; k++) H(k, 'hat', k % 2 ? .045 : .03); }
    if (v == 2 && i < 8) { [0, 2, 1, 2].forEach((j, k) => k * 2 < n && this.play(s.lead == 'keys' ? 'pluck' : 'keys', bus, nx[j] + 12, at(k * 2), e * 2, .06)); return n * e; } // breather
    let k = 0; const other = { pluck: 'flute', reed: 'pluck', flute: 'keys', keys: 'flute', bell: 'flute' }[s.lead], lead = v == 1 ? other : s.lead;
    for (const w of s.tune[i].split(' ')) { const [q, d] = w.split('.'); if (q != '-') this.play(lead, bus, midi(q), at(k), d * e, lead == 'flute' ? .13 : .17); k += +d; }
    return n * e;
  }
}

const Sound = {
  ac: null, band: null, cur: null, music: true, sfx: true,
  start() { if (this.ac) return; const A = window.AudioContext || window.webkitAudioContext; if (!A) return; this.ac = new A({ latencyHint: 'playback' }); this.out = this.ac.createGain(); this.out.gain.value = .7; this.out.connect(this.ac.destination); this.band = new Band(this.ac, this.out); setInterval(() => this.tick(), 120); },
  song(name) { // crossfades when the scene changes
    this.want = name; if (!this.ac || this.ac.state != 'running') return; if (!this.music) name = null; if ((this.cur?.name || null) == name) return; const t = this.ac.currentTime;
    if (this.cur) { const b = this.cur.bus; for (const g of [b.dry, b.wet]) { g.gain.cancelScheduledValues(t); g.gain.setValueAtTime(g.gain.value, t); g.gain.linearRampToValueAtTime(0, t + 1.2); } setTimeout(() => { b.dry.disconnect(); b.wet.disconnect(); }, 4000); this.cur = null; }
    if (name) { const dry = this.ac.createGain(), wet = this.ac.createGain(); for (const g of [dry, wet]) { g.gain.setValueAtTime(0, t); g.gain.linearRampToValueAtTime(1, t + 1.5); } dry.connect(this.band.tone); wet.connect(this.band.verb); this.cur = { name, bus: { dry, wet }, bar: 0, pass: 0, next: t + .3 }; }
  },
  tick() {
    if (!this.ac || this.ac.state != 'running') return; this.song(this.want); const c = this.cur; if (!c) return; const now = this.ac.currentTime; this.band.tone.frequency.setTargetAtTime(isNight() ? 2600 : 5200, now, 1); // softer at night
    if (c.next < now) c.next = now + .1; while (c.next < now + .6) { c.next += this.band.bar(c.name, c.bus, c.bar, c.pass, c.next); if (++c.bar > 15) { c.bar = 0; c.pass++; } }
  },
  pause() { this.ac?.suspend(); }, resume() { this.start(); this.ac?.resume(); },
  fx(name) {
    if (!this.sfx || !this.ac || this.ac.state != 'running') return; const bus = { dry: this.out, wet: this.band.verb }, t = this.ac.currentTime + .01, P = (k, m, d, l, v) => this.band.play(k, bus, m, t + d, l, v);
    ({ tap: () => P('pluck', 84, 0, .05, .07), coin: () => { P('keys', 88, 0, .06, .1); P('keys', 93, .07, .15, .1); }, place: () => { this.band.hit(bus, t, 'kick', .5); P('pluck', 67, .03, .1, .16); }, lift: () => P('pluck', 74, 0, .08, .14), no: () => { P('bass', 50, 0, .09, .2); P('bass', 46, .11, .14, .2); }, go: () => { P('reed', 65, 0, .13, .2); P('reed', 69, 0, .13, .2); P('reed', 65, .2, .3, .2); P('reed', 69, .2, .3, .2); }, arrive: () => [67, 71, 74, 79].forEach((m, i) => P('keys', m, i * .11, .3, .13)), go2: () => [72, 67, 64, 60].forEach((m, i) => P('keys', m, i * .22, .5, .1)), happy: () => [72, 76, 79, 84, 88].forEach((m, i) => P('pluck', m, i * .08, .3, .2)) })[name]?.();
  },
};
