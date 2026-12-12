package com.mxlfall.forja;

/** Hatchable V29 library sizing. Pure geometry, testable without Android. */
final class ForjaLibraryGeometry {
    private ForjaLibraryGeometry(){}
    static boolean categories(String key){return "tab:0".equals(key)||"tab:1".equals(key)||key.startsWith("family:");}
    static int defaultMode(String key){return categories(key)?4:1;}
    static boolean compact(int width,int height){return width>height&&height<=600;}
    static int columns(String key,int mode,int available,boolean compact){
        if(mode<3)return 1;
        int min=categories(key)?new int[]{94,compact?190:145,170}[mode-3]:new int[]{84,116,154}[mode-3];
        int gap=compact?7:10;
        return Math.max(1,Math.min(8,(available+gap)/(min+gap)));
    }
    static int cardWidth(int available,int columns,int gap){return Math.max(1,(available-gap*(columns-1))/columns);}
    static int artHeight(boolean category,boolean list,int mode,int cardWidth){
        if(list)return category?new int[]{43,56,74}[mode]:new int[]{45,64,90}[mode];
        return category?Math.round(cardWidth*113f/200f):Math.round(cardWidth*4f/3f);
    }
    static int listArtWidth(boolean category,int mode){return category?new int[]{76,100,132}[mode]:new int[]{34,48,68}[mode];}
}
