package com.hatkid.mkxpz;

import android.app.AlertDialog;
import android.graphics.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import com.forja.rgss.sdl.SDLActivity;
import com.mxlfall.forja.ForjaEngineOverlay;
import com.mxlfall.forja.ForjaInputState;
import java.io.*;
import java.util.*;

/** Private RGSS overlay using the shared Forja editor and original SDL commands. */
final class ForjaRpgSharedControls {
    private final MainActivity activity;
    private final RelativeLayout overlay;
    private final LinearLayout toolbar,drawer;
    private final ForjaEngineOverlay editor;
    private final ScrollView drawerScroll;
    private Runnable panelClose;
    private final ForjaInputState input=new ForjaInputState((code,down)->{if(down)SDLActivity.onNativeKeyDown(code);else SDLActivity.onNativeKeyUp(code);});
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
    private ImageButton addControl(String id,String label,ImageButton view,int w,int h,boolean right,int edge,int bottom){
        editor.addControl(id,label,view,w,h,right,Math.round(edge*controlSize/100f),Math.round(bottom*controlSize/100f),controlSize,controlOpacity);
        registerSkin(id,label,view);return view;
    }
    private void registerSkin(String id,String label,ImageButton view){
        final android.graphics.drawable.Drawable original=view.getDrawable();
        editor.registerSkin(id,label,view,(bitmap,gold)->{if(bitmap==null)view.setImageDrawable(original);else view.setImageBitmap(bitmap);view.setColorFilter(gold?new LightingColorFilter(0xffd7b66d,0):null);});
    }
    private void refreshVisibility(){
        editor.setControlsVisible(controlVisible&&drawerScroll.getVisibility()!=View.VISIBLE);
        toolbar.setVisibility(editor.editing()?View.GONE:View.VISIBLE);
    }
    void suspend(){releaseAll();editor.finish(false);closeDrawer();}
    void releaseInput(){releaseAll();}
    void dispose(){releaseAll();editor.stopGamepad();}
    boolean gamepadKey(KeyEvent event){return drawerScroll.getVisibility()!=View.VISIBLE&&editor.gamepadKey(event);}
    boolean gamepadMotion(MotionEvent event){return drawerScroll.getVisibility()!=View.VISIBLE&&editor.gamepadMotion(event);}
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
    private void releaseAll(){editor.resetJoystick();editor.clearGamepad();input.releaseAll();}
    private ImageButton key(String label,String image,int code){
        ImageButton b=icon(label,image);
        final String source="rgss-touch:"+image;
        final int[] pointer={-1};
        b.setOnTouchListener((v,e)->{
            int action=e.getActionMasked(),index=e.getActionIndex();
            if(action==MotionEvent.ACTION_DOWN){
                pointer[0]=e.getPointerId(index);input.replace(source,code);
            }else if(action==MotionEvent.ACTION_CANCEL||
                ((action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_POINTER_UP)&&e.getPointerId(index)==pointer[0])){
                input.release(source);pointer[0]=-1;
                if(action!=MotionEvent.ACTION_CANCEL)v.performClick();
            }
            return true;
        });
        b.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener(){
            public void onViewAttachedToWindow(View v){}
            public void onViewDetachedFromWindow(View v){input.release(source);pointer[0]=-1;}
        });
        return b;
    }
    private void add(LinearLayout l,View v,int w,int h){l.addView(v,new LinearLayout.LayoutParams(dp(w),dp(h)));}
    private void item(String label,Runnable click){item(label,0,click);}
    private void item(String label,int icon,Runnable click){
        Button b=new Button(activity);b.setText(label);b.setAllCaps(false);b.setTextSize(12);b.setTextColor(0xffEEEAE1);
        b.setGravity(Gravity.CENTER_VERTICAL|Gravity.LEFT);b.setBackgroundColor(0x332f2f2f);
        b.setPadding(dp(6),dp(2),dp(6),dp(2));b.setMinHeight(dp(36));b.setMinimumHeight(dp(36));
        if(icon!=0){android.graphics.drawable.Drawable d=activity.getDrawable(icon);if(d!=null){d=d.mutate();d.setTint(0xffD7B66D);d.setBounds(0,0,dp(17),dp(17));b.setCompoundDrawables(d,null,null,null);b.setCompoundDrawablePadding(dp(7));}}
        b.setOnClickListener(v->click.run());drawer.addView(b,new LinearLayout.LayoutParams(-1,-2));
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
    ForjaRpgSharedControls(MainActivity a,RelativeLayout parent){
        activity=a;loadControlSettings();overlay=new RelativeLayout(a);
        overlay.setMotionEventSplittingEnabled(true);
        parent.addView(overlay,new RelativeLayout.LayoutParams(-1,-1));
        String system=a.generation()==1?"RPG Maker XP":a.generation()==2?"RPG Maker VX":"RPG Maker VX Ace";
        String identity=a.getIntent().getStringExtra("forja_rgss_uri");
        editor=new ForjaEngineOverlay(a,system,identity==null?"rgss":identity,this::refreshVisibility);
        overlay.addView(editor,new RelativeLayout.LayoutParams(-1,-1));
        View[] arrows={
            addControl("up","Cima",key("Cima","up.png",KeyEvent.KEYCODE_DPAD_UP),29,29,false,38,67),
            addControl("left","Esquerda",key("Esquerda","left.png",KeyEvent.KEYCODE_DPAD_LEFT),29,29,false,9,38),
            addControl("right","Direita",key("Direita","right.png",KeyEvent.KEYCODE_DPAD_RIGHT),29,29,false,67,38),
            addControl("down","Baixo",key("Baixo","down.png",KeyEvent.KEYCODE_DPAD_DOWN),29,29,false,38,9)
        };
        editor.addJoystick(input,KeyEvent.KEYCODE_DPAD_LEFT,KeyEvent.KEYCODE_DPAD_UP,KeyEvent.KEYCODE_DPAD_RIGHT,KeyEvent.KEYCODE_DPAD_DOWN,arrows,controlSize,controlOpacity);
        editor.addGamepad(input,new int[]{KeyEvent.KEYCODE_ENTER,KeyEvent.KEYCODE_ESCAPE,KeyEvent.KEYCODE_Z,KeyEvent.KEYCODE_X,KeyEvent.KEYCODE_DPAD_LEFT,KeyEvent.KEYCODE_DPAD_UP,KeyEvent.KEYCODE_DPAD_RIGHT,KeyEvent.KEYCODE_DPAD_DOWN});
        addControl("ok","OK",key("OK","ok.png",KeyEvent.KEYCODE_ENTER),29,29,false,101,38);
        addControl("advance","Avançar",key("Avançar","advance.png",KeyEvent.KEYCODE_Z),54,24,true,9,81);
        addControl("back","Voltar",key("Voltar","back.png",KeyEvent.KEYCODE_ESCAPE),54,24,true,9,57);
        addControl("menu","Menu",key("Menu","menu.png",KeyEvent.KEYCODE_X),54,24,true,9,33);
        ImageButton hide=icon("Ocultar","hide.png");
        addControl("hide","Ocultar",hide,54,24,true,9,9);
        hide.setOnClickListener(v->{releaseAll();controlVisible=false;refreshVisibility();});
        toolbar=row();
        ImageButton camera=icon("Captura","capture.png"),menu=icon("Abrir painel","forja-oval.png");
        registerSkin("capture","Captura",camera);registerSkin("forja","Forja",menu);
        add(toolbar,camera,66,29);add(toolbar,menu,66,29);
        RelativeLayout.LayoutParams tp=position(-2,-2,RelativeLayout.CENTER_HORIZONTAL,RelativeLayout.ALIGN_PARENT_TOP);
        tp.topMargin=dp(4);overlay.addView(toolbar,tp);
        drawer=col();drawer.setPadding(dp(6),dp(6),dp(6),dp(6));
        drawerScroll=new ScrollView(a);drawerScroll.setBackgroundColor(0xf5222222);drawerScroll.setFillViewport(true);drawerScroll.addView(drawer,new ScrollView.LayoutParams(-1,-2));
        overlay.addView(drawerScroll,position(dp(220),-1,RelativeLayout.ALIGN_PARENT_RIGHT,RelativeLayout.ALIGN_PARENT_TOP));
        drawerScroll.setVisibility(View.GONE);
        renderHome();
        menu.setOnClickListener(v->{releaseAll();if(drawerScroll.getVisibility()==View.VISIBLE)closeDrawer();else{renderHome();drawerScroll.setVisibility(View.VISIBLE);refreshVisibility();}});
        camera.setOnClickListener(v->{closeDrawer();capture();});
        toolbar.bringToFront();
        overlay.setOnApplyWindowInsetsListener((v,insets)->{
            editor.insets(insets.getSystemWindowInsetLeft(),insets.getSystemWindowInsetTop(),insets.getSystemWindowInsetRight(),insets.getSystemWindowInsetBottom());
            tp.topMargin=dp(4)+insets.getSystemWindowInsetTop();toolbar.setLayoutParams(tp);
            return insets;
        });
        refreshVisibility();editor.refreshProfiles();
    }
    private void closePanel(){if(panelClose!=null){panelClose.run();panelClose=null;}}
    private void closeDrawer(){closePanel();drawerScroll.setVisibility(View.GONE);refreshVisibility();}
    private void renderSettings(){
        closePanel();drawer.removeAllViews();
        item("Controles  ›",android.R.drawable.ic_menu_manage,()->renderControls());
        item("Voltar",android.R.drawable.ic_media_previous,()->renderHome());
        drawerScroll.scrollTo(0,0);
    }
    private void renderControls(){
        closePanel();drawer.removeAllViews();
        item("Ocultar / mostrar controles",android.R.drawable.ic_menu_view,()->{
            releaseAll();controlVisible=!controlVisible;closeDrawer();
        });
        item("Editar layout dos controles",android.R.drawable.ic_menu_crop,()->{releaseAll();closeDrawer();editor.edit();});
        item("Mostrar / remover botões",android.R.drawable.ic_menu_view,()->{releaseAll();closeDrawer();editor.showButtonVisibility();});
        item("Direcionais / joystick",android.R.drawable.ic_menu_directions,()->{releaseAll();closeDrawer();editor.showJoystickOptions();});
        item("Aparência dos botões",android.R.drawable.ic_menu_gallery,()->{releaseAll();closeDrawer();editor.showSkins();});
        item("Mapear controle físico",android.R.drawable.ic_menu_manage,()->{releaseAll();closeDrawer();editor.showGamepadMapping();});
        item("Perfis de controle",android.R.drawable.ic_menu_agenda,()->{releaseAll();closeDrawer();editor.showProfiles();});
        item("Voltar",android.R.drawable.ic_media_previous,()->renderSettings());
        drawerScroll.scrollTo(0,0);
    }
    private void renderHome(){
        closePanel();drawer.removeAllViews();
        item("Configurações  ›",android.R.drawable.ic_menu_preferences,()->renderSettings());
        item("Salvar / recuperar slots",android.R.drawable.ic_menu_save,()->{
            try{
                java.lang.reflect.Method method=activity.getClass().getDeclaredMethod("showForjaSlots",LinearLayout.class,ViewGroup.class,Runnable.class);
                method.setAccessible(true);panelClose=(Runnable)method.invoke(activity,drawer,overlay,(Runnable)this::renderHome);
            }catch(Exception e){Toast.makeText(activity,"Slots indisponíveis nesta sessão.",Toast.LENGTH_SHORT).show();}
        });
        item("Sair do jogo",android.R.drawable.ic_menu_close_clear_cancel,()->{
            closePanel();drawer.removeAllViews();item("Encerrar o jogo? Salve primeiro.",()->{});
            item("Confirmar",()->MainActivity.nativeRequestQuit());item("Cancelar",()->renderHome());
        });
        item("Fechar",android.R.drawable.ic_menu_close_clear_cancel,()->closeDrawer());
        drawerScroll.scrollTo(0,0);
    }
}
