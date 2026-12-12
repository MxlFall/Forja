package com.mxlfall.forja;
public final class ForjaLibraryGeometryTest{
    private static void eq(int a,int b){if(a!=b)throw new AssertionError(a+" != "+b);}
    public static void main(String[] args){
        eq(ForjaLibraryGeometry.defaultMode("tab:0"),4);eq(ForjaLibraryGeometry.defaultMode("family:PC"),4);eq(ForjaLibraryGeometry.defaultMode("console:Visual Novel"),1);eq(ForjaLibraryGeometry.defaultMode("tab:3"),1);
        eq(ForjaLibraryGeometry.columns("tab:0",4,344,false),2);eq(ForjaLibraryGeometry.columns("tab:0",4,760,true),3);eq(ForjaLibraryGeometry.columns("console:Visual Novel",1,760,true),1);
        eq(ForjaLibraryGeometry.cardWidth(344,2,10),167);eq(ForjaLibraryGeometry.artHeight(true,false,4,200),113);eq(ForjaLibraryGeometry.artHeight(false,false,4,120),160);eq(ForjaLibraryGeometry.artHeight(false,true,1,300),64);
        eq(ForjaLibraryGeometry.listArtWidth(true,1),100);eq(ForjaLibraryGeometry.listArtWidth(false,1),48);
        if(!ForjaLibraryGeometry.compact(760,340)||ForjaLibraryGeometry.compact(340,760))throw new AssertionError("orientation");
        System.out.println("Library geometry: OK");
    }
}
