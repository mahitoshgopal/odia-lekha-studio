// Standalone edition: saving and "My writings" work without any server.
// Writings stay in this browser (localStorage). Use "Download backup" to keep a copy.
if(!window.claude){
  const KEY='odia-lekha-shelf',read=()=>{try{return JSON.parse(localStorage.getItem(KEY))||{}}catch(e){return{}}},subs=[];
  const emit=()=>{const d=read();subs.forEach(f=>f({docs:Object.keys(d).map(id=>({id,data:()=>d[id]}))}))};
  const write=d=>{localStorage.setItem(KEY,JSON.stringify(d));emit()};
  const col={doc:id=>({id,set:async v=>{const d=read();d[id]=v;write(d)},delete:async()=>{const d=read();delete d[id];write(d)}}),onSnapshot:f=>{subs.push(f);setTimeout(emit)}};
  const api={db:{collection:()=>col},user:{id:async()=>'me'},downloads:{save:async({filename,data})=>{const u=URL.createObjectURL(data instanceof Blob?data:new Blob([data])),a=document.createElement('a');a.href=u;a.download=filename;document.body.append(a);a.click();a.remove();setTimeout(()=>URL.revokeObjectURL(u),60000);return{status:'saved'}}}};
  window.claude={use:async n=>api[n]||null};
}
