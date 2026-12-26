// Android app: save into the phone's Photos, Movies or Downloads.
if(window.OdiaApp){
  const A=OdiaApp,use=window.claude.use;let busy=null;
  const b64=b=>new Promise((r,j)=>{const f=new FileReader;f.onload=()=>r(f.result.slice(f.result.indexOf(',')+1));f.onerror=j;f.readAsDataURL(b)});
  const err=c=>Object.assign(new Error(c),{code:c});
  const save=async({filename,data})=>{
    if(busy)throw err('rate_limited');
    const b=data instanceof Blob?data:new Blob([data]),N=786432;busy=1;
    try{
      if(!A.begin())throw err('failed');
      for(let i=0;i<b.size;i+=N)if(!A.part(await b64(b.slice(i,i+N))))throw err('failed');
      const r=await new Promise(ok=>{window.__odiaSaved=ok;A.end(filename)});
      if(r!=='saved')throw err(r);
      return{status:'saved'};
    }finally{busy=null}
  };
  window.claude={use:async n=>n==='downloads'?{save}:use(n)};
  try{Object.defineProperty(navigator,'clipboard',{configurable:true,value:{writeText:async t=>A.copyText(t)}})}catch(e){}
}
