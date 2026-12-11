package com.mxlfall.forja;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import java.io.File;

/** Bounded decoding for game thumbnails only; console and manufacturer art is deferred. */
final class GameImageDecoder {
    static Bitmap decode(File f,int max){
        BitmapFactory.Options opt=new BitmapFactory.Options();opt.inJustDecodeBounds=true;
        BitmapFactory.decodeFile(f.getPath(),opt);
        if(opt.outWidth<1||opt.outHeight<1||opt.outWidth>8192||opt.outHeight>8192)return null;
        int sample=1;while(Math.max(opt.outWidth,opt.outHeight)/sample>max*2)sample*=2;
        opt.inJustDecodeBounds=false;opt.inSampleSize=sample;
        Bitmap bitmap=BitmapFactory.decodeFile(f.getPath(),opt);
        if(bitmap==null)return null;
        int longest=Math.max(bitmap.getWidth(),bitmap.getHeight());
        if(longest<=max)return bitmap;
        float ratio=(float)max/longest;
        Bitmap scaled=Bitmap.createScaledBitmap(bitmap,Math.max(1,Math.round(bitmap.getWidth()*ratio)),Math.max(1,Math.round(bitmap.getHeight()*ratio)),true);
        if(scaled!=bitmap)bitmap.recycle();
        return scaled;
    }
}
