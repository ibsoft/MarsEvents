// Local test-only replay of a public Open-Meteo Greenwich response. CC BY 4.0.
const http = require('http');
const fs = require('fs');
const path = require('path');
const fixture = JSON.parse(fs.readFileSync(path.resolve(__dirname, '../../../core/src/test/resources/open-meteo-greenwich.json'), 'utf8'));
http.createServer((req, res) => {
  const u = new URL(req.url, 'http://localhost');
  if (req.method !== 'GET' || !u.pathname.endsWith('/v1/forecast')) { res.writeHead(501); res.end('Unmodeled test route'); return; }
  if (u.searchParams.get('timezone') !== 'GMT' || u.searchParams.get('timeformat') !== 'unixtime' || u.searchParams.get('wind_speed_unit') !== 'ms') { res.writeHead(400); res.end('Unexpected units in caller'); return; }
  if (u.pathname.startsWith('/rate/')) { res.writeHead(429, {'Retry-After':'120'}); res.end('{}'); return; }
  if (u.pathname.startsWith('/error/')) { res.writeHead(503, {'Content-Type':'text/html'}); res.end('<h1>Injected service failure</h1>'); return; }
  if (u.pathname.startsWith('/oversize/')) { const b='x'.repeat(2097153); res.writeHead(200, {'Content-Length':String(b.length)}); res.end(b); return; }
  const data = JSON.parse(JSON.stringify(fixture));
  if (u.pathname.startsWith('/null/')) data.hourly.cloud_cover_low[0] = null;
  if (u.pathname.startsWith('/badunit/')) data.hourly_units.wind_speed_10m = 'km/h';
  const send = () => { res.writeHead(200, {'Content-Type':'application/json'}); res.end(JSON.stringify(data)); };
  if (u.pathname.startsWith('/slow/')) setTimeout(send, 1000); else send();
}).listen(process.env.PORT);
