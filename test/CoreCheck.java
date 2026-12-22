import in.tvremote.core.*;
import java.io.*; import java.nio.file.*; import java.util.*;
/** Compares our messages with bytes from a known good client, and checks the generated certificate. */
public class CoreCheck {
  static void eq(String what,Object want,Object got){if(!want.equals(got))throw new AssertionError(what+": wanted "+want+", got "+got);System.out.println("ok  "+what);}
  static String hex(byte[] b){StringBuilder s=new StringBuilder();for(byte x:b)s.append(String.format("%02x",x));return s.toString();}
  public static void main(String[] a)throws Exception{
    eq("volume up key","06520408181003",hex(Tv.keyMsg(24).framed()));
    eq("Hindi text","28aa0125080310091a1f0801121b080910091a15e0a4a8e0a4aee0a4b8e0a58de0a4a4e0a587207476",hex(Tv.textMsg("नमस्ते tv",3,9).framed()));
    eq("frame round trip",24L,Pb.n(Pb.sub(Pb.parse(Pb.readFrame(new ByteArrayInputStream(Tv.keyMsg(24).framed()))),10),1));
    eq("letter key",29,Tv.code('a'));eq("digit key",16,Tv.code('9'));eq("capital goes as text",0,Tv.code('A'));
    try{Pb.parse(new byte[]{0x52,0x7f,1});throw new AssertionError("bad length accepted");}catch(IOException e){System.out.println("ok  bad length rejected");}
    eq("1.10 is newer than 1.9",true,Release.newer("1.10","1.9"));eq("same is not newer",false,Release.newer("1.5","1.5"));eq("1.5.1 is newer than 1.5",true,Release.newer("1.5.1","1.5"));eq("old is not newer",false,Release.newer("1.4","1.5"));
    if(a.length>0){String v=Release.latest();System.out.println("latest on GitHub: "+v);ByteArrayOutputStream o=new ByteArrayOutputStream();int[] at={0};Release.download(v,o,x->at[0]=x);eq("download reached the end",100,at[0]);
      System.out.println("sha256 "+hex(java.security.MessageDigest.getInstance("SHA-256").digest(o.toByteArray())));}
    File d=Files.createTempDirectory("id").toFile();Identity i=Identity.load(d);i.cert.verify(i.cert.getPublicKey());i.cert.checkValidity();
    eq("identity is kept",i.cert,Identity.load(d).cert);
    eq("ADB public key size",524,Adb.pub((java.security.interfaces.RSAPublicKey)i.cert.getPublicKey()).length);
    for(File f:d.listFiles())f.delete();d.delete();}
}
