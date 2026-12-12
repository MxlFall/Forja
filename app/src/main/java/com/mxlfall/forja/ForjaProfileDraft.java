package com.mxlfall.forja;

import android.app.Activity;
import android.app.AlertDialog;
import android.widget.*;
import java.util.*;

/** Independent draft of preferences shared by the supported native adapters.
 * Other saved keys, including layout and mappings, are never replaced by defaults.
 */
final class ForjaProfileDraft {
    interface Save {void save(Map<String,String> settings);}
    private static final String[] KEYS={ForjaControlPreviews.COLOR_KEY,ForjaProfileRules.KEYBOARD_MODE,"keyboard.size"};
    private static final String[][] VALUES={{"white","gold"},{"android","auto","manual"},{"small","medium"}};
    private static final String[][] LABELS={{"Branco","Dourado"},{"Android (padrão)","Forja automático","Forja manual"},{"Pequeno","Médio"}};
    private static final String[] NAMES={"Cor dos controles","Teclado do jogo","Tamanho do teclado"};
    static void open(Activity host,String title,String scope,Map<String,String> original,Save onSave){
        Map<String,String> expected=new LinkedHashMap<>(original==null?Collections.emptyMap():original);
        LinearLayout form=new LinearLayout(host);form.setOrientation(LinearLayout.VERTICAL);int pad=ForjaVisual.dp(host,12);form.setPadding(pad,pad,pad,0);
        ForjaLibraryDialogs ui=new ForjaLibraryDialogs(host);form.addView(ui.title("Aparência e teclado"));
        Map<String,String> working=new LinkedHashMap<>(expected);
        Spinner[] fields=new Spinner[KEYS.length];
        for(int i=0;i<KEYS.length;i++){
            TextView label=ForjaVisual.text(host,NAMES[i],13,ForjaVisual.MUTED);form.addView(label);
            ArrayList<String> labels=new ArrayList<>();labels.add("Herdar / não definir");Collections.addAll(labels,LABELS[i]);
            Spinner spinner=new Spinner(host);ArrayAdapter<String> adapter=new ArrayAdapter<>(host,android.R.layout.simple_spinner_item,labels);adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);spinner.setAdapter(adapter);
            String value=expected.get(KEYS[i]);int selected=0;for(int j=0;j<VALUES[i].length;j++)if(VALUES[i][j].equals(value))selected=j+1;
            spinner.setSelection(selected);fields[i]=spinner;form.addView(spinner);
        }
        Runnable capture=()->{
            for(int i=0;i<KEYS.length;i++){int selected=fields[i].getSelectedItemPosition();if(selected==0)working.remove(KEYS[i]);else if(selected>0&&selected<=VALUES[i].length)working.put(KEYS[i],VALUES[i][selected-1]);}
        };
        form.addView(ui.title("Personalização"));
        Button editor=ForjaVisual.menuButton(host,"Editar layout dos controles",true,()->{
            capture.run();ForjaProfileLayoutDraft.open(host,scope,working,values->{working.clear();working.putAll(values);});
        });form.addView(editor);
        Button mapping=ForjaVisual.menuButton(host,"Mapear botões e combos",true,()->{
            capture.run();ForjaProfileMappingDraft.open(host,scope,working,values->{working.clear();working.putAll(values);});
        });form.addView(mapping);
        Button physical=ForjaVisual.menuButton(host,"Mapear controle físico",true,()->{
            capture.run();ForjaProfilePadDraft.open(host,scope,working,values->{working.clear();working.putAll(values);});
        });form.addView(physical);
        Button appearance=ForjaVisual.menuButton(host,"Aparência dos botões",true,()->{
            capture.run();ForjaProfileSkinDraft.open(host,scope,working,values->{working.clear();working.putAll(values);});
        });form.addView(appearance);
        TextView note=new TextView(host);note.setText("As mudanças só serão gravadas ao salvar este perfil. Layout, aparência, mapeamentos virtuais, controles físicos e combos são editáveis neste rascunho.");note.setPadding(0,pad,0,pad);form.addView(note);
        ScrollView scroll=new ScrollView(host);scroll.addView(form);
        ui.show(ui.builder(title).setView(scroll).setNegativeButton("Cancelar",null).setPositiveButton("Salvar",(d,w)->{
            capture.run();onSave.save(new LinkedHashMap<>(working));
        }));
    }
}
