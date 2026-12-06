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
                        if(opened&&!mode.isEmpty()&&!slotSignature().equals(renderedSlots))renderMenu();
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
        forge.setOnClickListener(v->{opened=!opened;mode="";renderMenu();updateVisibility();});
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
    private void closeAndSend(String cmd){opened=false;mode="";updateVisibility();send(cmd);}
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
    private void renderMenu(){
        renderedSlots=slotSignature();
        menu.removeAllViews();menu.addView(title("FORJA"));
        if(!mode.isEmpty()){
            menu.addView(title(mode.equals("save")?"Salvar slot":"Carregar slot"));
            JSONArray slots=state.optJSONArray("slots");
            for(int i=1;i<=5;i++){
                final int n=i;JSONObject s=slots==null?null:slots.optJSONObject(i-1);
                boolean filled=s!=null&&s.optBoolean("occupied");
                String label="Slot "+String.format(Locale.ROOT,"%02d",i)+" • "+(filled?s.optString("time","Ocupado"):"Vazio");
                item(label,mode.equals("save")||filled,()->closeAndSend(mode+":"+n));
            }
            item("Voltar",true,()->{mode="";renderMenu();});return;
        }
        item(visible?"Ocultar controles":"Mostrar controles",true,()->{visible=!visible;opened=false;updateVisibility();});
        item("Salvar slot",true,()->{mode="save";send("slots");renderMenu();});
        item("Carregar slot",true,()->{mode="load";send("slots");renderMenu();});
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
