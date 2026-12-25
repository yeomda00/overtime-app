// 화면 파일만 보관한다. 근무 기록은 localStorage에 있고 여기서 건드리지 않는다.
const C='overtime-shell-2',FILES=['./','manifest.webmanifest','icon-180.png','icon-192.png','icon-512.png'];
self.addEventListener('install',e=>e.waitUntil(caches.open(C).then(c=>c.addAll(FILES)).then(()=>self.skipWaiting())));
self.addEventListener('activate',e=>e.waitUntil(caches.keys().then(k=>Promise.all(k.filter(x=>x.startsWith('overtime-shell-')&&x!==C).map(x=>caches.delete(x)))).then(()=>self.clients.claim())));
self.addEventListener('fetch',e=>{
  if(e.request.method!=='GET')return;
  const u=new URL(e.request.url),font=u.host==='cdn.jsdelivr.net';
  if(!font&&u.origin!==location.origin)return;
  if(u.pathname.endsWith('.apk'))return;
  const net=async()=>{const r=await(font?fetch(e.request):fetch(e.request,{cache:'no-store'}));/* GitHub Pages의 10분 보관을 건너뛴다 */if(r.ok||r.type==='opaque'){const c=await caches.open(C);await c.put(e.request,r.clone())}return r};
  e.respondWith((async()=>{
    const hit=await caches.match(e.request,{ignoreSearch:!font});
    if(font&&hit)return hit;
    try{return await net()}catch(x){const b=hit||(e.request.mode==='navigate'&&await caches.match('./'));if(b)return b;throw x}
  })());
});
