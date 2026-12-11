package com.mxlfall.forja;

import android.content.Context;
import android.net.Uri;
import android.graphics.BitmapFactory;
import java.io.*;
import java.util.*;
import java.util.zip.*;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;
import org.json.JSONObject;

/** Validated versioned button packs; legacy engine paths remain available as aliases. */
final class VirtualButtons {
    static final String[] REQUIRED={"cursores_1/cima.png","cursores_1/baixo.png","cursores_1/esquerda.png","cursores_1/direita.png","03_acao/ok.png","02_funcoes/captura_de_tela.png","02_funcoes/avancar.png","02_funcoes/voltar.png","02_funcoes/menu.png","02_funcoes/ocultar.png","02_funcoes/mostrar.png","11_forja/forja.png"};
    private static final String[] METADATA={"catalogo.json","consoles_e_layouts.json","especificacao_controles.json","migracao_v4.json","pares_funcoes.json"};
    static File root(Context c){return new File(c.getFilesDir(),"forja-buttons");}
    static File current(Context c)throws IOException{
        return ForjaButtonFiles.current(c);
    }
    static boolean modern(Context c)throws IOException{
        File f=current(c);return f!=null&&new File(f,"catalogo.json").isFile()&&new File(f,"migracao_v4.json").isFile();
    }
    private static final String EXTRAS="forja-art/Forja_Botoes_Extras.json";
    private static final String EXTRAS_VERSION="8585a288e14559df6a0aa797a81f2c73a45d3fb669d61c335efa420d40dc33ff";
    static boolean complete(Context c)throws IOException{
        File f=current(c);return modern(c)&&f!=null&&new File(f,"extras-v29.txt").isFile()&&EXTRAS_VERSION.equals(GameData.read(new File(f,"extras-v29.txt"),256).trim());
    }
    private static void addExtras(Context c,File stage)throws Exception{
        ByteArrayOutputStream raw=new ByteArrayOutputStream();
        try(InputStream in=c.getAssets().open(EXTRAS)){byte[] buffer=new byte[8192];int n;while((n=in.read(buffer))!=-1){if(raw.size()+n>512*1024)throw new IOException("Complementos muito grandes.");raw.write(buffer,0,n);}}
        byte[] bytes=raw.toByteArray();StringBuilder hex=new StringBuilder();
        for(byte b:MessageDigest.getInstance("SHA-256").digest(bytes))hex.append(String.format(Locale.ROOT,"%02x",b&255));
        if(!EXTRAS_VERSION.equals(hex.toString()))throw new IOException("Integridade dos complementos inválida.");
        JSONObject data=new JSONObject(new String(bytes,StandardCharsets.UTF_8));if(data.length()!=39)throw new IOException("Catálogo complementar incompleto.");
        Iterator<String> keys=data.keys();while(keys.hasNext()){
            String path=keys.next();if(!modernPng(path))throw new IOException("Caminho complementar inválido.");
            File out=new File(stage,path);if(out.isFile())continue;
            String value=data.getString(path),prefix="data:image/webp;base64,";if(!value.startsWith(prefix)||value.length()>256*1024)throw new IOException("Imagem complementar inválida.");
            byte[] image=android.util.Base64.decode(value.substring(prefix.length()),android.util.Base64.DEFAULT);
            BitmapFactory.Options opt=new BitmapFactory.Options();opt.inJustDecodeBounds=true;BitmapFactory.decodeByteArray(image,0,image.length,opt);
            if(opt.outWidth<1||opt.outHeight<1||opt.outWidth>1024||opt.outHeight>1024||!"image/webp".equals(opt.outMimeType))throw new IOException("Dimensões inválidas: "+path);
            opt.inJustDecodeBounds=false;android.graphics.Bitmap bitmap=BitmapFactory.decodeByteArray(image,0,image.length,opt);if(bitmap==null)throw new IOException("Imagem inválida: "+path);
            try{RenPyGames.mkdir(out.getParentFile());try(OutputStream writer=new FileOutputStream(out)){if(!bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG,100,writer))throw new IOException("Falha ao converter arte: "+path);}}finally{bitmap.recycle();}
        }
        GameData.write(new File(stage,"extras-v29.txt"),EXTRAS_VERSION);
    }
    static void clean(File f){
        File[] children=f.listFiles();if(children!=null)for(File child:children)clean(child);
        f.delete();
    }
    private static boolean pngPath(String name){
        return name!=null&&name.length()<=200&&name.matches("[a-z0-9_]+(/[a-z0-9_]+)*[.]png");
    }
    private static boolean modernPng(String name){
        return pngPath(name)&&name.matches("(0[1-9]|1[0-7])_[a-z0-9_]+/.*");
    }
    private static void copyOrLink(File source,File out)throws IOException{
        RenPyGames.mkdir(out.getParentFile());
        try{android.system.Os.link(source.getAbsolutePath(),out.getAbsolutePath());return;}
        catch(android.system.ErrnoException|SecurityException ignored){}
        try(InputStream in=new FileInputStream(source);OutputStream writer=new FileOutputStream(out)){
            byte[] buf=new byte[8192];int n;while((n=in.read(buf))!=-1)writer.write(buf,0,n);
        }
    }
    private static void write(File out,byte[] bytes)throws IOException{
        RenPyGames.mkdir(out.getParentFile());
        try(FileOutputStream writer=new FileOutputStream(out)){writer.write(bytes);}
    }
    static void install(Context c,Uri uri)throws IOException{
        try(InputStream stream=c.getContentResolver().openInputStream(uri)){install(c,stream);}
    }
    static synchronized void install(Context c,InputStream stream)throws IOException{
        File base=root(c);RenPyGames.mkdir(base);
        String id=UUID.randomUUID().toString();
        File stage=new File(base,id);RenPyGames.mkdir(stage);
        Set<String> wanted=new HashSet<>(Arrays.asList(REQUIRED)),seen=new HashSet<>();
        Set<String> metadata=new HashSet<>(Arrays.asList(METADATA));
        Map<String,File> identical=new HashMap<>();
        try{
            if(stream==null)throw new IOException("Não foi possível abrir o ZIP.");
            MessageDigest digest=MessageDigest.getInstance("SHA-256");
            try(ZipInputStream in=new ZipInputStream(new BufferedInputStream(stream))){
                ZipEntry e;int entries=0;long total=0;
                byte[] buf=new byte[8192];
                while((e=in.getNextEntry())!=null){
                    if(++entries>1024)throw new IOException("ZIP com entradas demais.");
                    String name=e.getName();
                    boolean image=!e.isDirectory()&&(wanted.contains(name)||modernPng(name)||pngPath(name));
                    boolean json=!e.isDirectory()&&metadata.contains(name);
                    boolean use=image||json;
                    if(use&&!seen.add(name))throw new IOException("Entrada duplicada: "+name);
                    ByteArrayOutputStream data=use?new ByteArrayOutputStream():null;
                    int n;long length=0;
                    while((n=in.read(buf))!=-1){
                        length+=n;total+=n;
                        if(total>24L*1024*1024||length>4L*1024*1024)throw new IOException("ZIP excede o limite de importação.");
                        if(use)data.write(buf,0,n);
                    }
                    if(use){
                        byte[] bytes=data.toByteArray();File out=new File(stage,name);
                        if(image){
                            BitmapFactory.Options opts=new BitmapFactory.Options();opts.inJustDecodeBounds=true;
                            BitmapFactory.decodeByteArray(bytes,0,bytes.length,opts);
                            if(opts.outWidth<1||opts.outHeight<1||opts.outWidth>1024||opts.outHeight>1024||!"image/png".equals(opts.outMimeType))throw new IOException("PNG inválido: "+name);
                            String hash=android.util.Base64.encodeToString(digest.digest(bytes),android.util.Base64.NO_WRAP);
                            File previous=identical.get(hash);
                            if(previous==null){write(out,bytes);identical.put(hash,out);}
                            else copyOrLink(previous,out);
                        }else{
                            if(bytes.length>1024*1024)throw new IOException("Catálogo muito grande: "+name);
                            new JSONObject(new String(bytes,StandardCharsets.UTF_8));
                            write(out,bytes);
                        }
                    }
                    in.closeEntry();
                }
            }
            if(seen.contains("migracao_v4.json")){
                if(!seen.contains("catalogo.json"))throw new IOException("Catálogo ausente.");
                JSONObject aliases=new JSONObject(GameData.read(new File(stage,"migracao_v4.json"),1024*1024));
                if(aliases.length()>512)throw new IOException("Migração grande demais.");
                Iterator<String> iterator=aliases.keys();
                while(iterator.hasNext()){
                    String old=iterator.next(),next=aliases.getString(old);
                    if(!pngPath(old)||!modernPng(next)||!seen.contains(next))throw new IOException("Alias inválido: "+old);
                    File out=new File(stage,old);
                    if(!out.exists())copyOrLink(new File(stage,next),out);
                }
            }
            for(String name:REQUIRED)if(!new File(stage,name).isFile())
                throw new IOException("Botão obrigatório ausente: "+name);
            addExtras(c,stage);
            GameData.write(new File(base,"active.txt"),id);
        }catch(Exception e){clean(stage);if(e instanceof IOException)throw (IOException)e;throw new IOException(e);}
    }
}
