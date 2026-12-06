package org.renpy.android;

import android.app.Activity;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;
import org.json.*;

/** Android window coordinates, independent of the Ren'Py virtual scene. */
public final class ForjaEdgeControls extends RelativeLayout {
    private final Activity host;
    private final File bridge, artwork;
    private final LinearLayout left, right, top;
    private final ScrollView drawer;
    private final LinearLayout menu;
    private final ArrayList<IconButton> arrows=new ArrayList<>();
    private final ArrayList<IconButton> functions=new ArrayList<>();
    private final IconButton ok, camera, forge;
    private boolean visible, opened=false, ready=false;
    private String mode="";
    private int virtualW=0,virtualH=0,side=0;
    private long sequence=0;
    private long lastState=-1;
    private JSONObject state=new JSONObject();
    private String renderedSlots="";
    private ForjaCompactKeyboard keyboard;
    private boolean slotPanelBusy=false;
    private final Runnable tick=new Runnable(){
        @Override public void run(){
            if(!isAttachedToWindow())return;
            File file=new File(bridge,"state.json");
            long modified=file.lastModified();
            if(modified!=0&&modified!=lastState){
                try(BufferedReader reader=new BufferedReader(new FileReader(file))){
                    String line=reader.readLine();
                    if(line!=null&&line.length()<8192){
                        state=new JSONObject(line);lastState=modified;
                        virtualW=state.optInt("width",0);virtualH=state.optInt("height",0);
                        ready=true;updateSize(getWidth(),getHeight());updateVisibility();
                        if(opened&&!mode.isEmpty()&&!slotPanelBusy&&!slotSignature().equals(renderedSlots))renderMenu();
                    }
                }catch(Exception ignored){}
            }
            postDelayed(this,400);
        }
    };
    private int dp(float x){return Math.round(x*getResources().getDisplayMetrics().density);}
    private LinearLayout column(){LinearLayout l=new LinearLayout(host);l.setOrientation(LinearLayout.VERTICAL);l.setGravity(Gravity.CENTER_HORIZONTAL);return l;}
    private LinearLayout row(){LinearLayout l=new LinearLayout(host);l.setGravity(Gravity.CENTER);return l;}
    private LayoutParams at(int w,int h,int... rules){LayoutParams p=new LayoutParams(w,h);for(int rule:rules)p.addRule(rule);return p;}
    public ForjaEdgeControls(Activity activity,File commands,String images,boolean show){
        super(activity);host=activity;bridge=commands;artwork=images==null||images.isEmpty()?null:new File(images);
        visible=show;setClipChildren(false);setClipToPadding(false);
        left=column();right=column();top=row();
        LinearLayout upper=row(),middle=row(),lower=row();
        left.addView(upper);left.addView(middle);left.addView(lower);
        arrows.add(new IconButton("↑","cursores_1/cima.png",false,"up"));upper.addView(arrows.get(0));
        arrows.add(new IconButton("←","cursores_1/esquerda.png",false,"left"));middle.addView(arrows.get(1));
        middle.addView(new Space(host));
        arrows.add(new IconButton("→","cursores_1/direita.png",false,"right"));middle.addView(arrows.get(2));
        arrows.add(new IconButton("↓","cursores_1/baixo.png",false,"down"));lower.addView(arrows.get(3));
        ok=new IconButton("OK","03_acao/ok.png",false,"ok");left.addView(ok);
        functions.add(new IconButton("Avançar","02_funcoes/avancar.png",true,"advance"));
        functions.add(new IconButton("Voltar","02_funcoes/voltar.png",true,"back"));
        functions.add(new IconButton("Menu","02_funcoes/menu.png",true,"menu"));
        functions.add(new IconButton("Ocultar","02_funcoes/ocultar.png",true,null));
        functions.get(3).setOnClickListener(v->{visible=false;updateVisibility();});
        for(IconButton f:functions)right.addView(f);
        camera=new IconButton("Captura de tela","02_funcoes/captura_de_tela.png",true,"capture");
        forge=new IconButton("Forja","11_forja/forja.png",true,null);
        forge.setOnClickListener(v->{closeKeyboard();slotPanelBusy=false;opened=!opened;mode="";renderMenu();updateVisibility();});
        top.addView(camera);top.addView(forge);
        addView(left,at(-2,-2,ALIGN_PARENT_LEFT,ALIGN_PARENT_BOTTOM));
        addView(right,at(-2,-2,ALIGN_PARENT_RIGHT,ALIGN_PARENT_BOTTOM));
        addView(top,at(-2,-2,CENTER_HORIZONTAL,ALIGN_PARENT_TOP));
        menu=column();menu.setGravity(Gravity.TOP);menu.setPadding(dp(8),dp(6),dp(8),dp(8));
        drawer=new ScrollView(host);drawer.setFillViewport(false);drawer.setBackgroundColor(0xf5222222);
        drawer.addView(menu,new ScrollView.LayoutParams(-1,-2));drawer.setClickable(true);
        addView(drawer,at(dp(245),-1,ALIGN_PARENT_RIGHT,ALIGN_PARENT_TOP));
        // Keep the top-center buttons available above the menu.
        top.bringToFront();
        updateVisibility();
    }
    @Override protected void onAttachedToWindow(){super.onAttachedToWindow();post(tick);}
    @Override protected void onDetachedFromWindow(){removeCallbacks(tick);super.onDetachedFromWindow();}
    @Override protected void onSizeChanged(int w,int h,int ow,int oh){super.onSizeChanged(w,h,ow,oh);updateSize(w,h);}
    private void dimensions(View view,int w,int h){
        view.setLayoutParams(new LinearLayout.LayoutParams(w,h));
    }
    private void updateSize(int w,int h){
        if(w<=0||h<=0)return;
        int margin=dp(3);
        side=virtualW>0&&virtualH>0?Math.max(0,(w-(int)Math.round((double)h*virtualW/virtualH))/2):0;
        int d=dp(43);
        if(side>=dp(78))d=Math.min(d,Math.max(dp(24),(side-2*margin)/3));
        int f=dp(66);
        if(side>=dp(44))f=Math.min(f,side-2*margin);
        for(IconButton a:arrows)dimensions(a,d,d);
        ((LinearLayout)left.getChildAt(1)).getChildAt(1).setLayoutParams(new LinearLayout.LayoutParams(d,d));
        dimensions(ok,d,d);
        for(IconButton a:functions)dimensions(a,f,Math.max(dp(23),Math.round(f*224f/512f)));
        dimensions(camera,dp(66),dp(29));dimensions(forge,dp(66),dp(29));
        LayoutParams lp=at(-2,-2,ALIGN_PARENT_LEFT,ALIGN_PARENT_BOTTOM);lp.setMargins(margin,0,0,margin);left.setLayoutParams(lp);
        lp=at(-2,-2,ALIGN_PARENT_RIGHT,ALIGN_PARENT_BOTTOM);lp.setMargins(0,0,margin,margin);right.setLayoutParams(lp);
        lp=at(-2,-2,CENTER_HORIZONTAL,ALIGN_PARENT_TOP);lp.topMargin=margin;top.setLayoutParams(lp);
        int drawerWidth=side>=dp(168)?Math.min(side,dp(260)):Math.min(dp(245),Math.max(dp(170),w/3));
        lp=at(drawerWidth,-1,ALIGN_PARENT_RIGHT,ALIGN_PARENT_TOP);drawer.setLayoutParams(lp);
    }
    private void updateVisibility(){
        top.setVisibility(ready?VISIBLE:GONE);
        left.setVisibility(ready&&visible&&!opened?VISIBLE:GONE);
        right.setVisibility(ready&&visible&&!opened?VISIBLE:GONE);
        drawer.setVisibility(ready&&opened?VISIBLE:GONE);
    }
    private void send(String command){
        if(!ready)return;
        try{
            File[] waiting=bridge.listFiles((d,n)->n.endsWith(".cmd"));
            if(waiting==null||waiting.length>=24)return;
            String name=String.format(Locale.ROOT,"%020d-%08d",System.currentTimeMillis(),sequence++);
            File tmp=new File(bridge,name+".tmp"),dest=new File(bridge,name+".cmd");
            try(FileOutputStream out=new FileOutputStream(tmp)){out.write(command.getBytes("US-ASCII"));}
            if(!tmp.renameTo(dest))tmp.delete();
        }catch(IOException e){Toast.makeText(host,"Controle indisponível",Toast.LENGTH_SHORT).show();}
    }
    private void closeAndSend(String cmd){closeKeyboard();slotPanelBusy=false;opened=false;mode="";updateVisibility();send(cmd);}
    private void closeKeyboard(){if(keyboard!=null){ForjaCompactKeyboard old=keyboard;keyboard=null;old.dismiss();}}
    private String encoded(String s){return android.util.Base64.encodeToString(s.getBytes(java.nio.charset.StandardCharsets.UTF_8),android.util.Base64.NO_WRAP);}
    private void gameKeyboard(){opened=false;mode="";slotPanelBusy=false;updateVisibility();closeKeyboard();keyboard=new ForjaCompactKeyboard(host,this,s->send("text:"+encoded(s)),()->keyboard=null);}
    private TextView title(String s){TextView t=new TextView(host);t.setText(s);t.setTextColor(0xffD7B66D);t.setTextSize(15);t.setPadding(dp(4),dp(6),dp(4),dp(6));return t;}
    private void item(String text,boolean enabled,Runnable click){
        Button b=new Button(host);b.setText(text);b.setAllCaps(false);b.setTextSize(13);b.setTextColor(enabled?0xffEEEAE1:0xff777777);b.setGravity(Gravity.CENTER_VERTICAL|Gravity.LEFT);
        b.setBackgroundColor(0x332f2f2f);b.setPadding(dp(6),dp(5),dp(6),dp(5));b.setMinHeight(dp(42));b.setEnabled(enabled);
        b.setOnClickListener(v->click.run());menu.addView(b,new LinearLayout.LayoutParams(-1,-2));
    }
    private String slotSignature(){
        JSONArray slots=state.optJSONArray("slots");
        return slots==null?"":slots.toString();
    }
    private LinearLayout slotCard(int n,JSONObject s,boolean enabled,Runnable click){
        LinearLayout row=row();row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(dp(2),dp(4),dp(2),dp(4));
        boolean filled=s!=null&&s.optBoolean("occupied");
        ImageView thumb=new ImageView(host);thumb.setScaleType(ImageView.ScaleType.FIT_CENTER);
        thumb.setBackgroundColor(0xff151515);
        if(filled&&s.optBoolean("thumb")){
            File file=new File(bridge,"slot-"+n+".png");
            if(file.isFile()&&file.length()<=1024*1024){
                BitmapFactory.Options bounds=new BitmapFactory.Options();bounds.inJustDecodeBounds=true;
                BitmapFactory.decodeFile(file.getPath(),bounds);
                if(bounds.outWidth>0&&bounds.outHeight>0&&bounds.outWidth<=4096&&bounds.outHeight<=4096){
                    BitmapFactory.Options opts=new BitmapFactory.Options();opts.inSampleSize=1;
                    while(bounds.outWidth/opts.inSampleSize>dp(120)||bounds.outHeight/opts.inSampleSize>dp(80))opts.inSampleSize*=2;
                    thumb.setImageBitmap(BitmapFactory.decodeFile(file.getPath(),opts));
                }
            }
        }
        row.addView(thumb,new LinearLayout.LayoutParams(dp(56),dp(35)));
        LinearLayout labels=column();labels.setGravity(Gravity.LEFT);labels.setPadding(dp(5),0,0,0);
        TextView name=title("Slot "+String.format(Locale.ROOT,"%02d",n)+(filled&&!s.optString("name","").isEmpty()?" • "+s.optString("name"):""));
        name.setTextSize(12);name.setPadding(0,0,0,0);name.setMaxLines(2);labels.addView(name);
        TextView date=new TextView(host);date.setTextSize(11);date.setTextColor(0xffb9b4a9);date.setText(filled?s.optString("time","Salvo"):"Vazio");labels.addView(date);
        row.addView(labels,new LinearLayout.LayoutParams(0,-2,1));row.setBackgroundColor(0xff292929);
        row.setEnabled(enabled);row.setAlpha(enabled?1f:.5f);row.setOnClickListener(v->{if(enabled)click.run();});
        return row;
    }
    private void confirmSlot(String action,int n,JSONObject s){
        slotPanelBusy=true;menu.removeAllViews();menu.addView(title("FORJA • Confirmar"));
        menu.addView(slotCard(n,s,false,()->{}));
        menu.addView(title(action.equals("load")?"Carregar? O progresso não salvo poderá ser perdido.":action.equals("delete")?"Excluir permanentemente este slot?":"Substituir o salvamento deste slot?"));
        item("Confirmar",true,()->closeAndSend(action+":"+n+":"+s.optString("revision","-")));
        item("Cancelar",true,()->{slotPanelBusy=false;renderMenu();});
    }
    private void editSlot(int n,JSONObject s){
        slotPanelBusy=true;menu.removeAllViews();menu.addView(title("Renomear slot "+n));
        StringBuilder name=new StringBuilder(s.optString("name",""));
        TextView preview=title(name.length()==0?"Nome opcional":name.toString());menu.addView(preview);
        Runnable commit=()->{String command="rename:"+n+":"+s.optString("revision","-")+":"+encoded(name.toString().trim());closeKeyboard();slotPanelBusy=false;send(command);renderMenu();};
        item("Salvar nome",true,commit);
        item("Cancelar",true,()->{closeKeyboard();slotPanelBusy=false;renderMenu();});
        closeKeyboard();
        keyboard=new ForjaCompactKeyboard(host,this,key->{
            if(key.equals("\n")){commit.run();return;}
            if(key.equals("\b")){if(name.length()>0)name.deleteCharAt(name.length()-1);}
            else if(name.length()<48)name.append(key);
            preview.setText(name.length()==0?"Nome opcional":name.toString());
        },()->keyboard=null);
    }
    private void slotExtras(int n,JSONObject s){
        slotPanelBusy=true;menu.removeAllViews();menu.addView(title("Opções do slot"));
        menu.addView(slotCard(n,s,true,()->{}));
        item("Renomear",true,()->editSlot(n,s));
        item("Excluir",true,()->confirmSlot("delete",n,s));
        item("Voltar",true,()->{slotPanelBusy=false;renderMenu();});
    }
    private void renderMenu(){
        renderedSlots=slotSignature();
        menu.removeAllViews();menu.addView(title("FORJA"));
        if(!mode.isEmpty()){
            LinearLayout tabs=row();
            for(String tab:new String[]{"save","load"}){
                Button b=new Button(host);b.setText(tab.equals("save")?"Salvar":"Carregar");b.setAllCaps(false);b.setTextSize(12);b.setTextColor(0xffd7b66d);b.setBackgroundColor(mode.equals(tab)?0xff55452f:0xff292929);
                tabs.addView(b,new LinearLayout.LayoutParams(0,dp(35),1));b.setOnClickListener(v->{mode=tab;send("slots");renderMenu();});
            }
            menu.addView(tabs);
            JSONArray slots=state.optJSONArray("slots");
            for(int i=1;i<=5;i++){
                final int n=i;final JSONObject s=slots==null?null:slots.optJSONObject(i-1);
                boolean filled=s!=null&&s.optBoolean("occupied");
                LinearLayout item=slotCard(n,s,s!=null&&(mode.equals("save")||filled),()->{
                    if(s==null)return;
                    if(s.optBoolean("occupied"))confirmSlot(mode,n,s);
                    else if(mode.equals("save"))closeAndSend("save:"+n+":"+s.optString("revision","-"));
                });
                if(filled){Button more=new Button(host);more.setText("⋮");more.setTextColor(0xffd7b66d);more.setTextSize(16);more.setPadding(0,0,0,0);more.setMinWidth(0);more.setMinimumWidth(0);more.setBackgroundColor(0xff292929);item.addView(more,new LinearLayout.LayoutParams(dp(28),dp(36)));more.setOnClickListener(v->slotExtras(n,s));item.setOnLongClickListener(v->{slotExtras(n,s);return true;});}
                menu.addView(item,new LinearLayout.LayoutParams(-1,-2));
            }
            item("Voltar",true,()->{mode="";renderMenu();});return;
        }
        item(visible?"Ocultar controles":"Mostrar controles",true,()->{visible=!visible;opened=false;updateVisibility();});
        item("Salvar / carregar slots",true,()->{mode="save";slotPanelBusy=false;send("slots");renderMenu();});
        item("Teclado Forja",true,()->gameKeyboard());
        boolean game=state.optBoolean("gameConfig");
        item(state.optBoolean("hasConfig")?"Abrir configuração do jogo":"Criar configuração do jogo",game,()->closeAndSend("config_game"));
        item("Configurações gerais",true,()->closeAndSend("config_general"));
        item("Extrair textos para tradução",true,()->closeAndSend("extract_texts"));
        item("Sair do jogo",true,()->closeAndSend("quit"));
        item("Fechar",true,()->{opened=false;updateVisibility();});
        menu.addView(title("Ren’Py "+state.optString("version","")));
    }
    private final class IconButton extends View {
        private final Bitmap image;
        private final String label;
        private final boolean oval,isForge,originalOval;
        private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
        IconButton(String text,String path,boolean capsule,String command){
            super(host);label=text;oval=capsule;isForge=text.equals("Forja");
            setContentDescription(text);setClickable(true);setFocusable(false);
            Bitmap bitmap=null;
            if(artwork!=null){
                BitmapFactory.Options opts=new BitmapFactory.Options();opts.inSampleSize=2;
                bitmap=BitmapFactory.decodeFile(new File(artwork,path).getPath(),opts);
            }
            boolean exact=false;
            if(isForge){
                try(java.io.InputStream in=host.getAssets().open("forja-oval.png")){
                    Bitmap original=BitmapFactory.decodeStream(in);
                    if(original!=null){bitmap=original;exact=true;}
                }catch(IOException ignored){}
            }
            originalOval=exact;
            image=bitmap;
            if(command!=null)setOnClickListener(v->{if(command.equals("capture")){opened=false;updateVisibility();}send(command);});
        }
        @Override protected void onDraw(Canvas canvas){
            super.onDraw(canvas);
            float w=getWidth(),h=getHeight();
            paint.setAlpha(225);
            if(image!=null&&(!isForge||originalOval)){canvas.drawBitmap(image,null,new RectF(0,0,w,h),paint);return;}
            paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(Math.max(1,dp(1.4f)));paint.setColor(0xddeeeeee);
            float r=oval?h/2:dp(3);
            canvas.drawRoundRect(new RectF(dp(2),dp(2),w-dp(2),h-dp(2)),r,r,paint);
            paint.setStyle(Paint.Style.FILL);
            if(image!=null&&isForge){
                // Crop only the original central anvil/hammer, never stretch its circular outline.
                int iw=image.getWidth(),ih=image.getHeight();
                Rect crop=new Rect(iw*18/100,ih*16/100,iw*82/100,ih*82/100);
                float size=h*.79f;
                canvas.drawBitmap(image,crop,new RectF((w-size)/2,(h-size)/2,(w+size)/2,(h+size)/2),paint);
            }else{
                paint.setTextAlign(Paint.Align.CENTER);paint.setTextSize(Math.min(h*.46f,dp(13)));paint.setColor(0xffeeeeee);
                canvas.drawText(label,w/2,h/2-(paint.ascent()+paint.descent())/2,paint);
            }
        }
    }
}
