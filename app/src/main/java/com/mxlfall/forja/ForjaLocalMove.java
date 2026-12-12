package com.mxlfall.forja;

import android.content.Context;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.DocumentsContract;
import java.io.*;
import java.nio.file.Files;
import java.util.*;

final class ForjaLocalMove {
    static File primary(Uri uri)throws IOException{
        if(uri==null||!ForjaFolders.AUTH.equals(uri.getAuthority()))throw new IOException("Selecione um arquivo da memória interna.");
        String id;
        try{id=DocumentsContract.getDocumentId(uri);}catch(IllegalArgumentException e){id=DocumentsContract.getTreeDocumentId(uri);}
        if(!id.startsWith("primary:")||id.length()<=8)throw new IOException("Movimentação disponível somente na memória interna.");
        File base=Environment.getExternalStorageDirectory().getCanonicalFile(),file=new File(base,id.substring(8));
        if(!file.getAbsolutePath().equals(file.getCanonicalPath())||!file.getPath().startsWith(base.getPath()+File.separator))throw new IOException("Caminho original inválido.");
        return file;
    }
    static boolean overlap(File a,File b)throws IOException{
        String x=a.getCanonicalPath(),y=b.getCanonicalPath();
        return x.equals(y)||x.startsWith(y+File.separator)||y.startsWith(x+File.separator);
    }
    static File eligible(Context c,Uri uri,ForjaImport.Candidate candidate,List<Game> existing)throws IOException{
        if(Build.VERSION.SDK_INT<26||!RenPyGames.hasStorageAccess(c))throw new IOException("Movimentação indisponível.");
        File f=primary(uri);
        if(!f.exists()||!f.canWrite()||overlap(f,ForjaFolders.root()))throw new IOException("A origem já está no Forja ou não pode ser movida.");
        if(PcGameValidator.pc(candidate.system)){
            if(!f.isDirectory()||candidate.local==null||!f.equals(candidate.local.getCanonicalFile()))throw new IOException("Pasta original inválida.");
        }else{
            if(!f.isFile()||ForjaFolders.multi(candidate.system)||Arrays.asList("cue","gdi","m3u","bin","img").contains(ForjaImport.ext(f.getName())))throw new IOException("Jogos com vários arquivos devem ser mantidos ou copiados.");
        }
        for(Game g:existing){
            if(ForjaFolders.identity(g.uri).equals(ForjaFolders.identity(uri.toString())))throw new IOException("Jogo já cadastrado; mantenha seus vínculos.");
            File registered=null;try{registered=primary(Uri.parse(g.uri));}catch(Exception ignored){}
            if(registered!=null&&overlap(f,registered))throw new IOException("A origem contém ou pertence a um jogo cadastrado.");
        }
        return f;
    }
    private static void validateTree(File f,int depth,int[] entries)throws IOException{
        if(Thread.currentThread().isInterrupted())throw new InterruptedIOException("Movimentação cancelada.");
        if(depth>40||++entries[0]>ForjaZipImport.MAX_ENTRIES||!f.getAbsolutePath().equals(f.getCanonicalPath()))throw new IOException("Pasta extensa ou atalho não permitido.");
        if(f.isDirectory()){
            File[] children=f.listFiles();if(children==null)throw new IOException("Pasta inacessível.");
            for(File child:children)validateTree(child,depth+1,entries);
        }else if(!f.isFile())throw new IOException("Tipo de arquivo especial não permitido.");
    }
    static Game move(Context c,Uri uri,ForjaImport.Candidate candidate,List<Game> existing)throws IOException{
        File source=eligible(c,uri,candidate,existing);
        validateTree(source,0,new int[]{0});
        ForjaImport.Candidate checked;
        if(source.isDirectory())checked=ForjaImport.pc(source);
        else try(InputStream in=new FileInputStream(source)){checked=ForjaImport.rom(source.getName(),in,candidate.system,source);}
        if(checked==null||!candidate.system.equals(checked.system)||!candidate.name.equals(checked.name)||!candidate.version.equals(checked.version))throw new IOException("O jogo mudou desde a identificação.");
        File parent=ForjaImport.consoleDir(c,candidate.system);
        File dest;
        if(source.isDirectory())dest=ForjaImport.unique(parent,candidate.name);
        else {
            String name=ForjaRomMetadata.cleanName(ForjaRomMetadata.baseName(source.getName())),extension=ForjaImport.ext(source.getName());
            if(!extension.matches("[a-z0-9]{1,12}"))throw new IOException("Extensão inválida.");
            dest=null;
            for(int i=1;i<=999;i++){File next=new File(parent,name+(i==1?"":" ("+i+")")+"."+extension);if(!next.exists()&&next.getAbsolutePath().equals(next.getCanonicalPath())){dest=next;break;}}
            if(dest==null)throw new IOException("Muitos nomes iguais.");
        }
        String destination=ForjaFolders.uri(dest,ForjaFolders.root());
        try{
            if(android.system.Os.stat(source.getPath()).st_dev!=android.system.Os.stat(parent.getPath()).st_dev)throw new IOException("Volumes diferentes. Use Copiar.");
        }catch(android.system.ErrnoException e){throw new IOException("Não foi possível confirmar o volume de origem.",e);}
        // No REPLACE_EXISTING, no recursive copy/delete. Both paths verified on the same volume.
        Files.move(source.toPath(),dest.toPath());
        return candidate.game(destination);
    }
}
