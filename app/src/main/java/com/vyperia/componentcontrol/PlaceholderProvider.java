package com.vyperia.componentcontrol;
import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.res.AssetFileDescriptor;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import java.io.FileNotFoundException;
import java.io.IOException;

public final class PlaceholderProvider extends ContentProvider {
    @Override public boolean onCreate(){return true;}
    private String asset(Uri uri) {
        String n=uri.getLastPathSegment();
        if(!"safetycore.apk".equals(n)&&!"verifier.apk".equals(n)&&!"contactkeys.apk".equals(n)) throw new IllegalArgumentException("Invalid APK");
        return "placeholders/"+n;
    }
    @Override public String getType(Uri uri){asset(uri);return "application/vnd.android.package-archive";}
    @Override public AssetFileDescriptor openAssetFile(Uri uri,String mode) throws FileNotFoundException {
        if(!"r".equals(mode))throw new FileNotFoundException("Read only");
        ParcelFileDescriptor fd=openFile(uri,mode);
        return new AssetFileDescriptor(fd,0,AssetFileDescriptor.UNKNOWN_LENGTH);
    }
    @Override public ParcelFileDescriptor openFile(Uri uri,String mode) throws FileNotFoundException {
        if(!"r".equals(mode))throw new FileNotFoundException("Read only");
        String assetName=asset(uri);
        java.io.File file=new java.io.File(getContext().getCacheDir(),uri.getLastPathSegment());
        try {
            synchronized(this) {
                try(java.io.InputStream in=getContext().getAssets().open(assetName);java.io.FileOutputStream out=new java.io.FileOutputStream(file)) {
                    byte[] data=new byte[4096];int n;while((n=in.read(data))!=-1)out.write(data,0,n);
                }
            }
            return ParcelFileDescriptor.open(file,ParcelFileDescriptor.MODE_READ_ONLY);
        } catch(IOException e){throw new FileNotFoundException(e.getMessage());}
    }
    @Override public Cursor query(Uri uri,String[] projection,String selection,String[] args,String sort) {
        String name=asset(uri);
        String[] cols=projection!=null?projection:new String[]{OpenableColumns.DISPLAY_NAME,OpenableColumns.SIZE};
        MatrixCursor c=new MatrixCursor(cols);
        Object[] values=new Object[cols.length];
        long size=0;
        try(AssetFileDescriptor fd=getContext().getAssets().openFd(name)){size=fd.getLength();}catch(Exception ignored){}
        for(int i=0;i<cols.length;i++) if(OpenableColumns.DISPLAY_NAME.equals(cols[i])) values[i]=uri.getLastPathSegment();else if(OpenableColumns.SIZE.equals(cols[i])) values[i]=size;
        c.addRow(values);return c;
    }
    @Override public Uri insert(Uri uri,ContentValues v){throw new UnsupportedOperationException();}
    @Override public int update(Uri uri,ContentValues v,String s,String[] a){throw new UnsupportedOperationException();}
    @Override public int delete(Uri uri,String s,String[] a){throw new UnsupportedOperationException();}
}
