// Nur für den Testlauf im iPhone-Simulator (build-ios.yml). Kommt nie in die fertige App. Erfundene Beispieldaten.
(function(){
  const d=n=>{const x=new Date();x.setDate(x.getDate()+n);return x.getFullYear()+"-"+String(x.getMonth()+1).padStart(2,"0")+"-"+String(x.getDate()).padStart(2,"0")};
  const S=(...l)=>l.map(([w,r,ok])=>({w,r,...(ok?{ok:1}:{})}));
  if(!localStorage.getItem("gymlog.v1")){
    const x=new Date(Date.now()-6e5),k=d(0)+"T"+String(x.getHours()).padStart(2,"0")+":"+String(x.getMinutes()).padStart(2,"0");
    localStorage.setItem("gymlog.v1",JSON.stringify({lastBk:d(0),custom:[],sessions:{[k]:[{ex:"Plank",tm:1,bw:1,sets:S(["","62",1],["",""],["",""])},{ex:"Beinpresse",tm:0,sets:S(["80","10",1],["",""],["",""])}],[d(-2)+"T17:00"]:[{ex:"Plank",tm:1,bw:1,sets:S(["","60"],["","55"],["","50"])},{ex:"Beinpresse",tm:0,sets:S(["80","9"],["80","9"],["80","8"])},{ex:"Latzug (breit)",tm:0,sets:S(["60","8"],["60","8"])}]}}));
  }
  const w=ms=>new Promise(r=>setTimeout(r,ms)),R={ok:{},fehler:[]};
  addEventListener("error",e=>R.fehler.push(String(e.message)));addEventListener("unhandledrejection",e=>R.fehler.push("Promise: "+(e.reason&&e.reason.message||e.reason)));
  const C=window.Capacitor,P=()=>C.Plugins,put=async()=>P().Filesystem.writeFile({path:"test.json",directory:"DOCUMENTS",encoding:"utf8",data:JSON.stringify(R)});
  const run=async(n,f)=>{try{R.ok[n]=await f()}catch(e){R.ok[n]="FEHLER "+(e&&e.message||e)}await put()};
  const klick=s=>{const e=document.querySelector(s);if(!e)throw new Error("fehlt "+s);e.click()};
  addEventListener("load",async()=>{
    await w(1500);
    await run("plattform",async()=>C.getPlatform()+" "+C.isNativePlatform()+" "+Object.keys(P()).join());
    await run("breite",async()=>[innerWidth,innerHeight,document.documentElement.scrollWidth,getComputedStyle(document.querySelector("nav")).paddingBottom,getComputedStyle(document.body).paddingTop,document.fonts.check("16px Barlow")].join(" "));
    await run("vibrieren",async()=>{await P().GymExtra.buzz();return true});
    await run("stoppuhr",async()=>{klick('.swb[data-j="1"]');await w(3200);return document.querySelector(".run input").value});
    await w(5000);
    await run("gestoppt",async()=>{klick('.run .swb');return db.sessions[cur][0].sets[1].r});
    await run("wach",async()=>{await P().GymExtra.wach({an:true});await P().GymExtra.wach({an:false});return true});
    await run("sicherung",async()=>{db.abLast="";db.abTry="";await autoBackup();const r=await P().Filesystem.readdir({path:"Sicherungen",directory:"DOCUMENTS"});return [db.abErr,r.files.map(f=>f.name||f).join()]});
    await run("zweitkopie",async()=>{await zkSave();const r=await P().Filesystem.readFile({path:"gymlog-stand.json",directory:"LIBRARY",encoding:"utf8"});return Object.keys(JSON.parse(r.data).sessions).length});
    await run("bild",async()=>{const cv=await weekImage();const r=await P().Filesystem.writeFile({path:"probe.png",data:cv.toDataURL("image/png").split(",")[1],directory:"CACHE"});return r.uri.slice(-20)});
    for(const v of ["rev","plan","body","set"]){await run("seite_"+v,async()=>{klick(v==="rev"?'#app [data-v=rev]':'nav [data-v='+v+']');return document.querySelector("#app h1").textContent});await w(5000)}
    await run("dunkel",async()=>{db.theme="dark";applyTheme();klick("nav [data-v=train]");scrollTo(0,0);return true});await w(5000);
    await run("mitteilung_vorher",async()=>(await P().LocalNotifications.checkPermissions()).display);
    klick('[data-act=pau][data-i="1"]');await w(4000);await run("fertig",async()=>true);
  });
})();
