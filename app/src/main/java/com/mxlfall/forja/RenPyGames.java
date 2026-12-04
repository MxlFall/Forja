package com.mxlfall.forja;

import android.content.Context;
import android.content.ContentResolver;
import android.database.Cursor;
import android.net.Uri;
import android.provider.DocumentsContract;
import java.io.*;
import java.security.MessageDigest;
import java.util.*;

final class RenPyGames {
    static final class Prepared {
        final File game,saves;
        Prepared(File game,File saves){this.game=game;this.saves=saves;}
    }
    static final String[] COLS={DocumentsContract.Document.COLUMN_DOCUMENT_ID,DocumentsContract.Document.COLUMN_DISPLAY_NAME,DocumentsContract.Document.COLUMN_MIME_TYPE,DocumentsContract.Document.COLUMN_SIZE};
    static final class Entry {
        String id,name,mime; long size;
        boolean dir(){return DocumentsContract.Document.MIME_TYPE_DIR.equals(mime);}
        Entry(Cursor c){id=c.getString(0);name=c.getString(1);mime=c.getString(2);size=c.isNull(3)?-1:c.getLong(3);}
    }
    static ArrayList<Entry> children(ContentResolver r,Uri tree,String id)throws IOException{
        ArrayList<Entry> list=new ArrayList<>();
        try(Cursor c=r.query(DocumentsContract.buildChildDocumentsUriUsingTree(tree,id),COLS,null,null,null)){
            if(c==null)throw new IOException("Não foi possível ler a pasta do jogo.");
            while(c.moveToNext()){if(list.size()>=100000)throw new IOException("Pasta com itens demais.");list.add(new Entry(c));}
        }catch(SecurityException e){throw new IOException("Acesso perdido. Adicione a pasta novamente.",e);}
        return list;
    }
    static boolean marker(String name){if(name==null)return false;String n=name.toLowerCase(Locale.ROOT);return n.endsWith(".rpy")||n.endsWith(".rpyc")||n.endsWith(".rpa");}
    static boolean hasScripts(ContentResolver r,Uri tree,String id,int depth,int[] seen)throws IOException{
        if(depth>20)return false;
        for(Entry e:children(r,tree,id)){
            if(++seen[0]>100000)throw new IOException("Pasta com itens demais.");
            if(!e.dir()&&marker(e.name))return true;
            if(e.dir()&&!"saves".equalsIgnoreCase(e.name)&&hasScripts(r,tree,e.id,depth+1,seen))return true;
        }
        return false;
    }
    static String digest(String s)throws Exception{
        byte[] b=MessageDigest.getInstance("SHA-256").digest(s.getBytes("UTF-8"));
        StringBuilder out=new StringBuilder();for(byte v:b)out.append(String.format(Locale.ROOT,"%02x",v&255));return out.toString();
    }
    static void mkdir(File f)throws IOException{if(!f.isDirectory()&&!f.mkdirs())throw new IOException("Não foi possível criar pasta privada.");}
    static File child(File parent,String name)throws IOException{
        if(name==null||name.isEmpty()||name.equals(".")||name.equals("..")||name.indexOf('/')>=0||name.indexOf('\\')>=0||name.indexOf(0)>=0)throw new IOException("Nome de arquivo inválido.");
        File f=new File(parent,name);
        if(!parent.getCanonicalFile().equals(f.getCanonicalFile().getParentFile()))throw new IOException("Caminho inválido.");
        return f;
    }
    static void remove(File f){if(f.isDirectory()){File[] list=f.listFiles();if(list!=null)for(File c:list)remove(c);}f.delete();}
    static void copy(ContentResolver r,Uri tree,String id,File dest,int depth,Set<String> visited,int[] count)throws IOException{
        if(depth>60||!visited.add(id))throw new IOException("Estrutura de pastas inválida.");
        mkdir(dest);
        for(Entry e:children(r,tree,id)){
            if(++count[0]>100000)throw new IOException("Limite de 100 mil itens atingido.");
            if(depth==0&&e.dir()&&"saves".equalsIgnoreCase(e.name))continue;
            File f=child(dest,e.name);
            if(f.exists())throw new IOException("Nomes de arquivo duplicados.");
            if(e.dir()){copy(r,tree,e.id,f,depth+1,visited,count);continue;}
            if(e.size>=0&&e.size>dest.getUsableSpace())throw new IOException("Espaço insuficiente no armazenamento interno.");
            try(InputStream in=r.openInputStream(DocumentsContract.buildDocumentUriUsingTree(tree,e.id));OutputStream out=new BufferedOutputStream(new FileOutputStream(f))){
                if(in==null)throw new IOException("Não foi possível abrir "+e.name);
                byte[] buf=new byte[65536];int n;while((n=in.read(buf))!=-1){if(Thread.currentThread().isInterrupted())throw new IOException("Cópia interrompida.");out.write(buf,0,n);}
            }
        }
    }
    static Prepared prepare(Context c,Game g)throws Exception{
        Uri uri=Uri.parse(g.uri);
        if(!DocumentsContract.isTreeUri(uri))throw new IOException("Adicione a pasta do jogo, não um executável ou arquivo isolado.");
        ContentResolver r=c.getContentResolver();
        String id=DocumentsContract.getDocumentId(uri);
        File home=new File(c.getFilesDir(),"forja-games/"+digest(g.uri));
        File game=new File(home,"game"),saves=new File(home,"saves"),done=new File(home,"ready");
        mkdir(home);mkdir(saves);
        if(done.isFile()&&game.isDirectory())return new Prepared(game,saves);
        for(Entry e:children(r,uri,id))if(e.dir()&&"game".equalsIgnoreCase(e.name)){id=e.id;break;}
        if(!hasScripts(r,uri,id,0,new int[]{0}))throw new IOException("Nenhum script .rpy, .rpyc ou arquivo .rpa encontrado. Selecione a pasta correta.");
        File staging=new File(home,"importing");remove(staging);
        try{
            copy(r,uri,id,staging,0,new HashSet<>(),new int[]{0});
            if(game.exists())remove(game);
            if(!staging.renameTo(game))throw new IOException("Não foi possível finalizar a importação.");
            if(!done.createNewFile()&&!done.isFile())throw new IOException("Não foi possível concluir a importação.");
            return new Prepared(game,saves);
        }catch(Exception e){remove(staging);throw e;}
    }
}
