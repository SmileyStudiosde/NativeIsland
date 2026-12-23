package de.nativeisland.diag;

import android.os.SharedMemory;
import android.system.OsConstants;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/** Single launcher writer. The SystemUI mapping is read-only. Never spin on a UI thread. */
final class FlightFrames implements AutoCloseable {
    private static final int SIZE=128;
    private static final VarHandle WORD=MethodHandles.byteBufferViewVarHandle(int[].class,ByteOrder.nativeOrder());
    private final SharedMemory file;
    private final ByteBuffer page;
    private final float[] sample=new float[17];
    private int sequence;
    private FlightFrames(SharedMemory memory,ByteBuffer buffer) {
        file=memory;
        page=buffer.order(ByteOrder.nativeOrder());
    }
    static FlightFrames writer() {
        SharedMemory file=null;
        ByteBuffer map=null;
        try {
            file=SharedMemory.create("NativeIslandGeometry",SIZE);
            map=file.mapReadWrite();
            if (!file.setProtect(OsConstants.PROT_READ)) throw new IllegalStateException();
            return new FlightFrames(file,map);
        } catch(Exception e) {
            if (map!=null) SharedMemory.unmap(map);
            if (file!=null) file.close();
            return null;
        }
    }
    static FlightFrames reader(SharedMemory memory) {
        if (memory==null) return null;
        try (memory) {
            if (memory.getSize()!=SIZE) return null;
            return new FlightFrames(null,memory.mapReadOnly());
        } catch(Exception e) { return null; }
    }
    SharedMemory handle() { return file; }
    void publish(int serial,Geometry g) {
        WORD.setVolatile(page,0,++sequence);
        VarHandle.storeStoreFence();
        page.putInt(4,serial);
        page.putFloat(8,g.rect.left).putFloat(12,g.rect.top).putFloat(16,g.rect.right).putFloat(20,g.rect.bottom);
        page.putFloat(24,g.head.left).putFloat(28,g.head.top).putFloat(32,g.head.right).putFloat(36,g.head.bottom);
        page.putFloat(40,g.radius).putFloat(44,g.tail).putFloat(48,g.pull).putFloat(52,g.content);
        page.putFloat(56,g.wave).putFloat(60,g.backing).putFloat(64,g.progress).putFloat(68,g.alpha).putFloat(72,g.diameter);
        WORD.setVolatile(page,0,++sequence);
    }
    boolean read(int serial,Geometry out,float dp) {
        int n=(int)WORD.getVolatile(page,0);
        if (n==0 || (n&1)!=0 || page.getInt(4)!=serial) return false;
        float[] f=sample;
        for(int i=0;i<f.length;i++) {
            f[i]=page.getFloat(8+4*i);
            if (!Float.isFinite(f[i]) || Math.abs(f[i])>32000) return false;
        }
        VarHandle.loadLoadFence();
        if (n!=(int)WORD.getVolatile(page,0) || f[0]>=f[2] || f[1]>=f[3] || f[9]<0 ||
            f[9]>0 && (f[4]>=f[6] || f[5]>=f[7]) || f[14]<0 || f[14]>1) return false;
        out.rect.set(f[0],f[1],f[2],f[3]);
        out.head.set(f[4],f[5],f[6],f[7]);
        out.radius=f[8]; out.tail=f[9]; out.pull=f[10]; out.content=f[11];
        out.wave=f[12]; out.backing=f[13]; out.progress=f[14]; out.alpha=f[15]; out.diameter=f[16]; out.density=dp;
        return true;
    }
    @Override public void close() {
        try { SharedMemory.unmap(page); } finally { if (file!=null) file.close(); }
    }
}
