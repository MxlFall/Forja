package com.mxlfall.forja;

import android.content.Context;
import android.graphics.Bitmap;
import java.io.*;
import java.util.*;

/** Local artwork discovery only: never executes a script or searches arbitrary game assets. */
final class GameArtwork {
    static final String[] EXT={".png",".jpg",".jpeg",".webp"};
    static final String[] NAMES={"cover","capa","poster","thumbnail","folder","boxart","icon","window_icon","app_icon","android-icon_foreground","android-icon","game_icon"};
    static File safeFile(File base,String relative)throws IOException{
        File canonical=base.getCanonicalFile(),file=new File(canonical,relative);
        if(!file.getAbsolutePath().equals(file.getCanonicalPath())||!file.getPath().startsWith(canonical.getPath()+File.separator)||!file.isFile()||file.length()>20L*1024*1024)return null;
        return file;
    }
    static Bitmap probe(File base,String name){
        try{File candidate=safeFile(base,name);return candidate==null?null:GameImageDecoder.decode(candidate,480);}
        catch(Exception e){return null;}
    }
    static Bitmap find(Context c,Game g){
        if(!RenPyGames.hasStorageAccess(c))return null;
        try{
            boolean rpg="RPG Maker".equals(g.system);
            File game=rpg?RenPyGames.resolveExternalFolder(c,g.uri):RenPyGames.resolveExternalGame(c,g.uri);
            if(rpg&&!PcGameValidator.valid(game,g.system))return null;
            File root=!rpg&&"game".equalsIgnoreCase(game.getName())&&game.getParentFile()!=null?game.getParentFile():game;
            // Explicit artwork in the central cover directory takes precedence.
            File local=new File(ForjaFolders.root(),"- Dados/Capas");
            String[] titles={g.name,root.getName()};
            for(String title:titles){
                if(title.contains("/")||title.contains("\\")||title.equals(".")||title.equals(".."))continue;
                for(String ext:EXT){Bitmap image=probe(local,title+ext);if(image!=null)return image;}
            }
            // Prefer actual covers over application icons; do not pick arbitrary CGs.
            for(String name:NAMES)for(File base:new File[]{root,game,new File(game,"gui")}){
                for(String ext:EXT){Bitmap image=probe(base,name+ext);if(image!=null)return image;}
            }
            if(rpg){
                // Only conventional app icons, not arbitrary title screens or CGs.
                for(String relative:new String[]{"icon/icon.png","www/icon/icon.png","img/system/Icon.png","www/img/system/Icon.png"}){
                    Bitmap image=probe(root,relative);if(image!=null)return image;
                }
                return null;
            }
            // Ren'Py projects may declare an explicit config.window_icon.
            for(String filename:new String[]{"options.rpy","gui.rpy"}){
                File options=safeFile(game,filename);if(options==null)continue;
                String source=GameData.read(options,1024*1024);
                java.util.regex.Matcher match=java.util.regex.Pattern.compile("(?m)^\\s*define\\s+config\\.window_icon\\s*=\\s*[uU]?[\"']([^\"'\\r\\n]+)[\"']").matcher(source);
                if(match.find()){
                    String relative=match.group(1);
                    if(!relative.startsWith("/")&&!relative.contains("\\")&&!relative.contains("..")){
                        Bitmap image=probe(game,relative);if(image!=null)return image;
                    }
                }
            }
        }catch(Exception ignored){}
        return null;
    }
    static boolean generate(Context c,Game game,File destination)throws IOException{
        Bitmap bitmap=find(c,game);if(bitmap==null)return false;
        try{
            RenPyGames.mkdir(destination.getParentFile());
            android.util.AtomicFile file=new android.util.AtomicFile(destination);
            FileOutputStream out=file.startWrite();
            try{
                if(!bitmap.compress(Bitmap.CompressFormat.PNG,100,out))throw new IOException("Falha ao salvar capa automática.");
                file.finishWrite(out);
            }catch(Exception e){file.failWrite(out);throw e;}
            return true;
        }finally{bitmap.recycle();}
    }
}
