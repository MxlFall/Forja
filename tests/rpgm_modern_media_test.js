const vm=require("vm"),fs=require("fs"),assert=require("assert");
const code=fs.readFileSync("app/src/main/assets/forja-modern-media.js","utf8");
const base="https://game.forja.invalid/",src=base+"movies/Opening_ptbr.mp4",alt=base+"movies/Opening_ptbr.webm";
let events={},loads=[],lookups=0,stops=0,allow=true;
const video={error:{code:3},currentSrc:src};
const Graphics={_video:video,playVideo(s){this._playVideo(s)},_playVideo(s){loads.push(s);video.currentSrc=new URL(s,base).href}};
const document={baseURI:base,addEventListener(name,fn){events[name]=fn}};
const ForjaResources={alternate(s){lookups++;return allow&&s===src?alt:""}};
vm.runInNewContext(code,{Graphics,document,ForjaResources,URL,console});
function error(target=video){events.error({target,stopImmediatePropagation(){stops++}})}
Graphics.playVideo("movies/Opening_ptbr.mp4");
error();assert.deepStrictEqual(loads,["movies/Opening_ptbr.mp4",alt]);assert.equal(stops,1);
Graphics._playVideo("movies/Opening_ptbr.mp4");assert.equal(loads.at(-1),alt);
error();assert.equal(lookups,1);assert.equal(stops,1); // alternate failure keeps engine policy
Graphics.playVideo(src);error({error:{code:3},currentSrc:src});assert.equal(lookups,1);
video.error.code=2;error();assert.equal(lookups,1);
video.error.code=3;allow=false;error();assert.equal(lookups,2);assert.equal(stops,1);
Graphics.playVideo(src);allow=true;error();assert.equal(lookups,3);assert.equal(stops,2);
Graphics.playVideo(base+"movies/Other.mp4");error();assert.equal(stops,2);
console.log("MV video same-name fallback, retries, isolation and new playback passed.");

let nativeEvents=[],nativeCalls=[],nativeStops=[];
const win={},v2={error:{code:3},currentSrc:src,volume:0.4,muted:false,pause(){},dispatchEvent(e){nativeEvents.push(e)}};
const g2={_video:v2,playVideo(s){this._playVideo(s)},_playVideo(s){v2.currentSrc=new URL(s,base).href},isVideoPlaying(){return false}};
const bridge={alternate:()=>"",nativePlay(s,t,v){nativeCalls.push([s,t,v]);return true},nativeStop(t){nativeStops.push(t)}};
class E{constructor(type,init){this.type=type;this.detail=init&&init.detail}}
vm.runInNewContext(code,{Graphics:g2,document,ForjaResources:bridge,window:win,URL,console,Event:E,CustomEvent:E});
g2.playVideo(src);error(v2);assert.equal(g2.isVideoPlaying(),true);assert.equal(nativeCalls.length,1);
win.ForjaNativeVideoResult("999",true,46000,46000);assert.equal(nativeEvents.length,0);
win.ForjaNativeVideoResult(nativeCalls[0][1],true,46000,46000);assert.equal(nativeEvents[0].type,"ended");assert.equal(g2.isVideoPlaying(),false);
g2.playVideo(src);error(v2);win.ForjaNativeVideoResult(nativeCalls[1][1],false,0,0);assert.equal(nativeEvents[1].type,"error");
g2.playVideo(src);error(v2);g2.playVideo(src);assert.equal(nativeStops.length,1);
console.log("Native completion, error, cancellation and engine waiting passed.");
