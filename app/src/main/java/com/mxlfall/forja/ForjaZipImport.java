package com.mxlfall.forja;

import java.io.*;
import java.util.*;
import java.util.zip.*;

/** ZIP extraction only into a newly created, private staging directory.
 * Files are streamed; the source is never deleted and entry names never escape staging.
 */
final class ForjaZipImport {
    static final int MAX_ENTRIES=30000;
    static final long MAX_ENTRY=2L*1024*1024*1024,MAX_TOTAL=8L*1024*1024*1024;
    interface Progress {void bytes(long count)throws IOException;}
    static String path(String raw)throws IOException{
        if(raw==null||raw.isEmpty()||raw.length()>1024||raw.startsWith("/")||raw.indexOf('\\')>=0||raw.indexOf(':')>=0)throw new IOException("Caminho ZIP inválido.");
        String n=raw.endsWith("/")?raw.substring(0,raw.length()-1):raw;
        String[] parts=n.split("/",-1);if(parts.length>40)throw new IOException("ZIP muito profundo.");
        for(String p:parts){if(p.isEmpty()||p.equals(".")||p.equals("..")||p.length()>240||p.matches(".*[\\p{Cntrl}<>\"|?*].*")||p.endsWith(".")||p.endsWith(" "))throw new IOException("Entrada ZIP inválida: "+raw);}
        return n;
    }
    static void extract(InputStream input,File stage,Progress progress)throws IOException{
        if(!stage.isDirectory()||!stage.getAbsolutePath().equals(stage.getCanonicalPath()))throw new IOException("Área temporária inválida.");
        String[] initial=stage.list();if(initial==null||initial.length!=0)throw new IOException("Área temporária não está vazia.");
        Set<String> seen=new HashSet<>();long total=0;int entries=0;byte[] buffer=new byte[65536];
        try(ZipInputStream zip=new ZipInputStream(new BufferedInputStream(input))){
            ZipEntry e;
            while((e=zip.getNextEntry())!=null){
                if(Thread.currentThread().isInterrupted())throw new InterruptedIOException("Importação cancelada.");
                if(++entries>MAX_ENTRIES)throw new IOException("ZIP com entradas demais.");
                String name=path(e.getName());if(!seen.add(name.toLowerCase(Locale.ROOT)))throw new IOException("Entrada duplicada: "+name);
                File dest=new File(stage,name);if(!dest.getAbsolutePath().equals(dest.getCanonicalPath())||!dest.getPath().startsWith(stage.getPath()+File.separator))throw new IOException("Destino inválido.");
                if(e.isDirectory()){
                    if(!dest.isDirectory()&&!dest.mkdirs())throw new IOException("Conflito de pasta: "+name);
                    if(zip.read()!=-1)throw new IOException("Pasta ZIP com conteúdo.");
                }else{
                    if(e.getSize()>MAX_ENTRY)throw new IOException("Arquivo grande demais: "+name);
                    File parent=dest.getParentFile();if(!parent.isDirectory()&&!parent.mkdirs())throw new IOException("Não foi possível criar pasta.");
                    if(!dest.createNewFile())throw new IOException("Conflito: "+name);
                    long count=0;
                    try(OutputStream out=new BufferedOutputStream(new FileOutputStream(dest))){
                        int n;while((n=zip.read(buffer))!=-1){
                            count+=n;total+=n;if(count>MAX_ENTRY||total>MAX_TOTAL)throw new IOException("Limite de extração atingido.");
                            if(Thread.currentThread().isInterrupted())throw new InterruptedIOException("Importação cancelada.");
                            out.write(buffer,0,n);if(progress!=null)progress.bytes(total);
                        }
                    }
                    if(e.getSize()>=0&&e.getSize()!=count)throw new IOException("Tamanho ZIP inválido: "+name);
                }
                zip.closeEntry();
            }
        }
        if(entries==0)throw new IOException("ZIP vazio ou inválido.");
    }
    static void clean(File f){
        try{if(!f.getAbsolutePath().equals(f.getCanonicalPath())){f.delete();return;}if(f.isDirectory()){File[] files=f.listFiles();if(files!=null)for(File c:files)clean(c);}f.delete();}catch(IOException ignored){}
    }
}
