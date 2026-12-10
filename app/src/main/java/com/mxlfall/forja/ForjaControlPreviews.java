package com.mxlfall.forja;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import java.util.function.IntFunction;

final class ForjaControlPreviews {
    private ForjaControlPreviews(){}
    static final String COLOR_KEY="controls.color";
    static final int GOLD=0xffd7b66d;
    static android.graphics.ColorFilter filter(boolean gold){return gold?new android.graphics.LightingColorFilter(GOLD,0):null;}
    static boolean gold(String setting){return "gold".equals(setting);}
    static Bitmap tinted(Bitmap source,boolean gold){
        if(source==null||!gold)return source;
        int w=source.getWidth(),h=source.getHeight();float scale=Math.min(1f,96f/Math.max(w,h));
        Bitmap output=Bitmap.createBitmap(Math.max(1,Math.round(w*scale)),Math.max(1,Math.round(h*scale)),Bitmap.Config.ARGB_8888);
        Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);paint.setColorFilter(filter(true));
        new Canvas(output).drawBitmap(source,null,new Rect(0,0,output.getWidth(),output.getHeight()),paint);
        return output;
    }
    static Bitmap view(View v){
        if(v==null)return null;
        if(v.getWidth()<=0||v.getHeight()<=0){
            if(v.getTag() instanceof Bitmap)return (Bitmap)v.getTag();
            // Disabled optional controls still need their actual artwork in mapping lists.
            if(v instanceof ImageView){android.graphics.drawable.Drawable d=((ImageView)v).getDrawable();if(d!=null){Bitmap b=Bitmap.createBitmap(96,64,Bitmap.Config.ARGB_8888);android.graphics.Rect old=new android.graphics.Rect(d.getBounds());d.setBounds(0,0,96,64);d.draw(new Canvas(b));d.setBounds(old);return b;}}
            return null;
        }
        try{
            float scale=Math.min(1f,96f/Math.max(v.getWidth(),v.getHeight()));
            Bitmap image=Bitmap.createBitmap(Math.max(1,Math.round(v.getWidth()*scale)),Math.max(1,Math.round(v.getHeight()*scale)),Bitmap.Config.ARGB_8888);
            Canvas canvas=new Canvas(image);canvas.scale(scale,scale);v.draw(canvas);return image;
        }catch(RuntimeException ex){return null;}
    }
    static Bitmap stick(Context c,int model){
        Bitmap base=ForjaVirtualStick.load(c,model,"base",96),thumb=ForjaVirtualStick.load(c,model,"circulo",96);
        if(base==null&&thumb==null)return null;
        Bitmap result=Bitmap.createBitmap(96,96,Bitmap.Config.ARGB_8888);
        Canvas canvas=new Canvas(result);Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
        if(base!=null)canvas.drawBitmap(base,null,new Rect(0,0,96,96),paint);
        if(thumb!=null)canvas.drawBitmap(thumb,null,new Rect(31,31,65,65),paint);
        return result;
    }
    static final String[] COMMAND_ART={"03_comandos/ok.png","03_comandos/voltar.png","03_comandos/avancar.png","03_comandos/menu.png","02_cursores/modelo_1/esquerda.png","02_cursores/modelo_1/cima.png","02_cursores/modelo_1/direita.png","02_cursores/modelo_1/baixo.png","03_comandos/acelerar.png","03_comandos/retroceder.png","03_comandos/avancar.png"};
    static Bitmap command(Context c,ForjaButtonArt art,int i){return command(c,art,i,ForjaProfileRules.CommandEngine.RPG_MODERN);}
    static Bitmap command(Context c,ForjaButtonArt art,int i,ForjaProfileRules.CommandEngine engine){
        if(i<0||i>=COMMAND_ART.length)return null;
        String path=COMMAND_ART[i];
        if(engine==ForjaProfileRules.CommandEngine.RGSS){if(i==2)path="12_pc/letra_z.png";else if(i==8)path="12_pc/shift.png";else if(i==9)path="12_pc/letra_q.png";else if(i==10)path="12_pc/letra_w.png";}
        Bitmap b=art.load(path);
        if(b!=null)return b;
        try{
            java.io.File root=ForjaButtonFiles.current(c);
            if(root!=null){
                java.io.File file=new java.io.File(root,path);
                if(file.isFile()&&file.getCanonicalPath().startsWith(root.getCanonicalPath()+java.io.File.separator)){
                    android.graphics.BitmapFactory.Options o=new android.graphics.BitmapFactory.Options();
                    o.inJustDecodeBounds=true;android.graphics.BitmapFactory.decodeFile(file.getPath(),o);
                    if(o.outWidth<=0||o.outHeight<=0||o.outWidth>4096||o.outHeight>4096)return null;
                    o.inSampleSize=1;while(Math.max(o.outWidth,o.outHeight)/o.inSampleSize>96)o.inSampleSize*=2;
                    o.inJustDecodeBounds=false;return android.graphics.BitmapFactory.decodeFile(file.getPath(),o);
                }
            }
        }catch(Exception ignored){}
        return null;
    }
    static View choices(Context c,String[] labels,boolean[] checked,IntFunction<Bitmap> images){
        ScrollView scroll=new ScrollView(c);LinearLayout list=new LinearLayout(c);list.setOrientation(LinearLayout.VERTICAL);
        android.widget.ListAdapter adapter=rows(c,labels,images);
        for(int i=0;i<labels.length;i++){
            final int index=i;
            LinearLayout row=new LinearLayout(c);row.setGravity(Gravity.CENTER_VERTICAL);
            View preview=adapter.getView(i,null,list);row.addView(preview,new LinearLayout.LayoutParams(0,-2,1));
            CheckBox box=new CheckBox(c);box.setContentDescription(labels[i]);box.setChecked(checked[i]);
            box.setOnCheckedChangeListener((v,value)->checked[index]=value);row.addView(box);
            preview.setOnClickListener(v->box.setChecked(!box.isChecked()));list.addView(row,new LinearLayout.LayoutParams(-1,-2));
        }
        scroll.addView(list);return scroll;
    }
    static android.widget.ListAdapter rows(Context c,String[] labels,IntFunction<Bitmap> images){
        return new BaseAdapter(){
            final android.util.LruCache<Integer,Bitmap> cache=new android.util.LruCache<Integer,Bitmap>(256*1024){
                @Override protected int sizeOf(Integer key,Bitmap b){return b.getAllocationByteCount();}
            };
            final java.util.HashSet<Integer> unavailable=new java.util.HashSet<>();
            int dp(float n){return Math.round(n*c.getResources().getDisplayMetrics().density);}
            public int getCount(){return labels.length;}
            public Object getItem(int position){return labels[position];}
            public long getItemId(int position){return position;}
            public View getView(int position,View convertView,ViewGroup parent){
                LinearLayout row;
                if(convertView instanceof LinearLayout)row=(LinearLayout)convertView;
                else{
                    row=new LinearLayout(c);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(dp(12),dp(4),dp(12),dp(4));row.setMinimumHeight(dp(48));
                    ImageView icon=new ImageView(c);icon.setScaleType(ImageView.ScaleType.FIT_CENTER);icon.setBackgroundColor(0xff303030);icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
                    row.addView(icon,new LinearLayout.LayoutParams(dp(36),dp(36)));
                    TextView text=new TextView(c);text.setTextSize(14);text.setPadding(dp(12),0,0,0);row.addView(text,new LinearLayout.LayoutParams(0,-2,1));
                }
                Bitmap b=cache.get(position);
                if(b==null&&!unavailable.contains(position)){
                    Bitmap original=images.apply(position);
                    if(original!=null){
                        float scale=Math.min(1f,96f/Math.max(original.getWidth(),original.getHeight()));
                        b=Bitmap.createScaledBitmap(original,Math.max(1,Math.round(original.getWidth()*scale)),Math.max(1,Math.round(original.getHeight()*scale)),true);
                        cache.put(position,b);
                    }else unavailable.add(position);
                }
                ((ImageView)row.getChildAt(0)).setImageBitmap(b);
                ((TextView)row.getChildAt(1)).setText(labels[position]);return row;
            }
        };
    }
}
