package com.redmicam.pro;
import android.graphics.Bitmap;
import android.opengl.EGL14;
import android.opengl.EGLConfig;
import android.opengl.EGLContext;
import android.opengl.EGLDisplay;
import android.opengl.EGLSurface;
import android.opengl.GLES20;
import android.opengl.GLUtils;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;

/** Offscreen OpenGL ES 2.0 photographic upscaler with mild GPU sharpening and tone mapping. */
public final class GPUPhotoProcessor {
 private static final String VS="attribute vec2 aPos; attribute vec2 aUv; varying vec2 uv; void main(){gl_Position=vec4(aPos,0.,1.);uv=aUv;}";
 private static final String FS="precision highp float; varying vec2 uv; uniform sampler2D tex; uniform vec2 pixel; void main(){vec3 c=texture2D(tex,uv).rgb; vec3 n=texture2D(tex,uv+vec2(0.,pixel.y)).rgb; vec3 s=texture2D(tex,uv-vec2(0.,pixel.y)).rgb; vec3 e=texture2D(tex,uv+vec2(pixel.x,0.)).rgb; vec3 w=texture2D(tex,uv-vec2(pixel.x,0.)).rgb; vec3 detail=c*5.-n-s-e-w; c=clamp(c+detail*0.12,0.,1.);c=c/(c+vec3(0.12));c=pow(c,vec3(0.96));gl_FragColor=vec4(c,1.);}";
 private static int shader(int type,String src){int s=GLES20.glCreateShader(type);GLES20.glShaderSource(s,src);GLES20.glCompileShader(s);int[] ok=new int[1];GLES20.glGetShaderiv(s,GLES20.GL_COMPILE_STATUS,ok,0);if(ok[0]==0)throw new RuntimeException(GLES20.glGetShaderInfoLog(s));return s;}
 public static Bitmap process(Bitmap input,int width,int height){
  width=Math.max(1,Math.min(width,4096));height=Math.max(1,Math.min(height,4096));
  EGLDisplay display=EGL14.EGL_NO_DISPLAY;EGLContext context=EGL14.EGL_NO_CONTEXT;EGLSurface surface=EGL14.EGL_NO_SURFACE;
  try{
   display=EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY);int[] version=new int[2];if(!EGL14.eglInitialize(display,version,0,version,1))throw new RuntimeException("EGL initialize");
   int[] configAttr={EGL14.EGL_RENDERABLE_TYPE,4,EGL14.EGL_SURFACE_TYPE,EGL14.EGL_PBUFFER_BIT,EGL14.EGL_RED_SIZE,8,EGL14.EGL_GREEN_SIZE,8,EGL14.EGL_BLUE_SIZE,8,EGL14.EGL_ALPHA_SIZE,8,EGL14.EGL_NONE};EGLConfig[] configs=new EGLConfig[1];int[] count=new int[1];if(!EGL14.eglChooseConfig(display,configAttr,0,configs,0,1,count,0)||count[0]==0)throw new RuntimeException("EGL config");
   context=EGL14.eglCreateContext(display,configs[0],EGL14.EGL_NO_CONTEXT,new int[]{EGL14.EGL_CONTEXT_CLIENT_VERSION,2,EGL14.EGL_NONE},0);
   surface=EGL14.eglCreatePbufferSurface(display,configs[0],new int[]{EGL14.EGL_WIDTH,width,EGL14.EGL_HEIGHT,height,EGL14.EGL_NONE},0);
   if(!EGL14.eglMakeCurrent(display,surface,surface,context))throw new RuntimeException("EGL current");
   int program=GLES20.glCreateProgram();int v=shader(GLES20.GL_VERTEX_SHADER,VS),f=shader(GLES20.GL_FRAGMENT_SHADER,FS);GLES20.glAttachShader(program,v);GLES20.glAttachShader(program,f);GLES20.glLinkProgram(program);int[] linked=new int[1];GLES20.glGetProgramiv(program,GLES20.GL_LINK_STATUS,linked,0);if(linked[0]==0)throw new RuntimeException(GLES20.glGetProgramInfoLog(program));GLES20.glUseProgram(program);
   int[] tex=new int[1];GLES20.glGenTextures(1,tex,0);GLES20.glBindTexture(GLES20.GL_TEXTURE_2D,tex[0]);GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D,GLES20.GL_TEXTURE_MIN_FILTER,GLES20.GL_LINEAR);GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D,GLES20.GL_TEXTURE_MAG_FILTER,GLES20.GL_LINEAR);GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D,GLES20.GL_TEXTURE_WRAP_S,GLES20.GL_CLAMP_TO_EDGE);GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D,GLES20.GL_TEXTURE_WRAP_T,GLES20.GL_CLAMP_TO_EDGE);GLUtils.texImage2D(GLES20.GL_TEXTURE_2D,0,input,0);
   float[] quad={-1,-1,0,1, 1,-1,1,1, -1,1,0,0, 1,1,1,0};FloatBuffer data=ByteBuffer.allocateDirect(quad.length*4).order(ByteOrder.nativeOrder()).asFloatBuffer();data.put(quad).position(0);
   int pos=GLES20.glGetAttribLocation(program,"aPos"),uv=GLES20.glGetAttribLocation(program,"aUv");GLES20.glEnableVertexAttribArray(pos);GLES20.glEnableVertexAttribArray(uv);data.position(0);GLES20.glVertexAttribPointer(pos,2,GLES20.GL_FLOAT,false,16,data);data.position(2);GLES20.glVertexAttribPointer(uv,2,GLES20.GL_FLOAT,false,16,data);GLES20.glUniform2f(GLES20.glGetUniformLocation(program,"pixel"),1f/input.getWidth(),1f/input.getHeight());
   GLES20.glViewport(0,0,width,height);GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP,0,4);ByteBuffer pixels=ByteBuffer.allocateDirect(width*height*4).order(ByteOrder.nativeOrder());GLES20.glReadPixels(0,0,width,height,GLES20.GL_RGBA,GLES20.GL_UNSIGNED_BYTE,pixels);
   int[] rgba=new int[width*height];for(int y=0;y<height;y++)for(int x=0;x<width;x++){int i=((height-1-y)*width+x)*4;int rr=pixels.get(i)&255,gg=pixels.get(i+1)&255,bb=pixels.get(i+2)&255,aa=pixels.get(i+3)&255;rgba[y*width+x]=(aa<<24)|(rr<<16)|(gg<<8)|bb;}
   Bitmap result=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888);result.setPixels(rgba,0,width,0,0,width,height);GLES20.glDeleteTextures(1,tex,0);GLES20.glDeleteProgram(program);GLES20.glDeleteShader(v);GLES20.glDeleteShader(f);return result;
  }catch(Exception e){return input;}finally{if(display!=EGL14.EGL_NO_DISPLAY){EGL14.eglMakeCurrent(display,EGL14.EGL_NO_SURFACE,EGL14.EGL_NO_SURFACE,EGL14.EGL_NO_CONTEXT);if(surface!=EGL14.EGL_NO_SURFACE)EGL14.eglDestroySurface(display,surface);if(context!=EGL14.EGL_NO_CONTEXT)EGL14.eglDestroyContext(display,context);EGL14.eglTerminate(display);}}
 }
}