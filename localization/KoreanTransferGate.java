package dev.nxnative.android;

import android.content.Context;
import java.io.*;
import java.nio.channels.*;

/** Coordinates launcher/build entry points with a transfer, across processes. */
public final class KoreanTransferGate implements AutoCloseable {
    private final RandomAccessFile file;
    private final FileLock lock;
    private KoreanTransferGate(RandomAccessFile file,FileLock lock){this.file=file;this.lock=lock;}
    static KoreanTransferGate acquire(Context context) throws IOException {
        RandomAccessFile file=new RandomAccessFile(new File(context.getFilesDir(),"ko-transfer.lock"),"rw");
        try {
            FileLock lock=file.getChannel().tryLock();
            if(lock==null){file.close();return null;}
            return new KoreanTransferGate(file,lock);
        }catch(OverlappingFileLockException e){file.close();return null;}
        catch(IOException|RuntimeException e){file.close();throw e;}
    }
    public static boolean busy(Context context){
        try(KoreanTransferGate gate=acquire(context)){return gate==null;}
        catch(IOException|RuntimeException e){return true;}
    }
    @Override public void close() throws IOException {try{lock.release();}finally{file.close();}}
}
