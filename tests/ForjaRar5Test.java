package com.mxlfall.forja;

import java.io.*;
import java.nio.file.*;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

public final class ForjaRar5Test {
    static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    public static void main(String[] args)throws Exception{
        File fixture=new File(args[0]),root=Files.createTempDirectory("forja-rar5-test").toFile();
        try{
            File stage=new File(root,"stage");check(stage.mkdir(),"stage");
            File stored=new File(fixture,"test_read_format_rar5_stored.rar");
            ForjaRar5Import.extract(stored,stage,null);
            check(Arrays.equals("hello libarchive test suite!\n".getBytes(StandardCharsets.UTF_8),Files.readAllBytes(new File(stage,"helloworld.txt").toPath())),"stored bytes");
            check(stored.isFile(),"source preserved");
            ForjaZipImport.clean(stage);check(stage.mkdir(),"reset");
            ForjaRar5Import.extract(new File(fixture,"test_read_format_rar5_compressed.rar"),stage,null);
            byte[] result=Files.readAllBytes(new File(stage,"test.bin").toPath());
            check(result.length==1200,"compressed bytes");
            ByteBuffer values=ByteBuffer.wrap(result).order(ByteOrder.LITTLE_ENDIAN);
            for(int k=1;k<=300;k++)check(values.getInt()==Math.max(0,k*k-3*k+1),"compressed value "+k);
            for(String unsupported:new String[]{"encrypted","encrypted_filenames","symlink","hardlink"}){
                ForjaZipImport.clean(stage);check(stage.mkdir(),"reset "+unsupported);
                try{ForjaRar5Import.extract(new File(fixture,"test_read_format_rar5_"+unsupported+".rar"),stage,null);throw new AssertionError("accepted "+unsupported);}
                catch(IOException expected){}
            }
            System.out.println("RAR5: stored, compressed and rejection fixtures passed");
        }finally{ForjaZipImport.clean(root);}
    }
}
