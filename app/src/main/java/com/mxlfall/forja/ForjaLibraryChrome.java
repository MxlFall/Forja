package com.mxlfall.forja;

import android.content.Context;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Native Hatchable library chrome. Keep navigation handlers unchanged. */
final class ForjaLibraryChrome {
    interface TabSelection {void select(int index);}
    static final String[] TABS={"Início","Consoles","Todos","Favoritos","Histórico"};
    static final int HOME=0,CONSOLES=1,ALL=2,FAVORITES=3,HISTORY=4;
    private final Context context;
    ForjaLibraryChrome(Context context){this.context=context;}
    int dp(float n){return ForjaVisual.dp(context,n);}
    boolean compact(){android.content.res.Configuration c=context.getResources().getConfiguration();return ForjaLibraryGeometry.compact(c.screenWidthDp,c.screenHeightDp);}
    View optionsAnchor;
    private TextView text(String label,int sp,int color){TextView t=ForjaVisual.text(context,label,sp,color);t.setGravity(Gravity.CENTER);return t;}
    private LinearLayout row(){LinearLayout r=new LinearLayout(context);r.setOrientation(LinearLayout.HORIZONTAL);r.setGravity(Gravity.CENTER_VERTICAL);r.setBackgroundColor(ForjaVisual.BAR);return r;}
    private View icon(String key,String label,Runnable run){
        FrameLayout f=new FrameLayout(context);f.addView(ForjaVisual.icon(context,key,key.equals("add")?ForjaVisual.FG:ForjaVisual.GOLD),new FrameLayout.LayoutParams(dp(25),dp(25),Gravity.CENTER));
        f.setContentDescription(label);f.setFocusable(true);f.setOnClickListener(v->run.run());return f;
    }
    View header(boolean nested,Runnable home,Runnable left,Runnable search,Runnable options){
        LinearLayout wrap=new LinearLayout(context);wrap.setOrientation(LinearLayout.VERTICAL);
        int height=dp(compact()?36:64);FrameLayout h=new FrameLayout(context);h.setBackgroundColor(ForjaVisual.BAR);h.setMinimumHeight(height);
        TextView name=text("FORJA",compact()?23:30,ForjaVisual.GOLD);name.setTypeface(null,Typeface.BOLD);name.setLetterSpacing(.045f);name.setContentDescription("Forja — voltar à tela inicial");name.setFocusable(true);name.setOnClickListener(v->home.run());
        FrameLayout.LayoutParams title=new FrameLayout.LayoutParams(-1,height);title.setMargins(dp(88),0,dp(88),0);h.addView(name,title);
        h.addView(icon(nested?"back":"add",nested?"Voltar":"Adicionar jogo",left),new FrameLayout.LayoutParams(dp(48),height,Gravity.START));
        LinearLayout r=row();r.addView(icon("search","Pesquisar",search),new LinearLayout.LayoutParams(dp(44),height));optionsAnchor=icon("more","Opções",options);r.addView(optionsAnchor,new LinearLayout.LayoutParams(dp(36),height));h.addView(r,new FrameLayout.LayoutParams(-2,height,Gravity.END));
        wrap.addView(h);View border=new View(context);border.setBackgroundColor(0xff635533);wrap.addView(border,new LinearLayout.LayoutParams(-1,dp(1)));return wrap;
    }
    View tabs(int active,TabSelection select){
        LinearLayout r=row();
        for(int i=0;i<TABS.length;i++){final int index=i;LinearLayout item=new LinearLayout(context);item.setOrientation(LinearLayout.VERTICAL);TextView t=text(TABS[i],12,i==active?ForjaVisual.GOLD:ForjaVisual.MUTED);t.setMaxLines(1);item.addView(t,new LinearLayout.LayoutParams(-1,dp(compact()?24:33)));View underline=new View(context);underline.setBackgroundColor(i==active?ForjaVisual.GOLD:ForjaVisual.BAR);item.addView(underline,new LinearLayout.LayoutParams(-1,dp(3)));item.setFocusable(true);item.setSelected(i==active);item.setContentDescription(TABS[i]);item.setOnClickListener(v->select.select(index));r.addView(item,new LinearLayout.LayoutParams(0,-2,1));}return r;
    }
    View section(String name,Runnable add){LinearLayout r=row();TextView t=text(name,compact()?13:17,ForjaVisual.GOLD);t.setGravity(Gravity.CENTER_VERTICAL);t.setMaxLines(2);t.setPadding(dp(12),0,0,0);r.addView(t,new LinearLayout.LayoutParams(0,dp(compact()?27:42),1));if(add!=null)r.addView(icon("add","Adicionar jogo",add),new LinearLayout.LayoutParams(dp(44),dp(compact()?27:42)));return r;}
    View bottom(Runnable settings,Runnable profiles,Runnable files){
        LinearLayout outer=new LinearLayout(context);outer.setOrientation(LinearLayout.VERTICAL);View border=new View(context);border.setBackgroundColor(0xff51452e);outer.addView(border,new LinearLayout.LayoutParams(-1,dp(1)));
        LinearLayout r=row();String[] labels={"Configurações","Perfis","Arquivos"},icons={"settings","game","folder"};Runnable[] actions={settings,profiles,files};
        boolean shortBar=compact();
        for(int i=0;i<labels.length;i++){final int index=i;LinearLayout cell=new LinearLayout(context);cell.setOrientation(shortBar?LinearLayout.HORIZONTAL:LinearLayout.VERTICAL);cell.setGravity(Gravity.CENTER);
            cell.addView(ForjaVisual.icon(context,icons[i],ForjaVisual.GOLD),new LinearLayout.LayoutParams(dp(shortBar?17:24),dp(shortBar?17:24)));
            TextView t=text(labels[i],11,ForjaVisual.MUTED);LinearLayout.LayoutParams label=new LinearLayout.LayoutParams(-2,-2);if(shortBar)label.leftMargin=dp(4);else label.topMargin=dp(3);cell.addView(t,label);
            cell.setContentDescription(labels[i]);cell.setFocusable(true);cell.setOnClickListener(v->actions[index].run());r.addView(cell,new LinearLayout.LayoutParams(0,dp(shortBar?35:57),1));}outer.addView(r);return outer;
    }
}
