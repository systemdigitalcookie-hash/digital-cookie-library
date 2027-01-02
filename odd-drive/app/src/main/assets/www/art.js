// Small helpers for drawing with pixels.
const INK = '#15161d';
let ctx;
let pix = null; // when this is set, everything is drawn by it: a picture in memory, much faster for a ground made of thousands of pieces
const R = (c, x, y, w = 1, h = 1) => { if (pix) return pix(c, x, y, w, h); ctx.fillStyle = c; ctx.fillRect(Math.round(x), Math.round(y), w, h); };
const box = (c, x, y, w, h, hi) => { R(INK, x, y, w, h); R(c, x + 1, y + 1, w - 2, h - 2); if (hi) R(hi, x + 1, y + 1, w - 2, 1); };
const rbox = (c, x, y, w, h, r = 1) => { for (let i = 0; i < r; i++) { const k = r - i; R(INK, x + k, y + i, w - k * 2, 1); R(INK, x + k, y + h - 1 - i, w - k * 2, 1); } R(INK, x, y + r, w, h - r * 2); for (let i = 1; i <= r; i++) { const k = r - i + 1; R(c, x + k, y + i, w - k * 2, 1); R(c, x + k, y + h - 1 - i, w - k * 2, 1); } R(c, x + 1, y + r, w - 2, h - r * 2); };
const hash = n => { const s = Math.sin(n * 127.1 + 11.7) * 43758.5453; return s - Math.floor(s); };
const disc = (c, cx, cy, r) => { for (let y = -r; y <= r; y++) { const w = Math.floor(Math.sqrt(r * r + r * .8 - y * y)); R(c, cx - w, cy + y, w * 2 + 1, 1); } };
const rgb = h => [1, 3, 5].map(i => parseInt(h.slice(i, i + 2), 16));
const hex = a => '#' + a.map(v => Math.max(0, Math.min(255, Math.round(v))).toString(16).padStart(2, '0')).join('');
const mixed = new Map(), mix = (a, b, f) => { const k = a + b + f; let c = mixed.get(k); if (!c) { const A = rgb(a), B = rgb(b); if (mixed.size > 20000) mixed.clear(); mixed.set(k, c = hex(A.map((v, i) => v + (B[i] - v) * f))); } return c; };
const canvas = (w, h) => { const c = document.createElement('canvas'); c.width = w; c.height = h; return c; };
const paintOn = (c, fn) => { const old = ctx; ctx = c.getContext('2d'); fn(); ctx = old; return c; };

