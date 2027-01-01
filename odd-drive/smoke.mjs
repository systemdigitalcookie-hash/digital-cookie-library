// temporary: play with real touches in Chrome and take pictures
import { spawn } from 'node:child_process'; import { writeFileSync, mkdirSync } from 'node:fs';
mkdirSync('/tmp/shots', { recursive: true });
spawn('google-chrome', ['--headless=new', '--no-sandbox', '--remote-debugging-port=9333', '--allow-file-access-from-files', 'about:blank'], { stdio: 'ignore' });
const wait = ms => new Promise(r => setTimeout(r, ms)); let tabs; for (let i = 0; i < 40 && !tabs; i++) { await wait(250); tabs = await fetch('http://127.0.0.1:9333/json').then(r => r.json()).catch(() => null); }
const ws = new WebSocket(tabs.find(t => t.type == 'page').webSocketDebuggerUrl); await new Promise(r => ws.onopen = r); let id = 0; const open = {}, errors = []; ws.onmessage = m => { const d = JSON.parse(m.data); if (d.id) open[d.id]?.(d.result); else if (d.method == 'Runtime.exceptionThrown') errors.push(d.params.exceptionDetails.exception?.description ?? d.params.exceptionDetails.text); };
const send = (method, params = {}) => new Promise(r => { open[++id] = r; ws.send(JSON.stringify({ id, method, params })); }), ev = async e => (await send('Runtime.evaluate', { expression: e, returnByValue: true })).result?.value;
await send('Runtime.enable'); await send('Page.enable'); await send('Emulation.setDeviceMetricsOverride', { width: 412, height: 915, deviceScaleFactor: 2, mobile: true }); await send('Emulation.setTouchEmulationEnabled', { enabled: true });
await send('Page.navigate', { url: 'file://' + process.argv[2] + '/index.html' }); await wait(4000);
const shot = async n => writeFileSync(`/tmp/shots/${n}.png`, Buffer.from((await send('Page.captureScreenshot', { format: 'png' })).data, 'base64'));
const touch = (type, x, y) => send('Input.dispatchTouchEvent', { type, touchPoints: type == 'touchEnd' ? [] : [{ x, y }] });
const swipe = async (y0, y1, x = 206) => { await touch('touchStart', x, y0); for (let i = 1; i <= 8; i++) { await touch('touchMove', x, y0 + (y1 - y0) * i / 8); await wait(12); } await touch('touchEnd'); }, tap = async (x, y) => { await touch('touchStart', x, y); await wait(40); await touch('touchEnd'); await wait(150); };
const log = {}; await shot('1-tee'); log.start = await ev('mode+ALL.map');
const at = b => ev(`(r=>[r.x+r.width/2,r.y+r.height/2])(document.querySelector('[data-map=${b}]').getBoundingClientRect())`);
await tap(...await at('wild')); await wait(1500); log.wild = await ev('ALL.map+Ball.zone(0)'); await shot('2-wild'); await tap(...await at('sabah')); await wait(800); log.back = await ev('ALL.map+Ball.zone(0)');
await swipe(700, 300); await wait(600); log.hit = await ev('mode+" p"+Ball.p'); await shot('3-hit');
await touch('touchStart', 200, 600); await touch('touchMove', 260, 600); await wait(250); log.steer = await ev('Ball.steer'); await touch('touchEnd'); await wait(300); log.level = await ev('Ball.steer');
await swipe(300, 800); await wait(300); log.down = await ev('mode'); await swipe(700, 300); await wait(300); log.again = await ev('mode');
await ev(`lean=()=>{const b=Ball;if(b.warp||!b.go)return;let w=b.way(b.z+14);if(b.next)w=b.next.u;b.steer=Math.max(-1,Math.min(1,(w-b.u)*.25+b.turn(b.z)*.5))};0`);
await ev('window.ft=[];(f=>f(f))(f=>requestAnimationFrame(t=>{ft.push([t,Ball.z]);f(f)}));0');
const marks = [[930, 'portal'], [975, 'city'], [1420, 'blackout'], [2240, 'jungle'], [3600, 'spiral'], [4150, 'top'], [4215, 'beach']]; const t0 = Date.now(); while (marks.length && Date.now() - t0 < 150000) { await wait(30); const z = await ev('Ball.z'); if (z >= marks[0][0]) { await shot('4-' + marks[0][1]); marks.shift(); } if (await ev('mode') == 'end') { log.end = z; await wait(1500); await shot('5-end'); await tap(206, 600); log.tap = await ev('mode'); await swipe(700, 300); break; } }
log.left = marks.length; log.z = await ev('Ball.z'); const f = await ev('ft'); const dt = f.slice(1).map((a, i) => a[0] - f[i][0]).sort((a, b) => a - b); log.ms = [dt[dt.length >> 1], dt[dt.length * .99 | 0], dt.at(-1)]; log.errors = errors; console.log('::notice title=play::' + JSON.stringify(log)); process.exit(0);
