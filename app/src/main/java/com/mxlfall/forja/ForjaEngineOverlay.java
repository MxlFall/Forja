package com.mxlfall.forja;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;

/** Shared layout adapter for engines that already own their game input bridge.
 * The adapter does not send input, change saves, or alter engine configuration.
 */
public final class ForjaEngineOverlay extends FrameLayout {
    private final Activity activity;
    private final ForjaControlLayout layout;
    private final ForjaProfileMenu profiles;
    private final Runnable changed;
    private LinearLayout toolbar;
    private boolean visible,universal;

    public ForjaEngineOverlay(Activity activity,String system,String identity,Runnable changed){
        super(activity);this.activity=activity;this.changed=changed;
        String id=UUID.nameUUIDFromBytes((system+"\n"+identity).getBytes(StandardCharsets.UTF_8)).toString();
        SharedPreferences prefs=activity.getSharedPreferences("forja-touch-v1-"+id,Context.MODE_PRIVATE);
        setClickable(false);setClipChildren(false);setMotionEventSplittingEnabled(true);
        layout=new ForjaControlLayout(activity,prefs);
        addView(layout,new FrameLayout.LayoutParams(-1,-1));
        layout.setVisibility(GONE);
        profiles=new ForjaProfileMenu(activity,system,id,new ForjaProfileMenu.Host(){
            @Override public Map<String,String> capture(){return layout.snapshot();}
            @Override public void apply(ForjaProfileStore.Snapshot state){
                finish(false);universal=state.universalActive;
                layout.useProfile(state.inherited(system,id),universal);
            }
        });
    }
    public void addControl(String id,String label,View view,int w,int h,boolean right,int edge,int bottom){
        layout.add(id,label,view,w,h,right,edge,bottom);
    }
    public void refreshProfiles(){profiles.refresh();}
    public void showProfiles(){if(!editing())profiles.show();}
    public boolean editing(){return layout.isEditing();}
    public void insets(int l,int t,int r,int b){layout.insets(l,t,r,b);}
    public void setControlsVisible(boolean show){
        visible=show;
        layout.setVisibility(editing()||show?VISIBLE:GONE);
    }
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private void notifyChanged(){if(changed!=null)changed.run();}
    public void edit(){
        if(editing()||activity.isFinishing())return;
        if(universal||profiles.busy()){
            Toast.makeText(activity,universal?"Desative o perfil universal para editar.":"Carregando perfis.",Toast.LENGTH_SHORT).show();return;
        }
        toolbar=new LinearLayout(activity);toolbar.setOrientation(LinearLayout.VERTICAL);
        toolbar.setPadding(dp(6),dp(4),dp(6),dp(4));toolbar.setBackgroundColor(0xee242424);toolbar.setClickable(true);
        TextView title=new TextView(activity);title.setTextColor(Color.WHITE);title.setTextSize(12);toolbar.addView(title);
        LinearLayout sliders=new LinearLayout(activity);sliders.setGravity(Gravity.CENTER_VERTICAL);toolbar.addView(sliders);
        TextView sizeLabel=new TextView(activity),alphaLabel=new TextView(activity);
        sizeLabel.setTextColor(Color.WHITE);alphaLabel.setTextColor(Color.WHITE);sizeLabel.setTextSize(11);alphaLabel.setTextSize(11);
        SeekBar size=new SeekBar(activity),alpha=new SeekBar(activity);size.setMax(120);alpha.setMax(80);
        sliders.addView(sizeLabel);sliders.addView(size,new LinearLayout.LayoutParams(0,dp(32),1));
        sliders.addView(alphaLabel);sliders.addView(alpha,new LinearLayout.LayoutParams(0,dp(32),1));
        size.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onStartTrackingTouch(SeekBar s){}
            public void onStopTrackingTouch(SeekBar s){}
            public void onProgressChanged(SeekBar s,int value,boolean user){sizeLabel.setText("Tam. "+(60+value)+"%");if(user)layout.size(60+value);}
        });
        alpha.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onStartTrackingTouch(SeekBar s){}
            public void onStopTrackingTouch(SeekBar s){}
            public void onProgressChanged(SeekBar s,int value,boolean user){alphaLabel.setText("Opac. "+(20+value)+"%");if(user)layout.opacity(20+value);}
        });
        LinearLayout actions=new LinearLayout(activity);actions.setGravity(Gravity.CENTER);toolbar.addView(actions);
        for(String label:new String[]{"Padrão","Cancelar","Salvar"}){
            Button button=new Button(activity);button.setText(label);button.setAllCaps(false);button.setTextSize(12);
            actions.addView(button,new LinearLayout.LayoutParams(0,dp(40),1));
            button.setOnClickListener(v->{if("Padrão".equals(label))layout.defaults();else finish("Salvar".equals(label));});
        }
        FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(Math.min(dp(390),getResources().getDisplayMetrics().widthPixels),-2,Gravity.TOP|Gravity.CENTER_HORIZONTAL);
        addView(toolbar,lp);layout.setVisibility(VISIBLE);
        layout.begin((label,scale,opacity)->{title.setText(label+" • arraste para posicionar");size.setProgress(scale-60);alpha.setProgress(opacity-20);sizeLabel.setText("Tam. "+scale+"%");alphaLabel.setText("Opac. "+opacity+"%");});
        notifyChanged();
    }
    public void finish(boolean save){
        if(!editing())return;
        layout.finish(save);
        if(toolbar!=null){removeView(toolbar);toolbar=null;}
        layout.setVisibility(visible?VISIBLE:GONE);
        notifyChanged();
    }
    @Override protected void onDetachedFromWindow(){finish(false);super.onDetachedFromWindow();}
}
