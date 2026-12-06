package com.redmicam.pro;
import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.graphics.SurfaceTexture;
import android.hardware.camera2.*;
import android.hardware.camera2.params.StreamConfigurationMap;
import android.media.MediaRecorder;
import android.os.Bundle;
import android.os.Environment;
import android.util.Size;
import android.view.*;
import android.widget.*;
import java.io.File;
import java.util.*;

public class MainActivity extends Activity {
 TextureView preview; TextView status; Button record,flip,eisButton; SeekBar zoomBar;
 CameraManager manager; CameraDevice camera; CameraCaptureSession session; MediaRecorder recorder;
 Surface previewSurface,recordSurface; String cameraId; File output;
 boolean recording=false,front=false,eisOn=true,eisAvailable=false; float zoom=1,maxZoom=1;
 Size size=new Size(1920,1080); int orientation=90;
 void message(String s){runOnUiThread(()->status.setText(s));}
 @Override public void onCreate(Bundle b){super.onCreate(b);
  getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
  LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setBackgroundColor(0xff111111);
  preview=new TextureView(this);root.addView(preview,new LinearLayout.LayoutParams(-1,0,1));
  status=new TextView(this);status.setTextColor(-1);status.setPadding(16,12,16,12);status.setText("Aguardando câmera");root.addView(status);
  zoomBar=new SeekBar(this);zoomBar.setMax(100);root.addView(zoomBar);
  zoomBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar b,int p,boolean u){zoom=1+(maxZoom-1)*p/100f;if(u)repeat();}public void onStartTrackingTouch(SeekBar b){}public void onStopTrackingTouch(SeekBar b){}});
  LinearLayout controls=new LinearLayout(this);root.addView(controls);
  record=new Button(this);record.setText("GRAVAR");controls.addView(record,new LinearLayout.LayoutParams(0,-2,1));record.setOnClickListener(v->{if(recording)stop();else start();});
  flip=new Button(this);flip.setText("CÂMERA");controls.addView(flip,new LinearLayout.LayoutParams(0,-2,1));flip.setOnClickListener(v->{if(!recording){front=!front;close();open();}});
  eisButton=new Button(this);eisButton.setText("EIS");controls.addView(eisButton,new LinearLayout.LayoutParams(0,-2,1));eisButton.setOnClickListener(v->{eisOn=!eisOn;repeat();message("EIS "+(eisOn?"solicitada":"desligada"));});
  setContentView(root);manager=(CameraManager)getSystemService(CAMERA_SERVICE);
  preview.setSurfaceTextureListener(new TextureView.SurfaceTextureListener(){public void onSurfaceTextureAvailable(SurfaceTexture t,int w,int h){permissions();}public void onSurfaceTextureSizeChanged(SurfaceTexture t,int w,int h){}public boolean onSurfaceTextureDestroyed(SurfaceTexture t){close();return true;}public void onSurfaceTextureUpdated(SurfaceTexture t){}});
 }
 void permissions(){if(checkSelfPermission(Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED||checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{Manifest.permission.CAMERA,Manifest.permission.RECORD_AUDIO},1);}else open();}
 @Override public void onRequestPermissionsResult(int code,String[] p,int[] g){super.onRequestPermissionsResult(code,p,g);if(code==1){if(g.length==2&&g[0]==0&&g[1]==0)open();else message("Permissões necessárias");}}
 void open(){try{
  cameraId=null;
  for(String id:manager.getCameraIdList()){CameraCharacteristics c=manager.getCameraCharacteristics(id);Integer f=c.get(CameraCharacteristics.LENS_FACING);if(f!=null&&f==(front?CameraCharacteristics.LENS_FACING_FRONT:CameraCharacteristics.LENS_FACING_BACK)){cameraId=id;break;}}
  if(cameraId==null){message("Câmera indisponível");return;}
  CameraCharacteristics c=manager.getCameraCharacteristics(cameraId);
  Integer o=c.get(CameraCharacteristics.SENSOR_ORIENTATION);orientation=o==null?90:o;
  Float z=c.get(CameraCharacteristics.SCALER_AVAILABLE_MAX_DIGITAL_ZOOM);maxZoom=z==null?1:z;
  int[] modes=c.get(CameraCharacteristics.CONTROL_AVAILABLE_VIDEO_STABILIZATION_MODES);eisAvailable=false;
  if(modes!=null)for(int m:modes)if(m==CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE_ON)eisAvailable=true;
  StreamConfigurationMap map=c.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP);Size[] sizes=map==null?null:map.getOutputSizes(MediaRecorder.class);
  size=null;if(sizes!=null){for(Size s:sizes)if(s.getWidth()==1920&&s.getHeight()==1080)size=s;
   if(size==null)for(Size s:sizes)if(s.getWidth()<=1920&&s.getHeight()<=1080&&(size==null||s.getWidth()*s.getHeight()>size.getWidth()*size.getHeight()))size=s;}
  if(size==null){message("Sem resolução suportada");return;}
  message(size+" • EIS "+(eisAvailable?"disponível":"indisponível"));
  if(checkSelfPermission(Manifest.permission.CAMERA)==PackageManager.PERMISSION_GRANTED)
   manager.openCamera(cameraId,new CameraDevice.StateCallback(){public void onOpened(CameraDevice d){camera=d;configure(false);}public void onDisconnected(CameraDevice d){d.close();camera=null;}public void onError(CameraDevice d,int e){d.close();camera=null;message("Erro de câmera "+e);}},null);
 }catch(Exception e){message("Falha: "+e.getMessage());}}
 void close(){try{if(session!=null){session.close();session=null;}if(camera!=null){camera.close();camera=null;}if(previewSurface!=null){previewSurface.release();previewSurface=null;}}catch(Exception ignored){}}
 void apply(CaptureRequest.Builder b){b.set(CaptureRequest.CONTROL_AF_MODE,CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_VIDEO);
  if(eisAvailable)b.set(CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE,eisOn?CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE_ON:CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE_OFF);
  try{android.graphics.Rect a=manager.getCameraCharacteristics(cameraId).get(CameraCharacteristics.SENSOR_INFO_ACTIVE_ARRAY_SIZE);
   if(a!=null&&zoom>1){int w=(int)(a.width()/zoom),h=(int)(a.height()/zoom);b.set(CaptureRequest.SCALER_CROP_REGION,new android.graphics.Rect(a.centerX()-w/2,a.centerY()-h/2,a.centerX()+w/2,a.centerY()+h/2));}}catch(Exception ignored){}
 }
 void repeat(){try{if(camera==null||session==null||previewSurface==null)return;CaptureRequest.Builder b=camera.createCaptureRequest(recording?CameraDevice.TEMPLATE_RECORD:CameraDevice.TEMPLATE_PREVIEW);b.addTarget(previewSurface);if(recording&&recordSurface!=null)b.addTarget(recordSurface);apply(b);session.setRepeatingRequest(b.build(),null,null);}catch(Exception e){message("Controle indisponível");}}
 void configure(boolean video){if(camera==null||!preview.isAvailable())return;try{
  if(session!=null){session.close();session=null;}
  SurfaceTexture t=preview.getSurfaceTexture();t.setDefaultBufferSize(size.getWidth(),size.getHeight());
  if(previewSurface!=null)previewSurface.release();previewSurface=new Surface(t);
  ArrayList<Surface> surfaces=new ArrayList<>();surfaces.add(previewSurface);if(video&&recordSurface!=null)surfaces.add(recordSurface);
  camera.createCaptureSession(surfaces,new CameraCaptureSession.StateCallback(){public void onConfigured(CameraCaptureSession s){session=s;try{
   CaptureRequest.Builder b=camera.createCaptureRequest(video?CameraDevice.TEMPLATE_RECORD:CameraDevice.TEMPLATE_PREVIEW);b.addTarget(previewSurface);if(video)b.addTarget(recordSurface);apply(b);s.setRepeatingRequest(b.build(),null,null);
   if(video){recorder.start();recording=true;runOnUiThread(()->{record.setText("PARAR");flip.setEnabled(false);message("Gravando");});}
  }catch(Exception e){message("Falha de gravação: "+e.getMessage());if(video)stop();}}
  public void onConfigureFailed(CameraCaptureSession s){message("Configuração não suportada");if(video)stop();}},null);
 }catch(Exception e){message("Erro: "+e.getMessage());}}
 void start(){try{
  File dir=new File(getExternalFilesDir(Environment.DIRECTORY_MOVIES),"Reels");dir.mkdirs();output=new File(dir,"RedmiCam_"+System.currentTimeMillis()+".mp4");
  recorder=new MediaRecorder();recorder.setAudioSource(MediaRecorder.AudioSource.MIC);recorder.setVideoSource(MediaRecorder.VideoSource.SURFACE);
  recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);recorder.setVideoEncoder(MediaRecorder.VideoEncoder.H264);recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
  recorder.setVideoSize(size.getWidth(),size.getHeight());recorder.setVideoFrameRate(30);recorder.setVideoEncodingBitRate(12000000);
  recorder.setAudioEncodingBitRate(128000);recorder.setAudioSamplingRate(44100);
  int d=new int[]{0,90,180,270}[getWindowManager().getDefaultDisplay().getRotation()];
  recorder.setOrientationHint(front?(orientation+d)%360:(orientation-d+360)%360);
  recorder.setOutputFile(output.getAbsolutePath());recorder.prepare();recordSurface=recorder.getSurface();configure(true);
 }catch(Exception e){message("Não foi possível iniciar: "+e.getMessage());releaseRecorder();configure(false);}}
 void releaseRecorder(){try{if(recorder!=null){recorder.reset();recorder.release();}}catch(Exception ignored){}recorder=null;recordSurface=null;}
 void stop(){boolean valid=recording;recording=false;try{if(session!=null){session.stopRepeating();session.abortCaptures();}}catch(Exception ignored){}
  try{if(recorder!=null&&valid)recorder.stop();}catch(Exception e){valid=false;message("Vídeo inválido");}
  releaseRecorder();if(!valid&&output!=null)output.delete();record.setText("GRAVAR");flip.setEnabled(true);
  configure(false);if(valid&&output!=null)message("Salvo: "+output.getAbsolutePath());
 }
 @Override protected void onPause(){super.onPause();if(recording)stop();close();}
 @Override protected void onResume(){super.onResume();if(preview!=null&&preview.isAvailable())permissions();}
}
