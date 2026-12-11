package com.mxlfall.forja;

import java.io.*;
import java.nio.file.Files;
import java.util.zip.*;

public final class ForjaImportTest {
    static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    static byte[] zip(String name,byte[] data)throws IOException{
        ByteArrayOutputStream out=new ByteArrayOutputStream();
        try(ZipOutputStream z=new ZipOutputStream(out)){z.putNextEntry(new ZipEntry(name));z.write(data);z.closeEntry();}return out.toByteArray();
    }
    public static void main(String[] args)throws Exception{
        byte[] rom=new byte[64];rom[0]=(byte)0x80;rom[1]=0x37;rom[2]=0x12;rom[3]=0x40;
        byte[] title="FORJA TESTE".getBytes("US-ASCII");System.arraycopy(title,0,rom,32,title.length);rom[63]=2;
        ForjaRomMetadata m=ForjaRomMetadata.inspect("externo.z64",new ByteArrayInputStream(rom));
        check(m.system.equals("Nintendo 64 (N64)")&&m.title.equals("FORJA TESTE")&&m.version.equals("2"),"N64 header");
        byte[] swapped=rom.clone();for(int i=0;i<swapped.length;i+=2){byte x=swapped[i];swapped[i]=swapped[i+1];swapped[i+1]=x;}
        check(ForjaRomMetadata.inspect("externo.v64",new ByteArrayInputStream(swapped)).title.equals("FORJA TESTE"),"N64 swapped");
        File root=Files.createTempDirectory("forja-import-test").toFile();
        try{
            File stage=new File(root,"stage");check(stage.mkdir(),"stage");
            ForjaZipImport.extract(new ByteArrayInputStream(zip("game/rom.z64",rom)),stage,null);
            check(java.util.Arrays.equals(rom,Files.readAllBytes(new File(stage,"game/rom.z64").toPath())),"ZIP bytes");
            ForjaZipImport.clean(stage);check(stage.mkdir(),"stage reset");
            for(String invalid:new String[]{"../outside","/outside","C:/outside","a/../../outside","a\\outside","a//b"}){
                boolean rejected=false;try{ForjaZipImport.extract(new ByteArrayInputStream(zip(invalid,rom)),stage,null);}catch(IOException e){rejected=true;}
                check(rejected,"unsafe path accepted "+invalid);check(!new File(root,"outside").exists(),"escaped staging");
            }
            check(ForjaRomMetadata.cleanName("../a:b").indexOf('/')<0,"safe name");
            File source=new File(root,"source"),target=new File(root,"copy");check(source.mkdir()&&target.mkdir(),"copy roots");
            File nested=new File(source,"game");check(nested.mkdir(),"nested");
            Files.write(new File(nested,"script.rpy").toPath(),rom);
            ForjaFolderCopy.copy(source,target,null);
            check(java.util.Arrays.equals(rom,Files.readAllBytes(new File(target,"game/script.rpy").toPath())),"folder copy bytes");
            check(new File(nested,"script.rpy").isFile(),"source preserved");
            boolean rejected=false;try{ForjaFolderCopy.copy(source,target,null);}catch(IOException e){rejected=true;}
            check(rejected,"non-empty target");
            File inside=new File(source,"inside");check(inside.mkdir(),"inside");rejected=false;
            try{ForjaFolderCopy.copy(source,inside,null);}catch(IOException e){rejected=true;}check(rejected,"overlapping target");
            File link=new File(source,"escape");Files.createSymbolicLink(link.toPath(),root.toPath());
            File target2=new File(root,"copy2");check(target2.mkdir(),"copy2");rejected=false;
            try{ForjaFolderCopy.copy(source,target2,null);}catch(IOException e){rejected=true;}check(rejected,"symlink accepted");
        }finally{ForjaZipImport.clean(root);}
        System.out.println("ForjaImportTest: OK");
    }
}
