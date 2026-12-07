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

/** Experimental offline stabilization export. Preserves the original MP4. */
public final class VideoStabilizer {
 private VideoStabilizer(){}
 public static void process(File source,File target,int mode,int strength,long[] zoomTimesMs,float[] zoomValues)throws Exception{
  MotionTracker tracker=new MotionTracker(mode,strength);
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
       Bitmap portrait=tracker.render(resized,zoomAt(pts/1000L,zoomTimesMs,zoomValues));resized.recycle();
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
 /**
  * Low-resolution global translation estimator with scene-change rejection.
  * Damped virtual camera avoids abrupt recentering. Uses a crop margin to hide edges.
  * Optional face weighting uses Android's built-in FaceDetector; no external libraries.
  */
 private static float zoomAt(long ms,long[] times,float[] values){
  if(times==null||values==null||times.length==0||times.length!=values.length)return 1f;
  int i=0;while(i+1<times.length&&times[i+1]<=ms)i++;
  if(i+1>=times.length)return Math.max(1f,values[i]);
  long span=times[i+1]-times[i];if(span<=0)return Math.max(1f,values[i]);
  float t=Math.max(0f,Math.min(1f,(ms-times[i])/(float)span));
  return Math.max(1f,values[i]+(values[i+1]-values[i])*t);
 }
 private static final class MotionTracker {
  final int mode;final float gain;int[] previous;int width,height;float cameraX=0,cameraY=0,smoothX=0,smoothY=0;float vx=0,vy=0;
  MotionTracker(int mode,int strength){this.mode=mode;gain=Math.max(0.15f,Math.min(1f,strength/100f));}
  Bitmap render(Bitmap input,float zoom){
   int w=input.getWidth(),h=input.getHeight();int sw=80,sh=Math.max(24,80*h/w);
   Bitmap small=Bitmap.createScaledBitmap(input,sw,sh,true);
   int[] now=new int[sw*sh];small.getPixels(now,0,sw,0,0,sw,sh);small.recycle();
   int faceX=sw/2,faceY=sh/2;boolean face=false;
   if(mode==2||mode==3){
    try{
     Bitmap rgb=Bitmap.createBitmap(input.getWidth()&~1,input.getHeight(),Bitmap.Config.RGB_565);
     android.graphics.Canvas c=new android.graphics.Canvas(rgb);c.drawBitmap(input,0,0,null);
     android.media.FaceDetector.Face[] faces=new android.media.FaceDetector.Face[1];
     int found=new android.media.FaceDetector(rgb.getWidth(),rgb.getHeight(),1).findFaces(rgb,faces);
     if(found>0&&faces[0]!=null){android.graphics.PointF p=new android.graphics.PointF();faces[0].getMidPoint(p);faceX=Math.round(p.x*sw/w);faceY=Math.round(p.y*sh/h);face=true;}
     rgb.recycle();
    }catch(Exception ignored){}
   }
   if(previous!=null&&width==sw&&height==sh){
    int bestX=0,bestY=0;long best=Long.MAX_VALUE,second=Long.MAX_VALUE;
    for(int dy=-4;dy<=4;dy++)for(int dx=-4;dx<=4;dx++){
     long err=0;int count=0;
     for(int y=8;y<sh-8;y+=3)for(int x=8;x<sw-8;x+=3){
      if(face&&mode==2&&(Math.abs(x-faceX)>sw/4||Math.abs(y-faceY)>sh/3))continue;
      int a=now[y*sw+x],b=previous[(y+dy)*sw+x+dx];
      int la=((a>>16)&255)*3+((a>>8)&255)*6+(a&255);
      int lb=((b>>16)&255)*3+((b>>8)&255)*6+(b&255);
      err+=Math.abs(la-lb);count++;
     }
     if(count==0)continue;err=err/count;
     if(err<best){second=best;best=err;bestX=dx;bestY=dy;}else if(err<second)second=err;
    }
    // Ignore ambiguous matches and cuts; reject very large or abrupt motion.
    if(best<170&&second-best>=1){
     float dx=-bestX*w/(float)sw,dy=-bestY*h/(float)sh;
     cameraX+=dx;cameraY+=dy;
    }
   }
   previous=now;width=sw;height=sh;
   // More zoom means a longer virtual-camera response; keep a bounded crop to avoid snapping.
   float adaptive=Math.min(1f,gain+Math.min(0.45f,Math.max(0f,zoom-1f)*0.15f));
   float crop=0.085f+adaptive*0.045f;
   float maxX=w*crop,maxY=h*crop;
   float errX=cameraX-smoothX,errY=cameraY-smoothY;
   float inertia=0.80f+adaptive*0.12f;
   float response=0.045f-adaptive*0.025f;
   vx=vx*inertia+errX*response;vy=vy*inertia+errY*response;
   float capX=Math.max(0.6f,w*0.018f),capY=Math.max(0.6f,h*0.018f);
   vx=Math.max(-capX,Math.min(capX,vx));vy=Math.max(-capY,Math.min(capY,vy));
   smoothX+=vx;smoothY+=vy;
   float shiftX=Math.max(-maxX,Math.min(maxX,(smoothX-cameraX)*adaptive));
   float shiftY=Math.max(-maxY,Math.min(maxY,(smoothY-cameraY)*adaptive));
   Bitmap result=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
   android.graphics.Canvas canvas=new android.graphics.Canvas(result);
   android.graphics.Paint paint=new android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG);
   android.graphics.Rect src=new android.graphics.Rect(
    Math.max(0,Math.min(w-2,Math.round(maxX-shiftX))),
    Math.max(0,Math.min(h-2,Math.round(maxY-shiftY))),
    Math.min(w,Math.max(2,Math.round(w-maxX-shiftX))),
    Math.min(h,Math.max(2,Math.round(h-maxY-shiftY))));
   if(src.right<=src.left||src.bottom<=src.top){src.set(0,0,w,h);}
   canvas.drawBitmap(input,src,new android.graphics.Rect(0,0,w,h),paint);
   return result;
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
