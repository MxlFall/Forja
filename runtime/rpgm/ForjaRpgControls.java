package com.hatkid.mkxpz;

import android.app.AlertDialog;
import android.graphics.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import com.forja.rgss.sdl.SDLActivity;
import java.io.*;
import java.util.*;

/** Laboratory UI for synthetic fixtures. Uses original Forja PNGs. */
final class ForjaRpgControls {
    private final MainActivity activity;
    private final RelativeLayout overlay;
    private final LinearLayout keys, actions, drawer;
    private final HashSet<Integer> pressed=new HashSet<>();
    private int controlSize=100,controlOpacity=100;
    private boolean controlVisible=true;
    // The isolated upstream fixture has no Forja library settings. Keep its
    // defaults and avoid adding an application-class dependency to that APK.
    private void loadControlSettings(){
        try{
            java.lang.reflect.Method size=activity.getClass().getDeclaredMethod("controlSize");
            java.lang.reflect.Method opacity=activity.getClass().getDeclaredMethod("controlOpacity");
            java.lang.reflect.Method visible=activity.getClass().getDeclaredMethod("controlVisible");
            size.setAccessible(true);opacity.setAccessible(true);visible.setAccessible(true);
            int s=(Integer)size.invoke(activity),o=(Integer)opacity.invoke(activity);
            boolean v=(Boolean)visible.invoke(activity);
            if((s==80||s==100||s==120)&&(o==50||o==75||o==100)){controlSize=s;controlOpacity=o;controlVisible=v;}
        }catch(NoSuchMethodException ignored){}catch(ReflectiveOperationException e){android.util.Log.w("ForjaRGSS","Overlay defaults",e);}
    }
    private void addControl(LinearLayout l,View v,int w,int h){
        add(l,v,Math.round(w*controlSize/100f),Math.round(h*controlSize/100f));
    }
    private int dp(int n){return Math.round(n*activity.getResources().getDisplayMetrics().density);}
    private LinearLayout row(){LinearLayout r=new LinearLayout(activity);r.setGravity(Gravity.CENTER);return r;}
    private LinearLayout col(){LinearLayout l=new LinearLayout(activity);l.setOrientation(LinearLayout.VERTICAL);l.setGravity(Gravity.CENTER_HORIZONTAL);return l;}
    private RelativeLayout.LayoutParams position(int w,int h,int... rules){
        RelativeLayout.LayoutParams p=new RelativeLayout.LayoutParams(w,h);
        for(int rule:rules)p.addRule(rule);return p;
    }
    private ImageButton icon(String label,String name){
        ImageButton b=new ImageButton(activity);b.setContentDescription("Forja "+label);
        b.setBackgroundColor(Color.TRANSPARENT);b.setPadding(0,0,0,0);
        b.setScaleType(ImageView.ScaleType.FIT_CENTER);
        try(InputStream in=activity.getAssets().open("forja-rpg-buttons/"+name)){
            Bitmap bitmap=BitmapFactory.decodeStream(in);
            if(bitmap==null)throw new IOException("Invalid button "+name);
            b.setImageBitmap(bitmap);
        }catch(IOException e){throw new IllegalStateException("Missing original Forja image: "+name,e);}
        return b;
    }
    private void release(int code){if(pressed.remove(code))SDLActivity.onNativeKeyUp(code);}
    private void releaseAll(){for(Integer code:new ArrayList<>(pressed))release(code);}
    private ImageButton key(String label,String image,int code){
        ImageButton b=icon(label,image);
        b.setOnTouchListener((v,e)->{
            switch(e.getActionMasked()){
                case MotionEvent.ACTION_DOWN:
                    if(pressed.add(code))SDLActivity.onNativeKeyDown(code);return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    release(code);v.performClick();return true;
                default:return true;
            }
        });
        b.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener(){
            public void onViewAttachedToWindow(View v){}
            public void onViewDetachedFromWindow(View v){release(code);}
        });
        return b;
    }
    private void add(LinearLayout l,View v,int w,int h){l.addView(v,new LinearLayout.LayoutParams(dp(w),dp(h)));}
    private void item(String label,Runnable click){
        Button b=new Button(activity);b.setText(label);b.setAllCaps(false);b.setTextColor(0xffE9E3D8);
        b.setBackgroundColor(0xff303030);b.setOnClickListener(v->click.run());drawer.addView(b,new LinearLayout.LayoutParams(-1,-2));
    }
    private SurfaceView findSurface(View v){
        if(v instanceof SurfaceView)return (SurfaceView)v;
        if(v instanceof ViewGroup){
            ViewGroup group=(ViewGroup)v;
            for(int i=0;i<group.getChildCount();i++){
                SurfaceView found=findSurface(group.getChildAt(i));if(found!=null)return found;
            }
        }
        return null;
    }
    private void capture(){
        if(Build.VERSION.SDK_INT<24){Toast.makeText(activity,"Captura requer Android 7+",Toast.LENGTH_SHORT).show();return;}
        SurfaceView s=findSurface(activity.findViewById(android.R.id.content));
        if(s==null||s.getWidth()<1||s.getHeight()<1)return;
        Bitmap bitmap=Bitmap.createBitmap(s.getWidth(),s.getHeight(),Bitmap.Config.ARGB_8888);
        try{
            PixelCopy.request(s,bitmap,result->{
                try{
                    if(result!=PixelCopy.SUCCESS)throw new IOException("PixelCopy: "+result);
                    File dir=new File(activity.getFilesDir(),"forja-smoke-captures");
                    boolean isTest=true;
                    int generation=activity.getIntent().getIntExtra(MainActivity.EXTRA_RGSS,0);
                    try{
                        java.lang.reflect.Method folder=activity.getClass().getDeclaredMethod("captureFolder");
                        folder.setAccessible(true);dir=(File)folder.invoke(activity);
                        java.lang.reflect.Method fixture=activity.getClass().getDeclaredMethod("isFixture");fixture.setAccessible(true);isTest=(Boolean)fixture.invoke(activity);
                        java.lang.reflect.Method gen=activity.getClass().getDeclaredMethod("generation");gen.setAccessible(true);generation=(Integer)gen.invoke(activity);
                    }catch(NoSuchMethodException ignored){}catch(ReflectiveOperationException e){throw new IOException(e);}
                    if(!dir.isDirectory()&&!dir.mkdirs())throw new IOException("Capture directory");
                    File dest=new File(dir,isTest?"rgss"+generation+".png":new java.text.SimpleDateFormat("yyyyMMdd-HHmmss",Locale.ROOT).format(new Date())+"-"+UUID.randomUUID().toString().substring(0,8)+".png");
                    try(FileOutputStream out=new FileOutputStream(dest)){
                        if(!bitmap.compress(Bitmap.CompressFormat.PNG,100,out))throw new IOException("PNG encode");
                    }
                    Toast.makeText(activity,isTest?"Captura de teste salva":"Captura salva em .Forja/Capturas de Tela",Toast.LENGTH_SHORT).show();
                }catch(IOException e){android.util.Log.e("ForjaRGSS","Capture failed",e);}
                finally{bitmap.recycle();}
            },new Handler(Looper.getMainLooper()));
        }catch(Exception e){bitmap.recycle();android.util.Log.e("ForjaRGSS","PixelCopy failed",e);}
    }
    ForjaRpgControls(MainActivity a,RelativeLayout parent){
        activity=a;loadControlSettings();overlay=new RelativeLayout(a);
        parent.addView(overlay,new RelativeLayout.LayoutParams(-1,-1));
        keys=col();actions=col();drawer=col();
        RelativeLayout.LayoutParams kp=position(-2,-2,RelativeLayout.ALIGN_PARENT_BOTTOM,RelativeLayout.ALIGN_PARENT_LEFT);
        kp.setMargins(dp(4),0,0,dp(4));overlay.addView(keys,kp);
        LinearLayout top=row(),middle=row(),bottom=row();
        keys.addView(top);keys.addView(middle);keys.addView(bottom);
        addControl(top,key("Cima","up.png",KeyEvent.KEYCODE_DPAD_UP),42,42);
        addControl(middle,key("Esquerda","left.png",KeyEvent.KEYCODE_DPAD_LEFT),42,42);
        addControl(middle,new Space(a),42,42);
        addControl(middle,key("Direita","right.png",KeyEvent.KEYCODE_DPAD_RIGHT),42,42);
        addControl(bottom,key("Baixo","down.png",KeyEvent.KEYCODE_DPAD_DOWN),42,42);
        RelativeLayout.LayoutParams ap=position(-2,-2,RelativeLayout.ALIGN_PARENT_RIGHT,RelativeLayout.ALIGN_PARENT_BOTTOM);
        ap.setMargins(0,0,dp(4),dp(4));overlay.addView(actions,ap);
        addControl(actions,key("OK","ok.png",KeyEvent.KEYCODE_ENTER),50,50);
        addControl(actions,key("Voltar","back.png",KeyEvent.KEYCODE_ESCAPE),66,29);
        LinearLayout toolbar=row();
        ImageButton camera=icon("Captura","capture.png"),menu=icon("Menu","forja-oval.png");
        add(toolbar,camera,66,29);add(toolbar,menu,66,29);
        RelativeLayout.LayoutParams tp=position(-2,-2,RelativeLayout.CENTER_HORIZONTAL,RelativeLayout.ALIGN_PARENT_TOP);
        tp.topMargin=dp(4);overlay.addView(toolbar,tp);
        drawer.setBackgroundColor(0xf5222222);drawer.setPadding(dp(6),dp(6),dp(6),dp(6));
        overlay.addView(drawer,position(dp(220),-1,RelativeLayout.ALIGN_PARENT_RIGHT,RelativeLayout.ALIGN_PARENT_TOP));
        drawer.setVisibility(View.GONE);
        item("Ocultar / mostrar controles",()->{
            releaseAll();
            int visibility=keys.getVisibility()==View.VISIBLE?View.GONE:View.VISIBLE;
            keys.setVisibility(visibility);actions.setVisibility(visibility);drawer.setVisibility(View.GONE);
        });
        item("Sair do jogo",()->new AlertDialog.Builder(a).setMessage("Encerrar o jogo?")
            .setPositiveButton("Sair",(x,y)->MainActivity.nativeRequestQuit()).setNegativeButton("Cancelar",null).show());
        item("Fechar",()->drawer.setVisibility(View.GONE));
        menu.setOnClickListener(v->{releaseAll();drawer.setVisibility(drawer.getVisibility()==View.VISIBLE?View.GONE:View.VISIBLE);});
        camera.setOnClickListener(v->{drawer.setVisibility(View.GONE);capture();});
        keys.setAlpha(controlOpacity/100f);actions.setAlpha(controlOpacity/100f);
        if(!controlVisible){keys.setVisibility(View.GONE);actions.setVisibility(View.GONE);}
        // Menu/capture always remain accessible, even at zero gameplay controls.
        toolbar.bringToFront();
    }
}
