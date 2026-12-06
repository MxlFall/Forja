
/* Appended in memory to the original manager script; never edits the game. */
;(function(){
    "use strict";
    var bridge=window.ForjaSaves;
    if(!bridge||typeof StorageManager==="undefined")throw new Error("Forja: ponte de saves indisponível");
    if(StorageManager.__forjaInstalled)return;
    StorageManager.__forjaInstalled=true;
    function get(key){
        var raw=bridge.read(String(key));
        var envelope=JSON.parse(String(raw));
        if(!Array.isArray(envelope)||envelope.length!==1||
            (envelope[0]!==null&&typeof envelope[0]!=="string"))
            throw new Error("Forja: resposta de save inválida");
        return envelope[0];
    }
    function put(key,value){bridge.write(String(key),String(value));}
    function remove(key){bridge.remove(String(key));}
    function keys(){return JSON.parse(String(bridge.keys()));}
    if(typeof StorageManager.forageKey==="function"){
        // MZ: preserve the stock compression and key-generation methods.
        // StorageManager.saveZip/loadZip continue calling the functions below.
        StorageManager.updateForageKeys=function(){
            var manager=this;
            manager._forageKeysUpdated=false;
            return Promise.resolve().then(function(){
                manager._forageKeys=keys();manager._forageKeysUpdated=true;return 0;
            });
        };
        StorageManager.forageExists=function(name){return get(this.forageKey(name))!==null;};
        StorageManager.saveToForage=function(name,zip){
            var manager=this;
            return Promise.resolve().then(function(){put(manager.forageKey(name),zip);return manager.updateForageKeys();});
        };
        StorageManager.loadFromForage=function(name){
            var manager=this;
            return Promise.resolve().then(function(){return get(manager.forageKey(name));});
        };
        StorageManager.removeForage=function(name){
            var manager=this;
            return Promise.resolve().then(function(){remove(manager.forageKey(name));return manager.updateForageKeys();});
        };
        console.log("Forja: MZ storage ready");
    }else if(typeof StorageManager.webStorageKey==="function"){
        // MV: backup and restore also use localStorage directly. Route its
        // explicit method calls, including backup keys; leave sessionStorage alone.
        var store=window.localStorage, proto=Storage.prototype;
        var read=proto.getItem,write=proto.setItem,del=proto.removeItem;
        var clear=proto.clear,keyAt=proto.key;
        proto.getItem=function(k){return this===store?get(k):read.call(this,k);};
        proto.setItem=function(k,v){if(this===store)put(k,v);else write.call(this,k,v);};
        proto.removeItem=function(k){if(this===store)remove(k);else del.call(this,k);};
        proto.key=function(n){return this===store?(keys()[Number(n)]||null):keyAt.call(this,n);};
        proto.clear=function(){if(this===store){keys().forEach(remove);}else clear.call(this);};
        // Some plugins inspect Storage.length. Standard MV saves do not need it.
        var length=Object.getOwnPropertyDescriptor(proto,"length");
        if(length&&length.configurable&&length.get)Object.defineProperty(proto,"length",{
            configurable:true,enumerable:length.enumerable,get:function(){return this===store?keys().length:length.get.call(this);}
        });
        console.log("Forja: MV storage ready");
    }else{
        throw new Error("Forja: StorageManager não reconhecido; salvamento não validado");
    }
})();
