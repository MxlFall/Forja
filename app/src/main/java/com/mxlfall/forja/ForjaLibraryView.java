package com.mxlfall.forja;

import android.content.SharedPreferences;
import java.util.*;

/** Display preferences, independent of the filesystem and engine. */
final class ForjaLibraryView {
    static final String[] MODES={"Lista pequena","Lista média","Lista grande","Grade pequena","Grade média","Grade grande"};
    static final String[] SORTS={"Nome","Plataforma","Data de adição","Último acesso","Quantidade de vezes jogado"};
    static final String[] LOAD_MODES={"Automático • rolagem contínua","Completo • todos os jogos","Paginado"};
    static final int[] PAGE_SIZES={30,60,120,240};
    private final SharedPreferences prefs;
    int loadMode(){return Math.max(0,Math.min(2,prefs.getInt("library.load.mode",0)));}
    void loadMode(int mode){if(mode>=0&&mode<LOAD_MODES.length)prefs.edit().putInt("library.load.mode",mode).apply();}
    int pageSize(){int value=prefs.getInt("library.page.size",60);for(int n:PAGE_SIZES)if(n==value)return n;return 60;}
    void pageSize(int size){for(int n:PAGE_SIZES)if(n==size){prefs.edit().putInt("library.page.size",size).apply();return;}}
    ForjaLibraryView(SharedPreferences prefs){this.prefs=prefs;}
    int mode(String section){return Math.max(0,Math.min(5,prefs.getInt("view."+section,ForjaLibraryGeometry.defaultMode(section))));}
    void mode(String section,int v){if(v>=0&&v<6)prefs.edit().putInt("view."+section,v).apply();}
    int sort(String section,boolean history){return Math.max(0,Math.min(SORTS.length-1,prefs.getInt("sort."+section,history?3:0)));}
    boolean descending(String section,boolean history){return prefs.getBoolean("desc."+section,history);}
    void sort(String section,int value,boolean desc){if(value>=0&&value<SORTS.length)prefs.edit().putInt("sort."+section,value).putBoolean("desc."+section,desc).apply();}
    Set<String> hidden(){return new HashSet<>(prefs.getStringSet("hidden.systems",Collections.emptySet()));}
    void hidden(Set<String> value){prefs.edit().putStringSet("hidden.systems",new HashSet<>(value)).apply();}
    int columns(String section,int widthDp,boolean compact){return ForjaLibraryGeometry.columns(section,mode(section),widthDp,compact);}
    int columns(String section,int widthDp){return columns(section,widthDp,false);}
    int categorySort(String section){return Math.max(0,Math.min(2,prefs.getInt("category.sort."+section,0)));}
    boolean categoryDescending(String section){return prefs.getBoolean("category.desc."+section,false);}
    void categorySort(String section,int field,boolean desc){prefs.edit().putInt("category.sort."+section,field).putBoolean("category.desc."+section,desc).apply();}
    int artHeight(String section){return new int[]{38,52,70,54,76,106}[mode(section)];}
    static Comparator<Game> order(int sort,boolean desc){
        Comparator<Game> c;
        switch(sort){
            case 1:c=Comparator.comparing((Game g)->g.system,String.CASE_INSENSITIVE_ORDER);break;
            case 2:c=Comparator.comparingLong(g->g.addedAt);break;
            case 3:c=Comparator.comparingLong(g->g.lastLaunch);break;
            case 4:c=Comparator.comparingLong(g->g.playCount);break;
            default:c=Comparator.comparing((Game g)->g.name,String.CASE_INSENSITIVE_ORDER);
        }
        if(desc)c=c.reversed();
        return c.thenComparing(g->g.name,String.CASE_INSENSITIVE_ORDER).thenComparing(g->g.uri);
    }
}
