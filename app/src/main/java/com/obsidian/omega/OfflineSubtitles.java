package com.obsidian.omega;
import android.content.Context;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import org.vosk.Model;
import org.vosk.Recognizer;
import org.json.JSONObject;
import java.io.*;
import java.util.Locale;
import java.util.concurrent.*;
import java.util.zip.*;

final class OfflineSubtitles {
 interface Done {void call(String message);}
 private final Context ctx;
 private final ExecutorService worker=Executors.newSingleThreadExecutor();
 private final Handler ui=new Handler(Looper.getMainLooper());
 private static final String NAME="vosk-model-small-en-us-0.15";
 OfflineSubtitles(Context c){ctx=c.getApplicationContext();}
 private File model(){return new File(ctx.getFilesDir(),"vosk-model");}
 File output(){return new File(ctx.getFilesDir(),"omega-subtitles.srt");}
 boolean installed(){return new File(model(),"am/final.mdl").isFile()&&new File(model(),"conf/model.conf").isFile();}
 private void run(Task t,Done d){worker.execute(()->{String s;try{s=t.call();}catch(Exception e){s="Error: "+e.getMessage();}String result=s;ui.post(()->d.call(result));});}
 interface Task{String call() throws Exception;}
 void delete(Done d){run(()->{rm(model());return "Model deleted";},d);}
 static void rm(File f){File[] a=f.listFiles();if(a!=null)for(File x:a)rm(x);if(f.exists()&&!f.delete())throw new IllegalStateException("Cannot delete "+f.getName());}
 void install(Uri u,Done d){run(()->{File stage=new File(ctx.getFilesDir(),"vosk-stage");rm(stage);stage.mkdirs();long total=0;byte[] b=new byte[16384];
 try(InputStream raw=ctx.getContentResolver().openInputStream(u);ZipInputStream z=new ZipInputStream(raw)){
 ZipEntry e;while((e=z.getNextEntry())!=null){File dest=new File(stage,e.getName());if(!dest.getCanonicalPath().startsWith(stage.getCanonicalPath()+File.separator))throw new IOException("Invalid ZIP path");
 if(e.isDirectory()){dest.mkdirs();continue;}dest.getParentFile().mkdirs();try(FileOutputStream out=new FileOutputStream(dest)){int n;while((n=z.read(b))!=-1){total+=n;if(total>300L*1024*1024)throw new IOException("Model too large");out.write(b,0,n);}}}}
 File candidate=new File(stage,NAME);if(!new File(candidate,"am/final.mdl").isFile()||!new File(candidate,"conf/model.conf").isFile())throw new IOException("Wrong model ZIP");
 try(Model test=new Model(candidate.getAbsolutePath())){} 
 File backup=new File(ctx.getFilesDir(),"vosk-backup");rm(backup);boolean had=model().exists();if(had&&!model().renameTo(backup))throw new IOException("Cannot back up model");
 if(!candidate.renameTo(model())){if(had)backup.renameTo(model());throw new IOException("Cannot install model");}rm(backup);rm(stage);return "Model installed. Enable Subtitle AI and select WAV.";},d);}
 static int le(byte[] b,int o){return (b[o]&255)|((b[o+1]&255)<<8)|((b[o+2]&255)<<16)|((b[o+3]&255)<<24);}
 static String stamp(double s){long ms=Math.max(0,(long)(s*1000));return String.format(Locale.US,"%02d:%02d:%02d,%03d",ms/3600000,(ms/60000)%60,(ms/1000)%60,ms%1000);}
 static int readFull(InputStream in,byte[] b,int n)throws IOException{int off=0,r;while(off<n&&(r=in.read(b,off,n-off))!=-1)off+=r;return off;}
 static void cue(String json,StringBuilder out,int[] index)throws Exception{JSONObject j=new JSONObject(json);org.json.JSONArray words=j.optJSONArray("result");if(words==null||words.length()==0)return;StringBuilder text=new StringBuilder();double start=words.getJSONObject(0).getDouble("start"),end=words.getJSONObject(words.length()-1).getDouble("end");for(int i=0;i<words.length();i++){if(i>0)text.append(' ');text.append(words.getJSONObject(i).getString("word"));}out.append(++index[0]).append('\n').append(stamp(start)).append(" --> ").append(stamp(end)).append('\n').append(text).append("\n\n");}
 void transcribe(Uri u,Done d){run(()->{if(!installed())throw new IOException("Import the model first");StringBuilder out=new StringBuilder();int[] index={0};File temp=new File(ctx.getFilesDir(),"omega-subtitles.tmp");
 try(InputStream in=ctx.getContentResolver().openInputStream(u);Model m=new Model(model().getAbsolutePath());Recognizer rec=new Recognizer(m,16000)){
 byte[] h=new byte[12];if(readFull(in,h,12)!=12||!"RIFF".equals(new String(h,0,4,"US-ASCII"))||!"WAVE".equals(new String(h,8,4,"US-ASCII")))throw new IOException("Use a PCM WAV file");boolean fmt=false;long data=-1;
 while(data<0){byte[] ch=new byte[8];if(readFull(in,ch,8)!=8)throw new IOException("Missing WAV data");int size=le(ch,4);if(size<0||size>1024*1024*1024)throw new IOException("Invalid WAV chunk");String tag=new String(ch,0,4,"US-ASCII");if("data".equals(tag)){data=size;break;}byte[] chunk=new byte[size];if(readFull(in,chunk,size)!=size)throw new IOException("Truncated WAV");if("fmt ".equals(tag)){if(size<16||((chunk[0]&255)|((chunk[1]&255)<<8))!=1||((chunk[2]&255)|((chunk[3]&255)<<8))!=1||le(chunk,4)!=16000||((chunk[14]&255)|((chunk[15]&255)<<8))!=16)throw new IOException("WAV must be 16 kHz mono 16-bit PCM");fmt=true;}if((size&1)!=0&&in.read()==-1)throw new IOException("Truncated WAV");}
 if(!fmt)throw new IOException("Missing WAV format");rec.setWords(true);byte[] buf=new byte[8192];while(data>0){int n=readFull(in,buf,(int)Math.min(buf.length,data));if(n==0)throw new IOException("Truncated WAV audio");data-=n;if(rec.acceptWaveForm(buf,n))cue(rec.getResult(),out,index);}cue(rec.getFinalResult(),out,index);}
 if(index[0]==0)throw new IOException("No speech recognized");try(FileOutputStream f=new FileOutputStream(temp)){f.write(out.toString().getBytes("UTF-8"));}if(!temp.renameTo(output()))throw new IOException("Cannot save subtitles");return "OK:"+index[0]+" subtitle segments";},d);}
}
