package com.mxlfall.forja;

import java.io.*;
import java.nio.ByteBuffer;
import java.nio.charset.*;
import java.util.*;

/** RAR5 reader backed by a pinned libarchive. Writes ordinary files only. */
final class ForjaRar5Import {
    static boolean matches(File source)throws IOException{
        try(InputStream in=new FileInputStream(source)){
            byte[] magic={0x52,0x61,0x72,0x21,0x1a,0x07,1,0};
            for(byte b:magic)if(in.read()!=(b&255))return false;
            return true;
        }
    }
    private static final class Native {
        static {System.loadLibrary("forja_rar5");}
        static native long open(byte[] path)throws IOException;
        static native byte[] next(long handle)throws IOException;
        static native long size(long handle)throws IOException;
        static native int read(long handle,byte[] buffer)throws IOException;
        static native void close(long handle);
    }
    private static void interrupted()throws IOException{
        if(Thread.currentThread().isInterrupted())throw new InterruptedIOException("Importação cancelada.");
    }
    static void extract(File source,File stage,ForjaZipImport.Progress progress)throws IOException{
        if(!source.isFile()||!source.getAbsolutePath().equals(source.getCanonicalPath())||source.length()>ForjaZipImport.MAX_ENTRY||!matches(source))throw new IOException("RAR5 inválido ou grande demais.");
        if(!stage.isDirectory()||!stage.getAbsolutePath().equals(stage.getCanonicalPath()))throw new IOException("Área temporária inválida.");
        String[] initial=stage.list();if(initial==null||initial.length!=0)throw new IOException("Área temporária não está vazia.");
        long handle;
        try{handle=Native.open(source.getPath().getBytes(StandardCharsets.UTF_8));}
        catch(LinkageError e){throw new IOException("Leitor RAR5 indisponível nesta compilação.",e);}
        if(handle==0)throw new IOException("Não foi possível abrir RAR5.");
        int entries=0;long total=0;
        Set<String> seen=new HashSet<>();byte[] buffer=new byte[65536];
        try{
            byte[] raw;
            while((raw=Native.next(handle))!=null){
                interrupted();
                if(++entries>ForjaZipImport.MAX_ENTRIES)throw new IOException("RAR5 com entradas demais.");
                String name=ForjaZipImport.path(StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(raw)).toString().replace('\\','/'));
                if(!seen.add(name.toLowerCase(Locale.ROOT)))throw new IOException("Entrada duplicada: "+name);
                File dest=new File(stage,name);
                if(!dest.getAbsolutePath().equals(dest.getCanonicalPath())||!dest.getPath().startsWith(stage.getPath()+File.separator))throw new IOException("Destino inválido.");
                long size=Native.size(handle);
                if(size==-1){
                    if(Native.read(handle,buffer)!=0||(!dest.isDirectory()&&!dest.mkdirs()))throw new IOException("Pasta inválida.");
                    continue;
                }
                if(size<0||size>ForjaZipImport.MAX_ENTRY||size>ForjaZipImport.MAX_TOTAL-total)throw new IOException("Limite de extração atingido.");
                File parent=dest.getParentFile();
                if(!parent.isDirectory()&&!parent.mkdirs())throw new IOException("Não foi possível criar pasta.");
                if(parent.getUsableSpace()<size+32L*1024*1024)throw new IOException("Espaço insuficiente.");
                if(!dest.createNewFile())throw new IOException("Conflito: "+name);
                long count=0;
                try(OutputStream out=new BufferedOutputStream(new FileOutputStream(dest))){
                    int n;
                    while((n=Native.read(handle,buffer))!=0){
                        interrupted();if(n<0||n>size-count)throw new IOException("Tamanho RAR5 inválido.");
                        out.write(buffer,0,n);count+=n;total+=n;if(progress!=null)progress.bytes(total);
                    }
                }
                if(count!=size)throw new IOException("RAR5 incompleto: "+name);
            }
        }finally{Native.close(handle);}
        if(entries==0)throw new IOException("RAR5 vazio ou inválido.");
    }
}
