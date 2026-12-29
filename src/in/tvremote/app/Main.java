package in.tvremote.app;
import android.app.Activity; import android.content.*; import android.net.nsd.*; import android.os.*; import android.speech.RecognizerIntent; import android.view.*; import android.webkit.*;
import in.tvremote.core.*; import java.net.URLEncoder; import java.util.*; import java.util.concurrent.*; import org.json.*;
public class Main extends Activity {
  private WebView w; private SharedPreferences p; private volatile Identity id; private volatile boolean front; private Pairing pairing;
  private final Handler ui=new Handler(Looper.getMainLooper()); private final ExecutorService keys=Executors.newSingleThreadExecutor(),slow=Executors.newSingleThreadExecutor(),net=Executors.newSingleThreadExecutor(),list=Executors.newSingleThreadExecutor();
  private final Tv tv=new Tv(new Tv.Listener(){public void changed(){push();}public void typing(String s){js("typing("+JSONObject.quote(s)+")");}}); private Thread link; private volatile String err=""; private NsdManager nsd; private NsdManager.DiscoveryListener disc; private String pending; private boolean loaded; private android.net.wifi.WifiManager.MulticastLock ear; private volatile long scanned; private volatile boolean scanning;
  static final Map<String,Integer> K=new HashMap<>();
  static{String[] n={"POWER","HOME","BACK","DPAD_UP","DPAD_DOWN","DPAD_LEFT","DPAD_RIGHT","DPAD_CENTER","VOLUME_UP","VOLUME_DOWN","VOLUME_MUTE","MEDIA_PLAY_PAUSE","MEDIA_REWIND","MEDIA_FAST_FORWARD","DEL","ENTER","TV_INPUT","CHANNEL_UP","CHANNEL_DOWN","MENU","INFO","APP_SWITCH","CAPTIONS"};
    int[] c={26,3,4,19,20,21,22,23,24,25,164,85,89,90,67,66,178,166,167,82,165,187,175};for(int i=0;i<n.length;i++)K.put(n[i],c[i]);for(int i=0;i<10;i++)K.put(""+i,7+i);}
  protected void onCreate(Bundle b){super.onCreate(b);p=getSharedPreferences("tv",0);w=new WebView(this);w.setBackgroundColor(0xff25241f);w.setOverScrollMode(View.OVER_SCROLL_NEVER);
    WebSettings s=w.getSettings();s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);s.setAllowFileAccess(true);s.setAllowContentAccess(false);s.setBlockNetworkLoads(true);s.setTextZoom(100);
    w.setWebViewClient(new WebViewClient(){public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){return true;}public void onPageFinished(WebView v,String u){loaded=true;push();go();}});
    w.addJavascriptInterface(new Js(),"Native");w.loadUrl("file:///android_asset/index.html");setContentView(w);nsd=(NsdManager)getSystemService(NSD_SERVICE);Update.failed=r->js("updateFailed("+JSONObject.quote(r)+")");take(getIntent());}
  protected void onNewIntent(Intent i){super.onNewIntent(i);take(i);go();}
  private void take(Intent i){pending=i==null?null:i.getStringExtra("go");}
  private void go(){if(!loaded||pending==null)return;js("shortcut("+JSONObject.quote(pending)+")");pending=null;}
  protected void onStart(){super.onStart();front=true;find();
    // Only linked while visible: a linked phone hides the TV's own on-screen keyboard.
    link=new Thread(this::loop);link.start();}
  protected void onStop(){super.onStop();front=false;link.interrupt();tv.close();stopFind();}
  protected void onDestroy(){super.onDestroy();keys.shutdownNow();slow.shutdownNow();net.shutdownNow();list.shutdownNow();if(pairing!=null)pairing.close();w.destroy();}
  private Identity me()throws Exception{synchronized(this){if(id==null)id=Identity.load(getFilesDir());return id;}}
  private void loop(){Thread me=Thread.currentThread();while(front&&link==me){String h=p.getString("host",null),pin=p.getString("pin",null);
      if(h!=null&&pin!=null)try{err="";tv.run(me(),h,pin);}catch(javax.net.ssl.SSLException e){err="pair";}catch(Exception e){err="off";if(System.currentTimeMillis()-scanned>20000)scan();}
      push();try{Thread.sleep(1200);}catch(InterruptedException e){return;}}}
  private void push(){try{js("onTv("+new JSONObject().put("up",tv.up).put("on",tv.on).put("app",tv.app).put("vol",tv.vol).put("muted",tv.muted).put("paired",p.getString("pin",null)!=null).put("err",err).put("host",p.getString("host","")).put("name",p.getString("name",""))+")");}catch(JSONException e){}}
  private void js(final String c){ui.post(()->{if(loaded)w.evaluateJavascript(c.replace("\u2028"," ").replace("\u2029"," "),null);});}
  // Two ways at once: listen for the TV's announcement, and knock on each address of this Wi-Fi.
  private void scan(){if(scanning||!front)return;scanning=true;scanned=System.currentTimeMillis();new Thread(()->{try{String pin=p.getString("pin",null);
      Scan.run(me(),(h,n,fp)->{if(fp.equals(pin)&&!tv.up)p.edit().putString("host",h).apply();js("found("+JSONObject.quote(n)+","+JSONObject.quote(h)+")");});}catch(Exception e){}finally{scanning=false;js("scanned()");}}).start();}
  private void resolve(NsdServiceInfo i,int tries){try{nsd.resolveService(i,new NsdManager.ResolveListener(){
      public void onResolveFailed(NsdServiceInfo s,int e){if(tries<6&&front)ui.postDelayed(()->resolve(i,tries+1),400);}
      public void onServiceResolved(NsdServiceInfo s){if(s.getHost()==null)return;String h=s.getHost().getHostAddress(),n=s.getServiceName();if(h.indexOf(':')>=0)return;
        // The TV's address can change; follow it by name. The pinned certificate still has to match.
        if(h.equals(p.getString("host",null)))p.edit().putString("name",n).apply();else if(n.equals(p.getString("name",null)))p.edit().putString("host",h).apply();
        js("found("+JSONObject.quote(n)+","+JSONObject.quote(h)+",1)");}});}catch(Exception e){}}
  private void find(){if(ear==null){ear=((android.net.wifi.WifiManager)getApplicationContext().getSystemService(WIFI_SERVICE)).createMulticastLock("tv");ear.setReferenceCounted(false);}
    try{ear.acquire();}catch(Exception e){}
    if(p.getString("pin",null)==null)scan();if(disc!=null)return;disc=new NsdManager.DiscoveryListener(){
      public void onStartDiscoveryFailed(String t,int e){disc=null;}public void onStopDiscoveryFailed(String t,int e){}public void onDiscoveryStarted(String t){}public void onDiscoveryStopped(String t){}public void onServiceLost(NsdServiceInfo i){}
      public void onServiceFound(NsdServiceInfo i){ui.post(()->resolve(i,0));}};
    try{nsd.discoverServices("_androidtvremote2._tcp",NsdManager.PROTOCOL_DNS_SD,disc);}catch(Exception e){disc=null;}}
  private void stopFind(){if(disc!=null)try{nsd.stopServiceDiscovery(disc);}catch(Exception e){}disc=null;if(ear!=null)try{ear.release();}catch(Exception e){}}
  public boolean dispatchKeyEvent(KeyEvent e){int c=e.getKeyCode();if(c==24||c==25){if(e.getAction()==0)keys.execute(()->{try{tv.key(c);}catch(Exception x){}});return true;}return super.dispatchKeyEvent(e);}
  public void onBackPressed(){w.evaluateJavascript("back()",r->{if(!"true".equals(r))moveTaskToBack(true);});}
  private String sh(String c)throws Exception{String h=p.getString("host",null);if(h==null)throw new Exception("offline");return Adb.shell(me(),h,c,()->js("allow()"));}
  private String run(JSONObject b)throws Exception{switch(b.getString("do")){
    case "key":{Integer k=K.get(b.getString("v"));if(k==null)throw new Exception("key");tv.key(k);return "";}
    case "type":tv.type(b.optInt("del"),b.getString("v"));return "";
    case "text":tv.text(b.getString("v"));return "";
    case "search":tv.link("https://www.youtube.com/results?search_query="+URLEncoder.encode(b.getString("v"),"UTF-8"));return "";
    case "settings":try{return sh("am start -a android.settings.SETTINGS");}catch(Adb.Off e){tv.launch("com.android.tv.settings");return "";}
    case "app":{String a=b.getString("v");if(!a.matches("[A-Za-z0-9_]+(\\.[A-Za-z0-9_]+)+"))throw new Exception("app");
      String r;try{r=sh("monkey -p "+a+" -c android.intent.category.LEANBACK_LAUNCHER 1 2>&1");}catch(Adb.Off e){tv.launch(a);return "";}if(r.contains("No activities"))throw new Exception("missing");return "";}
    case "channels":return channels(b.getString("v").equals("saved"));
    case "logo":return logo(b.getString("v"));
    case "channel":{String id=b.getString("v"),h=p.getString("host",null);if(h==null)throw new Exception("offline");String c=Jtv.play(id,b.optString("name"),b.optString("tab"),b.optString("fav"));wake(h);
      String no=Jtv.check(h,id);if(!no.isEmpty())throw new Exception(no);if(sh(c).contains("Error"))throw new Exception("player");return "";}
    case "last":{String h=p.getString("host",null);if(h==null)throw new Exception("offline");wake(h);if(sh(Jtv.LAST).contains("Error"))throw new Exception("noplayer");return "";}
    case "now":return sh(Jtv.NOW);
    case "apps":{JSONArray o=new JSONArray();for(String l:new TreeSet<>(Arrays.asList(sh("cmd package query-activities --brief -a android.intent.action.MAIN -c android.intent.category.LEANBACK_LAUNCHER | grep /").split("\\s+"))))if(l.contains("/"))o.put(l.substring(0,l.indexOf('/')));return o.toString();}
    case "fast":return sh("a=$(grep MemAvailable /proc/meminfo | tr -dc 0-9); am kill-all; sleep 3; b=$(grep MemAvailable /proc/meminfo | tr -dc 0-9); echo $((a/1024)) $((b/1024))");
    case "adfree":{String v=b.getString("v");return AdFree.last(sh(v.equals("on")?AdFree.ON:v.equals("off")?AdFree.OFF:AdFree.GET));}
    case "detox":{String v=b.getString("v");return sh(v.equals("get")?Detox.GET:v.equals("undo")?Detox.OFF:Detox.on(v));}
    case "sleep":{int m=b.getInt("v");if(m<0||m>300)throw new Exception("min");sh("pkill -9 -f 'tvremote_slee[p]'; true");
      return m==0?"":sh("setsid sh -c 'sleep "+m*60+"; input keyevent 223; : tvremote_sleep' >/dev/null 2>&1 </dev/null & sleep 1");}
    case "restart":return sh("setsid sh -c 'sleep 2; reboot' >/dev/null 2>&1 </dev/null & sleep 1");
    // "auto" looks at most once in 6 hours; the button always looks. Returns the new version, or nothing.
    case "check":{long now=System.currentTimeMillis(),d=now-p.getLong("checked",0);String v=p.getString("newest","0");if(!b.getString("v").equals("auto")||d<0||d>21600000L){v=Release.latest();p.edit().putLong("checked",now).putString("newest",v).apply();}return Release.newer(v,mine())?v:"";}
    case "update":Update.install(this,p.getString("newest",""),n->js("updateAt("+n+")"));return "";
    case "pair":{String h=b.getString("v");if(!h.matches("\\d{1,3}(\\.\\d{1,3}){3}"))throw new Exception("ip");if(pairing!=null)pairing.close();pairing=new Pairing(me(),h);p.edit().putString("phost",h).putString("pname",b.optString("name")).apply();return "";}
    case "code":{if(pairing==null)throw new Exception("offline");String pin=pairing.finish(b.getString("v"));pairing=null;p.edit().putString("pin",pin).putString("host",p.getString("phost","")).putString("name",p.getString("pname","")).apply();return "";}
    default:throw new Exception("unknown");}}
  /** Starts JioTV Go on the TV when its server is not running, and waits for it. */
  private void wake(String h)throws Exception{if(Jtv.up(h))return;js("waking()");if(sh("monkey -p "+Jtv.APP+" -c android.intent.category.LEANBACK_LAUNCHER 1 2>&1").contains("No activities"))throw new Exception("missing");
    for(int i=0;!Jtv.up(h);i++){if(i==40)throw new Exception("jtvslow");Thread.sleep(1000);}Thread.sleep(1500);}
  // Channels as [id,name,category,logo,language]. Paid ones are listed only when Jio opens one of them for this login. The last good list is kept, so it opens at once even while the TV is busy.
  private String channels(boolean saved)throws Exception{java.io.File f=new java.io.File(getFilesDir(),"channels.json");if(saved)return f.exists()?new String(read(f),"UTF-8"):"";
    String h=p.getString("host",null);if(h==null)throw new Exception("offline");Jtv.Reply r=Jtv.get(h,"/channels");if(r.code!=200)throw new Exception("jtvno");
    JSONArray a=new JSONObject(new String(r.body,"UTF-8")).getJSONArray("result"),o=new JSONArray();boolean paid=false;for(int i=0;i<a.length();i++){JSONObject c=a.getJSONObject(i);if(c.optBoolean("requiresSubscription")&&c.optString("channel_id").matches("\\d{1,7}")){String no=Jtv.check(h,c.getString("channel_id"));paid=no.isEmpty();if(paid||no.equals("plan"))break;}}
    for(int i=0;i<a.length();i++){JSONObject c=a.getJSONObject(i);String n=c.optString("channel_name").trim(),id=c.optString("channel_id");if((paid||!c.optBoolean("requiresSubscription"))&&id.matches("\\d{1,7}")&&!n.toLowerCase(Locale.ROOT).matches("test.*|fast test"))o.put(new JSONArray().put(id).put(n).put(c.optInt("channelCategoryId")).put(c.optString("logoUrl")).put(c.optInt("channelLanguageId")));}
    if(o.length()==0)throw new Exception("jtvno");save(f,o.toString().getBytes("UTF-8"));return o.toString();}
  private String logo(String n)throws Exception{if(!n.matches("[A-Za-z0-9_][A-Za-z0-9_ .()&+-]*\\.(png|jpg|jpeg|webp)"))throw new Exception("logo");java.io.File d=new java.io.File(getCacheDir(),"logos"),f=new java.io.File(d,n);d.mkdirs();
    if(!f.exists()){String h=p.getString("host",null);if(h==null)throw new Exception("offline");Jtv.Reply r=Jtv.get(h,"/jtvimage/"+n.replace(" ","%20").replace("&","%26"));if(r.code!=200||r.body.length<100)throw new Exception("logo");save(f,r.body);}
    return android.util.Base64.encodeToString(read(f),android.util.Base64.NO_WRAP);}
  private static byte[] read(java.io.File f)throws java.io.IOException{return java.nio.file.Files.readAllBytes(f.toPath());}
  private static void save(java.io.File f,byte[] b)throws java.io.IOException{java.io.File t=new java.io.File(f.getPath()+".new");java.nio.file.Files.write(t.toPath(),b);if(!t.renameTo(f))throw new java.io.IOException("save");}
  private String mine(){try{return getPackageManager().getPackageInfo(getPackageName(),0).versionName;}catch(android.content.pm.PackageManager.NameNotFoundException e){return "0";}}
  private final class Js{
    @JavascriptInterface public void send(final int n,String j){final JSONObject b;try{b=new JSONObject(j);}catch(JSONException e){return;}String d=b.optString("do");
      (d.equals("key")||d.equals("type")||d.equals("text")||d.equals("search")?keys:d.equals("check")||d.equals("update")?net:d.equals("channels")||d.equals("logo")?list:slow).execute(()->{boolean ok=true;String r;try{r=run(b);}catch(IllegalArgumentException e){ok=false;r="code";}catch(Exception e){ok=false;r=""+e.getMessage();}js("done("+n+","+ok+","+JSONObject.quote(r==null?"":r)+")");});}
    @JavascriptInterface public void tick(){ui.post(()->w.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY,HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING));}
    @JavascriptInterface public void kbd(final boolean show){ui.post(()->{android.view.inputmethod.InputMethodManager m=(android.view.inputmethod.InputMethodManager)getSystemService(INPUT_METHOD_SERVICE);if(show){w.requestFocus();m.showSoftInput(w,0);}else m.hideSoftInputFromWindow(w.getWindowToken(),0);});}
    @JavascriptInterface public void look(){ui.post(()->{stopFind();find();scan();});}
    @JavascriptInterface public String version(){return mine();}
    @JavascriptInterface public String seenVersion(){return p.getString("seen","");}
    @JavascriptInterface public void seen(String v){p.edit().putString("seen",v).apply();}
    @JavascriptInterface public String lang(){return p.getString("lang","");}
    @JavascriptInterface public void setLang(String l){p.edit().putString("lang",l).apply();}
    @JavascriptInterface public void mic(final String ask){ui.post(()->{try{startActivityForResult(new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM).putExtra(RecognizerIntent.EXTRA_LANGUAGE,lang().equals("en")?"en-IN":"hi-IN").putExtra(RecognizerIntent.EXTRA_PROMPT,ask),7);}catch(ActivityNotFoundException e){js("noVoice()");}});}
  }
  protected void onActivityResult(int q,int r,Intent d){if(q!=7)return;ArrayList<String> x=d==null?null:d.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);js("heard("+(r==RESULT_OK&&x!=null&&!x.isEmpty()?new JSONArray(x.subList(0,Math.min(5,x.size()))).toString():"null")+")");}
}
