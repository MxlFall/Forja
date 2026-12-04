package com.mxlfall.forja;

import android.content.Context;
import android.net.Uri;
import android.graphics.BitmapFactory;
import java.io.*;
import java.util.*;
import java.util.zip.*;

/** Import only the VN assets from the user's original Forja PNG ZIP. */
final class VirtualButtons {
    static final String[] REQUIRED={"cursores_1/cima.png","cursores_1/baixo.png","cursores_1/esquerda.png","cursores_1/direita.png","03_acao/ok.png","02_funcoes/captura_de_tela.png","02_funcoes/avancar.png","02_funcoes/voltar.png","02_funcoes/menu.png","02_funcoes/ocultar.png","02_funcoes/mostrar.png","11_forja/forja.png"};
    static File root(Context c){return new File(c.getFilesDir(),"forja-buttons");}
    static File current(Context c)throws IOException{
        File base=root(c).getCanonicalFile();
        File marker=new File(base,"active.txt");
        if(!marker.isFile())return null;
        String name=GameData.read(marker,256).trim();
        if(!name.matches("[a-f0-9-]{36}"))return null;
        File f=GameData.safeChild(base,name);
        return f.isDirectory()?f:null;
    }
    static void clean(File f){
        File[] children=f.listFiles();if(children!=null)for(File child:children)clean(child);
        f.delete();
    }
    static void install(Context c,Uri uri)throws IOException{
        try(InputStream stream=c.getContentResolver().openInputStream(uri)){install(c,stream);}
    }
    static void install(Context c,InputStream stream)throws IOException{
        File base=root(c);RenPyGames.mkdir(base);
        String id=UUID.randomUUID().toString();
        File stage=new File(base,id);RenPyGames.mkdir(stage);
        HashSet<String> wanted=new HashSet<>(Arrays.asList(REQUIRED)),seen=new HashSet<>();
        try{
            if(stream==null)throw new IOException("Não foi possível abrir o ZIP.");
            try(ZipInputStream in=new ZipInputStream(new BufferedInputStream(stream))){
                ZipEntry e;int entries=0;long total=0;
                byte[] buf=new byte[8192];
                while((e=in.getNextEntry())!=null){
                    if(++entries>512)throw new IOException("ZIP com entradas demais.");
                    String name=e.getName();
                    boolean use=wanted.contains(name)&&!e.isDirectory();
                    if(use&&!seen.add(name))throw new IOException("Imagem duplicada: "+name);
                    ByteArrayOutputStream data=use?new ByteArrayOutputStream():null;
                    int n;long length=0;
                    while((n=in.read(buf))!=-1){
                        length+=n;total+=n;
                        if(total>24L*1024*1024||length>4L*1024*1024)throw new IOException("ZIP excede o limite de importação.");
                        if(use)data.write(buf,0,n);
                    }
                    if(use){
                        byte[] bytes=data.toByteArray();
                        BitmapFactory.Options opts=new BitmapFactory.Options();opts.inJustDecodeBounds=true;
                        BitmapFactory.decodeByteArray(bytes,0,bytes.length,opts);
                        if(opts.outWidth<1||opts.outHeight<1||opts.outWidth>1024||opts.outHeight>1024||!"image/png".equals(opts.outMimeType))throw new IOException("PNG inválido: "+name);
                        File out=new File(stage,name);RenPyGames.mkdir(out.getParentFile());
                        try(FileOutputStream writer=new FileOutputStream(out)){writer.write(bytes);}
                    }
                    in.closeEntry();
                }
            }
            if(!seen.containsAll(wanted))throw new IOException("O ZIP não contém todos os botões VN esperados.");
            GameData.write(new File(base,"active.txt"),id);
        }catch(Exception e){clean(stage);if(e instanceof IOException)throw (IOException)e;throw new IOException(e);}
    }
}
