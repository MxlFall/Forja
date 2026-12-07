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
