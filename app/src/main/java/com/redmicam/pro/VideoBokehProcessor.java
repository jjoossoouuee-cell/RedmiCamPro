package com.redmicam.pro;

import android.graphics.Bitmap;
import android.media.MediaCodec;
import android.media.MediaCodecInfo;
import android.media.MediaFormat;
import android.media.MediaExtractor;
import android.media.MediaMuxer;
import android.media.MediaMetadataRetriever;
import java.io.File;
import java.nio.ByteBuffer;

/** Experimental offline portrait export. Preserves original file; exports a separate 640px MP4. */
public final class VideoBokehProcessor {
 private VideoBokehProcessor(){}
 public static void process(File source,File target,float fx,float fy)throws Exception{
  ContourBokeh.Tracker tracker=new ContourBokeh.Tracker();
  MediaMetadataRetriever retriever=new MediaMetadataRetriever();
  MediaExtractor extractor=new MediaExtractor();
  MediaCodec encoder=null;MediaMuxer muxer=null;
  boolean muxStarted=false,encoderStarted=false;
  try{
   retriever.setDataSource(source.getAbsolutePath());
   long durationUs=Long.parseLong(retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION))*1000L;
   if(durationUs<=0)throw new Exception("Vídeo vazio");
   Bitmap first=retriever.getFrameAtTime(0,MediaMetadataRetriever.OPTION_CLOSEST_SYNC);
   if(first==null)throw new Exception("Quadros indisponíveis");
   int w=first.getWidth(),h=first.getHeight();first.recycle();
   float scale=Math.min(1f,640f/Math.max(w,h));w=Math.max(2,((int)(w*scale))&~1);h=Math.max(2,((int)(h*scale))&~1);
   MediaFormat format=MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC,w,h);
   format.setInteger(MediaFormat.KEY_COLOR_FORMAT,MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible);
   format.setInteger(MediaFormat.KEY_BIT_RATE,2000000);
   format.setInteger(MediaFormat.KEY_FRAME_RATE,15);
   format.setInteger(MediaFormat.KEY_I_FRAME_INTERVAL,2);
   encoder=MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC);
   encoder.configure(format,null,null,MediaCodec.CONFIGURE_FLAG_ENCODE);
   encoder.start();encoderStarted=true;
   muxer=new MediaMuxer(target.getAbsolutePath(),MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
   extractor.setDataSource(source.getAbsolutePath());
   int audioTrack=-1;
   for(int i=0;i<extractor.getTrackCount();i++){MediaFormat f=extractor.getTrackFormat(i);String mime=f.getString(MediaFormat.KEY_MIME);if(mime!=null&&mime.startsWith("audio/")){audioTrack=i;break;}}
   int muxAudio=-1;if(audioTrack>=0)muxAudio=muxer.addTrack(extractor.getTrackFormat(audioTrack));
   int muxVideo=-1;
   MediaCodec.BufferInfo info=new MediaCodec.BufferInfo();
   int frameCount=(int)Math.min(9000,Math.ceil(durationUs/1000000.0*15));
   boolean eos=false,outputDone=false;int index=0;long lastPts=0;
   while(!outputDone){
    if(!eos&&index<frameCount){
     int slot=encoder.dequeueInputBuffer(10000);
     if(slot>=0){
      long pts=Math.min(durationUs-1,index*1000000L/15);
      Bitmap frame=retriever.getFrameAtTime(pts,MediaMetadataRetriever.OPTION_CLOSEST);
      if(frame==null){encoder.queueInputBuffer(slot,0,0,pts,MediaCodec.BUFFER_FLAG_END_OF_STREAM);index=frameCount;}
      else{
       Bitmap resized=Bitmap.createScaledBitmap(frame,w,h,true);frame.recycle();
       Bitmap portrait=tracker.render(resized,fx,fy);resized.recycle();
       ByteBuffer buffer=encoder.getInputBuffer(slot);buffer.clear();
       int needed=w*h*3/2;if(buffer.capacity()<needed)throw new Exception("Buffer insuficiente");
       toYuv420(portrait,buffer,w,h);portrait.recycle();
       encoder.queueInputBuffer(slot,0,needed,pts,0);index++;lastPts=pts;
      }
     }
    }else if(!eos){int slot=encoder.dequeueInputBuffer(10000);if(slot>=0){encoder.queueInputBuffer(slot,0,0,lastPts+66667,MediaCodec.BUFFER_FLAG_END_OF_STREAM);eos=true;}}
    while(true){
     int out=encoder.dequeueOutputBuffer(info,1000);
     if(out==MediaCodec.INFO_OUTPUT_FORMAT_CHANGED){if(muxStarted)throw new Exception("Formato duplicado");muxVideo=muxer.addTrack(encoder.getOutputFormat());muxer.start();muxStarted=true;}
     else if(out>=0){if((info.flags&MediaCodec.BUFFER_FLAG_CODEC_CONFIG)==0&&info.size>0){if(!muxStarted)throw new Exception("Muxer não iniciado");ByteBuffer data=encoder.getOutputBuffer(out);data.position(info.offset);data.limit(info.offset+info.size);muxer.writeSampleData(muxVideo,data,info);}boolean done=(info.flags&MediaCodec.BUFFER_FLAG_END_OF_STREAM)!=0;encoder.releaseOutputBuffer(out,false);if(done){outputDone=true;break;}}
     else break;
    }
    if(outputDone)break;
   }
   if(!muxStarted)throw new Exception("Sem vídeo codificado");
   if(audioTrack>=0){
    extractor.selectTrack(audioTrack);
    ByteBuffer audio=ByteBuffer.allocateDirect(1024*1024);
    MediaCodec.BufferInfo sample=new MediaCodec.BufferInfo();
    while(true){audio.clear();int len=extractor.readSampleData(audio,0);if(len<0)break;sample.offset=0;sample.size=len;sample.presentationTimeUs=extractor.getSampleTime();sample.flags=extractor.getSampleFlags()&MediaCodec.BUFFER_FLAG_KEY_FRAME;muxer.writeSampleData(muxAudio,audio,sample);extractor.advance();}
   }
  }finally{
   retriever.release();extractor.release();
   if(encoder!=null){if(encoderStarted)try{encoder.stop();}catch(Exception ignored){}encoder.release();}
   if(muxer!=null){if(muxStarted)try{muxer.stop();}catch(Exception ignored){}muxer.release();}
  }
 }
 private static void toYuv420(Bitmap bitmap,ByteBuffer output,int w,int h){
  int[] pixels=new int[w*h];bitmap.getPixels(pixels,0,w,0,0,w,h);
  byte[] y=new byte[w*h],u=new byte[w*h/4],v=new byte[w*h/4];
  for(int row=0;row<h;row++)for(int col=0;col<w;col++){
   int p=pixels[row*w+col],r=(p>>16)&255,g=(p>>8)&255,b=p&255;
   int yy=((66*r+129*g+25*b+128)>>8)+16;
   y[row*w+col]=(byte)Math.max(0,Math.min(255,yy));
   if((row&1)==0&&(col&1)==0){int uu=((-38*r-74*g+112*b+128)>>8)+128;int vv=((112*r-94*g-18*b+128)>>8)+128;int idx=row/2*(w/2)+col/2;u[idx]=(byte)Math.max(0,Math.min(255,uu));v[idx]=(byte)Math.max(0,Math.min(255,vv));}
  }
  output.put(y);output.put(u);output.put(v);
 }
}
