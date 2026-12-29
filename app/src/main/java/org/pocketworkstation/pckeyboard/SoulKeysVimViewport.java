package org.pocketworkstation.pckeyboard;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Immutable mapping between UTF-16 document offsets and a host editor's cached visual layout. */
public final class SoulKeysVimViewport {
    public static final int MAX_ROWS=512, MAX_STOPS_PER_ROW=4096, MAX_TOTAL_STOPS=65536;
    public static final class CaretStop {
        public final int offset; public final float x;
        public CaretStop(int offset,float x){this.offset=offset;this.x=x;}
    }
    public static final class VisualRow {
        public final int startOffset,endOffset;
        public final float top,bottom,baseline;
        public final List<CaretStop> stops;
        public VisualRow(int start,int end,float top,float bottom,float baseline,List<CaretStop> stops){
            startOffset=start;endOffset=end;this.top=top;this.bottom=bottom;this.baseline=baseline;
            this.stops=stops==null?Collections.<CaretStop>emptyList()
                    :Collections.unmodifiableList(new ArrayList<CaretStop>(stops));
        }
    }
    public final long layoutRevision,documentFingerprint;
    public final int documentLength,selectionStart,selectionEnd,cursorRow,visibleFirstRow,visibleLastRow;
    public final float editorLeft,editorRight,editorTop,editorBottom;
    public final List<VisualRow> rows;
    public SoulKeysVimViewport(long revision,int length,int selectionStart,int selectionEnd,
            long fingerprint,float left,float right,float top,float bottom,
            int cursorRow,int visibleFirst,int visibleLast,List<VisualRow> rows){
        layoutRevision=revision;documentLength=length;this.selectionStart=selectionStart;
        this.selectionEnd=selectionEnd;documentFingerprint=fingerprint;
        editorLeft=left;editorRight=right;editorTop=top;editorBottom=bottom;
        this.cursorRow=cursorRow;visibleFirstRow=visibleFirst;visibleLastRow=visibleLast;
        this.rows=rows==null?Collections.<VisualRow>emptyList()
                :Collections.unmodifiableList(new ArrayList<VisualRow>(rows));
    }
    /** FNV-1a over UTF-16 units; this is a consistency token, not a secret. */
    public static long fingerprint(String text){
        if(text==null)return 0L;
        long hash=0xcbf29ce484222325L;
        for(int i=0;i<text.length();i++){hash^=text.charAt(i);hash*=0x100000001b3L;}
        return hash;
    }
    public boolean matches(SoulKeysVimEditor.Snapshot s){
        return SoulKeysVimEditor.isValid(s)&&s.text.length()==documentLength
                &&s.selectionStart==selectionStart&&s.selectionEnd==selectionEnd
                &&fingerprint(s.text)==documentFingerprint;
    }
    /** Reject stale, malformed, partial, oversized or inconsistent maps. */
    public boolean isValidFor(SoulKeysVimEditor.Snapshot s){
        if(!matches(s)||layoutRevision<0||!finite(editorLeft)||!finite(editorRight)
                ||!finite(editorTop)||!finite(editorBottom)||editorRight<=editorLeft
                ||editorBottom<=editorTop||rows.isEmpty()||rows.size()>MAX_ROWS
                ||cursorRow<0||cursorRow>=rows.size()||visibleFirstRow<0
                ||visibleLastRow<visibleFirstRow||visibleLastRow>=rows.size())return false;
        int total=0,previousStart=-1,previousEnd=-1;
        float previousTop=Float.NEGATIVE_INFINITY;
        for(VisualRow row:rows){
            if(row==null||row.startOffset<0||row.endOffset<row.startOffset
                    ||row.endOffset>documentLength||row.startOffset<previousStart
                    ||row.startOffset<previousEnd||row.endOffset<previousEnd
                    ||!finite(row.top)||!finite(row.bottom)||!finite(row.baseline)
                    ||row.top<previousTop||row.bottom<=row.top||row.stops.isEmpty()
                    ||row.stops.size()>MAX_STOPS_PER_ROW)return false;
            previousStart=row.startOffset;previousEnd=row.endOffset;
            previousTop=row.top;total+=row.stops.size();
            if(total>MAX_TOTAL_STOPS||row.stops.get(0)==null
                    ||row.stops.get(0).offset!=row.startOffset
                    ||row.stops.get(row.stops.size()-1)==null
                    ||row.stops.get(row.stops.size()-1).offset!=row.endOffset)return false;
            int expected=row.startOffset;
            for(int i=0;i<row.stops.size();i++){
                CaretStop stop=row.stops.get(i);
                if(stop==null||stop.offset!=expected||!finite(stop.x)
                        ||!SoulKeysVimMotion.isGraphemeBoundary(s.text,stop.offset))return false;
                if(i+1<row.stops.size()){
                    int next=SoulKeysVimMotion.nextBoundary(s.text,expected);
                    if(next<=expected||next>row.endOffset)return false;
                    expected=next;
                }
            }
        }
        return stopAt(rows.get(cursorRow),s.point())!=null;
    }
    /** Resolve a viewport-dependent motion without inferring wraps from newlines. */
    public SoulKeysVimMotion.Move move(String text,int point,String motion,int count,float preferredX){
        if(text==null||point<0||point>text.length()||fingerprint(text)!=documentFingerprint
                ||cursorRow<0||cursorRow>=rows.size())
            return SoulKeysVimMotion.unsupportedMove(point,-1);
        int n=Math.max(1,Math.min(10000,count));VisualRow current=rows.get(cursorRow);
        CaretStop currentStop=stopAt(current,point);
        if(currentStop==null)return SoulKeysVimMotion.unsupportedMove(point,-1);
        if("g0".equals(motion))return resolved(current.startOffset,-1,false,false);
        if("g^".equals(motion))return resolved(firstNonBlank(text,current),-1,false,false);
        if("gm".equals(motion)){
            float x=editorLeft+(editorRight-editorLeft)/2.0f;
            return resolved(nearestStop(current,x).offset,-1,false,false);
        }
        if("g$".equals(motion)){
            int index=cursorRow+n-1;
            if(index>=rows.size())return SoulKeysVimMotion.unsupportedMove(point,-1);
            VisualRow row=rows.get(index);
            int target=row.stops.size()>1?row.stops.get(row.stops.size()-2).offset:row.startOffset;
            return resolved(target,-1,true,false);
        }
        if("gj".equals(motion)||"gk".equals(motion)){
            int index=cursorRow+("gj".equals(motion)?n:-n);
            if(index<0||index>=rows.size())return SoulKeysVimMotion.unsupportedMove(point,-1);
            float goal=finite(preferredX)?preferredX:currentStop.x;
            return SoulKeysVimMotion.supportedViewportMove(
                    nearestStop(rows.get(index),goal).offset,goal,false,false);
        }
        int firstVisibleLine=SoulKeysVimMotion.lineNumber(
                text,rows.get(visibleFirstRow).startOffset);
        int lastVisibleLine=SoulKeysVimMotion.lineNumber(
                text,rows.get(visibleLastRow).startOffset);
        int targetLine;
        if("H".equals(motion)){
            targetLine=Math.min(SoulKeysVimMotion.lineCount(text)-1,firstVisibleLine+n-1);
        }else if("M".equals(motion)){
            targetLine=firstVisibleLine+(lastVisibleLine-firstVisibleLine)/2;
        }else if("L".equals(motion)){
            targetLine=Math.max(0,lastVisibleLine-n+1);
        }else{
            return SoulKeysVimMotion.unsupportedMove(point,-1);
        }
        int lineStart=SoulKeysVimMotion.lineStartByNumber(text,targetLine);
        int lineEnd=SoulKeysVimMotion.lineEnd(text,lineStart);
        return resolved(firstNonBlank(text,lineStart,lineEnd),-1,false,true);
    }
    public float cursorX(int point){
        CaretStop stop=cursorRow>=0&&cursorRow<rows.size()?stopAt(rows.get(cursorRow),point):null;
        return stop==null?Float.NaN:stop.x;
    }
    private static SoulKeysVimMotion.Move resolved(int target,int goal,boolean inclusive,boolean linewise){
        return SoulKeysVimMotion.supportedMove(target,goal,inclusive,linewise);
    }
    private static int firstNonBlank(String text,int start,int end){
        for(int offset=start;offset<end;){
            if(!SoulKeysVimMotion.isWhitespaceAt(text,offset))return offset;
            int next=SoulKeysVimMotion.nextBoundary(text,offset);
            if(next<=offset)break;
            offset=next;
        }
        return start;
    }

    private static int firstNonBlank(String text,VisualRow row){
        for(int i=0;i+1<row.stops.size();i++){
            int offset=row.stops.get(i).offset;
            if(!SoulKeysVimMotion.isWhitespaceAt(text,offset))return offset;
        }
        return row.startOffset;
    }
    private static CaretStop nearestStop(VisualRow row,float x){
        // The final stop is an exclusive row end, not a Normal-mode character position.
        int limit=row.stops.size()>1?row.stops.size()-1:1;
        CaretStop best=row.stops.get(0);float distance=Math.abs(best.x-x);
        for(int i=1;i<limit;i++){
            CaretStop candidate=row.stops.get(i);float next=Math.abs(candidate.x-x);
            if(next<distance){best=candidate;distance=next;}
        }
        return best;
    }
    private static CaretStop stopAt(VisualRow row,int offset){
        for(CaretStop stop:row.stops)if(stop.offset==offset)return stop;
        return null;
    }
    private static boolean finite(float value){return !Float.isNaN(value)&&!Float.isInfinite(value);}
}
