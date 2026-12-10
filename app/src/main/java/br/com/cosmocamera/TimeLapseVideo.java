package br.com.cosmocamera;

import android.graphics.Bitmap;
import android.media.Image;
import android.media.MediaCodec;
import android.media.MediaCodecInfo;
import android.media.MediaFormat;
import android.media.MediaMuxer;
import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;

final class TimeLapseVideo implements AutoCloseable {
    private final int playbackFps;
    private final int width, height;
    private final MediaCodec codec;
    private final MediaMuxer muxer;
    private final MediaCodec.BufferInfo info=new MediaCodec.BufferInfo();
    private final int[] pixels;
    private int track=-1;
    private int frames;
    private boolean ended;
    private final File file;

    TimeLapseVideo(File file,int width,int height,int playbackFps) throws IOException {
        this.playbackFps=playbackFps;
        this.width=width;
        this.height=height;
        this.file=file;
        pixels=new int[width*height];
        codec=MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC);
        MediaMuxer output=null;
        try {
            MediaFormat format=MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC,width,height);
            format.setInteger(MediaFormat.KEY_COLOR_FORMAT,MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible);
            format.setInteger(MediaFormat.KEY_BIT_RATE,4_000_000);
            format.setInteger(MediaFormat.KEY_FRAME_RATE,24);
            format.setInteger(MediaFormat.KEY_I_FRAME_INTERVAL,1);
            codec.configure(format,null,null,MediaCodec.CONFIGURE_FLAG_ENCODE);
            output=new MediaMuxer(file.getPath(),MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
            codec.start();
        } catch(IOException|RuntimeException failure) {
            codec.release();
            if(output!=null) output.release();
            throw failure;
        }
        muxer=output;
    }

    int frameCount(){ return frames; }

    void add(Bitmap bitmap) throws IOException {
        Bitmap scaled=Bitmap.createScaledBitmap(bitmap,width,height,true);
        try { scaled.getPixels(pixels,0,width,0,0,width,height); }
        finally { if(scaled!=bitmap) scaled.recycle(); }
        int index=inputSlot();
        Image image=codec.getInputImage(index);
        if(image==null) throw new IOException("Codificador sem entrada YUV");
        Image.Plane[] planes=image.getPlanes();
        ByteBuffer yPlane=planes[0].getBuffer(), uPlane=planes[1].getBuffer(), vPlane=planes[2].getBuffer();
        for(int y=0;y<height;y++) for(int x=0;x<width;x++){
            int color=pixels[y*width+x], r=color>>16&255, g=color>>8&255, b=color&255;
            yPlane.put(y*planes[0].getRowStride()+x*planes[0].getPixelStride(),
                    (byte)(16+((66*r+129*g+25*b+128)>>8)));
            if((x&1)==0&&(y&1)==0){
                int right=pixels[y*width+x+1], below=pixels[(y+1)*width+x], diagonal=pixels[(y+1)*width+x+1];
                int sumR=r+(right>>16&255)+(below>>16&255)+(diagonal>>16&255);
                int sumG=g+(right>>8&255)+(below>>8&255)+(diagonal>>8&255);
                int sumB=b+(right&255)+(below&255)+(diagonal&255);
                uPlane.put(y/2*planes[1].getRowStride()+x/2*planes[1].getPixelStride(),
                        (byte)(128+((-38*sumR-74*sumG+112*sumB+512)>>10)));
                vPlane.put(y/2*planes[2].getRowStride()+x/2*planes[2].getPixelStride(),
                        (byte)(128+((112*sumR-94*sumG-18*sumB+512)>>10)));
            }
        }
        codec.queueInputBuffer(index,0,width*height*3/2,frames*1_000_000L/playbackFps,0);
        frames++;
        drain(false);
    }

    private int inputSlot() throws IOException{
        for(int attempt=0;attempt<30;attempt++){
            int index=codec.dequeueInputBuffer(30_000);
            if(index>=0) return index;
            drain(false);
        }
        throw new IOException("Codificador ocupado");
    }

    private void drain(boolean finish) throws IOException{
        int empty=0;
        while(empty<40){
            int index=codec.dequeueOutputBuffer(info,finish?50_000:0);
            if(index==MediaCodec.INFO_TRY_AGAIN_LATER){
                if(!finish) return;
                empty++;
            }else if(index==MediaCodec.INFO_OUTPUT_FORMAT_CHANGED){
                track=muxer.addTrack(codec.getOutputFormat());
                muxer.start();
            }else if(index>=0){
                ByteBuffer data=codec.getOutputBuffer(index);
                if(info.size>0&&(info.flags&MediaCodec.BUFFER_FLAG_CODEC_CONFIG)==0&&data!=null){
                    data.position(info.offset);
                    data.limit(info.offset+info.size);
                    muxer.writeSampleData(track,data,info);
                }
                codec.releaseOutputBuffer(index,false);
                if((info.flags&MediaCodec.BUFFER_FLAG_END_OF_STREAM)!=0) return;
            }
        }
        throw new IOException("Tempo limite ao finalizar vídeo");
    }

    File finish() throws IOException{
        if(frames==0) throw new IOException("Sem quadros");
        codec.queueInputBuffer(inputSlot(),0,0,frames*1_000_000L/playbackFps,MediaCodec.BUFFER_FLAG_END_OF_STREAM);
        drain(true);
        muxer.stop();
        ended=true;
        return file;
    }

    @Override public void close(){
        try { codec.release(); }
        finally {
            try { muxer.release(); }
            finally { if(!ended) file.delete(); }
        }
    }
}
