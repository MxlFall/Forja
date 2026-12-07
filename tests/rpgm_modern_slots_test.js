const vm=require("vm"),fs=require("fs"),assert=require("assert");
const patch=fs.readFileSync("app/src/main/assets/forja-modern-save.js","utf8");
async function run(mz){
    const disk=new Map(),native=new Map();let global=[],counter=100,loaded=0;
    const bridge={read:k=>JSON.stringify([disk.has(k)?disk.get(k):null]),write:(k,v)=>disk.set(k,v),remove:k=>disk.delete(k),keys:()=>JSON.stringify([...disk.keys()])};
    class Storage{getItem(){return null}setItem(){}removeItem(){}clear(){}key(){return null}}
    class Scene_Map{};class Scene_Title{};
    const storage={exists:id=>native.has(id),remove:id=>native.delete(id)};
    if(mz)storage.forageKey=n=>"rmmzsave."+n;else storage.webStorageKey=n=>"RPG File"+n;
    const key=id=>mz?"file"+id:id;
    const dm={_globalInfo:global,loadGlobalInfo:()=>global,saveGlobalInfo:g=>{if(g)global=g;},savefileInfo:id=>global[id],saveGame:id=>{native.set(key(id),"game");global[id]={timestamp:++counter};return mz?Promise.resolve(0):true;},loadGame:id=>{loaded=id;return mz?Promise.resolve(0):true;}};
    const scene={_scene:new Scene_Map(),isSceneChanging:()=>false,goto:()=>{}};
    const ctx={window:{ForjaSaves:bridge,localStorage:new Storage()},Storage,StorageManager:storage,DataManager:dm,console,Promise,Scene_Map,Scene_Title,SceneManager:scene,$gameSystem:{isSaveEnabled:()=>true,onBeforeSave:()=>{},versionId:()=>1,onAfterLoad:()=>{}},$gameParty:{inBattle:()=>false},$gameMessage:{isBusy:()=>false},$gameMap:{isEventRunning:()=>false},$dataSystem:{versionId:1},Graphics:{_canvas:null}};
    vm.runInNewContext(patch,ctx);
    const api=ctx.window.ForjaNativeSlots;
    async function op(action,id=0,revision="-",name=""){
        assert(api.start(action,id,revision,name));
        for(let i=0;i<30;i++){await Promise.resolve();const r=api.poll();if(r)return r;}
        throw Error("No response");
    }
    let r=await op("list");assert(r.ok&&!r.slots[0].occupied);
    r=await op("save",1);assert(r.ok&&r.slots[0].occupied);let revision=r.slots[0].revision;
    r=await op("rename",1,revision,"Árvore");assert(r.ok&&r.slots[0].name==="Árvore");
    r=await op("save",1,"-");assert(!r.ok,"stale overwrite must fail");
    r=await op("load",1,revision);assert(r.ok&&loaded===1);
    dm.saveGame(1);r=await op("list");assert(r.ok&&r.slots[0].name==="","metadata invalidation");
    r=await op("delete",1,r.slots[0].revision);assert(r.ok&&!r.slots[0].occupied);
    ctx.$gameMessage.isBusy=()=>true;r=await op("save",2);assert(!r.ok,"busy map");
    console.log("FORJA_NATIVE_SLOTS OK "+(mz?"MZ":"MV"));
}
(async()=>{await run(false);await run(true)})().catch(e=>{console.error(e);process.exit(1)});

{
    const src=patch.slice(patch.indexOf("/* MV/MZ stock cutscenes"));
    const attrs={controls:""},calls={};let observeOptions,observer,pending=false,writes=0;
    function mutation(k){writes++;if(observer&&observeOptions.attributes&&observeOptions.attributeFilter.includes(k))pending=true;}
    const video={tagName:"VIDEO",hasAttribute:k=>k in attrs,setAttribute:(k,v)=>{attrs[k]=v;mutation(k);},removeAttribute:k=>{delete attrs[k];mutation(k);}};
    Object.defineProperty(video,"playsInline",{get:()=>("playsinline" in attrs),set:v=>{if(v)video.setAttribute("playsinline","");else video.removeAttribute("playsinline");}});
    Object.defineProperty(video,"controls",{get:()=>("controls" in attrs),set:v=>{if(v)video.setAttribute("controls","");else video.removeAttribute("controls");}});
    const document={documentElement:{},getElementById:id=>id==="GameVideo"?video:null,addEventListener:(e,f)=>{calls[e]=f;}};
    class Observer{constructor(fn){observer=fn;}observe(target,options){observeOptions=options;}}
    vm.runInNewContext(src,{document,MutationObserver:Observer});
    function drain(){let turns=0;while(pending){if(++turns>10)throw Error("Infinite reflected attribute observer loop");pending=false;observer();}}
    drain();
    if(video.controls||!video.playsInline||!("playsinline" in attrs)||("controls" in attrs))throw Error("Inline video attributes not applied");
    let before=writes;observer();drain();if(writes!==before)throw Error("Video normalization is not idempotent");
    video.controls=true;calls.play();drain();
    if(video.controls||("controls" in attrs))throw Error("Video controls returned");
    console.log("FORJA_INLINE_VIDEO reflected attributes and event loop OK");
}
