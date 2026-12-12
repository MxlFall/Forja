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
    private static final int FILE=10,TREE=11,FOLDER=12,BUTTONS=13,COVER=15,TRANSLATION_EXPORT=16,TRANSLATION_IMPORT=17;
    private final int bg=Color.rgb(17,17,17),panel=Color.rgb(35,35,35),gold=Color.rgb(212,182,108),fg=Color.rgb(232,227,216);
    private LinearLayout root,body;
    private final ArrayList<Game> games=new ArrayList<>();
    private final HashSet<String> expanded=new HashSet<>();
    private String family=null,system=null,pendingSystem=null,filter="";
    private boolean globalSearch=false;
    private boolean inlineSearch=false;
    private View optionsAnchor;
    private int libraryTab=ForjaLibraryChrome.HOME;
    private static final String LIBRARY_KEY="games_rebuild_v1";
    private ForjaLibraryView viewOptions;
    private Set<String> hiddenPlatforms=Collections.emptySet();
    private String sectionPage="";
    private final ArrayDeque<String> sectionBack=new ArrayDeque<>();
    private int filePage=0;
    private int gamePage=0;
    private String gamePageSection="";
    private GridView continuousGrid;
    private String continuousKey="",savedScrollKey="";
    private int savedScrollPosition=0;
    private String fileQuery="";
    private int fileFilter=0;
    private static final String[] FILE_FILTERS={"Todos","Pastas","Arquivos","Compactados"};
    private static final int FILE_PAGE_SIZE=120;
    private String settingsConsole;
    private Game settingsGame;
    private java.io.File fileFolder;
    private int sectionGeneration;
    private boolean profileBusy;
    private Game pendingCover,pendingTranslation,pendingExtraction;
    private boolean extractionLaunched,extractionQuick;
    private AlertDialog translationPanel;
    private TextView translationStatus,translationToggle;
    private boolean translationBusy,studioAfterExtract,catalogOnly;
    private String exportMode=ForjaTranslationStudio.REVIEW;
    private static final String TRANSLATION_COMMAND="Traduza conforme as instruções contidas no ZIP e devolva o arquivo traduzido, pronto para importar no Forja.";
    private final java.util.concurrent.ThreadPoolExecutor coverWorker=new java.util.concurrent.ThreadPoolExecutor(1,1,0L,java.util.concurrent.TimeUnit.MILLISECONDS,new java.util.concurrent.ArrayBlockingQueue<Runnable>(32));
    private final HashSet<String> coverAttempts=new HashSet<>();
    private final android.util.LruCache<String,android.graphics.Bitmap> artworkCache=new android.util.LruCache<String,android.graphics.Bitmap>(8*1024*1024){@Override protected int sizeOf(String key,android.graphics.Bitmap value){return value.getByteCount();}};
    private boolean scanning=false;
    private long launchStarted=0;
    private TextView importProgress;
    private boolean launchedEngine=false;
    private boolean bundledArtChecked=false;
    private String importStatus="";
    private String versionLabel(){try{String version=getPackageManager().getPackageInfo(getPackageName(),0).versionName;return "v"+(version==null?"?":version)+(getPackageName().endsWith(".lab")?" LAB":"");}catch(Exception e){return "versão indisponível";}}
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    @Override public void onCreate(Bundle state){super.onCreate(state);viewOptions=new ForjaLibraryView(getSharedPreferences("forja.library.view",MODE_PRIVATE));hiddenPlatforms=viewOptions.hidden();load();if(state!=null){libraryTab=Math.max(0,Math.min(4,state.getInt("libraryTab",0)));system=state.getString("system");family=state.getString("family");pendingSystem=state.getString("pending");filter=state.getString("filter","");globalSearch=state.getBoolean("globalSearch");String translationUri=state.getString("translationUri");if(translationUri!=null)for(Game g:games)if(g.uri.equals(translationUri)&&PcGameValidator.pc(g.system))pendingTranslation=g;String extractUri=state.getString("extractUri");if(extractUri!=null)for(Game g:games)if(g.uri.equals(extractUri)&&PcGameValidator.pc(g.system))pendingExtraction=g;extractionLaunched=state.getBoolean("extractionLaunched");extractionQuick=state.getBoolean("extractionQuick");studioAfterExtract=state.getBoolean("studioAfterExtract");catalogOnly=state.getBoolean("catalogOnly");exportMode=state.getString("exportMode",ForjaTranslationStudio.REVIEW);String cover=state.getString("coverUri");String coverSystem=state.getString("coverSystem");if(cover!=null)for(Game g:games)if(g.uri.equals(cover)&&g.system.equals(coverSystem))pendingCover=g;if(family==null&&system!=null&&libraryTab==ForjaLibraryChrome.HOME)family=familyFor(system);} render();}
    @Override protected void onSaveInstanceState(Bundle state){super.onSaveInstanceState(state);state.putInt("libraryTab",libraryTab);state.putString("system",system);state.putString("family",family);state.putString("pending",pendingSystem);state.putString("filter",filter);state.putBoolean("globalSearch",globalSearch);if(pendingTranslation!=null)state.putString("translationUri",pendingTranslation.uri);if(pendingExtraction!=null)state.putString("extractUri",pendingExtraction.uri);state.putBoolean("extractionLaunched",extractionLaunched);state.putBoolean("extractionQuick",extractionQuick);state.putBoolean("studioAfterExtract",studioAfterExtract);state.putBoolean("catalogOnly",catalogOnly);state.putString("exportMode",exportMode);if(pendingCover!=null){state.putString("coverUri",pendingCover.uri);state.putString("coverSystem",pendingCover.system);}}
    private void load(){try{JSONArray a=new JSONArray(getPreferences(0).getString(LIBRARY_KEY,"[]"));for(int i=0;i<a.length();i++)games.add(Game.read(a.getJSONObject(i)));}catch(Exception ignored){}expanded.addAll(getPreferences(0).getStringSet("expanded",Collections.emptySet()));}
    private void save(){try{JSONArray a=new JSONArray();for(Game g:games)a.put(g.json());getPreferences(0).edit().putString(LIBRARY_KEY,a.toString()).putStringSet("expanded",new HashSet<>(expanded)).apply();}catch(Exception e){toast("Não foi possível salvar a biblioteca.");}}
    private boolean add(Game g){for(Game old:games)if(ForjaFolders.identity(old.uri).equals(ForjaFolders.identity(g.uri))&&old.system.equals(g.system))return false;games.add(g);queueAutoCover(g);return true;}
    private void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
    private LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    private TextView text(String s,int sp,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(sp);t.setTextColor(color);t.setGravity(Gravity.CENTER_VERTICAL);return t;}
    private TextView action(String label,Runnable fn){TextView t=text(label,14,gold);t.setGravity(Gravity.CENTER);t.setPadding(dp(12),dp(10),dp(12),dp(10));t.setMinHeight(dp(44));t.setOnClickListener(v->fn.run());return t;}
    private void line(LinearLayout l){View v=new View(this);v.setBackgroundColor(0xff54482e);l.addView(v,new LinearLayout.LayoutParams(-1,dp(1)));}
    private LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    private boolean nestedLibrary(){return family!=null||system!=null||globalSearch;}
    private void selectTab(int tab){if(scanning){toast("Operação em andamento.");return;}gamePage=0;sectionPage="";sectionBack.clear();sectionGeneration++;libraryTab=tab;family=null;system=null;globalSearch=false;inlineSearch=false;filter="";render();}
    private void selectConsole(String name){if(scanning){toast("Operação em andamento.");return;}gamePage=0;sectionBack.clear();sectionPage="";system=name;filter="";globalSearch=false;inlineSearch=false;render();}
    private void render(){
        if(continuousGrid!=null){
            savedScrollKey=continuousKey;savedScrollPosition=continuousGrid.getFirstVisiblePosition();continuousGrid=null;
        }
        if(!sectionPage.isEmpty()){renderSection();return;}
        root=column();root.setBackgroundColor(bg);setContentView(root);
        ForjaLibraryChrome chrome=new ForjaLibraryChrome(this);
        root.addView(chrome.header(nestedLibrary(),()->selectTab(ForjaLibraryChrome.HOME),nestedLibrary()?this::goBack:this::chooseImportSystem,()->searchDialog(system==null),this::options));
        optionsAnchor=chrome.optionsAnchor;
        if(nestedLibrary()){
            String label=globalSearch?"Resultados da pesquisa":system!=null?system+" ("+count(system)+")":displayFamily(family)+" ("+familyCount(family)+")";
            root.addView(chrome.section(label,globalSearch?null:system!=null?this::importMenu:this::chooseImportSystem));
        }
        root.addView(chrome.tabs(libraryTab,this::selectTab));
        if(inlineSearch)renderInlineSearch();
        if(scanning){ProgressBar p=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);p.setIndeterminate(true);root.addView(p,new LinearLayout.LayoutParams(-1,dp(4)));importProgress=text(importStatus,12,fg);importProgress.setPadding(dp(12),dp(6),dp(12),dp(6));root.addView(importProgress);}else importProgress=null;
        boolean gameLibrary=globalSearch||system!=null||family==null&&libraryTab>=ForjaLibraryChrome.ALL;
        body=column();body.setPadding(dp(8),dp(8),dp(8),dp(8));
        if(gameLibrary&&viewOptions.loadMode()==0){
            root.addView(body,new LinearLayout.LayoutParams(-1,0,1));
        }else{
            ScrollView sc=new ScrollView(this);sc.setFillViewport(true);sc.addView(body);root.addView(sc,new LinearLayout.LayoutParams(-1,0,1));
        }
        if(globalSearch||system!=null)library();else if(family!=null)familyGrid();else if(libraryTab==ForjaLibraryChrome.HOME)home();else if(libraryTab==ForjaLibraryChrome.CONSOLES)allConsoles();else library();
        root.addView(chrome.bottom(this::settings,this::profileInventory,this::openFiles));
    }
    private void allConsoles(){
        ArrayList<String> names=new ArrayList<>();for(String[] group:Systems.GROUPS)for(int i=1;i<group.length;i++)if(visiblePlatform(group[i]))names.add(group[i]);
        sortCategories(names,false);LinearLayout r=null;int n=0;
        for(String name:names){if(n%gridColumns()==0)r=gridRow();addCell(r,platformTile(name,familyFor(name),()->selectConsole(name)));n++;}
        if(n%gridColumns()!=0)fillGrid(r,n%gridColumns());
    }
    private void openSection(String page){if(!page.equals(sectionPage)){sectionBack.push(sectionPage);sectionPage=page;}render();}
    private String profileFilter;
    private void profileInventory(){profileFilter=null;openSection("profiles");}
    private void consoleProfiles(){
        if("Visual Novel".equals(settingsConsole)){profileFilter="Visual Novel";openSection("profiles");return;}
        if("RPG Maker".equals(settingsConsole)){
            String[] engines=Arrays.copyOfRange(PROFILE_SYSTEMS,1,PROFILE_SYSTEMS.length);
            new AlertDialog.Builder(this).setTitle("Perfis do motor").setItems(engines,(d,w)->{profileFilter=engines[w];openSection("profiles");}).setNegativeButton("Cancelar",null).show();
        }
    }
    private void openFiles(){if(!RenPyGames.hasStorageAccess(this)){requestStorageAccess();return;}fileFolder=null;filePage=0;fileQuery="";fileFilter=0;openSection("files");}
    private void closeSection(){
        if(scanning){toast("Operação em andamento.");return;}
        if("files".equals(sectionPage)&&fileFolder!=null)try{java.io.File base=ForjaFolders.root();if(!fileFolder.equals(base)){fileFolder=fileFolder.getParentFile();filePage=0;fileQuery="";render();return;}}catch(Exception ignored){}
        sectionPage=sectionBack.isEmpty()?"":sectionBack.pop();sectionGeneration++;render();
    }
    private boolean settingsSection(){return Arrays.asList("settings","consoleSettings","gameSettings","settingsGallery","settingsControls","settingsResources","settingsSystem","settingsPerformance").contains(sectionPage);}
    private ForjaLibraryDialogs libraryDialogs(){return new ForjaLibraryDialogs(this);}
    private void renderSection(){
        int generation=++sectionGeneration;
        String title="profiles".equals(sectionPage)?"Perfis":"files".equals(sectionPage)?"Arquivos":"consoleSettings".equals(sectionPage)?"Configurações do console":"gameSettings".equals(sectionPage)?"Configurações do jogo":"settingsGallery".equals(sectionPage)?"Galeria de jogos":"settingsControls".equals(sectionPage)?"Controles":"settingsResources".equals(sectionPage)?"Biblioteca e recursos":"settingsSystem".equals(sectionPage)?"Sistema":"settingsPerformance".equals(sectionPage)?"Desempenho":"Configurações";
        ForjaSectionPage p=new ForjaSectionPage(this,title,this::closeSection);
        if(settingsSection()){int scope="consoleSettings".equals(sectionPage)?1:"gameSettings".equals(sectionPage)?2:0;p.scopes(scope,scope==1?"Console: "+settingsConsole:scope==2&&settingsGame!=null?"Jogo: "+settingsGame.name:"Gerais",!games.isEmpty(),()->switchSettingsScope("settings"),this::chooseSettingsConsole,this::chooseSettingsGame);}
        switch(sectionPage){
            case "files":renderFiles(p,generation);break;
            case "profiles":renderProfiles(p,generation);break;
            case "consoleSettings":renderConsoleSettings(p);break;
            case "gameSettings":renderGameSettings(p,settingsGame);break;
            case "settingsGallery":renderGallerySettings(p);break;
            case "settingsControls":renderControlSettings(p);break;
            case "settingsResources":renderResourceSettings(p);break;
            case "settingsSystem":renderSystemSettings(p);break;
            case "settingsPerformance":renderPerformanceSettings(p);break;
            default:renderGeneralSettings(p);
        }
    }
    private boolean currentSection(int generation){return generation==sectionGeneration&&!isFinishing()&&!isDestroyed();}
    private void renderFiles(ForjaSectionPage p,int generation){
        final java.io.File requested=fileFolder;
        final int requestedPage=filePage,mode=fileFilter;
        final String query=fileQuery.toLowerCase(Locale.ROOT);
        p.note("Documents/.Forja · arquivos locais");
        p.row("Visualização",ForjaLibraryView.MODES[fileViewMode()],()->{ForjaLibraryDialogs ui=libraryDialogs();ui.show(ui.builder("Visualização dos arquivos").setSingleChoiceItems(ForjaLibraryView.MODES,fileViewMode(),(d,w)->{getPreferences(0).edit().putInt("files.view",w).apply();d.dismiss();render();}).setNegativeButton("Cancelar",null));});
        importProgress=null;
        if(scanning){
            ProgressBar progress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
            progress.setIndeterminate(true);p.body.addView(progress,new LinearLayout.LayoutParams(-1,dp(4)));
            importProgress=p.text(importStatus,12,fg);p.body.addView(importProgress);
            p.note("Aguarde a conclusão da operação de importação.");
            return;
        }
        p.row("Pesquisar nesta pasta",fileQuery.isEmpty()?"Por nome de arquivo ou pasta":fileQuery,()->{
            EditText input=new EditText(this);input.setSingleLine(true);input.setText(fileQuery);
            new AlertDialog.Builder(this).setTitle("Pesquisar nesta pasta").setView(input)
                .setPositiveButton("Pesquisar",(d,w)->{fileQuery=input.getText().toString().trim();filePage=0;render();})
                .setNeutralButton("Limpar",(d,w)->{fileQuery="";filePage=0;render();}).setNegativeButton("Cancelar",null).show();
        });
        p.row("Filtrar",FILE_FILTERS[mode],()->new AlertDialog.Builder(this).setTitle("Exibir")
            .setSingleChoiceItems(FILE_FILTERS,mode,(d,w)->{d.dismiss();fileFilter=w;filePage=0;render();}).setNegativeButton("Cancelar",null).show());
        p.row("Atualizar",null,this::render);
        new Thread(()->{
            try{
                java.io.File base=ForjaFolders.ensure(this).getCanonicalFile(),folder=requested==null?base:requested.getCanonicalFile();
                if(requested!=null&&!requested.getAbsolutePath().equals(folder.getPath()))throw new java.io.IOException("Atalho não permitido.");
                if(!folder.equals(base)&&!folder.getPath().startsWith(base.getPath()+java.io.File.separator))throw new java.io.IOException("Pasta fora do Forja.");
                java.io.File[] all=folder.listFiles();if(all==null)throw new java.io.IOException("Pasta inacessível.");
                java.util.Arrays.sort(all,Comparator.comparing((java.io.File f)->!f.isDirectory()).thenComparing(java.io.File::getName,String.CASE_INSENSITIVE_ORDER));
                ArrayList<java.io.File> safe=new ArrayList<>();int matches=0,unsafe=0;
                for(java.io.File f:all){
                    if(!f.getAbsolutePath().equals(f.getCanonicalPath())||(!f.isDirectory()&&!f.isFile())){unsafe++;continue;}
                    if(!query.isEmpty()&&!f.getName().toLowerCase(Locale.ROOT).contains(query))continue;
                    if(mode==1&&!f.isDirectory()||mode==2&&!f.isFile()||mode==3&&(!f.isFile()||!Arrays.asList("zip","7z","rar","tar","gz").contains(ForjaImport.ext(f.getName()))))continue;
                    matches++;if(safe.size()<2000)safe.add(f);
                }
                final int totalMatches=matches,skipped=unsafe;
                boolean canImport=false;
                try{String context=ForjaFolders.browserSystem(folder);canImport=PcGameValidator.pc(context);}catch(Exception ignored){}
                final boolean importFolder=canImport;
                runOnUiThread(()->{if(!currentSection(generation))return;fileFolder=folder;fileBreadcrumbs(p,base,folder);
                    p.row("Copiar caminho",null,()->copyPath(folder));if(!folder.equals(base))p.row("Subir um nível",null,this::closeSection);
                    if(importFolder)p.row("Adicionar pasta como jogo","Verificar arquivos-base sem executar",()->importBrowserSource(folder));
                    int pages=Math.max(1,(safe.size()+FILE_PAGE_SIZE-1)/FILE_PAGE_SIZE);filePage=Math.min(requestedPage,pages-1);int start=filePage*FILE_PAGE_SIZE,end=Math.min(safe.size(),start+FILE_PAGE_SIZE);
                    p.note(totalMatches+" resultado(s) • página "+(filePage+1)+" / "+pages);
                    if(filePage>0)p.row("Página anterior",null,()->{filePage--;render();});
                    renderFileEntries(p,safe,start,end);
                    if(filePage+1<pages)p.row("Próxima página",null,()->{filePage++;render();});
                    if(safe.isEmpty())p.note("Nenhum resultado.");
                    if(totalMatches>2000)p.note("Exibição limitada aos primeiros 2.000 resultados. Refine a pesquisa.");
                    if(skipped>0)p.note(skipped+" entrada(s) insegura(s) ignorada(s).");
                });
            }catch(Exception e){runOnUiThread(()->{if(currentSection(generation))p.note("Não foi possível abrir a pasta: "+e.getMessage());});}
        },"forja-files-view").start();
    }
    private int fileViewMode(){return Math.max(0,Math.min(5,getPreferences(0).getInt("files.view",4)));}
    private void fileBreadcrumbs(ForjaSectionPage p,java.io.File base,java.io.File folder){
        HorizontalScrollView scroll=new HorizontalScrollView(this);scroll.setHorizontalScrollBarEnabled(false);LinearLayout crumbs=row();crumbs.setPadding(dp(8),0,dp(8),0);scroll.addView(crumbs);ArrayList<java.io.File> chain=new ArrayList<>();
        for(java.io.File cur=folder;cur!=null;cur=cur.getParentFile()){chain.add(cur);if(cur.equals(base))break;}
        Collections.reverse(chain);for(java.io.File f:chain){TextView c=text(f.equals(base)?".Forja":f.getName(),12,gold);c.setPadding(dp(6),dp(8),dp(6),dp(8));c.setOnClickListener(v->{fileFolder=f;filePage=0;fileQuery="";render();});crumbs.addView(c);if(!f.equals(folder))crumbs.addView(text("›",12,ForjaVisual.MUTED));}p.body.addView(scroll,new LinearLayout.LayoutParams(-1,-2));scroll.post(()->scroll.fullScroll(View.FOCUS_RIGHT));
    }
    private void renderFileEntries(ForjaSectionPage p,ArrayList<java.io.File> files,int start,int end){
        int mode=fileViewMode();boolean grid=mode>=3;int size=mode%3,minimum=new int[]{65,84,130}[size];int cols=grid?Math.max(1,Math.min(8,(getResources().getConfiguration().screenWidthDp-12)/(minimum+8))):1;
        LinearLayout container=column();container.setPadding(dp(6),dp(4),dp(6),dp(4));p.body.addView(container);LinearLayout r=null;
        for(int i=start;i<end;i++){
            java.io.File f=files.get(i);if((i-start)%cols==0){r=row();r.setGravity(Gravity.TOP);container.addView(r);}
            boolean directory=f.isDirectory();LinearLayout cell=grid?column():row();cell.setGravity(grid?Gravity.TOP|Gravity.CENTER_HORIZONTAL:Gravity.CENTER_VERTICAL);cell.setPadding(dp(6),dp(8),dp(6),dp(8));cell.setBackground(ForjaVisual.press(this,grid?0xff232323:ForjaVisual.BG,grid?9:0,0));
            int iconSize=grid?new int[]{34,46,64}[size]:new int[]{26,33,40}[size];cell.addView(ForjaVisual.icon(this,directory?"folder":"info",gold),new LinearLayout.LayoutParams(dp(iconSize),dp(iconSize)));
            LinearLayout labels=column();labels.setPadding(dp(grid?0:10),dp(grid?4:0),0,0);TextView name=text(f.getName(),grid?12:14,fg);name.setGravity(grid?Gravity.CENTER:Gravity.START);name.setMaxLines(grid?2:3);name.setEllipsize(android.text.TextUtils.TruncateAt.END);labels.addView(name,new LinearLayout.LayoutParams(-1,-2));
            if(!grid){TextView sub=text(directory?"Pasta":android.text.format.Formatter.formatFileSize(this,f.length()),11,ForjaVisual.MUTED);labels.addView(sub);}
            cell.addView(labels,grid?new LinearLayout.LayoutParams(-1,-2):new LinearLayout.LayoutParams(0,-2,1));cell.setMinimumHeight(dp(grid?new int[]{78,94,120}[size]:new int[]{43,56,72}[size]));cell.setContentDescription(f.getName());cell.setFocusable(true);cell.setOnClickListener(v->{if(directory){fileFolder=f;filePage=0;fileQuery="";render();}else showFile(f);});
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.setMargins(dp(grid?4:0),dp(3),dp(grid?4:0),dp(3));r.addView(cell,lp);
        }
        if(r!=null)for(int i=(end-start)%cols;i>0&&i<cols;i++)r.addView(new View(this),new LinearLayout.LayoutParams(0,1,1));
    }
    private void importBrowserSource(java.io.File f){
        if(scanning){toast("Importação em andamento.");return;}
        try{
            java.io.File checked=ForjaFolders.browserSource(f);String target=ForjaFolders.browserSystem(checked);
            Uri uri=Uri.parse(ForjaFolders.uri(checked,ForjaFolders.root()));
            if(checked.isDirectory())validateAndAddPc(uri,target);
            else inspectFile(uri,checked.getName(),target,checked);
        }catch(Exception e){importError(e.getMessage());}
    }
    private void copyPath(java.io.File f){((android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("Forja",f.getAbsolutePath()));toast("Caminho copiado.");}
    private void showFile(java.io.File f){
        ForjaLibraryDialogs ui=libraryDialogs();LinearLayout properties=ui.column();ui.property(properties,"Nome",f.getName());ui.property(properties,"Caminho",f.getAbsolutePath());ui.property(properties,"Tamanho",android.text.format.Formatter.formatFileSize(this,f.length()));AlertDialog.Builder dialog=ui.builder("Propriedades").setView(ui.scroll(properties)).setNegativeButton("Fechar",null).setNeutralButton("Copiar caminho",(d,w)->copyPath(f));
        try{
            ForjaFolders.browserSource(f);
            String ext=ForjaImport.ext(f.getName());
            if(Systems.classify(f.getName())!=null||Arrays.asList("zip","7z","rar","iso","chd","pbp","bin","img","m3u","rom").contains(ext))
                dialog.setPositiveButton("Adicionar jogo",(d,w)->importBrowserSource(f));
        }catch(Exception ignored){}
        ui.show(dialog);
    }
    private interface ProfileWork {void run(ForjaProfileStore store)throws Exception;}
    private interface NameWork {void run(String name);}
    private void profileOperation(ProfileWork work){
        if(profileBusy){toast("Operação em andamento.");return;}profileBusy=true;
        new Thread(()->{try{work.run(new ForjaProfileStore(this));runOnUiThread(()->{profileBusy=false;if(!isFinishing()&&!isDestroyed()){toast("Configuração salva.");if(!sectionPage.isEmpty())render();}});}
            catch(Exception e){runOnUiThread(()->{profileBusy=false;if(!isFinishing()&&!isDestroyed())toast(e.getMessage());});}},"forja-profile-operation").start();
    }
    private void profileName(String title,String initial,NameWork work){EditText name=new EditText(this);name.setSingleLine();name.setText(initial);new AlertDialog.Builder(this).setTitle(title).setView(name).setNegativeButton("Cancelar",null).setPositiveButton("Salvar",(d,w)->{String n=name.getText().toString().trim();if(n.isEmpty()){toast("Informe o nome.");return;}work.run(n);}).show();}
    private void renderProfiles(ForjaSectionPage p,int generation){
        final String filter=profileFilter;
        if(filter!=null)p.note("Motor • "+filter);
        p.row("Criar perfil","Sem iniciar um jogo",()->{if(filter==null)createProfileDraft();else createScopedProfile(filter);});
        if(filter!=null)p.row("Todos os perfis",null,()->{profileFilter=null;render();});
        new Thread(()->{try{
            ForjaProfileStore.Snapshot state=new ForjaProfileStore(this).snapshot();
            runOnUiThread(()->{if(!currentSection(generation))return;
                p.heading("Perfil universal");
                ForjaProfileRules.Profile selected=state.profiles.get(state.universalId);
                p.row(selected==null?"Nenhum perfil universal":selected.name,state.universalActive?"Ativo • prioridade sobre os demais":"Inativo",()->chooseUniversal(state));
                if(selected!=null)p.row(state.universalActive?"Desativar":"Ativar",null,()->profileOperation(store->store.setUniversalActive(!state.universalActive)));
                p.note("A ativação não remove perfis nem vínculos individuais.");
                List<String> scopes=new ArrayList<>();if(filter!=null)scopes.add(filter);else{scopes.add(null);Collections.addAll(scopes,PROFILE_SYSTEMS);}
                boolean found=false;
                for(String scope:scopes){
                    List<ForjaProfileRules.Profile> list=new ArrayList<>(state.list(scope));
                    if(list.isEmpty())continue;
                    found=true;list.sort(Comparator.comparing((ForjaProfileRules.Profile x)->x.name,String.CASE_INSENSITIVE_ORDER).thenComparing(x->x.id));
                    p.heading(scope==null?"Universais":scope);
                    for(ForjaProfileRules.Profile profile:list){
                        int linked=0;for(String id:state.links.values())if(profile.id.equals(id))linked++;
                        String subtitle=profile.universal()?(profile.id.equals(state.universalId)?"Selecionado":"Universal"):linked+" jogo(s) vinculado(s)";
                        p.row(profile.name,subtitle,()->profileActions(profile));
                    }
                }
                if(!found)p.note("Nenhum perfil salvo neste escopo.");
            });
        }catch(Exception e){runOnUiThread(()->{if(currentSection(generation))p.note("Não foi possível ler os perfis: "+e.getMessage());});}},"forja-profile-index").start();
    }
    private void createScopedProfile(String scope){
        profileName("Nome do perfil","",name->ForjaProfileDraft.open(this,name,scope,Collections.emptyMap(),values->profileOperation(s->s.createDraft(name,scope,values))));
    }
    private void chooseUniversal(ForjaProfileStore.Snapshot state){ArrayList<ForjaProfileRules.Profile> list=new ArrayList<>();for(ForjaProfileRules.Profile p:state.profiles.values())if(p.universal())list.add(p);if(list.isEmpty()){toast("Nenhum perfil universal salvo.");return;}String[] names=new String[list.size()+1];names[0]="Nenhum";for(int i=0;i<list.size();i++)names[i+1]=list.get(i).name;new AlertDialog.Builder(this).setTitle("Perfil universal").setItems(names,(d,w)->profileOperation(s->s.selectUniversal(w==0?null:list.get(w-1).id))).setNegativeButton("Cancelar",null).show();}
    private static final String[] PROFILE_SYSTEMS={"Visual Novel","RPG Maker XP","RPG Maker VX","RPG Maker VX Ace","RPG Maker MV","RPG Maker MZ"};
    private void createProfileDraft(){
        String[] choices=new String[PROFILE_SYSTEMS.length+1];choices[0]="Universal";System.arraycopy(PROFILE_SYSTEMS,0,choices,1,PROFILE_SYSTEMS.length);
        new AlertDialog.Builder(this).setTitle("Escopo do perfil").setItems(choices,(d,w)->{String scope=w==0?null:PROFILE_SYSTEMS[w-1];createScopedProfile(scope);}).setNegativeButton("Cancelar",null).show();
    }
    private void editDefaultsDraft(String scope){
        if(profileBusy){toast("Operação em andamento.");return;}profileBusy=true;int generation=sectionGeneration;
        new Thread(()->{try{ForjaProfileStore.Snapshot state=new ForjaProfileStore(this).snapshot();Map<String,String> raw=scope==null?state.general:state.systems.get(scope);Map<String,String> expected=new LinkedHashMap<>(raw==null?Collections.emptyMap():raw);runOnUiThread(()->{profileBusy=false;if(currentSection(generation))ForjaProfileDraft.open(this,scope==null?"Controles gerais":scope,scope,expected,draft->profileOperation(s->s.saveDefaultsDraft(scope,expected,draft)));});}catch(Exception e){runOnUiThread(()->{profileBusy=false;if(!isFinishing()&&!isDestroyed())toast(e.getMessage());});}},"forja-default-draft").start();
    }
    private void chooseConsoleDefaults(){if("RPG Maker".equals(settingsConsole)){String[] labels=Arrays.copyOfRange(PROFILE_SYSTEMS,1,PROFILE_SYSTEMS.length);new AlertDialog.Builder(this).setTitle("Motor RPG Maker").setItems(labels,(d,w)->editDefaultsDraft(labels[w])).setNegativeButton("Cancelar",null).show();}else if("Visual Novel".equals(settingsConsole))editDefaultsDraft(settingsConsole);}
    private void profileActions(ForjaProfileRules.Profile p){
        new AlertDialog.Builder(this).setTitle(p.name).setItems(new String[]{"Editar preferências e layout","Renomear","Duplicar","Excluir"},(d,w)->{
            if(w==0)ForjaProfileDraft.open(this,p.name,p.system,p.settings,values->profileOperation(s->s.saveDraft(p.id,p.settings,values)));
            if(w==1)profileName("Renomear perfil",p.name,n->profileOperation(s->s.rename(p.id,n)));
            if(w==2)profileName("Duplicar perfil",p.name+" (cópia)",n->profileOperation(s->s.duplicate(p.id,n)));
            if(w==3)new AlertDialog.Builder(this).setTitle("Excluir perfil?").setMessage("O perfil e seus vínculos serão removidos. Os saves e arquivos dos jogos não serão alterados.").setNegativeButton("Cancelar",null).setPositiveButton("Excluir",(x,y)->profileOperation(s->s.delete(p.id,true))).show();
        }).setNegativeButton("Fechar",null).show();
    }
    private void switchSettingsScope(String page){
        if(scanning){toast("Operação em andamento.");return;}
        if(!settingsSection()){openSection(page);return;}
        // A scope change replaces the current settings branch, not the library back stack.
        while(!sectionBack.isEmpty()&&Arrays.asList("settings","consoleSettings","gameSettings","settingsGallery","settingsControls","settingsResources","settingsSystem","settingsPerformance").contains(sectionBack.peek()))sectionBack.pop();
        sectionPage=page;render();
    }
    private void renderGeneralSettings(ForjaSectionPage p){
        p.heading("Interface");
        p.row("Galeria de jogos","Visualização e carregamento da biblioteca",()->openSection("settingsGallery"));
        p.heading("Emulação");
        p.row("Desempenho","Predefinições e ajustes por motor",()->openSection("settingsPerformance"));
        p.row("Controles","Layout, mapeamentos, combos e teclado",()->openSection("settingsControls"));
        p.row("Sistema","Motores instalados e diagnóstico",()->openSection("settingsSystem"));
        p.heading("Biblioteca e recursos");
        p.row("Biblioteca e importação","Gerenciar arquivos e localização dos jogos",()->openSection("settingsResources"));
        p.row("Gerenciar arquivos","Documents/.Forja",this::openFiles);
        p.heading("Outros");
        p.row("Sobre","Forja "+versionLabel()+" · Gratuito, sem anúncios e sem compras",()->libraryDialogs().show(libraryDialogs().builder("Sobre o Forja").setMessage("Reconstrução nativa do aplicativo. Motores são habilitados conforme sua integração.").setPositiveButton("Fechar",null)));
    }
    private void renderGallerySettings(ForjaSectionPage p){
        p.heading("Biblioteca");p.row("Carregamento de jogos",ForjaLibraryView.LOAD_MODES[viewOptions.loadMode()],this::chooseLibraryLoadMode);
        if(viewOptions.loadMode()==2)p.row("Jogos por página",Integer.toString(viewOptions.pageSize()),this::chooseLibraryPageSize);
        p.note("Os seis modos de exibição e a ordenação são memorizados separadamente em cada tela da biblioteca.");
    }
    private void renderControlSettings(ForjaSectionPage p){
        p.heading("Personalização");p.row("Configurações gerais dos controles","Layout, aparência, mapeamentos, combos e teclado",()->editDefaultsDraft(null));p.row("Perfis de controle","Criar, duplicar, vincular e aplicar perfis",this::profileInventory);
        p.note("Use Console ou Jogo para ajustar o escopo. O perfil universal tem prioridade enquanto ativo.");
    }
    private void renderResourceSettings(ForjaSectionPage p){
        p.heading("Biblioteca");p.row("Autorizar acesso aos arquivos",null,this::requestStorageAccess);p.row("Pasta do Forja","Documents/.Forja",this::openFiles);
        p.note("Para importar ou atualizar jogos, utilize a biblioteca. Os arquivos originais são preservados ao copiar.");
    }
    private void renderPerformanceSettings(ForjaSectionPage p){
        p.heading("Visual Novel");p.row("Ren’Py 7 / 8","Desempenho e animações",()->editRenPyConfig(null));
        p.heading("RPG Maker");p.row("XP / VX / VX Ace","Desempenho",()->RpgClassicPerformance.editGeneral(this));p.row("MV / MZ","Desempenho",()->RpgModernPerformance.editGeneral(this));
    }
    private void renderSystemSettings(ForjaSectionPage p){
        p.heading("Motores");p.row("Visual Novel","Ren’Py 8.5"+(legacyAvailable()?" e 7.8.7":""),()->{settingsConsole="Visual Novel";switchSettingsScope("consoleSettings");});
        p.row("RPG Maker","XP / VX / VX Ace / MV / MZ",()->{settingsConsole="RPG Maker";switchSettingsScope("consoleSettings");});
        p.heading("Ferramentas avançadas");p.row("Diagnóstico Ren’Py",null,this::chooseDiagnostic);p.row("Testar Ren’Py 8.5",null,()->selfTest(false));if(legacyAvailable())p.row("Testar Ren’Py 7.8.7",null,()->selfTest(true));
    }
    private void chooseLibraryLoadMode(){
        new AlertDialog.Builder(this).setTitle("Carregamento de jogos")
            .setSingleChoiceItems(ForjaLibraryView.LOAD_MODES,viewOptions.loadMode(),(d,w)->{
                d.dismiss();
                if(w==1)new AlertDialog.Builder(this).setTitle("Carregamento completo").setMessage("Pode consumir mais memória e demorar em bibliotecas grandes. O modo automático é recomendado.")
                    .setNegativeButton("Cancelar",null).setPositiveButton("Ativar",(x,y)->setLibraryLoadMode(w)).show();
                else setLibraryLoadMode(w);
            }).setNegativeButton("Cancelar",null).show();
    }
    private void setLibraryLoadMode(int mode){viewOptions.loadMode(mode);gamePage=0;savedScrollKey="";savedScrollPosition=0;render();}
    private void chooseLibraryPageSize(){
        int[] sizes=ForjaLibraryView.PAGE_SIZES;String[] labels=new String[sizes.length];int selected=0;
        for(int i=0;i<sizes.length;i++){labels[i]=sizes[i]+" jogos";if(sizes[i]==viewOptions.pageSize())selected=i;}
        new AlertDialog.Builder(this).setTitle("Jogos por página").setSingleChoiceItems(labels,selected,(d,w)->{d.dismiss();viewOptions.pageSize(sizes[w]);gamePage=0;render();}).setNegativeButton("Cancelar",null).show();
    }
    private void chooseSettingsConsole(){
        if(scanning)return;
        if("consoleSettings".equals(sectionPage)&&settingsConsole!=null){/* allow a new console selection */}
        ForjaLibraryDialogs ui=libraryDialogs();LinearLayout content=ui.column();EditText search=new EditText(this);search.setSingleLine();search.setTextSize(14);search.setHint("Pesquisar fabricante ou console");content.addView(search,new LinearLayout.LayoutParams(-1,dp(48)));
        LinearLayout entries=ui.column();ScrollView scroll=ui.scroll(entries);content.addView(scroll,new LinearLayout.LayoutParams(-1,Math.min(dp(compactLibrary()?150:360),getResources().getDisplayMetrics().heightPixels/2)));
        AlertDialog dialog=ui.builder("Escolher console ou plataforma").setView(content).setNegativeButton("Cancelar",null).create();
        Runnable draw=()->{entries.removeAllViews();String q=search.getText().toString().trim().toLowerCase(Locale.ROOT);for(String manufacturer:new String[]{"Nintendo","Sony","Atari","SEGA","PC","Celular"})for(String[] group:Systems.GROUPS){if(!manufacturer.equals(group[0]))continue;boolean added=false;for(int i=1;i<group.length;i++){final String name=group[i];if(!(displayFamily(manufacturer)+" "+name).toLowerCase(Locale.ROOT).contains(q))continue;if(!added){entries.addView(ui.title(displayFamily(manufacturer)));added=true;}addDialogRow(entries,name, familyIcon(manufacturer),null,()->{dialog.dismiss();settingsConsole=name;switchSettingsScope("consoleSettings");});}}if(entries.getChildCount()==0)entries.addView(ui.title("Nenhuma plataforma encontrada."));};
        search.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int c,int f){}public void onTextChanged(CharSequence s,int a,int b,int c){draw.run();}public void afterTextChanged(android.text.Editable e){}});
        draw.run();ui.show(dialog);dialog.getWindow().setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
    }
    private void chooseSettingsGame(){
        if(games.isEmpty()){toast("Adicione um jogo primeiro.");return;}
        ForjaLibraryDialogs ui=libraryDialogs();LinearLayout content=ui.column();EditText search=new EditText(this);search.setSingleLine();search.setHint("Pesquisar jogo");search.setTextSize(14);content.addView(search,new LinearLayout.LayoutParams(-1,dp(48)));
        LinearLayout entries=ui.column();ScrollView scroll=ui.scroll(entries);content.addView(scroll,new LinearLayout.LayoutParams(-1,Math.min(dp(compactLibrary()?150:360),getResources().getDisplayMetrics().heightPixels/2)));
        ArrayList<Game> list=new ArrayList<>(games);list.sort(Comparator.comparing((Game g)->g.name,String.CASE_INSENSITIVE_ORDER));AlertDialog dialog=ui.builder("Selecionar jogo").setView(content).setNegativeButton("Cancelar",null).create();
        Runnable draw=()->{entries.removeAllViews();String q=search.getText().toString().trim().toLowerCase(Locale.ROOT);int count=0;for(Game g:list){if(!(g.name+" "+g.system).toLowerCase(Locale.ROOT).contains(q))continue;if(count++>=120){entries.addView(ui.title("Refine a pesquisa para ver mais jogos."));break;}addDialogRow(entries,g.name,"game",g.system,()->{dialog.dismiss();settingsGame=g;switchSettingsScope("gameSettings");});}if(count==0)entries.addView(ui.title("Nenhum jogo encontrado."));};
        search.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int c,int f){}public void onTextChanged(CharSequence s,int a,int b,int c){draw.run();}public void afterTextChanged(android.text.Editable e){}});
        draw.run();ui.show(dialog);dialog.getWindow().setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
    }
    private void addDialogRow(LinearLayout target,String label,String icon,String subtitle,Runnable action){
        LinearLayout r=row();r.setPadding(dp(14),dp(compactLibrary()?6:10),dp(14),dp(compactLibrary()?6:10));r.setMinimumHeight(dp(compactLibrary()?38:48));r.setBackground(ForjaVisual.press(this,0xff2c2c2c,0,0));
        r.addView(ForjaVisual.icon(this,icon,gold),new LinearLayout.LayoutParams(dp(20),dp(20)));LinearLayout words=column();words.setPadding(dp(12),0,0,0);words.addView(text(label,compactLibrary()?13:15,fg));if(subtitle!=null&&!subtitle.isEmpty())words.addView(text(subtitle,11,ForjaVisual.MUTED));r.addView(words,new LinearLayout.LayoutParams(0,-2,1));r.addView(ForjaVisual.icon(this,"chev",ForjaVisual.MUTED),new LinearLayout.LayoutParams(dp(16),dp(16)));r.setContentDescription(label);r.setFocusable(true);r.setOnClickListener(v->action.run());target.addView(r);
    }
    private void openGameSettings(Game g){settingsGame=g;openSection("gameSettings");}
    private void renderConsoleSettings(ForjaSectionPage p){
        p.note("Console: "+settingsConsole);if(!PcGameValidator.pc(settingsConsole)){p.note("Motor ainda não integrado.");return;}
        p.heading("Configurações do console");
        if("Visual Novel".equals(settingsConsole))p.row("Desempenho","Ren’Py 7 / 8",()->editRenPyConfig(null));
        else{p.row("Desempenho • XP / VX / VX Ace",null,()->RpgClassicPerformance.editGeneral(this));p.row("Desempenho • MV / MZ",null,()->RpgModernPerformance.editGeneral(this));}
        p.row("Controles","Layout, aparência, mapeamentos, combos e teclado",this::chooseConsoleDefaults);p.row("Perfis de controle","Perfis do console",this::consoleProfiles);
        p.heading("Motor e compatibilidade");
        if("Visual Novel".equals(settingsConsole)){p.row("Diagnóstico Ren’Py",null,this::chooseDiagnostic);p.row("Testar Ren’Py 8.5",null,()->selfTest(false));if(legacyAvailable())p.row("Testar Ren’Py 7.8.7",null,()->selfTest(true));}
        else p.note("XP, VX, VX Ace, MV e MZ. A configuração de compatibilidade é individual por jogo.");
    }
    private void chooseGameProfile(Game g){
        if(profileBusy){toast("Operação em andamento.");return;}
        if(!RenPyGames.hasStorageAccess(this)){requestStorageAccess();return;}
        profileBusy=true;int generation=sectionGeneration;
        new Thread(()->{
            try{
                String engine="Visual Novel".equals(g.system)?"Visual Novel":PcGameValidator.rpg(RenPyGames.resolveExternalFolder(this,g.uri));
                if(!Arrays.asList(PROFILE_SYSTEMS).contains(engine))throw new java.io.IOException("Motor ainda não integrado.");
                String identity=("RPG Maker MV".equals(engine)||"RPG Maker MZ".equals(engine))?RenPyGames.digest(g.uri):java.util.UUID.nameUUIDFromBytes((engine+"\n"+g.uri).getBytes(java.nio.charset.StandardCharsets.UTF_8)).toString();
                ForjaProfileStore.Snapshot state=new ForjaProfileStore(this).snapshot();
                runOnUiThread(()->{
                    profileBusy=false;if(!currentSection(generation))return;
                    gameProfileMenu(g,engine,identity,state);
                });
            }catch(Exception e){runOnUiThread(()->{profileBusy=false;if(!isFinishing()&&!isDestroyed())toast(e.getMessage());});}
        },"forja-game-profile").start();
    }
    private void gameProfileMenu(Game g,String engine,String identity,ForjaProfileStore.Snapshot state){
        ForjaProfileRules.Profile selected=state.selected(engine,identity);
        String expected=selected==null?null:selected.id;
        List<String> labels=new ArrayList<>();List<Runnable> actions=new ArrayList<>();
        labels.add("Vincular perfil existente");actions.add(()->{
            List<ForjaProfileRules.Profile> list=state.list(engine);
            String[] names=new String[list.size()+1];names[0]="Sem perfil • herdar";
            int checked=0;for(int i=0;i<list.size();i++){names[i+1]=list.get(i).name;if(list.get(i).id.equals(expected))checked=i+1;}
            final int[] choice={checked};
            new AlertDialog.Builder(this).setTitle("Perfil • "+g.name).setSingleChoiceItems(names,checked,(d,w)->choice[0]=w).setNegativeButton("Voltar",(d,w)->gameProfileMenu(g,engine,identity,state))
                .setPositiveButton("Salvar",(d,w)->profileOperation(s->s.selectDraft(engine,identity,expected,choice[0]==0?null:list.get(choice[0]-1).id))).show();
        });
        labels.add(selected==null?"Criar perfil para este jogo":"Criar cópia para este jogo");
        actions.add(()->{
            String name=g.name.trim();if(name.length()>60)name=name.substring(0,60);
            profileName("Nome do perfil",name+" • controles",n->{
                Map<String,String> base=selected==null?Collections.emptyMap():selected.settings;
                ForjaProfileDraft.open(this,n,engine,base,values->profileOperation(s->s.createLinkedDraft(engine,identity,expected,base,n,values)));
            });
        });
        if(selected!=null){
            labels.add("Editar perfil vinculado (compartilhado)");actions.add(()->new AlertDialog.Builder(this).setTitle("Editar "+selected.name+"?")
                .setMessage("A edição pode afetar todos os jogos vinculados. Para modificar apenas este jogo, use Criar cópia para este jogo.")
                .setNegativeButton("Voltar",(d,w)->gameProfileMenu(g,engine,identity,state))
                .setPositiveButton("Editar",(d,w)->ForjaProfileDraft.open(this,selected.name,engine,selected.settings,values->profileOperation(s->s.saveDraft(selected.id,selected.settings,values)))).show());
            labels.add("Desvincular e herdar");actions.add(()->new AlertDialog.Builder(this).setTitle("Desvincular perfil?")
                .setMessage("O perfil permanece salvo na biblioteca. Ajustes locais e arquivos do jogo serão preservados.")
                .setNegativeButton("Cancelar",null).setPositiveButton("Desvincular",(d,w)->profileOperation(s->s.selectDraft(engine,identity,expected,null))).show());
        }
        String title="Controles • "+(selected==null?"Herdar":selected.name)+(state.universalActive?" • universal ativo":"");
        new AlertDialog.Builder(this).setTitle(title).setItems(labels.toArray(new String[0]),(d,w)->actions.get(w).run()).setNegativeButton("Fechar",null).show();
    }
    private void renderGameSettings(ForjaSectionPage p,Game g){
        if(g==null){p.note("Nenhum jogo selecionado.");return;}p.note(g.name+" · "+g.system);
        if(!PcGameValidator.pc(g.system)){p.note("Motor ainda não integrado.");return;}
        boolean vn="Visual Novel".equals(g.system);
        p.heading("Personalização");
        if(vn){p.row("Configuração individual",GameData.hasConfig(this,g)?"Editar configuração própria":"Criar configuração própria",()->editRenPyConfig(g));if(GameData.hasConfig(this,g))p.row("Usar configuração geral","Remover somente a configuração de desempenho individual",()->libraryDialogs().confirm("Remover configuração?","Somente a configuração individual de desempenho será removida. Os arquivos e saves do jogo serão mantidos.","Confirmar",()->{try{GameData.clearConfig(this,g);render();}catch(Exception e){toast(e.getMessage());}}));}
        else{p.row("Desempenho • XP / VX / VX Ace",null,()->RpgClassicPerformance.editGame(this,g.name,g.uri));p.row("Desempenho • MV / MZ",null,()->RpgModernPerformance.editGame(this,g));}
        p.row("Controles","Criar, editar ou vincular perfil deste jogo",()->chooseGameProfile(g));
        if(!vn)p.row("Preferências dos controles RGSS",null,()->rpgControlsConfig(g));
        p.note("Ajustes locais do jogo têm prioridade, exceto quando o perfil universal está ativo.");
        p.heading("Motor e compatibilidade");
        if(vn){if(legacyAvailable()){p.row("Motor do jogo",null,()->chooseEngine(g));p.row("Executar com Ren’Py 7",null,()->playRenPy(g,RenPyEngineChoice.LEGACY));}}
        else{p.row("Compatibilidade MV / MZ",null,()->RpgModernConfig.edit(this,g));p.row("Preparar configuração RGSS",null,()->prepareRpgLaunch(g));}
        p.heading("Tradução e recursos");p.row("Tradução","Preparar, exportar, importar e revisar",()->translationOptions(g));p.row("Vincular dados existentes",null,()->linkData(g));
        if(!vn){p.heading("Salvamentos");p.row("Cópias dos saves",null,()->rpgSaveCopies(g));p.row("Abrir recuperação RGSS",null,()->openRpgRecovery(g));}
        p.row("Propriedades",null,()->details(g));
    }
    private void recordLaunch(Game g){if(g!=null){g.lastLaunch=System.currentTimeMillis();if(g.playCount<Long.MAX_VALUE)g.playCount++;save();}}
    private TextView item(String s,int color,int pad){TextView t=text(s,15,color);t.setPadding(dp(pad),dp(10),dp(12),dp(10));t.setMinHeight(dp(48));return t;}
    private int count(String s){int n=0;for(Game g:games)if(g.system.equals(s))n++;return n;}
    private int familyCount(String name){int n=0;for(Game g:games)if(name.equals(familyFor(g.system)))n++;return n;}
    private String familyFor(String s){for(String[] group:Systems.GROUPS)for(int i=1;i<group.length;i++)if(group[i].equals(s))return group[0];return null;}
    private GradientDrawable rounded(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
    private String viewSection(){return globalSearch?"search":system!=null?"console:"+system:family!=null?"family:"+family:"tab:"+libraryTab;}
    private boolean compactLibrary(){android.content.res.Configuration c=getResources().getConfiguration();return ForjaLibraryGeometry.compact(c.screenWidthDp,c.screenHeightDp);}
    private int gridGap(){return compactLibrary()?7:10;}
    private int gridColumns(){int width=getResources().getConfiguration().screenWidthDp;return viewOptions.columns(viewSection(),Math.max(180,width-16),compactLibrary());}
    private int cardWidth(){return ForjaLibraryGeometry.cardWidth(Math.max(180,getResources().getConfiguration().screenWidthDp-16),gridColumns(),gridGap());}
    private int artHeight(boolean category){return ForjaLibraryGeometry.artHeight(category,isList(),viewOptions.mode(viewSection()),cardWidth()-(category?0:12));}
    private boolean isList(){return viewOptions.mode(viewSection())<3;}
    private boolean visiblePlatform(String name){return !hiddenPlatforms.contains(name);}
    private boolean visibleFamily(String name){for(String[] group:Systems.GROUPS)if(group[0].equals(name))for(int i=1;i<group.length;i++)if(visiblePlatform(group[i]))return true;return false;}
    private LinearLayout gridRow(){LinearLayout r=row();r.setGravity(Gravity.TOP);body.addView(r,new LinearLayout.LayoutParams(-1,-2));return r;}
    private void fillGrid(LinearLayout r,int used){for(int i=used;i<gridColumns();i++){View v=new View(this);r.addView(v,new LinearLayout.LayoutParams(0,1,1));}}
    private void addCell(LinearLayout r,View v){LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.setMargins(dp(gridGap()/2),dp(gridGap()/2),dp(gridGap()/2),dp(gridGap()/2));r.addView(v,lp);}
    private LinearLayout tile(String name,String subtitle,android.graphics.Bitmap bitmap,String fallback,Runnable open){
        boolean list=isList();int height=artHeight(false);
        LinearLayout tile=list?row():column();tile.setGravity(Gravity.CENTER);tile.setPadding(dp(6),dp(6),dp(6),dp(6));tile.setBackground(ForjaVisual.press(this,panel,5,0));
        FrameLayout art=new FrameLayout(this);art.setBackground(rounded(0xff272727,4));art.setClipToOutline(true);
        if(bitmap!=null){ImageView image=new ImageView(this);image.setScaleType(ImageView.ScaleType.FIT_CENTER);image.setImageBitmap(bitmap);art.addView(image,new FrameLayout.LayoutParams(-1,-1));}
        else{TextView icon=text(fallback,12,gold);icon.setTypeface(null,Typeface.BOLD);icon.setGravity(Gravity.CENTER);icon.setMaxLines(2);art.addView(icon,new FrameLayout.LayoutParams(-1,-1));}
        tile.addView(art,new LinearLayout.LayoutParams(list?dp(ForjaLibraryGeometry.listArtWidth(false,viewOptions.mode(viewSection()))):-1,dp(height)));
        LinearLayout words=column();words.setGravity(Gravity.CENTER_VERTICAL);words.setPadding(list?dp(8):0,0,0,0);
        TextView title=text(name,13,fg);title.setGravity(Gravity.CENTER_VERTICAL);title.setMaxLines(2);title.setEllipsize(android.text.TextUtils.TruncateAt.END);words.addView(title,new LinearLayout.LayoutParams(-1,list?-2:dp(36)));
        if(subtitle!=null){TextView sub=text(subtitle,10,0xffa6a19a);sub.setGravity(Gravity.CENTER_VERTICAL);sub.setMaxLines(1);words.addView(sub,new LinearLayout.LayoutParams(-1,dp(18)));}
        tile.addView(words,list?new LinearLayout.LayoutParams(0,-2,1):new LinearLayout.LayoutParams(-1,-2));
        tile.setContentDescription(name);tile.setFocusable(true);tile.setOnClickListener(v->open.run());return tile;
    }
    private String displayFamily(String name){return "Sony".equals(name)?"Sony PlayStation":"Celular".equals(name)?"Celular antigo":name;}
    private String familyIcon(String name){return "PC".equals(name)?"screen":"Celular".equals(name)?"phone":"game";}
    private int visibleSystems(String name){int n=0;for(String[] group:Systems.GROUPS)if(group[0].equals(name))for(int i=1;i<group.length;i++)if(visiblePlatform(group[i]))n++;return n;}
    private LinearLayout platformTile(String name,String brand,Runnable open){return referenceTile(name,familyIcon(brand),count(name)+" jogos",PcGameValidator.pc(name)?"":"Motor pendente",open);}
    private LinearLayout referenceTile(String name,String icon,String left,String right,Runnable open){
        boolean list=isList();int height=artHeight(true),mode=viewOptions.mode(viewSection());
        LinearLayout card=list?row():column();card.setGravity(Gravity.CENTER_VERTICAL);card.setBackground(ForjaVisual.press(this,panel,10,0));card.setClipToOutline(true);
        LinearLayout art=column();art.setGravity(Gravity.CENTER);int iconSize=list?20:mode==3?28:38;art.addView(ForjaVisual.icon(this,icon,gold),new LinearLayout.LayoutParams(dp(iconSize),dp(iconSize)));
        TextView mark=text(name,list?9:mode==3?12:Math.max(12,Math.min(19,getResources().getConfiguration().screenWidthDp/40)),gold);mark.setGravity(Gravity.CENTER);mark.setTypeface(null,android.graphics.Typeface.BOLD);mark.setMaxLines(2);
        LinearLayout.LayoutParams markLp=new LinearLayout.LayoutParams(-1,-2);markLp.topMargin=dp(list?2:6);art.addView(mark,markLp);
        card.addView(art,new LinearLayout.LayoutParams(list?dp(ForjaLibraryGeometry.listArtWidth(true,mode)):-1,dp(height)));
        LinearLayout info=column();info.setGravity(Gravity.CENTER_VERTICAL);info.setPadding(dp(7),dp(6),dp(7),dp(6));TextView title=text(name,mode==3?12:14,fg);title.setMaxLines(1);title.setEllipsize(android.text.TextUtils.TruncateAt.END);info.addView(title,new LinearLayout.LayoutParams(-1,-2));
        LinearLayout stats=row();TextView a=text(left,mode==3?9:11,ForjaVisual.MUTED);a.setMaxLines(1);stats.addView(a,new LinearLayout.LayoutParams(0,-2,1));if(right!=null&&!right.isEmpty()){TextView b=text(right,mode==3?9:11,ForjaVisual.MUTED);b.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);b.setMaxLines(1);stats.addView(b,new LinearLayout.LayoutParams(0,-2,1));}info.addView(stats);card.addView(info,list?new LinearLayout.LayoutParams(0,-2,1):new LinearLayout.LayoutParams(-1,dp(50)));
        card.setContentDescription(name+", "+left+" "+right);card.setFocusable(true);card.setOnClickListener(v->open.run());return card;
    }
    private void sortCategories(ArrayList<String> names,boolean families){
        int sort=viewOptions.categorySort(viewSection());boolean desc=viewOptions.categoryDescending(viewSection());
        if(sort==0){if(desc)Collections.reverse(names);return;}
        java.util.Comparator<String> cmp=sort==1?java.util.Comparator.comparing((String n)->families?displayFamily(n):n,String.CASE_INSENSITIVE_ORDER):java.util.Comparator.comparingInt((String n)->families?familyCount(n):count(n));
        if(desc)cmp=cmp.reversed();names.sort(cmp.thenComparing(String.CASE_INSENSITIVE_ORDER));
    }
    private void home(){
        ArrayList<String> names=new ArrayList<>(Arrays.asList("Nintendo","Sony","Atari","SEGA","PC","Celular"));names.removeIf(n->!visibleFamily(n));sortCategories(names,true);
        LinearLayout r=null;int n=0;
        for(String name:names){if(n%gridColumns()==0)r=gridRow();addCell(r,referenceTile(displayFamily(name),familyIcon(name),visibleSystems(name)+" plataformas",familyCount(name)+" jogos",()->{family=name;system=null;filter="";globalSearch=false;inlineSearch=false;render();}));n++;}
        if(n%gridColumns()!=0)fillGrid(r,n%gridColumns());
    }
    private void familyGrid(){
        String[] group=null;for(String[] g:Systems.GROUPS)if(g[0].equals(family)){group=g;break;}
        if(group==null){family=null;home();return;}
        ArrayList<String> names=new ArrayList<>();for(int i=1;i<group.length;i++)if(visiblePlatform(group[i]))names.add(group[i]);sortCategories(names,false);
        LinearLayout r=null;int n=0;
        for(String name:names){if(n%gridColumns()==0)r=gridRow();addCell(r,platformTile(name,family,()->selectConsole(name)));n++;}
        if(n%gridColumns()!=0)fillGrid(r,n%gridColumns());
    }
    private String coverKey(Game game){try{return RenPyGames.digest(game.system+":"+ForjaFolders.identity(game.uri));}catch(Exception e){throw new IllegalStateException(e);}}
    private java.io.File coverFile(Game game){return new java.io.File(new java.io.File(getFilesDir(),"covers"),coverKey(game)+".png");}
    private java.io.File autoCoverFile(Game game){return new java.io.File(new java.io.File(getCacheDir(),"auto-covers"),coverKey(game)+".png");}
    private android.graphics.Bitmap cover(Game game){
        java.io.File f=coverFile(game);
        if(!f.isFile())f=autoCoverFile(game);
        if(!f.isFile())return null;
        String key="cover:"+coverKey(game)+":"+f.lastModified();android.graphics.Bitmap image=artworkCache.get(key);
        if(image==null){image=GameImageDecoder.decode(f,320);if(image!=null)artworkCache.put(key,image);}return image;
    }
    private void library(){
        ArrayList<Game> list=new ArrayList<>();
        for(Game g:games){
            boolean include=globalSearch||(system!=null?g.system.equals(system):libraryTab==ForjaLibraryChrome.ALL||libraryTab==ForjaLibraryChrome.FAVORITES&&g.favorite||libraryTab==ForjaLibraryChrome.HISTORY&&g.lastLaunch>0);
            if(include&&visiblePlatform(g.system)&&g.name.toLowerCase(Locale.ROOT).contains(filter.toLowerCase(Locale.ROOT)))list.add(g);
        }
        boolean history=!globalSearch&&system==null&&libraryTab==ForjaLibraryChrome.HISTORY;
        String pageKey=viewSection()+"\n"+filter+"\n"+viewOptions.mode(viewSection())+"\n"+viewOptions.sort(viewSection(),history)+"\n"+viewOptions.descending(viewSection(),history)+"\n"+viewOptions.loadMode()+"\n"+viewOptions.pageSize();
        if(!gamePageSection.equals(pageKey)){gamePageSection=pageKey;gamePage=0;}
        list.sort(ForjaLibraryView.order(viewOptions.sort(viewSection(),history),viewOptions.descending(viewSection(),history)));
        if(list.isEmpty()){
            LinearLayout empty=column();empty.setGravity(Gravity.CENTER);empty.setPadding(0,dp(compactLibrary()?18:64),0,dp(18));String ico=libraryTab==ForjaLibraryChrome.FAVORITES?"star":libraryTab==ForjaLibraryChrome.HISTORY?"history":"game";empty.addView(ForjaVisual.icon(this,ico,ForjaVisual.MUTED),new LinearLayout.LayoutParams(dp(45),dp(45)));TextView t=text("Nenhum jogo encontrado",15,fg);t.setGravity(Gravity.CENTER);empty.addView(t);TextView hint=text(filter.isEmpty()?"Toque em + para adicionar jogos.":"Altere a pesquisa.",12,ForjaVisual.MUTED);hint.setGravity(Gravity.CENTER);empty.addView(hint);body.addView(empty,new LinearLayout.LayoutParams(-1,-2));
            if(system!=null&&!globalSearch&&filter.isEmpty())body.addView(action("Adicionar jogo",this::importMenu));
        }
        if(list.isEmpty())return;
        if(viewOptions.loadMode()==0){continuousLibrary(list,pageKey);return;}
        int columns=gridColumns(),pageSize=viewOptions.loadMode()==1?Math.max(1,list.size()):viewOptions.pageSize();
        int pages=Math.max(1,(list.size()+pageSize-1)/pageSize);gamePage=Math.max(0,Math.min(gamePage,pages-1));
        int start=gamePage*pageSize,end=Math.min(list.size(),start+pageSize);
        if(pages>1){TextView summary=text(list.size()+" jogos • "+(gamePage+1)+"/"+pages,12,gold);summary.setPadding(dp(8),dp(6),dp(8),dp(6));body.addView(summary);if(gamePage>0)body.addView(action("Página anterior",()->{gamePage--;render();}));}
        LinearLayout r=null;int n=0;
        for(int index=start;index<end;index++){
            Game g=list.get(index);
            if(n%columns==0)r=gridRow();
            GameCell cell=new GameCell();cell.bind(g);LinearLayout card=cell.card;
            addCell(r,card);n++;
        }
        if(n%columns!=0)fillGrid(r,n%columns);
        if(gamePage+1<pages)body.addView(action("Próxima página",()->{gamePage++;render();}));
    }
    /** GridView obtains only visible rows and recycles the same child views.
     * Keep the existing six display sizes and use a single column in list mode. */
    private void continuousLibrary(List<Game> list,String key){
        GridView grid=new GridView(this);grid.setNumColumns(gridColumns());grid.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);
        grid.setVerticalSpacing(dp(gridGap()));grid.setHorizontalSpacing(dp(gridGap()));grid.setGravity(Gravity.CENTER);
        grid.setClipToPadding(false);grid.setPadding(0,0,0,0);grid.setScrollBarStyle(View.SCROLLBARS_INSIDE_OVERLAY);
        grid.setSelector(android.R.color.transparent);
        final ArrayList<Game> data=new ArrayList<>(list);
        grid.setAdapter(new BaseAdapter(){
            @Override public int getCount(){return data.size();}
            @Override public Game getItem(int position){return data.get(position);}
            @Override public long getItemId(int position){return position;}
            @Override public View getView(int position,View convertView,ViewGroup parent){
                GameCell cell=convertView!=null&&convertView.getTag() instanceof GameCell?(GameCell)convertView.getTag():new GameCell();
                cell.bind(getItem(position));return cell.card;
            }
        });
        grid.setOnItemClickListener((p,v,position,id)->openLibraryGame(data.get(position)));
        grid.setOnItemLongClickListener((p,v,position,id)->{gameOptions(data.get(position));return true;});
        continuousGrid=grid;continuousKey=key;body.addView(grid,new LinearLayout.LayoutParams(-1,0,1));
        if(key.equals(savedScrollKey)&&savedScrollPosition>0)grid.setSelection(Math.min(data.size()-1,savedScrollPosition));
    }
    private void openLibraryGame(Game g){if("Visual Novel".equals(g.system))playRenPy(g);else if("RPG Maker".equals(g.system))openRpgLab(g);else details(g);}
    private final class GameCell {
        final LinearLayout card;
        final TextView title,subtitle,fallback,more;
        final ImageView image,emptyIcon;
        GameCell(){
            boolean list=isList();
            card=tile("","",null,"",()->{});
            FrameLayout art=(FrameLayout)card.getChildAt(0);
            fallback=(TextView)art.getChildAt(0);fallback.setTextSize(10);fallback.setGravity(Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);fallback.setPadding(0,0,0,dp(6));emptyIcon=ForjaVisual.icon(MainActivity.this,"game",ForjaVisual.MUTED);FrameLayout.LayoutParams placeholder=new FrameLayout.LayoutParams(dp(24),dp(24),Gravity.CENTER);art.addView(emptyIcon,placeholder);
            image=new ImageView(MainActivity.this);image.setScaleType(ImageView.ScaleType.FIT_CENTER);art.addView(image,0,new FrameLayout.LayoutParams(-1,-1));
            LinearLayout words=(LinearLayout)card.getChildAt(1);title=(TextView)words.getChildAt(0);subtitle=(TextView)words.getChildAt(1);
            more=action("⋮",()->{});more.setTextSize(20);more.setPadding(0,0,0,0);more.setBackground(rounded(0xdd222222,6));
            if(list)card.addView(more,new LinearLayout.LayoutParams(dp(36),dp(44)));
            else art.addView(more,new FrameLayout.LayoutParams(dp(36),dp(40),Gravity.TOP|Gravity.RIGHT));
            card.setTag(this);
        }
        void bind(Game g){
            boolean vn="Visual Novel".equals(g.system);
            String name=(g.favorite?"★ ":"")+g.name+(g.version.isEmpty()?"":" · "+g.version);
            title.setText(name);subtitle.setText(globalSearch||system==null?g.system:vn?"Ren’Py 7 / 8":"RPG Maker".equals(g.system)?"XP / VX / VX Ace / MV / MZ":"Motor pendente");
            android.graphics.Bitmap bitmap=cover(g);
            image.setImageBitmap(bitmap);image.setVisibility(bitmap==null?View.GONE:View.VISIBLE);
            fallback.setText("Sem capa");fallback.setVisibility(bitmap==null?View.VISIBLE:View.GONE);emptyIcon.setVisibility(bitmap==null?View.VISIBLE:View.GONE);
            card.setContentDescription(name);card.setOnClickListener(v->openLibraryGame(g));card.setOnLongClickListener(v->{gameOptions(g);return true;});
            more.setContentDescription("Opções de "+g.name);more.setOnClickListener(v->gameOptions(g));
        }
    }
    private void queueAutoCover(Game g){
        if(!PcGameValidator.pc(g.system)||!RenPyGames.hasStorageAccess(this)||coverWorker.isShutdown()||coverFile(g).isFile()||autoCoverFile(g).isFile())return;
        String key=coverKey(g);if(!coverAttempts.add(key))return;
        try{coverWorker.execute(()->{
            boolean found=false;
            try{found=GameArtwork.generate(this,g,autoCoverFile(g));}catch(Exception ignored){}
            if(found)runOnUiThread(()->{if(!isFinishing()&&!isDestroyed()&&!scanning&&sectionPage.isEmpty()&&(globalSearch||g.system.equals(system)||system==null&&libraryTab>=ForjaLibraryChrome.ALL))scheduleCoverRefresh();});
        });}catch(java.util.concurrent.RejectedExecutionException full){coverAttempts.remove(key);}
    }
    private final android.os.Handler coverRefreshHandler=new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable coverRefresh=()->{if(!isFinishing()&&!isDestroyed()&&!scanning&&sectionPage.isEmpty()){if(continuousGrid!=null&&continuousGrid.getAdapter() instanceof BaseAdapter)((BaseAdapter)continuousGrid.getAdapter()).notifyDataSetChanged();else render();}};
    private void scheduleCoverRefresh(){coverRefreshHandler.removeCallbacks(coverRefresh);coverRefreshHandler.postDelayed(coverRefresh,250);
    }
    @Override protected void onDestroy(){coverRefreshHandler.removeCallbacks(coverRefresh);coverWorker.shutdownNow();artworkCache.evictAll();super.onDestroy();}
    private void searchDialog(boolean all){
        if(scanning){toast("Operação em andamento.");return;}
        inlineSearch=!inlineSearch;if(!inlineSearch){filter="";globalSearch=false;render();return;}
        globalSearch=all;render();
        EditText field=root.findViewWithTag("library-search");if(field!=null){field.requestFocus();field.setSelection(field.length());field.post(()->((android.view.inputmethod.InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).showSoftInput(field,android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT));}
    }
    private void renderInlineSearch(){
        LinearLayout searchRow=row();searchRow.setPadding(dp(10),0,dp(6),0);searchRow.setBackgroundColor(ForjaVisual.BAR);
        EditText field=new EditText(this);field.setTag("library-search");field.setSingleLine();field.setTextSize(14);field.setHint("Pesquisar...");field.setText(filter);field.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);
        Runnable apply=()->{filter=field.getText().toString().trim();((android.view.inputmethod.InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(field.getWindowToken(),0);render();};
        field.setOnEditorActionListener((v,action,event)->{if(action==android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH){apply.run();return true;}return false;});
        searchRow.addView(field,new LinearLayout.LayoutParams(0,dp(44),1));searchRow.addView(action("Pesquisar",apply));searchRow.addView(action("×",()->{inlineSearch=false;filter="";globalSearch=false;render();}));
        root.addView(searchRow,new LinearLayout.LayoutParams(-1,-2));
    }
    private void goBack(){
        if(scanning){toast("Operação em andamento.");return;}
        if(!sectionPage.isEmpty()){closeSection();return;}
        if(inlineSearch){inlineSearch=false;globalSearch=false;filter="";}
        else if(globalSearch){globalSearch=false;filter="";}
        else if(system!=null){system=null;filter="";}
        else if(family!=null){family=null;filter="";}
        else if(libraryTab!=ForjaLibraryChrome.HOME){selectTab(ForjaLibraryChrome.HOME);return;}
        else{super.onBackPressed();return;}
        render();
    }
    private void pickCover(Game g){
        if(scanning){toast("Tarefa em andamento.");return;}pendingCover=g;
        Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("image/*");i.addCategory(Intent.CATEGORY_OPENABLE);i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);startActivityForResult(i,COVER);
    }
    private void importCover(Uri uri,Game g){
        if(g==null)return;scanning=true;importStatus="Importando capa...";render();
        new Thread(()->{
            java.io.File temp=null;
            try{
                java.io.File dest=coverFile(g);RenPyGames.mkdir(dest.getParentFile());temp=java.io.File.createTempFile("cover-",".tmp",dest.getParentFile());
                try(java.io.InputStream in=getContentResolver().openInputStream(uri);java.io.OutputStream out=new java.io.FileOutputStream(temp)){
                    if(in==null)throw new java.io.IOException("Imagem indisponível.");
                    byte[] buf=new byte[16384];int n;long total=0;while((n=in.read(buf))!=-1){total+=n;if(total>20L*1024*1024)throw new java.io.IOException("Imagem muito grande.");out.write(buf,0,n);}
                }
                android.graphics.Bitmap bitmap=GameImageDecoder.decode(temp,480);if(bitmap==null)throw new java.io.IOException("Imagem inválida.");
                android.util.AtomicFile atomic=new android.util.AtomicFile(dest);java.io.FileOutputStream out=atomic.startWrite();
                try{if(!bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG,100,out))throw new java.io.IOException("Falha ao salvar imagem.");atomic.finishWrite(out);}catch(Exception e){atomic.failWrite(out);throw e;}finally{bitmap.recycle();}
                runOnUiThread(()->{if(isDestroyed())return;artworkCache.evictAll();scanning=false;render();toast("Capa atualizada.");});
            }catch(Exception e){runOnUiThread(()->{if(isDestroyed())return;scanning=false;render();toast(e.getMessage());});}finally{if(temp!=null)temp.delete();}
        },"cover-import").start();
    }
    private boolean legacyAvailable(){try{return getPackageManager().getActivityInfo(new ComponentName(getPackageName(),"org.renpy.android.ForjaLegacyActivity"),0)!=null;}catch(Exception e){return false;}}
    private void playRenPy(Game g){playRenPy(g,null);}
    private void playRenPy(Game g,String override){
        if(scanning){toast("Tarefa em andamento.");return;}
        if(!RenPyGames.hasStorageAccess(this)){requestStorageAccess();return;}
        launchStarted=System.currentTimeMillis();
        scanning=true;importStatus="Abrindo pasta original...";render();
        new Thread(()->{
            try{
                RenPyGames.Prepared p=RenPyGames.prepare(this,g);
                String detected=RenPyGames.detectedVersion(p.game);
                String choice=override==null?GameData.engineChoice(p.saves.getParentFile()):override;
                boolean legacy=RenPyEngineChoice.useLegacy(choice,detected,legacyAvailable());
                String imported="";
                if(android.os.Build.VERSION.SDK_INT>=26&&(!detected.startsWith("7.")&&!detected.startsWith("6.")||legacy)&&(!detected.startsWith("8.")||!legacy)){
                    try{RenPyOriginalSaves.Result result=RenPyOriginalSaves.run(p.game,legacy?ForjaFolders.dir(p.saves,"RenPy7"):p.saves);if(result.copied>0||result.conflicts>0)imported=result.message();}
                    catch(java.io.IOException ex){android.util.Log.w("Forja","Importação de saves incompleta",ex);imported="Importação de saves incompleta. Originais preservados: "+ex.getMessage();}
                }
                final String importNotice=imported;
                runOnUiThread(()->{
                    if(isFinishing()||isDestroyed())return;
                    scanning=false;render();
                    if(!legacy&&(detected.startsWith("7.")||detected.startsWith("6.")))toast("Ren’Py "+detected+" detectado. Usando 8.5.");
                    if(!importNotice.isEmpty())toast(importNotice);
                    launchEngine(p,g,legacy);
                });
            }catch(Exception e){runOnUiThread(()->{if(isFinishing()||isDestroyed())return;scanning=false;render();showLaunchFailure("Preparação do jogo",e);});}
        },"renpy-import").start();
    }
    private void showLaunchFailure(String stage,Exception e){
        java.io.StringWriter buffer=new java.io.StringWriter();e.printStackTrace(new java.io.PrintWriter(buffer));
        String report=stage+"\n"+buffer.toString();
        android.util.Log.e("Forja",stage,e);
        new AlertDialog.Builder(this).setTitle("Falha ao iniciar Ren’Py").setMessage(stage+"\n"+e.toString())
            .setPositiveButton("OK",null).setNeutralButton("Copiar diagnóstico",(d,w)->{
                ((android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("Diagnóstico Forja",report));toast("Diagnóstico copiado.");
            }).show();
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
    private void launchEngine(RenPyGames.Prepared p,Game game){launchEngine(p,game,false);}
    private void launchEngine(RenPyGames.Prepared p,Game game,boolean legacy){
        String stage="Preparar logs";
        try{
            java.io.File logs=new java.io.File(p.saves.getParentFile(),legacy?"logs-renpy7":"logs");
            java.io.File saveDir=legacy?ForjaFolders.dir(p.saves,"RenPy7"):p.saves;
            RenPyGames.mkdir(logs);
            for(String name:new String[]{"log.txt","traceback.txt","errors.txt","startup.txt","java-crash.txt","progress.txt","progress.tmp","translation-status.json"})new java.io.File(logs,name).delete();
            long launchedAt=System.currentTimeMillis();
            String engineKey=legacy?"7":"8";
            SharedPreferences.Editor launchRecord=getPreferences(0).edit()
                .putString("last_engine_logs",logs.getAbsolutePath()).putLong("last_engine_launch",launchedAt)
                .putString("last_engine_process",legacy?":renpy7":":renpy")
                .putString("engine_logs_"+engineKey,logs.getAbsolutePath()).putLong("engine_launch_"+engineKey,launchedAt);
            if(game==null)launchRecord.putString("test_logs_"+engineKey,logs.getAbsolutePath());
            launchRecord.apply();
            stage="Preparar configuração do motor";
            Intent i=new Intent();
            i.setClassName(getPackageName(),legacy?"org.renpy.android.ForjaLegacyActivity":"org.renpy.android.PythonSDLActivity");
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            i.putExtra("forja_game_dir",p.game.getAbsolutePath());
            i.putExtra("forja_launch_epoch",Double.toString((launchStarted>0?launchStarted:System.currentTimeMillis())/1000.0));
            launchStarted=0;
            i.putExtra("forja_save_dir",saveDir.getAbsolutePath());
            RenPyConfig effective=GameData.effective(this,game);
            if(game==null)effective.gamepad=true;
            i.putExtra("forja_config",effective.encode());
            i.putExtra("forja_general_config",GameData.general(this).encode());
            i.putExtra("forja_general_path",GameData.generalFile(this).getAbsolutePath());
            if(game!=null){i.putExtra("forja_game_config_path",GameData.conf(p.saves.getParentFile()).getAbsolutePath());i.putExtra("forja_translation_dir",ForjaFolders.dir(ForjaFolders.dir(p.saves.getParentFile(),"Confs"),"Traducao").getAbsolutePath());}
            stage="Preparar botões";
            try{java.io.File buttons=VirtualButtons.current(this);if(buttons!=null)i.putExtra("forja_buttons",buttons.getAbsolutePath());}catch(Exception e){android.util.Log.e("Forja","Botões indisponíveis",e);toast("Botões indisponíveis; usando controles básicos.");}
            stage="Preparar capturas";
            try{if(RenPyGames.hasStorageAccess(this))i.putExtra("forja_capture_dir",ForjaFolders.captureRoot(ForjaFolders.root()).getAbsolutePath());}catch(Exception e){android.util.Log.e("Forja","Capturas indisponíveis",e);toast("Pasta de capturas indisponível.");}
            if(p.sourceUri!=null)i.putExtra("forja_source_uri",p.sourceUri);
            stage="Abrir atividade Ren’Py";
            try(java.io.FileWriter out=new java.io.FileWriter(new java.io.File(logs,"startup.txt"),true)){
                ActivityManager.MemoryInfo memory=new ActivityManager.MemoryInfo();
                ((ActivityManager)getSystemService(ACTIVITY_SERVICE)).getMemoryInfo(memory);
                out.write("Forja: motor solicitado="+(legacy?"7.8.7":"8.5.0")+"\nRAM total MiB="+(memory.totalMem/1048576)+"; livre estimada MiB="+(memory.availMem/1048576)+"; lowMemory="+memory.lowMemory+"\n");
            }
            launchedEngine=true;
            artworkCache.evictAll();
            startActivity(i);recordLaunch(game);
        }catch(Exception e){launchedEngine=false;showLaunchFailure(stage,e);}
    }
    @Override public void onTrimMemory(int level){super.onTrimMemory(level);if(level>=android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW)artworkCache.evictAll();}
    @Override public void onLowMemory(){super.onLowMemory();artworkCache.evictAll();}
    @Override protected void onResume(){
        super.onResume();
        if(extractionLaunched&&pendingExtraction!=null){finishExtractionReturn();return;}
        if(!bundledArtChecked&&!scanning){
            bundledArtChecked=true;
            installBundledArtwork();
        }
        if(launchedEngine){
            launchedEngine=false;render();
            String report=engineReport(false);
            if(!report.isEmpty())showEngineReport(report);
        }
    }
    private void finishExtractionReturn(){
            Game g=pendingExtraction;boolean quick=extractionQuick;extractionLaunched=false;pendingExtraction=null;translationBusy=false;
            try{java.io.File dir=ForjaTranslations.folder(this,g);int count;
                if("Visual Novel".equals(g.system)){
                    JSONObject result=new JSONObject(GameData.read(ForjaTranslations.file(dir,"extract-result.json"),4096));
                    if(!result.optBoolean("ok"))throw new java.io.IOException("Extração interna falhou: "+result.optString("error","motor incompatível"));
                    count=result.optInt("count",0);
                }else{count=ForjaTranslations.catalog(dir).size();}
                if(count<=0)throw new java.io.IOException("Nenhum texto compatível encontrado.");
                ensureTranslationPanel(g);translationMessage(count+" textos extraídos.");finishExportChoice(g,quick);
            }catch(Exception e){studioAfterExtract=false;catalogOnly=false;ensureTranslationPanel(g);translationMessage("Extração não concluída. "+e.getMessage());}
    }
    private void installBundledArtwork(){
        boolean buttons=false,modern=false;
        try{buttons=VirtualButtons.current(this)==null;modern=VirtualButtons.complete(this);}catch(Exception ignored){}
        String[] available;
        try{available=getAssets().list("forja-art");}catch(Exception e){return;}
        if(available==null||available.length==0)return;
        final java.util.List<String> names=Arrays.asList(available);
        final String bundledButtons="Forja_Botoes.zip";
        final boolean needButtons=buttons||!modern;
        if(!(needButtons&&names.contains(bundledButtons)))return;
        scanning=true;importStatus="Preparando imagens originais do Forja...";render();
        new Thread(()->{
            String error="";
            try{
                if(needButtons&&names.contains(bundledButtons))try(java.io.InputStream in=getAssets().open("forja-art/"+bundledButtons)){VirtualButtons.install(this,in);}
            }catch(Exception e){error=e.getMessage();}
            final String report=error;
            runOnUiThread(()->{
                if(isFinishing()||isDestroyed())return;
                scanning=false;artworkCache.evictAll();render();
                if(report!=null&&!report.isEmpty())toast("Imagens: "+report);
            });
        },"forja-bundled-art").start();
    }
    private String engineReport(boolean all){
        return readEngineReport(getPreferences(0).getString("last_engine_logs",""),
            getPreferences(0).getLong("last_engine_launch",0),
            getPreferences(0).getString("last_engine_process",""),all);
    }
    private String readEngineReport(String dir,long launched,String process,boolean all){
        if(dir.isEmpty())return all?"Nenhuma execução registrada.":"";
        StringBuilder out=new StringBuilder();
        if(android.os.Build.VERSION.SDK_INT>=30){
            try{
                ActivityManager am=(ActivityManager)getSystemService(ACTIVITY_SERVICE);
                for(ApplicationExitInfo exit:am.getHistoricalProcessExitReasons(getPackageName(),0,10)){
                    if(!process.isEmpty()&&!exit.getProcessName().endsWith(process))continue;
                    if(!(exit.getProcessName().endsWith(":renpy")||exit.getProcessName().endsWith(":renpy7"))||exit.getTimestamp()<launched)continue;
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
    private String testStatus(String engine){
        String dir=getPreferences(0).getString("test_logs_"+engine,"");
        if(dir.isEmpty())return "Ainda não testado";
        try{
            java.io.File f=new java.io.File(dir,"startup.txt");
            if(!f.isFile())return "Iniciado, sem confirmação";
            String text=GameData.read(f,256*1024);
            String expected=engine.equals("7")?"7.8.7":"8.5.0";
            boolean version=text.contains("FORJA_SELFTEST: actual="+expected);
            boolean complete=text.contains("FORJA_SELFTEST: dialogue_choice_completed");
            if(version&&complete)return "Versão e diálogo confirmados";
            if(version)return "Motor iniciou; escolha ainda não concluída";
            return "Iniciado, sem confirmação";
        }catch(Exception e){return "Relatório indisponível";}
    }
    private void chooseDiagnostic(){
        new AlertDialog.Builder(this).setTitle("Diagnóstico Ren’Py")
            .setItems(new String[]{"Última execução","Última execução do Ren’Py 8","Última execução do Ren’Py 7","Estado dos testes internos"},(d,w)->{
                if(w==0){showEngineReport(engineReport(true));return;}
                if(w==3){
                    showEngineReport("Ren’Py 8.5.0: "+testStatus("8")+"\nRen’Py 7.8.7: "+testStatus("7")+"\n\nA confirmação refere-se ao teste interno de diálogo e escolha; slots, controles e capturas devem ser testados separadamente.");
                    return;
                }
                String key=w==1?"8":"7";
                showEngineReport(readEngineReport(getPreferences(0).getString("engine_logs_"+key,""),
                    getPreferences(0).getLong("engine_launch_"+key,0),w==1?":renpy":":renpy7",true));
            }).show();
    }
    private void showEngineReport(String report){
        ScrollView sc=new ScrollView(this);TextView t=text(report,12,fg);t.setTextIsSelectable(true);t.setPadding(dp(12),dp(10),dp(12),dp(10));sc.addView(t);
        new AlertDialog.Builder(this).setTitle("Diagnóstico Ren’Py").setView(sc).setPositiveButton("Copiar",(d,w)->{
            ((android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("Diagnóstico Ren’Py",report));toast("Relatório copiado.");
        }).setNegativeButton("Fechar",null).show();
    }
    private void selfTest(){selfTest(false);}
    private void selfTest(boolean legacy){
        launchStarted=System.currentTimeMillis();
        if(scanning){toast("Tarefa em andamento.");return;}
        if(legacy&&!legacyAvailable()){toast("Motor 7 não disponível.");return;}
        try{launchEngine(RenPyGames.selfTest(this,legacy),null,legacy);}catch(Exception e){showLaunchFailure("Preparar teste interno",e);}
    }
    private void details(Game g){
        if("RPG Maker".equals(g.system)){rpgDetails(g);return;}
        ForjaLibraryDialogs ui=libraryDialogs();LinearLayout panel=ui.column();
        ui.property(panel,"Nome",g.name);ui.property(panel,"Plataforma",g.system);ui.property(panel,"Versão",g.version);ui.property(panel,"Origem",g.uri);ui.property(panel,"Sessões registradas",Long.toString(g.playCount));ui.property(panel,"Motor","Visual Novel".equals(g.system)?"Ren’Py 7 / 8":"Motor ainda não integrado.");
        ui.show(ui.builder("Propriedades").setView(ui.scroll(panel)).setPositiveButton("Fechar",null).setNegativeButton("Remover",(d,w)->confirmRemove(g)));
    }
    private void prepareRpgLaunch(Game g){
        if(scanning){toast("Tarefa em andamento.");return;}
        if(!RenPyGames.hasStorageAccess(this)){requestStorageAccess();return;}
        scanning=true;importStatus="Preparando configuração RGSS...";render();
        new Thread(()->{
            try{
                java.io.File config=RpgLaunchPlan.prepare(this,g);
                String report=GameData.read(config,65536);
                runOnUiThread(()->{if(!isFinishing()&&!isDestroyed()){
                    scanning=false;render();
                    new AlertDialog.Builder(this).setTitle("Configuração RGSS preparada")
                        .setMessage("O motor ainda está em teste. Nenhum jogo foi executado. Os arquivos originais ficam na pasta do jogo; os caminhos de Saves e Slots foram preparados separadamente.\n\n"+config.getAbsolutePath()+"\n\n"+report)
                        .setPositiveButton("OK",null).show();
                }});
            }catch(Exception e){runOnUiThread(()->{if(!isFinishing()&&!isDestroyed()){scanning=false;render();toast(e.getMessage()==null?e.toString():e.getMessage());}});}
        },"forja-rgss-plan").start();
    }
    private void prepareRpgData(Game g){
        if(scanning){toast("Tarefa em andamento.");return;}
        if(!RenPyGames.hasStorageAccess(this)){requestStorageAccess();return;}
        scanning=true;importStatus="Preparando dados RPG Maker...";render();
        new Thread(()->{
            try{
                java.io.File folder=RenPyGames.resolveExternalFolder(this,g.uri);
                String type=PcGameValidator.rpg(folder);
                if(type.isEmpty())throw new java.io.IOException(PcGameValidator.requirements("RPG Maker"));
                java.io.File home=GameData.ensure(this,g);
                String path=home.getAbsolutePath();
                runOnUiThread(()->{if(!isFinishing()&&!isDestroyed()){
                    scanning=false;render();
                    new AlertDialog.Builder(this).setTitle("Dados do jogo")
                        .setMessage(type+"\n"+path+"\n\nConfs, Saves e Slots preparados. Nenhum save original foi movido. ")
                        .setPositiveButton("Copiar caminho",(d,w)->((android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("Dados do jogo",path)))
                        .setNegativeButton("Fechar",null).show();
                }});
            }catch(Exception e){runOnUiThread(()->{if(!isFinishing()&&!isDestroyed()){scanning=false;render();toast(e.getMessage()==null?e.toString():e.getMessage());}});}
        },"forja-rpg-data").start();
    }
    private void openRpgLab(Game g){
        if(scanning){toast("Tarefa em andamento.");return;}
        if(!RenPyGames.hasStorageAccess(this)){requestStorageAccess();return;}
        scanning=true;importStatus="Identificando motor RPG Maker...";render();
        new Thread(()->{
            try{
                String kind=PcGameValidator.rpg(RenPyGames.resolveExternalFolder(this,g.uri));
                runOnUiThread(()->{
                    if(isFinishing()||isDestroyed())return;
                    scanning=false;render();
                    if(kind.equals("RPG Maker MV")||kind.equals("RPG Maker MZ")){
                        try{artworkCache.evictAll();startActivity(RpgModernActivity.intent(this,g));recordLaunch(g);}catch(Exception e){toast("Não foi possível iniciar o motor: "+e.getMessage());}
                    }else if(RpgLaunchPlan.generation(kind)>0)openRpgClassic(g);
                    else toast(kind.isEmpty()?"Pasta de jogo inválida.":"Motor ainda não integrado: "+kind);
                });
            }catch(Exception e){runOnUiThread(()->{if(!isFinishing()&&!isDestroyed()){scanning=false;render();toast(e.getMessage());}});}
        },"forja-rpg-engine").start();
    }
    private void openRpgClassic(Game g){
        if(!RenPyGames.hasStorageAccess(this)){requestStorageAccess();return;}
        try{artworkCache.evictAll();startActivity(RpgLabLaunch.intent(this,g.name,g.uri,false));recordLaunch(g);}
        catch(Exception e){toast("Não foi possível iniciar o motor: "+e.getMessage());}
    }
    private void rpgControlsConfig(Game g){
        if(scanning){toast("Tarefa em andamento.");return;}
        if(!RenPyGames.hasStorageAccess(this)){requestStorageAccess();return;}
        scanning=true;importStatus="Lendo configuração dos controles...";render();
        new Thread(()->{
            try{
                java.io.File original=RenPyGames.resolveExternalFolder(this,g.uri).getCanonicalFile();
                if(RpgLaunchPlan.generation(PcGameValidator.rpg(original))==0)throw new java.io.IOException("Apenas XP, VX e VX Ace.");
                java.io.File home=GameData.ensure(this,g).getCanonicalFile();
                String o=original.getPath(),h=home.getPath();
                if(o.equals(h)||o.startsWith(h+java.io.File.separator)||h.startsWith(o+java.io.File.separator))throw new java.io.IOException("Dados e jogo precisam ficar separados.");
                RpgControlSettings value;boolean invalid=false;
                try{value=RpgControlSettingsStore.read(home);}catch(Exception e){value=RpgControlSettings.DEFAULT;invalid=true;}
                final RpgControlSettings current=value;final boolean damaged=invalid;
                runOnUiThread(()->{
                    if(isFinishing()||isDestroyed())return;
                    scanning=false;render();
                    android.widget.LinearLayout panel=new android.widget.LinearLayout(this);
                    panel.setOrientation(android.widget.LinearLayout.VERTICAL);panel.setPadding(dp(18),dp(8),dp(18),dp(8));
                    android.widget.TextView sizeLabel=new android.widget.TextView(this);sizeLabel.setText("Tamanho dos controles");
                    panel.addView(sizeLabel);
                    android.widget.Spinner size=new android.widget.Spinner(this);
                    String[] sizeLabels={"Pequeno (80%)","Normal (100%)","Grande (120%)"};
                    android.widget.ArrayAdapter<String> sa=new android.widget.ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,sizeLabels);
                    size.setAdapter(sa);size.setSelection(current.sizePercent==80?0:current.sizePercent==120?2:1);panel.addView(size);
                    android.widget.TextView opacityLabel=new android.widget.TextView(this);opacityLabel.setText("Opacidade dos controles");panel.addView(opacityLabel);
                    android.widget.Spinner opacity=new android.widget.Spinner(this);
                    android.widget.ArrayAdapter<String> oa=new android.widget.ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,new String[]{"50%","75%","100%"});
                    opacity.setAdapter(oa);opacity.setSelection(current.opacityPercent==50?0:current.opacityPercent==75?1:2);panel.addView(opacity);
                    android.widget.CheckBox visible=new android.widget.CheckBox(this);visible.setText("Mostrar controles ao iniciar");visible.setChecked(current.visibleInitially);panel.addView(visible);
                    android.widget.TextView note=new android.widget.TextView(this);note.setText((damaged?"Configuração anterior inválida. Salvar substituirá somente esta configuração.\n\n":"")+"Aplicado na próxima abertura do jogo. Botão Forja e captura permanecem disponíveis.");panel.addView(note);
                    new AlertDialog.Builder(this).setTitle("Controles • "+g.name).setView(panel)
                        .setPositiveButton("Salvar",(d,w)->saveRpgControls(home,new RpgControlSettings(new int[]{80,100,120}[size.getSelectedItemPosition()],new int[]{50,75,100}[opacity.getSelectedItemPosition()],visible.isChecked())))
                        .setNeutralButton("Padrão",(d,w)->saveRpgControls(home,RpgControlSettings.DEFAULT))
                        .setNegativeButton("Cancelar",null).show();
                });
            }catch(Exception e){runOnUiThread(()->{if(!isFinishing()&&!isDestroyed()){scanning=false;render();toast(e.getMessage()==null?e.toString():e.getMessage());}});}
        },"forja-rgss-settings").start();
    }
    private void saveRpgControls(java.io.File home,RpgControlSettings settings){
        if(scanning)return;
        scanning=true;importStatus="Salvando configuração dos controles...";render();
        new Thread(()->{
            try{RpgControlSettingsStore.write(home,settings);
                runOnUiThread(()->{if(!isFinishing()&&!isDestroyed()){scanning=false;render();toast("Configuração salva para a próxima execução.");}});
            }catch(Exception e){runOnUiThread(()->{if(!isFinishing()&&!isDestroyed()){scanning=false;render();toast(e.getMessage()==null?e.toString():e.getMessage());}});}
        },"forja-rgss-settings-write").start();
    }
    private void openRpgRecovery(Game g){
        if(scanning)return;
        if(!RenPyGames.hasStorageAccess(this)){requestStorageAccess();return;}
        scanning=true;importStatus="Buscando recuperações RGSS...";render();
        new Thread(()->{
            try{
                java.io.File original=RenPyGames.resolveExternalFolder(this,g.uri).getCanonicalFile();
                int version=RpgLaunchPlan.generation(PcGameValidator.rpg(original));
                if(version==0)throw new java.io.IOException("Apenas XP, VX e VX Ace.");
                java.io.File home=GameData.ensure(this,g).getCanonicalFile();
                java.io.File root=ForjaFolders.dir(home,"Slots");
                java.io.File[] recovered=RpgClassicSlots.recoveries(root,version);
                runOnUiThread(()->{
                    if(isFinishing()||isDestroyed())return;
                    scanning=false;render();
                    if(recovered.length==0){toast("Crie uma recuperação pelo painel de slots do jogo primeiro.");return;}
                    String[] labels=new String[recovered.length];
                    java.text.DateFormat f=java.text.DateFormat.getDateTimeInstance();
                    for(int n=0;n<labels.length;n++)labels[n]=f.format(new java.util.Date(recovered[n].lastModified()))+" • "+recovered[n].getName().substring(12,20);
                    new AlertDialog.Builder(this).setTitle("Abrir recuperação • "+g.name).setItems(labels,(d,n)->
                        new AlertDialog.Builder(this).setMessage("Executar com estes saves separados? O progresso principal será preservado. Carregue pelo menu original do jogo. Novos saves convencionais ficarão nesta recuperação.")
                        .setPositiveButton("Executar",(x,y)->{
                            Intent i=RpgLabLaunch.intent(this,g.name,g.uri,false);
                            i.putExtra("forja_rgss_recovery",recovered[n].getName());
                            artworkCache.evictAll();startActivity(i);
                        }).setNegativeButton("Cancelar",null).show()).setNegativeButton("Fechar",null).show();
                });
            }catch(Exception e){runOnUiThread(()->{if(!isFinishing()&&!isDestroyed()){scanning=false;render();toast(e.getMessage());}});}
        },"forja-rgss-recovery").start();
    }
    private void rpgSaveCopies(Game g){
        if(scanning){toast("Tarefa em andamento.");return;}
        if(!RenPyGames.hasStorageAccess(this)){requestStorageAccess();return;}
        rpgCopyTask(g,null,false);
    }
    private void rpgCopyTask(Game g,String selected,boolean create){
        if(scanning)return;
        scanning=true;importStatus="Verificando cópias dos saves...";render();
        new Thread(()->{
            try{
                java.io.File original=RenPyGames.resolveExternalFolder(this,g.uri).getCanonicalFile();
                int version=RpgLaunchPlan.generation(PcGameValidator.rpg(original));
                if(version==0)throw new java.io.IOException("Apenas XP, VX e VX Ace.");
                java.io.File home=GameData.ensure(this,g).getCanonicalFile();
                String o=original.getPath(),h=home.getPath();
                if(o.equals(h)||o.startsWith(h+java.io.File.separator)||h.startsWith(o+java.io.File.separator))throw new java.io.IOException("Dados e jogo precisam ficar separados.");
                java.io.File saves=ForjaFolders.dir(home,"Saves"),slots=ForjaFolders.dir(home,"Slots");
                String result=create?"Cópia criada em "+RpgSaveCopies.create(saves,slots,version).getAbsolutePath():selected!=null?"Recuperação criada em "+RpgSaveCopies.recover(slots,selected,version).getAbsolutePath():null;
                java.io.File[] copies=RpgSaveCopies.list(slots);
                runOnUiThread(()->{
                    if(isFinishing()||isDestroyed())return;
                    scanning=false;render();
                    if(result!=null){
                        new AlertDialog.Builder(this).setTitle("Cópia verificada").setMessage(result+"\n\nOs saves ativos e o jogo original não foram substituídos.").setPositiveButton("OK",(d,w)->rpgSaveCopies(g)).show();
                        return;
                    }
                    String[] labels=new String[copies.length];
                    java.text.DateFormat format=java.text.DateFormat.getDateTimeInstance();
                    for(int n=0;n<copies.length;n++)labels[n]=format.format(new java.util.Date(copies[n].lastModified()))+" • "+copies[n].getName().substring(5,13);
                    AlertDialog.Builder dialog=new AlertDialog.Builder(this).setTitle("Cópias dos saves • "+g.name)
                        .setPositiveButton("Criar cópia",(d,w)->rpgCopyTask(g,null,true)).setNegativeButton("Fechar",null);
                    if(copies.length==0)dialog.setMessage("Nenhuma cópia. Salve pelo menu do jogo e encerre antes de criar a cópia.");
                    else dialog.setItems(labels,(d,n)->new AlertDialog.Builder(this).setTitle("Recuperar cópia")
                        .setMessage("Verificar e extrair esta cópia em uma pasta nova dentro de Slots? Nenhum save ativo será substituído. Não é um save state.")
                        .setPositiveButton("Recuperar",(x,y)->rpgCopyTask(g,copies[n].getName(),false)).setNegativeButton("Cancelar",null).show());
                    dialog.show();
                });
            }catch(Exception e){runOnUiThread(()->{if(!isFinishing()&&!isDestroyed()){scanning=false;render();toast(e.getMessage()==null?e.toString():e.getMessage());}});}
        },"forja-rpg-copies").start();
    }
    private void rpgDetails(Game g){
        if(scanning){toast("Tarefa em andamento.");return;}
        if(!RenPyGames.hasStorageAccess(this)){requestStorageAccess();return;}
        scanning=true;importStatus="Identificando RPG Maker...";render();
        new Thread(()->{
            String report;
            try{
                java.io.File folder=RenPyGames.resolveExternalFolder(this,g.uri);
                String type=PcGameValidator.rpg(folder);
                String version=type.isEmpty()?"Pasta não reconhecida":type;
                String family=type.equals("RPG Maker XP")?"RGSS1":type.equals("RPG Maker VX")?"RGSS2":type.equals("RPG Maker VX Ace")?"RGSS3":type.equals("RPG Maker MV")||type.equals("RPG Maker MZ")?"JavaScript":type.equals("RPG Maker 2000/2003")?"RPG_RT":"Desconhecido";
                report="Motor identificado: "+version+"\nFamília: "+family+"\nPasta: "+folder.getAbsolutePath()+"\n\n"+(type.isEmpty()?PcGameValidator.requirements("RPG Maker"):"XP, VX, VX Ace, MV e MZ: execução local. Outros motores ainda não executam.");
            }catch(Exception e){report="Não foi possível identificar: "+e.getMessage();}
            final String result=report;
            runOnUiThread(()->{if(!isFinishing()&&!isDestroyed()){
                scanning=false;render();
                ForjaLibraryDialogs ui=libraryDialogs();LinearLayout panel=ui.column();ui.property(panel,"Nome",g.name);ui.property(panel,"Plataforma",g.system);ui.property(panel,"Identificação e origem",result);ui.show(ui.builder("Propriedades").setView(ui.scroll(panel)).setPositiveButton("Fechar",null));
            }});
        },"forja-rpg-details").start();
    }
    // Section labels are not clickable. All actions retain their existing handlers.
    private void groupedMenu(String title,java.util.List<String> entries,java.util.function.Consumer<String> selected){
        android.widget.BaseAdapter adapter=new android.widget.BaseAdapter(){
            public int getCount(){return entries.size();}
            public Object getItem(int position){return entries.get(position);}
            public long getItemId(int position){return position;}
            public boolean areAllItemsEnabled(){return false;}
            public boolean isEnabled(int position){return !entries.get(position).startsWith("# ");}
            public View getView(int position,View reusable,ViewGroup parent){
                String label=entries.get(position);boolean heading=label.startsWith("# ");
                TextView v=reusable instanceof TextView?(TextView)reusable:new TextView(MainActivity.this);
                v.setGravity(Gravity.CENTER_VERTICAL);v.setText(heading?label.substring(2):label);
                v.setTextSize(heading?12:14);v.setTextColor(heading?gold:fg);
                v.setTypeface(null,heading?android.graphics.Typeface.BOLD:android.graphics.Typeface.NORMAL);
                v.setMinHeight(dp(heading?30:44));v.setPadding(dp(18),dp(heading?10:4),dp(18),dp(4));
                v.setCompoundDrawables(null,null,null,null);
                if(!heading){
                    int iconId=getResources().getIdentifier("forja_ui_"+referenceMenuIcon(label),"drawable",getPackageName());
                    android.graphics.drawable.Drawable image=getDrawable(iconId!=0?iconId:menuIcon(label));
                    if(image!=null){image=image.mutate();image.setTint(gold);image.setBounds(0,0,dp(20),dp(20));v.setCompoundDrawables(image,null,null,null);v.setCompoundDrawablePadding(dp(12));}
                }
                return v;
            }
        };
        ForjaLibraryDialogs ui=libraryDialogs();ui.show(ui.builder(title).setAdapter(adapter,(dialog,position)->{
            if(adapter.isEnabled(position))selected.accept(entries.get(position));
        }).setNegativeButton("Fechar",null));
    }
    private String referenceMenuIcon(String label){
        if("Visualização".equals(label))return "grid";
        String l=label.toLowerCase(java.util.Locale.ROOT);
        if(l.startsWith("pesquisar")||l.startsWith("buscar"))return "search";
        if(l.startsWith("limpar")||l.startsWith("atualizar"))return "restart";
        if(l.startsWith("executar")||l.startsWith("testar"))return "play";
        if(l.contains("capa")||l.contains("logos"))return "screen";
        if(l.contains("saves")||l.contains("recuperação"))return "save";
        if(l.startsWith("propriedades")||l.startsWith("sobre"))return "info";
        if(l.contains("favorito"))return "star";
        if(l.contains("biblioteca"))return "library";
        return ForjaVisual.rowIcon(label);
    }
    private int menuIcon(String label){
        if(label.startsWith("Pesquisar")||label.startsWith("Buscar"))return android.R.drawable.ic_menu_search;
        if(label.startsWith("Limpar")||label.startsWith("Usar configuração"))return android.R.drawable.ic_menu_revert;
        if(label.startsWith("Adicionar")||label.startsWith("Criar"))return android.R.drawable.ic_input_add;
        if(label.startsWith("Remover"))return android.R.drawable.ic_menu_delete;
        if(label.contains("capa")||label.contains("logos"))return android.R.drawable.ic_menu_gallery;
        if(label.contains("saves")||label.contains("recuperação"))return android.R.drawable.ic_menu_save;
        if(label.startsWith("Propriedades")||label.startsWith("Sobre")||label.startsWith("Motores"))return android.R.drawable.ic_menu_info_details;
        if(label.contains("tradução")||label.contains("dados")||label.startsWith("Importar"))return android.R.drawable.ic_menu_upload;
        if(label.startsWith("Executar")||label.startsWith("Testar"))return android.R.drawable.ic_media_play;
        if(label.contains("pasta")||label.contains("Pasta")||label.contains("biblioteca"))return android.R.drawable.ic_menu_agenda;
        return android.R.drawable.ic_menu_manage;
    }
    private void options(){
        ArrayList<String> actions=new ArrayList<>();
        actions.add("Atualizar biblioteca");actions.add("Visualização");actions.add("Ordenar");actions.add("Filtrar plataformas");if(system!=null)actions.add("Configurações do console");if(!filter.isEmpty()||globalSearch)actions.add("Limpar filtro");
        popupLibraryMenu(actions,choice->{
            if(choice.equals("Atualizar biblioteca"))scanMenu();
            else if(choice.equals("Visualização"))viewDialog();
            else if(choice.equals("Ordenar"))sortDialog();
            else if(choice.equals("Filtrar plataformas"))platformFilter();
            else if(choice.equals("Configurações do console")){settingsConsole=system;openSection("consoleSettings");}
            else if(choice.equals("Limpar filtro")){filter="";globalSearch=false;inlineSearch=false;render();}
        });
    }
    private void popupLibraryMenu(ArrayList<String> entries,java.util.function.Consumer<String> selected){
        if(optionsAnchor==null||!optionsAnchor.isAttachedToWindow()){groupedMenu("Opções",entries,selected);return;}
        LinearLayout list=column();list.setPadding(0,dp(4),0,dp(4));
        ScrollView scroll=new ScrollView(this);scroll.addView(list);scroll.setBackground(ForjaVisual.surface(this,0xff2c2c2c,3,0xff554b35));
        android.widget.PopupWindow popup=new android.widget.PopupWindow(scroll,Math.min(dp(280),getResources().getDisplayMetrics().widthPixels-dp(16)),-2,true);popup.setBackgroundDrawable(ForjaVisual.surface(this,0xff2c2c2c,3,0xff554b35));popup.setOutsideTouchable(true);popup.setElevation(dp(8));
        for(String label:entries){LinearLayout r=row();r.setPadding(dp(13),0,dp(13),0);r.addView(ForjaVisual.icon(this,referenceMenuIcon(label),gold),new LinearLayout.LayoutParams(dp(18),dp(18)));TextView name=text(label,13,fg);name.setPadding(dp(12),0,0,0);r.addView(name,new LinearLayout.LayoutParams(0,dp(40),1));r.setContentDescription(label);r.setFocusable(true);r.setOnClickListener(v->{popup.dismiss();selected.accept(label);});list.addView(r);}
        popup.showAsDropDown(optionsAnchor,0,0,Gravity.END);
    }
    private void viewDialog(){
        String key=viewSection();final int[] chosen={viewOptions.mode(key)};LinearLayout panel=column();panel.setPadding(dp(12),dp(6),dp(12),dp(8));
        ArrayList<LinearLayout> cards=new ArrayList<>();ArrayList<Integer> modes=new ArrayList<>();
        for(int group=0;group<2;group++){
            TextView heading=text(group==0?"Lista":"Grade",13,gold);heading.setPadding(0,dp(6),0,dp(5));panel.addView(heading);
            LinearLayout row=row();panel.addView(row);
            for(int size=2;size>=0;size--){final int mode=group*3+size;LinearLayout cell=column();cell.setGravity(Gravity.CENTER);cell.setPadding(dp(4),dp(6),dp(4),dp(6));cell.setBackground(ForjaVisual.press(this,0xff232323,5,mode==chosen[0]?gold:0xff494949));
                cell.addView(new ViewPreview(mode),new LinearLayout.LayoutParams(-1,dp(50)));TextView caption=text(new String[]{"Pequena","Média","Grande"}[size],12,fg);caption.setGravity(Gravity.CENTER);cell.addView(caption);cards.add(cell);modes.add(mode);
                cell.setFocusable(true);cell.setContentDescription(ForjaLibraryView.MODES[mode]);cell.setOnClickListener(v->{chosen[0]=mode;for(int i=0;i<cards.size();i++)cards.get(i).setBackground(ForjaVisual.press(this,0xff232323,5,modes.get(i)==mode?gold:0xff494949));});
                LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.setMargins(dp(3),0,dp(3),0);row.addView(cell,lp);
            }
        }
        TextView note=text("A preferência é salva separadamente nesta tela.",11,ForjaVisual.MUTED);note.setPadding(0,dp(8),0,0);panel.addView(note);
        ForjaLibraryDialogs ui=libraryDialogs();ui.show(ui.builder("Visualização").setView(ui.scroll(panel)).setNegativeButton("Cancelar",null).setPositiveButton("Aplicar",(d,w)->{viewOptions.mode(key,chosen[0]);render();}));
    }
    private final class ViewPreview extends View{
        private final int mode;private final android.graphics.Paint paint=new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        ViewPreview(int m){super(MainActivity.this);mode=m;setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);}
        @Override protected void onDraw(android.graphics.Canvas c){super.onDraw(c);float w=getWidth(),h=getHeight(),gap=dp(3);int rows=mode%3==0?4:mode%3==1?3:2,cols=mode<3?1:mode%3==0?4:mode%3==1?3:2;
            if(mode>=3)rows=mode%3==0?3:2;float cw=(w-gap*(cols+1))/cols,ch=(h-gap*(rows+1))/rows;paint.setColor(0xff777167);
            for(int y=0;y<rows;y++)for(int x=0;x<cols;x++){float l=gap+x*(cw+gap),t=gap+y*(ch+gap);paint.setColor(0xff5b5750);c.drawRoundRect(l,t,l+cw,t+ch,2,2,paint);paint.setColor(0xffbcb9b1);if(mode<3){c.drawRect(l+2,t+2,l+cw*.25f,t+ch-2,paint);c.drawRect(l+cw*.32f,t+ch*.25f,l+cw*.85f,t+ch*.4f,paint);c.drawRect(l+cw*.32f,t+ch*.65f,l+cw*.65f,t+ch*.8f,paint);}else{c.drawRect(l+2,t+2,l+cw-2,t+ch*.66f,paint);c.drawRect(l+2,t+ch*.8f,l+cw*.8f,t+ch*.9f,paint);}}
        }
    }
    private void sortDialog(){
        String key=viewSection();boolean cat=ForjaLibraryGeometry.categories(key),history=!globalSearch&&system==null&&libraryTab==ForjaLibraryChrome.HISTORY;
        String[] labels=cat?new String[]{"Ordem padrão","Nome","Quantidade de jogos"}:ForjaLibraryView.SORTS;final int[] choice={cat?viewOptions.categorySort(key):viewOptions.sort(key,history)};
        LinearLayout panel=column();panel.setPadding(dp(12),dp(4),dp(12),dp(4));panel.addView(text("Ordenar por",13,gold));
        RadioGroup fields=new RadioGroup(this);for(int i=0;i<labels.length;i++){RadioButton r=new RadioButton(this);r.setId(View.generateViewId());r.setText(labels[i]);r.setTextSize(14);r.setTag(i);fields.addView(r);if(i==choice[0])fields.check(r.getId());}
        fields.setOnCheckedChangeListener((g,id)->{View v=g.findViewById(id);if(v!=null)choice[0]=(Integer)v.getTag();});panel.addView(fields);
        panel.addView(text("Direção",13,gold));RadioGroup directions=new RadioGroup(this);directions.setOrientation(RadioGroup.HORIZONTAL);RadioButton asc=new RadioButton(this),desc=new RadioButton(this);asc.setId(View.generateViewId());desc.setId(View.generateViewId());asc.setText("↑ Crescente");desc.setText("↓ Decrescente");directions.addView(asc);directions.addView(desc);directions.check((cat?viewOptions.categoryDescending(key):viewOptions.descending(key,history))?desc.getId():asc.getId());panel.addView(directions);
        ScrollView scroll=new ScrollView(this);scroll.addView(panel);ForjaLibraryDialogs ui=libraryDialogs();ui.show(ui.builder("Ordenar").setView(scroll).setNegativeButton("Cancelar",null).setPositiveButton("Aplicar",(d,w)->{boolean reverse=directions.getCheckedRadioButtonId()==desc.getId();if(cat)viewOptions.categorySort(key,choice[0],reverse);else viewOptions.sort(key,choice[0],reverse);render();}));
    }
    private void platformFilter(){
        ForjaLibraryDialogs ui=libraryDialogs();Set<String> draft=new HashSet<>(hiddenPlatforms);LinearLayout content=ui.column();EditText search=new EditText(this);search.setSingleLine();search.setTextSize(14);search.setHint("Pesquisar fabricante ou console");content.addView(search,new LinearLayout.LayoutParams(-1,dp(48)));LinearLayout entries=ui.column();content.addView(ui.scroll(entries),new LinearLayout.LayoutParams(-1,Math.min(dp(compactLibrary()?140:360),getResources().getDisplayMetrics().heightPixels/2)));
        Runnable draw=()->{entries.removeAllViews();String q=search.getText().toString().trim().toLowerCase(Locale.ROOT);for(String manufacturer:new String[]{"Nintendo","Sony","Atari","SEGA","PC","Celular"})for(String[] group:Systems.GROUPS){if(!manufacturer.equals(group[0]))continue;boolean added=false;for(int i=1;i<group.length;i++){final String name=group[i];if(!(displayFamily(manufacturer)+" "+name).toLowerCase(Locale.ROOT).contains(q))continue;if(!added){entries.addView(ui.title(displayFamily(manufacturer)));added=true;}CheckBox check=new CheckBox(this);check.setText(name);check.setTextSize(14);check.setChecked(!draft.contains(name));check.setOnCheckedChangeListener((button,checked)->{if(checked)draft.remove(name);else draft.add(name);});entries.addView(check,new LinearLayout.LayoutParams(-1,dp(44)));}}if(entries.getChildCount()==0)entries.addView(ui.title("Nenhuma plataforma encontrada."));};
        search.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int c,int f){}public void onTextChanged(CharSequence s,int a,int b,int c){draw.run();}public void afterTextChanged(android.text.Editable e){}});
        draw.run();AlertDialog dialog=ui.builder("Filtrar plataformas").setView(content).setNegativeButton("Cancelar",null).setNeutralButton("Mostrar todas",null).setPositiveButton("Aplicar",(d,w)->{hiddenPlatforms=new HashSet<>(draft);viewOptions.hidden(hiddenPlatforms);render();}).create();ui.show(dialog);dialog.getButton(DialogInterface.BUTTON_NEUTRAL).setOnClickListener(v->{draft.clear();draw.run();});dialog.getWindow().setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
    }
    private void settings(){openSection("settings");}
    private void emulatorSettings(){
        if("RPG Maker".equals(system)){
            new AlertDialog.Builder(this).setTitle("Configurações • RPG Maker").setNeutralButton("Desempenho",(d,w)->new AlertDialog.Builder(this).setTitle("Desempenho • RPG Maker").setItems(new String[]{"XP/VX/Ace","MV/MZ"},(x,y)->{if(y==0)RpgClassicPerformance.editGeneral(this);else RpgModernPerformance.editGeneral(this);}).show()).setMessage("Reconhecimento de XP, VX, VX Ace, MV, MZ e 2000/2003 disponível.\n\nMotores XP, VX, VX Ace, MV e MZ disponíveis. Plugins de PC podem ser incompatíveis. Faça backup dos dados importantes; scripts personalizados podem escrever na pasta original. As opções de cada jogo ficam na biblioteca; saves personalizados podem exigir tratamento próprio.").setPositiveButton("OK",null).show();return;
        }
        if(!"Visual Novel".equals(system)){
            new AlertDialog.Builder(this).setTitle("Configurações • "+system).setMessage("Motor ainda não integrado.").setPositiveButton("OK",null).show();return;
        }
        ArrayList<String> menu=new ArrayList<>(Arrays.asList("Desempenho e animações","Importar botões virtuais (ZIP)","Testar Ren’Py 8.5","Diagnóstico Ren’Py","Motores disponíveis"));
        if(legacyAvailable())menu.add("Testar Ren’Py 7.8.7");
        new AlertDialog.Builder(this).setTitle("Configurações gerais • Visual Novel")
            .setItems(menu.toArray(new String[0]),(d,w)->{
                switch(w){
                    case 0:editRenPyConfig(null);break;
                    case 1:pickButtons();break;
                    case 2:selfTest(false);break;
                    case 3:chooseDiagnostic();break;
                    case 4:new AlertDialog.Builder(this).setTitle("Motores de Visual Novel")
                        .setMessage("Ren’Py 8.5.0: motor padrão.\n"+(legacyAvailable()?"Ren’Py 7.8.7: motor alternativo. Pode recompilar scripts na pasta original; mantenha backup. Use Motor do jogo nos três pontinhos para escolher 7, 8 ou Automático. Saves e slots separados.":"Ren’Py 7.8.7: não incluído neste APK.")).setPositiveButton("OK",null).show();break;
                    case 5:if(legacyAvailable())selfTest(true);break;
                }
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
        boolean rpg="RPG Maker".equals(g.system);
        if(vn||rpg){items.add("# Tradução");items.add("Central de tradução");items.add("# Configurações");items.add("Configurações do jogo");}
        if(vn){items.add("# Dados do jogo");items.add("Vincular dados existentes");}
        if(rpg){items.add("# Dados e salvamentos");items.add("Preparar pasta de dados");items.add("Cópias dos saves");items.add("Abrir recuperação RGSS");items.add("Vincular dados existentes");}
        items.add("# Capa e biblioteca");items.add(g.favorite?"Remover dos favoritos":"Adicionar aos favoritos");items.add("Escolher capa");if(PcGameValidator.pc(g.system))items.add("Buscar capa local");if(coverFile(g).isFile())items.add("Remover capa");items.add("Propriedades");items.add("Remover da biblioteca");
        groupedMenu(g.name,items,choice->{
            if(choice.equals("Adicionar aos favoritos")||choice.equals("Remover dos favoritos")){g.favorite=!g.favorite;save();render();}
            else if(choice.equals("Central de tradução"))translationOptions(g);
            else if(choice.equals("Configurações do jogo"))openGameSettings(g);
            else if(choice.equals("Criar configuração")||choice.equals("Editar configuração"))editRenPyConfig(g);
            else if(choice.equals("Usar configuração geral")){
                new AlertDialog.Builder(this).setMessage("Excluir a configuração própria e voltar a usar as opções gerais deste emulador?")
                    .setPositiveButton("Confirmar",(x,y)->{try{GameData.clearConfig(this,g);render();}catch(Exception e){toast(e.getMessage());}})
                    .setNegativeButton("Cancelar",null).show();
            }else if(choice.equals("Motor do jogo"))chooseEngine(g);else if(choice.equals("Executar com Ren’Py 7")){
                playRenPy(g,RenPyEngineChoice.LEGACY);
            }else if(choice.equals("Compatibilidade MV/MZ"))RpgModernConfig.edit(this,g);else if(choice.equals("Desempenho MV/MZ"))RpgModernPerformance.editGame(this,g);else if(choice.equals("Desempenho XP/VX/Ace"))RpgClassicPerformance.editGame(this,g.name,g.uri);else if(choice.equals("Preferências dos controles RGSS"))rpgControlsConfig(g);else if(choice.equals("Cópias dos saves"))rpgSaveCopies(g);else if(choice.equals("Abrir recuperação RGSS"))openRpgRecovery(g);else if(choice.equals("Preparar configuração RGSS"))prepareRpgLaunch(g);else if(choice.equals("Preparar pasta de dados"))prepareRpgData(g);else if(choice.equals("Vincular dados existentes"))linkData(g);else if(choice.equals("Escolher capa"))pickCover(g);else if(choice.equals("Buscar capa local")){coverAttempts.remove(coverKey(g));autoCoverFile(g).delete();artworkCache.evictAll();queueAutoCover(g);toast("Buscando capa nos arquivos locais.");}else if(choice.equals("Remover capa")){if(coverFile(g).delete()){artworkCache.evictAll();render();}else toast("Não foi possível remover a capa.");}else if(choice.equals("Remover da biblioteca"))confirmRemove(g);else if(choice.equals("Propriedades"))details(g);
        });
    }
    private void translationMessage(String message){
        if(translationStatus!=null)translationStatus.setText(message);
    }
    private void ensureTranslationPanel(Game g){
        if(translationPanel==null||!translationPanel.isShowing())translationOptions(g);
    }
    private TextView translationButton(LinearLayout form,String label,int icon,Runnable click){
        TextView button=item(label,fg,12);button.setTextSize(compactLibrary()?13:15);button.setMinHeight(dp(compactLibrary()?38:48));button.setBackground(ForjaVisual.press(this,0xff2c2c2c,0,0));
        String key=label.startsWith("Exportar")?"upload":label.startsWith("Importar")?"download":label.startsWith("Copiar")?"key":label.startsWith("Preparar")?"folder":"globe";int res=getResources().getIdentifier("forja_ui_"+key,"drawable",getPackageName());android.graphics.drawable.Drawable d=getDrawable(res!=0?res:icon);
        if(d!=null){d=d.mutate();d.setTint(gold);d.setBounds(0,0,dp(20),dp(20));button.setCompoundDrawables(d,null,null,null);button.setCompoundDrawablePadding(dp(10));}
        button.setOnClickListener(v->click.run());form.addView(button);return button;
    }
    private void updateTranslationPanel(Game g){
        if(translationToggle==null)return;
        try{
            java.io.File dir=ForjaTranslations.folder(this,g);
            int saved=ForjaTranslations.patch(dir).length();
            boolean enabled=ForjaTranslations.enabled(dir);
            translationToggle.setText(enabled?"Desativar tradução":"Ativar tradução");
            boolean hasCatalog=ForjaTranslations.file(dir,"catalog.json").isFile()||ForjaTranslations.file(dir,"rgss-catalog.hex").isFile();
            String msg=(enabled?"Tradução ativada":"Tradução desativada")+" • "+saved+" textos importados.\n"+(hasCatalog?"Catálogo encontrado.":"Catálogo ainda não preparado.");
            if(saved==0)msg+=" Nenhum texto importado ou aplicado. Consulte a central local para gerenciar modelos.";
            if("Visual Novel".equals(g.system)){
                java.io.File home=dir.getParentFile().getParentFile();
                java.io.File a=new java.io.File(home,"logs/translation-status.json"),b=new java.io.File(home,"logs-renpy7/translation-status.json");
                java.io.File report=a.lastModified()>=b.lastModified()?a:b;
                if(report.isFile())try{
                    JSONObject stats=new JSONObject(GameData.read(report,4096));
                    msg+="\nÚltima sessão: "+stats.optInt("loaded")+" textos carregados, "+stats.optInt("say_hits")+" correspondências em diálogo, "+stats.optInt("ui_hits")+" na interface.";
                    String error=stats.optString("error");if(!error.isEmpty()&&!error.equals("basic_dictionary_only"))msg+=" Erro: "+error;
                }catch(Exception ignored){}
            }
            translationMessage(msg);
        }catch(Exception e){translationMessage("Tradução: "+e.getMessage());}
    }
    private String translationName(Game g){return g.name.replaceAll("[^\\p{L}\\p{N} ._-]","_")+" - Traduzir.zip";}
    private void translationOptions(Game g){
        if(scanning||ForjaTranslationCenter.working()){toast("Tarefa em andamento.");return;}
        if(!RenPyGames.hasStorageAccess(this)){requestStorageAccess();return;}
        if(translationPanel!=null&&translationPanel.isShowing())return;
        LinearLayout form=column();form.setPadding(dp(14),dp(8),dp(14),dp(12));
        LinearLayout header=row();TextView title=text("Central de tradução",16,gold);header.addView(title,new LinearLayout.LayoutParams(0,dp(40),1));
        TextView close=action("×",()->{if(translationBusy){translationMessage("Operação em andamento.");return;}if(translationPanel!=null)translationPanel.dismiss();});
        close.setTextSize(24);close.setContentDescription("Fechar");header.addView(close,new LinearLayout.LayoutParams(dp(40),dp(40)));form.addView(header);
        form.addView(text(g.name,15,fg));line(form);
        translationToggle=translationButton(form,"Ativar tradução",android.R.drawable.ic_menu_preferences,()->{
            if(translationBusy)return;
            try{java.io.File dir=ForjaTranslations.folder(this,g);ForjaTranslations.enable(dir,!ForjaTranslations.enabled(dir));updateTranslationPanel(g);translationStatus.append("\nAplicado na próxima abertura.");}
            catch(Exception e){translationMessage(e.getMessage());}
        });
        translationStatus=text("",13,fg);translationStatus.setPadding(dp(8),dp(8),dp(8),dp(8));form.addView(translationStatus);line(form);
        form.addView(item("CATÁLOGO DO JOGO",gold,8));
        translationButton(form,"Preparar / extrair diálogos",android.R.drawable.ic_menu_agenda,()->{if(translationBusy||ForjaTranslationCenter.working())return;catalogOnly=true;prepareExport(g,false);});
        form.addView(item("TRADUÇÃO POR IA EXTERNA • PT-BR",gold,8));
        translationButton(form,"Exportar textos em ZIP",android.R.drawable.ic_menu_share,()->chooseTranslationExport(g));
        translationButton(form,"Exportar correção do traduzido",android.R.drawable.ic_menu_edit,()->chooseExportDestination(g,ForjaTranslationStudio.REVIEW));
        translationButton(form,"Copiar comando",android.R.drawable.ic_menu_edit,()->{
            if(translationBusy)return;
            ((android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("Forja — comando IA",TRANSLATION_COMMAND));
            translationMessage("Comando copiado!");
        });
        line(form);
        form.addView(item("IMPORTAR",gold,8));
        translationButton(form,"Importar tradução (ZIP)",android.R.drawable.ic_menu_upload,()->{
            if(translationBusy)return;
            pendingTranslation=g;Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("*/*");startActivityForResult(i,TRANSLATION_IMPORT);
        });
        line(form);
        form.addView(item("TRADUÇÃO LOCAL",gold,8));
        translationButton(form,"Tradução offline, revisão e histórico",android.R.drawable.ic_menu_manage,()->{
            if(translationBusy||ForjaTranslationCenter.working())return;
            studioAfterExtract=true;prepareExport(g,false);
        });
        ScrollView scroll=new ScrollView(this);scroll.addView(form);
        translationPanel=new AlertDialog.Builder(this).setView(scroll).create();
        translationPanel.setCancelable(false);translationPanel.setCanceledOnTouchOutside(false);
        translationPanel.setOnDismissListener(d->{translationPanel=null;translationStatus=null;translationToggle=null;});
        libraryDialogs().show(translationPanel);updateTranslationPanel(g);
    }
    private void chooseTranslationExport(Game g){
        if(translationBusy||ForjaTranslationCenter.working())return;
        String[] labels={"Traduzir somente textos faltantes","Retraduzir do catálogo original"};
        String[] modes={ForjaTranslationStudio.MISSING,ForjaTranslationStudio.ORIGINAL};
        new AlertDialog.Builder(this).setTitle("Exportar tradução").setItems(labels,(d,w)->chooseExportDestination(g,modes[w])).setNegativeButton("Cancelar",null).show();
    }
    private void chooseExportDestination(Game g,String mode){
        if(translationBusy||ForjaTranslationCenter.working())return;
        groupedMenu("Destino do ZIP",Arrays.asList("Salvar no Forja","Escolher pasta"),choice->{exportMode=mode;prepareExport(g,choice.equals("Salvar no Forja"));});
    }
    private void prepareExport(Game g,boolean quick){
        if(translationBusy||ForjaTranslationCenter.working())return;
        translationBusy=true;translationMessage("Preparando textos...");
        new Thread(()->{
            try{
                java.io.File dir=ForjaTranslations.folder(this,g);
                // Reuse a valid catalog so previous ZIPs remain importable.
                if(ForjaTranslations.file(dir,"catalog.json").isFile()||ForjaTranslations.file(dir,"rgss-catalog.hex").isFile()){
                    ForjaTranslations.catalog(dir);runOnUiThread(()->{translationBusy=false;finishExportChoice(g,quick);});return;
                }
                if("Visual Novel".equals(g.system)){
                    RenPyGames.Prepared p=RenPyGames.prepare(this,g);
                    String detected=RenPyGames.detectedVersion(p.game),choice=GameData.engineChoice(p.saves.getParentFile());
                    boolean legacy=RenPyEngineChoice.useLegacy(choice,detected,legacyAvailable());
                    java.io.File isolated=ForjaFolders.dir(getFilesDir(),"forja-games");
                    isolated=ForjaFolders.dir(isolated,"extract-"+java.util.UUID.randomUUID());
                    java.io.File saveDir=ForjaFolders.dir(isolated,"Saves");
                    if(legacy)saveDir=ForjaFolders.dir(saveDir,"RenPy7");
                    java.io.File status=ForjaTranslations.file(dir,"extract-result.json");
                    if(status.exists()&&!status.delete())throw new java.io.IOException("Não foi possível limpar o resultado anterior.");
                    Intent i=new Intent();i.setClassName(getPackageName(),legacy?"org.renpy.android.ForjaLegacyActivity":"org.renpy.android.PythonSDLActivity");
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);i.putExtra("forja_extract_only",true);i.putExtra("forja_game_dir",p.game.getAbsolutePath());i.putExtra("forja_save_dir",saveDir.getAbsolutePath());
                    i.putExtra("forja_source_uri",p.sourceUri);i.putExtra("forja_translation_dir",dir.getAbsolutePath());i.putExtra("forja_config","{}");i.putExtra("forja_general_config","{}");
                    runOnUiThread(()->startExtraction(g,quick,i));return;
                }
                java.io.File original=RenPyGames.resolveExternalFolder(this,g.uri).getCanonicalFile();
                String kind=PcGameValidator.rpg(original);
                if(kind.equals("RPG Maker MV")||kind.equals("RPG Maker MZ")){
                    RpgWebFiles files=new RpgWebFiles(original,RenPyGames.digest(dir.getCanonicalPath()));
                    RpgModernTranslations.extract(files,dir);
                    runOnUiThread(()->{translationBusy=false;finishExportChoice(g,quick);});return;
                }
                if(RpgLaunchPlan.generation(kind)>0){
                    Intent i=RpgLabLaunch.intent(this,g.name,g.uri,false).putExtra("forja_extract_only",true);
                    runOnUiThread(()->startExtraction(g,quick,i));return;
                }
                throw new java.io.IOException("Motor não compatível com a extração.");
            }catch(Exception e){runOnUiThread(()->{translationBusy=false;studioAfterExtract=false;catalogOnly=false;translationMessage("Tradução: "+e.getMessage());});}
        },"forja-prepare-export").start();
    }
    private void startExtraction(Game g,boolean quick,Intent i){
        if(isFinishing()||isDestroyed()){translationBusy=false;return;}
        pendingExtraction=g;extractionQuick=quick;extractionLaunched=true;
        try{translationMessage("Extraindo pelo motor interno; a partida não será iniciada.");startActivity(i);}
        catch(Exception e){extractionLaunched=false;pendingExtraction=null;translationBusy=false;studioAfterExtract=false;catalogOnly=false;translationMessage("Extração: "+e.getMessage());}
    }
    private void finishExportChoice(Game g,boolean quick){
        if(isFinishing()||isDestroyed())return;
        ensureTranslationPanel(g);
        if(catalogOnly){catalogOnly=false;studioAfterExtract=false;updateTranslationPanel(g);translationMessage("Catálogo disponível. Exporte os textos ou revise a tradução. O catálogo existente foi preservado.");return;}
        if(studioAfterExtract){
            studioAfterExtract=false;translationBusy=true;
            try{
                new ForjaTranslationCenter(this,ForjaTranslations.folder(this,g),"RPG Maker".equals(g.system),()->{
                    translationBusy=false;if(!isFinishing()&&!isDestroyed())updateTranslationPanel(g);
                }).show();
            }catch(Exception e){translationBusy=false;translationMessage("Central: "+e.getMessage());}
            return;
        }
        if(quick){quickExport(g);return;}
        pendingTranslation=g;
        Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("application/zip");i.putExtra(Intent.EXTRA_TITLE,translationName(g));startActivityForResult(i,TRANSLATION_EXPORT);
    }
    private void quickExport(Game g){
        if(translationBusy||ForjaTranslationCenter.working())return;translationBusy=true;translationMessage("Exportando ZIP...");
        final String mode=exportMode;exportMode=ForjaTranslationStudio.REVIEW;
        new Thread(()->{
            String message;java.io.File target=null;boolean completed=false;
            try{
                java.io.File dir=ForjaTranslations.folder(this,g),folder=ForjaFolders.translations(this);
                String name=translationName(g),stem=name.substring(0,name.length()-4);
                for(int n=0;n<10000;n++){
                    java.io.File candidate=GameData.safeChild(folder,n==0?name:stem+" ("+n+").zip");
                    if(candidate.createNewFile()){target=candidate;break;}
                }
                if(target==null)throw new java.io.IOException("Não foi possível reservar o nome do ZIP.");
                try(java.io.OutputStream out=new java.io.FileOutputStream(target)){ForjaTranslations.exportZip(dir,out,mode);}
                completed=true;message="ZIP salvo em:\n"+target.getAbsolutePath();
            }catch(Exception e){message="Tradução: "+e.getMessage();}
            finally{if(!completed&&target!=null)target.delete();}
            final String result=message;
            runOnUiThread(()->{translationBusy=false;translationMessage(result);});
        },"forja-quick-export").start();
    }
    private void translationTransfer(Game g,Uri uri,boolean export){
        if(g==null||translationBusy||ForjaTranslationCenter.working())return;
        final String mode=exportMode;exportMode=ForjaTranslationStudio.REVIEW;
        ensureTranslationPanel(g);translationBusy=true;translationMessage(export?"Exportando textos...":"Validando tradução...");
        new Thread(()->{
            String message;
            try{
                java.io.File dir=ForjaTranslations.folder(this,g);
                if(export){
                    try(java.io.OutputStream out=getContentResolver().openOutputStream(uri,"w")){
                        if(out==null)throw new java.io.IOException("Não foi possível criar ZIP.");
                        ForjaTranslations.exportZip(dir,out,mode);
                    }
                    String name=translationName(g);
                    try(Cursor cursor=getContentResolver().query(uri,new String[]{OpenableColumns.DISPLAY_NAME},null,null,null)){if(cursor!=null&&cursor.moveToFirst())name=cursor.getString(0);}catch(Exception ignored){}
                    message="ZIP exportado na pasta escolhida. "+name;
                }else{
                    try(java.io.InputStream in=getContentResolver().openInputStream(uri)){
                        if(in==null)throw new java.io.IOException("Não foi possível ler ZIP.");
                        ForjaTranslations.ImportResult result=ForjaTranslations.importZip(dir,in,"RPG Maker".equals(g.system));message=result.message();
                    }
                }
            }catch(Exception e){message="Tradução: "+e.getMessage();}
            final String result=message;
            runOnUiThread(()->{if(!isFinishing()&&!isDestroyed()){translationBusy=false;updateTranslationPanel(g);if(translationStatus!=null)translationStatus.append("\n"+result);}});
        },"forja-translation-transfer").start();
    }
    private void confirmRemove(Game g){libraryDialogs().confirm("Remover jogo da biblioteca?",g.name+"\n\nOs arquivos do jogo e os dados salvos serão mantidos. Uma nova busca pode adicioná-lo novamente.","Remover",()->{games.remove(g);save();render();});}
    private void chooseEngine(Game g){
        if(scanning){toast("Tarefa em andamento.");return;}
        if(!RenPyGames.hasStorageAccess(this)){requestStorageAccess();return;}
        scanning=true;importStatus="Identificando versão do Ren’Py...";render();
        new Thread(()->{
            try{
                RenPyGames.Prepared prepared=RenPyGames.prepare(this,g);
                String detected=RenPyGames.detectedVersion(prepared.game);
                String current=GameData.engineChoice(prepared.saves.getParentFile());
                runOnUiThread(()->{
                    if(isFinishing()||isDestroyed())return;
                    scanning=false;render();
                    String[] choices={RenPyEngineChoice.MODERN,RenPyEngineChoice.LEGACY,RenPyEngineChoice.AUTO};
                    String[] labels={RenPyEngineChoice.label(choices[0]),RenPyEngineChoice.label(choices[1]),"Automático"};
                    int selected=Arrays.asList(choices).indexOf(current);
                    new AlertDialog.Builder(this).setTitle(g.name+" — Motor")
                        .setSingleChoiceItems(labels,selected,(dialog,which)->{
                            dialog.dismiss();
                            Runnable save=()->saveEngineChoice(g,choices[which]);
                            if(which==0)save.run();
                            else new AlertDialog.Builder(this)
                                .setTitle("Alterar motor do jogo")
                                .setMessage("Versão original: "+(detected.isEmpty()?"não identificada":detected)+". O modo automático usa o Ren’Py 7 quando identifica uma versão 7; nos demais casos usa o 8.5. Saves e slots são separados. Use uma cópia de teste: o motor pode recompilar scripts do jogo.")
                                .setPositiveButton("Salvar",(a,b)->save.run()).setNegativeButton("Cancelar",null).show();
                        })
                        .setNeutralButton("Versão identificada",(a,b)->new AlertDialog.Builder(this).setTitle("Versão original do jogo").setMessage(detected.isEmpty()?"Metadados ausentes ou inconclusivos. Escolha manualmente.":detected).setPositiveButton("OK",null).show())
                        .setNegativeButton("Cancelar",null).show();
                });
            }catch(Exception e){runOnUiThread(()->{if(!isFinishing()&&!isDestroyed()){scanning=false;render();showLaunchFailure("Identificar motor",e);}});}
        },"forja-engine-choice").start();
    }
    private void saveEngineChoice(Game g,String choice){
        if(scanning)return;
        scanning=true;importStatus="Salvando motor do jogo...";render();
        new Thread(()->{
            try{
                GameData.saveEngineChoice(this,g,choice);
                runOnUiThread(()->{if(!isFinishing()&&!isDestroyed()){scanning=false;render();toast("Motor: "+RenPyEngineChoice.label(choice));}});
            }catch(Exception e){runOnUiThread(()->{if(!isFinishing()&&!isDestroyed()){scanning=false;render();showLaunchFailure("Salvar motor",e);}});}
        },"forja-engine-save").start();
    }
    private void linkData(Game g){
        if(!RenPyGames.hasStorageAccess(this)){requestStorageAccess();return;}
        try{
            java.io.File[] homes=GameData.homes(this,g.system);
            if(homes.length==0){toast("Nenhum dado existente.");return;}
            String[] names=new String[homes.length];for(int i=0;i<homes.length;i++)names[i]=homes[i].getName();
            new AlertDialog.Builder(this).setTitle("Vincular dados existentes").setItems(names,(d,w)->{
                new AlertDialog.Builder(this).setMessage("Usar estes dados neste jogo? Apenas pastas pertencentes exclusivamente a este jogo podem ser vinculadas. Dados antigos compartilhados ficam preservados para recuperação manual.").setPositiveButton("Vincular",(a,b)->{try{GameData.bind(this,g,homes[w]);render();toast("Dados vinculados.");}catch(Exception e){toast(e.getMessage());}}).setNegativeButton("Cancelar",null).show();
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
        ActivityManager.MemoryInfo mem=new ActivityManager.MemoryInfo();((ActivityManager)getSystemService(ACTIVITY_SERVICE)).getMemoryInfo(mem);
        long ram=mem.totalMem/1048576;
        form.addView(text("RAM detectada: "+ram+" MiB. "+(ram<=3072?"Experimente Baixo ou Lite se houver falta de memória.":"Padrão preserva os valores do jogo."),12,gold));
        form.addView(text("Perfis de desempenho",14,gold));
        final int[] fps={0,15,20,30,60},cache={0,64,128,160,256},predict={-1,0,2,8,16,32};
        Spinner f=configSpinner(form,"Limite de FPS",new String[]{"Padrão do motor","15 FPS","20 FPS","30 FPS","60 FPS"},fps,c.fps);
        Spinner k=configSpinner(form,"Cache de imagens",new String[]{"Padrão do jogo","64 MiB","128 MiB","160 MiB","256 MiB"},cache,c.cache);
        Spinner p=configSpinner(form,"Pré-carregamento de scripts/imagens",new String[]{"Padrão do jogo","Desativado","2 etapas","8 etapas","16 etapas","32 etapas"},predict,c.predict);
        CheckBox low=configCheck(form,"Economizar memória",c.lowMemory),reduce=configCheck(form,"Reduzir transições",c.reduceTransitions),pad=configCheck(form,"Mostrar gamepad ao iniciar",c.gamepad);
        final int[] custom={c.fps,c.cache,c.predict};
        final boolean[] presetChosen={false};
        form.addView(action("Escolher predefinição",()->new AlertDialog.Builder(this).setTitle("Desempenho • Ren’Py").setItems(RenPyConfig.performanceLabels(),(d,w)->{
            int[] v;
            if(w==5){v=custom.clone();presetChosen[0]=false;}
            else{
                if(!presetChosen[0]){custom[0]=fps[f.getSelectedItemPosition()];custom[1]=cache[k.getSelectedItemPosition()];custom[2]=predict[p.getSelectedItemPosition()];}
                v=RenPyConfig.performanceValues(w);presetChosen[0]=true;
            }
            for(int i=0;i<fps.length;i++)if(fps[i]==v[0])f.setSelection(i);
            for(int i=0;i<cache.length;i++)if(cache[i]==v[1])k.setSelection(i);
            for(int i=0;i<predict.length;i++)if(predict[i]==v[2])p.setSelection(i);
        }).show()));
        form.addView(text("As predefinições alteram FPS, cache e pré-carregamento. Os demais controles continuam independentes. Alterações valem ao reabrir o jogo.",12,fg));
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
        groupedMenu("Atualizar biblioteca",Arrays.asList("Buscar na pasta .Forja","Buscar em outras pastas"),choice->{if(choice.equals("Buscar na pasta .Forja"))scanManaged(system,true);else pickScan();});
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
                    coverAttempts.clear();int n=0;for(Game g:result.games){if(add(g))n++;else if(cover(g)==null)queueAutoCover(g);}
                    save();scanning=false;render();
                    if(report)new AlertDialog.Builder(this).setTitle("Biblioteca atualizada").setMessage(n+" novo(s) jogo(s). "+result.checked+" itens examinados."+(result.errors>0?" Pastas inacessíveis: "+result.errors+".":"")+(result.limited?" Limite de busca atingido.":"")).setPositiveButton("OK",null).show();
                });
            }catch(Exception e){runOnUiThread(()->{if(isFinishing()||isDestroyed())return;scanning=false;render();new AlertDialog.Builder(this).setTitle("Pasta .Forja").setMessage(e.getMessage()).setPositiveButton("OK",null).show();});}
        },"forja-library").start();
    }
    @Override public void onRequestPermissionsResult(int requestCode,String[] permissions,int[] results){
        super.onRequestPermissionsResult(requestCode,permissions,results);
        if(requestCode==91&&RenPyGames.hasStorageAccess(this))toast("Acesso concedido. Use Buscar em pastas para atualizar a biblioteca.");
    }
    private void chooseImportSystem(){importMenu();}
    private void importMenu(){
        if(scanning){toast("Importação em andamento.");return;}
        groupedMenu("Adicionar jogos",Arrays.asList("Selecionar arquivo, ZIP, 7Z ou RAR","Selecionar pasta do jogo"),choice->{int w=choice.equals("Selecionar pasta do jogo")?1:0;
            pendingSystem=system;
            if(w==1&&!RenPyGames.hasStorageAccess(this)){requestStorageAccess();return;}
            Intent i=new Intent(w==0?Intent.ACTION_OPEN_DOCUMENT:Intent.ACTION_OPEN_DOCUMENT_TREE);
            if(w==0){i.setType("*/*");i.addCategory(Intent.CATEGORY_OPENABLE);}
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
            startActivityForResult(i,w==0?FILE:FOLDER);
        });
    }
    private void imported(Game g){
        boolean added=add(g);save();selectTab(ForjaLibraryChrome.ALL);
        toast(added?"Jogo adicionado":"Jogo já cadastrado");
    }
    private void importError(String message){
        scanning=false;render();new AlertDialog.Builder(this).setTitle("Importação não concluída").setMessage(message==null?"Não foi possível reconhecer o jogo.":message).setPositiveButton("OK",null).show();
    }
    private void cleanupImport(java.io.File stage){if(stage!=null)new Thread(()->ForjaZipImport.clean(stage),"forja-import-clean").start();}
    private void confirmCandidate(ForjaImport.Candidate c,Uri uri,String fileName,java.io.File stage){
        String info=c.system+"\n"+c.name+(c.version.isEmpty()?"":"\nVersão/revisão: "+c.version);
        if(stage!=null){
            ForjaLibraryDialogs ui=libraryDialogs();AlertDialog a=ui.builder("Jogo identificado").setMessage(info+"\nO compactado original será mantido.").setNegativeButton("Cancelar",(d,w)->cleanupImport(stage)).setPositiveButton("Extrair para o Forja",(d,w)->finishImport(c,uri,fileName,stage)).create();
            a.setOnCancelListener(d->cleanupImport(stage));ui.show(a);return;
        }
        ArrayList<String> labels=new ArrayList<>();ArrayList<Runnable> actions=new ArrayList<>();
        labels.add("Manter no local");actions.add(()->imported(c.game(uri.toString())));
        if(RenPyGames.hasStorageAccess(this)&&(PcGameValidator.pc(c.system)?c.local!=null:!Arrays.asList("cue","gdi","m3u").contains(ForjaImport.ext(fileName)))){
            labels.add("Copiar para o Forja");actions.add(()->finishImport(c,uri,fileName,null));
        }
        try{
            ForjaLocalMove.eligible(this,uri,c,games);
            labels.add("Mover para o Forja");actions.add(()->new AlertDialog.Builder(this).setTitle("Mover jogo?")
                .setMessage("Os arquivos sairão do local original e ficarão na pasta do console em Documents/.Forja. Não será criada uma segunda cópia. A operação está limitada a jogos novos na memória interna.")
                .setNegativeButton("Cancelar",(d,w)->confirmCandidate(c,uri,fileName,null)).setPositiveButton("Mover",(d,w)->finishMove(c,uri)).show());
        }catch(Exception ignored){}
        groupedMenu(info,labels,choice->{int index=labels.indexOf(choice);if(index>=0)actions.get(index).run();});
    }
    private void finishMove(ForjaImport.Candidate c,Uri uri){
        if(scanning)return;
        final ArrayList<Game> registered=new ArrayList<>(games);
        scanning=true;importStatus="Movendo jogo para o Forja...";render();
        new Thread(()->{try{
            Game g=ForjaLocalMove.move(this,uri,c,registered);
            runOnUiThread(()->{if(!isFinishing()&&!isDestroyed()){scanning=false;imported(g);}});
        }catch(Exception e){runOnUiThread(()->{if(!isFinishing()&&!isDestroyed())importError(e.getMessage());});}},"forja-local-move").start();
    }
    private void finishImport(ForjaImport.Candidate c,Uri uri,String name,java.io.File stage){
        scanning=true;importStatus="Organizando arquivos do jogo...";render();
        new Thread(()->{try{
            Game game=stage!=null?ForjaImport.installZip(this,stage,c):PcGameValidator.pc(c.system)?ForjaImport.copyPc(this,c,new ForjaZipImport.Progress(){long last;public void bytes(long count){if(count-last>=8L*1024*1024){last=count;runOnUiThread(()->{if(!isFinishing()&&!isDestroyed()&&importProgress!=null)importProgress.setText("Copiando e verificando: "+android.text.format.Formatter.formatFileSize(MainActivity.this,count));});}}}):ForjaImport.copyRom(this,uri,name,c);
            runOnUiThread(()->{if(isFinishing()||isDestroyed())return;scanning=false;imported(game);});
        }catch(Exception e){runOnUiThread(()->{if(!isFinishing()&&!isDestroyed())importError(e.getMessage());});}
        finally{if(stage!=null)ForjaZipImport.clean(stage);}},"forja-import-install").start();
    }
    private void inspectFile(Uri uri,String name,String target){inspectFile(uri,name,target,null);}
    private void inspectFile(Uri uri,String name,String target,java.io.File local){
        String ext=ForjaImport.ext(name);
        if(Arrays.asList("tar","gz").contains(ext)){importError("Formato ainda sem leitor nativo: "+ext.toUpperCase(Locale.ROOT)+". Extraia antes de selecionar a pasta ou ROM.");return;}
        if("zip".equals(ext)||"7z".equals(ext)||"rar".equals(ext)){
            if(!RenPyGames.hasStorageAccess(this)){requestStorageAccess();return;}
            new AlertDialog.Builder(this).setTitle("Inspecionar "+ext.toUpperCase(Locale.ROOT)).setMessage("O conteúdo será extraído em uma área temporária para identificar o jogo. O arquivo original será preservado.").setNegativeButton("Cancelar",null).setPositiveButton("Continuar",(d,w)->inspectArchive(uri,name,ext,local)).show();return;
        }
        scanning=true;importStatus="Identificando arquivo...";render();
        new Thread(()->{try(java.io.InputStream in=ForjaImport.openSource(this,uri,local)){
            if(in==null)throw new java.io.IOException("Arquivo indisponível.");
            ForjaImport.Candidate c=ForjaImport.rom(name,in,target,local);
            if(c==null)throw new java.io.IOException("Formato não reconhecido. Para ISO/CHD/BIN ambíguos, abra o console correspondente antes de adicionar.");
            runOnUiThread(()->{if(isFinishing()||isDestroyed())return;scanning=false;render();confirmCandidate(c,uri,name,null);});
        }catch(Exception e){runOnUiThread(()->{if(!isFinishing()&&!isDestroyed())importError(e.getMessage());});}},"forja-import-inspect").start();
    }
    private void inspectArchive(Uri uri,String name,String format,java.io.File local){
        scanning=true;importStatus="Preparando "+format.toUpperCase(Locale.ROOT)+"...";render();
        new Thread(()->{
            java.io.File stage=null;boolean handed=false;
            try{
                stage=ForjaImport.stage(this);
                final java.io.File tempStage=stage;
                ForjaImport.extractArchive(this,uri,local,format,stage,new ForjaZipImport.Progress(){
                    long last;
                    public void bytes(long count)throws java.io.IOException{
                        if(count-last>=8L*1024*1024){
                            last=count;
                            if(tempStage.getUsableSpace()<32L*1024*1024)throw new java.io.IOException("Espaço insuficiente.");
                            runOnUiThread(()->{if(!isFinishing()&&!isDestroyed()&&importProgress!=null)importProgress.setText("Extraindo: "+android.text.format.Formatter.formatFileSize(MainActivity.this,count));});
                        }
                    }
                });
                ArrayList<ForjaImport.Candidate> candidates=new ArrayList<>();ForjaImport.collect(stage,candidates,0,new int[]{0});
                if(candidates.size()!=1)throw new java.io.IOException(candidates.isEmpty()?"Nenhum jogo reconhecido no compactado.":"O compactado contém mais de um jogo. Extraia e adicione separadamente.");
                ForjaImport.Candidate candidate=candidates.get(0);
                if(candidate.local.equals(stage)&&candidate.name.equals(stage.getName()))candidate=new ForjaImport.Candidate(candidate.system,ForjaRomMetadata.baseName(name),candidate.version,stage);
                final ForjaImport.Candidate result=candidate;final java.io.File temp=stage;
                runOnUiThread(()->{if(isFinishing()||isDestroyed()){cleanupImport(temp);return;}scanning=false;render();confirmCandidate(result,uri,name,temp);});
                handed=true;
            }catch(Exception e){runOnUiThread(()->{if(!isFinishing()&&!isDestroyed())importError(e.getMessage());});}
            finally{if(!handed&&stage!=null)ForjaZipImport.clean(stage);}
        },"forja-archive-inspect").start();
    }
    private void validateAndAddPc(Uri uri,String target){
        scanning=true;importStatus="Verificando arquivos-base...";render();
        new Thread(()->{try{
            java.io.File folder=RenPyGames.resolveExternalFolder(this,uri.toString());ForjaImport.Candidate c=ForjaImport.pc(folder);
            if(c==null)throw new java.io.IOException("Pasta sem os arquivos-base de VN/RPG Maker. Para ROMs, selecione o arquivo ou use Atualizar biblioteca.");
            runOnUiThread(()->{if(isFinishing()||isDestroyed())return;scanning=false;render();confirmCandidate(c,uri,folder.getName(),null);});
        }catch(Exception e){runOnUiThread(()->{if(!isFinishing()&&!isDestroyed())importError(e.getMessage());});}},"forja-pc-validation").start();
    }
    private void pickScan(){if(scanning){toast("Busca em andamento.");return;}if(PcGameValidator.pc(system)&&!RenPyGames.hasStorageAccess(this)){requestStorageAccess();return;}pendingSystem=system;Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);startActivityForResult(i,TREE);}
    private String displayName(Uri uri){try(Cursor c=getContentResolver().query(uri,new String[]{OpenableColumns.DISPLAY_NAME},null,null,null)){if(c!=null&&c.moveToFirst()&&c.getString(0)!=null)return c.getString(0);}catch(Exception ignored){}String s=uri.getLastPathSegment();return s==null?"Jogo":s.substring(Math.max(s.lastIndexOf('/'),s.lastIndexOf(':'))+1);}
    @Override protected void onActivityResult(int req,int result,Intent data){super.onActivityResult(req,result,data);if(req==TRANSLATION_EXPORT||req==TRANSLATION_IMPORT){Game g=pendingTranslation;pendingTranslation=null;if(g!=null){ensureTranslationPanel(g);if(result==RESULT_OK&&data!=null&&data.getData()!=null)translationTransfer(g,data.getData(),req==TRANSLATION_EXPORT);else{exportMode=ForjaTranslationStudio.REVIEW;translationMessage("Seleção cancelada.");}}return;}if(result!=RESULT_OK||data==null||data.getData()==null)return;Uri u=data.getData();if(req==BUTTONS){importButtons(u);return;}if(req==COVER){Game g=pendingCover;pendingCover=null;importCover(u,g);return;}try{getContentResolver().takePersistableUriPermission(u,Intent.FLAG_GRANT_READ_URI_PERMISSION);}catch(Exception e){toast("Não foi possível manter acesso ao item.");return;}
        final String target=pendingSystem;
        if(req==FILE){inspectFile(u,displayName(u),target);}
        else if(req==FOLDER){Uri doc=android.provider.DocumentsContract.buildDocumentUriUsingTree(u,android.provider.DocumentsContract.getTreeDocumentId(u));validateAndAddPc(doc,target);}
        else if(req==TREE){scanning=true;importStatus="Buscando jogos...";render();new Thread(()->{GameScanner scan=new GameScanner(this,u);try{scan.scan();}catch(Exception e){scan.errors++;}runOnUiThread(()->{if(isFinishing()||isDestroyed())return;int n=0;for(Game g:scan.found)if((target==null||target.equals(g.system))&&add(g))n++;save();scanning=false;render();new AlertDialog.Builder(this).setTitle("Busca concluída").setMessage(n+" novo(s) jogo(s). "+scan.examined+" itens analisados."+(scan.errors>0?" Pastas inacessíveis: "+scan.errors+".":"")+(scan.limited?" Limite de busca atingido. Selecione uma pasta menor.":"")+"\nPastas de VN/RPG Maker são adicionadas somente quando seus arquivos-base são reconhecidos.").setPositiveButton("OK",null).show();});}).start();}
    }
    @Override public void onBackPressed(){goBack();}
}
