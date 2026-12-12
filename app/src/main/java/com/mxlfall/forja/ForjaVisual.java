package com.mxlfall.forja;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Shared native visual primitives from Hatchable V29/V30, not a WebView.
 * No engine calls, persistence or input routing in this class. */
public final class ForjaVisual {
    public static final int BG=0xff111111,BAR=0xff171717,PANEL=0xff232323,GOLD=0xffd4b66c,FG=0xffeeeae1,MUTED=0xffbcb9b1;
    private ForjaVisual(){}
    public static int dp(Context c,float n){return Math.round(n*c.getResources().getDisplayMetrics().density);}
    public static TextView text(Context c,String s,int sp,int color){
        TextView t=new TextView(c);t.setText(s);t.setTextSize(sp);t.setTextColor(color);t.setGravity(Gravity.CENTER_VERTICAL);return t;
    }
    public static GradientDrawable surface(Context c,int color,int radius,int border){
        GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(c,radius));if(border!=0)d.setStroke(dp(c,1),border);return d;
    }
    public static Drawable press(Context c,int color,int radius,int border){
        return new RippleDrawable(ColorStateList.valueOf(0x22d4b66c),surface(c,color,radius,border),null);
    }
    public static ImageView icon(Context c,String key,int color){
        ImageView i=new ImageView(c);int res=c.getResources().getIdentifier("forja_ui_"+key,"drawable",c.getPackageName());
        if(res!=0)i.setImageResource(res);else i.setImageResource(android.R.drawable.ic_menu_help);
        i.setColorFilter(color);i.setScaleType(ImageView.ScaleType.FIT_CENTER);i.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);return i;
    }
    public static String rowIcon(String label){
        String s=label.toLowerCase(java.util.Locale.ROOT);
        if(s.contains("teclado")||s.contains("mapear"))return "key";
        if(s.contains("galeria")||s.contains("aparência"))return "grid";
        if(s.contains("selecionar arquivo")||s.contains("buscar na pasta"))return "folder";
        if(s.contains("copiar"))return "download";
        if(s.contains("mover"))return "folderopen";
        if(s.contains("controle")||s.contains("perfil")||s.contains("combo")||s.contains("joystick"))return "game";
        if(s.contains("tradu")||s.contains("idioma"))return "globe";
        if(s.contains("arquivo")||s.contains("pasta"))return "folder";
        if(s.contains("salv")||s.contains("slot"))return "save";
        if(s.contains("vídeo")||s.contains("visualiza")||s.contains("tela"))return "screen";
        if(s.contains("orden"))return "sort";
        if(s.contains("filtro")||s.contains("filtrar"))return "filter";
        if(s.contains("excluir")||s.contains("remover"))return "trash";
        if(s.contains("export"))return "upload";
        if(s.contains("import"))return "download";
        if(s.contains("adicionar")||s.contains("criar"))return "add";
        if(s.contains("motor")||s.contains("console"))return "chip";
        if(s.contains("sobre")||s.contains("diagnóstico"))return "info";
        if(s.contains("desempenho")||s.contains("velocidade"))return "flash";
        return "settings";
    }
    public static void gameMenu(LinearLayout parent,String[] labels,String[] icons,Runnable[] actions,Runnable close){
        Context c=parent.getContext();parent.removeAllViews();parent.setGravity(Gravity.TOP);parent.setPadding(dp(c,12),dp(c,8),dp(c,12),dp(c,8));
        TextView title=text(c,"Menu do jogo",18,FG);title.setTypeface(null,Typeface.BOLD);title.setPadding(dp(c,2),dp(c,4),0,dp(c,12));parent.addView(title,new LinearLayout.LayoutParams(-1,-2));
        int cols=c.getResources().getConfiguration().screenWidthDp>=540?4:2;
        LinearLayout row=null;
        for(int n=0;n<labels.length;n++){
            if(n%cols==0){row=new LinearLayout(c);row.setGravity(Gravity.CENTER_VERTICAL);parent.addView(row,new LinearLayout.LayoutParams(-1,-2));}
            final Runnable action=actions[n];LinearLayout cell=new LinearLayout(c);cell.setOrientation(LinearLayout.VERTICAL);cell.setGravity(Gravity.CENTER);cell.setPadding(dp(c,3),dp(c,4),dp(c,3),dp(c,4));
            cell.setBackground(press(c,0xff2b2b2b,5,0xff766340));cell.setEnabled(action!=null);
            cell.addView(icon(c,icons[n],action==null?0xff777777:FG),new LinearLayout.LayoutParams(dp(c,23),dp(c,23)));
            TextView t=text(c,labels[n],12,action==null?0xff777777:FG);t.setGravity(Gravity.CENTER);t.setMaxLines(2);cell.addView(t,new LinearLayout.LayoutParams(-1,-2));
            cell.setContentDescription(labels[n]+(action==null?" — indisponível":""));if(action!=null){cell.setFocusable(true);cell.setOnClickListener(v->action.run());}
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(c,57),1);lp.setMargins(dp(c,3),dp(c,3),dp(c,3),dp(c,3));row.addView(cell,lp);
        }
        if(row!=null)for(int n=labels.length%cols;n>0&&n<cols;n++){row.addView(new View(c),new LinearLayout.LayoutParams(0,1,1));}
        TextView end=text(c,"FECHAR",14,GOLD);end.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);end.setPadding(dp(c,10),0,dp(c,8),0);end.setFocusable(true);end.setOnClickListener(v->close.run());parent.addView(end,new LinearLayout.LayoutParams(-1,dp(c,40)));
    }
    public static final String[] MENU_LABELS={"Continuar","Salvar / Carregar","Reiniciar","Ocultar","Captura","Velocidade","Config. do jogo","Config. do console","Config. gerais","Teclado","Tradução","Sair"};
    public static final String[] MENU_ICONS={"play","save","restart","eye","screen","flash","settings","chip","settings","key","globe","close"};
}
