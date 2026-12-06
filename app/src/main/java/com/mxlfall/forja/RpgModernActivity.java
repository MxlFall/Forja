package com.mxlfall.forja;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.*;
import android.webkit.*;
import android.widget.*;
import java.io.*;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.json.JSONArray;

/** Local web runtime; the selected game is the only readable resource root. */
public final class RpgModernActivity extends Activity {
    private static boolean webDirectoryReady;
    private WebView web;
    private RpgWebFiles files;
    private RpgWebSaves saves;
    private byte[] savePatch;
    private org.json.JSONObject translationPatch;
    private LinearLayout left,right,drawer;
    private FrameLayout overlay;
    private ForjaCompactKeyboard keyboard;
    private boolean closing;
    static Intent intent(Context c,Game g){
        return new Intent(c,RpgModernActivity.class).putExtra("forja_name",g.name).putExtra("forja_uri",g.uri);
    }
    @Override protected void onCreate(Bundle state){
        super.onCreate(state);
        try{
            String source=getIntent().getStringExtra("forja_uri"),name=getIntent().getStringExtra("forja_name");
            if(source==null||name==null||name.trim().isEmpty())throw new IOException("Selecione um jogo na biblioteca.");
            Game game=new Game(name,"RPG Maker",source);
            File original=RenPyGames.resolveExternalFolder(this,source).getCanonicalFile();
            String kind=PcGameValidator.rpg(original);
            if(!kind.equals("RPG Maker MV")&&!kind.equals("RPG Maker MZ"))throw new IOException("Selecione um jogo MV ou MZ.");
            File home=GameData.ensure(this,game).getCanonicalFile();
            String op=original.getPath(),hp=home.getPath();
            if(op.equals(hp)||op.startsWith(hp+File.separator)||hp.startsWith(op+File.separator))
                throw new IOException("Pasta do jogo e dados devem permanecer separadas.");
            files=new RpgWebFiles(original,RenPyGames.digest(home.getName()));
            saves=new RpgWebSaves(ForjaFolders.dir(ForjaFolders.dir(home,"Saves"),files.engine));
            try{
                File translationDir=ForjaFolders.dir(ForjaFolders.dir(home,"Confs"),"Traducao");
                if(ForjaTranslations.enabled(translationDir))translationPatch=ForjaTranslations.patch(translationDir);
            }catch(Exception e){android.util.Log.w("ForjaModern","Translation unavailable; using original data",e);}
            try(InputStream in=getAssets().open("forja-modern-save.js")){savePatch=readBounded(in,65536);}
            if(Build.VERSION.SDK_INT>=28&&!webDirectoryReady){
                WebView.setDataDirectorySuffix("forja-modern");webDirectoryReady=true;
            }
            configureWindow();
            web=new WebView(this);
            WebSettings settings=web.getSettings();
            settings.setJavaScriptEnabled(true);
            settings.setDomStorageEnabled(true);
            settings.setAllowFileAccess(false);
            settings.setAllowContentAccess(false);
            settings.setAllowFileAccessFromFileURLs(false);
            settings.setAllowUniversalAccessFromFileURLs(false);
            settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
            settings.setBlockNetworkLoads(true);
            settings.setJavaScriptCanOpenWindowsAutomatically(false);
            settings.setSupportMultipleWindows(false);
            settings.setGeolocationEnabled(false);
            settings.setMediaPlaybackRequiresUserGesture(false);
            settings.setCacheMode(WebSettings.LOAD_NO_CACHE);
            if(Build.VERSION.SDK_INT>=26)settings.setSafeBrowsingEnabled(false);
            web.setBackgroundColor(Color.BLACK);
            web.addJavascriptInterface(new SaveBridge(),"ForjaSaves");
            web.setWebViewClient(new WebViewClient(){
                @Override public WebResourceResponse shouldInterceptRequest(WebView view,WebResourceRequest request){return respond(request);}
                @Override public boolean shouldOverrideUrlLoading(WebView view,WebResourceRequest request){return !owns(request.getUrl());}
                @Override public boolean shouldOverrideUrlLoading(WebView view,String url){return !owns(Uri.parse(url));}
                @Override public void onReceivedError(WebView view,WebResourceRequest request,WebResourceError error){
                    if(request.isForMainFrame()&&!closing)Toast.makeText(RpgModernActivity.this,"Não foi possível abrir o jogo MV/MZ.",Toast.LENGTH_LONG).show();
                }
                @Override public boolean onRenderProcessGone(WebView view,RenderProcessGoneDetail detail){
                    Toast.makeText(RpgModernActivity.this,"O motor WebView encerrou a execução.",Toast.LENGTH_LONG).show();
                    if(web==view){android.view.ViewParent p=view.getParent();if(p instanceof ViewGroup)((ViewGroup)p).removeView(view);view.destroy();web=null;}
                    finish();return true;
                }
            });
            web.setWebChromeClient(new WebChromeClient(){
                @Override public void onPermissionRequest(PermissionRequest request){request.deny();}
                @Override public boolean onConsoleMessage(ConsoleMessage m){
                    if((getApplicationInfo().flags&ApplicationInfo.FLAG_DEBUGGABLE)!=0&&(m.message().startsWith("FORJA_MODERN_SMOKE")||m.message().startsWith("Forja: ")||m.messageLevel()==ConsoleMessage.MessageLevel.ERROR))
                        android.util.Log.i("ForjaModern",m.message());
                    return true;
                }
            });
            web.setDownloadListener((u,a,d,m,l)->Toast.makeText(this,"Downloads externos bloqueados.",Toast.LENGTH_SHORT).show());
            if(Build.VERSION.SDK_INT>=24){
                ServiceWorkerController sw=ServiceWorkerController.getInstance();
                ServiceWorkerWebSettings w=sw.getServiceWorkerWebSettings();
                w.setAllowFileAccess(false);w.setAllowContentAccess(false);w.setBlockNetworkLoads(true);
                sw.setServiceWorkerClient(new ServiceWorkerClient(){
                    @Override public WebResourceResponse shouldInterceptRequest(WebResourceRequest request){return respond(request);}
                });
            }
            buildLayout();
            web.loadUrl(files.entry());
        }catch(Exception e){
            android.util.Log.e("ForjaModern","Falha ao iniciar MV/MZ",e);
            Toast.makeText(this,"RPG Maker: "+e.getMessage(),Toast.LENGTH_LONG).show();finish();
        }
    }
    private void configureWindow(){
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON|WindowManager.LayoutParams.FLAG_FULLSCREEN);
        getWindow().getDecorView().setSystemUiVisibility(5894);
    }
    private boolean owns(Uri uri){try{return files.owns(URI.create(uri.toString()));}catch(Exception e){return false;}}
    private static byte[] readBounded(InputStream in,int cap)throws IOException{
        ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] buffer=new byte[8192];int n;
        while((n=in.read(buffer))!=-1){if(out.size()+n>cap)throw new IOException("Arquivo excede limite.");out.write(buffer,0,n);}
        return out.toByteArray();
    }
    private WebResourceResponse message(int status,String reason){
        return new WebResourceResponse("text/plain","UTF-8",status,reason,
            Collections.singletonMap("Cache-Control","no-store"),new ByteArrayInputStream(new byte[0]));
    }
    private WebResourceResponse respond(WebResourceRequest request){
        if(!owns(request.getUrl()))return message(403,"Forbidden");
        String method=request.getMethod();
        if(!"GET".equals(method)&&!"HEAD".equals(method))return message(405,"Method Not Allowed");
        try{
            File f=files.resolve(URI.create(request.getUrl().toString()));
            if(!f.isFile()||!f.canRead())return message(404,"Not Found");
            String mime=RpgWebFiles.mime(f);
            String encoding=mime.startsWith("text/")||mime.equals("application/javascript")||mime.equals("application/json")||mime.equals("image/svg+xml")?"UTF-8":null;
            Map<String,String> headers=new HashMap<>();
            headers.put("Cache-Control","no-store");
            headers.put("X-Content-Type-Options","nosniff");
            if(files.managers(f)){
                byte[] code;
                try(InputStream in=new FileInputStream(f)){code=readBounded(in,16*1024*1024);}
                headers.put("Content-Length",Long.toString((long)code.length+savePatch.length));
                InputStream body="HEAD".equals(method)?new ByteArrayInputStream(new byte[0]):
                    new SequenceInputStream(new ByteArrayInputStream(code),new ByteArrayInputStream(savePatch));
                return new WebResourceResponse(mime,encoding,200,"OK",headers,body);
            }
            if(translationPatch!=null&&RpgModernTranslations.isData(files,f)){
                byte[] data=null;
                try{data=RpgModernTranslations.translated(files,f,translationPatch);}
                catch(Exception e){android.util.Log.w("ForjaModern","Translation fallback: "+f.getName(),e);}
                if(data!=null){
                    headers.put("Content-Length",Integer.toString(data.length));
                    return new WebResourceResponse(mime,encoding,200,"OK",headers,
                        new ByteArrayInputStream("HEAD".equals(method)?new byte[0]:data));
                }
            }
            long size=f.length(),first=0,length=size;int status=200;
            String range=null;
            for(Map.Entry<String,String> e:request.getRequestHeaders().entrySet())if(e.getKey().equalsIgnoreCase("Range"))range=e.getValue();
            headers.put("Accept-Ranges","bytes");
            if(range!=null){
                try{
                    RpgWebFiles.Range r=RpgWebFiles.Range.parse(range,size);
                    first=r.first;length=r.length();status=206;
                    headers.put("Content-Range","bytes "+r.first+"-"+r.last+"/"+size);
                }catch(IOException e){
                    headers.put("Content-Range","bytes */"+size);
                    return new WebResourceResponse(mime,encoding,416,"Range Not Satisfiable",headers,new ByteArrayInputStream(new byte[0]));
                }
            }
            headers.put("Content-Length",Long.toString(length));
            InputStream body="HEAD".equals(method)?new ByteArrayInputStream(new byte[0]):RpgWebFiles.stream(f,first,length);
            return new WebResourceResponse(mime,encoding,status,status==206?"Partial Content":"OK",headers,body);
        }catch(Exception e){return message(403,"Forbidden");}
    }
    public final class SaveBridge {
        // Java null can become JS undefined through Chromium's Java bridge.
        // Always return a non-null JSON string with a typed payload.
        @JavascriptInterface public String read(String key){
            try{String value=saves.get(key);return new JSONArray().put(value==null?org.json.JSONObject.NULL:value).toString();}
            catch(IOException e){throw new IllegalStateException(e);}
        }
        @JavascriptInterface public void write(String key,String value){try{saves.set(key,value);}catch(IOException e){throw new IllegalStateException(e);}}
        @JavascriptInterface public void remove(String key){try{saves.remove(key);}catch(IOException e){throw new IllegalStateException(e);}}
        @JavascriptInterface public String keys(){try{return new JSONArray(Arrays.asList(saves.keys())).toString();}catch(IOException e){throw new IllegalStateException(e);}}
    }
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private LinearLayout row(){LinearLayout v=new LinearLayout(this);v.setGravity(Gravity.CENTER);return v;}
    private LinearLayout column(){LinearLayout v=new LinearLayout(this);v.setOrientation(LinearLayout.VERTICAL);v.setGravity(Gravity.CENTER_HORIZONTAL);return v;}
    private void buildLayout(){
        FrameLayout root=new FrameLayout(this);overlay=root;
        root.setBackgroundColor(Color.BLACK);
        root.addView(web,new FrameLayout.LayoutParams(-1,-1));
        left=column();right=column();
        LinearLayout top=row(),middle=row(),bottom=row();
        left.addView(top);left.addView(middle);left.addView(bottom);
        addKey(top,"▲","cursores_1/cima.png",38,46,46);
        addKey(middle,"◀","cursores_1/esquerda.png",37,46,46);
        middle.addView(new Space(this),new LinearLayout.LayoutParams(dp(46),dp(46)));
        addKey(middle,"▶","cursores_1/direita.png",39,46,46);
        addKey(bottom,"▼","cursores_1/baixo.png",40,46,46);
        addKey(right,"OK","03_acao/ok.png",13,54,54);
        addKey(right,"Voltar","02_funcoes/voltar.png",27,68,32);
        FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(-2,-2,Gravity.BOTTOM|Gravity.LEFT);
        lp.setMargins(dp(4),0,0,dp(4));root.addView(left,lp);
        FrameLayout.LayoutParams rp=new FrameLayout.LayoutParams(-2,-2,Gravity.BOTTOM|Gravity.RIGHT);
        rp.setMargins(0,0,dp(4),dp(4));root.addView(right,rp);
        View menu=button("Forja","11_forja/forja.png");
        FrameLayout.LayoutParams mp=new FrameLayout.LayoutParams(dp(72),dp(32),Gravity.TOP|Gravity.CENTER_HORIZONTAL);
        mp.topMargin=dp(4);root.addView(menu,mp);
        menu.setOnClickListener(v->options());
        View camera=button("Captura","02_funcoes/captura_de_tela.png");
        FrameLayout.LayoutParams cp=new FrameLayout.LayoutParams(dp(62),dp(28),Gravity.TOP|Gravity.CENTER_HORIZONTAL);
        cp.topMargin=dp(5);root.addView(camera,cp);camera.setTranslationX(-dp(70));camera.setOnClickListener(v->captureScene());
        drawer=column();drawer.setPadding(dp(6),dp(6),dp(6),dp(6));drawer.setBackgroundColor(0xf5222222);
        FrameLayout.LayoutParams dpLayout=new FrameLayout.LayoutParams(Math.min(dp(230),Math.max(dp(170),getResources().getDisplayMetrics().widthPixels/3)),-1,Gravity.RIGHT|Gravity.TOP);
        root.addView(drawer,dpLayout);drawer.setVisibility(View.GONE);menu.bringToFront();
        setContentView(root);
    }
    private View button(String text,String entry){
        try{
            android.graphics.Bitmap bitmap=null;
            if(text.equals("Forja")){
                try(InputStream in=getAssets().open("forja-oval.png")){bitmap=android.graphics.BitmapFactory.decodeStream(in);}catch(IOException ignored){}
            }
            if(bitmap==null){
                File current=VirtualButtons.current(this);
                if(current!=null){File f=new File(current,entry);if(f.isFile()&&f.getAbsoluteFile().equals(f.getCanonicalFile()))bitmap=android.graphics.BitmapFactory.decodeFile(f.getPath());}
            }
            if(bitmap==null){
                try(java.util.zip.ZipInputStream in=new java.util.zip.ZipInputStream(getAssets().open("forja-art/virtual-buttons.zip"))){
                    java.util.zip.ZipEntry e;
                    while((e=in.getNextEntry())!=null)if(e.getName().equals(entry)){byte[] b=readBounded(in,4*1024*1024);bitmap=android.graphics.BitmapFactory.decodeByteArray(b,0,b.length);break;}
                }
            }
            if(bitmap!=null){ImageButton b=new ImageButton(this);b.setImageBitmap(bitmap);b.setScaleType(ImageView.ScaleType.FIT_CENTER);b.setBackgroundColor(Color.TRANSPARENT);b.setPadding(0,0,0,0);b.setContentDescription(text);return b;}
        }catch(Exception ignored){}
        Button b=new Button(this);b.setText(text);b.setContentDescription(text);b.setAllCaps(false);return b;
    }
    private final Set<Integer> pressed=new HashSet<>();
    private void addKey(LinearLayout row,String text,String entry,int key,int w,int h){
        View b=button(text,entry);row.addView(b,new LinearLayout.LayoutParams(dp(w),dp(h)));
        b.setOnTouchListener((v,event)->{
            int action=event.getActionMasked();
            if(action==MotionEvent.ACTION_DOWN){if(pressed.add(key))send(key,true);}
            else if(action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_CANCEL){if(pressed.remove(key))send(key,false);if(action==MotionEvent.ACTION_UP)v.performClick();}
            return true;
        });
    }
    private void send(int code,boolean down){
        if(web==null)return;
        String key=code==13?"Enter":code==27?"Escape":code==37?"ArrowLeft":code==38?"ArrowUp":code==39?"ArrowRight":"ArrowDown";
        web.evaluateJavascript("(function(){var e=new KeyboardEvent('"+(down?"keydown":"keyup")+"',{key:'"+key+"',code:'"+key+"',bubbles:true,cancelable:true});try{Object.defineProperty(e,'keyCode',{get:function(){return "+code+";}});Object.defineProperty(e,'which',{get:function(){return "+code+";}});}catch(x){}document.dispatchEvent(e);})();",null);
    }
    private void releaseKeys(){for(Integer key:new ArrayList<>(pressed))send(key,false);pressed.clear();}
    private void drawerItem(String label,Runnable action){
        Button button=new Button(this);button.setText(label);button.setTextSize(13);button.setAllCaps(false);button.setTextColor(0xffe8dfcd);button.setBackgroundColor(0xff303030);
        drawer.addView(button,new LinearLayout.LayoutParams(-1,-2));button.setOnClickListener(v->action.run());
    }
    private void closeDrawer(){drawer.setVisibility(View.GONE);}
    private void options(){
        releaseKeys();
        if(drawer.getVisibility()==View.VISIBLE){closeDrawer();return;}
        drawer.removeAllViews();drawer.setVisibility(View.VISIBLE);
        drawerItem("Forja • "+files.engine,()->closeDrawer());
        drawerItem("Ocultar / mostrar controles",()->{int v=left.getVisibility()==View.VISIBLE?View.GONE:View.VISIBLE;left.setVisibility(v);right.setVisibility(v);closeDrawer();});
        drawerItem("Teclado Forja",()->{closeDrawer();showKeyboard();});
        drawerItem("Sair do jogo",()->quit());
        drawerItem("Fechar",()->closeDrawer());
    }
    private void showKeyboard(){
        if(keyboard!=null){keyboard.dismiss();return;}
        keyboard=new ForjaCompactKeyboard(this,overlay,text->{
            if(web==null)return;
            String value=org.json.JSONObject.quote(text);
            web.evaluateJavascript("(function(t){var e=document.activeElement;if(e&&(e.tagName==='INPUT'||e.tagName==='TEXTAREA')&&!e.readOnly&&!e.disabled){if(t==='\\n'){e.dispatchEvent(new KeyboardEvent('keydown',{key:'Enter',bubbles:true}));return;}var a=e.selectionStart,b=e.selectionEnd;if(a===null||b===null)return;if(t==='\\b'){if(a===b)a=Math.max(0,a-1);t='';}e.setRangeText(t,a,b,'end');e.dispatchEvent(new Event('input',{bubbles:true}));}else if(t==='\\n'){document.dispatchEvent(new KeyboardEvent('keydown',{key:'Enter',keyCode:13,bubbles:true}));}})("+value+");",null);
        },()->keyboard=null);
    }
    private void captureScene(){
        closeDrawer();if(web==null||web.getWidth()<1||web.getHeight()<1)return;
        // The WebView alone is drawn; native controls are separate siblings.
        android.graphics.Bitmap bitmap=null;
        try{
            int w=web.getWidth(),h=web.getHeight();
            float scale=Math.min(1f,1280f/Math.max(w,h));
            bitmap=android.graphics.Bitmap.createBitmap(Math.max(1,Math.round(w*scale)),Math.max(1,Math.round(h*scale)),android.graphics.Bitmap.Config.ARGB_8888);
            android.graphics.Canvas canvas=new android.graphics.Canvas(bitmap);canvas.scale(scale,scale);web.draw(canvas);
            File folder=ForjaFolders.dir(ForjaFolders.root(),"Capturas de Tela");
            File target=GameData.safeChild(folder,new java.text.SimpleDateFormat("yyyyMMdd-HHmmss",Locale.ROOT).format(new Date())+"-"+UUID.randomUUID().toString().substring(0,8)+".png");
            try(FileOutputStream out=new FileOutputStream(target)){if(!bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG,100,out))throw new IOException("PNG");}
            Toast.makeText(this,"Captura salva.",Toast.LENGTH_SHORT).show();
        }catch(Exception e){Toast.makeText(this,"Falha ao capturar a tela.",Toast.LENGTH_SHORT).show();}
        finally{if(bitmap!=null)bitmap.recycle();}
    }
    private void quit(){
        drawer.removeAllViews();drawer.setVisibility(View.VISIBLE);
        drawerItem("Sair? Salve pelo menu do jogo antes.",()->{});
        drawerItem("Confirmar",()->finish());drawerItem("Cancelar",()->closeDrawer());
    }
    @Override public void onBackPressed(){quit();}
    @Override protected void onPause(){releaseKeys();if(web!=null)web.onPause();super.onPause();}
    @Override protected void onResume(){super.onResume();if(web!=null)web.onResume();}
    @Override protected void onDestroy(){
        closing=true;
        if(Build.VERSION.SDK_INT>=24)ServiceWorkerController.getInstance().setServiceWorkerClient(null);
        if(web!=null){web.removeJavascriptInterface("ForjaSaves");web.stopLoading();android.view.ViewParent p=web.getParent();if(p instanceof ViewGroup)((ViewGroup)p).removeView(web);web.destroy();web=null;}
        super.onDestroy();
    }
}
