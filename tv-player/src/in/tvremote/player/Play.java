package in.tvremote.player;
import android.app.Activity; import android.content.Intent; import android.graphics.*; import android.os.*; import android.util.Log; import android.view.*; import android.widget.*;
import androidx.media3.common.*; import androidx.media3.exoplayer.*; import androidx.media3.exoplayer.trackselection.DefaultTrackSelector; import androidx.media3.exoplayer.source.DefaultMediaSourceFactory; import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy; import androidx.media3.datasource.HttpDataSource;
/** Plays one live channel from the JioTV Go server on this same TV. The phone starts it with a channel number; it never opens any other address. */
public class Play extends Activity implements Player.Listener {
  static final String TAG="TvRemotePlayer",AT="http://127.0.0.1:5350/live/"; static final int TRIES=4;
  private final Handler ui=new Handler(Looper.getMainLooper()); private ExoPlayer x; private SurfaceView v; private TextView t; private FrameLayout box; private String id,name=""; private int bad; private long asked; private float shape=16f/9;
  protected void onCreate(Bundle b){super.onCreate(b);getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    box=new FrameLayout(this);box.setBackgroundColor(Color.BLACK);v=new SurfaceView(this);box.addView(v,new FrameLayout.LayoutParams(-1,-1,Gravity.CENTER));
    float d=getResources().getDisplayMetrics().density;t=new TextView(this);t.setTextColor(0xffece5d6);t.setTextSize(24);t.setTypeface(Typeface.DEFAULT_BOLD);t.setPadding((int)(20*d),(int)(12*d),(int)(20*d),(int)(12*d));t.setBackgroundColor(0xe025241f);
    FrameLayout.LayoutParams p=new FrameLayout.LayoutParams(-2,-2,Gravity.BOTTOM|Gravity.START);p.setMargins((int)(48*d),0,(int)(48*d),(int)(36*d));box.addView(t,p);setContentView(box);
    box.addOnLayoutChangeListener((w,l,a,r,o,l2,a2,r2,o2)->{if(r-l!=r2-l2||o-a!=o2-a2)fit();});take(getIntent());}
  protected void onNewIntent(Intent i){super.onNewIntent(i);setIntent(i);take(i);if(x!=null)open();}
  private void take(Intent i){String c=i.getStringExtra("id"),n=i.getStringExtra("name");if(c==null||!c.matches("\\d{1,7}")){finish();return;}id=c;name=n==null?"":n.length()>60?n.substring(0,60):n;bad=0;}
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
  protected void onStop(){super.onStop();ui.removeCallbacksAndMessages(null);if(x!=null){x.release();x=null;}}
  /** The protected HD stream first; the light one if that keeps failing. */
  private void open(){ui.removeCallbacksAndMessages(null);if(bad==0)asked=SystemClock.elapsedRealtime();show(name+"  "+getString(R.string.wait),0);boolean hd=bad<2;
    MediaItem.Builder i=new MediaItem.Builder().setUri(AT+(hd?"mpd/"+id:id+".m3u8")).setMimeType(hd?MimeTypes.APPLICATION_MPD:MimeTypes.APPLICATION_M3U8);
    if(hd)i.setDrmConfiguration(new MediaItem.DrmConfiguration.Builder(C.WIDEVINE_UUID).setLicenseUri(AT+"key/"+id).build());
    x.setMediaItem(i.build());x.prepare();}
  private void show(String s,int ms){t.setText(s.trim());t.setVisibility(View.VISIBLE);if(ms>0)ui.postDelayed(()->t.setVisibility(View.GONE),ms);}
  public void onRenderedFirstFrame(){Log.i(TAG,"picture "+id+" after "+(SystemClock.elapsedRealtime()-asked)+" ms, try "+(bad+1));show(name,3500);ui.postDelayed(()->bad=0,60000);ui.postDelayed(tell,8000);}
  /** What is really playing. The size a TV decoder reports can be only the largest it was prepared for. */
  private final Runnable tell=new Runnable(){public void run(){if(x==null)return;Format f=x.getVideoFormat();DecoderCounters c=x.getVideoDecoderCounters();
    if(f!=null&&c!=null)Log.i(TAG,"stream "+id+" "+f.width+"x"+f.height+" "+f.bitrate/1000+" kbit/s, shown "+c.renderedOutputBufferCount+", dropped "+c.droppedBufferCount+", buffer "+x.getTotalBufferedDuration()/1000+" s, state "+x.getPlaybackState());ui.postDelayed(this,8000);}};
  public void onVideoSizeChanged(VideoSize s){Format f=x==null?null:x.getVideoFormat();if(f!=null&&f.width>0&&f.height>0){shape=f.width*f.pixelWidthHeightRatio/f.height;fit();}}
  private void fit(){int w=box.getWidth(),h=box.getHeight();if(w==0||h==0)return;int a=Math.min(w,Math.round(h*shape)),b=Math.min(h,Math.round(w/shape));ViewGroup.LayoutParams p=v.getLayoutParams();if(p.width!=a||p.height!=b){p.width=a;p.height=b;box.post(()->v.setLayoutParams(p));}}
  public void onPlayerError(PlaybackException e){Log.w(TAG,"error "+e.getErrorCodeName()+" on "+id+" try "+(bad+1)+": "+e.getCause());if(x==null)return;
    if(e.errorCode==PlaybackException.ERROR_CODE_BEHIND_LIVE_WINDOW){x.seekToDefaultPosition();x.prepare();return;}
    if(bad<2&&e.getCause() instanceof HttpDataSource.InvalidResponseCodeException){bad=2;open();return;}if(++bad>=TRIES){show((name.isEmpty()?"":name+": ")+getString(R.string.no),0);return;}ui.removeCallbacksAndMessages(null);ui.postDelayed(()->{if(x!=null)open();},bad*700);}
  public boolean onKeyDown(int k,KeyEvent e){if(x!=null)switch(k){
    case KeyEvent.KEYCODE_DPAD_CENTER:case KeyEvent.KEYCODE_ENTER:if(x.getPlayerError()!=null){bad=0;open();}else show(name,3500);return true;
    case KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE:case KeyEvent.KEYCODE_MEDIA_PLAY:case KeyEvent.KEYCODE_MEDIA_PAUSE:
      if(x.getPlayWhenReady()&&k!=KeyEvent.KEYCODE_MEDIA_PLAY)x.setPlayWhenReady(false);else if(!x.getPlayWhenReady()&&k!=KeyEvent.KEYCODE_MEDIA_PAUSE){x.seekToDefaultPosition();x.setPlayWhenReady(true);}return true;}
    return super.onKeyDown(k,e);}
}
