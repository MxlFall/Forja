package com.mxlfall.forja;

import java.io.*;
import java.util.*;

/** Five named copies of existing native saves, never a live memory snapshot.
 * Recovery directories are independent play-throughs, not active-save overwrites.
 */
final class RpgClassicSlots {
    private final File active,copies,recoveries,index;
    private final int version;
    static final class Slot {
        final int number;final String revision,copy,name;final long time;
        Slot(int n,String r,String c,String name,long t){number=n;revision=r;copy=c;this.name=name;time=t;}
        boolean occupied(){return !copy.isEmpty();}
    }
    private static File safe(File f)throws IOException{
        if(!f.getAbsoluteFile().equals(f.getCanonicalFile()))throw new IOException("Caminho inválido.");
        return f;
    }
    private static File dir(File p,String name)throws IOException{
        File f=safe(new File(safe(p),name));if(!f.isDirectory()&&!f.mkdir())throw new IOException("Pasta indisponível: "+name);return f;
    }
    private static File root(File slots,int v)throws IOException{
        if(v<1||v>3)throw new IOException("Motor RGSS inválido.");
        if(!safe(slots).isDirectory())throw new IOException("Pasta Slots inválida.");
        return dir(slots,"RGSS"+v);
    }
    static File recoveryFolder(File slots,int v,String name)throws IOException{
        if(name==null||!name.matches("recuperacao-[0-9a-f-]{36}"))throw new IOException("Recuperação inválida.");
        File f=safe(new File(dir(root(slots,v),"Recuperacoes"),name));
        if(!f.isDirectory())throw new IOException("Recuperação inexistente.");
        return f;
    }
    static File[] recoveries(File slots,int v)throws IOException{
        File parent=dir(root(slots,v),"Recuperacoes");
        File[] all=parent.listFiles();if(all==null)throw new IOException("Recuperações inacessíveis.");
        ArrayList<File> result=new ArrayList<>();
        for(File f:all)try{result.add(recoveryFolder(slots,v,f.getName()));}catch(IOException ignored){}
        result.sort(Comparator.comparingLong(File::lastModified).reversed());return result.toArray(new File[0]);
    }
    RpgClassicSlots(File active,File slots,int v)throws IOException{
        this.active=safe(active);version=v;
        File r=root(slots,v);copies=dir(r,"Copias");recoveries=dir(r,"Recuperacoes");index=safe(new File(r,"slots.properties"));
        if(!active.isDirectory()||active.equals(copies)||active.getPath().startsWith(copies.getPath()+File.separator)||copies.getPath().startsWith(active.getPath()+File.separator))
            throw new IOException("Saves e cópias precisam ficar separados.");
    }
    private Properties read()throws IOException{
        Properties p=new Properties();
        safe(index);
        if(index.exists()){
            if(!index.isFile()||index.length()>32768)throw new IOException("Índice inválido.");
            try(InputStream in=new FileInputStream(index)){p.load(in);}catch(IllegalArgumentException e){throw new IOException("Índice inválido.",e);}
        }
        return p;
    }
    private void write(Properties p)throws IOException{
        safe(index);
        File temp=File.createTempFile(".slots-",".tmp",index.getParentFile());
        try{
            try(FileOutputStream out=new FileOutputStream(temp)){p.store(out,"Forja RGSS slots");out.getFD().sync();}
            if(!temp.renameTo(index))throw new IOException("Não foi possível gravar os slots.");
        }finally{temp.delete();}
    }
    private Slot get(Properties p,int n)throws IOException{
        if(n<1||n>5)throw new IOException("Slot inválido.");
        String prefix=n+".",copy=p.getProperty(prefix+"copy","");
        if(copy.isEmpty())return new Slot(n,"-","","",0);
        if(!copy.matches("slot-[0-9a-f-]{36}")||!safe(new File(copies,copy)).isDirectory())throw new IOException("Cópia de slot inexistente ou inválida.");
        String rev=p.getProperty(prefix+"revision",""),name=p.getProperty(prefix+"name","");
        if(!rev.matches("[0-9a-f-]{36}")||name.length()>48)throw new IOException("Metadados inválidos.");
        try{return new Slot(n,rev,copy,name,Long.parseLong(p.getProperty(prefix+"time","0")));}
        catch(NumberFormatException e){throw new IOException("Data inválida.",e);}
    }
    private Slot check(Properties p,int n,String rev)throws IOException{
        Slot s=get(p,n);if(!s.revision.equals(rev))throw new IOException("O slot mudou. Selecione novamente.");return s;
    }
    private void set(Properties p,Slot s){
        String k=s.number+".";p.setProperty(k+"copy",s.copy);p.setProperty(k+"revision",s.revision);p.setProperty(k+"name",s.name);p.setProperty(k+"time",Long.toString(s.time));
    }
    private String revision(){return UUID.randomUUID().toString();}
    synchronized Slot[] list()throws IOException{
        Properties p=read();Slot[] result=new Slot[5];for(int i=1;i<=5;i++)result[i-1]=get(p,i);return result;
    }
    private void discardUnreferenced(Properties p,String copy){
        if(copy.isEmpty())return;
        for(int n=1;n<=5;n++)if(copy.equals(p.getProperty(n+".copy")))return;
        // If verification/cleanup fails, retain the old bytes; never risk active saves.
        try{RpgSaveCopies.discard(copies,copy,version);}catch(IOException ignored){}
    }
    synchronized Slot save(int n,String revision)throws IOException{
        Properties p=read();Slot old=check(p,n,revision);
        File snapshot=RpgSaveCopies.create(active,copies,version);
        Slot next=new Slot(n,revision(),snapshot.getName(),old.name,System.currentTimeMillis());
        set(p,next);
        try{write(p);}catch(IOException e){discardUnreferenced(read(),snapshot.getName());throw e;}
        discardUnreferenced(p,old.copy);return next;
    }
    synchronized void rename(int n,String revision,String name)throws IOException{
        Properties p=read();Slot s=check(p,n,revision);
        if(!s.occupied()||name==null||name.length()>48||name.indexOf('\0')>=0)throw new IOException("Nome inválido.");
        set(p,new Slot(n,revision(),s.copy,name.trim(),s.time));write(p);
    }
    synchronized void delete(int n,String revision)throws IOException{
        Properties p=read();Slot old=check(p,n,revision);
        if(!old.occupied())throw new IOException("Slot vazio.");
        for(String k:new String[]{"copy","revision","name","time"})p.remove(n+"."+k);
        write(p);discardUnreferenced(p,old.copy);
    }
    synchronized File recover(int n,String revision)throws IOException{
        Properties p=read();Slot s=check(p,n,revision);
        if(!s.occupied())throw new IOException("Slot vazio.");
        return RpgSaveCopies.recoverTo(copies,s.copy,version,recoveries);
    }
}
