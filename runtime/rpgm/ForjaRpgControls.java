package com.hatkid.mkxpz;

import android.app.AlertDialog;
import android.graphics.Color;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.RelativeLayout;
import com.forja.rgss.sdl.SDLActivity;

/** Prototype only, attached to synthetic games in the lab. */
final class ForjaRpgControls {
    private final MainActivity activity;
    private final RelativeLayout overlay;
    private final LinearLayout keys;
    private final java.util.HashSet<Integer> pressed=new java.util.HashSet<>();
    private int dp(int n){return Math.round(n*activity.getResources().getDisplayMetrics().density);}
    private Button button(String label){
        Button b=new Button(activity);
        b.setText(label);b.setTextColor(Color.rgb(215,182,109));b.setTextSize(14);
        b.setAllCaps(false);b.setMinWidth(0);b.setMinimumWidth(0);b.setMinHeight(0);b.setMinimumHeight(0);
        b.setPadding(0,0,0,0);b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xcc252525));
        return b;
    }
    private void release(int code){if(pressed.remove(code))SDLActivity.onNativeKeyUp(code);}
    private void releaseAll(){for(Integer code:new java.util.ArrayList<>(pressed))release(code);}
    private Button key(String label,int code){
        Button b=button(label);
        b.setContentDescription("Forja "+label);
        b.setOnTouchListener((v,e)->{
            switch(e.getActionMasked()){
                case MotionEvent.ACTION_DOWN:
                    if(pressed.add(code))SDLActivity.onNativeKeyDown(code);
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    release(code);return true;
                default:return true;
            }
        });
        b.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener(){
            public void onViewAttachedToWindow(View v){}
            public void onViewDetachedFromWindow(View v){release(code);}
        });
        return b;
    }
    private LinearLayout row(){LinearLayout r=new LinearLayout(activity);r.setGravity(Gravity.CENTER);return r;}
    ForjaRpgControls(MainActivity a,RelativeLayout parent){
        activity=a;
        overlay=new RelativeLayout(a);
        parent.addView(overlay,new RelativeLayout.LayoutParams(-1,-1));
        keys=new LinearLayout(a);keys.setOrientation(LinearLayout.VERTICAL);
        RelativeLayout.LayoutParams kp=new RelativeLayout.LayoutParams(-2,-2);
        kp.addRule(RelativeLayout.ALIGN_PARENT_BOTTOM);kp.addRule(RelativeLayout.ALIGN_PARENT_LEFT);
        kp.setMargins(dp(12),0,0,dp(10));overlay.addView(keys,kp);
        LinearLayout top=row();keys.addView(top);top.addView(key("↑",KeyEvent.KEYCODE_DPAD_UP),new LinearLayout.LayoutParams(dp(48),dp(48)));
        LinearLayout middle=row();keys.addView(middle);
        middle.addView(key("←",KeyEvent.KEYCODE_DPAD_LEFT),new LinearLayout.LayoutParams(dp(48),dp(48)));
        middle.addView(key("↓",KeyEvent.KEYCODE_DPAD_DOWN),new LinearLayout.LayoutParams(dp(48),dp(48)));
        middle.addView(key("→",KeyEvent.KEYCODE_DPAD_RIGHT),new LinearLayout.LayoutParams(dp(48),dp(48)));
        LinearLayout actions=row();actions.setOrientation(LinearLayout.VERTICAL);
        RelativeLayout.LayoutParams ap=new RelativeLayout.LayoutParams(-2,-2);
        ap.addRule(RelativeLayout.ALIGN_PARENT_RIGHT);ap.addRule(RelativeLayout.ALIGN_PARENT_BOTTOM);
        ap.setMargins(0,0,dp(12),dp(10));overlay.addView(actions,ap);
        actions.addView(key("OK",KeyEvent.KEYCODE_ENTER),new LinearLayout.LayoutParams(dp(66),dp(48)));
        actions.addView(key("Voltar",KeyEvent.KEYCODE_ESCAPE),new LinearLayout.LayoutParams(dp(66),dp(48)));
        Button menu=button("FORJA");menu.setContentDescription("Forja menu");
        RelativeLayout.LayoutParams mp=new RelativeLayout.LayoutParams(dp(90),dp(42));mp.addRule(RelativeLayout.CENTER_HORIZONTAL);mp.addRule(RelativeLayout.ALIGN_PARENT_TOP);overlay.addView(menu,mp);
        menu.setOnClickListener(v->{releaseAll();new AlertDialog.Builder(a).setTitle("Forja • RGSS (teste)")
            .setItems(new String[]{keys.getVisibility()==View.VISIBLE?"Ocultar controles":"Mostrar controles","Sair do jogo"},(d,i)->{
                if(i==0){int visibility=keys.getVisibility()==View.VISIBLE?View.GONE:View.VISIBLE;keys.setVisibility(visibility);actions.setVisibility(visibility);}
                else new AlertDialog.Builder(a).setMessage("Encerrar o teste?").setPositiveButton("Sair",(x,y)->MainActivity.nativeRequestQuit()).setNegativeButton("Cancelar",null).show();
            }).setNegativeButton("Fechar",null).show();});
    }
}
