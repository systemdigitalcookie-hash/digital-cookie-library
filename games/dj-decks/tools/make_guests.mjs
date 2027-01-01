// Draws the two guests at the bar, Gary and Norman, from the code that draws them in Odd Cup, only smaller.
// node make_guests.mjs <odd-cup's assets/www folder>
import fs from 'fs';
import vm from 'vm';
import zlib from 'zlib';
const S = .46, W = Math.ceil(120 * S), H = Math.ceil(120 * S), BODY = [Math.round(150 * S), Math.round(94 * S)], www = process.argv[2];

class Ctx { // the few canvas calls that the drawings use, in whole pixels
  constructor(c) { this.c = c; this.tx = this.ty = 0; this.globalAlpha = 1; }
  fillRect(x, y, w, h) {
    const a = Math.round((x + this.tx) * S), b = Math.round((y + this.ty) * S), e = Math.max(a + 1, Math.round((x + w + this.tx) * S)), f = Math.max(b + 1, Math.round((y + h + this.ty) * S));
    const v = [1, 3, 5].map(i => parseInt(this.fillStyle.slice(i, i + 2), 16));
    for (let j = Math.max(0, b); j < Math.min(f, this.c.height); j++) for (let i = Math.max(0, a); i < Math.min(e, this.c.width); i++) { const o = (j * this.c.width + i) * 4, k = this.globalAlpha; for (let n = 0; n < 3; n++) this.c.data[o + n] = this.c.data[o + n] * (1 - k) + v[n] * k; this.c.data[o + 3] = 255; }
  }
  drawImage(s, x, y) { const a = Math.round((x + this.tx) * S), b = Math.round((y + this.ty) * S); for (let j = 0; j < s.height; j++) for (let i = 0; i < s.width; i++) { const o = (j * s.width + i) * 4, X = a + i, Y = b + j; if (s.data[o + 3] && X >= 0 && Y >= 0 && X < this.c.width && Y < this.c.height) this.c.data.set(s.data.subarray(o, o + 4), (Y * this.c.width + X) * 4); } }
  createImageData(w, h) { return { data: new Uint8ClampedArray(w * h * 4) }; }
  putImageData(im) { this.c.data = im.data; }
}
const canvas = (w, h) => { const c = { width: w, height: h, data: new Uint8ClampedArray(w * h * 4) }; c.ctx = new Ctx(c); c.getContext = () => c.ctx; return c; };
const g = { Math, Uint32Array, Uint8Array, Uint8ClampedArray, Map, Array, console, document: { createElement: () => canvas(1, 1) }, T: 0, W: 200, H: 300, CX: 100, CY: 250, mode: 'idle', drink: '', who: '', style: null, sin: Math.sin, acts: () => false, Ice: {}, cat: {}, round: 0 };
vm.createContext(g);
let look = fs.readFileSync(www + '/look.js', 'utf8').split('/* ---------- outside ---------- */')[0];
const swap = (s, a, b) => { if (!s.includes(a)) throw Error('not found: ' + a); return s.replace(a, b); };
// every shape is drawn at S from the start, so that its edges stay one clean pixel wide
look = swap(look, 'this.w = w; this.h = h; this.d = new Uint32Array(w * h);', 'w = Math.round(w * S); h = Math.round(h * S); this.w = w; this.h = h; this.d = new Uint32Array(w * h);');
look = swap(look, 'px(x, y, c) { x = Math.round(x); y = Math.round(y);', 'px(x, y, c) { x = Math.floor((x + .5) * S); y = Math.floor((y + .5) * S);');
look = swap(look, 'const P = this.curve(pts),', 'const P = this.curve(pts).map(([x, y]) => [x * S, y * S]),');
look = swap(look, 'rim(c, dx, dy, y0 = 0, y1 = 1e4, odds = 1) {', 'rim(c, dx, dy, y0 = 0, y1 = 1e4, odds = 1) { y0 = Math.round(y0 * S); y1 = Math.round(y1 * S);');
look = swap(look, 'get canvas() { const c = canvas(this.w, this.h)', 'get canvas() { const c = raw(this.w, this.h)');
let norman = swap(fs.readFileSync(www + '/norman.js', 'utf8'), 'return { tall,', 'return { headC, bodyC, face, P, rod, knob, tall,');
g.raw = canvas; g.S = S;
const run = (code, name) => vm.runInContext(code, g, name);
run(fs.readFileSync(www + '/art.js', 'utf8'), 'art'); run(look, 'look'); run(norman, 'norman');
run(`var garyHead = (f, talk, blink) => headPic(f, !!talk, !!blink, ''), garyBody = () => bodyPic();
var normanHead = (f, talk, t) => { T = t; const c = raw(${W}, ${H}); return paintOn(c, () => {
  ctx.ty = 8; ctx.tx = 60; // from his antennas down to his neck
  for (const [k, w] of [[DARK, 3], ['#a9b8b4', 2]]) { Norman.rod(k, -4, 34, -30, 6, 0, w); Norman.rod(k, 3, 34, 26, 0, 0, w); } [[-30, 6], [26, 0]].forEach(([a, b]) => { disc(DARK, a, b, 3); disc('#ff6a7e', a, b, 2); }); rbox('#274a50', -11, 31, 22, 7, 3);
  ctx.tx = 0; ctx.drawImage(Norman.headC(), 0, 0);
  const P = Norman.P; P.fade(['#12302b', '#184038', '#12302b'], 0, 0, 54, 46); Norman.face(f, talk, false); ctx.drawImage(P.canvas, 26, 42);
  ctx.globalAlpha = .16; for (let i = 0; i < 14; i++) R('#ffffff', 60 + i - (i >> 1), 45 + i, 9 - (i >> 1), 1); ctx.globalAlpha = 1;
  Norman.knob(93, 50, 5, -1.6); Norman.knob(93, 66, 4, 0); }); };
var normanBody = () => Norman.bodyC();`, 'own');
// heads in a row: calm, happy, blinking, singing twice, stars in the eyes, a look to the side; then the body
const sheet = canvas(W * 7 + BODY[0], H * 2), put = (s, x, y) => { for (let j = 0; j < s.height; j++) for (let i = 0; i < s.width; i++) { const o = (j * s.width + i) * 4; if (s.data[o + 3] && y + j < sheet.height) sheet.data.set(s.data.subarray(o, o + 4), ((y + j) * sheet.width + x + i) * 4); } };
[['calm'], ['happy'], ['calm', 0, 1], ['happy', 1], ['happy', 0], ['star'], ['side']].forEach((a, i) => put(run('garyHead', 'x')(...a), W * i, Math.round(8 * S)));
[['calm', 0, 0], ['happy', 0, 0], ['shut', 0, 0], ['happy', 1, 3], ['happy', 1, 8], ['love', 0, 0], ['side', 0, 0]].forEach((a, i) => put(run('normanHead', 'x')(...a), W * i, H));
put(run('garyBody', 'x')(), W * 7, 0); put(run('normanBody', 'x')(), W * 7, H);
const crcT = Array.from({ length: 256 }, (_, n) => { for (let k = 0; k < 8; k++) n = n & 1 ? 0xedb88320 ^ n >>> 1 : n >>> 1; return n >>> 0; }), crc = b => { let c = ~0; for (const x of b) c = crcT[(c ^ x) & 255] ^ c >>> 8; return ~c >>> 0; };
const chunk = (t, d) => { const b = Buffer.concat([Buffer.from(t), d]), l = Buffer.alloc(4), e = Buffer.alloc(4); l.writeUInt32BE(d.length); e.writeUInt32BE(crc(b)); return Buffer.concat([l, b, e]); };
const head = Buffer.alloc(13); head.writeUInt32BE(sheet.width, 0); head.writeUInt32BE(sheet.height, 4); head.set([8, 6, 0, 0, 0], 8);
const rows = Buffer.concat(Array.from({ length: sheet.height }, (_, y) => Buffer.concat([Buffer.from([0]), Buffer.from(sheet.data.subarray(y * sheet.width * 4, (y + 1) * sheet.width * 4))])));
fs.writeFileSync(new URL('../app/src/main/assets/guests.png', import.meta.url), Buffer.concat([Buffer.from([137, 80, 78, 71, 13, 10, 26, 10]), chunk('IHDR', head), chunk('IDAT', zlib.deflateSync(rows, { level: 9 })), chunk('IEND', Buffer.alloc(0))]));
