package com.redmicam.pro;
import android.graphics.Bitmap;

/** Lightweight color-connected foreground, feathered edges and temporal stabilization. Not depth AI. */
public final class ContourBokeh {
 private ContourBokeh(){}
 public static final class Tracker {
  private byte[] previous; private int width,height; private float cx=-1,cy=-1;
  public synchronized void reset(){previous=null;cx=-1;cy=-1;width=height=0;}
  public synchronized Bitmap render(Bitmap input,float fx,float fy){
   int w=input.getWidth(),h=input.getHeight(),n=w*h;
   if(previous!=null&&(width!=w||height!=h))reset();
   int[] src=new int[n];input.getPixels(src,0,w,0,0,w,h);
   int sx=Math.max(0,Math.min(w-1,Math.round(fx*(w-1)))),sy=Math.max(0,Math.min(h-1,Math.round(fy*(h-1))));
   if(cx>=0&&cy>=0&&Math.abs(cx-sx)<w*.18f&&Math.abs(cy-sy)<h*.18f){sx=Math.round(.55f*sx+.45f*cx);sy=Math.round(.55f*sy+.45f*cy);}
   int[] seed=new int[3];int count=0;
   for(int y=Math.max(0,sy-2);y<=Math.min(h-1,sy+2);y++)for(int x=Math.max(0,sx-2);x<=Math.min(w-1,sx+2);x++){int c=src[y*w+x];seed[0]+=(c>>16)&255;seed[1]+=(c>>8)&255;seed[2]+=c&255;count++;}
   for(int i=0;i<3;i++)seed[i]/=Math.max(1,count);
   byte[] mask=new byte[n];int[] queue=new int[n];int head=0,tail=0;int start=sy*w+sx;mask[start]=1;queue[tail++]=start;
   long sumX=0,sumY=0;
   while(head<tail&&tail<n*3/5){
    int at=queue[head++],x=at%w,y=at/w;sumX+=x;sumY+=y;
    int left=x>0?at-1:-1,right=x<w-1?at+1:-1,up=y>0?at-w:-1,down=y<h-1?at+w:-1;
    int[] neighbors={left,right,up,down};
    for(int next:neighbors){if(next<0||mask[next]!=0)continue;int c=src[next],p=src[at];int dr=((c>>16)&255)-seed[0],dg=((c>>8)&255)-seed[1],db=(c&255)-seed[2];int dist=dr*dr+dg*dg+db*db;int local=Math.abs(((c>>16)&255)-((p>>16)&255))+Math.abs(((c>>8)&255)-((p>>8)&255))+Math.abs((c&255)-(p&255));if(dist<4100&&local<105){mask[next]=1;queue[tail++]=next;}}
   }
   if(tail<n/150||tail>n*55/100){previous=null;cx=cy=-1;return input.copy(Bitmap.Config.ARGB_8888,false);}
   cx=.65f*sx+.35f*(sumX/Math.max(1,head));cy=.65f*sy+.35f*(sumY/Math.max(1,head));
   int bw=Math.max(1,w/12),bh=Math.max(1,h/12);Bitmap small=Bitmap.createScaledBitmap(input,bw,bh,true);Bitmap blurred=Bitmap.createScaledBitmap(small,w,h,true);small.recycle();int[] bg=new int[n];blurred.getPixels(bg,0,w,0,0,w,h);blurred.recycle();
   byte[] nextAlpha=new byte[n];int[] out=new int[n];
   for(int y=0;y<h;y++)for(int x=0;x<w;x++){
    int sum=0,weight=0;for(int dy=-3;dy<=3;dy++)for(int dx=-3;dx<=3;dx++){int xx=x+dx,yy=y+dy;if(xx>=0&&xx<w&&yy>=0&&yy<h){sum+=mask[yy*w+xx];weight++;}}
    int alpha=255*sum/Math.max(1,weight),idx=y*w+x;
    if(previous!=null)alpha=(alpha*2+(previous[idx]&255)*3)/5;
    nextAlpha[idx]=(byte)alpha;
    int a=src[idx],b=bg[idx];int rr=(((a>>16)&255)*alpha+((b>>16)&255)*(255-alpha))/255,gg=(((a>>8)&255)*alpha+((b>>8)&255)*(255-alpha))/255,bb=((a&255)*alpha+(b&255)*(255-alpha))/255;
    out[idx]=0xff000000|(rr<<16)|(gg<<8)|bb;
   }
   previous=nextAlpha;width=w;height=h;
   Bitmap result=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);result.setPixels(out,0,w,0,0,w,h);return result;
  }
 }
 public static Bitmap render(Bitmap input,float fx,float fy){return new Tracker().render(input,fx,fy);}
}
