package il.morin.keyboard;

import java.io.*;
import java.security.MessageDigest;


/** Copy and verify public model bytes before promotion into the app's private storage. */
public final class ModelVerifier {
    private ModelVerifier(){}
    public interface Cancellation {boolean cancelled();}
    public static void copy(InputStream in,OutputStream out,long expectedBytes,String expectedHash,Cancellation cancelled)throws Exception{
        if(expectedBytes<4)throw new IOException("Invalid model length");
        byte[] magic=new byte[4];new DataInputStream(in).readFully(magic);
        if(magic[0]!='G'||magic[1]!='G'||magic[2]!='U'||magic[3]!='F')throw new IOException("Not GGUF");
        MessageDigest digest=MessageDigest.getInstance("SHA-256");
        digest.update(magic);out.write(magic);long bytes=4;
        byte[] buffer=new byte[1024*1024];
        for(int n;(n=in.read(buffer))!=-1;){
            if(cancelled!=null&&cancelled.cancelled())throw new InterruptedIOException("Cancelled");
            if(n==0)continue;
            bytes+=n;if(bytes>expectedBytes)throw new IOException("Model exceeds expected length");
            digest.update(buffer,0,n);out.write(buffer,0,n);
        }
        if(bytes!=expectedBytes)throw new IOException("Incomplete model");
        StringBuilder hex=new StringBuilder();for(byte b:digest.digest())hex.append(String.format(java.util.Locale.ROOT,"%02x",b&255));
        if(!hex.toString().equalsIgnoreCase(expectedHash))throw new IOException("Model hash mismatch");
    }
}
