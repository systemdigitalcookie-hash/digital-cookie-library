// Pixel renderer: sprite shading, skies, landscapes, towns, people and the RV. Everything is original and drawn in code.
const INK = '#2b2233';
let ctx;
const R = (c, x, y, w = 1, h = 1) => { ctx.fillStyle = c; ctx.fillRect(Math.round(x), Math.round(y), w, h); };
const box = (c, x, y, w, h, hi) => { R(INK, x, y, w, h); R(c, x + 1, y + 1, w - 2, h - 2); if (hi) R(hi, x + 1, y + 1, w - 2, 1); };
const rbox = (c, x, y, w, h, r = 1) => { for (let i = 0; i < r; i++) { const k = r - i; R(INK, x + k, y + i, w - k * 2, 1); R(INK, x + k, y + h - 1 - i, w - k * 2, 1); } R(INK, x, y + r, w, h - r * 2); for (let i = 1; i <= r; i++) { const k = r - i + 1; R(c, x + k, y + i, w - k * 2, 1); R(c, x + k, y + h - 1 - i, w - k * 2, 1); } R(c, x + 1, y + r, w - 2, h - r * 2); };
const hash = n => { const s = Math.sin(n * 127.1 + 11.7) * 43758.5453; return s - Math.floor(s); };
const disc = (c, cx, cy, r) => { for (let y = -r; y <= r; y++) { const w = Math.floor(Math.sqrt(r * r + r * .8 - y * y)); R(c, cx - w, cy + y, w * 2 + 1, 1); } };
const rgb = h => [1, 3, 5].map(i => parseInt(h.slice(i, i + 2), 16));
const hex = a => '#' + a.map(v => Math.max(0, Math.min(255, Math.round(v))).toString(16).padStart(2, '0')).join('');
const mix = (a, b, f) => { a = rgb(a); b = rgb(b); return hex(a.map((v, i) => v + (b[i] - v) * f)); };
const canvas = (w, h) => { const c = document.createElement('canvas'); c.width = w; c.height = h; return c; };
const paintOn = (c, fn) => { const old = ctx; ctx = c.getContext('2d'); fn(); ctx = old; return c; };

/* ---------- sprite cache and shading ---------- */
// Light comes from the top left: lit edges warm up, far edges cool down, and outlines take the color they surround.
function shade(c) {
  const g = c.getContext('2d'), w = c.width, h = c.height, im = g.getImageData(0, 0, w, h), s = new Uint8ClampedArray(im.data), d = im.data;
  const kind = (x, y) => { if (x < 0 || y < 0 || x >= w || y >= h) return 0; const i = (y * w + x) * 4; return s[i + 3] < 40 ? 0 : s[i] == 43 && s[i + 1] == 34 && s[i + 2] == 51 ? 1 : 2; };
  for (let y = 0; y < h; y++) for (let x = 0; x < w; x++) {
    const k = kind(x, y), i = (y * w + x) * 4; if (!k) continue;
    if (k == 1) { let n = 0, a = [0, 0, 0]; for (const [p, q] of [[1, 0], [-1, 0], [0, 1], [0, -1], [1, 1], [-1, -1]]) if (kind(x + p, y + q) == 2) { const j = ((y + q) * w + x + p) * 4; a = a.map((v, m) => v + s[j + m]); n++; } if (n) [38, 26, 52].forEach((b, m) => { d[i + m] = a[m] / n * .3 + b * .6; }); }
    else { const lit = kind(x, y - 1) < 2 || kind(x - 1, y) < 2, dim = kind(x, y + 1) < 2 || kind(x + 1, y) < 2; if (lit && !dim) { d[i] = s[i] * .8 + 54; d[i + 1] = s[i + 1] * .8 + 49; d[i + 2] = s[i + 2] * .82 + 36; } else if (dim && !lit) { d[i] = s[i] * .76 + 6; d[i + 1] = s[i + 1] * .72 + 4; d[i + 2] = s[i + 2] * .8 + 14; } }
  }
  g.putImageData(im, 0, 0); return c;
}
const cache = new Map();
function cached(key, w, h, fn, lit) { let c = cache.get(key); if (!c) { if (cache.size > 900) cache.clear(); c = paintOn(canvas(w, h), fn); if (lit) shade(c); cache.set(key, c); } return c; }
const sprite = (key, w, h, fn) => cached(key, w, h, fn, true);
