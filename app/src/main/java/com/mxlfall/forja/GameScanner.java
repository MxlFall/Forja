package com.mxlfall.forja;
import android.content.ContentResolver;
import android.database.Cursor;
import android.net.Uri;
import android.provider.DocumentsContract;
import java.util.*;
final class GameScanner {
    private final ContentResolver resolver;
    private final Uri tree;
    final ArrayList<Game> found=new ArrayList<>();
    final HashSet<String> visited=new HashSet<>();
    int examined=0, errors=0;
    boolean limited=false;
    static final int LIMIT=30000;
    GameScanner(ContentResolver resolver,Uri tree){this.resolver=resolver;this.tree=tree;}
    static final class Node {
        final String id,name,mime;
        Node(String id,String name,String mime){this.id=id;this.name=name;this.mime=mime;}
        boolean dir(){return DocumentsContract.Document.MIME_TYPE_DIR.equals(mime);}
    }
    void scan(){String id=DocumentsContract.getTreeDocumentId(tree);String name=id.substring(Math.max(id.lastIndexOf('/'),id.lastIndexOf(':'))+1);walk(new Node(id,name.isEmpty()?"Pasta de jogos":name,DocumentsContract.Document.MIME_TYPE_DIR),null,0);}
    String uri(Node n){return DocumentsContract.buildDocumentUriUsingTree(tree,n.id).toString();}
    void walk(Node node,Node parent,int depth){
        if(GameData.DIR.equals(node.name)||node.name.equals(".Dados"))return;
        if(depth>60||examined>=LIMIT){limited=true;return;}
        if(!visited.add(node.id))return;
        ArrayList<Node> children=new ArrayList<>();
        String[] cols={DocumentsContract.Document.COLUMN_DOCUMENT_ID,DocumentsContract.Document.COLUMN_DISPLAY_NAME,DocumentsContract.Document.COLUMN_MIME_TYPE};
        try(Cursor c=resolver.query(DocumentsContract.buildChildDocumentsUriUsingTree(tree,node.id),cols,null,null,null)){
            if(c==null){errors++;return;}
            while(c.moveToNext()){
                if(examined++>=LIMIT){limited=true;break;}
                children.add(new Node(c.getString(0),c.getString(1)==null?"":c.getString(1),c.getString(2)));
            }
        }catch(Exception e){errors++;return;}
        boolean renpy=false,rpg=false;
        for(Node n:children){
            if(n.dir())continue;
            String f=n.name.toLowerCase(Locale.ROOT);
            if(f.endsWith(".rpa")||f.endsWith(".rpy")||f.endsWith(".rpyc"))renpy=true;
            if(f.equals("game.ini")||f.endsWith(".rgssad")||f.endsWith(".rgss2a")||f.endsWith(".rgss3a")||f.equals("rpg_core.js")||f.equals("rmmz_core.js")||f.equals("rpg_rt.ldb"))rpg=true;
        }
        if(renpy){Node root=parent!=null&&node.name.equalsIgnoreCase("game")?parent:node;found.add(new Game(root.name,"Visual Novel",uri(root)));return;}
        if(rpg){Node root=parent!=null&&node.name.equalsIgnoreCase("js")?parent:node;found.add(new Game(root.name,"RPG Maker",uri(root)));return;}
        for(Node n:children){
            if(n.dir())walk(n,node,depth+1);
            else{String system=Systems.classify(n.name);if(system!=null)found.add(new Game(n.name,system,uri(n)));}
        }
    }
}
