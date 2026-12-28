// Three bottles, and what happens to their colours. Honey is heavy, fizz is light, and cherry is in between.
const BOTTLES = [{ id: 'honey', word: 'yellow', c: '#f2b52e', w: 1, rate: 300 }, { id: 'cherry', word: 'red', c: '#dc3450', w: .5, rate: 430 }, { id: 'fizz', word: 'blue', c: '#3a8ad8', w: 0, rate: 560 }];
const Paint = (() => { // colours mix like paint, not like light: yellow and blue make green
  const C = ['#ffffff', '#f2b52e', '#dc3450', '#f07a2c', '#3a8ad8', '#4fae62', '#7c48b8', '#7a4a3c'].map(rgb), N = 8, all = new Array(N ** 3), word = ['nothing', 'yellow', 'red', 'orange', 'blue', 'green', 'purple', 'brown'];
  const make = (a, b, c) => { const m = Math.max(a, b, c) || 1, u = [a / m, b / m, c / m]; return [0, 1, 2].map(k => { let s = 0; for (let i = 0; i < 8; i++) s += C[i][k] * (i & 1 ? u[0] : 1 - u[0]) * (i & 2 ? u[1] : 1 - u[1]) * (i & 4 ? u[2] : 1 - u[2]); return s; }); };
  const key = (a, b, c) => { const m = Math.max(a, b, c) || 1, q = v => { v /= m; return v * v * (3 - 2 * v) * (N - 1) + .5 | 0; }; return q(a) * N * N + q(b) * N + q(c); }; // the strongest one wins a little, so that ribbons stay clean
  const get = k => all[k] ||= (() => { const c = make(k / N / N | 0, (k / N | 0) % N, k % N), l = c.map(v => v * .5 + 255 * .5), s = c.map(v => v * .25 + 255 * .75); return { c, l, s, hex: hex(c), lite: hex(l) }; })();
  return { key, get, of: (a, b, c) => get(key(a, b, c)), name(p) { const m = Math.max(...p), on = p.map(v => v / m > .42); return word[on[0] + on[1] * 2 + on[2] * 4]; } };
})();
