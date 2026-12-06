package com.mxlfall.forja;
import java.io.*;
import java.nio.file.*;
import java.util.*;
public final class RpgClassicSlotsTest {
    static void ok(boolean value,String s){if(!value)throw new AssertionError(s);}
    interface Work{void run()throws Exception;}
    static void reject(Work work)throws Exception{try{work.run();}catch(IOException e){return;}throw new AssertionError("Expected refusal");}
    public static void main(String[] args)throws Exception{
        File temp=Files.createTempDirectory("forja-classic-slots").toFile().getCanonicalFile();
        try{
            for(int v=1;v<=3;v++){
                File active=new File(temp,"Saves-"+v),root=new File(temp,"Slots-"+v);
                ok(active.mkdir()&&root.mkdir(),"setup");
                String ext=new String[]{"","rxdata","rvdata","rvdata2"}[v];
                File save=new File(active,"Save01."+ext);
                RpgClassicSlots slots=new RpgClassicSlots(active,root,v);
                ok(!slots.list()[0].occupied(),"empty");
                reject(()->slots.save(1,"-"));
                Files.write(save.toPath(),new byte[]{1,2,3});
                RpgClassicSlots.Slot first=slots.save(1,"-");
                reject(()->slots.save(1,"-"));
                slots.rename(1,first.revision,"Poção");
                RpgClassicSlots.Slot named=slots.list()[0];
                ok(named.name.equals("Poção")&&!named.revision.equals(first.revision),"rename revision");
                reject(()->slots.delete(1,first.revision));
                Files.write(save.toPath(),new byte[]{4,5,6});
                File recovered=slots.recover(1,named.revision);
                ok(Arrays.equals(Files.readAllBytes(new File(recovered,save.getName()).toPath()),new byte[]{1,2,3}),"old copy");
                ok(Arrays.equals(Files.readAllBytes(save.toPath()),new byte[]{4,5,6}),"active unchanged");
                ok(RpgClassicSlots.recoveryFolder(root,v,recovered.getName()).equals(recovered),"separate profile");
                final int version=v;
                reject(()->RpgClassicSlots.recoveryFolder(root,version,"../Saves-"+version));
                RpgClassicSlots inRecovery=new RpgClassicSlots(recovered,root,v);
                RpgClassicSlots.Slot second=inRecovery.save(2,"-");
                ok(second.occupied(),"save from recovered profile");
                RpgClassicSlots.Slot newer=slots.save(1,named.revision);
                ok(newer.name.equals("Poção"),"retain name");
                slots.delete(1,newer.revision);
                ok(!slots.list()[0].occupied()&&slots.list()[1].occupied(),"delete one slot");
                ok(recovered.isDirectory()&&RpgClassicSlots.recoveries(root,v).length==1,"recovery retained");
                ok(Arrays.equals(Files.readAllBytes(save.toPath()),new byte[]{4,5,6}),"active untouched");
                System.out.println("FORJA_CLASSIC_SLOTS OK RGSS"+v);
            }
        }finally{try(java.util.stream.Stream<Path> paths=Files.walk(temp.toPath())){for(Path p:(Iterable<Path>)paths.sorted(Comparator.reverseOrder())::iterator)Files.deleteIfExists(p);}}
    }
}
