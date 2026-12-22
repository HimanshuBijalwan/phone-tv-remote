package in.tvremote.core;
import java.io.*; import java.nio.charset.StandardCharsets; import java.util.*;
/** The small part of protobuf the TV protocol needs. */
public final class Pb {
  private final ByteArrayOutputStream o=new ByteArrayOutputStream();
  static void varint(ByteArrayOutputStream o,long v){while((v&~0x7fL)!=0){o.write((int)(v&0x7f)|0x80);v>>>=7;}o.write((int)v);}
  public Pb num(int f,long v){varint(o,f<<3);varint(o,v);return this;}
  public Pb raw(int f,byte[] b){varint(o,f<<3|2);varint(o,b.length);o.write(b,0,b.length);return this;}
  public Pb str(int f,String s){return raw(f,s.getBytes(StandardCharsets.UTF_8));}
  public Pb msg(int f,Pb m){return raw(f,m.bytes());}
  public byte[] bytes(){return o.toByteArray();}
  public byte[] framed(){ByteArrayOutputStream r=new ByteArrayOutputStream();byte[] b=bytes();varint(r,b.length);r.write(b,0,b.length);return r.toByteArray();}
  public static byte[] readFrame(InputStream in)throws IOException{
    int len=0,sh=0;while(true){int c=in.read();if(c<0)throw new EOFException("closed");len|=(c&0x7f)<<sh;if((c&0x80)==0)break;sh+=7;if(sh>21)throw new IOException("bad frame");}
    byte[] b=new byte[len];new DataInputStream(in).readFully(b);return b;}
  /** field number -> last value (Long or byte[]) */
  public static Map<Integer,Object> parse(byte[] b)throws IOException{
    Map<Integer,Object> m=new HashMap<>();int[] p={0};
    while(p[0]<b.length){long k=rd(b,p);int f=(int)(k>>>3);switch((int)(k&7)){
      case 0:m.put(f,rd(b,p));break;
      case 2:{int n=(int)rd(b,p);if(n<0||n>b.length-p[0])throw new IOException("bad length");m.put(f,Arrays.copyOfRange(b,p[0],p[0]+n));p[0]+=n;break;}
      case 5:p[0]+=4;break;case 1:p[0]+=8;break;default:throw new IOException("bad field");}}
    return m;}
  private static long rd(byte[] b,int[] p)throws IOException{long v=0;int s=0;while(true){if(p[0]>=b.length||s>63)throw new IOException("bad varint");int c=b[p[0]++];v|=(long)(c&0x7f)<<s;if((c&0x80)==0)return v;s+=7;}}
  public static Map<Integer,Object> sub(Map<Integer,Object> m,int f)throws IOException{Object x=m.get(f);return x instanceof byte[]?parse((byte[])x):new HashMap<Integer,Object>();}
  public static long n(Map<Integer,Object> m,int f){Object x=m.get(f);return x instanceof Long?(Long)x:0;}
  public static String s(Map<Integer,Object> m,int f){Object x=m.get(f);return x instanceof byte[]?new String((byte[])x,StandardCharsets.UTF_8):"";}
}
