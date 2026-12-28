package com.obsidian.omega;
import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.media.audiofx.LoudnessEnhancer;
import android.view.TextureView;
import androidx.media3.ui.AspectRatioFrameLayout;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.view.*;
import android.widget.*;
import androidx.media3.common.*;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.ui.PlayerView;

public class MainActivity extends Activity {
 private ExoPlayer player;
 private PlayerView view;
 private LinearLayout root,bar;
 private TextView status;
 private SharedPreferences prefs;
 private Uri current;
 private boolean retried=false;
 private static final int PICK=101, WAV=102, MODEL=103;
 private OfflineSubtitles ai;
 private LoudnessEnhancer loudness;
 private TextureView texture;
 private boolean extracting, fullscreen, locked;
 private TextView title, unlock, screenMode; private int mode=0;
 private HorizontalScrollView scroll;
 private android.widget.FrameLayout playerHost;
 private final android.os.Handler uiHandler=new android.os.Handler();
 private final Runnable hideLock=()->unlock.setVisibility(View.GONE);
 private int orientation=android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED;
 private final int bg=0xff101014, panel=0xff1b1b24, accent=0xffb94c63;
 private final String[] modules={"Subtitle AI","Audio enhancement","Video enhancement"};
 private int dp(int n){return (int)(n*getResources().getDisplayMetrics().density);}
 private GradientDrawable shape(int c){GradientDrawable d=new GradientDrawable();d.setColor(c);d.setCornerRadius(dp(14));return d;}
 private TextView text(String s,int size){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(Color.WHITE);t.setPadding(dp(12),dp(10),dp(12),dp(10));return t;}
 private Button button(String s,Runnable action){Button b=new Button(this);b.setText(s);b.setTextColor(Color.WHITE);b.setAllCaps(false);b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(accent));b.setOnClickListener(v->action.run());return b;}
 private void addButton(String s,Runnable r){Button b=button(s,r);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(48));p.setMargins(dp(12),dp(4),dp(12),dp(4));bar.addView(b,p);}
 @Override public void onCreate(Bundle b){super.onCreate(b);prefs=getSharedPreferences("omega",MODE_PRIVATE);ai=new OfflineSubtitles(this);
 root=new LinearLayout(this);root.setOrientation(1);root.setBackgroundColor(bg);
 title=text("OBSIDIAN Ω",25);title.setTextColor(0xffff7890);root.addView(title);
 status=text("Open a local video to begin",14);root.addView(status);
 view=new PlayerView(this);player=new ExoPlayer.Builder(this).build();view.setPlayer(player);view.setKeepContentOnPlayerReset(true);
 AspectRatioFrameLayout frame=new AspectRatioFrameLayout(this);texture=new TextureView(this);frame.addView(texture,new android.widget.FrameLayout.LayoutParams(-1,-1));view.addView(frame,0,new android.widget.FrameLayout.LayoutParams(-1,-1,Gravity.CENTER));view.getVideoSurfaceView().setVisibility(View.GONE);player.setVideoTextureView(texture);applyEnhancement();
 playerHost=new android.widget.FrameLayout(this);playerHost.addView(view,new android.widget.FrameLayout.LayoutParams(-1,-1));root.addView(playerHost,new LinearLayout.LayoutParams(-1,0,1));unlock=text("🔒  Unlock",16);unlock.setGravity(Gravity.CENTER);unlock.setBackground(shape(panel));android.widget.FrameLayout.LayoutParams up=new android.widget.FrameLayout.LayoutParams(dp(130),dp(52),Gravity.TOP|Gravity.END);up.setMargins(dp(12),dp(12),dp(12),dp(12));playerHost.addView(unlock,up);unlock.setVisibility(View.GONE);unlock.setOnClickListener(v->{if(locked){locked=false;unlock.setText("🔓 Lock rotation");view.setUseController(true);view.showController();}else{locked=true;unlock.setText("🔒 Unlock rotation");view.hideController();view.setUseController(false);}showLock();});
 view.setControllerVisibilityListener((PlayerView.ControllerVisibilityListener) visibility->{if(fullscreen&&!locked){if(visibility==View.VISIBLE)showLock();else unlock.setVisibility(View.GONE);}});
 view.setOnTouchListener((v,event)->{if(fullscreen&&locked&&event.getAction()==MotionEvent.ACTION_UP){showLock();return true;}return fullscreen&&locked;});
 scroll=new HorizontalScrollView(this);bar=new LinearLayout(this);bar.setOrientation(1);scroll.setFillViewport(true);
 LinearLayout.LayoutParams area=new LinearLayout.LayoutParams(-1,dp(220));root.addView(scroll,area);scroll.addView(bar);
 addButton("Open video",this::pick);addButton("Playback speed",this::speed);addButton("Audio / subtitles",this::tracks);addButton("AI & resources",this::resources);addButton("Generate subtitles (video)",this::subtitleVideo);addButton("Import WAV subtitles",this::subtitlePick);addButton("Retry playback",this::retry);addButton("Portrait lock",()->setDisplay(true,true,android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT));addButton("Normal mode",()->setDisplay(false,false,android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED));addButton("Fullscreen",()->setDisplay(!fullscreen,false,android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED));
 screenMode=new TextView(this);screenMode.setTextSize(13);screenMode.setGravity(Gravity.CENTER);screenMode.setTextColor(0xffff81be);screenMode.setPadding(dp(12),dp(7),dp(12),dp(7));screenMode.setBackground(shape(0xee27222c));
 android.widget.FrameLayout overlay=new android.widget.FrameLayout(this);overlay.setClipChildren(false);overlay.setClipToPadding(false);
 root.removeView(playerHost);root.addView(overlay,2,new LinearLayout.LayoutParams(-1,0,1));overlay.addView(playerHost,new android.widget.FrameLayout.LayoutParams(-1,-1));
 android.widget.FrameLayout.LayoutParams mp=new android.widget.FrameLayout.LayoutParams(-2,dp(40),Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);mp.bottomMargin=dp(8);overlay.addView(screenMode,mp);
 screenMode.setVisibility(View.GONE);
 setContentView(root);applyMode(0);
 player.addListener(new Player.Listener(){@Override public void onVideoSizeChanged(VideoSize size){if(size.height>0)frame.setAspectRatio(size.width*size.pixelWidthHeightRatio/size.height);}@Override public void onAudioSessionIdChanged(int id){applyEnhancement();}@Override public void onPlayerError(PlaybackException e){if(!retried&&current!=null){retried=true;status.setText("Playback interrupted — retrying once");player.prepare();player.play();}else status.setText("Playback failed: "+e.getErrorCodeName()+". Try another format or reopen the file.");}});
 }
 private void applyMode(int next){
 mode=next; fullscreen=next!=0; locked=false;
 int orient=next==1?android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT:next==2?android.content.pm.ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR:android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED;
 setRequestedOrientation(orient);
 title.setVisibility(fullscreen?View.GONE:View.VISIBLE);status.setVisibility(fullscreen?View.GONE:View.VISIBLE);scroll.setVisibility(fullscreen?View.GONE:View.VISIBLE);
 uiHandler.removeCallbacks(hideLock);unlock.setVisibility(View.GONE);unlock.setText("🔓 Lock rotation");view.setUseController(true);if(fullscreen)view.hideController();else view.showController();
 screenMode.setText(next==1?"▣  PORTRAIT LOCK":next==2?"⟳  AUTO ROTATE":"□  NORMAL");
 screenMode.setContentDescription(next==1?"Portrait lock. Tap for auto rotate":next==2?"Auto rotate. Tap for normal mode":"Normal mode. Tap for portrait lock");
 screenMode.bringToFront();
 int flags=fullscreen?View.SYSTEM_UI_FLAG_FULLSCREEN|View.SYSTEM_UI_FLAG_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY|View.SYSTEM_UI_FLAG_LAYOUT_STABLE|View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN:View.SYSTEM_UI_FLAG_VISIBLE;
 getWindow().getDecorView().setSystemUiVisibility(flags);
 }
 private void showLock(){if(!fullscreen)return;unlock.setVisibility(View.VISIBLE);unlock.bringToFront();uiHandler.removeCallbacks(hideLock);uiHandler.postDelayed(hideLock,3500);}
 private void setDisplay(boolean full,boolean lock,int orient){applyMode(lock?1:full?2:0);}
 @Override public void onBackPressed(){if(fullscreen){applyMode(0);}else super.onBackPressed();}
 private void pick(){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("video/*");i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,PICK);}
 @Override protected void onActivityResult(int r,int c,Intent d){super.onActivityResult(r,c,d);if(c==RESULT_OK&&d!=null&&d.getData()!=null&&r==WAV){if(!prefs.getBoolean(modules[0],false)){status.setText("Enable Subtitle AI in resources first");return;}Uri video=current;ai.transcribe(d.getData(),s->{if(isFinishing()||isDestroyed())return;if(video==null||!video.equals(current)){status.setText("Video changed; subtitles not attached");return;}if(s.startsWith("OK:")){Uri sub=Uri.fromFile(ai.output());MediaItem.SubtitleConfiguration sc=new MediaItem.SubtitleConfiguration.Builder(sub).setMimeType("application/x-subrip").setLanguage("en").setSelectionFlags(C.SELECTION_FLAG_DEFAULT).build();long pos=player.getCurrentPosition();boolean playing=player.getPlayWhenReady();player.setMediaItem(new MediaItem.Builder().setUri(video).setSubtitleConfigurations(java.util.Collections.singletonList(sc)).build());player.prepare();player.seekTo(pos);player.setPlayWhenReady(playing);status.setText("Generated English subtitles attached");}else status.setText(s);});return;}if(c==RESULT_OK&&d!=null&&d.getData()!=null&&r==MODEL){ai.install(d.getData(),s->{if(!isFinishing()&&!isDestroyed())status.setText(s);});return;}if(r==PICK&&c==RESULT_OK&&d!=null&&d.getData()!=null){current=d.getData();try{getContentResolver().takePersistableUriPermission(current,Intent.FLAG_GRANT_READ_URI_PERMISSION);}catch(SecurityException ignored){}retried=false;if(!fullscreen)applyMode(2);player.setMediaItem(MediaItem.fromUri(current));player.prepare();player.play();status.setText("Playing local video");}}
 private void retry(){if(current==null){pick();return;}retried=true;player.prepare();player.play();status.setText("Retry requested");}
 private void speed(){String[] names={"0.5×","0.75×","1×","1.25×","1.5×","2×"};float[] rates={.5f,.75f,1f,1.25f,1.5f,2f};new AlertDialog.Builder(this).setTitle("Playback speed").setSingleChoiceItems(names,-1,(d,i)->{player.setPlaybackSpeed(rates[i]);d.dismiss();}).show();}
 private void tracks(){java.util.ArrayList<String> names=new java.util.ArrayList<>();java.util.ArrayList<Tracks.Group> groups=new java.util.ArrayList<>();java.util.ArrayList<Integer> indices=new java.util.ArrayList<>();names.add("Disable subtitles");groups.add(null);indices.add(0);
 for(Tracks.Group g:player.getCurrentTracks().getGroups()){int type=g.getType();if(type!=C.TRACK_TYPE_AUDIO&&type!=C.TRACK_TYPE_TEXT)continue;for(int i=0;i<g.length;i++){if(!g.isTrackSupported(i))continue;Format f=g.getTrackFormat(i);names.add((type==C.TRACK_TYPE_AUDIO?"Audio: ":"Subtitle: ")+(f.language==null?"Unknown":f.language)+" "+(i+1));groups.add(g);indices.add(i);}}
 new AlertDialog.Builder(this).setTitle("Audio & subtitles").setItems(names.toArray(new String[0]),(d,i)->{TrackSelectionParameters.Builder p=player.getTrackSelectionParameters().buildUpon();if(groups.get(i)==null){p.clearOverridesOfType(C.TRACK_TYPE_TEXT).setTrackTypeDisabled(C.TRACK_TYPE_TEXT,true);}else{Tracks.Group g=groups.get(i);p.setTrackTypeDisabled(g.getType(),false).setOverrideForType(new TrackSelectionOverride(g.getMediaTrackGroup(),indices.get(i)));}player.setTrackSelectionParameters(p.build());}).show();}
 private void subtitleVideo(){if(current==null){status.setText("Open a video first");return;}if(!prefs.getBoolean(modules[0],false)){status.setText("Enable Subtitle AI first");return;}if(!ai.installed()){status.setText("Import the English model first");return;}if(extracting){status.setText("Subtitle generation already running");return;}extracting=true;Uri video=current;status.setText("Extracting audio locally…");new Thread(()->{java.io.File wav=null;try{wav=java.io.File.createTempFile("omega-audio-",".wav",getCacheDir());VideoAudio.wav(this,video,wav);java.io.File input=wav;runOnUiThread(()->{if(isFinishing()||isDestroyed()){input.delete();return;}ai.transcribe(Uri.fromFile(input),result->{input.delete();extracting=false;if(isFinishing()||isDestroyed())return;if(!video.equals(current)){status.setText("Video changed; result not attached");return;}if(result.startsWith("OK:"))attachSubtitles(video);else status.setText(result);});});}catch(Exception e){if(wav!=null)wav.delete();String message=e.getMessage();runOnUiThread(()->{extracting=false;if(!isFinishing()&&!isDestroyed())status.setText("Audio extraction failed: "+message);});}},"omega-extract").start();}
 private void attachSubtitles(Uri video){Uri sub=Uri.fromFile(ai.output());MediaItem.SubtitleConfiguration sc=new MediaItem.SubtitleConfiguration.Builder(sub).setMimeType("application/x-subrip").setLanguage("en").setSelectionFlags(C.SELECTION_FLAG_DEFAULT).build();long pos=player.getCurrentPosition();boolean playing=player.getPlayWhenReady();player.setMediaItem(new MediaItem.Builder().setUri(video).setSubtitleConfigurations(java.util.Collections.singletonList(sc)).build());player.prepare();player.seekTo(pos);player.setPlayWhenReady(playing);status.setText("Generated English subtitles attached");}
 private void applyEnhancement(){if(texture!=null){Paint p=new Paint();if(prefs.getBoolean(modules[2],false)){float contrast=1.08f,offset=(1-contrast)*128;ColorMatrix m=new ColorMatrix(new float[]{contrast,0,0,0,offset,0,contrast,0,0,offset,0,0,contrast,0,offset,0,0,0,1,0});p.setColorFilter(new ColorMatrixColorFilter(m));}texture.setLayerPaint(p);}if(loudness!=null){loudness.release();loudness=null;}if(player!=null&&prefs.getBoolean(modules[1],false)){try{int id=player.getAudioSessionId();if(id!=0){loudness=new LoudnessEnhancer(id);loudness.setTargetGain(300);loudness.setEnabled(true);}}catch(RuntimeException e){status.setText("Audio boost unavailable on this device");}}}
 private void subtitlePick(){if(current==null){status.setText("Open a video first");return;}Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("audio/*").addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,WAV);}
 private void resources(){LinearLayout l=new LinearLayout(this);l.setPadding(dp(16),dp(8),dp(16),dp(8));l.setOrientation(1);
 TextView info=text("Offline English speech: "+(ai.installed()?"model installed":"model not installed")+"\nFree storage: "+getFilesDir().getUsableSpace()/1048576+" MB\nDownload model (~40 MB) in browser, then import ZIP.\nVideo extraction: Android decoder → mono 16 kHz WAV.\nAudio: optional +3 dB loudness boost (not AI).\nVideo: optional lightweight contrast filter (not AI).",14);l.addView(info);
 Switch s=new Switch(this);s.setText("Subtitle AI — enable offline generation");s.setTextColor(Color.WHITE);s.setChecked(prefs.getBoolean(modules[0],false));s.setOnCheckedChangeListener((v,on)->{prefs.edit().putBoolean(modules[0],on).apply();status.setText(on?"Subtitle AI enabled":"Subtitle AI disabled");});l.addView(s);
 for(int k=1;k<3;k++){final int index=k;Switch toggle=new Switch(this);toggle.setText(k==1?"Audio loudness boost (not AI)":"Video contrast filter (not AI)");toggle.setTextColor(Color.WHITE);toggle.setChecked(prefs.getBoolean(modules[k],false));toggle.setOnCheckedChangeListener((v,on)->{prefs.edit().putBoolean(modules[index],on).apply();applyEnhancement();});l.addView(toggle);}
 l.addView(button("Download English model (~40 MB)",()->startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://alphacephei.com/vosk/models/vosk-model-small-en-us-0.15.zip")))));
 l.addView(button("Import downloaded model ZIP",()->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("application/zip").addCategory(Intent.CATEGORY_OPENABLE);i.putExtra(Intent.EXTRA_MIME_TYPES,new String[]{"application/zip","application/octet-stream"});startActivityForResult(i,MODEL);}));
 l.addView(button("Delete model",()->new AlertDialog.Builder(this).setMessage("Delete offline model?").setPositiveButton("Delete",(d,w)->ai.delete(s2->{if(!isFinishing()&&!isDestroyed())status.setText(s2);})).setNegativeButton("Cancel",null).show()));
 new AlertDialog.Builder(this).setTitle("AI & resources").setView(l).setPositiveButton("Close",null).show();}
 @Override protected void onDestroy(){uiHandler.removeCallbacks(hideLock);if(loudness!=null)loudness.release();if(player!=null)player.release();super.onDestroy();}
}
