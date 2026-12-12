package com.mxlfall.forja;

import android.app.Activity;
import android.app.AlertDialog;
import android.view.KeyEvent;
import android.widget.*;
import java.util.*;

/** Offline physical-button mapping. The captured descriptor and semantic value
 * are exactly those consumed by ForjaGamepad.useProfile; no game prefs are written. */
final class ForjaProfilePadDraft {
    private static final String PREFIX="pad.v1.";
    private final Activity host;
    private final String scope;
    private final ForjaProfileRules.CommandEngine engine;
    private final Map<String,String> draft;
    private final ForjaProfileDraft.Save save;
    private final ForjaButtonArt art;
    private final boolean gold;
    static void open(Activity host,String scope,Map<String,String> values,ForjaProfileDraft.Save save){
        if(scope==null){
            String[] names={"Visual Novel","RPG Maker XP / VX / VX Ace","RPG Maker MV / MZ"},scopes={"Visual Novel","RPG Maker XP","RPG Maker MV"};
            new AlertDialog.Builder(host).setTitle("Motor de referência").setItems(names,(d,w)->new ForjaProfilePadDraft(host,scopes[w],values,save).show()).setNegativeButton("Cancelar",null).show();
        }else new ForjaProfilePadDraft(host,scope,values,save).show();
    }
    private ForjaProfilePadDraft(Activity host,String scope,Map<String,String> values,ForjaProfileDraft.Save save){
        this.host=host;this.scope=scope;this.draft=new LinkedHashMap<>(values);this.save=save;
        engine="Visual Novel".equals(scope)?ForjaProfileRules.CommandEngine.RENPY:("RPG Maker MV".equals(scope)||"RPG Maker MZ".equals(scope))?ForjaProfileRules.CommandEngine.RPG_MODERN:ForjaProfileRules.CommandEngine.RGSS;
        art=new ForjaButtonArt(host);gold=ForjaControlPreviews.gold(values.get(ForjaControlPreviews.COLOR_KEY));
    }
    private String label(String id){
        String name=ForjaProfileRules.controlName(draft.get(ForjaProfileRules.PAD_NAME_PREFIX+id));
        return ForjaGamepad.physicalLabel(id)+(name.isEmpty()?"":" • "+name);
    }
    private void show(){
        ArrayList<String> ids=new ArrayList<>();
        for(String key:new TreeSet<>(draft.keySet()))if(key.startsWith(PREFIX))ids.add(key.substring(PREFIX.length()));
        String[] labels=new String[ids.size()+1];labels[0]="+ Capturar botão Bluetooth / USB";
        for(int i=0;i<ids.size();i++)labels[i+1]=label(ids.get(i));
        new AlertDialog.Builder(host).setTitle("Controles físicos • "+scope)
            .setAdapter(ForjaControlPreviews.mappingRows(host,labels,i->null,i->i==0?null:ForjaControlPreviews.comboLine(host,art,engine,draft.get(PREFIX+ids.get(i-1)),null,label(ids.get(i-1)),gold)),(d,w)->{if(w==0)capture();else options(ids.get(w-1));})
            .setPositiveButton("Aplicar ao rascunho",(d,w)->save.save(new LinkedHashMap<>(draft))).setNegativeButton("Cancelar",null).show();
    }
    private void capture(){
        TextView message=new TextView(host);message.setPadding(24,16,24,16);
        message.setText("Conecte um controle e pressione um botão ou direcional. Solte-o para confirmar a captura.");
        AlertDialog dialog=new AlertDialog.Builder(host).setTitle("Capturar botão físico").setView(message).setNegativeButton("Voltar",(d,w)->show()).create();
        dialog.setOnCancelListener(d->show());
        final String[] captured={null};final int[] device={-1},code={-1};
        dialog.setOnKeyListener((d,key,event)->{
            if(!ForjaGamepad.controller(event.getDevice(),event.getSource()))return false;
            if(!KeyEvent.isGamepadButton(key)&&key!=KeyEvent.KEYCODE_DPAD_LEFT&&key!=KeyEvent.KEYCODE_DPAD_RIGHT&&key!=KeyEvent.KEYCODE_DPAD_UP&&key!=KeyEvent.KEYCODE_DPAD_DOWN)return false;
            if(event.getAction()==KeyEvent.ACTION_DOWN&&event.getRepeatCount()==0&&captured[0]==null){
                String id=ForjaGamepad.setting(event.getDevice(),key);
                if((PREFIX+id).length()>256||(ForjaProfileRules.PAD_NAME_PREFIX+id).length()>256){message.setText("Identificação do controle longa demais. Tente outro dispositivo.");return true;}
                captured[0]=id;device[0]=event.getDeviceId();code[0]=key;
                message.setText(event.getDevice().getName()+" • "+ForjaGamepad.physicalLabel(id)+"\nSolte para confirmar.");
            }else if(event.getAction()==KeyEvent.ACTION_UP&&captured[0]!=null&&device[0]==event.getDeviceId()&&code[0]==key){
                if(event.isCanceled()){captured[0]=null;message.setText("Captura cancelada. Pressione novamente.");return true;}
                String id=captured[0];dialog.dismiss();options(id);
            }
            return true;
        });dialog.show();
    }
    private void options(String id){
        ArrayList<String> labels=new ArrayList<>();ArrayList<Runnable> actions=new ArrayList<>();
        labels.add(engine==ForjaProfileRules.CommandEngine.RENPY?"Comando individual":"Comandos simultâneos");actions.add(()->held(id));
        if(engine!=ForjaProfileRules.CommandEngine.RENPY){labels.add("Sequencial / misto");actions.add(()->ForjaControlPreviews.editTimedCombo(host,art,engine,draft.get(PREFIX+id),null,label(id),gold,value->store(id,value),this::show));}
        labels.add("Função do Forja");actions.add(()->tools(id));
        labels.add("Renomear");actions.add(()->rename(id));
        labels.add("Desativar botão");actions.add(()->{draft.put(PREFIX+id,"");show();});
        labels.add("Herdar / restaurar padrão");actions.add(()->{draft.remove(PREFIX+id);draft.remove(ForjaProfileRules.PAD_NAME_PREFIX+id);show();});
        new AlertDialog.Builder(host).setTitle(label(id)).setItems(labels.toArray(new String[0]),(d,w)->actions.get(w).run()).setCancelable(false).setNegativeButton("Voltar",(d,w)->show()).show();
    }
    private void rename(String id){
        EditText input=new EditText(host);input.setSingleLine(true);input.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(64)});input.setText(ForjaProfileRules.controlName(draft.get(ForjaProfileRules.PAD_NAME_PREFIX+id)));
        new AlertDialog.Builder(host).setTitle("Nome do botão").setView(input).setPositiveButton("Aplicar",(d,w)->{draft.put(ForjaProfileRules.PAD_NAME_PREFIX+id,ForjaProfileRules.controlName(input.getText().toString()));show();}).setCancelable(false).setNegativeButton("Voltar",(d,w)->show()).show();
    }
    private void tools(String id){
        ArrayList<String> labels=new ArrayList<>(Arrays.asList("Abrir menu Forja","Captura de tela","Salvar rápido","Carregar rápido"));
        ArrayList<String> values=new ArrayList<>(Arrays.asList("forja.menu","forja.capture","forja.quick_save","forja.quick_load"));
        ArrayList<String> paths=new ArrayList<>(Arrays.asList("11_forja/forja.png","02_funcoes/captura_de_tela.png","03_comandos/salvamento_rapido.png","03_comandos/carregamento_rapido.png"));
        for(int i=0;i<ForjaProfileRules.OPTIONAL_TOOLS.length;i++){labels.add(ForjaProfileRules.OPTIONAL_TOOL_LABELS[i]);values.add("forja."+ForjaProfileRules.OPTIONAL_TOOLS[i]);paths.add(ForjaProfileRules.OPTIONAL_TOOL_ART[i]);}
        new AlertDialog.Builder(host).setTitle("Função do Forja").setAdapter(ForjaControlPreviews.rows(host,labels.toArray(new String[0]),i->ForjaControlPreviews.tinted(art.load(paths.get(i)),gold)),(d,w)->{draft.put(PREFIX+id,values.get(w));show();}).setCancelable(false).setNegativeButton("Voltar",(d,w)->show()).show();
    }
    private void held(String id){
        String[] commands=ForjaProfileRules.commandIds(engine),labels=ForjaProfileRules.commandLabels(engine);
        if(engine==ForjaProfileRules.CommandEngine.RENPY){
            new AlertDialog.Builder(host).setTitle("Comando individual").setAdapter(ForjaControlPreviews.rows(host,labels,i->ForjaControlPreviews.tinted(ForjaControlPreviews.command(host,art,i,engine),gold)),(d,w)->store(id,commands[w])).setCancelable(false).setNegativeButton("Voltar",(d,w)->show()).show();return;
        }
        String current=draft.getOrDefault(PREFIX+id,"");List<String> existing=Arrays.asList(current.split(","));boolean[] checked=new boolean[commands.length];for(int i=0;i<commands.length;i++)checked[i]=existing.contains(commands[i]);
        AlertDialog dialog=new AlertDialog.Builder(host).setTitle("Pressionar juntos")
            .setView(ForjaControlPreviews.comboChoices(host,labels,checked,i->ForjaControlPreviews.tinted(ForjaControlPreviews.command(host,art,i,engine),gold),art,engine,null,label(id),gold))
            .setPositiveButton("Aplicar",null).setCancelable(false).setNegativeButton("Voltar",(d,w)->show()).create();
        dialog.setOnShowListener(d->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            List<String> chosen=new ArrayList<>();for(int i=0;i<commands.length;i++)if(checked[i])chosen.add(commands[i]);
            if(chosen.isEmpty()){Toast.makeText(host,"Selecione pelo menos um comando.",Toast.LENGTH_SHORT).show();return;}
            dialog.dismiss();store(id,String.join(",",chosen));
        }));dialog.show();
    }
    private void store(String id,String value){
        String normalized=ForjaProfileRules.normalizeTouchBinding(engine,value);
        if(normalized==null||normalized.isEmpty()){Toast.makeText(host,"Comando incompatível.",Toast.LENGTH_SHORT).show();show();return;}
        draft.put(PREFIX+id,normalized);show();
    }
}
