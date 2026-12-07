package com.redmicam.pro;
import android.Manifest;
import android.content.ContentValues;
import android.content.ContentResolver;
import android.provider.MediaStore;
import android.net.Uri;
import android.os.Build;
import java.io.FileInputStream;
import java.io.OutputStream;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.Matrix;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.graphics.SurfaceTexture;
import android.hardware.camera2.*;
import android.hardware.camera2.params.StreamConfigurationMap;
import android.hardware.camera2.params.MeteringRectangle;
import android.media.MediaRecorder;
import android.os.Bundle;
import android.os.Environment;
import android.util.Size;
import android.view.*;
import android.widget.*;
import java.io.File;
import java.util.*;

public class MainActivity extends Activity {
 TextureView preview; TextView status; Button record,flip,eisButton,settingsButton; SeekBar zoomBar;
 CameraManager manager; CameraDevice camera; CameraCaptureSession session; MediaRecorder recorder;
 Surface previewSurface,recordSurface; String cameraId; File output;
 boolean recording=false,front=false,eisOn=true,eisAvailable=false,oisAvailable=false; int stabilizationMode=0; float zoom=1,maxZoom=1;
 Size size=new Size(1920,1080); int orientation=90; TextView zoomLabel,qualityLabel,recordTimer; long recordingStarted=0; android.os.Handler uiHandler=new android.os.Handler(android.os.Looper.getMainLooper()); LinearLayout zoomPresets; android.widget.FrameLayout viewfinder; TextView focusMarker; android.graphics.Rect focusArea; boolean focusLocked=false,aeLocked=false; int noiseMode=1,whiteBalance=0,sharpnessMode=1,colorProfile=0,performanceProfile=0; CameraCharacteristics activeCharacteristics; boolean gridEnabled=true,torchOn=false,flashAvailable=false; Button torchButton; View zoomDial; int bitrate=20000000; boolean lowLightAuto=false; long lastExposureGesture=0; int fps=30; boolean fps60Available=false; int exposure=0, effect=0; boolean beauty=false; boolean highQuality=true; boolean initializing=false,nightMode=false,proVisible=false,thermalSaving=false; int thermalStatus=0; boolean autoNight=false; LinearLayout proPanel; TextView thermalLabel; float touchStartX,touchStartY; long lastZoomUpdate=0;
 void message(String s){runOnUiThread(()->status.setText(s));}
 @Override public void onCreate(Bundle b){super.onCreate(b);
  getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
  android.widget.FrameLayout screen=new android.widget.FrameLayout(this);screen.setBackgroundColor(0xff050505);
  LinearLayout root=new LinearLayout(this);root.setOrientation(1);screen.addView(root,new android.widget.FrameLayout.LayoutParams(-1,-1));
  LinearLayout header=new LinearLayout(this);header.setPadding(dp(18),dp(12),dp(12),dp(10));header.setBackgroundColor(0xff080a0f);header.setGravity(Gravity.CENTER_VERTICAL);
  TextView title=new TextView(this);title.setText("R  /  REDMICAM");title.setTextColor(Color.WHITE);title.setTypeface(null,Typeface.BOLD);title.setTextSize(19);title.setLetterSpacing(0.10f);header.addView(title,new LinearLayout.LayoutParams(0,-2,1));
  qualityLabel=new TextView(this);qualityLabel.setText("FHD · 30");qualityLabel.setTextColor(0xffffd45e);qualityLabel.setTextSize(13);header.addView(qualityLabel);settingsButton=new Button(this);settingsButton.setText("⚙");settingsButton.setTextSize(24);settingsButton.setTextColor(Color.WHITE);settingsButton.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xff24262c));header.addView(settingsButton,new LinearLayout.LayoutParams(dp(48),dp(48)));settingsButton.setOnClickListener(v->showSettings());root.addView(header);
  viewfinder=new android.widget.FrameLayout(this);root.addView(viewfinder,new LinearLayout.LayoutParams(-1,0,1));preview=new TextureView(this);viewfinder.addView(preview,new android.widget.FrameLayout.LayoutParams(-1,-1));android.view.View gridOverlay=new android.view.View(this){android.graphics.Paint p=new android.graphics.Paint(3);protected void onDraw(android.graphics.Canvas c){super.onDraw(c);if(!gridEnabled)return;p.setColor(0x66ffffff);p.setStrokeWidth(1);for(int i=1;i<3;i++){float x=getWidth()*i/3f,y=getHeight()*i/3f;c.drawLine(x,0,x,getHeight(),p);c.drawLine(0,y,getWidth(),y,p);}}};gridOverlay.setTag("grid");viewfinder.addView(gridOverlay,new android.widget.FrameLayout.LayoutParams(-1,-1));
  focusMarker=new TextView(this);focusMarker.setText("⊕");focusMarker.setTextSize(44);focusMarker.setTextColor(0xffffd34f);focusMarker.setGravity(Gravity.CENTER);focusMarker.setVisibility(View.GONE);android.widget.FrameLayout.LayoutParams fm=new android.widget.FrameLayout.LayoutParams(70,70);viewfinder.addView(focusMarker,fm);
  preview.setOnTouchListener((v,e)->{if(e.getAction()==MotionEvent.ACTION_DOWN){touchStartX=e.getX();touchStartY=e.getY();return true;}if(e.getAction()==MotionEvent.ACTION_MOVE){float delta=touchStartY-e.getY();if(Math.abs(delta)>12&&focusMarker.getVisibility()==View.VISIBLE){adjustExposure(delta);touchStartY=e.getY();}return true;}if(e.getAction()==MotionEvent.ACTION_UP){if(Math.abs(e.getX()-touchStartX)<25&&Math.abs(e.getY()-touchStartY)<25)tapFocus(e.getX(),e.getY());return true;}return true;});
  preview.setOnLongClickListener(v->{aeLocked=!aeLocked;repeat();message(aeLocked?"AE LOCK · exposição travada":"Exposição automática ativada");return true;});
  LinearLayout bottom=new LinearLayout(this);bottom.setPadding(dp(12),dp(6),dp(12),dp(12));bottom.setOrientation(1);bottom.setBackgroundColor(0xff080a0f);root.addView(bottom);
  status=new TextView(this);status.setTextColor(0xffa5aab0);status.setTextSize(11);status.setText("Preparando câmera");status.setGravity(Gravity.CENTER);bottom.addView(status);status.setText("●  PRONTO PARA FILMAR");
  LinearLayout shortcuts=new LinearLayout(this);shortcuts.setGravity(Gravity.CENTER);shortcuts.setVisibility(View.GONE);bottom.addView(shortcuts,new LinearLayout.LayoutParams(-1,54));
  addShortcut(shortcuts,"☼  EXP.",()->showExposure());addShortcut(shortcuts,"◉  COR",()->showProfiles());addShortcut(shortcuts,"▣  ESTAB.",()->showStabilization());addShortcut(shortcuts,"HD  QUAL.",()->showQuality());addShortcut(shortcuts,"FPS",()->showFps());
  LinearLayout proTools=new LinearLayout(this);proTools.setGravity(Gravity.CENTER);proPanel=proTools;proTools.setVisibility(View.GONE);bottom.addView(proTools,new LinearLayout.LayoutParams(-1,55));addShortcut(proTools,"PERFIL",()->showPerformance());addShortcut(proTools,"FOCO",()->showFocus());addShortcut(proTools,"WB",()->showWhiteBalance());addShortcut(proTools,"NITIDEZ",()->showSharpness());addShortcut(proTools,"AE LOCK",()->{aeLocked=!aeLocked;repeat();message(aeLocked?"Exposição travada":"Exposição automática");});
  torchButton=new Button(this);torchButton.setText("⚡");torchButton.setAllCaps(false);torchButton.setTextColor(Color.WHITE);torchButton.setTextSize(19);torchButton.setBackground(pill(0xee151922,dp(16),0x88ffffff));android.widget.FrameLayout.LayoutParams tp=new android.widget.FrameLayout.LayoutParams(dp(58),dp(58),Gravity.TOP|Gravity.LEFT);tp.leftMargin=dp(12);tp.topMargin=dp(12);viewfinder.addView(torchButton,tp);torchButton.setOnClickListener(v->toggleTorch());
  zoomPresets=new LinearLayout(this);zoomPresets.setGravity(Gravity.CENTER);zoomPresets.setOrientation(LinearLayout.VERTICAL);zoomPresets.setPadding(5,8,5,8);zoomPresets.setBackground(makeCircle(0xcc101319));android.widget.FrameLayout.LayoutParams zv=new android.widget.FrameLayout.LayoutParams(72,-2,Gravity.RIGHT|Gravity.CENTER_VERTICAL);zv.rightMargin=10;viewfinder.addView(zoomPresets,zv);zoomPresets.setVisibility(View.GONE);
  zoomDial=new View(this){android.graphics.Paint p=new android.graphics.Paint(3);protected void onDraw(android.graphics.Canvas c){super.onDraw(c);float cx=getWidth()/2f,top=dp(40),bottom=getHeight()-dp(40);p.setColor(0x990d1015);p.setStrokeWidth(dp(16));p.setStrokeCap(android.graphics.Paint.Cap.ROUND);c.drawLine(cx,top,cx,bottom,p);p.setColor(0x88ffffff);p.setStrokeWidth(3);c.drawLine(cx,top,cx,bottom,p);float fraction=maxZoom<=1?0:(zoom-1)/(maxZoom-1);float cy=bottom-fraction*(bottom-top);p.setColor(0xffffd34f);c.drawCircle(cx,cy,dp(28),p);p.setColor(Color.BLACK);p.setTextSize(19);p.setTypeface(Typeface.DEFAULT_BOLD);p.setTextAlign(android.graphics.Paint.Align.CENTER);c.drawText(String.format(java.util.Locale.US,"%.1f",zoom),cx,cy+5,p);p.setColor(Color.WHITE);p.setTextSize(15);c.drawText(String.format(java.util.Locale.US,"%.0f×",maxZoom),cx,26,p);c.drawText("1×",cx,getHeight()-12,p);}public boolean onTouchEvent(android.view.MotionEvent e){if(e.getAction()==MotionEvent.ACTION_DOWN||e.getAction()==MotionEvent.ACTION_MOVE){float fraction=1f-(e.getY()-dp(40))/Math.max(1f,getHeight()-dp(80));fraction=Math.max(0,Math.min(1,fraction));zoom=Math.max(1,1+(maxZoom-1)*fraction);invalidate();long now=android.os.SystemClock.uptimeMillis();if(now-lastZoomUpdate>55){lastZoomUpdate=now;repeat();if(zoom>2.5f&&status!=null)message("Zoom digital alto · detalhes podem diminuir");}return true;}return e.getAction()==MotionEvent.ACTION_UP;}};
  android.widget.FrameLayout.LayoutParams dialParams=new android.widget.FrameLayout.LayoutParams(dp(94),dp(310),Gravity.RIGHT|Gravity.CENTER_VERTICAL);dialParams.rightMargin=dp(3);viewfinder.addView(zoomDial,dialParams);
  zoomLabel=new TextView(this);zoomLabel.setText("1.0×");zoomLabel.setTextColor(Color.WHITE);zoomLabel.setTextSize(14);zoomLabel.setGravity(Gravity.CENTER);bottom.addView(zoomLabel);zoomLabel.setVisibility(View.GONE);
  zoomBar=new SeekBar(this);zoomBar.setMax(100);bottom.addView(zoomBar);zoomBar.setVisibility(View.GONE);
  zoomBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar b,int p,boolean u){zoom=1+(maxZoom-1)*p/100f;zoomLabel.setText(String.format(java.util.Locale.US,"%.1f×",zoom));if(u)repeat();}public void onStartTrackingTouch(SeekBar b){}public void onStopTrackingTouch(SeekBar b){}});
  LinearLayout utility=new LinearLayout(this);utility.setGravity(Gravity.CENTER);bottom.addView(utility,new LinearLayout.LayoutParams(-1,dp(46)));addShortcut(utility,"☾ NOITE",()->toggleNight());addShortcut(utility,"PRO  ▾",()->{proVisible=!proVisible;proPanel.setVisibility(proVisible?View.VISIBLE:View.GONE);message(proVisible?"Controles Pro abertos":"Controles Pro recolhidos");});thermalLabel=new TextView(this);thermalLabel.setText("TÉRMICO · NORMAL");thermalLabel.setGravity(Gravity.CENTER);thermalLabel.setTextColor(0xffa5aab0);thermalLabel.setTextSize(10);utility.addView(thermalLabel,new LinearLayout.LayoutParams(0,-2,1));addShortcut(utility,"AJUSTES",()->{shortcuts.setVisibility(shortcuts.getVisibility()==View.VISIBLE?View.GONE:View.VISIBLE);});
  TextView modeTitle=new TextView(this);modeTitle.setText("VIDEO    /    CAMERA 2");modeTitle.setLetterSpacing(0.18f);modeTitle.setTextColor(0xffffd34f);modeTitle.setTextSize(13);modeTitle.setGravity(Gravity.CENTER);modeTitle.setPadding(0,5,0,5);bottom.addView(modeTitle);
  LinearLayout controls=new LinearLayout(this);controls.setGravity(Gravity.CENTER);bottom.addView(controls);
  Button gallery=new Button(this);gallery.setText("▣");gallery.setAllCaps(false);gallery.setTextSize(12);gallery.setTextColor(Color.WHITE);gallery.setGravity(Gravity.CENTER);gallery.setMinHeight(0);gallery.setPadding(0,0,0,0);gallery.setBackground(pill(0xff222731,dp(20),0x443c4555));controls.addView(gallery,new LinearLayout.LayoutParams(0,dp(64),1));gallery.setOnClickListener(v->openGallery());
  flip=new Button(this);flip.setText("↻");flip.setAllCaps(false);flip.setTextSize(12);flip.setGravity(Gravity.CENTER);flip.setMinHeight(0);flip.setPadding(0,0,0,0);flip.setTextColor(Color.WHITE);flip.setBackground(pill(0xff222731,dp(20),0x443c4555));controls.addView(flip,new LinearLayout.LayoutParams(0,76,1));flip.setOnClickListener(v->{if(!recording){front=!front;close();open();}});
  record=new Button(this);record.setText("●");record.setAllCaps(false);record.setTextSize(32);record.setTextColor(Color.WHITE);record.setGravity(Gravity.CENTER);record.setMinHeight(0);record.setPadding(0,0,0,0);record.setBackground(pill(0xffed3850,dp(50),0xffff8796));controls.addView(record,new LinearLayout.LayoutParams(0,dp(72),1));record.setOnClickListener(v->{if(recording)stop();else start();});
  eisButton=new Button(this);eisButton.setText("ESTAB");eisButton.setTextSize(11);eisButton.setAllCaps(false);eisButton.setGravity(Gravity.CENTER);eisButton.setMinHeight(0);eisButton.setPadding(0,0,0,0);eisButton.setTextColor(Color.WHITE);eisButton.setBackground(pill(0xff222731,dp(20),0x443c4555));controls.addView(eisButton,new LinearLayout.LayoutParams(0,76,1));
  eisButton.setOnClickListener(v->showStabilization());
  recordTimer=new TextView(this);recordTimer.setText("● 00:00  ·  PRONTO");recordTimer.setTextColor(0xffe8edf3);recordTimer.setGravity(Gravity.CENTER);recordTimer.setTextSize(14);recordTimer.setLetterSpacing(0.12f);recordTimer.setPadding(0,9,0,5);bottom.addView(recordTimer);
  TextView buildMark=new TextView(this);buildMark.setText("REDMICAM  /  PRO   •   1.8");buildMark.setTextSize(10);buildMark.setTextColor(0xff7de0cb);buildMark.setGravity(Gravity.CENTER);bottom.addView(buildMark);
  setContentView(screen);manager=(CameraManager)getSystemService(CAMERA_SERVICE);uiHandler.postDelayed(thermalCheck,5000);
  preview.setSurfaceTextureListener(new TextureView.SurfaceTextureListener(){public void onSurfaceTextureAvailable(SurfaceTexture t,int w,int h){permissions();}public void onSurfaceTextureSizeChanged(SurfaceTexture t,int w,int h){}public boolean onSurfaceTextureDestroyed(SurfaceTexture t){close();return true;}public void onSurfaceTextureUpdated(SurfaceTexture t){}});
 }
 int dp(float n){return (int)(getResources().getDisplayMetrics().density*n+0.5f);}
 android.graphics.drawable.GradientDrawable pill(int color,int radius,int stroke){android.graphics.drawable.GradientDrawable d=new android.graphics.drawable.GradientDrawable();d.setColor(color);d.setCornerRadius(radius);d.setStroke(dp(1),stroke);return d;}
 void addShortcut(LinearLayout parent,String label,Runnable action){TextView b=new TextView(this);b.setText(label);b.setTextSize(11);b.setTypeface(null,Typeface.BOLD);b.setGravity(Gravity.CENTER);b.setTextColor(Color.WHITE);b.setBackground(pill(0xff1b2029,dp(12),0x55434b5a));b.setPadding(2,2,2,2);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(44),1);p.setMargins(3,3,3,3);parent.addView(b,p);b.setOnClickListener(v->action.run());}
 void updateQualityLabel(){qualityLabel.setText(size.getHeight()+"p · "+fps+"fps · "+bitrate/1000000+"M");}
 void openGallery(){try{android.content.Intent i=new android.content.Intent(android.content.Intent.ACTION_VIEW,MediaStore.Video.Media.EXTERNAL_CONTENT_URI);i.setType("video/*");startActivity(i);}catch(Exception e){try{android.content.Intent i=new android.content.Intent(android.content.Intent.ACTION_VIEW);i.setDataAndType(MediaStore.Video.Media.EXTERNAL_CONTENT_URI,"video/*");startActivity(i);}catch(Exception ex){message("Nenhum app de galeria disponível");}}}
 void showFps(){new android.app.AlertDialog.Builder(this).setTitle("Quadros por segundo").setSingleChoiceItems(new String[]{"30 FPS · padrão","60 FPS · "+(fps60Available?"disponível":"indisponível")},fps==60?1:0,(d,n)->{if(recording){message("Pare a gravação para alterar FPS");d.dismiss();return;}if(n==1&&!fps60Available){message("60 FPS não suportado para esta câmera em "+size);d.dismiss();return;}fps=n==1?60:30;updateQualityLabel();d.dismiss();}).setNegativeButton("Fechar",null).show();}
 void showQuality(){new android.app.AlertDialog.Builder(this).setTitle("Qualidade da gravação").setSingleChoiceItems(new String[]{"Alta · 20 Mbps","Equilibrada · 12 Mbps","Leve · 8 Mbps"},bitrate==20000000?0:bitrate==12000000?1:2,(d,n)->{bitrate=n==0?20000000:n==1?12000000:8000000;updateQualityLabel();d.dismiss();}).setNegativeButton("Fechar",null).show();}
 void showPerformance(){new android.app.AlertDialog.Builder(this).setTitle("Desempenho e qualidade").setSingleChoiceItems(new String[]{"Equilibrado · 1080p/30 · ruído e nitidez rápidos","Detalhes · 1080p/30 · processamento de alta qualidade","Economia · 1080p/30 · 12 Mbps"},performanceProfile,(d,n)->{if(recording){message("Pare a gravação para trocar o perfil");d.dismiss();return;}performanceProfile=n;fps=30;bitrate=n==2?12000000:20000000;noiseMode=n==1?2:1;sharpnessMode=n==1?2:1;updateQualityLabel();repeat();d.dismiss();message("Perfil aplicado: "+new String[]{"Equilibrado","Detalhes","Economia"}[n]);}).setNegativeButton("Fechar",null).show();}
 void updateTorchButton(){runOnUiThread(()->{if(torchButton!=null){torchButton.setText(torchOn?"⚡ ON":"⚡");torchButton.setEnabled(flashAvailable);torchButton.setContentDescription(torchOn?"Desligar lanterna":"Ligar lanterna");torchButton.setAlpha(flashAvailable?1f:0.35f);torchButton.setBackground(pill(torchOn?0xffb67e12:0xee151922,dp(16),torchOn?0xffffd45e:0x66565d6a));}});}
 void toggleTorch(){if(!flashAvailable){message("Lanterna indisponível nesta câmera");return;}if(camera==null||session==null){message("Aguarde a câmera iniciar");return;}torchOn=!torchOn;repeat();updateTorchButton();message(torchOn?"Lanterna ligada · toque para desligar":"Lanterna desligada");}
 void adjustExposure(float delta){long now=android.os.SystemClock.uptimeMillis();if(now-lastExposureGesture<80)return;lastExposureGesture=now;if(activeCharacteristics==null||aeLocked)return;android.util.Range<Integer> r=activeCharacteristics.get(CameraCharacteristics.CONTROL_AE_COMPENSATION_RANGE);if(r==null)return;int step=delta>0?1:-1;int next=Math.max(r.getLower(),Math.min(r.getUpper(),exposure+step));if(next!=exposure){exposure=next;repeat();message("Exposição: "+exposure+" · deslize para ajustar");}}
 void toggleNight(){nightMode=!nightMode;if(nightMode){fps=30;noiseMode=thermalSaving?1:2;sharpnessMode=0;exposure=0;}else{noiseMode=1;sharpnessMode=1;}updateQualityLabel();repeat();message(nightMode?"NOITE · redução de ruído e bordas suaves":"NOITE desligado");}
 void monitorThermal(){if(Build.VERSION.SDK_INT>=29){try{android.os.PowerManager pm=(android.os.PowerManager)getSystemService(POWER_SERVICE);if(pm!=null){thermalStatus=pm.getCurrentThermalStatus();boolean hot=thermalStatus>=android.os.PowerManager.THERMAL_STATUS_MODERATE;if(hot&&!thermalSaving){thermalSaving=true;noiseMode=1;sharpnessMode=1;message("Temperatura elevada: processamento leve ativado");repeat();}if(!hot&&thermalSaving){thermalSaving=false;message("Temperatura normalizada");}if(thermalLabel!=null)thermalLabel.setText(hot?"TÉRMICO · PROTEÇÃO":"TÉRMICO · NORMAL");}}catch(Exception ignored){}}if(!isFinishing()&&!isDestroyed())uiHandler.postDelayed(thermalCheck,5000);}
 Runnable thermalCheck=()->monitorThermal();
 void showFocus(){new android.app.AlertDialog.Builder(this).setTitle("Controle de foco").setItems(new String[]{"Foco automático contínuo","Destravar foco e exposição","Travar exposição (AE Lock)","Toque no objeto para focar"},(d,n)->{if(n==0||n==1){focusLocked=false;focusArea=null;aeLocked=false;repeat();message("Foco contínuo ativo");}else if(n==2){aeLocked=!aeLocked;repeat();message(aeLocked?"Exposição travada":"Exposição automática");}else message("Toque no objeto dentro da imagem para focar");}).show();}
 void showWhiteBalance(){String[] labels={"Automático","Luz do dia","Nublado","Incandescente","Fluorescente"};new android.app.AlertDialog.Builder(this).setTitle("Balanço de branco").setSingleChoiceItems(labels,whiteBalance,(d,n)->{whiteBalance=n;repeat();d.dismiss();}).setNegativeButton("Fechar",null).show();}
 void showDetail(){new android.app.AlertDialog.Builder(this).setTitle("Redução de ruído · Camera2").setSingleChoiceItems(new String[]{"Desligada · preserva textura","Rápida · leve","Alta qualidade · quando suportada"},noiseMode,(d,n)->{noiseMode=n;repeat();d.dismiss();message("Redução de ruído: "+new String[]{"Desligada","Rápida","Alta qualidade"}[n]);}).setNegativeButton("Fechar",null).show();}
 void showSharpness(){new android.app.AlertDialog.Builder(this).setTitle("Nitidez · processamento Camera2").setSingleChoiceItems(new String[]{"Natural · sem realce","Detalhada · rápido","Forte · alta qualidade (se suportada)"},sharpnessMode,(d,n)->{sharpnessMode=n;repeat();d.dismiss();message("Nitidez: "+new String[]{"Natural","Detalhada","Forte"}[n]);}).setNegativeButton("Fechar",null).show();}
 void showProfiles(){new android.app.AlertDialog.Builder(this).setTitle("Perfis de imagem").setSingleChoiceItems(new String[]{"Natural · automático","Quente · balanço de branco dia","Cinemático · ruído baixo, bordas suaves","Vívido · realce de bordas"},colorProfile,(d,n)->{colorProfile=n;whiteBalance=n==1?1:0;sharpnessMode=n==3?2:n==2?0:1;noiseMode=n==2?2:1;repeat();d.dismiss();message("Perfil "+new String[]{"Natural","Quente","Cinemático","Vívido"}[n]);}).setNegativeButton("Fechar",null).show();}
 void showColor(){new android.app.AlertDialog.Builder(this).setTitle("Cor do vídeo").setSingleChoiceItems(new String[]{"Natural","Preto e branco","Sépia"},effect,(d,n)->{effect=n;repeat();d.dismiss();}).setNegativeButton("Fechar",null).show();}
 void updateTimer(){if(!recording)return;long sec=(android.os.SystemClock.elapsedRealtime()-recordingStarted)/1000;recordTimer.setText(String.format(java.util.Locale.US,"● GRAVANDO  %02d:%02d",sec/60,sec%60));uiHandler.postDelayed(()->updateTimer(),1000);}
 void showSettings(){
  String eisState=stabilizationLabel();
  String[] options={"QUALIDADE  · "+bitrate/1000000+" Mbps","ESTABILIZAÇÃO  · "+eisState,"RESOLUÇÃO  · "+size.getWidth()+"×"+size.getHeight(),"FPS  · "+fps,"FOCO E EXPOSIÇÃO","BALANÇO DE BRANCO","REDUÇÃO DE RUÍDO","NITIDEZ","PERFIL DE COR","GRADE 3×3","DESEMPENHO","EXPOSIÇÃO  · "+exposure,"COR  · "+(effect==0?"Natural":effect==1?"Mono":"Sépia"),"SUAVIZAÇÃO  · redução de ruído","ZOOM  · até "+String.format(java.util.Locale.US,"%.1f×",maxZoom),"SALVAMENTO E FORMATO"};
  new android.app.AlertDialog.Builder(this).setTitle("Configurações · RedmiCam Pro")
   .setItems(options,(d,which)->{
    if(which==0)new android.app.AlertDialog.Builder(this).setTitle("Qualidade de vídeo").setSingleChoiceItems(new String[]{"20 Mbps · alta","12 Mbps · equilibrada","8 Mbps · econômica"},bitrate==20000000?0:bitrate==12000000?1:2,(dialog,n)->{bitrate=n==0?20000000:n==1?12000000:8000000;updateQualityLabel();dialog.dismiss();}).setNegativeButton("Cancelar",null).show();
    else if(which==1)showStabilization();
    else if(which==2)message("Resolução atual: "+size.getWidth()+"×"+size.getHeight()+" (selecionada por compatibilidade)");
    else if(which==3)showFps();
    else if(which==4)showFocus();
    else if(which==5)showWhiteBalance();
    else if(which==6)showDetail();
    else if(which==7)showSharpness();
    else if(which==8)showProfiles();
    else if(which==9){gridEnabled=!gridEnabled;android.view.View grid=viewfinder.findViewWithTag("grid");if(grid!=null)grid.invalidate();message(gridEnabled?"Grade ativada":"Grade desativada");}
    else if(which==10)showPerformance();
    else if(which==11)showExposure();
    else if(which==12)new android.app.AlertDialog.Builder(this).setTitle("Cor do vídeo").setSingleChoiceItems(new String[]{"Natural","Preto e branco","Sépia"},effect,(dialog,n)->{effect=n;repeat();dialog.dismiss();}).setNegativeButton("Cancelar",null).show();
    else if(which==13)showDetail();
    else if(which==14)message("Zoom digital máximo: "+maxZoom+"×; acima de 2× perde nitidez");
    else new android.app.AlertDialog.Builder(this).setMessage("Vídeos em MP4/H.264, FPS selecionável, salvos na Galeria em Movies/RedmiCamPro. EIS depende do suporte Camera2 do aparelho.").setPositiveButton("OK",null).show();
   }).setNegativeButton("Fechar",null).show();
 }
 android.graphics.drawable.GradientDrawable makeCircle(int color){android.graphics.drawable.GradientDrawable d=new android.graphics.drawable.GradientDrawable();d.setColor(color);d.setCornerRadius(100);return d;}
 void showExposure(){final int[] values={-3,-2,-1,0,1,2,3};String[] names={"-3","-2","-1","0","+1","+2","+3"};new android.app.AlertDialog.Builder(this).setTitle("Compensação de exposição").setSingleChoiceItems(names,exposure+3,(dialog,n)->{exposure=values[n];repeat();dialog.dismiss();}).setNegativeButton("Cancelar",null).show();}
 String stabilizationLabel(){switch(stabilizationMode){case 1:return "Desligada";case 2:return eisAvailable?"EIS":"EIS indisponível";case 3:return oisAvailable?"OIS":"OIS indisponível";default:return eisAvailable?"Auto · EIS":oisAvailable?"Auto · OIS":"Auto · sem estabilização";}}
 void showStabilization(){
 String[] options={"Automática · melhor opção disponível"+(eisAvailable?" (EIS)":oisAvailable?" (OIS)":" (sem suporte)"),"Desligada · sem recorte","Eletrônica EIS"+(eisAvailable?" · disponível":" · não suportada"),"Óptica OIS"+(oisAvailable?" · disponível":" · não suportada")};
 new android.app.AlertDialog.Builder(this).setTitle("Estabilização de vídeo").setSingleChoiceItems(options,stabilizationMode,(d,n)->{
  if(n==2&&!eisAvailable){message("EIS não oferecido pela Camera2 nesta lente");return;}
  if(n==3&&!oisAvailable){message("OIS não oferecido pela Camera2 nesta lente");return;}
  stabilizationMode=n;updateEisLabel();repeat();d.dismiss();message("Estabilização: "+stabilizationLabel());
 }).setNeutralButton("Sobre estabilização", (d,n)->new android.app.AlertDialog.Builder(this).setMessage("Auto usa EIS quando disponível e, caso contrário, OIS. Se nenhum estiver disponível, o vídeo não será estabilizado. Estabilização por software após gravar requer processamento adicional e ainda não está implementada.").setPositiveButton("OK",null).show()).setNegativeButton("Fechar",null).show();
 }
 void updateEisLabel(){runOnUiThread(()->{eisButton.setText("ESTAB. · "+(stabilizationMode==1?"OFF":stabilizationMode==2?"EIS":stabilizationMode==3?"OIS":"AUTO"));eisButton.setAlpha(1f);});}
 void permissions(){if(checkSelfPermission(Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED||checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{Manifest.permission.CAMERA,Manifest.permission.RECORD_AUDIO},1);}else open();}
 @Override public void onRequestPermissionsResult(int code,String[] p,int[] g){super.onRequestPermissionsResult(code,p,g);if(code==1){if(g.length==2&&g[0]==0&&g[1]==0)open();else message("Permissões necessárias");}}
 void open(){try{
  cameraId=null;
  for(String id:manager.getCameraIdList()){CameraCharacteristics c=manager.getCameraCharacteristics(id);Integer f=c.get(CameraCharacteristics.LENS_FACING);if(f!=null&&f==(front?CameraCharacteristics.LENS_FACING_FRONT:CameraCharacteristics.LENS_FACING_BACK)){cameraId=id;break;}}
  if(cameraId==null){message("Câmera indisponível");return;}
  CameraCharacteristics c=manager.getCameraCharacteristics(cameraId);activeCharacteristics=c;torchOn=false;Boolean flash=c.get(CameraCharacteristics.FLASH_INFO_AVAILABLE);flashAvailable=flash!=null&&flash;updateTorchButton();
  Integer o=c.get(CameraCharacteristics.SENSOR_ORIENTATION);orientation=o==null?90:o;
  Float z=c.get(CameraCharacteristics.SCALER_AVAILABLE_MAX_DIGITAL_ZOOM);maxZoom=z==null?1:Math.min(10f,z);zoom=Math.max(1f,Math.min(zoom,maxZoom));
  int[] modes=c.get(CameraCharacteristics.CONTROL_AVAILABLE_VIDEO_STABILIZATION_MODES);eisAvailable=false;
  if(modes!=null)for(int m:modes)if(m==CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE_ON)eisAvailable=true;
  int[] oisModes=c.get(CameraCharacteristics.LENS_INFO_AVAILABLE_OPTICAL_STABILIZATION);oisAvailable=false;
  if(oisModes!=null)for(int m:oisModes)if(m==CaptureRequest.LENS_OPTICAL_STABILIZATION_MODE_ON)oisAvailable=true;
  StreamConfigurationMap map=c.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP);Size[] sizes=map==null?null:map.getOutputSizes(MediaRecorder.class);
  size=null;if(sizes!=null){for(Size s:sizes)if(s.getWidth()==1920&&s.getHeight()==1080)size=s;
   if(size==null)for(Size s:sizes)if(s.getWidth()<=1920&&s.getHeight()<=1080&&(size==null||s.getWidth()*s.getHeight()>size.getWidth()*size.getHeight()))size=s;}
  if(size==null){message("Sem resolução suportada");return;}
  fps60Available=false;
  android.util.Range<Integer>[] ranges=c.get(CameraCharacteristics.CONTROL_AE_AVAILABLE_TARGET_FPS_RANGES);
  if(ranges!=null)for(android.util.Range<Integer> range:ranges)if(range.getLower()<=60&&range.getUpper()>=60)fps60Available=true;
  try{long duration=map.getOutputMinFrameDuration(MediaRecorder.class,size);if(duration>0&&duration>1000000000L/60)fps60Available=false;}catch(Exception ignored){}
  if(!fps60Available)fps=30;
  updateQualityLabel();
  message(size+" · EIS "+(eisAvailable?"disponível":"não suportado"));updateEisLabel();
  runOnUiThread(()->refreshZoom());
  if(checkSelfPermission(Manifest.permission.CAMERA)==PackageManager.PERMISSION_GRANTED)
   manager.openCamera(cameraId,new CameraDevice.StateCallback(){public void onOpened(CameraDevice d){camera=d;configure(false);}public void onDisconnected(CameraDevice d){d.close();camera=null;}public void onError(CameraDevice d,int e){d.close();camera=null;message("Erro de câmera "+e);}},null);
 }catch(Exception e){message("Falha: "+e.getMessage());}}
 void refreshZoom(){if(zoomDial!=null)zoomDial.invalidate();zoomPresets.removeAllViews();for(final float value:new float[]{10f,5f,3f,2f,1f,0.5f}){boolean selected=Math.abs(zoom-value)<0.1f;boolean available=value>=1f&&value<=maxZoom+0.01f;TextView z=new TextView(this);z.setText(value==0.5f?"0.5×":((int)value)+"×");z.setGravity(Gravity.CENTER);z.setTextSize(15);z.setTypeface(null,Typeface.BOLD);z.setTextColor(selected?Color.BLACK:available?Color.WHITE:0xff777e88);z.setBackground(makeCircle(selected?0xffffd34f:0xff30343b));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(58,47);p.setMargins(0,3,0,3);zoomPresets.addView(z,p);z.setAlpha(available?1f:0.55f);z.setOnClickListener(v->{if(!available){message(value==0.5f?"0.5× precisa de lente ultrawide":"Zoom não disponível nesta câmera");return;}zoom=value;zoomBar.setProgress(maxZoom<=1?0:Math.round((zoom-1)/(maxZoom-1)*100));refreshZoom();repeat();});}}
 void tapFocus(float x,float y){if(camera==null||session==null)return;try{CameraCharacteristics ch=activeCharacteristics;int[] modes=ch.get(CameraCharacteristics.CONTROL_AF_AVAILABLE_MODES);boolean supportsAuto=false;if(modes!=null)for(int m:modes)if(m==CaptureRequest.CONTROL_AF_MODE_AUTO)supportsAuto=true;if(!supportsAuto){message("Foco manual por toque não suportado");return;}android.graphics.Rect sensor=ch.get(CameraCharacteristics.SENSOR_INFO_ACTIVE_ARRAY_SIZE);if(sensor==null)return;float nx=Math.max(0,Math.min(1,x/preview.getWidth())),ny=Math.max(0,Math.min(1,y/preview.getHeight()));int w=(int)(sensor.width()/Math.max(1f,zoom)),h=(int)(sensor.height()/Math.max(1f,zoom));int left=sensor.centerX()-w/2,top=sensor.centerY()-h/2;int cx=left+(int)(nx*w),cy=top+(int)(ny*h);int radius=Math.max(45,Math.min(w,h)/12);focusArea=new android.graphics.Rect(Math.max(sensor.left,cx-radius),Math.max(sensor.top,cy-radius),Math.min(sensor.right,cx+radius),Math.min(sensor.bottom,cy+radius));focusLocked=true;focusMarker.setX(x-35);focusMarker.setY(y-35);focusMarker.setVisibility(View.VISIBLE);focusMarker.removeCallbacks(hideFocus);focusMarker.postDelayed(hideFocus,1600);CaptureRequest.Builder b=camera.createCaptureRequest(recording?CameraDevice.TEMPLATE_RECORD:CameraDevice.TEMPLATE_PREVIEW);b.addTarget(previewSurface);if(recording&&recordSurface!=null)b.addTarget(recordSurface);apply(b);b.set(CaptureRequest.CONTROL_AF_MODE,CaptureRequest.CONTROL_AF_MODE_AUTO);b.set(CaptureRequest.CONTROL_AF_TRIGGER,CaptureRequest.CONTROL_AF_TRIGGER_START);session.capture(b.build(),null,null);b.set(CaptureRequest.CONTROL_AF_TRIGGER,CaptureRequest.CONTROL_AF_TRIGGER_IDLE);session.setRepeatingRequest(b.build(),null,null);message("Foco ajustado · toque na imagem");}catch(Exception e){message("Falha ao ajustar foco");}}
 Runnable hideFocus=()->{focusMarker.setVisibility(View.GONE);focusLocked=false;repeat();};
 void close(){torchOn=false;updateTorchButton();try{if(session!=null){session.close();session=null;}if(camera!=null){camera.close();camera=null;}if(previewSurface!=null){previewSurface.release();previewSurface=null;}}catch(Exception ignored){}}
 void apply(CaptureRequest.Builder b){if(flashAvailable){b.set(CaptureRequest.CONTROL_AE_MODE,CaptureRequest.CONTROL_AE_MODE_ON);b.set(CaptureRequest.FLASH_MODE,torchOn?CaptureRequest.FLASH_MODE_TORCH:CaptureRequest.FLASH_MODE_OFF);}b.set(CaptureRequest.CONTROL_AE_LOCK,aeLocked);b.set(CaptureRequest.CONTROL_AF_MODE,focusLocked?CaptureRequest.CONTROL_AF_MODE_AUTO:CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_VIDEO);if(focusLocked&&focusArea!=null){try{CameraCharacteristics cc=activeCharacteristics;Integer maxAf=cc.get(CameraCharacteristics.CONTROL_MAX_REGIONS_AF);Integer maxAe=cc.get(CameraCharacteristics.CONTROL_MAX_REGIONS_AE);MeteringRectangle[] area={new MeteringRectangle(focusArea,1000)};if(maxAf!=null&&maxAf>0)b.set(CaptureRequest.CONTROL_AF_REGIONS,area);if(maxAe!=null&&maxAe>0)b.set(CaptureRequest.CONTROL_AE_REGIONS,area);}catch(Exception ignored){}}
  try{CameraCharacteristics cc=activeCharacteristics;android.util.Range<Integer>[] rr=cc.get(CameraCharacteristics.CONTROL_AE_AVAILABLE_TARGET_FPS_RANGES);if(rr!=null){android.util.Range<Integer> chosen=null;for(android.util.Range<Integer> r:rr){if(r.getLower()<=fps&&r.getUpper()>=fps&&(chosen==null||Math.abs(r.getLower()-fps)+Math.abs(r.getUpper()-fps)<Math.abs(chosen.getLower()-fps)+Math.abs(chosen.getUpper()-fps)))chosen=r;}if(chosen!=null)b.set(CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE,chosen);}}catch(Exception ignored){}
  try{CameraCharacteristics ch=activeCharacteristics;android.util.Range<Integer> range=ch.get(CameraCharacteristics.CONTROL_AE_COMPENSATION_RANGE);if(range!=null)b.set(CaptureRequest.CONTROL_AE_EXPOSURE_COMPENSATION,Math.max(range.getLower(),Math.min(range.getUpper(),exposure)));int[] effects=ch.get(CameraCharacteristics.CONTROL_AVAILABLE_EFFECTS);int desired=effect==1?CaptureRequest.CONTROL_EFFECT_MODE_MONO:effect==2?CaptureRequest.CONTROL_EFFECT_MODE_SEPIA:CaptureRequest.CONTROL_EFFECT_MODE_OFF;if(effects!=null)for(int e:effects)if(e==desired)b.set(CaptureRequest.CONTROL_EFFECT_MODE,desired);int[] awb={CaptureRequest.CONTROL_AWB_MODE_AUTO,CaptureRequest.CONTROL_AWB_MODE_DAYLIGHT,CaptureRequest.CONTROL_AWB_MODE_CLOUDY_DAYLIGHT,CaptureRequest.CONTROL_AWB_MODE_INCANDESCENT,CaptureRequest.CONTROL_AWB_MODE_FLUORESCENT};int[] awbSupported=ch.get(CameraCharacteristics.CONTROL_AWB_AVAILABLE_MODES);if(awbSupported!=null)for(int n:awbSupported)if(n==awb[whiteBalance])b.set(CaptureRequest.CONTROL_AWB_MODE,n);
   int desiredEdge=sharpnessMode==0?CaptureRequest.EDGE_MODE_OFF:sharpnessMode==1?CaptureRequest.EDGE_MODE_FAST:CaptureRequest.EDGE_MODE_HIGH_QUALITY;int[] edges=ch.get(CameraCharacteristics.EDGE_AVAILABLE_EDGE_MODES);if(edges!=null)for(int n:edges)if(n==desiredEdge)b.set(CaptureRequest.EDGE_MODE,n);
   int desiredNr=noiseMode==0?CaptureRequest.NOISE_REDUCTION_MODE_OFF:noiseMode==1?CaptureRequest.NOISE_REDUCTION_MODE_FAST:CaptureRequest.NOISE_REDUCTION_MODE_HIGH_QUALITY;int[] nr=ch.get(CameraCharacteristics.NOISE_REDUCTION_AVAILABLE_NOISE_REDUCTION_MODES);if(nr!=null)for(int n:nr)if(n==desiredNr)b.set(CaptureRequest.NOISE_REDUCTION_MODE,n);}catch(Exception ignored){}
  boolean useEis=eisAvailable&&(stabilizationMode==0||stabilizationMode==2);
  boolean useOis=oisAvailable&&(stabilizationMode==3||(stabilizationMode==0&&!eisAvailable));
  if(eisAvailable)b.set(CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE,useEis?CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE_ON:CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE_OFF);
  if(oisAvailable)b.set(CaptureRequest.LENS_OPTICAL_STABILIZATION_MODE,useOis?CaptureRequest.LENS_OPTICAL_STABILIZATION_MODE_ON:CaptureRequest.LENS_OPTICAL_STABILIZATION_MODE_OFF);
  try{android.graphics.Rect a=activeCharacteristics.get(CameraCharacteristics.SENSOR_INFO_ACTIVE_ARRAY_SIZE);
   if(a!=null&&zoom>1){int w=(int)(a.width()/zoom),h=(int)(a.height()/zoom);b.set(CaptureRequest.SCALER_CROP_REGION,new android.graphics.Rect(a.centerX()-w/2,a.centerY()-h/2,a.centerX()+w/2,a.centerY()+h/2));}}catch(Exception ignored){}
 }
 void repeat(){try{if(camera==null||session==null||previewSurface==null)return;CaptureRequest.Builder b=camera.createCaptureRequest(recording?CameraDevice.TEMPLATE_RECORD:CameraDevice.TEMPLATE_PREVIEW);b.addTarget(previewSurface);if(recording&&recordSurface!=null)b.addTarget(recordSurface);apply(b);session.setRepeatingRequest(b.build(),null,null);}catch(Exception e){if(torchOn){torchOn=false;updateTorchButton();}message("Controle indisponível: "+e.getClass().getSimpleName());}}
 void configure(boolean video){if(camera==null||!preview.isAvailable())return;try{
  if(session!=null){session.close();session=null;}
  SurfaceTexture t=preview.getSurfaceTexture();t.setDefaultBufferSize(size.getWidth(),size.getHeight());
  if(previewSurface!=null)previewSurface.release();previewSurface=new Surface(t);
  ArrayList<Surface> surfaces=new ArrayList<>();surfaces.add(previewSurface);if(video&&recordSurface!=null)surfaces.add(recordSurface);
  camera.createCaptureSession(surfaces,new CameraCaptureSession.StateCallback(){public void onConfigured(CameraCaptureSession s){session=s;try{
   CaptureRequest.Builder b=camera.createCaptureRequest(video?CameraDevice.TEMPLATE_RECORD:CameraDevice.TEMPLATE_PREVIEW);b.addTarget(previewSurface);if(video)b.addTarget(recordSurface);apply(b);s.setRepeatingRequest(b.build(),null,null);
   if(video){recorder.start();recording=true;recordingStarted=android.os.SystemClock.elapsedRealtime();runOnUiThread(()->{record.setText("■");record.setBackground(makeCircle(0xffa5162a));flip.setEnabled(false);recordTimer.setTextColor(0xffff5265);updateTimer();message("● GRAVANDO VÍDEO");});}
  }catch(Exception e){message("Falha de gravação: "+e.getMessage());if(video)stop();}}
  public void onConfigureFailed(CameraCaptureSession s){message("Configuração não suportada");if(video)stop();}},null);
 }catch(Exception e){message("Erro: "+e.getMessage());}}
 void start(){try{
  File dir=new File(getExternalFilesDir(Environment.DIRECTORY_MOVIES),"Reels");dir.mkdirs();output=new File(dir,"RedmiCam_"+System.currentTimeMillis()+".mp4");
  recorder=new MediaRecorder();recorder.setAudioSource(MediaRecorder.AudioSource.MIC);recorder.setVideoSource(MediaRecorder.VideoSource.SURFACE);
  recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);recorder.setVideoEncoder(MediaRecorder.VideoEncoder.H264);recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
  recorder.setVideoSize(size.getWidth(),size.getHeight());recorder.setVideoFrameRate(fps);recorder.setVideoEncodingBitRate(bitrate);
  recorder.setAudioEncodingBitRate(128000);recorder.setAudioSamplingRate(44100);
  int d=new int[]{0,90,180,270}[getWindowManager().getDefaultDisplay().getRotation()];
  recorder.setOrientationHint(front?(orientation+d)%360:(orientation-d+360)%360);
  recorder.setOutputFile(output.getAbsolutePath());recorder.prepare();recordSurface=recorder.getSurface();configure(true);
 }catch(Exception e){message("Não foi possível iniciar: "+e.getMessage());releaseRecorder();configure(false);}}
 void releaseRecorder(){try{if(recorder!=null){recorder.reset();recorder.release();}}catch(Exception ignored){}recorder=null;recordSurface=null;}
 void stop(){boolean valid=recording;recording=false;try{if(session!=null){session.stopRepeating();session.abortCaptures();}}catch(Exception ignored){}
  try{if(recorder!=null&&valid)recorder.stop();}catch(Exception e){valid=false;message("Vídeo inválido");}
  releaseRecorder();if(!valid&&output!=null)output.delete();record.setText("●");record.setBackground(makeCircle(0xffe33b4d));recordTimer.setTextColor(0xffe8edf3);recordTimer.setText("● 00:00  ·  PRONTO");flip.setEnabled(true);
  configure(false);if(valid&&output!=null)saveToGallery(output);
 }
 void saveToGallery(File file){
  try{
   ContentValues values=new ContentValues();values.put(MediaStore.Video.Media.DISPLAY_NAME,file.getName());
   values.put(MediaStore.Video.Media.MIME_TYPE,"video/mp4");
   values.put(MediaStore.Video.Media.RELATIVE_PATH,Environment.DIRECTORY_MOVIES+"/RedmiCamPro");
   values.put(MediaStore.Video.Media.IS_PENDING,1);
   ContentResolver resolver=getContentResolver();Uri uri=resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI,values);
   if(uri==null)throw new Exception("Galeria indisponível");
   try(FileInputStream input=new FileInputStream(file);OutputStream output=resolver.openOutputStream(uri)){
    if(output==null)throw new Exception("Falha ao abrir galeria");
    byte[] buffer=new byte[65536];int n;while((n=input.read(buffer))!=-1)output.write(buffer,0,n);
   }
   values.clear();values.put(MediaStore.Video.Media.IS_PENDING,0);resolver.update(uri,values,null,null);
   file.delete();message("Vídeo salvo na Galeria · RedmiCamPro");
  }catch(Exception e){message("Vídeo salvo no app; erro na galeria: "+e.getMessage());}
 }
 @Override protected void onPause(){super.onPause();uiHandler.removeCallbacks(thermalCheck);if(recording)stop();close();}
 @Override protected void onResume(){super.onResume();uiHandler.removeCallbacks(thermalCheck);uiHandler.postDelayed(thermalCheck,5000);if(preview!=null&&preview.isAvailable())permissions();}
}
