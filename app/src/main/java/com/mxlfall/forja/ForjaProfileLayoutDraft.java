package com.mxlfall.forja;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Bitmap;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.util.*;

/** Edit a named profile's layout without starting an engine or writing game preferences. */
final class ForjaProfileLayoutDraft {
    private final Activity host;
    private final String scope;
    private final Map<String,String> original;
    private final ForjaProfileDraft.Save save;
    private final ForjaButtonArt art;
    private final ForjaControlLayout layout;
    private final ArrayList<String> ids=new ArrayList<>(), labels=new ArrayList<>();
    private final float scale;
    private final boolean modern,classic,gold;
    private boolean selecting;
    static void open(Activity host,String scope,Map<String,String> values,ForjaProfileDraft.Save save){
        if(scope==null){
            String[] choices={"Visual Novel","RPG Maker XP / VX / VX Ace","RPG Maker MV / MZ"};
            String[] scopes={"Visual Novel","RPG Maker XP","RPG Maker MV"};
            new AlertDialog.Builder(host).setTitle("Prévia do layout").setItems(choices,(d,w)->new ForjaProfileLayoutDraft(host,scopes[w],values,save).show())
                .setNegativeButton("Cancelar",null).show();
        }else new ForjaProfileLayoutDraft(host,scope,values,save).show();
    }
    private ForjaProfileLayoutDraft(Activity host,String scope,Map<String,String> values,ForjaProfileDraft.Save save){
        this.host=host;this.scope=scope;this.original=new LinkedHashMap<>(values);this.save=save;
        modern="RPG Maker MV".equals(scope)||"RPG Maker MZ".equals(scope);
        classic=!modern&&!"Visual Novel".equals(scope);
        gold=ForjaControlPreviews.gold(values.get(ForjaControlPreviews.COLOR_KEY));
        art=new ForjaButtonArt(host);layout=new ForjaControlLayout(host,null);
        float density=host.getResources().getDisplayMetrics().density;
        float width=host.getResources().getDisplayMetrics().widthPixels/density;
        scale=Math.max(.35f,Math.min(1f,(width-48)/640f));
        layout.setBackgroundColor(0xff151515);
    }
    private int dp(float n){return Math.round(n*host.getResources().getDisplayMetrics().density);}
    private int s(int n){return Math.max(1,Math.round(n*scale));}
    private int offset(int n){return Math.round(n*scale);}
    private LinearLayout column(){LinearLayout l=new LinearLayout(host);l.setOrientation(LinearLayout.VERTICAL);return l;}
    private TextView text(String value){TextView t=new TextView(host);t.setText(value);t.setTextSize(12);return t;}
    private View image(String id,String label,String path){
        Bitmap bitmap=null;
        if("stick".equals(id)){
            int model=1;try{model=Integer.parseInt(original.getOrDefault("joystick.model","1"));}catch(NumberFormatException ignored){}
            bitmap=ForjaControlPreviews.stick(host,Math.max(1,Math.min(5,model)));
        }else{
            String skin=original.get("skin.v1."+id);
            if(skin!=null&&!skin.isEmpty())bitmap=art.load(skin);
            if(bitmap==null)bitmap=art.load(path);
        }
        ids.add(id);labels.add(label);
        if(bitmap!=null){ImageView v=new ImageView(host);v.setImageBitmap(bitmap);v.setScaleType(ImageView.ScaleType.FIT_CENTER);v.setColorFilter(ForjaControlPreviews.filter(gold));v.setContentDescription(label);return v;}
        TextView fallback=text(label);fallback.setGravity(Gravity.CENTER);fallback.setTextColor(gold?0xffd7b66d:0xffffffff);return fallback;
    }
    private void control(String id,String label,String path,int w,int h,boolean right,int edge,int bottom){
        layout.add(id,label,image(id,label,path),s(w),s(h),right,offset(edge),offset(bottom));
    }
    private void launcher(String id,String label,String path,int w,int h,int center,int top){
        layout.addLauncher(id,label,image(id,label,path),s(w),s(h),offset(center),offset(top));
    }
    private void populate(){
        // Actual engine identifiers. The preview is scaled, but position values
        // are normalized by the same layout class used during gameplay.
        launcher("forja","Forja","11_forja/forja.png",modern?72:classic?66:54,modern?32:classic?29:24,modern?0:classic?33:27,modern||classic?4:9);
        launcher("capture","Captura","02_funcoes/captura_de_tela.png",modern?62:classic?66:54,modern?28:classic?29:24,modern?-70:classic?-33:-27,modern?5:classic?4:9);
        control("up","Cima","cursores_1/cima.png",29,29,false,38,67);
        control("left","Esquerda","cursores_1/esquerda.png",29,29,false,9,38);
        control("right","Direita","cursores_1/direita.png",29,29,false,67,38);
        control("down","Baixo","cursores_1/baixo.png",29,29,false,38,9);
        control("ok","OK","03_acao/ok.png",29,29,false,101,38);
        control("advance",classic?"Tecla Z":"Avançar",classic?"12_pc/letra_z.png":"02_funcoes/avancar.png",54,24,true,9,81);
        control("back","Voltar","02_funcoes/voltar.png",54,24,true,9,57);
        control("menu","Menu","02_funcoes/menu.png",54,24,true,9,33);
        control("hide","Ocultar","02_funcoes/ocultar.png",54,24,true,9,9);
        if(classic){
            control("dash","Shift","12_pc/shift.png",36,30,true,75,9);
            control("pageup","Anterior","12_pc/letra_q.png",36,30,true,120,9);
            control("pagedown","Próximo","12_pc/letra_w.png",36,30,true,165,9);
        }
        control("stick","Joystick","",87,87,false,9,9);
        control("quick_save","Salvar rápido","03_comandos/salvamento_rapido.png",54,24,true,75,9);
        control("quick_load","Carregar rápido","03_comandos/carregamento_rapido.png",54,24,true,75,33);
        for(int i=0;i<ForjaProfileRules.OPTIONAL_TOOLS.length;i++){
            String id=ForjaProfileRules.OPTIONAL_TOOLS[i],label=ForjaProfileRules.OPTIONAL_TOOL_LABELS[i],path=ForjaProfileRules.OPTIONAL_TOOL_ART[i];
            if("controls_show".equals(id)||"controls_hide".equals(id))launcher(id,label,path,46,24,"controls_show".equals(id)?-108:108,5);
            else control(id,label,path,46,24,true,75+(i%2)*50,60+(i/2)*25);
        }
        ForjaProfileRules.CommandEngine engine=modern?ForjaProfileRules.CommandEngine.RPG_MODERN:classic?ForjaProfileRules.CommandEngine.RGSS:ForjaProfileRules.CommandEngine.RENPY;
        Map<String,String> extra=ForjaProfileRules.profileExtraTouchCommands(engine,original);
        int index=0;
        for(Map.Entry<String,String> entry:extra.entrySet()){
            String id=entry.getKey(),label=ForjaProfileRules.controlName(original.get(ForjaProfileRules.TOUCH_NAME_PREFIX+id));
            if(label.isEmpty())label="Extra "+(index+1);
            String command=ForjaProfileRules.firstBindingCommand(engine,entry.getValue());
            int n=Arrays.asList(ForjaProfileRules.commandIds(engine)).indexOf(command);
            String path=n>=0&&n<ForjaControlPreviews.COMMAND_ART.length?ForjaControlPreviews.COMMAND_ART[n]:"03_comandos/ok.png";
            control(id,label,path,36,30,true,130+(index%3)*38,12+(index/3)*34);index++;
        }
        layout.useProfile(original,false);
    }
    private void show(){
        populate();
        LinearLayout form=column();form.setPadding(dp(12),dp(4),dp(12),dp(8));
        form.addView(text("Prévia em paisagem • "+scope+". Selecione ou arraste um botão. Os controles ocultos também aparecem nesta prévia."));
        int width=Math.min(dp(640),Math.max(dp(160),host.getResources().getDisplayMetrics().widthPixels-dp(64)));
        LinearLayout.LayoutParams canvas=new LinearLayout.LayoutParams(-1,Math.round(width*9f/16f));
        canvas.topMargin=dp(6);form.addView(layout,canvas);
        Spinner spinner=new Spinner(host);ArrayAdapter<String> adapter=new ArrayAdapter<>(host,android.R.layout.simple_spinner_item,labels);adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);spinner.setAdapter(adapter);form.addView(spinner);
        TextView sizeLabel=text("Tamanho"),opacityLabel=text("Transparência");
        SeekBar size=new SeekBar(host),opacity=new SeekBar(host);size.setMax(160);opacity.setMax(90);
        form.addView(sizeLabel);form.addView(size);form.addView(opacityLabel);form.addView(opacity);
        size.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onStartTrackingTouch(SeekBar s){} public void onStopTrackingTouch(SeekBar s){}
            public void onProgressChanged(SeekBar s,int n,boolean user){sizeLabel.setText("Tamanho • "+(40+n)+"%");if(user)layout.size(40+n);}
        });
        opacity.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onStartTrackingTouch(SeekBar s){} public void onStopTrackingTouch(SeekBar s){}
            public void onProgressChanged(SeekBar s,int n,boolean user){opacityLabel.setText("Opacidade • "+(10+n)+"%");if(user)layout.opacity(10+n);}
        });
        Map<String,String> before=layout.snapshot();
        layout.begin((label,scale,alpha)->{
            selecting=true;int index=labels.indexOf(label);if(index>=0&&spinner.getSelectedItemPosition()!=index)spinner.setSelection(index);
            size.setProgress(scale-40);opacity.setProgress(alpha-10);sizeLabel.setText("Tamanho • "+scale+"%");opacityLabel.setText("Opacidade • "+alpha+"%");selecting=false;
        });
        spinner.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){
            public void onNothingSelected(android.widget.AdapterView<?> v){}
            public void onItemSelected(android.widget.AdapterView<?> v,View item,int pos,long id){if(!selecting&&pos>=0&&pos<ids.size())layout.selectControl(ids.get(pos));}
        });
        Button reset=new Button(host);reset.setAllCaps(false);reset.setText("Restaurar posições padrão");reset.setOnClickListener(v->layout.defaults());form.addView(reset);
        ScrollView scroll=new ScrollView(host);scroll.setFillViewport(false);scroll.addView(form);
        AlertDialog dialog=new AlertDialog.Builder(host).setTitle("Editar layout dos controles").setView(scroll).setNegativeButton("Cancelar",null)
            .setPositiveButton("Aplicar ao rascunho",(d,w)->{
                Map<String,String> result=new LinkedHashMap<>(original);
                for(Map.Entry<String,String> e:layout.snapshot().entrySet())if(!Objects.equals(before.get(e.getKey()),e.getValue()))result.put(e.getKey(),e.getValue());
                save.save(result);
            }).create();
        dialog.setOnDismissListener(d->layout.finish(false));dialog.show();
    }
}
