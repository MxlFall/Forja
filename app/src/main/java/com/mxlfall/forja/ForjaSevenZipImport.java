package com.mxlfall.forja;

import java.io.*;
import java.util.*;
import java.util.zip.CRC32;
import org.apache.commons.compress.archivers.sevenz.SevenZArchiveEntry;
import org.apache.commons.compress.archivers.sevenz.SevenZFile;
import org.apache.commons.compress.archivers.sevenz.SevenZFileOptions;

/** Bounded 7z extraction. Writes ordinary files only; no links or archive metadata. */
final class ForjaSevenZipImport {
    static final int MEMORY_KIB=64*1024;
    static void extract(File source,File stage,ForjaZipImport.Progress progress)throws IOException{
        if(!source.isFile()||!source.getAbsolutePath().equals(source.getCanonicalPath())||source.length()>ForjaZipImport.MAX_ENTRY)throw new IOException("7Z inválido ou grande demais.");
        if(!stage.isDirectory()||!stage.getAbsolutePath().equals(stage.getCanonicalPath()))throw new IOException("Área temporária inválida.");
        String[] initial=stage.list();if(initial==null||initial.length!=0)throw new IOException("Área temporária não está vazia.");
        Set<String> seen=new HashSet<>();long total=0;int entries=0;byte[] buffer=new byte[65536];
        try(SevenZFile archive=new SevenZFile(source,SevenZFileOptions.builder().withMaxMemoryLimitInKb(MEMORY_KIB).build())){
            SevenZArchiveEntry e;
            while((e=archive.getNextEntry())!=null){
                interrupted();
                if(++entries>ForjaZipImport.MAX_ENTRIES)throw new IOException("7Z com entradas demais.");
                if(e.isAntiItem())throw new IOException("7Z contém instrução de remoção.");
                String name=ForjaZipImport.path(e.getName());
                if(!seen.add(name.toLowerCase(Locale.ROOT)))throw new IOException("Entrada duplicada: "+name);
                File dest=new File(stage,name);
                if(!dest.getAbsolutePath().equals(dest.getCanonicalPath())||!dest.getPath().startsWith(stage.getPath()+File.separator))throw new IOException("Destino inválido.");
                long length=e.getSize();
                if(length<0||length>ForjaZipImport.MAX_ENTRY||length>ForjaZipImport.MAX_TOTAL-total)throw new IOException("Limite de extração atingido: "+name);
                if(e.isDirectory()){
                    if(length!=0||(!dest.isDirectory()&&!dest.mkdirs()))throw new IOException("Pasta inválida: "+name);
                    continue;
                }
                File parent=dest.getParentFile();
                if(!parent.isDirectory()&&!parent.mkdirs())throw new IOException("Não foi possível criar pasta.");
                if(parent.getUsableSpace()<length+32L*1024*1024)throw new IOException("Espaço insuficiente.");
                if(!dest.createNewFile())throw new IOException("Conflito: "+name);
                long count=0;CRC32 crc=new CRC32();
                try(OutputStream out=new BufferedOutputStream(new FileOutputStream(dest))){
                    int n;
                    while((n=archive.read(buffer))!=-1){
                        interrupted();if(n==0)continue;
                        count+=n;total+=n;
                        if(count>length||count>ForjaZipImport.MAX_ENTRY||total>ForjaZipImport.MAX_TOTAL)throw new IOException("Limite de extração atingido.");
                        out.write(buffer,0,n);crc.update(buffer,0,n);if(progress!=null)progress.bytes(total);
                    }
                }
                if(count!=length||(e.getHasCrc()&&crc.getValue()!=e.getCrcValue()))throw new IOException("Integridade 7Z inválida: "+name);
            }
        }
        if(entries==0)throw new IOException("7Z vazio ou inválido.");
    }
    private static void interrupted()throws IOException{
        if(Thread.currentThread().isInterrupted())throw new InterruptedIOException("Importação cancelada.");
    }
}
