// Three bottles, and what happens when they meet: yellow and red make orange, yellow and blue make green, red and blue make purple.
const BOTTLES = [{ id: 'honey', word: 'yellow', c: '#ffcb1f', w: 1, rate: 270 }, { id: 'cherry', word: 'red', c: '#f5304f', w: .5, rate: 320 }, { id: 'fizz', word: 'blue', c: '#1f93f5', w: 0, rate: 360 }];
const Paint = (() => { // colours mix like paint, not like light
  const C = ['#ffffff', '#ffcb1f', '#f5304f', '#ff7a1c', '#1f93f5', '#2fc25a', '#8b45e0', '#6b3626'].map(rgb), N = 20, all = new Array(N ** 3), word = ['nothing', 'yellow', 'red', 'orange', 'blue', 'green', 'purple', 'brown'];
  const SHADE = { 3: ['amber', 'orange', 'coral'], 5: ['lime', 'green', 'teal'], 6: ['magenta', 'purple', 'indigo'] }; // more of the first, the same, more of the second
  const make = (a, b, c) => { const m = Math.max(a, b, c) || 1, u = [a / m, b / m, c / m], mud = Math.min(1, Math.min(...u) / .28); return [0, 1, 2].map(k => { let s = 0; for (let i = 0; i < 8; i++) s += C[i][k] * (i & 1 ? u[0] : 1 - u[0]) * (i & 2 ? u[1] : 1 - u[1]) * (i & 4 ? u[2] : 1 - u[2]); return s + (C[7][k] - s) * mud; }); };
  const key = (a, b, c) => { const m = Math.max(a, b, c) || 1, q = v => { v /= m; return v * (2 - v) * (N - 1) + .5 | 0; }; return q(a) * N * N + q(b) * N + q(c); }; // a little of another colour already shows
  const get = k => all[k] ||= (() => { const c = make((k / N / N | 0) / (N - 1), (k / N | 0) % N / (N - 1), k % N / (N - 1)), l = c.map(v => v * .5 + 255 * .5), s = c.map(v => v * .25 + 255 * .75); return { c, l, s, hex: hex(c), lite: hex(l) }; })();
  const kind = p => { const m = Math.max(...p) || 1, on = p.map(v => v / m > .16); return on[0] + on[1] * 2 + on[2] * 4; };
  return { key, get, of: (a, b, c) => get(key(a, b, c)), name: p => word[Math.max(...p) > 0 ? kind(p) : 0], shade(p) { if (!(Math.max(...p) > 0)) return word[0]; const k = kind(p), S = SHADE[k]; if (!S) return word[k]; const [a, b] = p.filter((v, i) => k >> i & 1); return S[b < a * .55 ? 0 : a < b * .55 ? 2 : 1]; } };
})();
