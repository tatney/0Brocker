(()=>{
 async function renderInvitation(){
 document.querySelector('#open').hidden=true;document.querySelector('#copy').hidden=true;document.querySelector('#status').textContent='';
 const params=new URLSearchParams(location.hash.slice(1));const code=params.get('code')||new URLSearchParams(location.search).get('code');
 const status=document.querySelector('#status');
 if(!/^[a-f0-9]{64}$/.test(code||'')){status.textContent='This invitation is incomplete. Ask your host for the original link.';return;}
 const open=document.querySelector('#open');open.hidden=false;
 open.href='intent://arrival?code='+code+'#Intent;scheme=hive;package=com.homeapp;end';
 const copy=document.querySelector('#copy');copy.hidden=false;copy.onclick=async()=>{try{await navigator.clipboard.writeText(code);status.textContent='Code copied. Open Hive → Destinations → Open invitation.';}catch{status.textContent='Copy this code into Destinations: '+code;}};
 try{const response=await fetch('arrival-config.json',{credentials:'omit'});const config=await response.json();
  if(config.androidStoreUrl && /^https:\/\/play\.google\.com\/store\/apps\/details\?id=com\.homeapp$/.test(config.androidStoreUrl)){
   const install=document.querySelector('#install');install.href=config.androidStoreUrl;install.hidden=false;document.querySelector('#testing').textContent='Install Hive, then reopen this invitation or paste the invitation code. No account is needed to follow directions.';
  }
 }catch{}
}
window.addEventListener('hashchange',renderInvitation);renderInvitation();
})();
