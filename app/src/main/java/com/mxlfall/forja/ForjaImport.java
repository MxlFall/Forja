package com.mxlfall.forja;

import android.content.Context;
import android.net.Uri;
import org.json.JSONObject;
import java.io.*;
import java.util.*;
import java.util.regex.*;
import java.util.jar.Manifest;

/** Native import adapter. Identification never executes game code. */
final class ForjaImport {
    static final class Candidate {
        final String system,name,version;
        final File local;
        Candidate(String system,String name,String version,File local){this.system=system;this.name=name;this.version=version;this.local=local;}
        Game game(String uri){Game g=new Game(name,system,uri);g.version=version;return g;}
    }
    static String ext(String name){int i=name.lastIndexOf('.');return i<0?"":name.substring(i+1).toLowerCase(Locale.ROOT);}
    static String read(File file,int limit)throws IOException{
        if(file==null||!file.isFile()||!PcGameValidator.safe(file)||file.length()>limit)return "";
        try(InputStream in=new FileInputStream(file)){return new String(ForjaRomMetadata.header(in,limit),java.nio.charset.StandardCharsets.UTF_8);}
    }
    static String literal(String code,String key){
        Matcher m=Pattern.compile("(?m)^\\s*define\\s+"+Pattern.quote(key)+"\\s*=\\s*(?:_\\(\\s*)?([\"'])([^\"'\\r\\n]{1,200})\\1").matcher(code);
        return m.find()?m.group(2).trim():"";
    }
    static Candidate pc(File folder)throws IOException{
        File vn=PcGameValidator.renpy(folder);String rpg=PcGameValidator.rpg(folder);
        if(vn!=null&&!rpg.isEmpty())throw new IOException("Mais de um motor identificado nesta pasta.");
        if(vn!=null){String options=read(PcGameValidator.child(vn,"options.rpy"),1024*1024);String title=literal(options,"config.name"),version=literal(options,"config.version");return new Candidate("Visual Novel",title.isEmpty()?folder.getName():title,version,folder);}
        if(!rpg.isEmpty()){
            String title="",version="";
            for(File base:new File[]{folder,new File(folder,"www")}){
                try{String raw=read(new File(base,"data/System.json"),4*1024*1024);if(!raw.isEmpty()){String n=new JSONObject(raw).optString("gameTitle","").trim();if(!n.isEmpty())title=n;}}catch(Exception ignored){}
                try{String raw=read(new File(base,"package.json"),512*1024);if(!raw.isEmpty()){JSONObject p=new JSONObject(raw);version=p.optString("version","").trim();}}catch(Exception ignored){}
            }
            if(title.isEmpty()){String ini=read(PcGameValidator.child(folder,"Game.ini"),256*1024);Matcher m=Pattern.compile("(?im)^\\s*Title\\s*=\\s*([^\\r\\n]+)").matcher(ini);if(m.find())title=m.group(1).trim();}
            return new Candidate("RPG Maker",title.isEmpty()?folder.getName():title,version,folder);
        }
        return null;
    }
    static Candidate rom(String name,InputStream in,String preferred,File local)throws IOException{
        ForjaRomMetadata m=ForjaRomMetadata.inspect(name,in);
        String system=m.system;
        if(system==null&&preferred!=null&&!PcGameValidator.pc(preferred)&&Arrays.asList("iso","chd","pbp","bin","img","m3u","rom").contains(ext(name)))system=preferred;
        if(system==null)return null;
        return new Candidate(system,m.title,m.version,local);
    }
    static File stage(Context c)throws IOException{
        File cache=ForjaFolders.dir(ForjaFolders.dataRoot(ForjaFolders.ensure(c)),"Cache");
        File stage=new File(cache,".import-"+UUID.randomUUID());
        if(!stage.mkdir())throw new IOException("Não foi possível criar área de importação.");return stage;
    }
    static InputStream openSource(Context c,Uri uri,File local)throws IOException{
        if(local==null)return c.getContentResolver().openInputStream(uri);
        File checked=ForjaFolders.browserSource(local);
        if(!checked.isFile())throw new IOException("Arquivo indisponível.");
        return new FileInputStream(checked);
    }
    static void extractArchive(Context c,Uri uri,String format,File output,ForjaZipImport.Progress progress)throws IOException{
        extractArchive(c,uri,null,format,output,progress);
    }
    static void extractArchive(Context c,Uri uri,File local,String format,File output,ForjaZipImport.Progress progress)throws IOException{
        if("zip".equals(format)){
            try(InputStream in=openSource(c,uri,local)){
                if(in==null)throw new IOException("ZIP indisponível.");
                ForjaZipImport.extract(in,output,progress);
            }
            return;
        }
        if(!"7z".equals(format)&&!"rar".equals(format))throw new IOException("Formato ainda não suportado.");
        // A 7z reader needs seekable input. Materialize only in a separate staging
        // directory so the compressed source never enters the installed game.
        File packed=stage(c);
        try{
            File file=new File(packed,"archive."+format);long total=0;
            try(InputStream in=openSource(c,uri,local);OutputStream out=new BufferedOutputStream(new FileOutputStream(file))){
                if(in==null)throw new IOException("Compactado indisponível.");
                byte[] buffer=new byte[65536];int n;
                while((n=in.read(buffer))!=-1){
                    if(Thread.currentThread().isInterrupted())throw new InterruptedIOException("Importação cancelada.");
                    total+=n;if(total>ForjaZipImport.MAX_ENTRY)throw new IOException("Limite de arquivo compactado atingido.");
                    if((total&0x7fffff)<n&&packed.getUsableSpace()<32L*1024*1024)throw new IOException("Espaço insuficiente.");
                    out.write(buffer,0,n);
                }
            }
            if("rar".equals(format)){if(ForjaRar5Import.matches(file))ForjaRar5Import.extract(file,output,progress);else ForjaRarImport.extract(file,output,progress);}else ForjaSevenZipImport.extract(file,output,progress);
        }finally{ForjaZipImport.clean(packed);}
    }
    static void collect(File folder,List<Candidate> out,int depth,int[] count)throws IOException{
        if(depth>40||++count[0]>ForjaZipImport.MAX_ENTRIES)throw new IOException("Limite de reconhecimento atingido.");
        Candidate pc=pc(folder);if(pc!=null){out.add(pc);return;}
        File[] files=folder.listFiles();if(files==null)throw new IOException("Pasta inacessível.");
        for(File f:files){if(!PcGameValidator.safe(f))throw new IOException("Atalho não permitido.");if(f.isDirectory())collect(f,out,depth+1,count);else{
            if(++count[0]>ForjaZipImport.MAX_ENTRIES)throw new IOException("Limite de reconhecimento atingido.");
            if(Systems.classify(f.getName())==null&&!Arrays.asList("bin","rom").contains(ext(f.getName())))continue;
            try(InputStream in=new FileInputStream(f)){Candidate rom=rom(f.getName(),in,null,f);if(rom!=null)out.add(rom);}
        }if(out.size()>1)return;}
    }
    static File consoleDir(Context c,String system)throws IOException{
        File base=ForjaFolders.ensure(c);
        for(int i=0;i<Systems.GROUPS.length;i++)for(int j=1;j<Systems.GROUPS[i].length;j++)if(system.equals(Systems.GROUPS[i][j]))return ForjaFolders.dir(ForjaFolders.dir(base,ForjaFolders.FOLDERS[i][0]),ForjaFolders.FOLDERS[i][j]);
        throw new IOException("Console sem pasta configurada.");
    }
    static File unique(File parent,String name)throws IOException{
        String safe=ForjaRomMetadata.cleanName(name);for(int i=1;i<=999;i++){File f=new File(parent,i==1?safe:safe+" ("+i+")");if(!f.exists()&&f.getAbsolutePath().equals(f.getCanonicalPath()))return f;}throw new IOException("Muitos nomes iguais.");
    }
    static Game installZip(Context c,File stage,Candidate candidate)throws IOException{
        File source=candidate.local,folder=PcGameValidator.pc(candidate.system)?source:stage;
        String suffix=PcGameValidator.pc(candidate.system)?"":source.getCanonicalPath().substring(stage.getCanonicalPath().length()+1);
        File dest=unique(consoleDir(c,candidate.system),candidate.name);
        if(!folder.renameTo(dest))throw new IOException("Não foi possível mover a extração para o console.");
        try{File installed=suffix.isEmpty()?dest:new File(dest,suffix);if(ForjaFolders.multi(candidate.system)&&installed.isFile())installed=installed.getParentFile();return candidate.game(ForjaFolders.uri(installed,ForjaFolders.root()));}
        catch(IOException e){if(!dest.renameTo(folder))throw new IOException("Extração gravada em "+dest+"; atualize a biblioteca.",e);throw e;}
    }
    static Game copyPc(Context c,Candidate candidate,ForjaZipImport.Progress progress)throws IOException{
        if(candidate.local==null||!PcGameValidator.pc(candidate.system))throw new IOException("Pasta de jogo inválida.");
        File stage=stage(c);
        try{
            ForjaFolderCopy.copy(candidate.local,stage,progress);
            Candidate checked=pc(stage);
            if(checked==null||!checked.system.equals(candidate.system))throw new IOException("A cópia não contém os arquivos-base do jogo.");
            if(!checked.name.equals(stage.getName())&&!checked.name.equals(candidate.name)||!checked.version.equals(candidate.version))throw new IOException("Os metadados mudaram durante a cópia.");
            return installZip(c,stage,new Candidate(candidate.system,candidate.name,candidate.version,stage));
        }finally{ForjaZipImport.clean(stage);}
    }
    static Game copyRom(Context c,Uri uri,String fileName,Candidate candidate)throws IOException{
        File stage=stage(c);
        try{
            String safe=ForjaRomMetadata.cleanName(ForjaRomMetadata.baseName(fileName)),extension=ext(fileName);
            if(!extension.matches("[a-z0-9]{1,12}"))throw new IOException("Extensão inválida.");
            File f=new File(stage,safe+"."+extension);
            try(InputStream in=openSource(c,uri,candidate.local);OutputStream out=new BufferedOutputStream(new FileOutputStream(f))){
                if(in==null)throw new IOException("Arquivo indisponível.");byte[] buffer=new byte[65536];long total=0;int n;
                while((n=in.read(buffer))!=-1){total+=n;if(total>ForjaZipImport.MAX_ENTRY)throw new IOException("Limite de cópia atingido.");if(Thread.currentThread().isInterrupted())throw new InterruptedIOException("Cópia cancelada.");out.write(buffer,0,n);if((total&0x7fffff)<n&&stage.getUsableSpace()<32L*1024*1024)throw new IOException("Espaço insuficiente.");}
            }
            Candidate staged;try(InputStream in=new FileInputStream(f)){staged=rom(fileName,in,candidate.system,f);}
            if(staged==null||!staged.system.equals(candidate.system)||!staged.name.equals(candidate.name)||!staged.version.equals(candidate.version))throw new IOException("O arquivo mudou durante a importação.");
            return installZip(c,stage,staged);
        }finally{ForjaZipImport.clean(stage);}
    }
}
