// Odia Lekha Studio: keeps a copy on this device so the installed app opens without internet.
// The newest version from the website is always tried first.
const C='odia-lekha-v1',F=['./','fonts-open.js','fonts-lincon.js','fonts-collected.js','local.js','art.js','backs.js','mp4-muxer.js','icon.png','icon-192.png','icon-512.png','manifest.webmanifest'],BASE=new URL('./',self.location).href,OK=new Set(F.map(f=>new URL(f,BASE).href));
self.addEventListener('install',e=>e.waitUntil(caches.open(C).then(c=>c.addAll(F.map(f=>new Request(f,{cache:'reload'})))).then(()=>self.skipWaiting())));
self.addEventListener('activate',e=>e.waitUntil(caches.keys().then(k=>Promise.all(k.filter(n=>n.startsWith('odia-lekha-')&&n!==C).map(n=>caches.delete(n)))).then(()=>self.clients.claim())));
self.addEventListener('fetch',e=>{const r=e.request,u=new URL(r.url);u.search=u.hash='';let k=u.href;if(k===BASE+'index.html')k=BASE;if(r.method!=='GET'||!OK.has(k))return;
  e.respondWith((async()=>{const c=await caches.open(C),old=await c.match(k);
    const net=fetch(k,{cache:'no-cache'}).then(async x=>{if(x.ok){await c.put(k,x.clone());return x}throw 0});
    e.waitUntil(net.catch(()=>{}));
    if(!old)return net;
    return Promise.race([net.catch(()=>old),new Promise(y=>setTimeout(()=>y(old),4000))])})())});
