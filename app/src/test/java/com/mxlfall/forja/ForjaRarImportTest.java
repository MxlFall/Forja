package com.mxlfall.forja;

import org.junit.Test;
import static org.junit.Assert.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.zip.CRC32;

public class ForjaRarImportTest {
    private static void u16(ByteArrayOutputStream b,int n){b.write(n);b.write(n>>>8);}
    private static void u32(ByteArrayOutputStream b,long n){u16(b,(int)n);u16(b,(int)(n>>>16));}
    private static long crc(byte[] data){CRC32 c=new CRC32();c.update(data);return c.getValue();}
    private static void header(ByteArrayOutputStream out,int type,int flags,byte[] body)throws IOException{
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();bytes.write(type);u16(bytes,flags);u16(bytes,7+body.length);bytes.write(body);
        byte[] h=bytes.toByteArray();u16(out,(int)crc(h));out.write(h);
    }
    private static byte[] archive(String name,byte[] data)throws IOException{
        ByteArrayOutputStream out=new ByteArrayOutputStream();out.write(new byte[]{0x52,0x61,0x72,0x21,0x1a,0x07,0});
        header(out,0x73,0,new byte[6]);
        byte[] n=name.getBytes(StandardCharsets.US_ASCII);
        ByteArrayOutputStream h=new ByteArrayOutputStream();u32(h,data.length);u32(h,data.length);h.write(2);u32(h,crc(data));u32(h,0);h.write(20);h.write(0x30);u16(h,n.length);u32(h,0x20);h.write(n);
        header(out,0x74,0x8000,h.toByteArray());out.write(data);header(out,0x7b,0x4000,new byte[0]);return out.toByteArray();
    }
    @Test public void storedAndTraversal()throws Exception{
        File root=Files.createTempDirectory("forja-rar").toFile();
        try{
            File packed=new File(root,"test.rar"),stage=new File(root,"stage");assertTrue(stage.mkdir());
            byte[] data={1,3,5,7};Files.write(packed.toPath(),archive("game/rom.nes",data));
            ForjaRarImport.extract(packed,stage,null);assertArrayEquals(data,Files.readAllBytes(new File(stage,"game/rom.nes").toPath()));assertTrue(packed.isFile());
            ForjaZipImport.clean(stage);assertTrue(stage.mkdir());Files.write(packed.toPath(),archive("..\\outside.bin",data));
            try{ForjaRarImport.extract(packed,stage,null);fail("Traversal accepted");}catch(IOException expected){}
            assertFalse(new File(root,"outside.bin").exists());
            Files.write(packed.toPath(),new byte[]{0x52,0x61,0x72,0x21,0x1a,0x07,1,0});
            try{ForjaRarImport.preflight(packed);fail("RAR5 accepted");}catch(IOException expected){assertTrue(expected.getMessage().contains("RAR5"));}
        }finally{ForjaZipImport.clean(root);}
    }
}
