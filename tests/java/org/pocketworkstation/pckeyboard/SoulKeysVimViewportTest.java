package org.pocketworkstation.pckeyboard;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.pocketworkstation.pckeyboard.SoulKeysTestSupport.check;

final class SoulKeysVimViewportTest {
    private SoulKeysVimViewportTest() { }
    static void run() { testMotionResolution(); testValidationRejectsStaleOrMalformedMaps(); }

    private static void testMotionResolution() {
        String text="  abc\nxyz\nq\nlast";
        SoulKeysVimEditor.Snapshot snapshot=new SoulKeysVimEditor.Snapshot(
                text,2,2,true,1L,"viewport-test");
        SoulKeysVimViewport viewport=viewport(snapshot,0,0,2,
                row(0,5,0,20,stops(0,0,1,10,2,20,3,30,4,40,5,50)),
                row(6,9,20,40,stops(6,0,7,10,8,20,9,30)),
                row(10,11,40,60,stops(10,0,11,10)),
                row(12,16,60,80,stops(12,0,13,10,14,20,15,30,16,40)));
        check(viewport.isValidFor(snapshot),"consistent viewport maps are accepted");
        SoulKeysVimMotion.Move move=viewport.move(text,2,"g0",1,Float.NaN);
        check(move.supported&&move.target==0&&!move.inclusive,"g0 selects displayed-row start");
        move=viewport.move(text,2,"g^",1,Float.NaN);
        check(move.supported&&move.target==2,"g^ skips visual-row whitespace");
        move=viewport.move(text,2,"gm",1,Float.NaN);
        check(move.supported&&move.target==2,"gm uses half the editor width from row start");
        move=viewport.move(text,2,"g$",1,Float.NaN);
        check(move.supported&&move.target==4&&move.inclusive,"g$ includes the last grapheme");
        move=viewport.move(text,2,"g$",2,Float.NaN);
        check(move.supported&&move.target==8&&move.inclusive,"counted g$ advances visual rows");
        move=viewport.move(text,2,"gj",1,Float.NaN);
        check(move.supported&&move.target==8&&!move.linewise&&move.goalColumn==20
                        &&move.goalX==20.0f,
                "gj preserves exact caret X and remains characterwise");
        move=viewport.move(text,2,"gj",1,20.25f);
        check(move.supported&&move.goalX==20.25f,
                "visual-row movement retains fractional caret coordinates");

        SoulKeysVimEditor.Snapshot lower=new SoulKeysVimEditor.Snapshot(
                text,8,8,true,2L,"viewport-test");
        SoulKeysVimViewport lowerViewport=viewport(lower,1,0,2,
                row(0,5,0,20,stops(0,0,1,10,2,20,3,30,4,40,5,50)),
                row(6,9,20,40,stops(6,0,7,10,8,20,9,30)),
                row(10,11,40,60,stops(10,0,11,10)),
                row(12,16,60,80,stops(12,0,13,10,14,20,15,30,16,40)));
        move=lowerViewport.move(text,8,"gk",1,20.0f);
        check(move.supported&&move.target==2,"gk uses the saved desired X");

        move=viewport.move(text,2,"H",1,Float.NaN);
        check(move.supported&&move.target==2&&move.linewise,"H selects top visible row linewise");
        move=viewport.move(text,2,"M",1,Float.NaN);
        check(move.supported&&move.target==6&&move.linewise,"M selects middle visible row linewise");
        move=viewport.move(text,2,"L",1,Float.NaN);
        check(move.supported&&move.target==10&&move.linewise,"L selects bottom visible row linewise");
        check(!viewport.move(text,2,"gj",99,Float.NaN).supported,
                "motions outside the bounded row map are not guessed");

        SoulKeysVimEditor.Snapshot edgeSnapshot=new SoulKeysVimEditor.Snapshot(
                "abc",1,1,true,1L,"edge");
        SoulKeysVimViewport edge= new SoulKeysVimViewport(1,3,1,1,
                SoulKeysVimViewport.fingerprint("abc"),0,60,0,20,0,0,0,
                Arrays.asList(row(0,3,0,20,stops(0,0,1,10,2,20,3,30))));
        move=edge.move("abc",1,"gm",1,Float.NaN);
        check(move.supported&&move.target==2,
                "gm never selects the exclusive row-end caret instead of a character");

        SoulKeysVimViewport shifted=new SoulKeysVimViewport(1,3,1,1,
                SoulKeysVimViewport.fingerprint("abc"),10,70,0,20,0,0,0,
                Arrays.asList(row(0,3,0,20,stops(0,20,1,30,2,40,3,50))));
        move=shifted.move("abc",1,"gm",1,Float.NaN);
        check(move.supported&&move.target==2,
                "gm targets the editor's actual horizontal center when the content is shifted");

    }

    private static void testValidationRejectsStaleOrMalformedMaps() {
        String text="abc";
        SoulKeysVimEditor.Snapshot snapshot=new SoulKeysVimEditor.Snapshot(
                text,1,1,true,1L,"identity");
        SoulKeysVimViewport valid=viewport(snapshot,0,0,0,
                row(0,3,0,20,stops(0,0,1,10,2,20,3,30)));
        check(valid.isValidFor(snapshot),"valid one-row map passes validation");
        SoulKeysVimEditor.Snapshot stale=new SoulKeysVimEditor.Snapshot(
                "abd",1,1,true,1L,"identity");
        check(!valid.isValidFor(stale),"document fingerprint rejects stale layout");
        SoulKeysVimEditor.Snapshot moved=new SoulKeysVimEditor.Snapshot(
                text,2,2,true,1L,"identity");
        check(!valid.isValidFor(moved),"selection mismatch rejects stale layout");
        SoulKeysVimViewport missingCursor=viewport(snapshot,0,0,0,
                row(0,3,0,20,stops(0,0,2,10,3,20)));
        check(!missingCursor.isValidFor(snapshot),"missing cursor stop rejects the map");
        SoulKeysVimViewport missingIntermediate=viewport(snapshot,0,0,0,
                row(0,3,0,20,stops(0,0,2,20,3,30)));
        check(!missingIntermediate.isValidFor(snapshot),
                "maps must include every selectable grapheme boundary, not a sparse approximation");
        SoulKeysVimViewport overlapping=viewport(snapshot,0,0,1,
                row(0,2,0,20,stops(0,0,1,10,2,20)),
                row(1,3,20,40,stops(1,0,2,10,3,20)));
        check(!overlapping.isValidFor(snapshot),"overlapping row offsets reject inconsistent layout");
        SoulKeysVimViewport badBounds=new SoulKeysVimViewport(1,3,1,1,
                SoulKeysVimViewport.fingerprint(text),0,0,0,20,0,0,0,
                Arrays.asList(row(0,3,0,20,stops(0,0,1,10,2,20,3,30))));
        check(!badBounds.isValidFor(snapshot),"degenerate editor bounds reject the map");

        String wrappedText="abcdefghij\nxyz\nend";
        SoulKeysVimEditor.Snapshot wrappedSnapshot=new SoulKeysVimEditor.Snapshot(
                wrappedText,4,4,true,1L,"wrapped-lines");
        SoulKeysVimViewport wrapped=viewport(wrappedSnapshot,1,1,4,
                row(0,3,0,20,stops(0,0,1,10,2,20,3,30)),
                row(3,6,20,40,stops(3,0,4,10,5,20,6,30)),
                row(6,10,40,60,stops(6,0,7,10,8,20,9,30,10,40)),
                row(11,14,60,80,stops(11,0,12,10,13,20,14,30)),
                row(15,18,80,100,stops(15,0,16,10,17,20,18,30)));
        check(wrapped.isValidFor(wrappedSnapshot),"wrapped logical lines form a valid viewport");
        SoulKeysVimMotion.Move move=wrapped.move(wrappedText,4,"H",1,Float.NaN);
        check(move.supported&&move.target==0&&move.linewise,
                "H counts visible logical lines, not wrapped display rows");
        move=wrapped.move(wrappedText,4,"M",1,Float.NaN);
        check(move.supported&&move.target==11&&move.linewise,
                "M selects the middle visible logical line");
        move=wrapped.move(wrappedText,4,"L",1,Float.NaN);
        check(move.supported&&move.target==15&&move.linewise,
                "L selects the last visible logical line");
        move=wrapped.move(wrappedText,4,"H",2,Float.NaN);
        check(move.supported&&move.target==11&&move.linewise,
                "a count on H advances through visible logical lines, not wrap fragments");
        move=wrapped.move(wrappedText,4,"L",2,Float.NaN);
        check(move.supported&&move.target==11&&move.linewise,
                "a count on L selects logical lines upward from the viewport bottom");
    }

    private static SoulKeysVimViewport viewport(SoulKeysVimEditor.Snapshot s,
            int cursorRow,int first,int last,SoulKeysVimViewport.VisualRow... rows) {
        return new SoulKeysVimViewport(7L,s.text.length(),s.selectionStart,s.selectionEnd,
                SoulKeysVimViewport.fingerprint(s.text),0,40,0,80,
                cursorRow,first,last,Arrays.asList(rows));
    }
    private static SoulKeysVimViewport.VisualRow row(int start,int end,
            float top,float bottom,List<SoulKeysVimViewport.CaretStop> stops) {
        return new SoulKeysVimViewport.VisualRow(start,end,top,bottom,bottom-3,stops);
    }
    private static List<SoulKeysVimViewport.CaretStop> stops(float... values) {
        ArrayList<SoulKeysVimViewport.CaretStop> result=new ArrayList<SoulKeysVimViewport.CaretStop>();
        for(int i=0;i+1<values.length;i+=2) {
            result.add(new SoulKeysVimViewport.CaretStop((int)values[i],values[i+1]));
        }
        return result;
    }
}
