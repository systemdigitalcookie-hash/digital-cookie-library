// Everything you can feel. hit: one knock, from a crumb (0.05) to a door (1). hum: a longer pattern, for a cat.
const Feel = (() => { let busy = 0, last = 0; const P = window.Phone, web = !P && navigator.vibrate ? n => { try { navigator.vibrate(n); } catch { } } : null;
  return { log: null,
    hit(v) { v = Math.max(.03, Math.min(1, v)); const now = performance.now(); if (now < busy && v <= last) return; const ms = Math.round(4 + v * 22), amp = Math.round(24 + 231 * v ** 1.3); busy = now + ms + 28; last = v; Feel.log?.push(+v.toFixed(2)); try { if (P?.feel) P.feel(ms, amp); else if (v > .3) P?.buzz(ms); } catch { } if (web && v > .3) web(ms); },
    hum(v) { const now = performance.now(); if (now < busy) return; busy = now + 40; last = 0; Feel.log?.push('purr'); const n = 7, t = [], a = []; for (let i = 0; i < n; i++) { t.push(20, 24); a.push(Math.round(255 * Math.min(1, v * (.75 + Math.random() * .25))), 0); } try { P?.hum?.(t.join(), a.join()); } catch { } } };
})();
