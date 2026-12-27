package org.pocketworkstation.pckeyboard;

import android.os.Binder;
import android.os.IBinder;
import android.os.Parcel;
import android.os.RemoteException;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * Optional editor-owned resolver for syntax-aware Vim motions.
 *
 * The Binder payload contains document consistency metadata and a motion token,
 * never document text. Hosts should publish cached results after parsing settles.
 */
public abstract class SoulKeysVimSemanticBridge extends Binder {
    public static final String EXTRA_KEY = "org.soulz3r.soulkeys.VIM_SEMANTIC_BRIDGE";
    private static final String DESCRIPTOR =
            "org.soulz3r.soulkeys.IVimSemanticMotionBridge";
    private static final int TRANSACTION_RESOLVE =
            IBinder.FIRST_CALL_TRANSACTION;
    private static final int MAX_MOTION_LENGTH = 8;

    public static final class Request {
        public final int documentLength;
        public final int selectionStart;
        public final int selectionEnd;
        public final int point;
        public final int count;
        public final long documentFingerprint;
        public final String motion;

        private Request(int length, int start, int end, int count,
                long fingerprint, String motion) {
            this.documentLength = length;
            this.selectionStart = start;
            this.selectionEnd = end;
            this.point = end;
            this.count = count;
            this.documentFingerprint = fingerprint;
            this.motion = motion;
        }
    }

    public SoulKeysVimSemanticBridge() {
        attachInterface(null, DESCRIPTOR);
    }

    /** Implementations must be fast, deterministic and must not mutate the editor. */
    protected abstract SoulKeysVimMotion.Move resolveMotion(Request request);

    /** Stable key for publishing one result per motion/count pair. */
    public static String cacheKey(String motion, int count) {
        return motion + "#" + count;
    }

    /**
     * Cached implementation for editors that resolve structural motions during
     * their normal layout/parse pass and publish immutable results afterwards.
     */
    public static final class Cached extends SoulKeysVimSemanticBridge {
        private static final class State {
            final int length;
            final int selectionStart;
            final int selectionEnd;
            final long fingerprint;
            final Map<String, SoulKeysVimMotion.Move> results;

            State(int length, int selectionStart, int selectionEnd, long fingerprint,
                    Map<String, SoulKeysVimMotion.Move> results) {
                this.length = length;
                this.selectionStart = selectionStart;
                this.selectionEnd = selectionEnd;
                this.fingerprint = fingerprint;
                this.results = results;
            }
        }

        private volatile State current;

        public void publish(int documentLength, int selectionStart, int selectionEnd,
                long fingerprint, Map<String, SoulKeysVimMotion.Move> results) {
            if (documentLength < 0 || documentLength > 1024 * 1024
                    || selectionStart < 0 || selectionStart > documentLength
                    || selectionEnd < 0 || selectionEnd > documentLength
                    || results == null || results.size() > 256) {
                throw new IllegalArgumentException("Invalid semantic motion cache");
            }
            HashMap<String, SoulKeysVimMotion.Move> copy =
                    new HashMap<String, SoulKeysVimMotion.Move>();
            for (Map.Entry<String, SoulKeysVimMotion.Move> entry : results.entrySet()) {
                String key = entry.getKey();
                SoulKeysVimMotion.Move move = entry.getValue();
                if (key == null || key.length() > 32 || move == null
                        || !move.supported
                        || (move.found && (move.target < 0 || move.target > documentLength))) {
                    throw new IllegalArgumentException("Invalid cached semantic motion result");
                }
                copy.put(key, move);
            }
            current = new State(documentLength, selectionStart, selectionEnd,
                    fingerprint, Collections.unmodifiableMap(copy));
        }

        public void clear() {
            current = null;
        }

        @Override
        protected SoulKeysVimMotion.Move resolveMotion(Request request) {
            State state = current;
            if (state == null || state.length != request.documentLength
                    || state.selectionStart != request.selectionStart
                    || state.selectionEnd != request.selectionEnd
                    || state.fingerprint != request.documentFingerprint) return null;
            return state.results.get(cacheKey(request.motion, request.count));
        }
    }

    @Override
    protected final boolean onTransact(int code, Parcel data, Parcel reply, int flags)
            throws RemoteException {
        if (code == INTERFACE_TRANSACTION) {
            reply.writeString(DESCRIPTOR);
            return true;
        }
        if (code != TRANSACTION_RESOLVE) return super.onTransact(code, data, reply, flags);
        data.enforceInterface(DESCRIPTOR);
        int length = data.readInt();
        int start = data.readInt();
        int end = data.readInt();
        long fingerprint = data.readLong();
        int count = data.readInt();
        String motion = data.readString();
        SoulKeysVimMotion.Move move = null;
        if (length >= 0 && length <= 1024 * 1024
                && start >= 0 && start <= length && end >= 0 && end <= length
                && count >= 1 && count <= 10000
                && motion != null && !motion.isEmpty()
                && motion.length() <= MAX_MOTION_LENGTH
                && SoulKeysVimMotionRegistry.requiresSemanticProvider(motion)) {
            try {
                move = resolveMotion(new Request(
                        length, start, end, count, fingerprint, motion));
            } catch (RuntimeException ignored) {
                move = null;
            }
            if (move != null && move.found
                    && (move.target < 0 || move.target > length)) move = null;
        }
        boolean supported = move != null && move.supported;
        boolean found = supported && move.found;
        reply.writeNoException();
        reply.writeInt(supported ? 1 : 0);
        reply.writeInt(found ? 1 : 0);
        reply.writeInt(found ? move.target : end);
        reply.writeInt(found && move.inclusive ? 1 : 0);
        reply.writeInt(found && move.linewise ? 1 : 0);
        return true;
    }

    public static SoulKeysVimMotion.Move query(IBinder binder,
            SoulKeysVimEditor.Snapshot snapshot, String motion, int count) {
        int point = snapshot == null ? 0 : snapshot.point();
        if (binder == null || !SoulKeysVimEditor.isValid(snapshot)
                || snapshot.text.length() > 1024 * 1024
                || motion == null || motion.isEmpty()
                || motion.length() > MAX_MOTION_LENGTH
                || count < 1 || count > 10000
                || !SoulKeysVimMotionRegistry.requiresSemanticProvider(motion)) {
            return SoulKeysVimMotion.unsupportedMove(point, -1);
        }
        Parcel request = Parcel.obtain();
        Parcel response = Parcel.obtain();
        try {
            request.writeInterfaceToken(DESCRIPTOR);
            request.writeInt(snapshot.text.length());
            request.writeInt(snapshot.selectionStart);
            request.writeInt(snapshot.selectionEnd);
            request.writeLong(SoulKeysVimViewport.fingerprint(snapshot.text));
            request.writeInt(count);
            request.writeString(motion);
            if (!binder.transact(TRANSACTION_RESOLVE, request, response, 0)) {
                return SoulKeysVimMotion.unsupportedMove(point, -1);
            }
            response.readException();
            boolean supported = response.readInt() != 0;
            boolean found = response.readInt() != 0;
            int target = response.readInt();
            boolean inclusive = response.readInt() != 0;
            boolean linewise = response.readInt() != 0;
            if (!supported) return SoulKeysVimMotion.unsupportedMove(point, -1);
            if (!found) return SoulKeysVimMotion.notFoundMove(point, -1);
            if (target < 0 || target > snapshot.text.length()
                    || !SoulKeysVimMotion.isGraphemeBoundary(snapshot.text, target)) {
                return SoulKeysVimMotion.unsupportedMove(point, -1);
            }
            return SoulKeysVimMotion.supportedMove(
                    target, -1, inclusive, linewise);
        } catch (RuntimeException error) {
            return SoulKeysVimMotion.unsupportedMove(point, -1);
        } catch (RemoteException error) {
            return SoulKeysVimMotion.unsupportedMove(point, -1);
        } finally {
            request.recycle();
            response.recycle();
        }
    }
}
