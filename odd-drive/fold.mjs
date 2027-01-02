// temporary: does the picture still fill the screen when the phone answers wrong about its size. node fold.mjs old new
import { spawn } from 'node:child_process'; import { writeFileSync, mkdirSync } from 'node:fs'; mkdirSync('/tmp/shots', { recursive: true });
spawn('google-chrome', ['--headless=new', '--no-sandbox', '--remote-debugging-port=9335', '--user-data-dir=/tmp/foldprofile', '--allow-file-access-from-files', 'about:blank'], { stdio: 'ignore' });
const wait = ms => new Promise(r => setTimeout(r, ms)); let tabs; for (let i = 0; i < 160 && !tabs; i++) { await wait(250); tabs = await fetch('http://127.0.0.1:9335/json').then(r => r.json()).catch(() => null); }
const ws = new WebSocket(tabs.find(t => t.type == 'page').webSocketDebuggerUrl); await new Promise(r => ws.onopen = r); let id = 0; const open = {}, errors = []; ws.onmessage = m => { const d = JSON.parse(m.data); if (d.id) open[d.id]?.(d.result ?? d.error); else if (d.method == 'Runtime.exceptionThrown') errors.push((d.params.exceptionDetails.exception?.description ?? d.params.exceptionDetails.text).slice(0, 200)); };
const send = (method, params = {}) => new Promise(r => { open[++id] = r; ws.send(JSON.stringify({ id, method, params })); }), ev = async e => (await send('Runtime.evaluate', { expression: e, returnByValue: true })).result?.value;
await send('Runtime.enable'); await send('Page.enable'); const size = (w, h, d) => send('Emulation.setDeviceMetricsOverride', { width: w, height: h, deviceScaleFactor: d, mobile: true });
const deaf = (await send('Page.addScriptToEvaluateOnNewDocument', { source: "addEventListener('resize', e => { if (window.deaf) e.stopImmediatePropagation(); }, true);" }));
// how many times the screen is filled: 1 is right, 3 is what Thomas saw
const fill = () => ev("(()=>{const r=cv.offsetWidth*VW/W/visualViewport.width,q=cv.offsetHeight*VH/H/visualViewport.height;return [r.toFixed(2),q.toFixed(2),VW+'x'+VH,mode].join(' ')})()");
const shot = async n => writeFileSync(`/tmp/shots/${n}.png`, Buffer.from((await send('Page.captureScreenshot', { format: 'png' })).data, 'base64'));
const out = {}; for (const [n, dir] of [['old', process.argv[2]], ['new', process.argv[3]]]) { const o = out[n] = {}; const load = async (...s) => { await size(...s); await send('Page.navigate', { url: 'file://' + dir + '/index.html' }); await wait(2500); await ev("hit(14,0);0"); await wait(700); };
  await load(904, 2231, 1); await size(301, 744, 3); await wait(400); o.densityLate = await fill();
  await load(904, 2231, 1); await ev('deaf=true;0'); await size(301, 744, 3); await wait(400); o.densityNotTold = await fill(); await shot('fold-' + n);
  await load(725, 870, 2.5); await size(344, 850, 2.625); await wait(400); o.folded = await fill(); await size(725, 870, 2.5); await wait(400); o.unfolded = await fill();
  await load(725, 870, 2.5); await ev('deaf=true;0'); await size(344, 850, 2.625); await wait(400); o.foldedNotTold = await fill();
  await load(301, 744, 3); await send('Emulation.setPageScaleFactor', { pageScaleFactor: 3 }); await wait(400); o.zoomed = await fill() + ' zoom ' + await ev('visualViewport.scale'); }
console.log('::notice title=fold::' + JSON.stringify({ ...out, errors: errors.slice(0, 4) })); process.exit(0);
