package com.mxlfall.forja;

import android.content.Context;
import android.net.Uri;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import java.io.*;
import java.util.*;
import java.util.zip.*;

/** Imports the original console artwork; decodes small thumbnails for the grid. */
final class ConsoleArtwork {
    static final String[][] FAMILY={
        {"Nintendo","Logos/Nintendo.png"},{"Sony","Logos/Sony PlayStation.png"},
        {"PC","Logos/PC.png"},{"SEGA","Logos/Sega.png"},{"Atari","Logos/Atari.png"},
        {"Celular","Logos/Celular.png"},{"Xbox","Logos/Xbox.png"}
    };
    static final String[][] SYSTEM={
        {"Nintendo (NES)","Controles/Nintendo (NES).png"},
        {"Super Nintendo (SNES)","Controles/Super Nintendo (SNES).png"},
        {"Nintendo 64 (N64)","Controles/Nintendo 64 (N64).png"},
        {"Visual Novel","Controles/Ren'Py.png"},{"RPG Maker","Controles/RPGM.png"},
        {"PlayStation (PSX)","Controles/PlayStation (PSX).png"},
        {"PlayStation Portable (PSP)","Controles/PlayStation Portable (PSP).png"},
        {"PlayStation 2 (PS2)","Controles/PlayStation 2 (PS2).png"},
        {"Nintendo Game Cube (NGB)","Controles/Nintendo Game Cube (NGB).png"}
    };
    static File root(Context c){return new File(c.getFilesDir(),"forja-console-art");}
    static String active(Context c){
        try{
            String id=GameData.read(new File(root(c),"active.txt"),256).trim();
            if(id.matches("[a-f0-9-]{36}")&&new File(root(c),id).isDirectory())return id;
        }catch(IOException ignored){}
        return "";
    }
    static String path(String key,boolean family){
        for(String[] e:family?FAMILY:SYSTEM)if(e[0].equals(key))return e[1];
        return null;
    }
    static Bitmap thumbnail(Context c,String key,boolean family){
        String rel=path(key,family),id=active(c);
        if(rel==null||id.isEmpty())return null;
        return decode(new File(new File(root(c),id),rel),320);
    }
    static Bitmap decode(File f,int max){
        BitmapFactory.Options opt=new BitmapFactory.Options();opt.inJustDecodeBounds=true;
        BitmapFactory.decodeFile(f.getPath(),opt);
        if(opt.outWidth<1||opt.outHeight<1||opt.outWidth>8192||opt.outHeight>8192)return null;
        int sample=1;while(Math.max(opt.outWidth,opt.outHeight)/sample>max*2)sample*=2;
        opt.inJustDecodeBounds=false;opt.inSampleSize=sample;
        Bitmap bitmap=BitmapFactory.decodeFile(f.getPath(),opt);
        if(bitmap==null)return null;
        int longest=Math.max(bitmap.getWidth(),bitmap.getHeight());
        if(longest<=max)return bitmap;
        float ratio=(float)max/longest;
        Bitmap scaled=Bitmap.createScaledBitmap(bitmap,Math.max(1,Math.round(bitmap.getWidth()*ratio)),Math.max(1,Math.round(bitmap.getHeight()*ratio)),true);
        if(scaled!=bitmap)bitmap.recycle();
        return scaled;
    }
    static void install(Context c,Uri uri)throws IOException{
        try(InputStream stream=c.getContentResolver().openInputStream(uri)){install(c,stream);}
    }
    static void install(Context c,InputStream stream)throws IOException{
        File base=root(c);RenPyGames.mkdir(base);
        String id=UUID.randomUUID().toString();File stage=new File(base,id);RenPyGames.mkdir(stage);
        HashSet<String> wanted=new HashSet<>(),seen=new HashSet<>();
        for(String[][] group:new String[][][]{FAMILY,SYSTEM})for(String[] item:group)wanted.add(item[1]);
        try{
            if(stream==null)throw new IOException("Não foi possível abrir o ZIP.");
            try(ZipInputStream zip=new ZipInputStream(new BufferedInputStream(stream))){
                byte[] buf=new byte[32768];long total=0;int entries=0;ZipEntry entry;
                while((entry=zip.getNextEntry())!=null){
                    if(++entries>128)throw new IOException("ZIP com entradas demais.");
                    String name=entry.getName();
                    boolean take=wanted.contains(name)&&!entry.isDirectory();
                    if(take&&!seen.add(name))throw new IOException("Imagem duplicada: "+name);
                    File target=take?new File(stage,name):null;
                    if(take)RenPyGames.mkdir(target.getParentFile());
                    try(OutputStream out=take?new FileOutputStream(target):null){
                        int n;long size=0;
                        while((n=zip.read(buf))!=-1){
                            total+=n;size+=n;
                            if(total>64L*1024*1024||size>12L*1024*1024)throw new IOException("ZIP excede o limite de importação.");
                            if(out!=null)out.write(buf,0,n);
                        }
                    }
                    if(take){
                        BitmapFactory.Options options=new BitmapFactory.Options();options.inJustDecodeBounds=true;
                        BitmapFactory.decodeFile(target.getPath(),options);
                        if(!"image/png".equals(options.outMimeType)||options.outWidth<1||options.outHeight<1||options.outWidth>8192||options.outHeight>8192)
                            throw new IOException("PNG inválido: "+name);
                    }
                    zip.closeEntry();
                }
            }
            for(String[] item:FAMILY)if(!item[0].equals("Xbox")&&!seen.contains(item[1]))throw new IOException("Logo ausente: "+item[0]);
            for(String[] item:SYSTEM)if(!seen.contains(item[1]))throw new IOException("Imagem ausente: "+item[0]);
            GameData.write(new File(base,"active.txt"),id);
        }catch(Exception e){
            VirtualButtons.clean(stage);
            if(e instanceof IOException)throw (IOException)e;
            throw new IOException(e);
        }
    }
}
