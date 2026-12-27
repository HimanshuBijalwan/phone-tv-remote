package in.tvremote.player;
import android.app.Activity; import android.content.*; import android.graphics.*; import android.os.*; import android.util.Log; import android.view.*; import android.widget.*;
import androidx.media3.common.*; import androidx.media3.exoplayer.*; import androidx.media3.exoplayer.trackselection.DefaultTrackSelector; import androidx.media3.exoplayer.source.DefaultMediaSourceFactory; import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy; import androidx.media3.datasource.HttpDataSource; import in.tvremote.core.Jtv; import in.tvremote.player.Chans.Ch; import java.io.*; import java.util.*; import org.json.*;
/** Plays one live channel from the JioTV Go server on this same TV. The phone starts it with a channel number; it never opens any other address.
 *  With a picture on: up and down change the channel, left goes back to the one before, right tells what is on, OK opens the list. */
public class Play extends Activity implements Player.Listener {
  static final String TAG="TvRemotePlayer",AT="http://127.0.0.1:5350/live/"; static final int TRIES=4;
  private final Handler ui=new Handler(Looper.getMainLooper()); private ExoPlayer x; private SurfaceView v; private TextView t; private FrameLayout box; private String id,name=""; private int bad; private long asked; private float shape=16f/9;
  private SharedPreferences p; private Chans cs; private final Guide guide=new Guide(); private LinearLayout card; private TextView line; private Panel panel; private String tab="",last="",cur=""; private Ch aim;
  protected void onCreate(Bundle b){super.onCreate(b);getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);p=getSharedPreferences("tv",0);tab=p.getString("tab","");cur=p.getString("cur","");last=p.getString("last","");
    box=new FrameLayout(this);box.setBackgroundColor(Color.BLACK);v=new SurfaceView(this);box.addView(v,new FrameLayout.LayoutParams(-1,-1,Gravity.CENTER));
    float d=getResources().getDisplayMetrics().density;card=new LinearLayout(this);card.setOrientation(LinearLayout.VERTICAL);card.setPadding((int)(20*d),(int)(12*d),(int)(20*d),(int)(12*d));card.setBackgroundColor(0xe825241f);
    t=text(24,0xffece5d6,true);line=text(17,0xffc9c1b0,false);line.setMaxLines(3);card.addView(t);card.addView(line);
    FrameLayout.LayoutParams q=new FrameLayout.LayoutParams(-2,-2,Gravity.BOTTOM|Gravity.START);q.setMargins((int)(48*d),0,(int)(48*d),(int)(36*d));box.addView(card,q);panel=new Panel(this,guide,c->{panel.close();tune(c.id,c.name,panel.tab());});box.addView(panel,new FrameLayout.LayoutParams((int)(400*d),-1,Gravity.START));setContentView(box);
    box.addOnLayoutChangeListener((w,l,a,r,o,l2,a2,r2,o2)->{if(r-l!=r2-l2||o-a!=o2-a2)fit();});load();take(getIntent());}
  private TextView text(int sp,int color,boolean bold){TextView x=new TextView(this);x.setTextSize(sp);x.setTextColor(color);if(bold)x.setTypeface(Typeface.DEFAULT_BOLD);return x;}
  /** The list kept from last time at once, then a fresh one. */
  private void load(){new Thread(()->{File f=new File(getFilesDir(),"channels.json");try{if(f.exists())use(new String(java.nio.file.Files.readAllBytes(f.toPath()),"UTF-8"));}catch(Exception e){Log.w(TAG,"saved list: "+e);}
      for(int i=0;i<3;i++)try{JSONArray a=new JSONObject(new String(Jtv.get("127.0.0.1","/channels").body,"UTF-8")).getJSONArray("result"),o=new JSONArray();boolean paid=false;
        for(int k=0;k<a.length();k++){JSONObject c=a.getJSONObject(k);if(c.optBoolean("requiresSubscription")&&c.optString("channel_id").matches("\\d{1,7}")){String no=Jtv.check("127.0.0.1",c.getString("channel_id"));paid=no.isEmpty();if(paid||no.equals("plan"))break;}}
        for(int k=0;k<a.length();k++){JSONObject c=a.getJSONObject(k);String n=c.optString("channel_name").trim(),x=c.optString("channel_id");if((paid||!c.optBoolean("requiresSubscription"))&&x.matches("\\d{1,7}")&&!n.toLowerCase(Locale.ROOT).matches("test.*|fast test"))o.put(new JSONArray().put(x).put(n).put(c.optInt("channelCategoryId")).put(c.optInt("channelLanguageId")));}
        if(o.length()==0)throw new IOException("empty");use(o.toString());File t=new File(f.getPath()+".new");java.nio.file.Files.write(t.toPath(),o.toString().getBytes("UTF-8"));t.renameTo(f);return;
      }catch(Exception e){Log.w(TAG,"list: "+e);SystemClock.sleep(5000);}}).start();}
  private void use(String j)throws Exception{JSONArray a=new JSONArray(j);List<Ch> l=new ArrayList<>();for(int i=0;i<a.length();i++){JSONArray c=a.getJSONArray(i);l.add(new Ch(c.getString(0),c.getString(1),c.getInt(2),c.getInt(3)));}
    ByteArrayOutputStream o=new ByteArrayOutputStream();try(InputStream in=getAssets().open("list.json")){byte[] b=new byte[4096];for(int n;(n=in.read(b))>0;)o.write(b,0,n);}JSONObject s=new JSONObject(o.toString("UTF-8"));
    Chans n=new Chans(l,strings(s.getJSONArray("hd")),strings(s.getJSONArray("top")));runOnUiThread(()->{n.favs(p.getString("fav",""));cs=n;Log.i(TAG,"list "+l.size());});}
  private static List<String> strings(JSONArray a)throws JSONException{List<String> o=new ArrayList<>();for(int i=0;i<a.length();i++)o.add(a.getString(i));return o;}
  protected void onNewIntent(Intent i){super.onNewIntent(i);setIntent(i);take(i);if(x!=null)open();}
  private void take(Intent i){String c=i.getStringExtra("id"),n=i.getStringExtra("name"),g=i.getStringExtra("tab"),f=i.getStringExtra("fav");
    if(f!=null&&f.matches("[\\d,]{0,200}")){f=Chans.join(f,p.getString("fav",""));p.edit().putString("fav",f).apply();if(cs!=null)cs.favs(f);}if(g!=null&&Chans.index(g)>=0)tab=g;aim=null;if(panel!=null)panel.close();
    if(i.getBooleanExtra("last",false)){c=before();n=p.getString("name"+c,"");}
    if(c==null||!c.matches("\\d{1,7}")){if(id==null)finish();return;}id=c;name=n==null?"":n.length()>60?n.substring(0,60):n;bad=0;}
  /** The channel to go back to. After one that failed that is the one still remembered as on; a player just started takes up where it was left. */
  private String before(){return id==null||!id.equals(cur)?cur:last;}
  private void tune(String i,String n,String g){aim=null;id=i;name=n;if(g!=null&&!g.isEmpty())tab=g;bad=0;open();}
  /** Channel up and down. While the button is pressed again and again only the name changes; the channel opens once it rests. */
  private void step(int n){if(cs==null||cs.empty())return;String from=aim==null?id:aim.id;tab=cs.home(tab,from);Ch c=cs.step(tab,from,n);if(c==null)return;aim=c;ui.removeCallbacks(go);ui.removeCallbacks(hide);t.setText(c.name);line.setVisibility(View.GONE);card.setVisibility(View.VISIBLE);program(c.id,c.name);ui.postDelayed(go,600);}
  private final Runnable go=()->{Ch c=aim;if(c==null||x==null)return;if(c.id.equals(id)&&x.getPlayerError()==null){aim=null;show(name,3500);}else tune(c.id,c.name,null);};
  private void back(){String b=before();if(!b.isEmpty()&&!b.equals(id))tune(b,p.getString("name"+b,""),null);else show(name,3500);}
  /** Adds what is on now under the channel's name, if that name is still the one on the screen. */
  private void program(String i,String n){guide.ask(i,n,(j,s)->{if(!j.equals(aim==null?id:aim.id)||x!=null&&x.getPlayerError()!=null)return;String o=s.now;if(!o.isEmpty()){java.text.DateFormat f=android.text.format.DateFormat.getTimeFormat(this);o+="\n"+f.format(new Date(s.from))+" - "+f.format(new Date(s.to))+(s.next.isEmpty()?"":"   "+getString(R.string.next)+" "+s.next);}
      if(p.getInt("hints",0)<6)o+=(o.isEmpty()?"":"\n")+getString(R.string.hint);line.setText(o);line.setVisibility(o.isEmpty()?View.GONE:View.VISIBLE);});}
  /** Remembers the channel once its picture is there, and leaves its name where the phone can read it. */
  private void on(){if(!id.equals(cur)){if(!cur.isEmpty())last=cur;cur=id;}SharedPreferences.Editor e=p.edit();for(String k:p.getAll().keySet())if(k.startsWith("name"))e.remove(k);
    e.putString("name"+last,p.getString("name"+last,"")).putString("name"+cur,name).putString("cur",cur).putString("last",last).putString("tab",tab).putInt("hints",Math.min(9,p.getInt("hints",0)+1)).apply();
    File d=getExternalFilesDir(null);if(d!=null)try(FileOutputStream o=new FileOutputStream(new File(d,"now"))){o.write((id+"\t"+name).getBytes("UTF-8"));}catch(IOException x){Log.w(TAG,"now: "+x);}}
  protected void onStart(){super.onStart();if(id==null)return;
    DefaultTrackSelector s=new DefaultTrackSelector(this);android.util.DisplayMetrics m=new android.util.DisplayMetrics();getWindowManager().getDefaultDisplay().getRealMetrics(m);
    // Sharper than the screen can show only costs a small TV memory. Live TV should also not start at the smallest picture.
    s.setParameters(s.buildUponParameters().setMaxVideoSize(Math.max(m.widthPixels,1280),Math.max(m.heightPixels,720)).setPreferredAudioLanguages("hi","en"));
    // About 90 channels have only the light stream. A refused HD address is final, so it is not asked for again and again.
    x=new ExoPlayer.Builder(this,new DefaultRenderersFactory(this).setEnableDecoderFallback(true)).setTrackSelector(s)
      .setMediaSourceFactory(new DefaultMediaSourceFactory(this).setLoadErrorHandlingPolicy(new DefaultLoadErrorHandlingPolicy(){public long getRetryDelayMsFor(LoadErrorInfo e){return e.mediaLoadData.dataType==C.DATA_TYPE_MANIFEST&&e.exception instanceof HttpDataSource.InvalidResponseCodeException?C.TIME_UNSET:super.getRetryDelayMsFor(e);}}))
      .setBandwidthMeter(new androidx.media3.exoplayer.upstream.DefaultBandwidthMeter.Builder(this).setInitialBitrateEstimate(3000000).build())
      .setLoadControl(new DefaultLoadControl.Builder().setBufferDurationsMs(15000,30000,1500,3000).setTargetBufferBytes(24<<20).setPrioritizeTimeOverSizeThresholds(false).build())
      .setAudioAttributes(new AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MOVIE).build(),true).build();
    x.setVideoSurfaceView(v);x.addListener(this);x.setPlayWhenReady(true);open();}
  protected void onStop(){super.onStop();ui.removeCallbacksAndMessages(null);aim=null;panel.close();if(x!=null){x.release();x=null;}}
  protected void onDestroy(){super.onDestroy();guide.end();}
  /** The protected HD stream first; the light one if that keeps failing. */
  private void open(){ui.removeCallbacksAndMessages(null);aim=null;if(bad==0)asked=SystemClock.elapsedRealtime();show(name+"  "+getString(R.string.wait),0);boolean hd=bad<2;
    MediaItem.Builder i=new MediaItem.Builder().setUri(AT+(hd?"mpd/"+id:id+".m3u8")).setMimeType(hd?MimeTypes.APPLICATION_MPD:MimeTypes.APPLICATION_M3U8);
    if(hd)i.setDrmConfiguration(new MediaItem.DrmConfiguration.Builder(C.WIDEVINE_UUID).setLicenseUri(AT+"key/"+id).build());
    x.setMediaItem(i.build());x.prepare();}
  private final Runnable hide=()->card.setVisibility(View.GONE);
  private void show(String s,int ms){ui.removeCallbacks(hide);t.setText(s.trim());line.setVisibility(View.GONE);card.setVisibility(View.VISIBLE);if(x==null||x.getPlayerError()==null)program(id,name);if(ms>0)ui.postDelayed(hide,ms);}
  public void onRenderedFirstFrame(){Log.i(TAG,"picture "+id+" after "+(SystemClock.elapsedRealtime()-asked)+" ms, try "+(bad+1));on();if(aim==null)show(name,5000);ui.postDelayed(()->bad=0,60000);ui.postDelayed(tell,8000);}
  /** What is really playing. The size a TV decoder reports can be only the largest it was prepared for. */
  private final Runnable tell=new Runnable(){public void run(){if(x==null)return;Format f=x.getVideoFormat();DecoderCounters c=x.getVideoDecoderCounters();
    if(f!=null&&c!=null)Log.i(TAG,"stream "+id+" "+f.width+"x"+f.height+" "+f.bitrate/1000+" kbit/s, shown "+c.renderedOutputBufferCount+", dropped "+c.droppedBufferCount+", buffer "+x.getTotalBufferedDuration()/1000+" s, state "+x.getPlaybackState());ui.postDelayed(this,8000);}};
  public void onVideoSizeChanged(VideoSize s){Format f=x==null?null:x.getVideoFormat();if(f!=null&&f.width>0&&f.height>0){shape=f.width*f.pixelWidthHeightRatio/f.height;fit();}}
  private void fit(){int w=box.getWidth(),h=box.getHeight();if(w==0||h==0)return;int a=Math.min(w,Math.round(h*shape)),b=Math.min(h,Math.round(w/shape));ViewGroup.LayoutParams p=v.getLayoutParams();if(p.width!=a||p.height!=b){p.width=a;p.height=b;box.post(()->v.setLayoutParams(p));}}
  public void onPlayerError(PlaybackException e){Log.w(TAG,"error "+e.getErrorCodeName()+" on "+id+" try "+(bad+1)+": "+e.getCause());if(x==null)return;
    if(e.errorCode==PlaybackException.ERROR_CODE_BEHIND_LIVE_WINDOW){x.seekToDefaultPosition();x.prepare();return;}
    if(bad<2&&e.getCause() instanceof HttpDataSource.InvalidResponseCodeException){bad=2;open();return;}if(++bad>=TRIES){show((name.isEmpty()?"":name+": ")+getString(R.string.no),0);return;}if(aim!=null)return;ui.removeCallbacksAndMessages(null);ui.postDelayed(()->{if(x!=null)open();},bad*700);}
  public boolean onKeyDown(int k,KeyEvent e){if(x==null)return super.onKeyDown(k,e);if(panel.isOpen()&&panel.key(k))return true;boolean first=e.getRepeatCount()==0;switch(k){
    case KeyEvent.KEYCODE_DPAD_UP:case KeyEvent.KEYCODE_CHANNEL_UP:step(1);return true;
    case KeyEvent.KEYCODE_DPAD_DOWN:case KeyEvent.KEYCODE_CHANNEL_DOWN:step(-1);return true;
    case KeyEvent.KEYCODE_DPAD_LEFT:case KeyEvent.KEYCODE_LAST_CHANNEL:if(first)back();return true;
    case KeyEvent.KEYCODE_DPAD_RIGHT:case KeyEvent.KEYCODE_INFO:if(first&&x.getPlayerError()==null)show(name,8000);return true;
    case KeyEvent.KEYCODE_DPAD_CENTER:case KeyEvent.KEYCODE_ENTER:case KeyEvent.KEYCODE_MENU:if(first){if(cs==null||cs.empty()){if(x.getPlayerError()!=null){bad=0;open();}else show(name,3500);}else{if(aim!=null){ui.removeCallbacks(go);aim=null;}if(x.getPlayerError()==null)card.setVisibility(View.GONE);panel.open(cs,cs.home(tab,id),id);}}return true;
    case KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE:case KeyEvent.KEYCODE_MEDIA_PLAY:case KeyEvent.KEYCODE_MEDIA_PAUSE:
      if(x.getPlayWhenReady()&&k!=KeyEvent.KEYCODE_MEDIA_PLAY)x.setPlayWhenReady(false);else if(!x.getPlayWhenReady()&&k!=KeyEvent.KEYCODE_MEDIA_PAUSE){x.seekToDefaultPosition();x.setPlayWhenReady(true);}return true;}
    return super.onKeyDown(k,e);}
}
