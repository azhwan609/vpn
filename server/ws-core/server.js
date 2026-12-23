const http = require('http');
const net = require('net');
const crypto = require('crypto');
const dns = require('dns').promises;

const PORT = process.env.PORT || 8080;
const MASTER = process.env.CORE_MASTER || crypto.randomBytes(32).toString('hex');
const ADMIN = process.env.WS_ADMIN_TOKEN || '';
const PUBLIC_HOST = process.env.WS_PUBLIC_HOST || '';
const EPOCH = 19723; // day offset used by the stateless UUID tags

if (!process.env.CORE_MASTER) console.warn('CORE_MASTER not set; using an ephemeral master (minted UUIDs will die on restart)');

function relNow() { return Math.floor(Date.now() / 86400000) - EPOCH; }
function fmtUuid(b) {
  const h = Buffer.from(b).toString('hex');
  return h.slice(0, 8) + '-' + h.slice(8, 12) + '-' + h.slice(12, 16) + '-' + h.slice(16, 20) + '-' + h.slice(20);
}
function genUuid(days) {
  const b = crypto.randomBytes(16);
  b[6] = (b[6] & 15) | 64;
  b[8] = (b[8] & 63) | 128;
  const rel = relNow() + days;
  b[7] = (rel >> 8) & 255;
  b[9] = rel & 255;
  const sig = crypto.createHmac('sha256', MASTER).update(b.subarray(0, 10)).digest();
  sig.copy(b, 10, 0, 6);
  return fmtUuid(b);
}
function tagValid(b) {
  try {
    if ((b[6] >> 4) !== 4 || (b[8] >> 6) !== 2) return false;
    const exp = (b[7] << 8) | b[9];
    if (exp < relNow()) return false;
    const sig = crypto.createHmac('sha256', MASTER).update(b.subarray(0, 10)).digest();
    return crypto.timingSafeEqual(sig.subarray(0, 6), Buffer.from(b.subarray(10, 16)));
  } catch (e) { return false; }
}
function isPrivateHost(host) {
  host = String(host || '').toLowerCase();
  if (!host || host === 'localhost' || host.endsWith('.local') || host.endsWith('.internal') || host === '::1') return true;
  if (/^(127\.|10\.|192\.168\.|169\.254\.|0\.)/.test(host)) return true;
  if (/^172\.(1[6-9]|2[0-9]|3[0-1])\./.test(host)) return true;
  if (/^100\.(6[4-9]|[7-9][0-9]|1[01][0-9]|12[0-7])\./.test(host)) return true;
  if (/^(fe[89ab][0-9a-f]:|f[cd][0-9a-f]{2}:)/i.test(host)) return true;
  return false;
}
const dnsCache = new Map();
async function hostAllowed(host) {
  if (isPrivateHost(host)) return false;
  if (/^[0-9.]+$/.test(host) || host.includes(':')) return true;
  const now = Date.now(); const c = dnsCache.get(host);
  if (c && c[1] > now) return c[0];
  let ok = true;
  try {
    const rec = await dns.lookup(host, { all: true });
    if (rec && rec.length && rec.some(r => isPrivateHost(r.address))) ok = false;
  } catch (e) {}
  dnsCache.set(host, [ok, now + 60000]);
  if (dnsCache.size > 500) dnsCache.clear();
  return ok;
}
function wsAccept(key) {
  return crypto.createHash('sha1').update(key + '258EAFA5-E914-47DA-95CA-C5AB0DC85B11').digest('base64');
}
function wsFrame(data, op) {
  data = Buffer.isBuffer(data) ? data : Buffer.from(data);
  const len = data.length; let head;
  if (len < 126) { head = Buffer.from([0x80 | (op || 2), len]); }
  else if (len < 65536) { head = Buffer.alloc(4); head[0] = 0x80 | (op || 2); head[1] = 126; head.writeUInt16BE(len, 2); }
  else { head = Buffer.alloc(10); head[0] = 0x80 | (op || 2); head[1] = 127; head.writeBigUInt64BE(BigInt(len), 2); }
  return Buffer.concat([head, data]);
}
function handleUpgrade(req, socket, head) {
  const wsKey = req.headers['sec-websocket-key'];
  if (!wsKey) { try { socket.destroy(); } catch (e) {} return; }
  const proto = req.headers['sec-websocket-protocol'];
  let resp = 'HTTP/1.1 101 Switching Protocols\r\nUpgrade: websocket\r\nConnection: Upgrade\r\nSec-WebSocket-Accept: ' + wsAccept(wsKey) + '\r\n';
  if (proto) resp += 'Sec-WebSocket-Protocol: ' + String(proto).split(',')[0].trim() + '\r\n';
  socket.write(resp + '\r\n');
  let recv = Buffer.alloc(0), frags = [], proxy = null, pending = Buffer.alloc(0), closed = false;
  function cleanup() { if (closed) return; closed = true; try { socket.destroy(); } catch (e) {} try { if (proxy) proxy.destroy(); } catch (e) {} }
  function sendWs(data) { if (closed) return; try { socket.write(wsFrame(data, 2)); } catch (e) { cleanup(); } }
  async function onPayload(data) {
    if (closed) return;
    if (proxy) { try { proxy.write(data); } catch (e) { cleanup(); } return; }
    pending = Buffer.concat([pending, data]);
    if (pending.length < 22) return;
    const version = pending[0];
    const uuidB = pending.subarray(1, 17);
    if (!tagValid(uuidB)) { cleanup(); return; }
    let idx = 17; const addon = pending[idx++]; idx += addon;
    if (pending.length < idx + 4) return;
    const cmd = pending[idx++]; if (cmd !== 1) { cleanup(); return; }
    const port = pending.readUInt16BE(idx); idx += 2; const atyp = pending[idx++]; let host = '';
    if (atyp === 1) { if (pending.length < idx + 4) return; host = Array.from(pending.subarray(idx, idx + 4)).join('.'); idx += 4; }
    else if (atyp === 2) { if (pending.length < idx + 1) return; const ln = pending[idx++]; if (pending.length < idx + ln) return; host = pending.subarray(idx, idx + ln).toString(); idx += ln; }
    else if (atyp === 3) { if (pending.length < idx + 16) return; const parts = []; for (let i = 0; i < 16; i += 2) parts.push(pending.readUInt16BE(idx + i).toString(16)); host = parts.join(':'); idx += 16; }
    else { cleanup(); return; }
    if (!(await hostAllowed(host))) { cleanup(); return; }
    const payload = pending.subarray(idx); pending = Buffer.alloc(0);
    proxy = net.connect(port, host);
    proxy.on('data', function (d) { sendWs(d); });
    proxy.on('error', cleanup); proxy.on('close', cleanup);
    proxy.on('connect', function () { sendWs(Buffer.from([version, 0])); if (payload.length) proxy.write(payload); });
  }
  function feed(chunk) {
    recv = Buffer.concat([recv, chunk]);
    while (true) {
      if (recv.length < 2) return;
      const b0 = recv[0], b1 = recv[1];
      const fin = (b0 & 128) !== 0, op = b0 & 15, masked = (b1 & 128) !== 0;
      let len = b1 & 127, off = 2;
      if (len === 126) { if (recv.length < 4) return; len = recv.readUInt16BE(2); off = 4; }
      else if (len === 127) { if (recv.length < 10) return; len = Number(recv.readBigUInt64BE(2)); off = 10; }
      let mask = null;
      if (masked) { if (recv.length < off + 4) return; mask = recv.subarray(off, off + 4); off += 4; }
      if (recv.length < off + len) return;
      let payload = Buffer.from(recv.subarray(off, off + len)); recv = recv.subarray(off + len);
      if (mask) for (let i = 0; i < payload.length; i++) payload[i] ^= mask[i & 3];
      if (op === 8) { cleanup(); return; }
      if (op === 9) { try { socket.write(wsFrame(payload, 10)); } catch (e) {} continue; }
      if (op === 1 || op === 2 || op === 0) { frags.push(payload); if (fin) { const full = Buffer.concat(frags); frags = []; onPayload(full); } }
    }
  }
  if (head && head.length) feed(head);
  if (proto) { try { const ed = Buffer.from(String(proto).split(',')[0].trim().replace(/-/g, '+').replace(/_/g, '/'), 'base64'); if (ed.length) onPayload(ed); } catch (e) {} }
  socket.on('data', feed); socket.on('error', cleanup); socket.on('close', cleanup);
}
function sendJson(res, code, obj) {
  res.writeHead(code, { 'Content-Type': 'application/json', 'Access-Control-Allow-Origin': '*', 'Access-Control-Allow-Headers': 'Content-Type, Authorization', 'Access-Control-Allow-Methods': 'GET,POST,OPTIONS' });
  res.end(JSON.stringify(obj));
}
function readJson(req) {
  return new Promise(res => { let raw = ''; req.on('data', c => { raw += c; }); req.on('end', () => { try { res(JSON.parse(raw || '{}')); } catch (e) { res({}); } }); req.on('error', () => res({})); });
}
const server = http.createServer(async (req, res) => {
  try {
    if (req.method === 'OPTIONS') return sendJson(res, 200, {});
    const url = new URL(req.url, 'http://localhost');
    if (url.pathname === '/health' || url.pathname === '/') return sendJson(res, 200, { status: 'ok', service: 'omega-ws-core', mode: 'vless-ws-render' });
    if (url.pathname === '/api/mint' && req.method === 'POST') {
      if (!ADMIN) return sendJson(res, 503, { error: 'mint_disabled' });
      if (req.headers.authorization !== 'Bearer ' + ADMIN) return sendJson(res, 401, { error: 'unauthorized' });
      const b = await readJson(req);
      let days = parseInt(b.days || 365, 10); if (!(days >= 1 && days <= 3650)) days = 365;
      const label = String(b.label || 'Omega WS').slice(0, 64);
      const host = String(b.host || PUBLIC_HOST || req.headers.host || '').replace(/^https?:\/\//, '').replace(/\/.*$/, '');
      if (!host) return sendJson(res, 400, { error: 'host_required' });
      const uuid = genUuid(days);
      const uri = 'vless://' + uuid + '@' + host + ':443?encryption=none&security=tls&sni=' + host + '&fp=chrome&type=ws&host=' + host + '&path=' + encodeURIComponent('/vless?ed=2048') + '#' + encodeURIComponent(label);
      return sendJson(res, 201, { uuid, uri, days, host, path: '/vless?ed=2048' });
    }
    return sendJson(res, 404, { error: 'not_found' });
  } catch (e) { return sendJson(res, 500, { error: e.message }); }
});
server.on('upgrade', function (req, socket, head) {
  try {
    if ((req.headers.upgrade || '').toLowerCase() !== 'websocket') { socket.destroy(); return; }
    handleUpgrade(req, socket, head);
  } catch (e) { try { socket.destroy(); } catch (_) {} }
});
server.listen(PORT, () => {
  console.log('omega-ws-core on ' + PORT);
  const ext = process.env.RENDER_EXTERNAL_URL;
  if (ext) setInterval(() => { fetch(ext + '/health').catch(() => {}); }, 4 * 60 * 1000);
});
