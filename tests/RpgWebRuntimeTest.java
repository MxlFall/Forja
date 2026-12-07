package com.mxlfall.forja;
import java.io.*;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.Arrays;
public final class RpgWebRuntimeTest {
    interface Checked {void run()throws Exception;}
    static void check(boolean b,String label){if(!b)throw new AssertionError(label);}
    static void reject(Checked f)throws Exception{try{f.run();throw new AssertionError("Accepted invalid input");}catch(IOException expected){}}
    static void put(Path root,String rel,String value)throws Exception{Path p=root.resolve(rel);Files.createDirectories(p.getParent());Files.write(p,value.getBytes(StandardCharsets.UTF_8));}
    static Path game(Path root,String engine,boolean wrapped)throws Exception{
        Path content=wrapped?root.resolve("www"):root;
        put(content,"index.html","<html/>");
        put(content,"js/"+(engine.equals("MZ")?"rmmz_core.js":"rpg_core.js"),"// core");
        put(content,"data/System.json","{}");return content;
    }
    public static void main(String[] args)throws Exception{
        Path tmp=Files.createTempDirectory("forja-modern-").toRealPath();
        String id="1234567890123456789012345678901234567890123456789012345678901234";
        Path mv=tmp.resolve("mv"),www=game(mv,"MV",true);
        Path mz=tmp.resolve("mz");game(mz,"MZ",false);
        RpgWebFiles m=new RpgWebFiles(mv.toFile(),id),z=new RpgWebFiles(mz.toFile(),"a"+id.substring(1));
        check(m.root.equals(www.toFile())&&m.engine.equals("MV"),"MV www");
        check(z.root.equals(mz.toFile())&&z.engine.equals("MZ")&&!m.host.equals(z.host),"MZ root / origin isolation");
        String origin="https://"+m.host;
        check(m.resolve(URI.create(m.entry())).equals(www.resolve("index.html").toFile()),"entry");
        put(www,"data/A+B espaço.json","test");
        check(m.resolve(URI.create(origin+"/data/A+B%20espa%C3%A7o.json?x=1")).isFile(),"UTF8 and plus");
        for(String path:new String[]{"/../outside","/%2e%2e/outside","/data/%2Fetc","/data/%5csecret","/data/%00x","/data//x"})
            reject(()->m.resolve(URI.create(origin+path)));
        reject(()->m.resolve(URI.create("https://example.invalid/index.html")));
        reject(()->m.resolve(URI.create("https://"+z.host+"/index.html")));
        reject(()->m.resolve(URI.create(origin+":443/index.html")));
        put(tmp,"outside.txt","outside");
        Files.createSymbolicLink(www.resolve("link"),tmp.resolve("outside.txt"));
        reject(()->m.resolve(URI.create(origin+"/link")));
        check(RpgWebFiles.mime(new File("test.js")).equals("application/javascript"),"mime");
        RpgWebFiles.Range range=RpgWebFiles.Range.parse("bytes=2-5",10);
        check(range.first==2&&range.last==5&&range.length()==4,"range");
        check(RpgWebFiles.Range.parse("bytes=-3",10).first==7,"suffix");
        reject(()->RpgWebFiles.Range.parse("bytes=11-",10));
        put(www,"audio/a.ogg","0123456789");
        try(InputStream in=RpgWebFiles.stream(www.resolve("audio/a.ogg").toFile(),2,4)){
            ByteArrayOutputStream b=new ByteArrayOutputStream();int n;while((n=in.read())!=-1)b.write(n);
            check(b.toString("UTF-8").equals("2345"),"bounded stream");
        }
        try(InputStream in=RpgWebFiles.stream(www.resolve("audio/a.ogg").toFile(),2,4)){
            check(in.available()==4&&in.skip(2)==2&&in.available()==2,"media range seek");
            check(in.read()=='4'&&in.skip(100)==1&&in.read()==-1&&in.available()==0,"media range boundary");
        }
        Path a=Files.createDirectory(tmp.resolve("saves-mv")),b=Files.createDirectory(tmp.resolve("saves-mz"));
        RpgWebSaves s=new RpgWebSaves(a.toFile()),other=new RpgWebSaves(b.toFile());
        check(s.get("RPG File1")==null,"empty");
        s.set("RPG File1","save-1");s.set("RPG File1","save-2");
        check(s.get("RPG File1").equals("save-2"),"atomic replacement");
        check(other.get("RPG File1")==null,"isolation");
        s.set("rmmzsave.1.file1","日本語");check(s.get("rmmzsave.1.file1").equals("日本語"),"UTF8");
        s.set("../outside.txt","literal key");check(new String(Files.readAllBytes(tmp.resolve("outside.txt")),StandardCharsets.UTF_8).equals("outside"),"no traversal");
        check(Arrays.asList(s.keys()).contains("../outside.txt"),"keys");
        s.remove("RPG File1");check(s.get("RPG File1")==null,"remove");
        reject(()->s.set("", "x"));reject(()->s.set(new String(new char[101]).replace('\0','x'),"x"));
        reject(()->s.set("big",new String(new char[RpgWebSaves.MAX_VALUE+1])));
        Files.createSymbolicLink(a.resolve(RpgWebSaves.encodeKey("symlink")),tmp.resolve("outside.txt"));
        reject(()->s.set("symlink","forbidden"));
        System.out.println("MV/MZ layout, isolated origin, safe paths, ranges and native saves passed.");
    }
}
