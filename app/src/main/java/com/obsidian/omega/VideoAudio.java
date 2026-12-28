package com.obsidian.omega;
import android.content.Context;
import android.net.Uri;
import android.media.*;
import java.io.*;
import java.nio.*;

final class VideoAudio {
 static void wav(Context ctx,Uri uri,File dest)throws Exception{
  MediaExtractor ex=new MediaExtractor();MediaCodec codec=null;
  try{ex.setDataSource(ctx,uri,null);MediaFormat fmt=null;
   for(int i=0;i<ex.getTrackCount();i++){MediaFormat f=ex.getTrackFormat(i);if(f.getString(MediaFormat.KEY_MIME).startsWith("audio/")){fmt=f;ex.selectTrack(i);break;}}
   if(fmt==null)throw new IOException("No audio track");codec=MediaCodec.createDecoderByType(fmt.getString(MediaFormat.KEY_MIME));codec.configure(fmt,null,null,0);codec.start();
   try(RandomAccessFile out=new RandomAccessFile(dest,"rw")){out.setLength(0);out.write(new byte[44]);boolean input=false,done=false;int rate=16000,channels=1,encoding=AudioFormat.ENCODING_PCM_16BIT;long phase=0,count=0;MediaCodec.BufferInfo info=new MediaCodec.BufferInfo();
    while(!done){if(!input){int ix=codec.dequeueInputBuffer(10000);if(ix>=0){ByteBuffer b=codec.getInputBuffer(ix);int n=ex.readSampleData(b,0);if(n<0){codec.queueInputBuffer(ix,0,0,0,MediaCodec.BUFFER_FLAG_END_OF_STREAM);input=true;}else{codec.queueInputBuffer(ix,0,n,ex.getSampleTime(),0);ex.advance();}}}
     int ix=codec.dequeueOutputBuffer(info,10000);
     if(ix==MediaCodec.INFO_OUTPUT_FORMAT_CHANGED){MediaFormat f=codec.getOutputFormat();rate=f.getInteger(MediaFormat.KEY_SAMPLE_RATE);channels=f.getInteger(MediaFormat.KEY_CHANNEL_COUNT);encoding=f.containsKey(MediaFormat.KEY_PCM_ENCODING)?f.getInteger(MediaFormat.KEY_PCM_ENCODING):AudioFormat.ENCODING_PCM_16BIT;if(encoding!=AudioFormat.ENCODING_PCM_16BIT)throw new IOException("Unsupported decoder PCM encoding");if(rate<=0||channels<=0)throw new IOException("Invalid audio format");}
     else if(ix>=0){ByteBuffer b=codec.getOutputBuffer(ix);b.position(info.offset);b.limit(info.offset+info.size);b.order(ByteOrder.LITTLE_ENDIAN);while(b.remaining()>=channels*2){int sum=0;for(int c=0;c<channels;c++)sum+=b.getShort();int sample=sum/channels;phase+=16000;while(phase>=rate){phase-=rate;out.write(sample&255);out.write((sample>>8)&255);count+=2;if(count>Integer.MAX_VALUE-44)throw new IOException("Audio too long");}}done=(info.flags&MediaCodec.BUFFER_FLAG_END_OF_STREAM)!=0;codec.releaseOutputBuffer(ix,false);}
    }
    if(count==0)throw new IOException("No decoded audio");out.seek(0);out.writeBytes("RIFF");le(out,(int)count+36);out.writeBytes("WAVEfmt ");le(out,16);shortLE(out,1);shortLE(out,1);le(out,16000);le(out,32000);shortLE(out,2);shortLE(out,16);out.writeBytes("data");le(out,(int)count);
   }
  }finally{ex.release();if(codec!=null){try{codec.stop();}finally{codec.release();}}}
 }
 static void le(RandomAccessFile f,int v)throws IOException{for(int i=0;i<4;i++)f.write((v>>(8*i))&255);}
 static void shortLE(RandomAccessFile f,int v)throws IOException{f.write(v&255);f.write((v>>8)&255);}
}