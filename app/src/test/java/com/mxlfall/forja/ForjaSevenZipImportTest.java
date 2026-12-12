package com.mxlfall.forja;

import java.io.*;
import java.nio.file.Files;
import org.apache.commons.compress.archivers.sevenz.SevenZArchiveEntry;
import org.apache.commons.compress.archivers.sevenz.SevenZOutputFile;
import org.junit.Test;
import static org.junit.Assert.*;

public final class ForjaSevenZipImportTest {
    private static final byte[] DATA={1,2,3,4,5};
    private static void create(File root,File archive,String name)throws IOException{
        File original=new File(root,"original.bin");Files.write(original.toPath(),DATA);
        try(SevenZOutputFile out=new SevenZOutputFile(archive)){
            SevenZArchiveEntry entry=out.createArchiveEntry(original,name);
            out.putArchiveEntry(entry);out.write(DATA);out.closeArchiveEntry();
        }
    }
    @Test public void extractAndVerify()throws Exception{
        File root=Files.createTempDirectory("forja7z").toFile();
        try{
            File archive=new File(root,"game.7z"),stage=new File(root,"stage");
            assertTrue(stage.mkdir());create(root,archive,"game/file.bin");
            ForjaSevenZipImport.extract(archive,stage,null);
            assertArrayEquals(DATA,Files.readAllBytes(new File(stage,"game/file.bin").toPath()));
            assertTrue(archive.isFile());
            try{ForjaSevenZipImport.extract(archive,stage,null);fail("non-empty stage accepted");}catch(IOException expected){}
        }finally{ForjaZipImport.clean(root);}
    }
    @Test public void rejectTraversal()throws Exception{
        File root=Files.createTempDirectory("forja7z").toFile();
        try{
            File archive=new File(root,"bad.7z"),stage=new File(root,"stage");
            assertTrue(stage.mkdir());create(root,archive,"../outside.bin");
            try{ForjaSevenZipImport.extract(archive,stage,null);fail("unsafe path accepted");}catch(IOException expected){}
            assertFalse(new File(root,"outside.bin").exists());
        }finally{ForjaZipImport.clean(root);}
    }
}
