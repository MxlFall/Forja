package com.mxlfall.forja;

import android.app.Activity;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;

/** Side drawer for conventional save copies. No loading into a running RGSS VM. */
public final class RpgClassicSlotsPanel {
    private final Activity host;private final LinearLayout drawer;private final ViewGroup overlay;private final Runnable back;
    private final RpgClassicSlots model;
    private boolean closed=false,busy=false;private String mode="save";
    private RpgClassicSlots.Slot[] slots;
    private ForjaCompactKeyboard keyboard;
    private interface Work{String run()throws Exception;}
    private RpgClassicSlotsPanel(Activity h,LinearLayout d,ViewGroup o,File active,File root,int v,Runnable back)throws IOException{
        host=h;drawer=d;overlay=o;this.back=back;model=new RpgClassicSlots(active,root,v);refresh();
    }
    public static Runnable open(Activity h,LinearLayout d,ViewGroup o,File active,File root,int v,Runnable back)throws IOException{
        RpgClassicSlotsPanel p=new RpgClassicSlotsPanel(h,d,o,active,root,v,back);return p::close;
    }
    private int dp(float x){return Math.round(x*host.getResources().getDisplayMetrics().density);}
    private Button button(String text,Runnable action){
        Button b=new Button(host);b.setText(text);b.setAllCaps(false);b.setTextSize(12);b.setTextColor(0xffe8dfcd);b.setBackgroundColor(0xff303030);
        b.setMinHeight(dp(32));b.setMinimumHeight(dp(32));b.setPadding(dp(4),dp(2),dp(4),dp(2));b.setOnClickListener(v->{if(!busy&&!closed)action.run();});return b;
    }
    private void item(String text,Runnable action){drawer.addView(button(text,action),new LinearLayout.LayoutParams(-1,-2));}
    private void note(String text){TextView t=new TextView(host);t.setText(text);t.setTextColor(0xffd7b66d);t.setTextSize(12);t.setPadding(dp(4),dp(5),dp(4),dp(5));drawer.addView(t);}
    private void closeKeyboard(){if(keyboard!=null){ForjaCompactKeyboard k=keyboard;keyboard=null;k.dismiss();}}
    private void close(){closed=true;closeKeyboard();}
    private void task(Work work){
        if(busy||closed)return;
        busy=true;closeKeyboard();drawer.removeAllViews();note("Verificando saves...");
        new Thread(()->{
            String message;RpgClassicSlots.Slot[] updated=null;
            try{message=work.run();updated=model.list();}
            catch(Exception e){message=e.getMessage()==null?"Falha na operação.":e.getMessage();}
            final String result=message;final RpgClassicSlots.Slot[] list=updated;
            host.runOnUiThread(()->{
                if(closed||host.isFinishing()||host.isDestroyed())return;
                busy=false;if(list!=null)slots=list;
                if(result==null){render();return;}
                drawer.removeAllViews();note(result);item("Voltar",()->refresh());item("Fechar",back);
            });
        },"forja-rgss-slots").start();
    }
    private void refresh(){task(()->null);}
    private String label(RpgClassicSlots.Slot s){
        return (s.number==RpgClassicSlots.QUICK?"Slot rápido":String.format(Locale.ROOT,"Slot %02d",s.number))+(s.name.isEmpty()?"":" • "+s.name)+"\n"+
            (s.occupied()?new java.text.SimpleDateFormat("dd/MM/yy HH:mm",Locale.ROOT).format(new Date(s.time)):"Vazio");
    }
    private void render(){
        drawer.removeAllViews();note("Cópias de saves RGSS");
        note("Salve primeiro pelo menu do jogo. Não é um save state.");
        LinearLayout tabs=new LinearLayout(host);
        for(String m:new String[]{"save","load"}){
            Button b=button(m.equals("save")?"Salvar":"Recuperar",()->{mode=m;render();});
            if(m.equals(mode))b.setBackgroundColor(0xff55452f);tabs.addView(b,new LinearLayout.LayoutParams(0,dp(34),1));
        }
        drawer.addView(tabs);
        if(slots!=null)for(RpgClassicSlots.Slot s:slots){
            LinearLayout line=new LinearLayout(host);
            Button b=button(label(s),()->{
                if(mode.equals("save")&&s.number==RpgClassicSlots.QUICK)task(()->{model.saveQuick();return "Cópia rápida verificada.";});
                else if(mode.equals("save")&&!s.occupied())task(()->{model.save(s.number,s.revision);return "Cópia verificada criada.";});
                else if(s.occupied())confirm(mode,s);
            });
            b.setContentDescription(s.number==RpgClassicSlots.QUICK?"Slot rápido":"Slot "+String.format(Locale.ROOT,"%02d",s.number));
            b.setEnabled(mode.equals("save")||s.occupied());line.addView(b,new LinearLayout.LayoutParams(0,-2,1));
            if(s.occupied()){Button more=button("⋮",()->extras(s));more.setContentDescription("Opções do slot "+s.number);line.addView(more,new LinearLayout.LayoutParams(dp(32),-2));b.setOnLongClickListener(v->{extras(s);return true;});}
            drawer.addView(line);
        }
        item("Voltar ao Forja",back);
    }
    private void confirm(String action,RpgClassicSlots.Slot s){
        drawer.removeAllViews();note(label(s));note(action.equals("load")?"Criar uma recuperação separada? Seus saves principais serão preservados.":action.equals("delete")?"Excluir esta cópia do slot? Saves ativos serão preservados.":"Substituir esta cópia pelos saves já gravados no jogo?");
        item("Confirmar",()->task(()->{
            if(action.equals("save")){model.save(s.number,s.revision);return "Cópia verificada atualizada.";}
            if(action.equals("delete")){model.delete(s.number,s.revision);return "Slot removido. Saves ativos preservados.";}
            model.recover(s.number,s.revision);
            return "Recuperação pronta. Saia do jogo e escolha Abrir recuperação RGSS nas opções da biblioteca. Carregue o save pelo menu original do jogo.";
        }));
        item("Cancelar",()->render());
    }
    private void extras(RpgClassicSlots.Slot s){
        drawer.removeAllViews();note(label(s));if(s.number!=RpgClassicSlots.QUICK)item("Renomear",()->rename(s));item("Excluir",()->confirm("delete",s));item("Voltar",()->render());
    }
    private void rename(RpgClassicSlots.Slot s){
        drawer.removeAllViews();StringBuilder name=new StringBuilder(s.name);
        TextView preview=new TextView(host);preview.setTextColor(0xffd7b66d);preview.setText(name.toString());drawer.addView(preview);
        Runnable save=()->task(()->{model.rename(s.number,s.revision,name.toString());return null;});
        item("Salvar nome",save);item("Cancelar",()->{closeKeyboard();render();});
        closeKeyboard();keyboard=new ForjaCompactKeyboard(host,overlay,k->{
            if(k.equals("\n")){save.run();return;}
            if(k.equals("\b")){if(name.length()>0)name.deleteCharAt(name.length()-1);}
            else if(name.length()<48)name.append(k);preview.setText(name.toString());
        },()->keyboard=null);
    }
}
