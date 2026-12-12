package com.mxlfall.forja;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Bitmap;
import android.widget.*;
import java.util.*;

/** Virtual bindings edit the same semantic profile keys as the live adapters.
 * No local game state or input bridge is touched. */
final class ForjaProfileMappingDraft {
    private final Activity host;
    private final String scope;
    private final ForjaProfileRules.CommandEngine engine;
    private final Map<String,String> draft;
    private final ForjaProfileDraft.Save onSave;
    private final ForjaButtonArt art;
    private final boolean gold;
    private static final String PREFIX="button.v1.";
    private static final String[] BASE={"up","left","right","down","ok","advance","back","menu"};
    private static final String[] BASE_LABEL={"Cima","Esquerda","Direita","Baixo","OK","Avançar","Voltar","Menu"};
    private static final String[] BASE_ART={"cursores_1/cima.png","cursores_1/esquerda.png","cursores_1/direita.png","cursores_1/baixo.png","03_acao/ok.png","02_funcoes/avancar.png","02_funcoes/voltar.png","02_funcoes/menu.png"};
    static void open(Activity host,String scope,Map<String,String> values,ForjaProfileDraft.Save save){
        if(scope==null){
            String[] labels={"Visual Novel • comandos individuais","RPG Maker XP / VX / VX Ace","RPG Maker MV / MZ"};
            String[] scopes={"Visual Novel","RPG Maker XP","RPG Maker MV"};
            new AlertDialog.Builder(host).setTitle("Motor de referência").setItems(labels,(d,w)->new ForjaProfileMappingDraft(host,scopes[w],values,save).show()).setNegativeButton("Cancelar",null).show();
        }else new ForjaProfileMappingDraft(host,scope,values,save).show();
    }
    private ForjaProfileMappingDraft(Activity host,String scope,Map<String,String> values,ForjaProfileDraft.Save save){
        this.host=host;this.scope=scope;this.draft=new LinkedHashMap<>(values);onSave=save;
        engine="Visual Novel".equals(scope)?ForjaProfileRules.CommandEngine.RENPY:("RPG Maker MV".equals(scope)||"RPG Maker MZ".equals(scope))?ForjaProfileRules.CommandEngine.RPG_MODERN:ForjaProfileRules.CommandEngine.RGSS;
        art=new ForjaButtonArt(host);gold=ForjaControlPreviews.gold(values.get(ForjaControlPreviews.COLOR_KEY));
    }
    private void toast(String s){Toast.makeText(host,s,Toast.LENGTH_SHORT).show();}
    private List<String> ids(){
        List<String> result=new ArrayList<>(Arrays.asList(BASE));
        if(engine==ForjaProfileRules.CommandEngine.RGSS)Collections.addAll(result,"dash","pageup","pagedown");
        // Show incompatible or disabled stored extras too, so the user can
        // repair or remove them rather than silently dropping them.
        for(String key:new TreeSet<>(draft.keySet()))if(key.startsWith(PREFIX)&&ForjaProfileRules.extraTouchId(key.substring(PREFIX.length())))result.add(key.substring(PREFIX.length()));
        return result;
    }
    private String label(String id){
        if(id==null)return "Novo botão";
        String name=ForjaProfileRules.controlName(draft.get(ForjaProfileRules.TOUCH_NAME_PREFIX+id));
        if(!name.isEmpty())return name;
        int n=Arrays.asList(BASE).indexOf(id);
        if(n>=0)return BASE_LABEL[n];
        if("dash".equals(id))return "Shift";
        if("pageup".equals(id))return "Anterior";
        if("pagedown".equals(id))return "Próximo";
        return "Extra "+id.substring(Math.max(0,id.length()-6));
    }
    private String definition(String id){
        if(id==null)return "confirm";
        String stored=draft.get(PREFIX+id);
        if(stored!=null&&!"default".equals(stored))return stored;
        if(stored==null&&(ForjaProfileRules.extraTouchId(id)||ForjaProfileRules.optionalGameCommand(id)))return "off";
        String base=ForjaProfileRules.defaultTouchAction(id);
        return base==null?"off":base;
    }
    private Bitmap icon(String id){
        if(id==null)return null;
        String skin=draft.get("skin.v1."+id);Bitmap b=skin==null?null:art.load(skin);
        if(b==null){int n=Arrays.asList(BASE).indexOf(id);if(n>=0)b=art.load(BASE_ART[n]);}
        if(b==null){String command=ForjaProfileRules.firstBindingCommand(engine,definition(id));
            if(command==null)command=ForjaProfileRules.defaultTouchAction(id);
            int n=Arrays.asList(ForjaProfileRules.commandIds(engine)).indexOf(command);
            b=ForjaControlPreviews.command(host,art,n,engine);}
        return ForjaControlPreviews.tinted(b,gold);
    }
    private void show(){
        List<String> ids=ids();String[] labels=new String[ids.size()+1];labels[0]="+ Adicionar botão personalizado";
        for(int i=0;i<ids.size();i++){
            String id=ids.get(i),value=definition(id);
            String state=!draft.containsKey(PREFIX+id)?" • herdado / padrão":"off".equals(value)?" • desativado":ForjaProfileRules.normalizeTouchBinding(engine,value)==null?" • incompatível":"";
            labels[i+1]=label(id)+state;
        }
        new AlertDialog.Builder(host).setTitle("Mapeamentos virtuais • "+scope)
            .setAdapter(ForjaControlPreviews.mappingRows(host,labels,i->i==0?null:icon(ids.get(i-1)),i->i==0?null:ForjaControlPreviews.comboLine(host,art,engine,definition(ids.get(i-1)),icon(ids.get(i-1)),label(ids.get(i-1)),gold)),(d,w)->{
                if(w==0){
                    int count=0;for(String key:draft.keySet())if(key.startsWith(PREFIX)&&ForjaProfileRules.extraTouchId(key.substring(PREFIX.length()))&&!"off".equals(draft.get(key)))count++;
                    if(count>=ForjaProfileRules.MAX_EXTRA_BUTTONS){toast("Limite de 12 botões extras ativos.");show();return;}
                    choose(null);
                }else options(ids.get(w-1));
            }).setPositiveButton("Aplicar ao rascunho",(d,w)->onSave.save(new LinkedHashMap<>(draft))).setNegativeButton("Cancelar",null).show();
    }
    private void options(String id){
        ArrayList<String> labels=new ArrayList<>();ArrayList<Runnable> actions=new ArrayList<>();
        labels.add("Configurar comandos");actions.add(()->choose(id));
        labels.add("Renomear");actions.add(()->rename(id));
        labels.add("Desativar botão");actions.add(()->{draft.put(PREFIX+id,"off");show();});
        labels.add("Herdar / restaurar padrão");actions.add(()->{draft.remove(PREFIX+id);draft.remove(ForjaProfileRules.TOUCH_NAME_PREFIX+id);show();});
        if(ForjaProfileRules.extraTouchId(id)){
            labels.add("Remover definição personalizada");actions.add(()->new AlertDialog.Builder(host).setTitle("Remover botão?")
                .setMessage("Remove a definição deste rascunho; não altera o jogo. Se existir um botão herdado com o mesmo ID, ele poderá reaparecer.")
                .setPositiveButton("Remover",(d,w)->{draft.remove(PREFIX+id);draft.remove(ForjaProfileRules.TOUCH_NAME_PREFIX+id);draft.remove("skin.v1."+id);for(String key:new ArrayList<>(draft.keySet()))if(key.startsWith("layout.v1."+id+"."))draft.remove(key);show();})
                .setCancelable(false).setNegativeButton("Cancelar",(d,w)->options(id)).show());
        }
        new AlertDialog.Builder(host).setTitle(label(id)).setItems(labels.toArray(new String[0]),(d,w)->actions.get(w).run()).setCancelable(false).setNegativeButton("Voltar",(d,w)->show()).show();
    }
    private void rename(String id){
        EditText input=new EditText(host);input.setSingleLine(true);input.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(64)});input.setText(ForjaProfileRules.controlName(draft.get(ForjaProfileRules.TOUCH_NAME_PREFIX+id)));
        AlertDialog dialog=new AlertDialog.Builder(host).setTitle("Nome do botão").setView(input).setPositiveButton("Aplicar",(d,w)->{draft.put(ForjaProfileRules.TOUCH_NAME_PREFIX+id,ForjaProfileRules.controlName(input.getText().toString()));show();}).setNegativeButton("Voltar",(d,w)->show()).create();
        dialog.setOnCancelListener(d->show());dialog.show();
    }
    private void choose(String id){
        String[] commands=ForjaProfileRules.commandIds(engine),labels=ForjaProfileRules.commandLabels(engine);
        if(engine==ForjaProfileRules.CommandEngine.RENPY){
            new AlertDialog.Builder(host).setTitle("Comando • "+label(id)).setAdapter(ForjaControlPreviews.rows(host,labels,i->ForjaControlPreviews.tinted(ForjaControlPreviews.command(host,art,i,engine),gold)),(d,w)->store(id,commands[w]))
                .setCancelable(false).setNegativeButton("Voltar",(d,w)->show()).show();return;
        }
        new AlertDialog.Builder(host).setTitle("Comandos • "+label(id)).setItems(new String[]{"Simultâneos • pressionar juntos","Sequenciais / mistos • por etapas"},(d,w)->{
            if(w==0)held(id);
            else ForjaControlPreviews.editTimedCombo(host,art,engine,definition(id),icon(id),label(id),gold,value->store(id,value),this::show);
        }).setCancelable(false).setNegativeButton("Voltar",(d,w)->show()).show();
    }
    private void held(String id){
        String[] commands=ForjaProfileRules.commandIds(engine),labels=ForjaProfileRules.commandLabels(engine);
        List<String> existing=Arrays.asList(definition(id).split(","));boolean[] checked=new boolean[commands.length];
        for(int i=0;i<commands.length;i++)checked[i]=existing.contains(commands[i]);
        AlertDialog dialog=new AlertDialog.Builder(host).setTitle("Pressionar juntos • "+label(id))
            .setView(ForjaControlPreviews.comboChoices(host,labels,checked,i->ForjaControlPreviews.tinted(ForjaControlPreviews.command(host,art,i,engine),gold),art,engine,icon(id),label(id),gold))
            .setCancelable(false).setPositiveButton("Aplicar",null).setNegativeButton("Voltar",(d,w)->show()).create();
        dialog.setOnShowListener(d->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            List<String> selected=new ArrayList<>();for(int i=0;i<commands.length;i++)if(checked[i])selected.add(commands[i]);
            if(selected.isEmpty()){toast("Selecione ao menos um comando.");return;}
            dialog.dismiss();store(id,String.join(",",selected));
        }));dialog.show();
    }
    private void store(String id,String value){
        String normalized=ForjaProfileRules.normalizeTouchBinding(engine,value);
        if(normalized==null||normalized.isEmpty()){toast("Comando incompatível.");show();return;}
        if(id==null)id="extra_"+UUID.randomUUID().toString().replace("-","");
        draft.put(PREFIX+id,normalized);show();
    }
}
