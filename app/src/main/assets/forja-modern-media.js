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
        if(!s||!video||video!==s.owner._video||
            !video.error||(video.error.code!==3&&video.error.code!==4)||
            (absolute(video.currentSrc||video.src)!==s.original&&absolute(video.currentSrc||video.src)!==s.alternate))return;
        var other="";
        if(!s.attempted){s.attempted=true;try{other=ForjaResources.alternate(s.original);}catch(e){}}
        if(!other){
            var token=String(++serial),started=false;
            var mp4=/\.mp4(?:\?|$)/i.test(s.original)?s.original:/\.mp4(?:\?|$)/i.test(s.alternate)?s.alternate:"";
            if(!s.nativeAttempted&&mp4&&typeof ForjaResources.nativePlay==="function"){
                s.nativeAttempted=true;
                try{started=ForjaResources.nativePlay(mp4,token,video.muted?0:video.volume);}catch(e){}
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
            if(typeof s.owner._videoLoading==="boolean")s.owner._videoLoading=false;
            video.dispatchEvent(new CustomEvent("ended",{detail:{forjaNative:true,position:position,duration:duration}}));
        }else{
            report("video nativo falhou; devolver erro ao motor");
            video.dispatchEvent(new Event("error"));
        }
    };
})();


;(function(){
    "use strict";
    if(typeof ForjaFiles==="undefined"||typeof document==="undefined")return;
    function select(src,kind,encrypted){
        try{
            var url=new URL(src,document.baseURI).href;
            var selected=ForjaFiles.media(url,kind,!!encrypted);
            if(selected&&selected!==url){console.log("FORJA_DIAG media selecionada "+selected.split("/").pop());return selected;}
        }catch(e){}
        return src;
    }
    if(typeof WebAudio!=="undefined"&&typeof WebAudio.prototype.initialize==="function"){
        var init=WebAudio.prototype.initialize;
        WebAudio.prototype.initialize=function(url){
            var encrypted=(typeof Decrypter!=="undefined"&&Decrypter.hasEncryptedAudio)||
                (typeof Utils!=="undefined"&&typeof Utils.hasEncryptedAudio==="function"&&Utils.hasEncryptedAudio());
            var args=Array.prototype.slice.call(arguments);args[0]=select(url,"audio",encrypted);
            return init.apply(this,args);
        };
    }
    if(typeof Graphics!=="undefined"&&typeof Graphics.playVideo==="function"){
        var play=Graphics.playVideo;
        Graphics.playVideo=function(src){var args=Array.prototype.slice.call(arguments);args[0]=select(src,"video",false);return play.apply(this,args);};
    }
    if(typeof Video!=="undefined"&&typeof Video.play==="function"){
        var mzPlay=Video.play;
        Video.play=function(src){var args=Array.prototype.slice.call(arguments);args[0]=select(src,"video",false);return mzPlay.apply(this,args);};
    }
    if(typeof XMLHttpRequest!=="undefined"){
        var open=XMLHttpRequest.prototype.open;
        XMLHttpRequest.prototype.open=function(method,url){
            var result=open.apply(this,arguments),s=String(url);
            if(/(?:^|\/)audio\//.test(s)){
                var xhr=this;
                xhr.addEventListener("loadend",function(){if(xhr.status<200||xhr.status>=300)console.log("FORJA_DIAG audio HTTP "+xhr.status+" "+s.split("/").pop());},{once:true});
            }
            return result;
        };
    }
})();
