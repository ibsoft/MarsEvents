// Test-only recorded public Athens geocoding response plus explicit failure injections.
const http=require('http'), fs=require('fs'), path=require('path');
const original=fs.readFileSync(path.resolve(__dirname,'../../../core/src/test/resources/nasa-M20_waypoints_current.json'),'utf8');
http.createServer((req,res)=>{
 const p=new URL(req.url,'http://localhost').pathname;
 if(req.method!=='GET'){res.writeHead(501);res.end('Unmodeled method');return;}
 if(p==='/rate'){res.writeHead(429,{'Retry-After':'120'});res.end('{}');return;}
 if(p==='/error'){res.writeHead(503);res.end('<h1>Injected unavailable</h1>');return;}
 if(p==='/redirect'){res.writeHead(302,{Location:'/good'});res.end();return;}
 if(p==='/oversize'){const b='x'.repeat(2097153);res.writeHead(200,{'Content-Length':String(b.length)});res.end(b);return;}
 if(!['/good','/invalid','/slow','/empty'].includes(p)){res.writeHead(501);res.end('Unmodeled route');return;}
 let body=original;
 if(p==='/invalid'){const j=JSON.parse(body);j.features[0].geometry.coordinates[1]=999;body=JSON.stringify(j);}
 if(p==='/empty')body='{}';
 const send=()=>{res.writeHead(200,{'Content-Type':p==='/empty'?'application/x-ndjson':'application/json'});res.end(body)};
 if(p==='/slow')setTimeout(send,1000);else send();
}).listen(process.env.PORT);
