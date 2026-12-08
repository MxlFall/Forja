package com.mxlfall.forja;
import android.content.Context;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.zip.*;
import org.json.*;

/** Actual Android org.json / AtomicFile path, entirely synthetic strings. */
final class ForjaTranslationSmoke {
    static void check(boolean pass,String why)throws IOException{if(!pass)throw new IOException(why);}
    static byte[] translated(byte[] original,String target,boolean traversal)throws Exception{
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        try(ZipInputStream in=new ZipInputStream(new ByteArrayInputStream(original));ZipOutputStream out=new ZipOutputStream(bytes)){
            ZipEntry entry;while((entry=in.getNextEntry())!=null){
                ByteArrayOutputStream part=new ByteArrayOutputStream();byte[] buf=new byte[4096];int n;while((n=in.read(buf))!=-1)part.write(buf,0,n);
                String name=entry.getName(),content=part.toString("UTF-8");
                if(name.startsWith("textos_")){
                    JSONObject doc=new JSONObject(content);
                    doc.getJSONArray("entries").getJSONObject(0).put("translation",target);
                    content=doc.toString();
                }
                ForjaTranslations.entry(out,name,content);
            }
            if(traversal)ForjaTranslations.entry(out,"../original.rpy","malicious");
        }
        return bytes.toByteArray();
    }
    private static void studio(Context c)throws Exception{
        File dir=new File(c.getCacheDir(),"forja-studio-"+UUID.randomUUID());check(dir.mkdir(),"studio directory");
        String a="Damn [player]! {i}Stop!{/i}",b="Hello",prior="Porra [player]! {i}Pare!{/i}";
        JSONArray rows=new JSONArray().put(new JSONObject().put("id",ForjaTranslations.digest(a)).put("source",a))
            .put(new JSONObject().put("id",ForjaTranslations.digest(b)).put("source",b));
        GameData.write(ForjaTranslations.file(dir,"catalog.json"),new JSONObject().put("entries",rows).toString());
        GameData.write(ForjaTranslations.file(dir,"patch.json"),new JSONObject().put(a,prior).toString());
        ForjaTranslations.enable(dir,false);
        ByteArrayOutputStream missing=new ByteArrayOutputStream();ForjaTranslations.exportZip(dir,missing,ForjaTranslationStudio.MISSING);
        try(ZipInputStream zip=new ZipInputStream(new ByteArrayInputStream(missing.toByteArray()))){
            ZipEntry e;int count=0;while((e=zip.getNextEntry())!=null){
                ByteArrayOutputStream part=new ByteArrayOutputStream();byte[] buf=new byte[4096];int n;while((n=zip.read(buf))!=-1)part.write(buf,0,n);
                if(e.getName().startsWith("textos_")){
                    JSONArray data=new JSONObject(part.toString("UTF-8")).getJSONArray("entries");count+=data.length();
                    check(data.getJSONObject(0).getString("source").equals(b),"missing export source");
                }
                if(e.getName().equals("manifesto.json"))check(new JSONObject(part.toString("UTF-8")).getInt("count")==2,"full manifest retained");
            }
            check(count==1,"missing export row count");
        }
        ByteArrayOutputStream original=new ByteArrayOutputStream();ForjaTranslations.exportZip(dir,original,ForjaTranslationStudio.ORIGINAL);
        try(ZipInputStream zip=new ZipInputStream(new ByteArrayInputStream(original.toByteArray()))){
            ZipEntry e;while((e=zip.getNextEntry())!=null){
                ByteArrayOutputStream part=new ByteArrayOutputStream();byte[] buf=new byte[4096];int n;while((n=zip.read(buf))!=-1)part.write(buf,0,n);
                if(e.getName().startsWith("textos_")){
                    JSONArray data=new JSONObject(part.toString("UTF-8")).getJSONArray("entries");
                    check(data.length()==2&&data.getJSONObject(0).getString("translation").isEmpty()&&data.getJSONObject(1).getString("translation").isEmpty(),"original export blank");
                }
            }
        }
        ForjaTranslationStudio.Draft d=new ForjaTranslationStudio.Draft(dir,false,ForjaTranslationStudio.ORIGINAL,"en");
        final int[] seen={0};
        d.run(x->"PT "+x,new ForjaTranslationStudio.Progress(){
            public boolean stopped(){return seen[0]>=1;}
            public void update(int done,int total,int failed){seen[0]=done;}
        });
        check(d.cursor()==1&&d.updates.length()==1,"paused checkpoint");
        check(ForjaTranslations.patch(dir).getString(a).equals(prior)&&!ForjaTranslations.enabled(dir),"draft did not change active patch");
        d=new ForjaTranslationStudio.Draft(dir,false,null,null);
        d.run(x->"PT "+x,new ForjaTranslationStudio.Progress(){
            public boolean stopped(){return false;}public void update(int done,int total,int failed){}
        });
        check(d.cursor()==2&&d.updates.length()==2,"resume complete");
        check(ForjaTranslations.safeText(a,d.current(a),false),"protected token translation");
        d.edit(a,"Merda [player]! {i}Pare!{/i}");
        check(d.apply()==2&&ForjaTranslations.enabled(dir),"explicit apply");
        check(ForjaTranslations.patch(dir).getString(a).startsWith("Merda"),"verbatim edit");
        check(!ForjaTranslationStudio.hasDraft(dir),"draft removed on apply");
        File[] history=ForjaTranslationStudio.backups(dir);check(history.length==1,"snapshot created");
        ForjaTranslationStudio.restore(dir,history[0].getName(),false);
        check(!ForjaTranslations.enabled(dir)&&ForjaTranslations.patch(dir).getString(a).equals(prior)&&!ForjaTranslations.patch(dir).has(b),"history restore original state");
        d=new ForjaTranslationStudio.Draft(dir,false,ForjaTranslationStudio.MANUAL,"");d.edit(b,"Olá");
        GameData.write(ForjaTranslations.file(dir,"patch.json"),new JSONObject().put(a,prior).put(b,"Oi").toString());
        boolean stale=false;try{d.apply();}catch(IOException e){stale=true;}
        check(stale&&ForjaTranslations.patch(dir).getString(b).equals("Oi"),"stale draft blocked");
        ForjaTranslationStudio.discard(dir);
        d=new ForjaTranslationStudio.Draft(dir,false,ForjaTranslationStudio.ORIGINAL,"en");
        boolean failed=false;
        try{d.run(x->{throw new IOException("synthetic provider unavailable");},new ForjaTranslationStudio.Progress(){public boolean stopped(){return false;}public void update(int done,int total,int failed){}});}
        catch(IOException e){failed=true;}
        check(failed&&d.cursor()==0&&ForjaTranslationStudio.hasDraft(dir),"provider failure leaves resumable draft");
        d.skipCurrent();check(d.cursor()==1&&d.failed()==1,"explicit skip");
        check(ForjaTranslations.patch(dir).getString(b).equals("Oi"),"model failure isolated");
        ForjaTranslationStudio.discard(dir);
        check(Arrays.asList(ForjaOfflineModels.languages()).contains("en"),"model provider language catalog");
    }
    static void run(Context c)throws Exception{
        check(ForjaTranslations.safeText("[A quiet thought]","[Um pensamento silencioso]",true),"RPG literal brackets");
        check(!ForjaTranslations.safeText("[player]","[jogador]",false),"VN interpolation");
        check(!ForjaTranslations.safeText("\\V[1]","\\V[2]",true),"RPG variable changed");
        String token=UUID.randomUUID().toString();
        JSONObject exclusive=new JSONObject().put("sources",new JSONArray().put(token));
        check(GameData.ownsSource(exclusive,token)&&!GameData.ownsSource(exclusive,"other"),"source isolation");
        exclusive.getJSONArray("sources").put("other");
        check(!GameData.ownsSource(exclusive,token)&&!GameData.ownsSource(exclusive,"other"),"ambiguous source rejected");
        File dir=new File(c.getCacheDir(),"forja-translations-"+UUID.randomUUID());check(dir.mkdir(),"temp dir");
        String source="Damn it, [player]! {i}Stop!{/i}";
        String target="Porra, [player]! {i}Pare!{/i}";
        JSONObject catalog=new JSONObject().put("entries",new JSONArray().put(new JSONObject().put("id",ForjaTranslations.digest(source)).put("source",source)));
        GameData.write(ForjaTranslations.file(dir,"catalog.json"),catalog.toString());
        ByteArrayOutputStream zip=new ByteArrayOutputStream();ForjaTranslations.exportZip(dir,zip);
        byte[] original=zip.toByteArray();
        check(ForjaTranslations.importZip(dir,new ByteArrayInputStream(translated(original,target,false)))==1,"valid patch");
        check(ForjaTranslations.patch(dir).getString(source).equals(target),"verbatim adult language");
        check(ForjaTranslations.enabled(dir),"enabled");
        ForjaTranslations.enable(dir,false);check(!ForjaTranslations.enabled(dir),"disabled");
        for(byte[] invalid:new byte[][]{translated(original,"Pare! {i}Agora!{/i}",false),translated(original,target,true)}){
            boolean rejected=false;
            try{ForjaTranslations.importZip(dir,new ByteArrayInputStream(invalid));}
            catch(IOException e){rejected=true;}
            check(rejected,"invalid zip accepted");
            check(ForjaTranslations.patch(dir).getString(source).equals(target),"existing patch changed");
        }
        // Mixed RPG import must commit the valid row but retain the prior
        // translation for a row with a damaged control token.
        File rpg=new File(dir,"rpg");check(rpg.mkdir(),"rpg temp dir");
        String a="[A quiet thought]",b="Count %1";
        JSONArray rows=new JSONArray().put(new JSONObject().put("id",ForjaTranslations.digest(a)).put("source",a))
            .put(new JSONObject().put("id",ForjaTranslations.digest(b)).put("source",b));
        GameData.write(ForjaTranslations.file(rpg,"catalog.json"),new JSONObject().put("entries",rows).toString());
        GameData.write(ForjaTranslations.file(rpg,"patch.json"),new JSONObject().put(b,"Total %1").toString());
        rows.getJSONObject(0).put("translation","[Um pensamento silencioso]");
        rows.getJSONObject(1).put("translation","Total");
        ByteArrayOutputStream mixed=new ByteArrayOutputStream();
        try(ZipOutputStream out=new ZipOutputStream(mixed)){
            ForjaTranslations.entry(out,"manifesto.json",new JSONObject().put("format",ForjaTranslations.FORMAT)
                .put("catalog",ForjaTranslations.manifestId(ForjaTranslations.catalog(rpg))).put("language","pt-BR").put("count",2).toString());
            ForjaTranslations.entry(out,"textos_0001.json",new JSONObject().put("entries",rows).toString());
        }
        ForjaTranslations.ImportResult result=ForjaTranslations.importZip(rpg,new ByteArrayInputStream(mixed.toByteArray()),true);
        JSONObject saved=ForjaTranslations.patch(rpg);
        check(result.accepted==1&&result.rejected==1&&saved.getString(a).equals("[Um pensamento silencioso]")&&saved.getString(b).equals("Total %1"),"partial import");
        check(ForjaTranslations.file(rpg,"import-report.json").isFile(),"rejection report");
        studio(c);
        android.util.Log.i("ForjaModern","FORJA_TRANSLATION_SMOKE OK roundtrip, partial import, engine tokens, source isolation, traversal, toggle, workspace and history");
    }
}
