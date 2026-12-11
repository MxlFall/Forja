package com.mxlfall.forja;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Bounded header inspection. No ROM execution and no invented revisions. */
final class ForjaRomMetadata {
    final String system,title,version;
    ForjaRomMetadata(String system,String title,String version){this.system=system;this.title=title;this.version=version;}
    static String baseName(String name){int dot=name.lastIndexOf('.');return dot>0?name.substring(0,dot):name;}
    static int u(byte[] b,int i){return b[i]&255;}
    static String ascii(byte[] b,int start,int n){
        if(start<0||start+n>b.length)return "";
        StringBuilder out=new StringBuilder();for(int i=start;i<start+n;i++){int c=u(b,i);if(c==0)break;if(c<32||c>126)return "";out.append((char)c);}return out.toString().trim();
    }
    static byte[] header(InputStream in,int limit)throws IOException{
        ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] buf=new byte[1024];int n;
        while(out.size()<limit&&(n=in.read(buf,0,Math.min(buf.length,limit-out.size())))!=-1){if(n==0)continue;out.write(buf,0,n);}return out.toByteArray();
    }
    static ForjaRomMetadata inspect(String name,InputStream in)throws IOException{
        byte[] b=header(in,512);String system=Systems.classify(name),title="",version="";
        if(b.length>=64){
            int magic=(u(b,0)<<24)|(u(b,1)<<16)|(u(b,2)<<8)|u(b,3);
            if(magic==0x80371240||magic==0x37804012||magic==0x40123780){
                byte[] n=b.clone();if(magic==0x37804012)for(int i=0;i+1<n.length;i+=2){byte t=n[i];n[i]=n[i+1];n[i+1]=t;}
                if(magic==0x40123780)for(int i=0;i+3<n.length;i+=4){byte a=n[i],c=n[i+1];n[i]=n[i+3];n[i+1]=n[i+2];n[i+2]=c;n[i+3]=a;}
                return new ForjaRomMetadata("Nintendo 64 (N64)",fallback(ascii(n,32,20),name),Integer.toString(u(n,63)));
            }
        }
        if(b.length>=16&&u(b,0)==0x4e&&u(b,1)==0x45&&u(b,2)==0x53&&u(b,3)==0x1a)return new ForjaRomMetadata("Nintendo (NES)",baseName(name),"");
        if(b.length>=0x150&&u(b,0x104)==0xce&&u(b,0x105)==0xed&&u(b,0x106)==0x66&&u(b,0x107)==0x66){
            int checksum=0;for(int i=0x134;i<=0x14c;i++)checksum=(checksum-u(b,i)-1)&255;
            if(checksum==u(b,0x14d)){boolean cgb=(u(b,0x143)&0x80)!=0;return new ForjaRomMetadata(cgb?"Game Boy Color":"Game Boy",fallback(ascii(b,0x134,cgb?11:16),name),Integer.toString(u(b,0x14c)));}
        }
        if(b.length>=0xc0&&u(b,0xb2)==0x96&&u(b,4)==0x24&&u(b,5)==0xff&&u(b,6)==0xae&&u(b,7)==0x51){
            int sum=0;for(int i=0xa0;i<=0xbc;i++)sum=(sum-u(b,i))&255;sum=(sum-0x19)&255;
            if(sum==u(b,0xbd))return new ForjaRomMetadata("Game Boy Advance",fallback(ascii(b,0xa0,12),name),Integer.toString(u(b,0xbc)));
        }
        if("Nintendo DS".equals(system)&&b.length>=0x160){int crc=0xffff;for(int i=0;i<0x15e;i++){crc^=u(b,i);for(int bit=0;bit<8;bit++)crc=(crc&1)!=0?(crc>>>1)^0xa001:crc>>>1;}if(crc==(u(b,0x15e)|(u(b,0x15f)<<8))){title=ascii(b,0,12);if(!title.isEmpty())version=Integer.toString(u(b,0x1e));}}
        return new ForjaRomMetadata(system,fallback(title,name),version);
    }
    static String fallback(String title,String name){return title==null||title.trim().isEmpty()?baseName(name):title.trim();}
    static String cleanName(String name){String n=name.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]","_").trim().replaceAll("^[.]+|[. ]+$","");if(n.length()>100)n=n.substring(0,100);return n.isEmpty()?"Jogo":n;}
}
