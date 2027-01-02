// temporary: how long a frame takes in Chrome on a slowed-down processor, at the size of an open Fold 5
import { spawn } from 'node:child_process';
spawn('google-chrome', ['--headless=new', '--no-sandbox', '--remote-debugging-port=9334', '--user-data-dir=/tmp/perf', '--allow-file-access-from-files', 'about:blank'], { stdio: 'ignore' });
const wait = ms => new Promise(r => setTimeout(r, ms)); let tabs; for (let i = 0; i < 160 && !tabs; i++) { await wait(250); tabs = await fetch('http://127.0.0.1:9334/json').then(r => r.json()).catch(() => null); }
const ws = new WebSocket(tabs.find(t => t.type == 'page').webSocketDebuggerUrl); await new Promise(r => ws.onopen = r); let id = 0; const open = {}; ws.onmessage = m => { const d = JSON.parse(m.data); if (d.id) open[d.id]?.(d.result); };
const send = (method, params = {}) => new Promise(r => { open[++id] = r; ws.send(JSON.stringify({ id, method, params })); }), ev = async e => (await send('Runtime.evaluate', { expression: e, returnByValue: true })).result?.value;
await send('Runtime.enable'); await send('Page.enable'); await send('Emulation.setDeviceMetricsOverride', { width: 690, height: 829, deviceScaleFactor: 2.625, mobile: true }); await send('Emulation.setTouchEmulationEnabled', { enabled: true });
const out = {};
// a real stretch, from the last houses of the village through the corners, the forks and the blackout: how many frames come late, and by how much
for (const [n, js] of [['as it is', '0'], ['asked once', 'const Q=glass();glass=0'], ['only inner', 'x'], ['pixels', 'y']]) { const dir = process.argv[3], z0 = 5850; await send('Page.navigate', { url: 'file://' + dir + '/index.html' }); await wait(1500); await ev(`pick('sabah');0`); await wait(8000); await ev('hit(14,0);0'); await wait(300);
  await ev(`window.NF=0;window.VAL={};{const f=fit;fit=G=>{NF++;const k=(Array.isArray(G)?G:[]).join();VAL[k]=(VAL[k]||0)+1;return f(G)}};0`);
  if (n == 'asked once') await ev(`{const Q=sized;Array.prototype.join=(j=>function(...a){return this===window.QQ?Q:j.apply(this,a)})(Array.prototype.join)};0`);
  await ev(`lean=()=>{const b=Ball;if(b.warp||!b.go)return;let w=b.way(b.z+14);if(b.next)w=b.next.u;b.steer=Math.max(-1,Math.min(1,(w-b.u)*.25+b.turn(b.z)*.5))};Object.assign(Ball,{z:${z0},v:80,t:20,tail:400,flow:.8,y:2,vy:3,trail:[]});View.cam.snap=true;0`);
  if (n == 'pixels') await ev(`{const r=fit;fit=G=>{r(G);for(const k of ['width','height','left','top'])cv.style[k]=parseFloat(cv.style[k])/100*(k=='width'||k=='left'?690:829)+'px'};fit()};0`);
  if (n == 'only inner') await ev(`Object.defineProperty(window,'visualViewport',{value:undefined,configurable:true});0`);
  await send('Emulation.setCPUThrottlingRate', { rate: 4 }); await wait(2000); await ev('NF=0;VAL={};window.ft=0;window.gt=0;(f=>f(f))(f=>requestAnimationFrame(t=>{ft++;const a=performance.now();glass();gt+=performance.now()-a;f(f)}));0'); await wait(4000); out[n] = { fps: await ev('ft/4'), fits: await ev('NF'), glassMs: await ev('gt/ft'), vals: await ev('JSON.stringify(VAL).slice(0,300)'), css: await ev('cv.style.cssText') }; await send('Emulation.setCPUThrottlingRate', { rate: 1 }); }
console.log('::notice title=perf' + process.argv[4] + '::' + JSON.stringify(out)); process.exit(0);
