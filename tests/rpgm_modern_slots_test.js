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
    let attrs={controls:""},calls={};
    const video={tagName:"VIDEO",controls:true,playsInline:false,hasAttribute:k=>k in attrs,setAttribute:(k,v)=>{attrs[k]=v;},removeAttribute:k=>{delete attrs[k];}};
    const document={documentElement:{},getElementById:id=>id==="GameVideo"?video:null,addEventListener:(e,f)=>{calls[e]=f;}};
    class Observer{constructor(fn){this.fn=fn;}observe(){this.fn();}}
    vm.runInNewContext(src,{document,MutationObserver:Observer});
    if(video.controls||!video.playsInline||!("playsinline" in attrs)||("controls" in attrs))throw Error("Inline video attributes not applied");
    video.controls=true;attrs.controls="";calls.play();
    if(video.controls||("controls" in attrs))throw Error("Video controls returned");
    console.log("FORJA_INLINE_VIDEO markup OK");
}
