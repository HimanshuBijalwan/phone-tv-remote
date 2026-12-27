package in.tvremote.player;
import android.os.*; import in.tvremote.core.Jtv; import java.util.*; import java.util.concurrent.*; import org.json.*;
/** What is on now and next, asked from the JioTV Go server on this TV. */
final class Guide {
  static final class Show{final String now,next;final long from,to;Show(String n,long f,long t,String x){now=n;from=f;to=t;next=x;}}
  interface Got{void got(String id,Show s);}
  private static final Show NONE=new Show("",0,0,"");
  private final Handler ui=new Handler(Looper.getMainLooper()); private final Map<String,Show> have=new HashMap<>(); private final Set<String> asked=new HashSet<>(); private final ThreadPoolExecutor work=new ThreadPoolExecutor(1,1,0,TimeUnit.SECONDS,new LinkedBlockingQueue<>());
  /** Known already, or null. */
  Show peek(String id){Show s=have.get(id);return s!=null&&System.currentTimeMillis()<s.to?s:null;}
  void ask(String id,String name,Got g){Show s=peek(id);if(s!=null){g.got(id,s);return;}if(!asked.add(id))return;
    work.execute(()->{Show r;try{r=read(Jtv.get("127.0.0.1","/epg/"+id+"/0").body,name,System.currentTimeMillis());}catch(Exception e){r=NONE;}
      // Nothing found is asked again after five minutes.
      Show k=r.to==0?new Show("",0,System.currentTimeMillis()+300000,""):r;ui.post(()->{asked.remove(id);have.put(id,k);g.got(id,k);});});}
  /** Rows scrolled past are not worth asking about. */
  void drop(){work.getQueue().clear();asked.clear();}
  void end(){work.shutdownNow();ui.removeCallbacksAndMessages(null);}
  static Show read(byte[] b,String name,long now)throws Exception{JSONArray a=new JSONObject(new String(b,"UTF-8")).getJSONArray("epg");for(int i=0;i<a.length();i++){JSONObject e=a.getJSONObject(i);long f=e.optLong("startEpoch"),t=e.optLong("endEpoch");if(f<=now&&now<t){
      String n=e.optString("showname").trim(),x=i+1<a.length()?a.getJSONObject(i+1).optString("showname").trim():"";if(n.equalsIgnoreCase(name))n="";return new Show(n,f,t,n.isEmpty()||x.equalsIgnoreCase(name)?"":x);}}return NONE;}
}
