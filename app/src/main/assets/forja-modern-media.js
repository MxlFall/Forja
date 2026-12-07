
/* MV stock video recovery. Keep the engine's end/error callbacks and save state. */
;(function(){
    "use strict";
    if(typeof Graphics==="undefined"||typeof document==="undefined"||
        typeof ForjaResources==="undefined"||typeof Graphics.playVideo!=="function"||
        typeof Graphics._playVideo!=="function")return;
    var play=Graphics.playVideo,load=Graphics._playVideo,state=null;
    function absolute(src){try{return new URL(src,document.baseURI).href;}catch(e){return "";}}
    function report(message){try{console.log("FORJA_DIAG "+message);}catch(e){}}
    Graphics.playVideo=function(src){
        state={owner:this,original:absolute(src),alternate:"",attempted:false};
        return play.apply(this,arguments);
    };
    Graphics._playVideo=function(src){
        // Stock ResourceHandler binds _playVideo with the original filename.
        // Once switched, retries must never start the failed format again.
        if(state&&state.owner===this&&state.alternate&&absolute(src)===state.original){
            var args=Array.prototype.slice.call(arguments);args[0]=state.alternate;
            return load.apply(this,args);
        }
        return load.apply(this,arguments);
    };
    document.addEventListener("error",function(event){
        var video=event.target,s=state;
        if(!s||s.attempted||!video||video!==s.owner._video||
            !video.error||(video.error.code!==3&&video.error.code!==4)||
            absolute(video.currentSrc||video.src)!==s.original)return;
        s.attempted=true;
        var other="";
        try{other=ForjaResources.alternate(s.original);}catch(e){}
        if(!other){report("video fallback indisponivel");return;}
        s.alternate=other;
        // Stop the failing format's retry only after a real alternative exists.
        // The engine attaches its normal onloadeddata/onended/onerror handlers.
        event.stopImmediatePropagation();
        report("video fallback "+s.original.split("/").pop()+" -> "+other.split("/").pop());
        s.owner._playVideo(other);
    },true);
})();
