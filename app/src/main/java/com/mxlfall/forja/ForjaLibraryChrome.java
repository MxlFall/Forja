package com.mxlfall.forja;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Native shell for the V29 library. No engine or storage access. */
final class ForjaLibraryChrome {
    interface TabSelection {void select(int index);}
    static final String[] TABS={"Início","Consoles","Todos","Favoritos","Histórico"};
    static final int HOME=0,CONSOLES=1,ALL=2,FAVORITES=3,HISTORY=4;
    private static final int BAR=0xff151515,GOLD=0xffd4b66c,FG=0xfff1eee7,MUTED=0xffbcb9b1;
    private final Context context;
    ForjaLibraryChrome(Context context){this.context=context;}
    int dp(float n){return Math.round(n*context.getResources().getDisplayMetrics().density);}
    private TextView text(String label,int sp,int color){
        TextView v=new TextView(context);v.setText(label);v.setTextSize(sp);v.setTextColor(color);v.setGravity(Gravity.CENTER);return v;
    }
    private LinearLayout row(){LinearLayout r=new LinearLayout(context);r.setOrientation(LinearLayout.HORIZONTAL);r.setGravity(Gravity.CENTER_VERTICAL);r.setBackgroundColor(BAR);return r;}
    private View icon(String name,Runnable run){
        View v=new View(context){
            final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
            @Override protected void onDraw(Canvas c){super.onDraw(c);float x=getWidth()/2f,y=getHeight()/2f,d=dp(8);p.setColor(GOLD);p.setStrokeWidth(dp(1.8f));p.setStrokeCap(Paint.Cap.ROUND);p.setStyle(Paint.Style.STROKE);
                if(name.equals("Pesquisar")){c.drawCircle(x-d/3,y-d/3,d*.85f,p);c.drawLine(x+d*.3f,y+d*.3f,x+d*1.2f,y+d*1.2f,p);}
                else if(name.equals("Opções")){p.setStyle(Paint.Style.FILL);for(int i=-1;i<=1;i++)c.drawCircle(x,y+i*dp(6),dp(1.7f),p);}
                else if(name.equals("Voltar")){c.drawLine(x+d,y-d,x-d,y,p);c.drawLine(x-d,y,x+d,y+d,p);}
                else{c.drawLine(x-d,y,x+d,y,p);c.drawLine(x,y-d,x,y+d,p);}
            }
        };
        v.setFocusable(true);v.setContentDescription(name);v.setOnClickListener(w->run.run());return v;
    }
    View header(boolean nested,Runnable home,Runnable left,Runnable search,Runnable options){
        FrameLayout h=new FrameLayout(context);h.setBackgroundColor(BAR);h.setMinimumHeight(dp(64));
        TextView name=text("FORJA",28,GOLD);name.setTypeface(null,Typeface.BOLD);name.setLetterSpacing(.08f);name.setContentDescription("Forja — voltar à tela inicial");name.setFocusable(true);name.setOnClickListener(v->home.run());
        FrameLayout.LayoutParams title=new FrameLayout.LayoutParams(-1,dp(64));title.setMargins(dp(88),0,dp(88),0);h.addView(name,title);
        h.addView(icon(nested?"Voltar":"Adicionar jogo",left),new FrameLayout.LayoutParams(dp(44),dp(64),Gravity.START));
        LinearLayout r=row();r.addView(icon("Pesquisar",search),new LinearLayout.LayoutParams(dp(44),dp(64)));r.addView(icon("Opções",options),new LinearLayout.LayoutParams(dp(44),dp(64)));h.addView(r,new FrameLayout.LayoutParams(-2,dp(64),Gravity.END));return h;
    }
    View tabs(int active,TabSelection select){
        LinearLayout r=row();
        for(int i=0;i<TABS.length;i++){final int index=i;LinearLayout item=new LinearLayout(context);item.setOrientation(LinearLayout.VERTICAL);TextView t=text(TABS[i],11,i==active?GOLD:MUTED);t.setMaxLines(1);item.addView(t,new LinearLayout.LayoutParams(-1,dp(34)));View underline=new View(context);underline.setBackgroundColor(i==active?GOLD:BAR);item.addView(underline,new LinearLayout.LayoutParams(-1,dp(2)));item.setFocusable(true);item.setSelected(i==active);item.setContentDescription(TABS[i]);item.setOnClickListener(v->select.select(index));r.addView(item,new LinearLayout.LayoutParams(0,-2,1));}
        return r;
    }
    View section(String name,Runnable add){LinearLayout r=row();TextView t=text(name,14,FG);t.setGravity(Gravity.CENTER_VERTICAL);t.setMaxLines(1);t.setPadding(dp(12),0,0,0);r.addView(t,new LinearLayout.LayoutParams(0,dp(40),1));if(add!=null)r.addView(icon("Adicionar jogo",add),new LinearLayout.LayoutParams(dp(44),dp(40)));return r;}
    View bottom(Runnable settings,Runnable profiles,Runnable files){LinearLayout r=row();String[] labels={"Configurações","Perfis","Arquivos"};Runnable[] actions={settings,profiles,files};for(int i=0;i<labels.length;i++){final int index=i;TextView t=text(labels[i],12,GOLD);t.setFocusable(true);t.setOnClickListener(v->actions[index].run());r.addView(t,new LinearLayout.LayoutParams(0,dp(42),1));}return r;}
}
