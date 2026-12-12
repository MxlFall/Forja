package com.mxlfall.forja;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Bitmap;
import android.view.Gravity;
import android.widget.*;
import java.util.*;

/** Select current approved artwork without altering any button command. */
final class ForjaProfileSkinDraft {
    private final Activity host;
    private final String scope;
    private final Map<String,String> draft;
    private final ForjaProfileDraft.Save save;
    private final ForjaButtonArt art;
    private final boolean gold;
    private final LinkedHashMap<String,String> labels=new LinkedHashMap<>(),defaults=new LinkedHashMap<>();
    static void open(Activity host,String scope,Map<String,String> values,ForjaProfileDraft.Save save){
        if(scope==null){
            String[] names={"Visual Novel","RPG Maker XP / VX / VX Ace","RPG Maker MV / MZ"},scopes={"Visual Novel","RPG Maker XP","RPG Maker MV"};
            new AlertDialog.Builder(host).setTitle("Motor de referência").setItems(names,(d,w)->new ForjaProfileSkinDraft(host,scopes[w],values,save).show()).setNegativeButton("Cancelar",null).show();
        }else new ForjaProfileSkinDraft(host,scope,values,save).show();
    }
    private ForjaProfileSkinDraft(Activity host,String scope,Map<String,String> values,ForjaProfileDraft.Save save){
        this.host=host;this.scope=scope;draft=new LinkedHashMap<>(values);this.save=save;art=new ForjaButtonArt(host);gold=ForjaControlPreviews.gold(values.get(ForjaControlPreviews.COLOR_KEY));
        boolean classic=scope.startsWith("RPG Maker")&&!"RPG Maker MV".equals(scope)&&!"RPG Maker MZ".equals(scope);
        add("forja","Forja","11_forja/forja.png");add("capture","Captura","02_funcoes/captura_de_tela.png");
        add("up","Cima","cursores_1/cima.png");add("left","Esquerda","cursores_1/esquerda.png");add("right","Direita","cursores_1/direita.png");add("down","Baixo","cursores_1/baixo.png");
        add("ok","OK","03_acao/ok.png");add("advance",classic?"Tecla Z":"Avançar",classic?"12_pc/letra_z.png":"02_funcoes/avancar.png");add("back","Voltar","02_funcoes/voltar.png");add("menu","Menu","02_funcoes/menu.png");add("hide","Ocultar","02_funcoes/ocultar.png");
        if(classic){add("dash","Shift","12_pc/shift.png");add("pageup","Anterior","12_pc/letra_q.png");add("pagedown","Próximo","12_pc/letra_w.png");}
        add("quick_save","Salvar rápido","03_comandos/salvamento_rapido.png");add("quick_load","Carregar rápido","03_comandos/carregamento_rapido.png");
        for(int i=0;i<ForjaProfileRules.OPTIONAL_TOOLS.length;i++)add(ForjaProfileRules.OPTIONAL_TOOLS[i],ForjaProfileRules.OPTIONAL_TOOL_LABELS[i],ForjaProfileRules.OPTIONAL_TOOL_ART[i]);
        ForjaProfileRules.CommandEngine engine="Visual Novel".equals(scope)?ForjaProfileRules.CommandEngine.RENPY:classic?ForjaProfileRules.CommandEngine.RGSS:ForjaProfileRules.CommandEngine.RPG_MODERN;
        for(Map.Entry<String,String> e:ForjaProfileRules.profileExtraTouchCommands(engine,draft).entrySet()){
            String name=ForjaProfileRules.controlName(draft.get(ForjaProfileRules.TOUCH_NAME_PREFIX+e.getKey()));
            int n=Arrays.asList(ForjaProfileRules.commandIds(engine)).indexOf(ForjaProfileRules.firstBindingCommand(engine,e.getValue()));
            String path=n>=0&&n<ForjaControlPreviews.COMMAND_ART.length?ForjaControlPreviews.COMMAND_ART[n]:"03_comandos/ok.png";
            add(e.getKey(),name.isEmpty()?"Extra "+e.getKey().substring(e.getKey().length()-6):name,path);
        }
    }
    private void add(String id,String label,String path){labels.put(id,label);defaults.put(id,path);}
    private Bitmap icon(String id){
        String path=draft.get("skin.v1."+id);Bitmap image=path==null||path.isEmpty()?null:art.load(path);
        return ForjaControlPreviews.tinted(image==null?art.load(defaults.get(id)):image,gold);
    }
    private void show(){
        ArrayList<String> ids=new ArrayList<>(labels.keySet());String[] names=new String[ids.size()+1];names[0]="Modelo do joystick";
        for(int i=0;i<ids.size();i++)names[i+1]=labels.get(ids.get(i));
        int model=1;try{model=Integer.parseInt(draft.getOrDefault("joystick.model","1"));}catch(NumberFormatException ignored){}
        final int selected=Math.max(1,Math.min(5,model));
        new AlertDialog.Builder(host).setTitle("Aparência dos controles • "+scope).setAdapter(ForjaControlPreviews.rows(host,names,i->i==0?ForjaControlPreviews.tinted(ForjaControlPreviews.stick(host,selected),gold):icon(ids.get(i-1))),(d,w)->{if(w==0)stick();else categories(ids.get(w-1));})
            .setPositiveButton("Aplicar ao rascunho",(d,w)->save.save(new LinkedHashMap<>(draft))).setNegativeButton("Cancelar",null).show();
    }
    private void stick(){
        String[] names={"Herdar / não definir","Modelo 1","Modelo 2","Modelo 3","Modelo 4","Modelo 5"};
        new AlertDialog.Builder(host).setTitle("Modelo do joystick").setAdapter(ForjaControlPreviews.rows(host,names,i->i==0?null:ForjaControlPreviews.tinted(ForjaControlPreviews.stick(host,i),gold)),(d,w)->{if(w==0)draft.remove("joystick.model");else draft.put("joystick.model",Integer.toString(w));show();}).setCancelable(false).setNegativeButton("Voltar",(d,w)->show()).show();
    }
    private void categories(String id){
        List<String> cats=art.categories();ArrayList<String> names=new ArrayList<>(Arrays.asList("Herdar aparência","Restaurar desenho padrão"));
        for(String c:cats)names.add(c.replace('_',' '));
        new AlertDialog.Builder(host).setTitle(labels.get(id)+" • Categoria").setItems(names.toArray(new String[0]),(d,w)->{
            if(w==0){draft.remove("skin.v1."+id);show();}else if(w==1){draft.put("skin.v1."+id,"");show();}else images(id,cats.get(w-2));
        }).setCancelable(false).setNegativeButton("Voltar",(d,w)->show()).show();
    }
    private void images(String id,String cat){
        List<String> paths=art.inCategory(cat);String[] names=new String[paths.size()];
        for(int i=0;i<names.length;i++)names[i]=paths.get(i).substring(cat.length()+1).replace(".png","").replace('_',' ');
        new AlertDialog.Builder(host).setTitle("Escolher imagem").setAdapter(ForjaControlPreviews.rows(host,names,i->ForjaControlPreviews.tinted(art.load(paths.get(i)),gold)),(d,w)->preview(id,cat,paths.get(w))).setCancelable(false).setNegativeButton("Voltar",(d,w)->categories(id)).show();
    }
    private void preview(String id,String cat,String path){
        Bitmap bitmap=art.load(path);
        if(bitmap==null){Toast.makeText(host,"Imagem indisponível.",Toast.LENGTH_SHORT).show();images(id,cat);return;}
        ImageView view=new ImageView(host);view.setImageBitmap(bitmap);view.setColorFilter(ForjaControlPreviews.filter(gold));view.setScaleType(ImageView.ScaleType.FIT_CENTER);view.setAdjustViewBounds(true);
        int height=Math.round(120*host.getResources().getDisplayMetrics().density);view.setMaxHeight(height);
        new AlertDialog.Builder(host).setTitle("Prévia • "+labels.get(id)).setView(view).setPositiveButton("Aplicar",(d,w)->{draft.put("skin.v1."+id,path);show();}).setCancelable(false).setNegativeButton("Voltar",(d,w)->images(id,cat)).show();
    }
}
