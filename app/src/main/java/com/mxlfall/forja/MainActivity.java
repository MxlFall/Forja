package com.mxlfall.forja;
import android.app.*;
import android.os.Bundle;
import android.content.*;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.util.*;

public class MainActivity extends Activity {
    private static final int FILE=10,TREE=11,FOLDER=12,BUTTONS=13;
    private final int bg=Color.rgb(24,24,24),panel=Color.rgb(38,38,38),gold=Color.rgb(215,182,109),fg=Color.rgb(232,227,216);
    private LinearLayout root,body;
    private final ArrayList<Game> games=new ArrayList<>();
    private final HashSet<String> expanded=new HashSet<>();
    private String system=null,pendingSystem=null,filter="";
    private boolean scanning=false;
    private TextView importProgress;
    private boolean launchedEngine=false;
    private boolean managedScanned=false;
    private String importStatus="";
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    @Override public void onCreate(Bundle state){super.onCreate(state);load();if(state!=null){system=state.getString("system");pendingSystem=state.getString("pending");} render();}
    @Override protected void onSaveInstanceState(Bundle state){super.onSaveInstanceState(state);state.putString("system",system);state.putString("pending",pendingSystem);}
    private void load(){try{JSONArray a=new JSONArray(getPreferences(0).getString("games","[]"));for(int i=0;i<a.length();i++)games.add(Game.read(a.getJSONObject(i)));}catch(Exception ignored){}expanded.addAll(getPreferences(0).getStringSet("expanded",Collections.emptySet()));}
    private void save(){try{JSONArray a=new JSONArray();for(Game g:games)a.put(g.json());getPreferences(0).edit().putString("games",a.toString()).putStringSet("expanded",new HashSet<>(expanded)).apply();}catch(Exception e){toast("Não foi possível salvar a biblioteca.");}}
    private boolean add(Game g){for(Game old:games)if(ForjaFolders.identity(old.uri).equals(ForjaFolders.identity(g.uri))&&old.system.equals(g.system))return false;games.add(g);return true;}
    private void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
    private LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    private TextView text(String s,int sp,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(sp);t.setTextColor(color);t.setGravity(Gravity.CENTER_VERTICAL);return t;}
    private TextView action(String label,Runnable fn){TextView t=text(label,14,gold);t.setGravity(Gravity.CENTER);t.setPadding(dp(12),dp(10),dp(12),dp(10));t.setMinHeight(dp(44));t.setOnClickListener(v->fn.run());return t;}
    private void line(LinearLayout l){View v=new View(this);v.setBackgroundColor(0xff54482e);l.addView(v,new LinearLayout.LayoutParams(-1,dp(1)));}
    private LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    private void render(){
        root=column();root.setBackgroundColor(bg);setContentView(root);
        LinearLayout top=row();top.setPadding(dp(4),0,dp(4),0);
        TextView back=action(system==null?"☰":"‹",()->{if(system!=null){system=null;filter="";render();}else settings();});
        top.addView(back,new LinearLayout.LayoutParams(dp(48),dp(52)));
        TextView title=text("FORJA",23,gold);title.setGravity(Gravity.CENTER);title.setTypeface(null,Typeface.BOLD);title.setLetterSpacing(.08f);top.addView(title,new LinearLayout.LayoutParams(0,dp(52),1));
        top.addView(action("⚙",()->{if(system==null)settings();else emulatorSettings();}),new LinearLayout.LayoutParams(dp(48),dp(52)));
        root.addView(top);line(root);
        LinearLayout bar=row();TextView label=text(system==null?"Sistemas":system,16,gold);label.setPadding(dp(12),0,0,0);bar.addView(label,new LinearLayout.LayoutParams(0,dp(48),1));
        bar.addView(action("Buscar",this::scanMenu));if(system!=null){bar.addView(action("+",this::importMenu));bar.addView(action("⋮",this::options));}
        root.addView(bar);line(root);
        if(scanning){ProgressBar p=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);p.setIndeterminate(true);root.addView(p,new LinearLayout.LayoutParams(-1,dp(4)));importProgress=text(importStatus,12,fg);importProgress.setPadding(dp(12),dp(6),dp(12),dp(6));root.addView(importProgress);}else importProgress=null;
        ScrollView sc=new ScrollView(this);sc.setFillViewport(true);body=column();body.setPadding(dp(10),dp(8),dp(10),dp(8));sc.addView(body);root.addView(sc,new LinearLayout.LayoutParams(-1,0,1));
        if(system==null) home();else library();
        TextView foot=text("Forja v0.2.9  •  "+games.size()+" jogo(s) na biblioteca",11,0xffa6a19a);foot.setGravity(Gravity.CENTER);root.addView(foot,new LinearLayout.LayoutParams(-1,dp(28)));
    }
    private TextView item(String s,int color,int pad){TextView t=text(s,15,color);t.setPadding(dp(pad),dp(10),dp(12),dp(10));t.setMinHeight(dp(48));return t;}
    private int count(String s){int n=0;for(Game g:games)if(g.system.equals(s))n++;return n;}
    private void home(){for(String[] group:Systems.GROUPS){
        String name=group[0];boolean open=expanded.contains(name);TextView head=item(name+"   "+(open?"⌄":"›"),gold,14);head.setTypeface(null,Typeface.BOLD);head.setBackgroundColor(panel);body.addView(head);head.setOnClickListener(v->{if(!expanded.add(name))expanded.remove(name);save();render();});
        if(open)for(int i=1;i<group.length;i++){String s=group[i];TextView t=item(s+"  ("+count(s)+")",fg,26);body.addView(t);t.setOnClickListener(v->{system=s;filter="";render();});}
        View space=new View(this);body.addView(space,new LinearLayout.LayoutParams(-1,dp(8)));
    }}
    private void library(){ArrayList<Game> list=new ArrayList<>();for(Game g:games)if(g.system.equals(system)&&g.name.toLowerCase(Locale.ROOT).contains(filter.toLowerCase(Locale.ROOT)))list.add(g);list.sort(Comparator.comparing(g->g.name.toLowerCase(Locale.ROOT)));
        if(list.isEmpty()){TextView t=text(filter.isEmpty()?"Nenhum jogo adicionado":"Nenhum resultado",16,fg);t.setGravity(Gravity.CENTER);body.addView(t,new LinearLayout.LayoutParams(-1,dp(100)));body.addView(action("Adicionar jogo",this::importMenu));body.addView(action("Buscar em pastas",this::scanMenu));}
        for(Game g:list){
            LinearLayout entry=row();entry.setBackgroundColor(panel);
            boolean vn="Visual Novel".equals(g.system);
            boolean personal=vn&&GameData.hasConfig(this,g);
            TextView t=item(g.name+"\n"+(vn?"Ren’Py 8.5 • "+(personal?"Configuração própria":"Configuração geral"):"Motor ainda não integrado"),fg,12);
            entry.addView(t,new LinearLayout.LayoutParams(0,-2,1));
            t.setOnClickListener(v->{if(vn)playRenPy(g);else details(g);});
            t.setOnLongClickListener(v->{gameOptions(g);return true;});
            entry.addView(action("⋮",()->gameOptions(g)),new LinearLayout.LayoutParams(dp(48),-2));
            body.addView(entry);View gap=new View(this);body.addView(gap,new LinearLayout.LayoutParams(-1,dp(5)));
        }
    }
    private void playRenPy(Game g){
        if(scanning){toast("Aguarde a tarefa em andamento.");return;}
        if(!RenPyGames.hasStorageAccess(this)){requestStorageAccess();return;}
        new AlertDialog.Builder(this).setTitle(g.name)
          .setMessage("Executar diretamente da pasta original, sem copiar? O Ren’Py pode criar ou alterar arquivos do jogo. Os novos saves ficam separados. Execute somente jogos de origem confiável.")
          .setPositiveButton("Jogar",(d,w)->{
            scanning=true;importStatus="Abrindo pasta original...";render();
            new Thread(()->{
                try{
                    RenPyGames.Prepared p=RenPyGames.prepare(this,g);
                    runOnUiThread(()->{
                        if(isFinishing()||isDestroyed())return;
                        scanning=false;render();
                        launchEngine(p,g);
                    });
                }catch(Exception e){runOnUiThread(()->{if(isFinishing()||isDestroyed())return;scanning=false;render();new AlertDialog.Builder(this).setTitle("Não foi possível preparar o jogo").setMessage(e.getMessage()==null?e.toString():e.getMessage()).setPositiveButton("OK",null).show();});}
            },"renpy-import").start();
          }).setNegativeButton("Cancelar",null).show();
    }
    private void requestStorageAccess(){
        new AlertDialog.Builder(this).setTitle("Acesso aos arquivos")
            .setMessage("Para executar jogos sem cópia, o Ren’Py precisa acessar os arquivos locais diretamente. Autorize o acesso aos arquivos do Forja e depois toque novamente no jogo.")
            .setPositiveButton("Autorizar",(d,w)->{
                if(android.os.Build.VERSION.SDK_INT>=30){
                    try{startActivity(new Intent(android.provider.Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,Uri.parse("package:"+getPackageName())));}
                    catch(Exception e){try{startActivity(new Intent(android.provider.Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION));}catch(Exception ex){toast("Abra as permissões do Forja nas configurações do Android.");}}
                }else requestPermissions(new String[]{android.Manifest.permission.READ_EXTERNAL_STORAGE,android.Manifest.permission.WRITE_EXTERNAL_STORAGE},91);
            }).setNegativeButton("Cancelar",null).show();
    }
    private void launchEngine(RenPyGames.Prepared p){launchEngine(p,null);}
    private void launchEngine(RenPyGames.Prepared p,Game game){
        try{
            java.io.File logs=new java.io.File(p.saves.getParentFile(),"logs");
            RenPyGames.mkdir(logs);
            for(String name:new String[]{"log.txt","traceback.txt","errors.txt","startup.txt","java-crash.txt","progress.txt","progress.tmp"})new java.io.File(logs,name).delete();
            getPreferences(0).edit().putString("last_engine_logs",logs.getAbsolutePath()).putLong("last_engine_launch",System.currentTimeMillis()).apply();
            Intent i=new Intent();
            i.setClassName(getPackageName(),"org.renpy.android.PythonSDLActivity");
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            i.putExtra("forja_game_dir",p.game.getAbsolutePath());
            i.putExtra("forja_save_dir",p.saves.getAbsolutePath());
            i.putExtra("forja_config",GameData.effective(this,game).encode());
            i.putExtra("forja_general_config",GameData.general(this).encode());
            i.putExtra("forja_general_path",GameData.generalFile(this).getAbsolutePath());
            if(game!=null)i.putExtra("forja_game_config_path",GameData.conf(p.saves.getParentFile()).getAbsolutePath());
            java.io.File buttons=VirtualButtons.current(this);
            if(buttons!=null)i.putExtra("forja_buttons",buttons.getAbsolutePath());
            if(RenPyGames.hasStorageAccess(this))i.putExtra("forja_capture_dir",ForjaFolders.dir(ForjaFolders.root(),"Capturas de Tela").getAbsolutePath());
            if(p.sourceUri!=null)i.putExtra("forja_source_uri",p.sourceUri);
            launchedEngine=true;
            startActivity(i);
        }catch(Exception e){launchedEngine=false;new AlertDialog.Builder(this).setTitle("Falha ao iniciar Ren’Py").setMessage(e.toString()).setPositiveButton("OK",null).show();}
    }
    @Override protected void onResume(){
        super.onResume();
        if(!managedScanned&&!scanning&&RenPyGames.hasStorageAccess(this)){
            managedScanned=true;
            scanManaged(null,false);
        }
        if(launchedEngine){
            launchedEngine=false;
            String report=engineReport(false);
            if(!report.isEmpty())showEngineReport(report);
        }
    }
    private String engineReport(boolean all){
        String dir=getPreferences(0).getString("last_engine_logs","");
        if(dir.isEmpty())return all?"Nenhum jogo executado ainda.":"";
        StringBuilder out=new StringBuilder();
        long launched=getPreferences(0).getLong("last_engine_launch",0);
        if(android.os.Build.VERSION.SDK_INT>=30){
            try{
                ActivityManager am=(ActivityManager)getSystemService(ACTIVITY_SERVICE);
                for(ApplicationExitInfo exit:am.getHistoricalProcessExitReasons(getPackageName(),0,10)){
                    if(!exit.getProcessName().endsWith(":renpy")||exit.getTimestamp()<launched)continue;
                    int reason=exit.getReason();
                    if(all||reason==ApplicationExitInfo.REASON_CRASH||reason==ApplicationExitInfo.REASON_CRASH_NATIVE||reason==ApplicationExitInfo.REASON_ANR||reason==ApplicationExitInfo.REASON_LOW_MEMORY){
                        out.append("Android: motivo ").append(reason).append(", status ").append(exit.getStatus()).append("\n").append(exit.getDescription()).append("\n\n");
                    }
                    break;
                }
            }catch(Exception ignored){}
        }
        for(String name:new String[]{"java-crash.txt","traceback.txt","errors.txt","startup.txt","log.txt"}){
            if(!all&&(name.equals("startup.txt")||name.equals("log.txt")))continue;
            java.io.File f=new java.io.File(dir,name);
            if(!f.isFile()||f.length()==0)continue;
            try(java.io.RandomAccessFile in=new java.io.RandomAccessFile(f,"r")){
                int n=(int)Math.min(32768,in.length());byte[] bytes=new byte[n];
                in.seek(in.length()-n);in.readFully(bytes);
                out.append(name).append(":\n").append(new String(bytes,java.nio.charset.StandardCharsets.UTF_8)).append("\n\n");
            }catch(Exception ignored){}
        }
        return out.length()==0&&all?"Nenhum relatório registrado.":out.toString();
    }
    private void showEngineReport(String report){
        ScrollView sc=new ScrollView(this);TextView t=text(report,12,fg);t.setTextIsSelectable(true);t.setPadding(dp(12),dp(10),dp(12),dp(10));sc.addView(t);
        new AlertDialog.Builder(this).setTitle("Diagnóstico Ren’Py").setView(sc).setPositiveButton("Copiar",(d,w)->{
            ((android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("Diagnóstico Ren’Py",report));toast("Relatório copiado.");
        }).setNegativeButton("Fechar",null).show();
    }
    private void selfTest(){if(scanning){toast("Tarefa em andamento.");return;}try{launchEngine(RenPyGames.selfTest(this));}catch(Exception e){toast(e.toString());}}
    private void details(Game g){new AlertDialog.Builder(this).setTitle(g.name).setMessage(g.system+"\n\n"+g.uri+"\n\nA execução será habilitada quando o motor correspondente for integrado.").setPositiveButton("Fechar",null).setNegativeButton("Remover da biblioteca",(d,w)->new AlertDialog.Builder(this).setMessage("Remover somente da biblioteca? O arquivo original será mantido.").setPositiveButton("Remover",(a,b)->{games.remove(g);save();render();}).setNegativeButton("Cancelar",null).show()).show();}
    private void options(){new AlertDialog.Builder(this).setTitle("Opções").setItems(new String[]{"Pesquisar jogos","Limpar filtro","Adicionar jogo","Buscar em pastas"},(d,w)->{if(w==0){EditText e=new EditText(this);e.setSingleLine();e.setText(filter);new AlertDialog.Builder(this).setTitle("Pesquisar").setView(e).setPositiveButton("Buscar",(a,b)->{filter=e.getText().toString();render();}).setNegativeButton("Cancelar",null).show();}else if(w==1){filter="";render();}else if(w==2)importMenu();else scanMenu();}).show();}
    private void settings(){
        new AlertDialog.Builder(this).setTitle("Configurações gerais").setItems(new String[]{"Autorizar acesso aos arquivos","Pasta do Forja","Atualizar biblioteca .Forja","Buscar em outras pastas","Sobre o Forja"},(d,w)->{
            if(w==0)requestStorageAccess();else if(w==1)showManagedFolder();else if(w==2)scanManaged(null,true);else if(w==3)pickScan();
            else new AlertDialog.Builder(this).setTitle("Forja v0.2.9").setMessage("Biblioteca local em Documents/.Forja. As opções de cada motor ficam no respectivo sistema.").setPositiveButton("OK",null).show();
        }).show();
    }
    private void emulatorSettings(){
        if(!"Visual Novel".equals(system)){
            new AlertDialog.Builder(this).setTitle("Configurações • "+system).setMessage("Motor ainda não integrado.").setPositiveButton("OK",null).show();return;
        }
        new AlertDialog.Builder(this).setTitle("Configurações gerais • Visual Novel")
            .setItems(new String[]{"Desempenho e animações","Importar botões virtuais (ZIP)","Testar motor Ren’Py","Diagnóstico Ren’Py"},(d,w)->{
                if(w==0)editRenPyConfig(null);else if(w==1)pickButtons();else if(w==2)selfTest();else showEngineReport(engineReport(true));
            }).show();
    }
    private void pickButtons(){
        if(scanning){toast("Tarefa em andamento.");return;}
        Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("*/*");i.addCategory(Intent.CATEGORY_OPENABLE);
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        startActivityForResult(i,BUTTONS);
    }
    private void importButtons(Uri uri){
        scanning=true;importStatus="Importando botões virtuais...";render();
        new Thread(()->{
            try{
                VirtualButtons.install(this,uri);
                runOnUiThread(()->{if(isDestroyed())return;scanning=false;render();toast("Botões instalados. Abra o jogo novamente.");});
            }catch(Exception e){runOnUiThread(()->{if(isDestroyed())return;scanning=false;render();new AlertDialog.Builder(this).setTitle("Botões virtuais").setMessage(e.getMessage()).setPositiveButton("OK",null).show();});}
        },"forja-buttons").start();
    }
    private void gameOptions(Game g){
        boolean vn="Visual Novel".equals(g.system),own=vn&&GameData.hasConfig(this,g);
        ArrayList<String> items=new ArrayList<>();
        if(vn){items.add(own?"Editar configuração":"Criar configuração");if(own)items.add("Usar configuração geral");items.add("Vincular dados existentes");}
        items.add("Propriedades");
        new AlertDialog.Builder(this).setTitle(g.name).setItems(items.toArray(new String[0]),(d,w)->{
            String choice=items.get(w);
            if(choice.equals("Criar configuração")||choice.equals("Editar configuração"))editRenPyConfig(g);
            else if(choice.equals("Usar configuração geral")){
                new AlertDialog.Builder(this).setMessage("Excluir a configuração própria e voltar a usar as opções gerais deste emulador?")
                    .setPositiveButton("Confirmar",(x,y)->{try{GameData.clearConfig(this,g);render();}catch(Exception e){toast(e.getMessage());}})
                    .setNegativeButton("Cancelar",null).show();
            }else if(choice.equals("Vincular dados existentes"))linkData(g);else details(g);
        }).show();
    }
    private void linkData(Game g){
        if(!RenPyGames.hasStorageAccess(this)){requestStorageAccess();return;}
        try{
            java.io.File[] homes=GameData.homes(this,g.system);
            if(homes.length==0){toast("Nenhum dado existente.");return;}
            String[] names=new String[homes.length];for(int i=0;i<homes.length;i++)names[i]=homes[i].getName();
            new AlertDialog.Builder(this).setTitle("Vincular dados existentes").setItems(names,(d,w)->{
                new AlertDialog.Builder(this).setMessage("Usar estes dados neste jogo? Os dados anteriores serão mantidos na pasta original.").setPositiveButton("Vincular",(a,b)->{try{GameData.bind(this,g,homes[w]);render();toast("Dados vinculados.");}catch(Exception e){toast(e.getMessage());}}).setNegativeButton("Cancelar",null).show();
            }).show();
        }catch(Exception e){toast(e.getMessage());}
    }
    private Spinner configSpinner(LinearLayout container,String label,String[] labels,int[] values,int current){
        container.addView(text(label,13,gold));
        Spinner s=new Spinner(this);
        ArrayAdapter<String> adapter=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,labels);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);s.setAdapter(adapter);
        int i=0;for(int j=0;j<values.length;j++)if(values[j]==current)i=j;s.setSelection(i);
        container.addView(s,new LinearLayout.LayoutParams(-1,dp(48)));return s;
    }
    private CheckBox configCheck(LinearLayout l,String label,boolean checked){CheckBox c=new CheckBox(this);c.setText(label);c.setChecked(checked);l.addView(c);return c;}
    private void editRenPyConfig(Game game){
        RenPyConfig c=GameData.effective(this,game);
        LinearLayout form=column();form.setPadding(dp(18),dp(8),dp(18),dp(12));
        ScrollView sc=new ScrollView(this);sc.addView(form);
        form.addView(text(game==null?"Padrão para jogos sem configuração própria.":"Cópia independente das opções gerais. Alterações não afetam outros jogos.",13,fg));
        final int[] fps={0,15,20,30,60},cache={0,64,128,160,256},predict={-1,0,2,8,16,32};
        Spinner f=configSpinner(form,"Limite de FPS",new String[]{"Padrão do motor","15 FPS","20 FPS","30 FPS","60 FPS"},fps,c.fps);
        Spinner k=configSpinner(form,"Cache de imagens",new String[]{"Padrão do jogo","64 MiB","128 MiB","160 MiB","256 MiB"},cache,c.cache);
        Spinner p=configSpinner(form,"Pré-carregamento de scripts/imagens",new String[]{"Padrão do jogo","Desativado","2 etapas","8 etapas","16 etapas","32 etapas"},predict,c.predict);
        CheckBox low=configCheck(form,"Economizar memória",c.lowMemory),reduce=configCheck(form,"Reduzir transições",c.reduceTransitions),pad=configCheck(form,"Mostrar gamepad ao iniciar",c.gamepad);
        form.addView(action("Aplicar perfil predefinido",()->new AlertDialog.Builder(this).setTitle("Perfil de animações").setItems(new String[]{"Normal","Otimizado","Máxima estabilidade"},(d,w)->{
            RenPyConfig v=RenPyConfig.preset(w);
            for(int i=0;i<fps.length;i++)if(fps[i]==v.fps)f.setSelection(i);
            for(int i=0;i<cache.length;i++)if(cache[i]==v.cache)k.setSelection(i);
            for(int i=0;i<predict.length;i++)if(predict[i]==v.predict)p.setSelection(i);
            low.setChecked(v.lowMemory);reduce.setChecked(v.reduceTransitions);
        }).show()));
        new AlertDialog.Builder(this).setTitle(game==null?"Desempenho e animações":game.name+" • Configuração").setView(sc)
            .setPositiveButton("Salvar",(d,w)->{
                RenPyConfig v=new RenPyConfig();
                v.fps=fps[f.getSelectedItemPosition()];v.cache=cache[k.getSelectedItemPosition()];v.predict=predict[p.getSelectedItemPosition()];
                v.lowMemory=low.isChecked();v.reduceTransitions=reduce.isChecked();v.gamepad=pad.isChecked();
                try{if(game==null)GameData.saveGeneral(this,v);else GameData.saveConfig(this,game,v);}catch(Exception e){toast(e.getMessage());return;}
                render();toast("Configuração aplicada na próxima execução.");
            }).setNegativeButton("Cancelar",null).show();
    }
    private void showManagedFolder(){
        if(!RenPyGames.hasStorageAccess(this)){requestStorageAccess();return;}
        try{
            java.io.File root=ForjaFolders.ensure(this);
            String path=root.getAbsolutePath();
            new AlertDialog.Builder(this).setTitle("Pasta do Forja")
                .setMessage(path+"\n\nColoque os jogos nas pastas de cada sistema. Ative a visualização de arquivos ocultos no gerenciador. A pasta .nomedia evita a indexação normal pela galeria.")
                .setPositiveButton("Copiar caminho",(d,w)->((android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("Pasta do Forja",path)))
                .setNeutralButton("Atualizar biblioteca",(d,w)->scanManaged(null,true))
                .setNegativeButton("Fechar",null).show();
        }catch(Exception e){new AlertDialog.Builder(this).setMessage(e.getMessage()).setPositiveButton("OK",null).show();}
    }
    private void scanMenu(){
        if(scanning){toast("Busca em andamento.");return;}
        new AlertDialog.Builder(this).setTitle("Buscar jogos").setItems(new String[]{"Buscar na pasta .Forja","Buscar em outras pastas"},(d,w)->{if(w==0)scanManaged(system,true);else pickScan();}).show();
    }
    private void scanManaged(String target,boolean report){
        if(scanning){if(report)toast("Busca em andamento.");return;}
        if(!RenPyGames.hasStorageAccess(this)){if(report)requestStorageAccess();return;}
        scanning=true;importStatus="Buscando jogos em .Forja...";render();
        new Thread(()->{
            try{
                ForjaFolders.Result result=ForjaFolders.scan(this,target);
                runOnUiThread(()->{
                    if(isFinishing()||isDestroyed())return;
                    int n=0;for(Game g:result.games)if(add(g))n++;
                    save();scanning=false;render();
                    if(report)new AlertDialog.Builder(this).setTitle("Biblioteca atualizada").setMessage(n+" novo(s) jogo(s). "+result.checked+" itens examinados."+(result.errors>0?" Pastas inacessíveis: "+result.errors+".":"")+(result.limited?" Limite de busca atingido.":"")).setPositiveButton("OK",null).show();
                });
            }catch(Exception e){runOnUiThread(()->{if(isFinishing()||isDestroyed())return;scanning=false;render();new AlertDialog.Builder(this).setTitle("Pasta .Forja").setMessage(e.getMessage()).setPositiveButton("OK",null).show();});}
        },"forja-library").start();
    }
    @Override public void onRequestPermissionsResult(int requestCode,String[] permissions,int[] results){
        super.onRequestPermissionsResult(requestCode,permissions,results);
        if(requestCode==91&&!managedScanned&&RenPyGames.hasStorageAccess(this)){managedScanned=true;scanManaged(null,false);}
    }
    private void importMenu(){if(scanning){toast("Busca em andamento.");return;}new AlertDialog.Builder(this).setTitle("Adicionar jogo").setItems("Visual Novel".equals(system)?new String[]{"Selecionar pasta do jogo"}:new String[]{"Selecionar arquivo","Selecionar pasta do jogo"},(d,w)->{pendingSystem=system;boolean file=w==0&&!"Visual Novel".equals(system);Intent i=new Intent(file?Intent.ACTION_OPEN_DOCUMENT:Intent.ACTION_OPEN_DOCUMENT_TREE);if(file){i.setType("*/*");i.addCategory(Intent.CATEGORY_OPENABLE);}i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);startActivityForResult(i,file?FILE:FOLDER);}).show();}
    private void pickScan(){if(scanning){toast("Busca em andamento.");return;}pendingSystem=system;Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);startActivityForResult(i,TREE);}
    private String displayName(Uri uri){try(Cursor c=getContentResolver().query(uri,new String[]{OpenableColumns.DISPLAY_NAME},null,null,null)){if(c!=null&&c.moveToFirst()&&c.getString(0)!=null)return c.getString(0);}catch(Exception ignored){}String s=uri.getLastPathSegment();return s==null?"Jogo":s.substring(Math.max(s.lastIndexOf('/'),s.lastIndexOf(':'))+1);}
    @Override protected void onActivityResult(int req,int result,Intent data){super.onActivityResult(req,result,data);if(result!=RESULT_OK||data==null||data.getData()==null)return;Uri u=data.getData();if(req==BUTTONS){importButtons(u);return;}try{getContentResolver().takePersistableUriPermission(u,Intent.FLAG_GRANT_READ_URI_PERMISSION);}catch(Exception e){toast("Não foi possível manter acesso ao item.");return;}
        final String target=pendingSystem;
        if(req==FILE||req==FOLDER){if(target==null)return;Uri doc=req==FOLDER?android.provider.DocumentsContract.buildDocumentUriUsingTree(u,android.provider.DocumentsContract.getTreeDocumentId(u)):u;boolean added=add(new Game(displayName(doc),target,doc.toString()));save();render();toast(added?"Jogo adicionado":"Jogo já cadastrado");}
        else if(req==TREE){scanning=true;importStatus="Buscando jogos...";render();new Thread(()->{GameScanner scan=new GameScanner(getContentResolver(),u);try{scan.scan();}catch(Exception e){scan.errors++;}runOnUiThread(()->{if(isFinishing()||isDestroyed())return;int n=0;for(Game g:scan.found)if((target==null||target.equals(g.system))&&add(g))n++;save();scanning=false;render();new AlertDialog.Builder(this).setTitle("Busca concluída").setMessage(n+" novo(s) jogo(s). "+scan.examined+" itens analisados."+(scan.errors>0?" Pastas inacessíveis: "+scan.errors+".":"")+(scan.limited?" Limite de busca atingido. Selecione uma pasta menor.":"")+"\nFormatos ambíguos devem ser adicionados manualmente.").setPositiveButton("OK",null).show();});}).start();}
    }
    @Override public void onBackPressed(){if(system!=null){system=null;filter="";render();}else super.onBackPressed();}
}
