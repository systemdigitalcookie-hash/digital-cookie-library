// The travel map: a drawn country with towns to tap. Positions are fractions of the scene.
const MAP = { pickle: [.15, .66], dust: [.46, .84], maple: [.42, .4], fizz: [.72, .3], far: [.86, .72] };
const ROADS = [['pickle', 'dust'], ['pickle', 'maple'], ['dust', 'maple'], ['maple', 'fizz'], ['dust', 'far'], ['fizz', 'far']];
const mapAt = t => [Math.round(MAP[t][0] * W), Math.round(MAP[t][1] * H)];
function bend(a, b, k) { const [x1, y1] = mapAt(a), [x2, y2] = mapAt(b), s = (a < b ? 1 : -1) * 7; return [x1 + (x2 - x1) * k + Math.sin(k * 6.283) * s * .6, y1 + (y2 - y1) * k + Math.sin(k * 3.1416) * s]; }
const MARK = { // one little landmark per town
  pickle() { for (let j = 0; j < 14; j++) { R(INK, 3, 4 + j, 7, 1); R(Math.floor(j / 4) % 2 ? '#cf5743' : '#fff6e0', 4, 4 + j, 5, 1); } box('#ffe08a', 3, 1, 7, 5); rbox('#8fbcbc', 11, 9, 11, 9, 1); for (let j = 0; j < 4; j++) R(j ? '#45647d' : INK, 13 - j, 6 + j, 7 + j * 2, 1); R('#7a4436', 15, 13, 3, 5); },
  dust() { box('#efd9ae', 1, 9, 13, 9); R('#c9563c', 1, 8, 13, 2); R('#84b5c6', 4, 12, 4, 3); R(INK, 18, 6, 2, 12); rbox('#33264f', 13, 1, 11, 7, 1); R('#ff6fa0', 15, 3, 7, 2); },
  maple() { foliage(6, 7, 5, 5, 'orange', 3); R('#5a3c30', 5, 11, 2, 7); rbox('#b07a4a', 11, 9, 12, 9, 1); for (let j = 0; j < 5; j++) R(j ? '#8a3f38' : INK, 14 - j, 5 + j, 6 + j * 2, 1); R('#ffe08a', 14, 12, 3, 3); },
  fizz() { for (let j = 0; j < 17; j++) { R(INK, 9 - j * .55, 1 + j, j * 1.1 + 2, 1); R(j < 7 ? '#ffffff' : '#8d9cc4', 10 - j * .55, 1 + j, j * 1.1, 1); } rbox('#e8d2a8', 13, 10, 11, 8, 1); R('#4d7f8c', 12, 8, 13, 3); R('#cf5743', 17, 13, 3, 5); },
  far() { box('#d9d4e4', 4, 10, 17, 8); for (let j = 0; j < 8; j++) { const w = Math.sqrt(64 - (8 - j) ** 2); R(INK, 12 - w, 3 + j, w * 2 + 1, 1); R('#8f96c0', 13 - w, 3 + j, w * 2 - 1, 1); } for (let i = 0; i < 6; i++) R('#e0b04a', 13 + i, 6 - i, 3, 2); R('#6d5a9e', 11, 13, 4, 5); },
};
const mapBase = () => cached(`map${W}x${H}`, W, H, () => {
  const g = { pickle: ['#8fb865', '#7da557', '#a5c976'], dust: ['#e6b67c', '#d9a468', '#f0c993'], maple: ['#d49a4a', '#c4873d', '#e2b060'], fizz: ['#e3edf5', '#cfdeea', '#f7fbfd'], far: ['#a795d2', '#9683c4', '#bbabdf'] }, T5 = Object.keys(MAP);
  for (let y = 0; y < H; y++) for (let x = 0; x < W; x++) {
    const n = Math.sin(x / 11 + y / 17) * 5 + Math.sin(x / 5 - y / 9) * 2.5 + Math.sin(y / 6 + 2) * 2, coast = x - W * .07 + n * .8 + Math.max(0, H * .5 - y) * .28, edge = Math.min(coast, y - H * .13 + n * .7, W * 1.02 - x + n * .5);
    if (edge < 0) { R(edge > -3 ? '#a9dbe0' : edge > -7 ? '#6fb6cb' : (x + y * 3) % 23 == 0 ? '#6fb6cb' : '#4c97b8', x, y); continue; } if (edge < 2.5) { R('#f0dfae', x, y); continue; }
    let best = 1e9, t = 'pickle'; for (const k of T5) { const [a, b] = mapAt(k), d = Math.hypot(x - a, (y - b) * 1.25) + n * 1.6 + (BAYER[(y & 3) * 4 + (x & 3)] - 8) * .5; if (d < best) { best = d; t = k; } } const h = hash(x * 3.1 + y * 57.7); R(g[t][h < .06 ? 1 : h > .95 ? 2 : 0], x, y);
  }
  ROADS.forEach(([a, b]) => { for (let k = 0; k <= 1; k += .006) { const [x, y] = bend(a, b, k); R('#8a6a58', x - 2, y - 1, 5, 4); } for (let k = 0; k <= 1; k += .006) { const [x, y] = bend(a, b, k); R('#f6e6c0', x - 1, y, 3, 2); } });
  const clear = (x, y) => T5.every(t => { const [a, b] = mapAt(t); return Math.abs(x - a) > 19 || Math.abs(y - b) > 21; }) && ROADS.every(([a, b]) => { for (let k = 0; k <= 1; k += .06) { const q = bend(a, b, k); if (Math.hypot(x - q[0], y - q[1]) < 9) return false; } return true; });
  const pts = []; for (let i = 0; i < 260; i++) pts.push([W * .16 + hash(i) * W * .8, H * .24 + hash(i + 400) * H * .72, i]); pts.sort((a, b) => a[1] - b[1]).forEach(([x, y, i]) => { if (!clear(x, y)) return; const t = T5.reduce((p, k) => { const q = m => Math.hypot(x - mapAt(m)[0], (y - mapAt(m)[1]) * 1.25); return q(k) < q(p) ? k : p; });
    if (t == 'fizz') { if (i % 3) pine(x, y, 12); else for (let j = 0; j < 9; j++) R(j < 4 ? '#ffffff' : '#8d9cc4', x - j, y - 9 + j, j * 2 + 1, 1); } else if (t == 'dust') { if (i % 2) { R('#4c9463', x, y - 6, 2, 7); R('#4c9463', x - 2, y - 4, 1, 2); R('#4c9463', x + 3, y - 5, 1, 2); } else { R('#b9593f', x - 5, y - 4, 11, 5); R('#d97e52', x - 5, y - 4, 11, 1); } } else if (t == 'far') spikes(x - 4, y, 9, i); else foliage(x, y - 3, 3.4, 3, t == 'maple' ? ['red', 'orange', 'gold'][i % 3] : 'green', i); });
});
function mapScene() {
  ctx.drawImage(mapBase(), 0, 0);
  if (dest) for (let i = 0; i < 26; i++) { const direct = ROADS.some(r => r.includes(S.at) && r.includes(dest)), k = (i + T % 12 / 12) / 26, [x, y] = direct ? ROADS.some(r => r[0] == S.at && r[1] == dest) ? bend(S.at, dest, k) : bend(dest, S.at, 1 - k) : [mapAt(S.at)[0] + (mapAt(dest)[0] - mapAt(S.at)[0]) * k, mapAt(S.at)[1] + (mapAt(dest)[1] - mapAt(S.at)[1]) * k - Math.sin(k * 3.14) * 14]; R('#7a2f2a', x - 1, y - 1, 4, 4); R('#ff7a52', x, y, 2, 2); }
  Object.keys(MAP).forEach(t => { const [x, y] = mapAt(t); if (!S.open.includes(t)) { for (let i = 0; i < 4; i++) blit(cloud(i % 3, 'day'), x - 46 + (i % 2) * 24 + Math.sin(T / 60 + i) * 3, y - 24 + Math.floor(i / 2) * 11); return; } if (t == dest) { ctx.globalAlpha = .55 + Math.sin(T / 6) * .2; disc('#fff3b8', x, y - 2, 15); ctx.globalAlpha = 1; } R('rgba(40,24,50,.3)', x - 12, y + 6, 26, 3); blit(sprite('mark' + t, 27, 20, MARK[t]), x - 13, y - 11); });
  const [x, y] = mapAt(S.at); blit(sprite('mini' + S.paint, 21, 14, () => miniVan(PAINTS[S.paint])), x - 10, y + 7 + (T % 30 < 15 ? 0 : 1));
  if (isNight()) R('rgba(24,22,84,.3)', 0, 0, W, H);
}
function miniVan(m) { rbox(m[1], 0, 1, 15, 10, 1); rbox(m[1], 11, 4, 9, 7, 1); R(m[1], 12, 5, 3, 5); R('#84b5c6', 3, 3, 3, 3); R('#84b5c6', 8, 3, 3, 3); R('#84b5c6', 15, 5, 3, 2); R(m[2], 1, 8, 18, 1); disc(INK, 5, 11, 2); disc(INK, 15, 11, 2); }
const mapSpots = () => Object.keys(MAP).map(t => { const open = S.open.includes(t), here = t == S.at, [x, y] = mapAt(t); return `<button class="spot town ${here ? 'here' : ''} ${t == dest ? 'picked' : ''} ${open ? '' : 'far'}" data-do="pick" data-v="${t}" style="left:${(x - 17) / W * 100}%;top:${(y - 14) / H * 100}%;width:${34 / W * 100}%;height:${30 / H * 100}%"><span>${here ? 'You' : open ? TOWNS[t].name : '?'}</span></button>`; }).join('');
Object.assign(ICON, { highway() { for (let j = 0; j < 14; j++) { const w = 1 + j * .45; R(INK, 7 - w, 1 + j, w * 2 + 3, 1); R('#6a6478', 8 - w, 1 + j, w * 2 + 1, 1); if (j % 4 < 2) R('#f6d070', 8, 1 + j, 1, 1); } }, scenic() { rbox('#8fd0f0', 1, 2, 14, 12, 1); disc('#ffe08a', 11, 5, 1); for (let x = 2; x < 14; x++) { const h = 4 + Math.sin(x / 2) * 2; R('#4f9a5b', x, 13 - h, 1, h); } R('#f6e6c0', 7, 10, 2, 3); }, long() { rbox('#26264d', 1, 1, 14, 14, 3); disc('#f6efcf', 8, 8, 4); disc('#26264d', 10, 6, 3); R('#fff', 4, 4); R('#fff', 12, 11); } });
function routePick() {
  if (!dest) return `<p class="big">Tap a town on the map.</p>${S.job ? `<div class="card flex">${ico('parcel', 40)}<div><b>Parcel for ${TOWNS[S.job.to].name}</b><p>Pays ${S.job.pay} coins on arrival</p></div></div>` : ''}${S.open.length < 5 ? '<p>Clouds hide places the story has not reached yet.</p>' : ''}`;
  const t = TOWNS[dest], time = m => { m *= 1 - S.up.engine * .12; return m >= 60 ? `${Math.round(m / 6) / 10} hours` : `${Math.round(m)} min`; };
  return `<div class="card flex dest">${thumb(dest)}<div><b>${t.name}</b><p>${S.job?.to == dest ? 'Your parcel goes here.' : t.blurb}</p></div></div><h3>Which way?</h3>${ROUTES.map(r => `<button class="tile road" data-do="go" data-v="${dest}:${r.id}">${ico(r.id, 40)}<span><b>${r.name}</b><small>${r.blurb}</small></span><b>${time(r.min)}</b></button>`).join('')}${S.fast ? '<p>Sped up for testing.</p>' : ''}`;
}
