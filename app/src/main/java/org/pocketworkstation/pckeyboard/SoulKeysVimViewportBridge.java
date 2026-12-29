package org.pocketworkstation.pckeyboard;

import android.os.Binder;
import android.os.IBinder;
import android.os.Parcel;
import android.os.RemoteException;

/** Opt-in synchronous Binder contract for cached editor-owned visual layout. */
public abstract class SoulKeysVimViewportBridge extends Binder {
    public static final String EXTRA_KEY="org.soulz3r.soulkeys.VIM_VIEWPORT_BRIDGE";
    private static final String DESCRIPTOR="org.soulz3r.soulkeys.IVimViewportBridge";
    private static final int TRANSACTION_GET_VIEWPORT=IBinder.FIRST_CALL_TRANSACTION;
    public static final class Request {
        public final int documentLength,selectionStart,selectionEnd;
        public final long documentFingerprint;
        private Request(int length,int start,int end,long fingerprint){
            documentLength=length;selectionStart=start;selectionEnd=end;documentFingerprint=fingerprint;
        }
    }
    public SoulKeysVimViewportBridge(){attachInterface(null,DESCRIPTOR);}

    /** Simple immutable-snapshot publisher for cooperating editor applications. */
    public static final class Cached extends SoulKeysVimViewportBridge {
        private volatile SoulKeysVimViewport current;
        public void publish(SoulKeysVimViewport viewport){current=viewport;}
        public void clear(){current=null;}
        @Override protected SoulKeysVimViewport getViewport(Request request){return current;}
    }

    /** Return null unless the cached layout matches this live editor state exactly. */
    protected abstract SoulKeysVimViewport getViewport(Request request);
    @Override protected final boolean onTransact(int code,Parcel data,Parcel reply,int flags)
            throws RemoteException {
        if(code==INTERFACE_TRANSACTION){reply.writeString(DESCRIPTOR);return true;}
        if(code!=TRANSACTION_GET_VIEWPORT)return super.onTransact(code,data,reply,flags);
        data.enforceInterface(DESCRIPTOR);
        int length=data.readInt(),start=data.readInt(),end=data.readInt();long fingerprint=data.readLong();
        SoulKeysVimViewport viewport=null;
        if(length>=0&&length<=1024*1024&&start>=0&&start<=length&&end>=0&&end<=length){
            viewport=getViewport(new Request(length,start,end,fingerprint));
            if(viewport!=null&&(viewport.documentLength!=length||viewport.selectionStart!=start
                    ||viewport.selectionEnd!=end||viewport.documentFingerprint!=fingerprint
                    ||!isWireBounded(viewport)))viewport=null;
        }
        reply.writeNoException();if(viewport==null)reply.writeInt(0);
        else{reply.writeInt(1);writeViewport(reply,viewport);}
        return true;
    }
    public static SoulKeysVimViewport query(IBinder binder,SoulKeysVimEditor.Snapshot snapshot){
        if(binder==null||!SoulKeysVimEditor.isValid(snapshot)||snapshot.text.length()>1024*1024)return null;
        Parcel request=Parcel.obtain(),response=Parcel.obtain();
        try{
            request.writeInterfaceToken(DESCRIPTOR);request.writeInt(snapshot.text.length());
            request.writeInt(snapshot.selectionStart);request.writeInt(snapshot.selectionEnd);
            request.writeLong(SoulKeysVimViewport.fingerprint(snapshot.text));
            if(!binder.transact(TRANSACTION_GET_VIEWPORT,request,response,0))return null;
            response.readException();if(response.readInt()==0)return null;
            SoulKeysVimViewport result=readViewport(response);
            return result!=null&&result.isValidFor(snapshot)?result:null;
        }catch(RuntimeException error){return null;}
        catch(RemoteException error){return null;}
        finally{request.recycle();response.recycle();}
    }
    private static boolean isWireBounded(SoulKeysVimViewport viewport){
        if(viewport.rows.size()>SoulKeysVimViewport.MAX_ROWS)return false;
        int total=0;
        for(SoulKeysVimViewport.VisualRow row:viewport.rows){
            if(row==null||row.stops==null
                    ||row.stops.size()>SoulKeysVimViewport.MAX_STOPS_PER_ROW)return false;
            total+=row.stops.size();
            if(total>SoulKeysVimViewport.MAX_TOTAL_STOPS)return false;
            for(SoulKeysVimViewport.CaretStop stop:row.stops)if(stop==null)return false;
        }
        return true;
    }

    private static void writeViewport(Parcel p,SoulKeysVimViewport v){
        p.writeLong(v.layoutRevision);p.writeInt(v.documentLength);p.writeInt(v.selectionStart);
        p.writeInt(v.selectionEnd);p.writeLong(v.documentFingerprint);
        p.writeFloat(v.editorLeft);p.writeFloat(v.editorRight);p.writeFloat(v.editorTop);p.writeFloat(v.editorBottom);
        p.writeInt(v.cursorRow);p.writeInt(v.visibleFirstRow);p.writeInt(v.visibleLastRow);p.writeInt(v.rows.size());
        for(SoulKeysVimViewport.VisualRow row:v.rows){
            p.writeInt(row.startOffset);p.writeInt(row.endOffset);p.writeFloat(row.top);
            p.writeFloat(row.bottom);p.writeFloat(row.baseline);p.writeInt(row.stops.size());
            for(SoulKeysVimViewport.CaretStop stop:row.stops){p.writeInt(stop.offset);p.writeFloat(stop.x);}
        }
    }
    private static SoulKeysVimViewport readViewport(Parcel p){
        long revision=p.readLong();int length=p.readInt(),start=p.readInt(),end=p.readInt();
        long fingerprint=p.readLong();float left=p.readFloat(),right=p.readFloat(),top=p.readFloat(),bottom=p.readFloat();
        int cursor=p.readInt(),first=p.readInt(),last=p.readInt(),rowCount=p.readInt();
        if(rowCount<=0||rowCount>SoulKeysVimViewport.MAX_ROWS)return null;
        java.util.ArrayList<SoulKeysVimViewport.VisualRow> rows=
                new java.util.ArrayList<SoulKeysVimViewport.VisualRow>(rowCount);
        int total=0;
        for(int i=0;i<rowCount;i++){
            int rowStart=p.readInt(),rowEnd=p.readInt();float rowTop=p.readFloat();
            float rowBottom=p.readFloat(),baseline=p.readFloat();int stopCount=p.readInt();
            if(stopCount<=0||stopCount>SoulKeysVimViewport.MAX_STOPS_PER_ROW
                    ||(total+=stopCount)>SoulKeysVimViewport.MAX_TOTAL_STOPS)return null;
            java.util.ArrayList<SoulKeysVimViewport.CaretStop> stops=
                    new java.util.ArrayList<SoulKeysVimViewport.CaretStop>(stopCount);
            for(int j=0;j<stopCount;j++)stops.add(new SoulKeysVimViewport.CaretStop(p.readInt(),p.readFloat()));
            rows.add(new SoulKeysVimViewport.VisualRow(rowStart,rowEnd,rowTop,rowBottom,baseline,stops));
        }
        return new SoulKeysVimViewport(revision,length,start,end,fingerprint,left,right,top,bottom,
                cursor,first,last,rows);
    }
}
