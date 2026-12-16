// আগে নেট থেকে নতুন ফাইল আনে, নেট না থাকলে সেভ করা কপি দেখায়
const C='khushir-ghar-v1';
const FILES=['index.html','manifest.json','icon-192.png','icon-512.png','video-maker.html','srt.html','script-writer.html','image-generator.html','prompt-ghor.html','prompts.json'];
self.addEventListener('install',e=>{
  e.waitUntil(caches.open(C).then(c=>Promise.allSettled(FILES.map(f=>c.add(f)))));
  self.skipWaiting();
});
self.addEventListener('activate',e=>{
  // একই ঠিকানার অন্য অ্যাপের ক্যাশ মোছা যাবে না
  e.waitUntil(caches.keys().then(k=>Promise.all(k.filter(n=>n.startsWith('khushir-ghar-')&&n!==C).map(n=>caches.delete(n)))).then(()=>self.clients.claim()));
});
self.addEventListener('fetch',e=>{
  const r=e.request;
  if(r.method!=='GET'||new URL(r.url).origin!==location.origin)return;
  e.respondWith(fetch(r).then(res=>{
    if(res.ok){const copy=res.clone();e.waitUntil(caches.open(C).then(c=>c.put(r,copy)))}
    return res;
  }).catch(()=>caches.match(r,{ignoreSearch:true}).then(m=>m||Response.error())));
});
