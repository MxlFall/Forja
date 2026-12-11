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
    static void open(Activity host,String title,Map<String,String> original,Save onSave){
        Map<String,String> expected=new LinkedHashMap<>(original==null?Collections.emptyMap():original);
        LinearLayout form=new LinearLayout(host);form.setOrientation(LinearLayout.VERTICAL);int pad=Math.round(16*host.getResources().getDisplayMetrics().density);form.setPadding(pad,pad,pad,0);
        Spinner[] fields=new Spinner[KEYS.length];
        for(int i=0;i<KEYS.length;i++){
            TextView label=new TextView(host);label.setText(NAMES[i]);form.addView(label);
            ArrayList<String> labels=new ArrayList<>();labels.add("Herdar / não definir");Collections.addAll(labels,LABELS[i]);
            Spinner spinner=new Spinner(host);ArrayAdapter<String> adapter=new ArrayAdapter<>(host,android.R.layout.simple_spinner_item,labels);adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);spinner.setAdapter(adapter);
            String value=expected.get(KEYS[i]);int selected=0;for(int j=0;j<VALUES[i].length;j++)if(VALUES[i][j].equals(value))selected=j+1;
            spinner.setSelection(selected);fields[i]=spinner;form.addView(spinner);
        }
        TextView note=new TextView(host);note.setText("Os mapeamentos, combos e posições já salvos serão mantidos. O editor visual completo continua disponível nos motores integrados.");note.setPadding(0,pad,0,pad);form.addView(note);
        new AlertDialog.Builder(host).setTitle(title).setView(form).setNegativeButton("Cancelar",null).setPositiveButton("Salvar",(d,w)->{
            Map<String,String> draft=new LinkedHashMap<>(expected);
            for(int i=0;i<KEYS.length;i++){int selected=fields[i].getSelectedItemPosition();if(selected==0)draft.remove(KEYS[i]);else if(selected>0&&selected<=VALUES[i].length)draft.put(KEYS[i],VALUES[i][selected-1]);}
            onSave.save(draft);
        }).show();
    }
}
