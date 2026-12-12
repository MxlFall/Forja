package com.mxlfall.forja;

import com.github.junrar.Archive;
import com.github.junrar.rarfile.FileHeader;
import com.github.junrar.rarfile.HostSystem;
import java.io.*;
import java.util.*;
import java.util.zip.CRC32;

/** RAR4 extraction only using Junrar 7.5.5. UnRAR-derived code must not
 * be used to recreate the proprietary RAR compression algorithm.
 * No password, multipart, RAR5, or special filesystem entries supported. */
final class ForjaRarImport {
    private static final byte[] SIGNATURE={0x52,0x61,0x72,0x21,0x1a,0x07,0x00};
    private static void checkInterrupted()throws IOException{
        if(Thread.currentThread().isInterrupted())throw new InterruptedIOException("Importação cancelada.");
    }
    private static int u16(RandomAccessFile in)throws IOException{return in.readUnsignedByte()|(in.readUnsignedByte()<<8);}
    private static long u32(RandomAccessFile in)throws IOException{return (long)u16(in)|((long)u16(in)<<16);}
    // Reject unsupported or excessive headers before the third-party parser
    // constructs its list. Allow normal RAR4 file headers and non-file records.
    static void preflight(File source)throws IOException{
        if(!source.isFile()||!source.getAbsolutePath().equals(source.getCanonicalPath())||source.length()>ForjaZipImport.MAX_ENTRY)throw new IOException("RAR inválido ou grande demais.");
        try(RandomAccessFile in=new RandomAccessFile(source,"r")){
            byte[] magic=new byte[7];in.readFully(magic);
            if(magic[0]==0x52&&magic[1]==0x61&&magic[2]==0x72&&magic[3]==0x21&&magic[4]==0x1a&&magic[5]==0x07&&magic[6]==1)throw new IOException("RAR5 ainda não suportado. Extraia o arquivo antes de importar.");
            if(!Arrays.equals(magic,SIGNATURE))throw new IOException("Assinatura RAR4 inválida.");
            int count=0;boolean main=false,end=false;long metadata=0;
            while(in.getFilePointer()<in.length()){
                checkInterrupted();
                long start=in.getFilePointer();if(++count>ForjaZipImport.MAX_ENTRIES+100)throw new IOException("RAR com registros demais.");
                u16(in);int type=in.readUnsignedByte(),flags=u16(in),size=u16(in);
                if(size<7||size>in.length()-start)throw new IOException("Cabeçalho RAR inválido.");
                metadata+=size;if(metadata>16L*1024*1024)throw new IOException("Metadados RAR excedem o limite.");
                if(!main&&type!=0x73)throw new IOException("Cabeçalho principal RAR ausente.");
                if(type==0x73){
                    if(main||size<13||(flags&0x0001)!=0||(flags&0x0080)!=0)throw new IOException("RAR multipartes ou protegido por senha não suportado.");
                    main=true;
                }
                long packed=0;
                if((flags&0x8000)!=0||type==0x74||type==0x7a){
                    if(size<11)throw new IOException("Registro RAR incompleto.");
                    packed=u32(in);
                }
                if(type==0x74||type==0x7a){
                    if(size<32||(flags&0x0100)!=0||(flags&0x0007)!=0)throw new IOException("Entrada RAR grande, dividida ou criptografada não suportada.");
                }
                long next=start+size+packed;
                if(next<=start||next>in.length())throw new IOException("Tamanho RAR inválido.");
                in.seek(next);
                if(type==0x7b){end=true;break;}
            }
            if(!main||!end)throw new IOException("RAR incompleto ou sem final válido.");
        }
    }
    static void extract(File source,File stage,ForjaZipImport.Progress progress)throws IOException{
        preflight(source);
        if(!stage.isDirectory()||!stage.getAbsolutePath().equals(stage.getCanonicalPath()))throw new IOException("Área temporária inválida.");
        String[] initial=stage.list();if(initial==null||initial.length!=0)throw new IOException("Área temporária não está vazia.");
        Set<String> seen=new HashSet<>();long total=0;int entries=0;
        try(Archive archive=new Archive(source)){
            if(archive.getMainHeader()==null||archive.getMainHeader().isMultiVolume()||archive.isEncrypted()||archive.isPasswordProtected())throw new IOException("RAR protegido ou multipartes não suportado.");
            for(FileHeader h:archive.getFileHeaders()){
                checkInterrupted();if(++entries>ForjaZipImport.MAX_ENTRIES)throw new IOException("RAR com entradas demais.");
                if(h.isEncrypted()||h.isSplitBefore()||h.isSplitAfter())throw new IOException("RAR protegido ou multipartes não suportado.");
                String name=ForjaZipImport.path(h.getFileName().replace('\\','/'));
                if(!seen.add(name.toLowerCase(Locale.ROOT)))throw new IOException("Entrada duplicada: "+name);
                if(h.getHostOS()==HostSystem.unix){
                    int kind=h.getFileAttr()&0170000;
                    if(kind!=0&&kind!=0100000&&kind!=0040000)throw new IOException("Tipo de arquivo especial não permitido: "+name);
                }
                File dest=new File(stage,name);
                if(!dest.getAbsolutePath().equals(dest.getCanonicalPath())||!dest.getPath().startsWith(stage.getPath()+File.separator))throw new IOException("Destino inválido.");
                long length=h.getFullUnpackSize();
                if(length<0||length>ForjaZipImport.MAX_ENTRY||length>ForjaZipImport.MAX_TOTAL-total)throw new IOException("Limite de extração atingido.");
                if(h.isDirectory()){
                    if(length!=0||(!dest.isDirectory()&&!dest.mkdirs()))throw new IOException("Pasta inválida.");
                    continue;
                }
                File parent=dest.getParentFile();if(!parent.isDirectory()&&!parent.mkdirs())throw new IOException("Não foi possível criar pasta.");
                if(parent.getUsableSpace()<length+32L*1024*1024)throw new IOException("Espaço insuficiente.");
                if(!dest.createNewFile())throw new IOException("Conflito: "+name);
                final long before=total;final long[] count={0};CRC32 crc=new CRC32();
                try(OutputStream output=new BufferedOutputStream(new FileOutputStream(dest))){
                    OutputStream bounded=new OutputStream(){
                        @Override public void write(int b)throws IOException{write(new byte[]{(byte)b},0,1);}
                        @Override public void write(byte[] data,int off,int len)throws IOException{
                            checkInterrupted();
                            if(len<0||len>length-count[0])throw new IOException("Limite de extração RAR atingido.");
                            output.write(data,off,len);crc.update(data,off,len);count[0]+=len;
                            if(progress!=null)progress.bytes(before+count[0]);
                        }
                    };
                    archive.extractFile(h,bounded);
                }
                if(count[0]!=length||crc.getValue()!=Integer.toUnsignedLong(h.getFileCRC()))throw new IOException("Integridade RAR inválida: "+name);
                total+=count[0];
            }
        }catch(IOException e){throw e;}catch(Exception e){throw new IOException("Não foi possível extrair RAR4: "+e.getMessage(),e);}
        if(entries==0)throw new IOException("RAR vazio ou inválido.");
    }
}
