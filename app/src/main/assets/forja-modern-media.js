
/* MV stock video recovery. Keep the engine's end/error callbacks and save state. */
;(function(){
    "use strict";
    if(typeof Graphics==="undefined"||typeof document==="undefined"||
        typeof ForjaResources==="undefined"||typeof Graphics.playVideo!=="function"||
        typeof Graphics._playVideo!=="function")return;
    var play=Graphics.playVideo,load=Graphics._playVideo,state=null,serial=0;
    var isPlaying=Graphics.isVideoPlaying;
    if(typeof isPlaying==='function')Graphics.isVideoPlaying=function(){return !!(state&&state.owner===this&&state.nativeToken)||isPlaying.apply(this,arguments);};
    function absolute(src){try{return new URL(src,document.baseURI).href;}catch(e){return "";}}
    function report(message){try{console.log("FORJA_DIAG "+message);}catch(e){}}
    Graphics.playVideo=function(src){
        if(state&&state.nativeToken&&typeof ForjaResources.nativeStop==="function")ForjaResources.nativeStop(state.nativeToken);
        state={owner:this,original:absolute(src),alternate:"",attempted:false,nativeToken:null};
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
        if(s&&s.nativeToken&&video===s.owner._video){event.stopImmediatePropagation();return;}
        if(!s||s.attempted||!video||video!==s.owner._video||
            !video.error||(video.error.code!==3&&video.error.code!==4)||
            absolute(video.currentSrc||video.src)!==s.original)return;
        s.attempted=true;
        var other="";
        try{other=ForjaResources.alternate(s.original);}catch(e){}
        if(!other){
            var token=String(++serial),started=false;
            if(/\.mp4(?:\?|$)/i.test(s.original)&&typeof ForjaResources.nativePlay==="function"){
                try{started=ForjaResources.nativePlay(s.original,token,video.muted?0:video.volume);}catch(e){}
            }
            if(started){
                s.nativeToken=token;event.stopImmediatePropagation();video.pause();
                report("video fallback nativo "+s.original.split("/").pop());
            }else report("video fallback indisponivel");
            return;
        }
        s.alternate=other;
        // Stop the failing format's retry only after a real alternative exists.
        // The engine attaches its normal onloadeddata/onended/onerror handlers.
        event.stopImmediatePropagation();
        report("video fallback "+s.original.split("/").pop()+" -> "+other.split("/").pop());
        s.owner._playVideo(other);
    },true);
    if(typeof window!=="undefined")window.ForjaNativeVideoResult=function(token,ok,position,duration){
        var s=state;
        if(!s||s.nativeToken!==token)return;
        s.nativeToken=null;
        var video=s.owner._video;if(!video)return;
        if(ok){
            video.dispatchEvent(new CustomEvent("ended",{detail:{forjaNative:true,position:position,duration:duration}}));
        }else{
            report("video nativo falhou; devolver erro ao motor");
            video.dispatchEvent(new Event("error"));
        }
    };
})();
