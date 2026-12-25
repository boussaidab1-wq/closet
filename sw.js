/* Closet service worker: only receives pictures shared to the app. It caches nothing else, so updates and your data are unaffected. */
self.addEventListener('install',()=>self.skipWaiting());
self.addEventListener('activate',e=>e.waitUntil(self.clients.claim()));
self.addEventListener('fetch',e=>{const u=new URL(e.request.url);
  if(e.request.method==='POST'&&u.pathname.endsWith('/share-target')){e.respondWith((async()=>{
    try{const fd=await e.request.formData(),f=fd.get('photo')||[...fd.values()].find(v=>v instanceof File);
      if(f){const c=await caches.open('closet-share');await c.put('shared',new Response(f,{headers:{'Content-Type':f.type||'image/jpeg'}}))}}catch(err){}
    return Response.redirect(u.pathname.replace(/share-target$/,'')+'#shared',303)})())}});
