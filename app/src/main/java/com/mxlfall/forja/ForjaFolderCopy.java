package com.mxlfall.forja;

import java.io.*;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;

/** Copy an entire game into an empty staging directory, never deleting the source. */
final class ForjaFolderCopy {
    private int entries;
    private long total;
    private final ForjaZipImport.Progress progress;
    private ForjaFolderCopy(ForjaZipImport.Progress progress){this.progress=progress;}
    static void copy(File source,File stage,ForjaZipImport.Progress progress)throws IOException{
        if(!source.isDirectory()||!stage.isDirectory()||!safe(source)||!safe(stage))throw new IOException("Pasta inválida.");
        String a=source.getCanonicalPath(),b=stage.getCanonicalPath();
        if(a.equals(b)||b.startsWith(a+File.separator)||a.startsWith(b+File.separator))throw new IOException("Origem e destino se sobrepõem.");
        String[] list=stage.list();if(list==null||list.length!=0)throw new IOException("Área temporária não está vazia.");
        new ForjaFolderCopy(progress).walk(source,stage,0);
    }
    private static boolean safe(File f)throws IOException{return f.getAbsolutePath().equals(f.getCanonicalPath());}
    private static MessageDigest digest()throws IOException{
        try{return MessageDigest.getInstance("SHA-256");}catch(NoSuchAlgorithmException e){throw new IOException(e);}
    }
    private static void interrupted()throws IOException{if(Thread.currentThread().isInterrupted())throw new InterruptedIOException("Cópia cancelada.");}
    private void walk(File source,File target,int depth)throws IOException{
        interrupted();
        if(depth>40||!safe(source)||!safe(target))throw new IOException("Pasta profunda demais ou atalho não permitido.");
        File[] files=source.listFiles();if(files==null)throw new IOException("Pasta inacessível: "+source.getName());
        Set<String> names=new HashSet<>();
        for(File from:files){
            interrupted();
            if(++entries>ForjaZipImport.MAX_ENTRIES)throw new IOException("Limite de arquivos atingido.");
            String name=ForjaZipImport.path(from.getName());
            if(!names.add(name.toLowerCase(Locale.ROOT)))throw new IOException("Nomes incompatíveis: "+name);
            if(!safe(from))throw new IOException("Atalho não permitido: "+name);
            File to=new File(target,name);if(!safe(to)||to.exists())throw new IOException("Destino inválido: "+name);
            if(from.isDirectory()){
                if(!to.mkdir())throw new IOException("Falha ao criar pasta: "+name);
                walk(from,to,depth+1);
            }else if(from.isFile())copyFile(from,to);
            else throw new IOException("Tipo de arquivo não suportado: "+name);
        }
    }
    private void copyFile(File from,File to)throws IOException{
        long length=from.length(),modified=from.lastModified();
        if(length>ForjaZipImport.MAX_ENTRY||length>ForjaZipImport.MAX_TOTAL-total)throw new IOException("Limite de cópia atingido.");
        if(to.getParentFile().getUsableSpace()<length+32L*1024*1024)throw new IOException("Espaço insuficiente.");
        if(!to.createNewFile())throw new IOException("Destino já existe.");
        MessageDigest expected=digest(),actual=digest();byte[] buffer=new byte[65536];long count=0;
        try(InputStream in=new BufferedInputStream(new FileInputStream(from));OutputStream out=new BufferedOutputStream(new FileOutputStream(to))){
            int n;while((n=in.read(buffer))!=-1){
                interrupted();count+=n;total+=n;
                if(count>ForjaZipImport.MAX_ENTRY||total>ForjaZipImport.MAX_TOTAL)throw new IOException("Limite de cópia atingido.");
                out.write(buffer,0,n);expected.update(buffer,0,n);if(progress!=null)progress.bytes(total);
            }
        }
        if(count!=length||from.length()!=length||from.lastModified()!=modified)throw new IOException("O arquivo original mudou durante a cópia: "+from.getName());
        try(InputStream in=new BufferedInputStream(new FileInputStream(to))){
            int n;while((n=in.read(buffer))!=-1){interrupted();actual.update(buffer,0,n);}
        }
        if(to.length()!=count||!MessageDigest.isEqual(expected.digest(),actual.digest()))throw new IOException("Falha ao verificar cópia: "+from.getName());
    }
}
