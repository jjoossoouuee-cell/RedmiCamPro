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
import android.media.ImageReader;
import android.media.Image;
import android.graphics.ImageFormat;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.content.Intent;
import android.os.Bundle;
import android.os.Environment;
import android.util.Size;
import android.view.*;
import android.widget.*;
import java.io.File;
import java.util.*;

public class MainActivity extends Activity {
 TextureView preview; TextView status; Button record,flip,eisButton,settingsButton; SeekBar zoomBar;
 CameraManager manager; CameraDevice camera; CameraCaptureSession session; MediaRecorder recorder; ImageReader photoReader; Size photoSize; boolean nativePhotoBusy=false;
 Surface previewSurface,recordSurface; String cameraId; File output;
 boolean recordingPaused=false;long pausedAt=0,totalPausedMs=0;Button pauseButton; boolean recording=false,front=false,eisOn=true,eisAvailable=false,oisAvailable=false; int stabilizationMode=0; int softwareStabilization=0,softwareStabilizationStrength=65; final ArrayList<Long> videoZoomTimes=new ArrayList<>(); final ArrayList<Float> videoZoomValues=new ArrayList<>(); long zoomRecordingStart=0; float zoom=1,maxZoom=1;
 Size size=new Size(1920,1080); java.util.ArrayList<Size> supportedVideoSizes=new java.util.ArrayList<>(); Size preferredVideoSize=null; int orientation=90; TextView zoomLabel,qualityLabel,recordTimer; long recordingStarted=0; android.os.Handler uiHandler=new android.os.Handler(android.os.Looper.getMainLooper()); LinearLayout zoomPresets; android.widget.FrameLayout viewfinder; TextView focusMarker; android.graphics.Rect focusArea; boolean focusLocked=false,aeLocked=false; boolean bokehPreview=false,bokehRecord=false; android.widget.ImageView bokehOverlay; Bitmap bokehLastFrame; final ContourBokeh.Tracker bokehTracker=new ContourBokeh.Tracker(); boolean bokehProcessing=false; float bokehX=0.5f,bokehY=0.5f; long bokehFrameTime=0; int focusDepthMode=0; float manualFocusDiopters=0f; int noiseMode=1,whiteBalance=0,sharpnessMode=1,colorProfile=0,performanceProfile=0; CameraCharacteristics activeCharacteristics; boolean gridEnabled=true,torchOn=false,flashAvailable=false; Button torchButton; View zoomDial; int bitrate=20000000; boolean lowLightAuto=false; long lastExposureGesture=0; int fps=30; boolean fps60Available=false; int exposure=0, effect=0; boolean beauty=false; int photoEnhanceMode=0; boolean highQuality=true; boolean initializing=false,nightMode=false,proVisible=false,thermalSaving=false; int thermalStatus=0; boolean autoNight=false,photoBusy=false,smartAuto=true; long lastAutoAdjust=0; int currentIso=0; boolean manualExposure=false; int manualIso=100; long manualShutterNs=16666667L; boolean manualSensorSupported=false; boolean aiStudioBusy=false; boolean zoomDetailBoost=true; boolean logicalMultiCamera=false,zoomRatioSupported=false; float minZoomRatio=1f; String lensReport=""; String activePhysicalLens="não informada"; android.util.Range<Integer> isoLimits; android.util.Range<Long> shutterLimits; int captureGeneration=0; int photoMode=0; View proPanel; TextView thermalLabel; float touchStartX,touchStartY; long lastZoomUpdate=0; float targetZoom=1f; boolean zoomAnimating=false;
 boolean stableAutofocus=false;
 boolean adaptiveFocus=true, skyMode=false;
 private Bitmap focusSample;
 private final int[] focusPixels=new int[48*32];
 private long lastFocusSample;
 private int lowContrastSamples, highContrastSamples;
 private float lastFocusedDistance=Float.NaN;
 private boolean holdingFocus;
 void savePreferences(){android.content.SharedPreferences.Editor e=getSharedPreferences("redmicam_settings",MODE_PRIVATE).edit();
 e.putInt("bitrate",bitrate);
e.putInt("fps",fps);
e.putInt("softwareStabilization",softwareStabilization);
e.putInt("softwareStabilizationStrength",softwareStabilizationStrength);
e.putInt("stabilizationMode",stabilizationMode);
e.putInt("exposure",exposure);
e.putInt("effect",effect);
e.putInt("noiseMode",noiseMode);
e.putInt("whiteBalance",whiteBalance);
e.putInt("sharpnessMode",sharpnessMode);
e.putInt("colorProfile",colorProfile);
e.putInt("performanceProfile",performanceProfile);
e.putInt("photoEnhanceMode",photoEnhanceMode);
e.putInt("focusDepthMode",focusDepthMode);
e.putInt("manualIso",manualIso);
e.putInt("photoMode",photoMode);
e.putBoolean("eisOn",eisOn);
e.putBoolean("gridEnabled",gridEnabled);
e.putBoolean("nightMode",nightMode);
e.putBoolean("smartAuto",smartAuto);
e.putBoolean("manualExposure",manualExposure);
e.putBoolean("zoomDetailBoost",zoomDetailBoost);
e.putBoolean("aeLocked",aeLocked);
e.putBoolean("bokehRecord",bokehRecord);
e.putBoolean("highQuality",highQuality);
e.putBoolean("front",front);
e.putFloat("zoom",zoom);
e.putFloat("manualFocusDiopters",manualFocusDiopters);
e.putLong("manualShutterNs",manualShutterNs);
 e.putBoolean("stableAutofocus",stableAutofocus);
 e.putBoolean("adaptiveFocus",adaptiveFocus);
 e.putBoolean("skyMode",skyMode);
 if(preferredVideoSize!=null){e.putInt("preferredWidth",preferredVideoSize.getWidth());e.putInt("preferredHeight",preferredVideoSize.getHeight());}
 e.apply();}
 void restorePreferences(){android.content.SharedPreferences p=getSharedPreferences("redmicam_settings",MODE_PRIVATE);
 bitrate=p.getInt("bitrate",bitrate);
fps=p.getInt("fps",fps);
softwareStabilization=p.getInt("softwareStabilization",softwareStabilization);
softwareStabilizationStrength=p.getInt("softwareStabilizationStrength",softwareStabilizationStrength);
stabilizationMode=p.getInt("stabilizationMode",stabilizationMode);
exposure=p.getInt("exposure",exposure);
effect=p.getInt("effect",effect);
noiseMode=p.getInt("noiseMode",noiseMode);
whiteBalance=p.getInt("whiteBalance",whiteBalance);
sharpnessMode=p.getInt("sharpnessMode",sharpnessMode);
colorProfile=p.getInt("colorProfile",colorProfile);
performanceProfile=p.getInt("performanceProfile",performanceProfile);
photoEnhanceMode=p.getInt("photoEnhanceMode",photoEnhanceMode);
focusDepthMode=p.getInt("focusDepthMode",focusDepthMode);
manualIso=p.getInt("manualIso",manualIso);
photoMode=p.getInt("photoMode",photoMode);
eisOn=p.getBoolean("eisOn",eisOn);
gridEnabled=p.getBoolean("gridEnabled",gridEnabled);
nightMode=p.getBoolean("nightMode",nightMode);
smartAuto=p.getBoolean("smartAuto",smartAuto);
manualExposure=p.getBoolean("manualExposure",manualExposure);
zoomDetailBoost=p.getBoolean("zoomDetailBoost",zoomDetailBoost);
aeLocked=p.getBoolean("aeLocked",aeLocked);
bokehRecord=p.getBoolean("bokehRecord",bokehRecord);
highQuality=p.getBoolean("highQuality",highQuality);
front=p.getBoolean("front",front);
zoom=p.getFloat("zoom",zoom);
manualFocusDiopters=p.getFloat("manualFocusDiopters",manualFocusDiopters);
manualShutterNs=p.getLong("manualShutterNs",manualShutterNs);
 stableAutofocus=p.getBoolean("stableAutofocus",false);
 adaptiveFocus=p.getBoolean("adaptiveFocus",true);
 skyMode=p.getBoolean("skyMode",false);
 int w=p.getInt("preferredWidth",0),h=p.getInt("preferredHeight",0);if(w>0&&h>0)preferredVideoSize=new Size(w,h);targetZoom=zoom;
 }
 final Runnable smoothZoom=new Runnable(){public void run(){float diff=targetZoom-zoom;if(Math.abs(diff)<0.008f){zoom=targetZoom;zoomAnimating=false;repeat();if(zoomDial!=null)zoomDial.invalidate();return;}zoom+=diff*0.34f;repeat();if(zoomDial!=null)zoomDial.invalidate();uiHandler.postDelayed(this,24);}};
 void setSmoothZoom(float target){targetZoom=Math.max(minZoomRatio,Math.min(maxZoom,target));if(!zoomAnimating){zoomAnimating=true;uiHandler.post(smoothZoom);}}
 void captureRecordingZoom(){
  if(!recording||zoomRecordingStart==0)return;
  long elapsed=android.os.SystemClock.elapsedRealtime()-zoomRecordingStart;
  if(!videoZoomTimes.isEmpty()&&elapsed-videoZoomTimes.get(videoZoomTimes.size()-1)<90)return;
  videoZoomTimes.add(elapsed);videoZoomValues.add(Math.max(1f,zoom));
 }
 final Runnable zoomRecordingSampler=new Runnable(){public void run(){if(!recording)return;captureRecordingZoom();uiHandler.postDelayed(this,100);}};
 void message(String s){runOnUiThread(()->{status.setText(s);if(s.startsWith("Foco")||s.startsWith("Falha ao ajustar"))Toast.makeText(this,s,Toast.LENGTH_SHORT).show();});}
 @Override public void onCreate(Bundle b){super.onCreate(b);restorePreferences();
  getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
  android.widget.FrameLayout screen=new android.widget.FrameLayout(this);screen.setBackgroundColor(0xff050505);
  LinearLayout root=new LinearLayout(this);root.setOrientation(1);screen.addView(root,new android.widget.FrameLayout.LayoutParams(-1,-1));
  LinearLayout header=new LinearLayout(this);header.setPadding(dp(12),dp(8),dp(10),dp(8));header.setGravity(Gravity.CENTER_VERTICAL);header.setBackgroundColor(0xff0b1a2c);
  android.widget.ImageView emblem=new android.widget.ImageView(this);emblem.setImageResource(com.redmicam.pro.R.drawable.ic_camera);emblem.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);emblem.setContentDescription("RedmiCam Pro");emblem.setBackground(pill(0xff101419,dp(12),0xff397a87));LinearLayout.LayoutParams emblemLp=new LinearLayout.LayoutParams(dp(42),dp(42));emblemLp.rightMargin=dp(9);header.addView(emblem,emblemLp);
  LinearLayout brand=new LinearLayout(this);brand.setOrientation(LinearLayout.VERTICAL);
  TextView title=new TextView(this);android.text.SpannableString wordmark=new android.text.SpannableString("REDMI CAM");wordmark.setSpan(new android.text.style.ForegroundColorSpan(0xff78e2d5),0,5,33);wordmark.setSpan(new android.text.style.ForegroundColorSpan(0xfff3f8ff),6,9,33);title.setText(wordmark);title.setTypeface(Typeface.DEFAULT_BOLD);title.setTextSize(16);title.setLetterSpacing(0.03f);title.setSingleLine(true);brand.addView(title);
  TextView subtitle=new TextView(this);subtitle.setText("PRO  ·  CAMERA");subtitle.setTextColor(0xff94b3c5);subtitle.setTextSize(9);subtitle.setSingleLine(true);brand.addView(subtitle);header.addView(brand,new LinearLayout.LayoutParams(0,-2,1));
  qualityLabel=new TextView(this);qualityLabel.setText("FHD · 30");qualityLabel.setTextColor(0xffb8f3e8);qualityLabel.setTextSize(11);qualityLabel.setTypeface(null,Typeface.BOLD);qualityLabel.setPadding(dp(7),dp(7),dp(7),dp(7));qualityLabel.setBackground(pill(0xff173d45,dp(10),0xff367d80));LinearLayout.LayoutParams qLp=new LinearLayout.LayoutParams(-2,-2);qLp.rightMargin=dp(7);header.addView(qualityLabel,qLp);
  settingsButton=new Button(this);settingsButton.setText("⚙");settingsButton.setContentDescription("Configurações");settingsButton.setAllCaps(false);settingsButton.setTextSize(20);settingsButton.setMinWidth(0);settingsButton.setMinHeight(0);settingsButton.setPadding(0,0,0,0);settingsButton.setTextColor(Color.WHITE);settingsButton.setBackground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x5578e2d5),pill(0xff20384c,dp(12),0xff447287),null));header.addView(settingsButton,new LinearLayout.LayoutParams(dp(40),dp(40)));settingsButton.setOnClickListener(v->{v.animate().rotationBy(45f).setDuration(180).start();showSettings();});root.addView(header);
  viewfinder=new android.widget.FrameLayout(this);root.addView(viewfinder,new LinearLayout.LayoutParams(-1,0,1));preview=new TextureView(this);viewfinder.addView(preview,new android.widget.FrameLayout.LayoutParams(-1,-1));bokehOverlay=new android.widget.ImageView(this);bokehOverlay.setScaleType(android.widget.ImageView.ScaleType.FIT_XY);bokehOverlay.setVisibility(View.GONE);viewfinder.addView(bokehOverlay,new android.widget.FrameLayout.LayoutParams(-1,-1));android.view.View gridOverlay=new android.view.View(this){android.graphics.Paint p=new android.graphics.Paint(3);protected void onDraw(android.graphics.Canvas c){super.onDraw(c);if(!gridEnabled)return;p.setColor(0x66ffffff);p.setStrokeWidth(1);for(int i=1;i<3;i++){float x=getWidth()*i/3f,y=getHeight()*i/3f;c.drawLine(x,0,x,getHeight(),p);c.drawLine(0,y,getWidth(),y,p);}}};gridOverlay.setTag("grid");viewfinder.addView(gridOverlay,new android.widget.FrameLayout.LayoutParams(-1,-1));
  focusMarker=new TextView(this);focusMarker.setText("+");focusMarker.setTextSize(19);focusMarker.setTextColor(0xffffd34f);focusMarker.setGravity(Gravity.CENTER);focusMarker.setIncludeFontPadding(false);android.graphics.drawable.GradientDrawable focusRing=new android.graphics.drawable.GradientDrawable();focusRing.setColor(0x00000000);focusRing.setCornerRadius(dp(9));focusRing.setStroke(dp(2),0xffffd34f);focusMarker.setBackground(focusRing);focusMarker.setVisibility(View.GONE);android.widget.FrameLayout.LayoutParams fm=new android.widget.FrameLayout.LayoutParams(dp(58),dp(58));viewfinder.addView(focusMarker,fm);
  preview.setOnTouchListener((v,e)->{if(e.getAction()==MotionEvent.ACTION_DOWN){touchStartX=e.getX();touchStartY=e.getY();return true;}if(e.getAction()==MotionEvent.ACTION_MOVE){float delta=touchStartY-e.getY();if(Math.abs(delta)>12&&focusMarker.getVisibility()==View.VISIBLE){adjustExposure(delta);touchStartY=e.getY();}return true;}if(e.getAction()==MotionEvent.ACTION_UP){if(Math.abs(e.getX()-touchStartX)<25&&Math.abs(e.getY()-touchStartY)<25)tapFocus(e.getX(),e.getY());return true;}return true;});
  preview.setOnLongClickListener(v->{aeLocked=!aeLocked;repeat();message(aeLocked?"AE LOCK · exposição travada":"Exposição automática ativada");return true;});
  LinearLayout bottom=new LinearLayout(this);bottom.setPadding(dp(12),dp(3),dp(12),dp(8));bottom.setOrientation(1);bottom.setBackgroundColor(0xff080a0f);root.addView(bottom);
  status=new TextView(this);status.setTextColor(0xffa5aab0);status.setTextSize(11);status.setText("Preparando câmera");status.setGravity(Gravity.CENTER);bottom.addView(status);status.setVisibility(View.GONE);status.setText("●  PRONTO PARA FILMAR");
  android.widget.HorizontalScrollView shortcutsScroll=new android.widget.HorizontalScrollView(this);shortcutsScroll.setHorizontalScrollBarEnabled(false);shortcutsScroll.setFillViewport(false);shortcutsScroll.setVisibility(View.GONE);bottom.addView(shortcutsScroll,new LinearLayout.LayoutParams(-1,dp(52)));LinearLayout shortcuts=new LinearLayout(this);shortcuts.setGravity(Gravity.CENTER_VERTICAL);shortcutsScroll.addView(shortcuts,new android.widget.HorizontalScrollView.LayoutParams(-2,dp(52)));
  addShortcut(shortcuts,"☼  EXP.",()->showExposure());addShortcut(shortcuts,"◉  COR",()->showProfiles());addShortcut(shortcuts,"▣  ESTAB.",()->showStabilization());addShortcut(shortcuts,"HD  QUAL.",()->showQuality());addShortcut(shortcuts,"FPS",()->showFps());
  android.widget.HorizontalScrollView proScroll=new android.widget.HorizontalScrollView(this);proScroll.setHorizontalScrollBarEnabled(false);proScroll.setFillViewport(false);proScroll.setVisibility(View.GONE);bottom.addView(proScroll,new LinearLayout.LayoutParams(-1,dp(52)));LinearLayout proTools=new LinearLayout(this);proTools.setGravity(Gravity.CENTER_VERTICAL);proPanel=proScroll;proScroll.addView(proTools,new android.widget.HorizontalScrollView.LayoutParams(-2,dp(52)));addShortcut(proTools,"CÉU IG",()->applyInstagramSkyProfile());addShortcut(proTools,"HDR+",()->captureComputationalPhoto());addShortcut(proTools,"NATIVA",()->captureNativePhoto());addShortcut(proTools,"50 MP",()->capture50MpPhoto());addShortcut(proTools,"AI STUDIO",()->openAiStudio());addShortcut(proTools,"ISO",()->showIsoPro());addShortcut(proTools,"NOITE",()->toggleNight());addShortcut(proTools,"PERFIL",()->showPerformance());addShortcut(proTools,"FOCO",()->showFocus());addShortcut(proTools,"WB",()->showWhiteBalance());addShortcut(proTools,"NITIDEZ",()->showSharpness());addShortcut(proTools,"AE LOCK",()->{aeLocked=!aeLocked;repeat();message(aeLocked?"Exposição travada":"Exposição automática");});
  torchButton=new Button(this);torchButton.setText("⚡");torchButton.setAllCaps(false);torchButton.setTextColor(Color.WHITE);torchButton.setTextSize(19);torchButton.setBackground(pill(0xee151922,dp(16),0x88ffffff));android.widget.FrameLayout.LayoutParams tp=new android.widget.FrameLayout.LayoutParams(dp(58),dp(58),Gravity.TOP|Gravity.LEFT);tp.leftMargin=dp(12);tp.topMargin=dp(12);viewfinder.addView(torchButton,tp);torchButton.setOnClickListener(v->toggleTorch());
  zoomPresets=new LinearLayout(this);zoomPresets.setGravity(Gravity.CENTER);zoomPresets.setOrientation(LinearLayout.VERTICAL);zoomPresets.setPadding(5,8,5,8);zoomPresets.setBackground(makeCircle(0xcc101319));android.widget.FrameLayout.LayoutParams zv=new android.widget.FrameLayout.LayoutParams(dp(64),-2,Gravity.RIGHT|Gravity.CENTER_VERTICAL);zv.rightMargin=dp(8);viewfinder.addView(zoomPresets,zv);zoomPresets.setVisibility(View.GONE);
  zoomDial=new View(this){android.graphics.Paint p=new android.graphics.Paint(3);float startY,startZoom;protected void onDraw(android.graphics.Canvas c){super.onDraw(c);float cx=getWidth()/2f,top=dp(26),bottom=getHeight()-dp(26);p.setStrokeCap(android.graphics.Paint.Cap.ROUND);p.setColor(0x770b1017);p.setStrokeWidth(dp(8));c.drawLine(cx,top,cx,bottom,p);p.setColor(0x99ffffff);p.setStrokeWidth(dp(2));c.drawLine(cx,top,cx,bottom,p);float fraction=maxZoom<=minZoomRatio?0:(zoom-minZoomRatio)/(maxZoom-minZoomRatio);float cy=bottom-fraction*(bottom-top);p.setColor(0xfff7f7f7);c.drawCircle(cx,cy,dp(21),p);p.setColor(0xff111319);p.setTypeface(Typeface.DEFAULT_BOLD);p.setTextAlign(android.graphics.Paint.Align.CENTER);p.setTextSize(dp(12));c.drawText(String.format(java.util.Locale.US,"%.1f×",zoom),cx,cy+dp(4),p);}public boolean onTouchEvent(MotionEvent e){if(e.getAction()==MotionEvent.ACTION_DOWN){startY=e.getY();startZoom=targetZoom;return true;}if(e.getAction()==MotionEvent.ACTION_MOVE){float movement=(startY-e.getY())/dp(160f);float range=Math.max(1f,maxZoom-minZoomRatio);setSmoothZoom(startZoom+movement*range);return true;}if(e.getAction()==MotionEvent.ACTION_UP||e.getAction()==MotionEvent.ACTION_CANCEL)return true;return false;}};
  android.widget.FrameLayout.LayoutParams dialParams=new android.widget.FrameLayout.LayoutParams(dp(62),dp(230),Gravity.RIGHT|Gravity.CENTER_VERTICAL);dialParams.rightMargin=dp(5);viewfinder.addView(zoomDial,dialParams);
  zoomLabel=new TextView(this);zoomLabel.setText("1.0×");zoomLabel.setTextColor(Color.WHITE);zoomLabel.setTextSize(14);zoomLabel.setGravity(Gravity.CENTER);bottom.addView(zoomLabel);zoomLabel.setVisibility(View.GONE);
  zoomBar=new SeekBar(this);zoomBar.setMax(100);bottom.addView(zoomBar);zoomBar.setVisibility(View.GONE);
  zoomBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar b,int p,boolean u){setSmoothZoom(1+(maxZoom-1)*p/100f);zoomLabel.setText(String.format(java.util.Locale.US,"%.1f×",zoom));}public void onStartTrackingTouch(SeekBar b){}public void onStopTrackingTouch(SeekBar b){}});
  LinearLayout utility=new LinearLayout(this);utility.setGravity(Gravity.CENTER);bottom.addView(utility,new LinearLayout.LayoutParams(-1,dp(40)));addShortcut(utility,"PRO  ▾",()->{proVisible=!proVisible;proPanel.setVisibility(proVisible?View.VISIBLE:View.GONE);message(proVisible?"Controles Pro abertos":"Controles Pro recolhidos");});thermalLabel=new TextView(this);thermalLabel.setText("AUTO");thermalLabel.setVisibility(View.GONE);thermalLabel.setGravity(Gravity.CENTER);thermalLabel.setTextColor(0xffa5aab0);thermalLabel.setTextSize(10);utility.addView(thermalLabel,new LinearLayout.LayoutParams(0,-2,1));addShortcut(utility,"MAIS",()->{shortcutsScroll.setVisibility(shortcutsScroll.getVisibility()==View.VISIBLE?View.GONE:View.VISIBLE);});
  TextView modeTitle=new TextView(this);modeTitle.setText("VIDEO    /    CAMERA 2");modeTitle.setLetterSpacing(0.18f);modeTitle.setTextColor(0xffffd34f);modeTitle.setTextSize(13);modeTitle.setGravity(Gravity.CENTER);modeTitle.setPadding(0,5,0,5);bottom.addView(modeTitle);modeTitle.setVisibility(View.GONE);
  LinearLayout controls=new LinearLayout(this);controls.setGravity(Gravity.CENTER);bottom.addView(controls);

  Button gallery=new Button(this);gallery.setText("▣");gallery.setContentDescription("Galeria do celular");gallery.setAllCaps(false);gallery.setTextSize(24);gallery.setTextColor(Color.WHITE);gallery.setGravity(Gravity.CENTER);gallery.setMinWidth(0);gallery.setMinHeight(0);gallery.setPadding(0,0,0,0);gallery.setBackground(pill(0xff1b2029,dp(22),0x66545d69));LinearLayout.LayoutParams gp=new LinearLayout.LayoutParams(dp(58),dp(58));gp.setMargins(dp(8),0,0,0);controls.addView(gallery,gp);gallery.setOnClickListener(v->openGallery());
  android.view.View leftSpace=new android.view.View(this);controls.addView(leftSpace,new LinearLayout.LayoutParams(0,dp(1),1));
  record=new Button(this);record.setText("●");record.setAllCaps(false);record.setTextSize(31);record.setTextColor(Color.WHITE);record.setGravity(Gravity.CENTER);record.setMinWidth(0);record.setMinHeight(0);record.setPadding(0,0,0,0);record.setBackground(pill(0xffed3850,dp(40),0xffff8796));controls.addView(record,new LinearLayout.LayoutParams(dp(76),dp(76)));record.setOnClickListener(v->{if(recording)stop();else start();});pauseButton=new Button(this);pauseButton.setText("Ⅱ");pauseButton.setContentDescription("Pausar gravação");pauseButton.setTextColor(Color.WHITE);pauseButton.setTextSize(23);pauseButton.setAllCaps(false);pauseButton.setBackground(pill(0xff262c38,dp(25),0xff7de0cb));pauseButton.setVisibility(View.GONE);controls.addView(pauseButton,new LinearLayout.LayoutParams(dp(54),dp(54)));pauseButton.setOnClickListener(v->toggleRecordingPause());
  Button photoShutter=new Button(this);photoShutter.setText("◎");photoShutter.setContentDescription("Tirar foto");photoShutter.setAllCaps(false);photoShutter.setTextSize(30);photoShutter.setTextColor(0xff101319);photoShutter.setGravity(Gravity.CENTER);photoShutter.setMinWidth(0);photoShutter.setMinHeight(0);photoShutter.setPadding(0,0,0,0);photoShutter.setBackground(pill(0xffffffff,dp(34),0xffa5aab0));LinearLayout.LayoutParams shutterParams=new LinearLayout.LayoutParams(dp(62),dp(62));shutterParams.leftMargin=dp(9);controls.addView(photoShutter,shutterParams);photoShutter.setOnClickListener(v->{if(recording){Toast.makeText(this,"Pare a gravação para fotografar",Toast.LENGTH_SHORT).show();return;}captureNativePhoto();});
  android.view.View rightSpace=new android.view.View(this);controls.addView(rightSpace,new LinearLayout.LayoutParams(0,dp(1),1));
  flip=new Button(this);flip.setText("↻");flip.setContentDescription("Alternar câmera");flip.setAllCaps(false);flip.setTextSize(26);flip.setGravity(Gravity.CENTER);flip.setMinWidth(0);flip.setMinHeight(0);flip.setPadding(0,0,0,0);flip.setTextColor(Color.WHITE);flip.setBackground(pill(0xff1b2029,dp(22),0x66545d69));LinearLayout.LayoutParams fp=new LinearLayout.LayoutParams(dp(58),dp(58));fp.setMargins(0,0,dp(8),0);controls.addView(flip,fp);flip.setOnClickListener(v->{if(!recording){front=!front;close();open();}});
  eisButton=new Button(this);eisButton.setText("ESTAB");eisButton.setTextSize(11);eisButton.setAllCaps(false);eisButton.setGravity(Gravity.CENTER);eisButton.setMinHeight(0);eisButton.setPadding(0,0,0,0);eisButton.setTextColor(Color.WHITE);eisButton.setBackground(pill(0xff222731,dp(20),0x443c4555));controls.addView(eisButton,new LinearLayout.LayoutParams(0,dp(58),1));eisButton.setVisibility(View.GONE);
  eisButton.setOnClickListener(v->showStabilization());
  recordTimer=new TextView(this);recordTimer.setText("● 00:00  ·  PRONTO");recordTimer.setTextColor(0xffe8edf3);recordTimer.setGravity(Gravity.CENTER);recordTimer.setTextSize(12);recordTimer.setLetterSpacing(0.12f);recordTimer.setPadding(0,9,0,5);bottom.addView(recordTimer);
  TextView buildMark=new TextView(this);buildMark.setText("REDMICAM  /  PRO   •   2.4");buildMark.setTextSize(10);buildMark.setTextColor(0xff7de0cb);buildMark.setGravity(Gravity.CENTER);bottom.addView(buildMark);buildMark.setVisibility(View.GONE);
  setContentView(screen);manager=(CameraManager)getSystemService(CAMERA_SERVICE);uiHandler.postDelayed(thermalCheck,5000);
  preview.setSurfaceTextureListener(new TextureView.SurfaceTextureListener(){public void onSurfaceTextureAvailable(SurfaceTexture t,int w,int h){permissions();}public void onSurfaceTextureSizeChanged(SurfaceTexture t,int w,int h){}public boolean onSurfaceTextureDestroyed(SurfaceTexture t){close();return true;}public void onSurfaceTextureUpdated(SurfaceTexture t){sampleFocusContrast();}});
 }
 int dp(float n){return (int)(getResources().getDisplayMetrics().density*n+0.5f);}
 android.graphics.drawable.GradientDrawable pill(int color,int radius,int stroke){android.graphics.drawable.GradientDrawable d=new android.graphics.drawable.GradientDrawable();d.setColor(color);d.setCornerRadius(radius);d.setStroke(dp(1),stroke);return d;}
 void showCameraDiagnostics(){if(activeCharacteristics==null){message("Câmera ainda não iniciada");return;}CameraCharacteristics c=activeCharacteristics;StringBuilder info=new StringBuilder();info.append("Câmera: ").append(cameraId).append("\\n");Integer level=c.get(CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL);info.append("Camera2 nível: ").append(level).append("\\n");info.append("JPEG nativo: ").append(photoSize==null?"indisponível":photoSize.getWidth()+" × "+photoSize.getHeight()).append("\\n");int[] capabilities=c.get(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES);boolean raw=false,yuv=false;for(int cap:capabilities==null?new int[0]:capabilities){if(cap==CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_RAW)raw=true;if(cap==CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_YUV_REPROCESSING)yuv=true;}info.append("RAW: ").append(raw?"sim":"não").append("\\nYUV reprocessamento: ").append(yuv?"sim":"não").append("\\n");if(Build.VERSION.SDK_INT>=31){try{android.hardware.camera2.CameraExtensionCharacteristics ec=manager.getCameraExtensionCharacteristics(cameraId);java.util.List<Integer> modes=ec.getSupportedExtensions();info.append("Extensões Xiaomi/Android: ");if(modes.isEmpty())info.append("nenhuma exposta");for(int mode:modes){if(mode==android.hardware.camera2.CameraExtensionCharacteristics.EXTENSION_HDR)info.append("HDR ");else if(mode==android.hardware.camera2.CameraExtensionCharacteristics.EXTENSION_NIGHT)info.append("NOTURNO ");else if(mode==android.hardware.camera2.CameraExtensionCharacteristics.EXTENSION_BOKEH)info.append("RETRATO ");else if(mode==android.hardware.camera2.CameraExtensionCharacteristics.EXTENSION_AUTOMATIC)info.append("AUTO ");else if(mode==android.hardware.camera2.CameraExtensionCharacteristics.EXTENSION_FACE_RETOUCH)info.append("RETOQUE ");else info.append(mode).append(" ");}info.append("\\n");}catch(Exception e){info.append("Extensões: indisponíveis\\n");}}info.append("Zoom Detail: ").append(zoomDetailBoost?"ativado":"desativado").append("\\n");info.append("Zoom por câmera lógica: ").append(logicalMultiCamera?"sim":"não").append("\\n");info.append("Zoom ratio nativo: ").append(zoomRatioSupported?"sim":"não").append("\\n");info.append("Lente física em uso: ").append(activePhysicalLens).append("\\n");info.append("Lentes acessíveis:\\n").append(lensReport).append("\\n");info.append("ISO manual: ").append(manualSensorSupported?"suportado":"não suportado").append("\\n");info.append("ISO monitorado: ").append(currentIso>0?currentIso:"aguardando").append("\\n");info.append("Smart Camera: ").append(smartAuto?"ativa":"desativada").append("\\n");info.append("EIS: ").append(eisAvailable?"sim":"não").append("\\nOIS: ").append(oisAvailable?"sim":"não").append("\\nFlash: ").append(flashAvailable?"sim":"não").append("\\nZoom máximo: ").append(maxZoom).append("×");new android.app.AlertDialog.Builder(this).setTitle("Diagnóstico do sensor").setMessage(info.toString().replace("\\n","\n")).setPositiveButton("OK",null).show();}
 int photoJpegOrientation(){int rotation=getWindowManager().getDefaultDisplay().getRotation();int degrees=rotation==Surface.ROTATION_90?90:rotation==Surface.ROTATION_180?180:rotation==Surface.ROTATION_270?270:0;return front?(orientation+degrees)%360:(orientation-degrees+360)%360;}
 void capture50MpPhoto() {
  if (recording) {
   message("Pare a gravação para fotografar em 50 MP");
   return;
  }
  if (front || photoReader == null || photoSize == null ||
      (long) photoSize.getWidth() * photoSize.getHeight() < 49_000_000L) {
   message("O sistema não disponibilizou JPEG de 50 MP ao app nesta câmera");
   return;
  }
  captureNativePhoto();
 }
 void captureNativePhoto(){if(recording||photoBusy||nativePhotoBusy||camera==null||session==null||photoReader==null){message("Foto nativa indisponível durante vídeo/HDR");return;}nativePhotoBusy=true;try{photoReader.setOnImageAvailableListener(reader->{Image image=null;try{image=reader.acquireLatestImage();if(image==null)return;java.nio.ByteBuffer buffer=image.getPlanes()[0].getBuffer();byte[] jpeg=new byte[buffer.remaining()];buffer.get(jpeg);new Thread(()->saveNativeJpeg(jpeg)).start();}catch(Exception e){message("Falha ao ler JPEG: "+e.getMessage());}finally{if(image!=null)image.close();nativePhotoBusy=false;}},uiHandler);CaptureRequest.Builder request=camera.createCaptureRequest(CameraDevice.TEMPLATE_STILL_CAPTURE);request.addTarget(photoReader.getSurface());apply(request);request.set(CaptureRequest.JPEG_ORIENTATION,photoJpegOrientation());request.set(CaptureRequest.JPEG_QUALITY,(byte)98);try{int[] corrections=activeCharacteristics.get(CameraCharacteristics.DISTORTION_CORRECTION_AVAILABLE_MODES);if(corrections!=null)for(int mode:corrections)if(mode==CaptureRequest.DISTORTION_CORRECTION_MODE_HIGH_QUALITY){request.set(CaptureRequest.DISTORTION_CORRECTION_MODE,mode);break;}}catch(Exception ignored){}session.capture(request.build(),new CameraCaptureSession.CaptureCallback(){@Override public void onCaptureFailed(CameraCaptureSession s,CaptureRequest r,CaptureFailure failure){nativePhotoBusy=false;message("Captura JPEG não suportada");}},uiHandler);}catch(Exception e){nativePhotoBusy=false;message("Falha na foto nativa: "+e.getMessage());}}
 void saveNativeJpeg(byte[] jpeg){Uri uri=null;try{ContentValues values=new ContentValues();values.put(MediaStore.Images.Media.DISPLAY_NAME,"RedmiCam_Nativa_"+System.currentTimeMillis()+".jpg");values.put(MediaStore.Images.Media.MIME_TYPE,"image/jpeg");values.put(MediaStore.Images.Media.RELATIVE_PATH,Environment.DIRECTORY_PICTURES+"/RedmiCamPro");values.put(MediaStore.Images.Media.IS_PENDING,1);ContentResolver resolver=getContentResolver();uri=resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,values);if(uri==null)throw new Exception("Galeria indisponível");try(OutputStream stream=resolver.openOutputStream(uri)){if(stream==null)throw new Exception("Falha de escrita");stream.write(jpeg);}values.clear();values.put(MediaStore.Images.Media.IS_PENDING,0);resolver.update(uri,values,null,null);message("Foto nativa salva · "+(photoSize==null?"JPEG":photoSize.getWidth()+"×"+photoSize.getHeight()));}catch(Exception e){if(uri!=null)getContentResolver().delete(uri,null,null);message("Erro ao salvar JPEG: "+e.getMessage());}}
 void captureComputationalPhoto(){if(recording||photoBusy||nativePhotoBusy||camera==null||session==null||!preview.isAvailable()){message("Encerre a gravação ou aguarde a foto atual");return;}photoBusy=true;final int generation=++captureGeneration;final int originalExposure=exposure;final android.util.Range<Integer> range=activeCharacteristics.get(CameraCharacteristics.CONTROL_AE_COMPENSATION_RANGE);final android.util.Rational evStep=activeCharacteristics.get(CameraCharacteristics.CONTROL_AE_COMPENSATION_STEP);final int step=range==null||evStep==null||evStep.floatValue()<=0?0:Math.max(1,Math.round(1f/evStep.floatValue()));final ArrayList<android.graphics.Bitmap> frames=new ArrayList<>();message("HDR+ · capturando 3 exposições");
   final int[] offsets={-step,0,step};Runnable[] next=new Runnable[1];final int[] index={0};next[0]=()->{if(generation!=captureGeneration||camera==null||!preview.isAvailable()){exposure=originalExposure;photoBusy=false;for(android.graphics.Bitmap b:frames)b.recycle();return;}if(index[0]>=offsets.length){exposure=originalExposure;repeat();new Thread(()->{try{Bitmap result=null, finalPhoto=null;try{result=mergeHdr(frames);if(result==null)throw new Exception("Sem quadros");finalPhoto=enhanceLandscapePhoto(result);savePhoto(finalPhoto);}finally{if(finalPhoto!=null&&finalPhoto!=result)finalPhoto.recycle();if(result!=null&&!frames.contains(result))result.recycle();for(Bitmap f:frames)f.recycle();}}catch(Exception e){message("Falha HDR: "+e.getMessage());}finally{runOnUiThread(()->photoBusy=false);}}).start();return;}exposure=range==null?originalExposure:Math.max(range.getLower(),Math.min(range.getUpper(),originalExposure+offsets[index[0]]));repeat();uiHandler.postDelayed(()->{try{android.graphics.Bitmap b=preview.getBitmap(Math.min(preview.getWidth(),1920),Math.min(preview.getHeight(),1080));if(b!=null)frames.add(b);}catch(Exception ignored){}index[0]++;next[0].run();},220);};next[0].run();}
 Bitmap mergeHdr(ArrayList<Bitmap> frames) {
  if (frames.isEmpty()) return null;
  Bitmap base=frames.get(frames.size()/2);
  if (frames.size()<3) return base;
  int w=base.getWidth(), h=base.getHeight();
  for(Bitmap frame:frames) if(frame.getWidth()!=w||frame.getHeight()!=h) return base;
  int[] normal=new int[w*h], dark=new int[w*h], bright=new int[w*h];
  base.getPixels(normal,0,w,0,0,w,h);
  frames.get(0).getPixels(dark,0,w,0,0,w,h);
  frames.get(2).getPixels(bright,0,w,0,0,w,h);
  int[] darkShift=alignHdrFrame(normal,dark,w,h), brightShift=alignHdrFrame(normal,bright,w,h);
  Bitmap output=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
  int[] row=new int[w];
  for(int y=0;y<h;y++){
   for(int x=0;x<w;x++){
    int i=y*w+x, p=normal[i], luma=focusLuma(p);
    int detail=0;
    if(x>0&&x<w-1&&y>0&&y<h-1){
     int blur=(focusLuma(normal[i-1])+focusLuma(normal[i+1])+focusLuma(normal[i-w])+focusLuma(normal[i+w]))/4;
     int edge=luma-blur;
     if(Math.abs(edge)>=4 && luma>30 && luma<240) detail=Math.max(-5,Math.min(5,edge/5));
    }
    int[] alternate=luma>195?dark:bright;
    int[] shift=luma>195?darkShift:brightShift;
    int weight=luma>195?Math.min(105,(luma-195)*2):Math.min(80,Math.max(0,(62-luma)*2));
    int sx=x+shift[0], sy=y+shift[1];
    if(weight>0&&shift[2]!=0&&sx>0&&sx<w-1&&sy>0&&sy<h-1&&x>0&&x<w-1&&y>0&&y<h-1){
     int j=sy*w+sx, q=alternate[j], altLuma=focusLuma(q);
     int localEdge=hdrGradient(normal,i,w), altEdge=hdrGradient(alternate,j,w);
     if(Math.abs(localEdge-altEdge)<24&&Math.abs(luma-altLuma)<95&&
        (luma>195?altLuma<luma:altLuma>luma)){
      p=0xff000000|(hdrChannel(p,q,16,weight,0)<<16)|(hdrChannel(p,q,8,weight,0)<<8)|hdrChannel(p,q,0,weight,0);
     }
    }
    row[x]=0xff000000|(hdrChannel(p,p,16,0,detail)<<16)|(hdrChannel(p,p,8,0,detail)<<8)|hdrChannel(p,p,0,0,detail);
   }
   output.setPixels(row,0,w,0,y,w,1);
  }
  return output;
 }

 private int hdrChannel(int base,int other,int shift,int weight,int detail){
  int value=((((base>>shift)&255)*(256-weight)+((other>>shift)&255)*weight)>>8)+detail;
  return Math.max(0,Math.min(255,value));
 }

 private int hdrGradient(int[] frame,int i,int w){
  return Math.abs(focusLuma(frame[i+1])-focusLuma(frame[i-1]))+
      Math.abs(focusLuma(frame[i+w])-focusLuma(frame[i-w]));
 }

 private int[] alignHdrFrame(int[] reference,int[] frame,int w,int h){
  int best=Integer.MAX_VALUE,bestX=0,bestY=0, samples=0;
  for(int dy=-12;dy<=12;dy+=3) for(int dx=-12;dx<=12;dx+=3){
   int error=0,count=0;
   for(int y=15;y<h-15;y+=19) for(int x=15;x<w-15;x+=19){
    int i=y*w+x,g=hdrGradient(reference,i,w);
    if(g<12)continue;
    error+=Math.min(64,Math.abs(g-hdrGradient(frame,i+dy*w+dx,w)));
    count++;
   }
   if(count<12)continue;
   int score=error*16/count+Math.abs(dx)+Math.abs(dy);
   if(score<best){best=score;bestX=dx;bestY=dy;samples=count;}
  }
  return new int[]{bestX,bestY,samples>=12&&best<360?1:0};
 }
 void showPhotoEnhancement(){
  String[] modes={"Desligado · imagem original","Paisagem natural · cores e contraste suaves","Paisagem vívida · cores e contraste intensos"};
  new android.app.AlertDialog.Builder(this).setTitle("Embelezador de paisagens · fotos HDR+")
   .setSingleChoiceItems(modes,photoEnhanceMode,(d,n)->{photoEnhanceMode=n;d.dismiss();Toast.makeText(this,"Paisagem: "+modes[n]+". Aplicado às fotos HDR+.",Toast.LENGTH_LONG).show();})
   .setMessage("Realça paisagens nas fotos HDR+ salvas. Não altera o foco nem aplica filtro ao vídeo.")
   .setNegativeButton("Fechar",null).show();
 }
 Bitmap enhanceLandscapePhoto(Bitmap source){
  if(photoEnhanceMode==0||source==null)return source;
  int w=source.getWidth(),h=source.getHeight();
  Bitmap result=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
  int[] pixels=new int[w];
  float saturation=photoEnhanceMode==1?1.10f:1.22f;
  float contrast=photoEnhanceMode==1?1.035f:1.075f;
  float[] hsv=new float[3];
  for(int y=0;y<h;y++){
   source.getPixels(pixels,0,w,0,y,w,1);
   for(int x=0;x<w;x++){
    int color=pixels[x];Color.colorToHSV(color,hsv);
    hsv[1]=Math.min(1f,hsv[1]*saturation);
    int adjusted=Color.HSVToColor(Color.alpha(color),hsv);
    int r=Math.max(0,Math.min(255,Math.round((Color.red(adjusted)-128)*contrast+128)));
    int g=Math.max(0,Math.min(255,Math.round((Color.green(adjusted)-128)*contrast+128)));
    int b=Math.max(0,Math.min(255,Math.round((Color.blue(adjusted)-128)*contrast+128)));
    pixels[x]=Color.argb(Color.alpha(color),r,g,b);
   }
   result.setPixels(pixels,0,w,0,y,w,1);
  }
  return result;
 }
 void savePhoto(android.graphics.Bitmap bitmap)throws Exception{ContentValues values=new ContentValues();values.put(MediaStore.Images.Media.DISPLAY_NAME,"RedmiCam_HDR_"+System.currentTimeMillis()+".jpg");values.put(MediaStore.Images.Media.MIME_TYPE,"image/jpeg");values.put(MediaStore.Images.Media.RELATIVE_PATH,Environment.DIRECTORY_PICTURES+"/RedmiCamPro");values.put(MediaStore.Images.Media.IS_PENDING,1);ContentResolver resolver=getContentResolver();Uri uri=resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,values);if(uri==null)throw new Exception("Galeria indisponível");try(OutputStream out=resolver.openOutputStream(uri)){if(out==null||!bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG,94,out))throw new Exception("JPEG não salvo");}values.clear();values.put(MediaStore.Images.Media.IS_PENDING,0);resolver.update(uri,values,null,null);message("Foto HDR+ salva · Galeria");}
 void addShortcut(LinearLayout parent,String label,Runnable action){
  TextView b=new TextView(this);b.setText(label);b.setTextSize(11);b.setTypeface(null,Typeface.BOLD);b.setGravity(Gravity.CENTER);b.setTextColor(0xffe9f7ff);b.setSingleLine(true);b.setEllipsize(android.text.TextUtils.TruncateAt.END);
  android.graphics.drawable.GradientDrawable bg=new android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.TL_BR,new int[]{0xff16324a,0xff17243c});bg.setCornerRadius(dp(14));bg.setStroke(dp(1),0xff3b7188);
  b.setBackground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x5576dce9),bg,null));b.setPadding(dp(5),0,dp(5),0);
  LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(parent.getParent() instanceof android.widget.HorizontalScrollView?dp(88):0,dp(44),parent.getParent() instanceof android.widget.HorizontalScrollView?0:1);p.setMargins(dp(3),dp(3),dp(3),dp(3));parent.addView(b,p);
  b.setOnClickListener(v->{b.animate().scaleX(0.93f).scaleY(0.93f).setDuration(85).withEndAction(()->b.animate().scaleX(1f).scaleY(1f).setDuration(140).start()).start();action.run();});
 }

 void updateQualityLabel(){qualityLabel.setText(size.getHeight()+"p · "+fps+"fps");}
  static final int REQUEST_AI_STUDIO=2719;
 void openAiStudio(){if(aiStudioBusy){Toast.makeText(this,"Aguarde o processamento",Toast.LENGTH_SHORT).show();return;}Intent pick=new Intent(Intent.ACTION_OPEN_DOCUMENT);pick.addCategory(Intent.CATEGORY_OPENABLE);pick.setType("image/*");try{startActivityForResult(pick,REQUEST_AI_STUDIO);}catch(Exception e){Toast.makeText(this,"Não foi possível abrir as fotos",Toast.LENGTH_LONG).show();}}
 @Override protected void onActivityResult(int requestCode,int resultCode,Intent data){super.onActivityResult(requestCode,resultCode,data);if(requestCode!=REQUEST_AI_STUDIO||resultCode!=RESULT_OK||data==null||data.getData()==null)return;Uri selected=data.getData();aiStudioBusy=true;Toast.makeText(this,"AI Studio: aprimorando foto...",Toast.LENGTH_SHORT).show();new Thread(()->{Bitmap source=null,enhanced=null;try{BitmapFactory.Options bounds=new BitmapFactory.Options();bounds.inJustDecodeBounds=true;try(java.io.InputStream in=getContentResolver().openInputStream(selected)){BitmapFactory.decodeStream(in,null,bounds);}if(bounds.outWidth<=0||bounds.outHeight<=0)throw new Exception("Imagem inválida");int sample=1;while(Math.max(bounds.outWidth/sample,bounds.outHeight/sample)>2048)sample*=2;BitmapFactory.Options opts=new BitmapFactory.Options();opts.inSampleSize=sample;opts.inPreferredConfig=Bitmap.Config.ARGB_8888;try(java.io.InputStream in=getContentResolver().openInputStream(selected)){source=BitmapFactory.decodeStream(in,null,opts);}if(source==null)throw new Exception("Não foi possível ler a foto");int rotation=0;try(java.io.InputStream in=getContentResolver().openInputStream(selected)){android.media.ExifInterface exif=new android.media.ExifInterface(in);int orientation=exif.getAttributeInt(android.media.ExifInterface.TAG_ORIENTATION,1);rotation=orientation==6?90:orientation==3?180:orientation==8?270:0;}catch(Exception ignored){}if(rotation!=0){Matrix matrix=new Matrix();matrix.postRotate(rotation);Bitmap rotated=Bitmap.createBitmap(source,0,0,source.getWidth(),source.getHeight(),matrix,true);if(rotated!=source){source.recycle();source=rotated;}}int width=source.getWidth(),height=source.getHeight();enhanced=GPUPhotoProcessor.process(source,width,height);saveStudioPhoto(enhanced);runOnUiThread(()->Toast.makeText(this,"Foto aprimorada salva em RedmiCamPro",Toast.LENGTH_LONG).show());}catch(Exception e){final String reason=e.getMessage();runOnUiThread(()->Toast.makeText(this,"AI Studio: "+reason,Toast.LENGTH_LONG).show());}finally{if(enhanced!=null&&enhanced!=source&&!enhanced.isRecycled())enhanced.recycle();if(source!=null&&!source.isRecycled())source.recycle();aiStudioBusy=false;}}).start();}
 void saveStudioPhoto(Bitmap bitmap)throws Exception{Uri result=null;ContentResolver resolver=getContentResolver();try{ContentValues values=new ContentValues();values.put(MediaStore.Images.Media.DISPLAY_NAME,"RedmiCam_Studio_"+System.currentTimeMillis()+".jpg");values.put(MediaStore.Images.Media.MIME_TYPE,"image/jpeg");values.put(MediaStore.Images.Media.RELATIVE_PATH,Environment.DIRECTORY_PICTURES+"/RedmiCamPro");values.put(MediaStore.Images.Media.IS_PENDING,1);result=resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,values);if(result==null)throw new Exception("Falha na galeria");try(OutputStream out=resolver.openOutputStream(result)){if(out==null||!bitmap.compress(Bitmap.CompressFormat.JPEG,96,out))throw new Exception("Falha ao salvar");}values.clear();values.put(MediaStore.Images.Media.IS_PENDING,0);resolver.update(result,values,null,null);}catch(Exception e){if(result!=null)resolver.delete(result,null,null);throw e;}}
  void openGallery(){try{android.content.Intent miui=new android.content.Intent(android.content.Intent.ACTION_MAIN);miui.addCategory(android.content.Intent.CATEGORY_APP_GALLERY);miui.setPackage("com.miui.gallery");startActivity(miui);return;}catch(Exception ignored){}try{android.content.Intent gallery=new android.content.Intent(android.content.Intent.ACTION_MAIN);gallery.addCategory(android.content.Intent.CATEGORY_APP_GALLERY);startActivity(gallery);return;}catch(Exception ignored){}try{android.content.Intent i=new android.content.Intent(android.content.Intent.ACTION_VIEW);i.setDataAndType(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,"image/*");startActivity(android.content.Intent.createChooser(i,"Escolher galeria"));}catch(Exception e){message("Galeria do celular não encontrada");}}
 boolean supportsVideoEncoderSize(int w,int h){
  try{
   android.media.MediaCodecList list=new android.media.MediaCodecList(android.media.MediaCodecList.REGULAR_CODECS);
   for(android.media.MediaCodecInfo info:list.getCodecInfos()){
    if(!info.isEncoder())continue;
    for(String type:info.getSupportedTypes())if("video/avc".equalsIgnoreCase(type)){
     android.media.MediaCodecInfo.VideoCapabilities cap=info.getCapabilitiesForType(type).getVideoCapabilities();
     if(cap!=null&&cap.isSizeSupported(w,h))return true;
    }
   }
  }catch(Exception ignored){}
  return w<=1920&&h<=1080;
 }
 void showResolution(){
  if(recording){message("Pare a gravação para alterar resolução");return;}
  java.util.ArrayList<Size> available=new java.util.ArrayList<>(supportedVideoSizes);
  if(available.isEmpty()){message("Nenhuma resolução adicional confirmada");return;}
  java.util.Collections.sort(available,(a,b)->Long.compare((long)b.getWidth()*b.getHeight(),(long)a.getWidth()*a.getHeight()));
  String[] labels=new String[available.size()];int selected=0;
  for(int i=0;i<available.size();i++){Size v=available.get(i);labels[i]=v.getWidth()+" × "+v.getHeight()+(v.getWidth()==1920&&v.getHeight()==1080?" · padrão Redmi 15C":"");if(v.equals(size))selected=i;}
  new android.app.AlertDialog.Builder(this).setTitle("Resolução de vídeo · compatibilidade").setSingleChoiceItems(labels,selected,(d,n)->{
   Size chosen=available.get(n);preferredVideoSize=chosen;size=chosen;
   if(chosen.getWidth()>1920||chosen.getHeight()>1080)bitrate=Math.max(bitrate,35000000);
   else if(bitrate>26000000)bitrate=20000000;
   fps60Available=false;try{
    CameraCharacteristics c=activeCharacteristics;
    StreamConfigurationMap map=c.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP);
    long duration=map.getOutputMinFrameDuration(MediaRecorder.class,chosen);
    android.util.Range<Integer>[] ranges=c.get(CameraCharacteristics.CONTROL_AE_AVAILABLE_TARGET_FPS_RANGES);
    if(ranges!=null)for(android.util.Range<Integer> range:ranges)if(range.getLower()<=60&&range.getUpper()>=60)fps60Available=true;
    if(duration>0&&duration>1000000000L/60)fps60Available=false;
   }catch(Exception ignored){}
   if(!fps60Available)fps=30;
   updateQualityLabel();configure(false);d.dismiss();message("Resolução: "+chosen.getWidth()+" × "+chosen.getHeight());
  }).setNegativeButton("Cancelar",null).show();
 }
 void showFps(){new android.app.AlertDialog.Builder(this).setTitle("Quadros por segundo").setSingleChoiceItems(new String[]{"30 FPS · padrão","60 FPS · "+(fps60Available?"disponível":"indisponível")},fps==60?1:0,(d,n)->{if(recording){message("Pare a gravação para alterar FPS");d.dismiss();return;}if(n==1&&!fps60Available){message("60 FPS não suportado para esta câmera em "+size);d.dismiss();return;}fps=n==1?60:30;updateQualityLabel();d.dismiss();}).setNegativeButton("Fechar",null).show();}
 void showQuality(){new android.app.AlertDialog.Builder(this).setTitle("Qualidade da gravação").setSingleChoiceItems(new String[]{"Alta · 20 Mbps","Equilibrada · 12 Mbps","Leve · 8 Mbps"},bitrate==20000000?0:bitrate==12000000?1:2,(d,n)->{bitrate=n==0?20000000:n==1?12000000:8000000;updateQualityLabel();d.dismiss();}).setNegativeButton("Fechar",null).show();}
 void showIsoPro(){if(!manualSensorSupported||isoLimits==null||shutterLimits==null){new android.app.AlertDialog.Builder(this).setTitle("ISO Pro").setMessage("Esta câmera não expõe controles manuais de ISO e obturador pelo Camera2. O Smart Camera continua disponível.").setPositiveButton("OK",null).show();return;}final int[] choices={100,200,400,800,1600,3200};java.util.ArrayList<String> labels=new java.util.ArrayList<>();java.util.ArrayList<Integer> isos=new java.util.ArrayList<>();labels.add("AUTO · câmera decide ISO e obturador");for(int iso:choices)if(iso>=isoLimits.getLower()&&iso<=isoLimits.getUpper()){isos.add(iso);labels.add("ISO "+iso+" · 1/60 s (se suportado)");}new android.app.AlertDialog.Builder(this).setTitle("ISO Pro · RedmiCam").setSingleChoiceItems(labels.toArray(new String[0]),manualExposure?Math.max(0,isos.indexOf(manualIso)+1):0,(dialog,n)->{if(recording){message("Altere ISO antes de iniciar vídeo");dialog.dismiss();return;}if(n==0){manualExposure=false;smartAuto=true;}else{manualExposure=true;manualIso=isos.get(n-1);long desired=1000000000L/Math.max(30,fps*2);manualShutterNs=Math.max(shutterLimits.getLower(),Math.min(shutterLimits.getUpper(),desired));smartAuto=false;}repeat();dialog.dismiss();message(manualExposure?"ISO "+manualIso+" · obturador manual":"ISO automático ativado");}).setNegativeButton("Fechar",null).show();}
 void showZoomQuality(){new android.app.AlertDialog.Builder(this).setTitle("Zoom Detail · qualidade").setMessage("Ativa processamento de detalhes e redução de ruído de alta qualidade ao aproximar a imagem. Usa o zoom óptico nativo quando disponível. Não recupera detalhes que o sensor não capturou.\n\nAcima de 3× o resultado depende muito da luz e do sensor.").setSingleChoiceItems(new String[]{"Automático · preservar detalhes","Desativado · priorizar desempenho"},zoomDetailBoost?0:1,(d,n)->{zoomDetailBoost=n==0;repeat();d.dismiss();}).setNegativeButton("Fechar",null).show();}
 void showSmartAuto(){new android.app.AlertDialog.Builder(this).setTitle("Smart Camera · Redmi 15C").setMessage("Ajusta redução de ruído e nitidez conforme ISO real do sensor. Mantém vídeo em 1080p e protege contra aquecimento.\n\nISO atual: "+(currentIso>0?currentIso:"aguardando")+".").setPositiveButton(smartAuto?"Desativar":"Ativar",(d,w)->{smartAuto=!smartAuto;message(smartAuto?"Smart Camera ativada":"Smart Camera desativada");}).setNeutralButton("Diagnóstico",(d,w)->showCameraDiagnostics()).setNegativeButton("Fechar",null).show();}
 void showPerformance(){new android.app.AlertDialog.Builder(this).setTitle("Desempenho e qualidade").setSingleChoiceItems(new String[]{"Equilibrado · 1080p/30 · ruído e nitidez rápidos","Detalhes · 1080p/30 · processamento de alta qualidade","Economia · 1080p/30 · 12 Mbps"},performanceProfile,(d,n)->{if(recording){message("Pare a gravação para trocar o perfil");d.dismiss();return;}performanceProfile=n;fps=30;bitrate=n==2?12000000:20000000;noiseMode=n==1?2:1;sharpnessMode=n==1?2:1;updateQualityLabel();repeat();d.dismiss();message("Perfil aplicado: "+new String[]{"Equilibrado","Detalhes","Economia"}[n]);}).setNegativeButton("Fechar",null).show();}
 void updateTorchButton(){runOnUiThread(()->{if(torchButton!=null){torchButton.setText(torchOn?"⚡ ON":"⚡");torchButton.setEnabled(flashAvailable);torchButton.setContentDescription(torchOn?"Desligar lanterna":"Ligar lanterna");torchButton.setAlpha(flashAvailable?1f:0.35f);torchButton.setBackground(pill(torchOn?0xffb67e12:0xee151922,dp(16),torchOn?0xffffd45e:0x66565d6a));}});}
 void toggleTorch(){if(!flashAvailable){message("Lanterna indisponível nesta câmera");return;}if(camera==null||session==null){message("Aguarde a câmera iniciar");return;}torchOn=!torchOn;repeat();updateTorchButton();message(torchOn?"Lanterna ligada · toque para desligar":"Lanterna desligada");}
 void adjustExposure(float delta){long now=android.os.SystemClock.uptimeMillis();if(now-lastExposureGesture<80)return;lastExposureGesture=now;if(activeCharacteristics==null||aeLocked)return;android.util.Range<Integer> r=activeCharacteristics.get(CameraCharacteristics.CONTROL_AE_COMPENSATION_RANGE);if(r==null)return;int step=delta>0?1:-1;int next=Math.max(r.getLower(),Math.min(r.getUpper(),exposure+step));if(next!=exposure){exposure=next;repeat();message("Exposição: "+exposure+" · deslize para ajustar");}}
 void toggleNight(){nightMode=!nightMode;if(nightMode){fps=30;noiseMode=thermalSaving?1:2;sharpnessMode=0;exposure=0;}else{noiseMode=1;sharpnessMode=1;}updateQualityLabel();repeat();message(nightMode?"NOITE · redução de ruído e bordas suaves":"NOITE desligado");}
 void monitorThermal(){if(Build.VERSION.SDK_INT>=29){try{android.os.PowerManager pm=(android.os.PowerManager)getSystemService(POWER_SERVICE);if(pm!=null){thermalStatus=pm.getCurrentThermalStatus();boolean hot=thermalStatus>=android.os.PowerManager.THERMAL_STATUS_MODERATE;if(hot&&!thermalSaving){thermalSaving=true;noiseMode=1;sharpnessMode=1;message("Temperatura elevada: processamento leve ativado");repeat();}if(!hot&&thermalSaving){thermalSaving=false;message("Temperatura normalizada");}if(thermalLabel!=null)thermalLabel.setText(hot?"TÉRMICO · PROTEÇÃO":"TÉRMICO · NORMAL");}}catch(Exception ignored){}}if(!isFinishing()&&!isDestroyed())uiHandler.postDelayed(thermalCheck,5000);}
 Runnable thermalCheck=()->monitorThermal();
 void toggleBokehPreview(){bokehPreview=!bokehPreview;bokehRecord=bokehPreview;bokehTracker.reset();if(!bokehPreview){bokehOverlay.setVisibility(View.GONE);bokehOverlay.setImageDrawable(null);if(bokehLastFrame!=null){bokehLastFrame.recycle();bokehLastFrame=null;}}else{Toast.makeText(this,"Segmentação experimental: prévia e exportação de vídeo",Toast.LENGTH_LONG).show();updateBokehPreview();}}
 void updateBokehPreview(){if(!bokehPreview||!preview.isAvailable()||isFinishing())return;if(bokehProcessing){uiHandler.postDelayed(()->updateBokehPreview(),390);return;}long now=android.os.SystemClock.elapsedRealtime();if(now-bokehFrameTime<350){uiHandler.postDelayed(()->updateBokehPreview(),350);return;}bokehFrameTime=now;final float fx=bokehX,fy=bokehY;Bitmap shot=null;try{shot=preview.getBitmap(240,Math.max(1,Math.round(240f*preview.getHeight()/Math.max(1,preview.getWidth()))));}catch(Exception ignored){}if(shot!=null){bokehProcessing=true;final Bitmap frame=shot;new Thread(()->{Bitmap result=null;try{result=bokehTracker.render(frame,fx,fy);final Bitmap ready=result;runOnUiThread(()->{if(bokehPreview){Bitmap old=bokehLastFrame;bokehLastFrame=ready;bokehOverlay.setImageBitmap(ready);bokehOverlay.setVisibility(View.VISIBLE);if(old!=null&&old!=ready)old.recycle();}else ready.recycle();});}catch(Exception ignored){if(result!=null)result.recycle();}finally{frame.recycle();bokehProcessing=false;}}).start();}uiHandler.postDelayed(()->updateBokehPreview(),390);}
 void showFocus(){String[] options={"Automático contínuo","Selecionar objeto tocando na tela","PERTO · objetos próximos","MEIO · distância intermediária","LONGE · paisagem / infinito","Travar / destravar exposição","Modo Retrato · prévia + vídeo salvo","Foco estável · "+(stableAutofocus?"ligado":"desligado")+" (reduz busca contínua)","Céu e paisagem","Automático adaptativo"};new android.app.AlertDialog.Builder(this).setTitle("Foco Pro · selecione a distância").setSingleChoiceItems(options,skyMode?8:adaptiveFocus&&!stableAutofocus&&focusDepthMode==0&&!focusLocked?9:focusDepthMode==1?2:focusDepthMode==2?3:focusDepthMode==3?4:focusLocked?1:0,(d,n)->{if(n==8||n==9){
   skyMode=n==8;adaptiveFocus=n==9;stableAutofocus=false;
   focusDepthMode=0;focusLocked=false;focusArea=null;
   focusMarker.removeCallbacks(hideFocus);focusMarker.setVisibility(View.GONE);
   resetAdaptiveFocus();repeat();savePreferences();
   if(skyMode&&!canHoldFocus()) message("Céu e paisagem: exposição ativa; trava de foco indisponível");
   d.dismiss();return;
  }if(n<=4||n==7){skyMode=false;adaptiveFocus=false;resetAdaptiveFocus();savePreferences();}
  if(n==7){stableAutofocus=!stableAutofocus;focusLocked=false;focusArea=null;repeat();savePreferences();message(stableAutofocus?"Foco estável ativado":"Foco contínuo ativado");d.dismiss();return;}if(n==6){toggleBokehPreview();d.dismiss();return;}if(n==5){aeLocked=!aeLocked;repeat();d.dismiss();Toast.makeText(this,aeLocked?"Exposição travada":"Exposição automática",Toast.LENGTH_SHORT).show();return;}if(n==0){focusDepthMode=0;focusLocked=false;focusArea=null;focusMarker.removeCallbacks(hideFocus);focusMarker.setVisibility(View.GONE);repeat();}else if(n==1){focusDepthMode=0;focusLocked=false;focusArea=null;focusMarker.removeCallbacks(hideFocus);focusMarker.setVisibility(View.GONE);repeat();Toast.makeText(this,"Toque no carro ou objeto na imagem",Toast.LENGTH_LONG).show();}else{Float min=activeCharacteristics==null?null:activeCharacteristics.get(CameraCharacteristics.LENS_INFO_MINIMUM_FOCUS_DISTANCE);if(min==null||min<=0f){Toast.makeText(this,"Esta lente não permite ajustar a distância manualmente. Use o foco por toque.",Toast.LENGTH_LONG).show();d.dismiss();return;}focusDepthMode=n-1;manualFocusDiopters=n==2?min*0.85f:n==3?Math.min(min,0.7f):0f;focusLocked=false;focusArea=null;repeat();Toast.makeText(this,n==2?"Foco perto":n==3?"Foco intermediário":"Foco longe",Toast.LENGTH_SHORT).show();}d.dismiss();}).setNegativeButton("Fechar",null).show();}
 void showWhiteBalance(){String[] labels={"Automático","Luz do dia","Nublado","Incandescente","Fluorescente"};new android.app.AlertDialog.Builder(this).setTitle("Balanço de branco").setSingleChoiceItems(labels,whiteBalance,(d,n)->{whiteBalance=n;repeat();d.dismiss();}).setNegativeButton("Fechar",null).show();}
 void showDetail(){new android.app.AlertDialog.Builder(this).setTitle("Redução de ruído · Camera2").setSingleChoiceItems(new String[]{"Desligada · preserva textura","Rápida · leve","Alta qualidade · quando suportada"},noiseMode,(d,n)->{noiseMode=n;repeat();d.dismiss();message("Redução de ruído: "+new String[]{"Desligada","Rápida","Alta qualidade"}[n]);}).setNegativeButton("Fechar",null).show();}
 void showSharpness(){new android.app.AlertDialog.Builder(this).setTitle("Nitidez · processamento Camera2").setSingleChoiceItems(new String[]{"Natural · sem realce","Detalhada · rápido","Forte · alta qualidade (se suportada)"},sharpnessMode,(d,n)->{sharpnessMode=n;repeat();d.dismiss();message("Nitidez: "+new String[]{"Natural","Detalhada","Forte"}[n]);}).setNegativeButton("Fechar",null).show();}
 void showProfiles(){new android.app.AlertDialog.Builder(this).setTitle("Perfis de imagem").setSingleChoiceItems(new String[]{"Natural · automático","Quente · balanço de branco dia","Cinemático · ruído baixo, bordas suaves","Vívido · realce de bordas"},colorProfile,(d,n)->{colorProfile=n;whiteBalance=n==1?1:0;sharpnessMode=n==3?2:n==2?0:1;noiseMode=n==2?2:1;repeat();d.dismiss();message("Perfil "+new String[]{"Natural","Quente","Cinemático","Vívido"}[n]);}).setNegativeButton("Fechar",null).show();}
 void showColor(){new android.app.AlertDialog.Builder(this).setTitle("Cor do vídeo").setSingleChoiceItems(new String[]{"Natural","Preto e branco","Sépia"},effect,(d,n)->{effect=n;repeat();d.dismiss();}).setNegativeButton("Fechar",null).show();}
 void updateTimer(){if(!recording)return;long now=recordingPaused?pausedAt:android.os.SystemClock.elapsedRealtime();long sec=Math.max(0,(now-recordingStarted-totalPausedMs)/1000);recordTimer.setText(String.format(java.util.Locale.US,recordingPaused?"Ⅱ PAUSADO  %02d:%02d":"● GRAVANDO  %02d:%02d",sec/60,sec%60));uiHandler.postDelayed(()->updateTimer(),1000);}
 void applyInstagramSkyProfile() {
  if(recording||photoBusy||nativePhotoBusy){
   message("Encerre a captura antes de ativar o perfil");
   return;
  }
  if(camera==null||session==null){
   message("Aguarde a câmera iniciar");
   return;
  }
  if(front){
   message("Use a câmera traseira para aplicar Céu para Instagram");
   return;
  }
  Size fullHd=new Size(1920,1080);
  if(supportedVideoSizes.contains(fullHd)){
   preferredVideoSize=fullHd;
   size=fullHd;
  }
  fps=30;
  skyMode=true;
  adaptiveFocus=false;
  stableAutofocus=false;
  focusDepthMode=0;
  focusLocked=false;
  focusArea=null;
  focusMarker.removeCallbacks(hideFocus);
  focusMarker.setVisibility(View.GONE);
  resetAdaptiveFocus();
  updateQualityLabel();
  repeat();
  savePreferences();
  String focusNote=canHoldFocus()?"foco distante":"foco automático";
  message("Céu para Instagram · "+size.getHeight()+"p/30 · "+focusNote);
 }

  void showVideoPro(){String[] names={"Cinemático · cores naturais e 30 FPS","Movimento · priorizar 60 FPS quando disponível","Noturno · 30 FPS e ruído reduzido","Máxima qualidade · 30 FPS e bitrate alto"};new android.app.AlertDialog.Builder(this).setTitle("Vídeo Pro · otimização de gravação").setItems(names,(dialog,choice)->{if(recording){Toast.makeText(this,"Pare a gravação para mudar o perfil",Toast.LENGTH_LONG).show();return;}effect=0;manualExposure=false;aeLocked=false;whiteBalance=0;switch(choice){case 0:fps=30;colorProfile=2;sharpnessMode=0;noiseMode=2;bitrate=20000000;stabilizationMode=0;break;case 1:fps=fps60Available?60:30;colorProfile=0;sharpnessMode=1;noiseMode=1;bitrate=20000000;stabilizationMode=0;break;case 2:fps=30;colorProfile=2;sharpnessMode=0;noiseMode=2;bitrate=16000000;stabilizationMode=0;break;default:fps=30;colorProfile=0;sharpnessMode=1;noiseMode=2;bitrate=26000000;stabilizationMode=0;break;}updateQualityLabel();repeat();Toast.makeText(this,names[choice]+(choice==1&&!fps60Available?" · usando 30 FPS":""),Toast.LENGTH_LONG).show();}).setNegativeButton("Fechar",null).show();}
  void showSettings(){
  String eisState=stabilizationLabel();
  String[] options={"QUALIDADE  · "+bitrate/1000000+" Mbps","ESTABILIZAÇÃO  · "+eisState,"RESOLUÇÃO  · "+size.getWidth()+"×"+size.getHeight(),"FPS  · "+fps,"FOCO E EXPOSIÇÃO","BALANÇO DE BRANCO","REDUÇÃO DE RUÍDO","NITIDEZ","PERFIL DE COR","GRADE 3×3","DESEMPENHO","EXPOSIÇÃO  · "+exposure,"COR  · "+(effect==0?"Natural":effect==1?"Mono":"Sépia"),"SUAVIZAÇÃO  · redução de ruído","ZOOM  · até "+String.format(java.util.Locale.US,"%.1f×",maxZoom),"SALVAMENTO E FORMATO","DIAGNÓSTICO DO SENSOR","FOTO NATIVA · RESOLUÇÃO MÁXIMA","SMART CAMERA · AUTO ISO","ISO PRO · EXPOSIÇÃO MANUAL","ZOOM DETAIL · QUALIDADE","AI STUDIO · APRIMORAR FOTO","VÍDEO PRO · PERFIS DE GRAVAÇÃO","EMBELEZADOR DE PAISAGEM · FOTO HDR+","ESTABILIZAÇÃO SOFTWARE · VÍDEO"};
  String[] titles={"Qualidade","Estab. nativa","Resolução","FPS","Foco e exposição","Balanço branco","Ruído","Nitidez","Perfis de cor","Grade 3×3","Desempenho","Exposição","Efeitos de cor","Suavização","Zoom","Arquivos","Sensor","Foto nativa","Smart Camera","ISO Pro","Zoom Detail","AI Studio","Vídeo Pro","Paisagem HDR+","Estab. inteligente"};
  String[] symbols={"◆","▣","▥","◷","◎","☀","≋","✦","◈","▦","⚡","◐","◉","≈","⊕","▤","⌁","▣","✧","◴","⌕","✦","▶","❀","◈"};
  int[] accents={0xff4ecdc4,0xff67b7ff,0xffe7b35d,0xff9e8cff,0xffffb86c,0xffffce73,0xff8cc9d8,0xffef9cb4,0xffa99cff,0xff74d6ba,0xfff7a75b,0xffffcb75,0xffcba5ff,0xff7bcfd8,0xff76baff,0xff90a7ff,0xff75cdd1,0xfff5b774,0xff6dd5ac,0xffa4a0ff,0xff74c4ff,0xfff69bbf,0xffff9d78,0xff86dca4,0xff75c9ff};
  LinearLayout panel=new LinearLayout(this);panel.setOrientation(LinearLayout.VERTICAL);panel.setPadding(dp(14),dp(12),dp(14),dp(12));panel.setBackgroundColor(0xff0d1523);
  TextView heading=new TextView(this);heading.setText("REDMICAM  /  CONTROLES");heading.setTextColor(0xffeaf4ff);heading.setTypeface(null,Typeface.BOLD);heading.setTextSize(18);heading.setPadding(dp(6),dp(4),0,dp(6));panel.addView(heading);
  TextView subtitle=new TextView(this);subtitle.setText("Toque para configurar • ajustes organizados por categoria");subtitle.setTextColor(0xff91a8c0);subtitle.setTextSize(12);subtitle.setPadding(dp(6),0,0,dp(12));panel.addView(subtitle);
  int[] starts={0,4,10,17,21},ends={4,10,17,21,25};String[] groups={"CAPTURA","IMAGEM E COR","AJUSTES E SISTEMA","RECURSOS PRO","MODOS INTELIGENTES"};
  for(int group=0;group<groups.length;group++){
   TextView section=new TextView(this);section.setText(groups[group]);section.setTextColor(0xff66cfc9);section.setTypeface(null,Typeface.BOLD);section.setTextSize(11);section.setLetterSpacing(0.14f);section.setPadding(dp(6),dp(14),0,dp(8));panel.addView(section);
   for(int idx=starts[group];idx<ends[group];idx+=2){
    LinearLayout line=new LinearLayout(this);line.setOrientation(LinearLayout.HORIZONTAL);panel.addView(line);
    for(int j=idx;j<Math.min(idx+2,ends[group]);j++){
     final int which=j;LinearLayout tile=new LinearLayout(this);tile.setOrientation(LinearLayout.VERTICAL);tile.setGravity(Gravity.CENTER_VERTICAL);tile.setPadding(dp(10),dp(8),dp(8),dp(8));
     android.graphics.drawable.GradientDrawable base=new android.graphics.drawable.GradientDrawable();base.setColor(0xff172438);base.setCornerRadius(dp(16));base.setStroke(dp(1),0xff30465c);
     android.graphics.drawable.RippleDrawable ripple=new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x4475d9f0),base,null);tile.setBackground(ripple);
     TextView glyph=new TextView(this);glyph.setText(symbols[j]);glyph.setTextColor(accents[j]);glyph.setTextSize(18);glyph.setTypeface(null,Typeface.BOLD);tile.addView(glyph);
     TextView label=new TextView(this);label.setText(titles[j]);label.setTextColor(0xffedf5ff);label.setTextSize(12);label.setTypeface(null,Typeface.BOLD);label.setMaxLines(2);tile.addView(label);
     tile.setClickable(true);tile.setFocusable(true);tile.setContentDescription(titles[j]);tile.setOnClickListener(v->{v.animate().scaleX(0.96f).scaleY(0.96f).setDuration(90).withEndAction(()->v.animate().scaleX(1f).scaleY(1f).setDuration(140).start()).start();uiHandler.postDelayed(()->runSettingAction(which),105);});
     LinearLayout.LayoutParams tp=new LinearLayout.LayoutParams(0,dp(104),1);tp.setMargins(dp(4),dp(4),dp(4),dp(4));line.addView(tile,tp);
    }
   }
  }
  android.widget.ScrollView scroll=new android.widget.ScrollView(this);scroll.addView(panel);
  android.app.AlertDialog dialog=new android.app.AlertDialog.Builder(this).setView(scroll).setPositiveButton("Concluído",null).create();dialog.setOnDismissListener(d->savePreferences());dialog.show();if(dialog.getWindow()!=null){dialog.getWindow().setBackgroundDrawableResource(android.R.color.black);dialog.getWindow().setLayout(Math.min(getResources().getDisplayMetrics().widthPixels-dp(20),dp(480)),(int)(getResources().getDisplayMetrics().heightPixels*0.82f));}
 }
 void runSettingAction(int which){
    if(which==0)new android.app.AlertDialog.Builder(this).setTitle("Qualidade de vídeo").setSingleChoiceItems(new String[]{"20 Mbps · alta","12 Mbps · equilibrada","8 Mbps · econômica"},bitrate==20000000?0:bitrate==12000000?1:2,(dialog,n)->{bitrate=n==0?20000000:n==1?12000000:8000000;updateQualityLabel();dialog.dismiss();}).setNegativeButton("Cancelar",null).show();
    else if(which==1)showStabilization();
    else if(which==2)showResolution();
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
    else if(which==15)new android.app.AlertDialog.Builder(this).setMessage("Vídeos em MP4/H.264, FPS selecionável, salvos na Galeria em Movies/RedmiCamPro. EIS depende do suporte Camera2 do aparelho.").setPositiveButton("OK",null).show();else if(which==16)showCameraDiagnostics();else if(which==17)captureNativePhoto();else if(which==18)showSmartAuto();else if(which==19)showIsoPro();else if(which==20)showZoomQuality();else if(which==21)openAiStudio();else if(which==22)showVideoPro();else if(which==23)showPhotoEnhancement();else if(which==24)showSoftwareStabilization();
 }
 android.graphics.drawable.GradientDrawable makeCircle(int color){android.graphics.drawable.GradientDrawable d=new android.graphics.drawable.GradientDrawable();d.setColor(color);d.setCornerRadius(100);return d;}
 void showExposure(){final int[] values={-3,-2,-1,0,1,2,3};String[] names={"-3","-2","-1","0","+1","+2","+3"};new android.app.AlertDialog.Builder(this).setTitle("Compensação de exposição").setSingleChoiceItems(names,exposure+3,(dialog,n)->{exposure=values[n];repeat();dialog.dismiss();}).setNegativeButton("Cancelar",null).show();}
 String stabilizationLabel(){switch(stabilizationMode){case 1:return "Desligada";case 2:return eisAvailable?"EIS":"EIS indisponível";case 3:return oisAvailable?"OIS":"OIS indisponível";default:return eisAvailable?"Auto · EIS":oisAvailable?"Auto · OIS":"Auto · sem estabilização";}}
 void showSoftwareStabilization(){
  String[] options={"Desligado · vídeo original","Paisagem · estabilizar cenário","Retrato · acompanhar rosto","Automático · rosto ou paisagem"};
  LinearLayout layout=new LinearLayout(this);layout.setOrientation(LinearLayout.VERTICAL);layout.setPadding(dp(18),dp(8),dp(18),dp(10));
  TextView value=new TextView(this);value.setTextColor(0xff72e3d1);value.setTextSize(19);value.setTypeface(null,Typeface.BOLD);value.setText("Intensidade: "+softwareStabilizationStrength+"%");layout.addView(value);
  SeekBar slider=new SeekBar(this);slider.setMax(100);slider.setProgress(softwareStabilizationStrength);layout.addView(slider);
  TextView hint=new TextView(this);hint.setText("Mais intensidade = mais correção e arrasto suave. Aumenta com o zoom. Recorte necessário; vídeo original preservado.");hint.setTextColor(0xffc6d4e2);hint.setTextSize(12);layout.addView(hint);
  slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
   public void onProgressChanged(SeekBar bar,int progress,boolean fromUser){value.setText("Intensidade: "+progress+"%");}
   public void onStartTrackingTouch(SeekBar bar){}
   public void onStopTrackingTouch(SeekBar bar){}
  });
  new android.app.AlertDialog.Builder(this).setTitle("Estabilização de vídeo")
   .setSingleChoiceItems(options,softwareStabilization,(d,n)->{softwareStabilization=n;d.dismiss();showSoftwareStabilization();})
   .setView(layout).setPositiveButton("Aplicar",(d,n)->{softwareStabilizationStrength=slider.getProgress();message("Estabilização "+softwareStabilizationStrength+"%");})
   .setNegativeButton("Fechar",null).show();
 }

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
  cameraId=null;String fallbackId=null;
  for(String id:manager.getCameraIdList()){CameraCharacteristics c=manager.getCameraCharacteristics(id);Integer f=c.get(CameraCharacteristics.LENS_FACING);if(f==null||f!=(front?CameraCharacteristics.LENS_FACING_FRONT:CameraCharacteristics.LENS_FACING_BACK))continue;if(fallbackId==null)fallbackId=id;int[] cs=c.get(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES);boolean logical=false;if(cs!=null)for(int cap:cs)if(cap==CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_LOGICAL_MULTI_CAMERA)logical=true;if(logical){cameraId=id;break;}}if(cameraId==null)cameraId=fallbackId;
  if(cameraId==null){message("Câmera indisponível");return;}
  CameraCharacteristics c=manager.getCameraCharacteristics(cameraId);activeCharacteristics=c;isoLimits=c.get(CameraCharacteristics.SENSOR_INFO_SENSITIVITY_RANGE);shutterLimits=c.get(CameraCharacteristics.SENSOR_INFO_EXPOSURE_TIME_RANGE);int[] caps=c.get(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES);manualSensorSupported=false;if(caps!=null)for(int cap:caps)if(cap==CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_MANUAL_SENSOR)manualSensorSupported=true;if(!manualSensorSupported)manualExposure=false;torchOn=false;Boolean flash=c.get(CameraCharacteristics.FLASH_INFO_AVAILABLE);flashAvailable=flash!=null&&flash;updateTorchButton();
  Integer o=c.get(CameraCharacteristics.SENSOR_ORIENTATION);orientation=o==null?90:o;
  Float z=c.get(CameraCharacteristics.SCALER_AVAILABLE_MAX_DIGITAL_ZOOM);maxZoom=z==null?1:Math.min(10f,z);logicalMultiCamera=false;activePhysicalLens="não informada";zoomRatioSupported=false;minZoomRatio=1f;lensReport="";int[] availableCaps=c.get(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES);if(availableCaps!=null)for(int cap:availableCaps)if(cap==CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_LOGICAL_MULTI_CAMERA)logicalMultiCamera=true;if(android.os.Build.VERSION.SDK_INT>=30){try{android.util.Range<Float> zr=c.get(CameraCharacteristics.CONTROL_ZOOM_RATIO_RANGE);if(zr!=null){zoomRatioSupported=true;minZoomRatio=zr.getLower();maxZoom=Math.min(10f,zr.getUpper());}}catch(Exception ignored){}}try{StringBuilder lr=new StringBuilder();for(String id:manager.getCameraIdList()){CameraCharacteristics lc=manager.getCameraCharacteristics(id);Integer facing=lc.get(CameraCharacteristics.LENS_FACING);if(facing==null||facing!=(front?CameraCharacteristics.LENS_FACING_FRONT:CameraCharacteristics.LENS_FACING_BACK))continue;float[] focal=lc.get(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS);lr.append("ID ").append(id).append(": ");if(focal!=null)for(float fl:focal)lr.append(String.format(java.util.Locale.US,"%.2f mm ",fl));else lr.append("focal não informada");lr.append("\\n");}if(android.os.Build.VERSION.SDK_INT>=28&&logicalMultiCamera){lr.append("Sensores físicos vinculados: ").append(c.getPhysicalCameraIds()).append("\\n");}lensReport=lr.toString();}catch(Exception ignored){}zoom=Math.max(minZoomRatio,Math.min(zoom,maxZoom));targetZoom=zoom;
  int[] modes=c.get(CameraCharacteristics.CONTROL_AVAILABLE_VIDEO_STABILIZATION_MODES);eisAvailable=false;
  if(modes!=null)for(int m:modes)if(m==CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE_ON)eisAvailable=true;
  int[] oisModes=c.get(CameraCharacteristics.LENS_INFO_AVAILABLE_OPTICAL_STABILIZATION);oisAvailable=false;
  if(oisModes!=null)for(int m:oisModes)if(m==CaptureRequest.LENS_OPTICAL_STABILIZATION_MODE_ON)oisAvailable=true;
  StreamConfigurationMap map=c.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP);Size[] sizes=map==null?null:map.getOutputSizes(MediaRecorder.class);photoSize=null;if(map!=null){Size[] jpeg=map.getOutputSizes(ImageFormat.JPEG);if(jpeg!=null)for(Size candidate:jpeg)if(photoSize==null||(long)candidate.getWidth()*candidate.getHeight()>(long)photoSize.getWidth()*photoSize.getHeight())photoSize=candidate;}
  supportedVideoSizes.clear();
  if(sizes!=null)for(Size candidate:sizes){
   int w=candidate.getWidth(),h=candidate.getHeight();
   if(w<640||h<480||w>3840||h>2160)continue;
   if(!supportsVideoEncoderSize(w,h))continue;
   supportedVideoSizes.add(candidate);
  }
  size=null;if(preferredVideoSize!=null)for(Size candidate:supportedVideoSizes)if(candidate.equals(preferredVideoSize)){size=candidate;break;}
  if(size==null&&sizes!=null){for(Size s:sizes)if(s.getWidth()==1920&&s.getHeight()==1080)size=s;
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
 void refreshZoom(){if(zoomDial!=null)zoomDial.invalidate();zoomPresets.removeAllViews();for(final float value:new float[]{10f,5f,3f,2f,1f,0.5f}){boolean selected=Math.abs(zoom-value)<0.1f;boolean available=value>=minZoomRatio&&value<=maxZoom+0.01f;TextView z=new TextView(this);z.setText(value==0.5f?"0.5×":((int)value)+"×");z.setGravity(Gravity.CENTER);z.setTextSize(15);z.setTypeface(null,Typeface.BOLD);z.setTextColor(selected?Color.BLACK:available?Color.WHITE:0xff777e88);z.setBackground(makeCircle(selected?0xffffd34f:0xff30343b));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(58,47);p.setMargins(0,3,0,3);zoomPresets.addView(z,p);z.setAlpha(available?1f:0.55f);z.setOnClickListener(v->{if(!available){message(value==0.5f?"Ultrawide não exposta pelo sistema":"Zoom não disponível nesta câmera");return;}setSmoothZoom(value);refreshZoom();});}}
 void tapFocus(float x,float y){if(camera==null||session==null)return;try{skyMode=false;resetAdaptiveFocus();bokehTracker.reset();bokehX=Math.max(0.1f,Math.min(0.9f,x/Math.max(1f,preview.getWidth())));bokehY=Math.max(0.1f,Math.min(0.9f,y/Math.max(1f,preview.getHeight())));focusDepthMode=0;CameraCharacteristics ch=activeCharacteristics;int[] modes=ch.get(CameraCharacteristics.CONTROL_AF_AVAILABLE_MODES);boolean supportsAuto=false;if(modes!=null)for(int m:modes)if(m==CaptureRequest.CONTROL_AF_MODE_AUTO)supportsAuto=true;if(!supportsAuto){message("Foco manual por toque não suportado");return;}android.graphics.Rect sensor=ch.get(CameraCharacteristics.SENSOR_INFO_ACTIVE_ARRAY_SIZE);if(sensor==null)return;float nx=Math.max(0,Math.min(1,x/preview.getWidth())),ny=Math.max(0,Math.min(1,y/preview.getHeight()));int w=(int)(sensor.width()/Math.max(1f,zoom)),h=(int)(sensor.height()/Math.max(1f,zoom));int left=sensor.centerX()-w/2,top=sensor.centerY()-h/2;int cx=left+(int)(nx*w),cy=top+(int)(ny*h);int radius=Math.max(45,Math.min(w,h)/12);focusArea=new android.graphics.Rect(Math.max(sensor.left,cx-radius),Math.max(sensor.top,cy-radius),Math.min(sensor.right,cx+radius),Math.min(sensor.bottom,cy+radius));focusLocked=true;focusMarker.setX(x-dp(29));focusMarker.setY(y-dp(29));focusMarker.setVisibility(View.VISIBLE);focusMarker.removeCallbacks(hideFocus);focusMarker.postDelayed(hideFocus,2200);CaptureRequest.Builder b=camera.createCaptureRequest(recording?CameraDevice.TEMPLATE_RECORD:CameraDevice.TEMPLATE_PREVIEW);b.addTarget(previewSurface);if(recording&&recordSurface!=null)b.addTarget(recordSurface);apply(b);b.set(CaptureRequest.CONTROL_AF_MODE,CaptureRequest.CONTROL_AF_MODE_AUTO);b.set(CaptureRequest.CONTROL_AF_TRIGGER,CaptureRequest.CONTROL_AF_TRIGGER_START);session.capture(b.build(),null,null);b.set(CaptureRequest.CONTROL_AF_TRIGGER,CaptureRequest.CONTROL_AF_TRIGGER_IDLE);session.setRepeatingRequest(b.build(),sensorMonitor,uiHandler);message("Foco ajustado · toque na imagem");}catch(Exception e){message("Falha ao ajustar foco");}}
 Runnable hideFocus=()->{focusMarker.setVisibility(View.GONE);focusLocked=false;focusArea=null;if(focusDepthMode==0)repeat();};
 void close(){resetAdaptiveFocus();if(focusSample!=null){focusSample.recycle();focusSample=null;}reportedFocusRegion=null;lastFocusExposureUpdate=0;if(photoReader!=null){photoReader.close();photoReader=null;}nativePhotoBusy=false;uiHandler.removeCallbacks(smoothZoom);uiHandler.removeCallbacks(zoomRecordingSampler);zoomAnimating=false;captureGeneration++;photoBusy=false;torchOn=false;updateTorchButton();try{if(session!=null){session.close();session=null;}if(camera!=null){camera.close();camera=null;}if(previewSurface!=null){previewSurface.release();previewSurface=null;}}catch(Exception ignored){}}
 private void applyQualityMode(CaptureRequest.Builder request, CaptureRequest.Key<Integer> key,
     int[] supportedModes, int preferred, int highQuality, int fast) {
  if (supportedModes == null) return;
  boolean supportsFast = false;
  for (int mode : supportedModes) {
   if (mode == preferred) {
    request.set(key, mode);
    return;
   }
   supportsFast |= mode == fast;
  }
  if (preferred == highQuality && supportsFast) request.set(key, fast);
 }
 private void resetAdaptiveFocus() {
  holdingFocus=false;
  lastFocusedDistance=Float.NaN;
  lastFocusSample=0;
  lowContrastSamples=highContrastSamples=0;
 }

 private boolean canHoldFocus() {
  if (activeCharacteristics==null) return false;
  Float distance=activeCharacteristics.get(CameraCharacteristics.LENS_INFO_MINIMUM_FOCUS_DISTANCE);
  int[] modes=activeCharacteristics.get(CameraCharacteristics.CONTROL_AF_AVAILABLE_MODES);
  if (distance==null || distance<=0f || modes==null) return false;
  for (int mode:modes) if (mode==CaptureRequest.CONTROL_AF_MODE_OFF) return true;
  return false;
 }

 private boolean usesAdaptiveFocus() {
  return adaptiveFocus&&!skyMode&&!focusLocked&&!stableAutofocus&&focusDepthMode==0;
 }

 private void rememberFocusedDistance(CaptureRequest request, TotalCaptureResult result) {
  if (!usesAdaptiveFocus() || holdingFocus) return;
  Integer mode=request.get(CaptureRequest.CONTROL_AF_MODE);
  Integer state=result.get(CaptureResult.CONTROL_AF_STATE);
  Float distance=result.get(CaptureResult.LENS_FOCUS_DISTANCE);
  if (mode!=null && mode==CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_VIDEO &&
      state!=null && state==CaptureResult.CONTROL_AF_STATE_PASSIVE_FOCUSED &&
      distance!=null && Float.isFinite(distance) && distance>=0f) {
   lastFocusedDistance=distance;
  }
 }

 private int skyExposure(CameraCharacteristics info, android.util.Range<Integer> range) {
  if (!skyMode || photoBusy) return exposure;
  android.util.Rational step=info.get(CameraCharacteristics.CONTROL_AE_COMPENSATION_STEP);
  if (step==null || step.floatValue()<=0f) return exposure;
  return Math.max(range.getLower(),exposure-Math.max(1,Math.round(0.67f/step.floatValue())));
 }

 private void sampleFocusContrast() {
  if (session==null || !usesAdaptiveFocus() || photoBusy || nativePhotoBusy ||
      thermalSaving || !Float.isFinite(lastFocusedDistance) || !canHoldFocus()) return;
  long now=android.os.SystemClock.uptimeMillis();
  if (now-lastFocusSample<220) return;
  lastFocusSample=now;
  if (focusSample==null) focusSample=Bitmap.createBitmap(48,32,Bitmap.Config.ARGB_8888);
  if (preview.getBitmap(focusSample)==null) return;
  focusSample.getPixels(focusPixels,0,48,0,0,48,32);
  int edges=0, strongEdges=0;
  for (int y=4;y<28;y++) for (int x=6;x<42;x++) {
   int p=y*48+x;
   int center=focusLuma(focusPixels[p]);
   int gradient=Math.max(Math.abs(center-focusLuma(focusPixels[p+1])),
       Math.abs(center-focusLuma(focusPixels[p+48])));
   if (gradient>=14) edges++;
   if (gradient>=26) strongEdges++;
  }
  lowContrastSamples=edges<12 && strongEdges<4 ? lowContrastSamples+1 : 0;
  highContrastSamples=edges>=26 || strongEdges>=9 ? highContrastSamples+1 : 0;
  if (!holdingFocus && lowContrastSamples>=3) {
   holdingFocus=true;
   repeat();
  } else if (holdingFocus && highContrastSamples>=2) {
   resetAdaptiveFocus();
   repeat();
  }
 }

 private int focusLuma(int pixel) {
  return (77*((pixel>>16)&255)+150*((pixel>>8)&255)+29*(pixel&255))>>8;
 }

 private MeteringRectangle reportedFocusRegion;
 private long lastFocusExposureUpdate;

 private void applyFocusExposure(CaptureRequest.Builder request) {
  if (manualExposure || aeLocked || activeCharacteristics == null) return;
  Integer maxRegions = activeCharacteristics.get(CameraCharacteristics.CONTROL_MAX_REGIONS_AE);
  if (maxRegions == null || maxRegions < 1) return;
  MeteringRectangle region = focusLocked && focusArea != null
      ? new MeteringRectangle(focusArea, 1000)
      : focusDepthMode == 0 && !stableAutofocus ? reportedFocusRegion : null;
  if (region != null) request.set(CaptureRequest.CONTROL_AE_REGIONS, new MeteringRectangle[]{region});
 }

 private void followReportedFocus(TotalCaptureResult result) {
  if (manualExposure || aeLocked || focusLocked || focusDepthMode != 0 || stableAutofocus || skyMode || holdingFocus ||
      photoBusy || nativePhotoBusy || zoomAnimating || activeCharacteristics == null) return;
  Integer maxRegions = activeCharacteristics.get(CameraCharacteristics.CONTROL_MAX_REGIONS_AE);
  if (maxRegions == null || maxRegions < 1) return;
  long now = android.os.SystemClock.uptimeMillis();
  if (now - lastFocusExposureUpdate < 300) return;
  lastFocusExposureUpdate = now;
  MeteringRectangle[] regions = result.get(CaptureResult.CONTROL_AF_REGIONS);
  MeteringRectangle primary = null;
  if (regions != null) for (MeteringRectangle region : regions) {
   if (region.getMeteringWeight() > 0 &&
       (primary == null || region.getMeteringWeight() > primary.getMeteringWeight())) {
    primary = region;
   }
  }
  if (java.util.Objects.equals(reportedFocusRegion, primary)) return;
  reportedFocusRegion = primary;
  repeat();
 }

 void apply(CaptureRequest.Builder b){if(zoomRatioSupported&&android.os.Build.VERSION.SDK_INT>=30){try{b.set(CaptureRequest.CONTROL_ZOOM_RATIO,Math.max(minZoomRatio,Math.min(maxZoom,zoom)));}catch(Exception ignored){}}if(manualExposure&&manualSensorSupported&&isoLimits!=null&&shutterLimits!=null){try{b.set(CaptureRequest.CONTROL_MODE,CaptureRequest.CONTROL_MODE_AUTO);b.set(CaptureRequest.CONTROL_AE_MODE,CaptureRequest.CONTROL_AE_MODE_OFF);b.set(CaptureRequest.SENSOR_SENSITIVITY,Math.max(isoLimits.getLower(),Math.min(isoLimits.getUpper(),manualIso)));b.set(CaptureRequest.SENSOR_EXPOSURE_TIME,Math.max(shutterLimits.getLower(),Math.min(shutterLimits.getUpper(),manualShutterNs)));}catch(Exception ignored){}}if(flashAvailable){if(!manualExposure)b.set(CaptureRequest.CONTROL_AE_MODE,CaptureRequest.CONTROL_AE_MODE_ON);b.set(CaptureRequest.FLASH_MODE,torchOn?CaptureRequest.FLASH_MODE_TORCH:CaptureRequest.FLASH_MODE_OFF);}if(!manualExposure){b.set(CaptureRequest.CONTROL_AE_MODE,CaptureRequest.CONTROL_AE_MODE_ON);b.set(CaptureRequest.CONTROL_AE_LOCK,aeLocked);}if(!focusLocked && ((holdingFocus && !thermalSaving) || (skyMode && canHoldFocus()))){
  b.set(CaptureRequest.CONTROL_AF_MODE,CaptureRequest.CONTROL_AF_MODE_OFF);
  b.set(CaptureRequest.LENS_FOCUS_DISTANCE,skyMode?0f:lastFocusedDistance);
 }else if(focusDepthMode!=0){b.set(CaptureRequest.CONTROL_AF_MODE,CaptureRequest.CONTROL_AF_MODE_OFF);b.set(CaptureRequest.LENS_FOCUS_DISTANCE,manualFocusDiopters);}else {int af=focusLocked||stableAutofocus?CaptureRequest.CONTROL_AF_MODE_AUTO:CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_VIDEO;
  try{int[] modes=activeCharacteristics==null?null:activeCharacteristics.get(CameraCharacteristics.CONTROL_AF_AVAILABLE_MODES);boolean supported=false;if(modes!=null)for(int m:modes)if(m==af)supported=true;
   if(!supported){af=CaptureRequest.CONTROL_AF_MODE_AUTO;supported=false;if(modes!=null)for(int m:modes)if(m==af)supported=true;if(!supported)af=CaptureRequest.CONTROL_AF_MODE_OFF;}}catch(Exception ignored){}
  b.set(CaptureRequest.CONTROL_AF_MODE,af);}if(focusLocked&&focusArea!=null){try{CameraCharacteristics cc=activeCharacteristics;Integer maxAf=cc.get(CameraCharacteristics.CONTROL_MAX_REGIONS_AF);MeteringRectangle[] area={new MeteringRectangle(focusArea,1000)};if(maxAf!=null&&maxAf>0)b.set(CaptureRequest.CONTROL_AF_REGIONS,area);}catch(Exception ignored){}}
  applyFocusExposure(b);
  try{CameraCharacteristics cc=activeCharacteristics;android.util.Range<Integer>[] rr=cc.get(CameraCharacteristics.CONTROL_AE_AVAILABLE_TARGET_FPS_RANGES);if(rr!=null){android.util.Range<Integer> chosen=null;for(android.util.Range<Integer> r:rr){if(r.getLower()<=fps&&r.getUpper()>=fps&&(chosen==null||Math.abs(r.getLower()-fps)+Math.abs(r.getUpper()-fps)<Math.abs(chosen.getLower()-fps)+Math.abs(chosen.getUpper()-fps)))chosen=r;}if(chosen!=null)b.set(CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE,chosen);}}catch(Exception ignored){}
  try{CameraCharacteristics ch=activeCharacteristics;android.util.Range<Integer> range=ch.get(CameraCharacteristics.CONTROL_AE_COMPENSATION_RANGE);if(range!=null&&!manualExposure)b.set(CaptureRequest.CONTROL_AE_EXPOSURE_COMPENSATION,Math.max(range.getLower(),Math.min(range.getUpper(),skyExposure(ch,range))));int[] effects=ch.get(CameraCharacteristics.CONTROL_AVAILABLE_EFFECTS);int desired=effect==1?CaptureRequest.CONTROL_EFFECT_MODE_MONO:effect==2?CaptureRequest.CONTROL_EFFECT_MODE_SEPIA:CaptureRequest.CONTROL_EFFECT_MODE_OFF;if(effects!=null)for(int e:effects)if(e==desired)b.set(CaptureRequest.CONTROL_EFFECT_MODE,desired);int[] awb={CaptureRequest.CONTROL_AWB_MODE_AUTO,CaptureRequest.CONTROL_AWB_MODE_DAYLIGHT,CaptureRequest.CONTROL_AWB_MODE_CLOUDY_DAYLIGHT,CaptureRequest.CONTROL_AWB_MODE_INCANDESCENT,CaptureRequest.CONTROL_AWB_MODE_FLUORESCENT};int[] awbSupported=ch.get(CameraCharacteristics.CONTROL_AWB_AVAILABLE_MODES);if(awbSupported!=null)for(int n:awbSupported)if(n==awb[whiteBalance])b.set(CaptureRequest.CONTROL_AWB_MODE,n);
   boolean detailZoom=zoomDetailBoost&&zoom>=1.8f&&!thermalSaving&&currentIso<1000;int desiredEdge=detailZoom?CaptureRequest.EDGE_MODE_HIGH_QUALITY:sharpnessMode==0?CaptureRequest.EDGE_MODE_OFF:sharpnessMode==1?CaptureRequest.EDGE_MODE_FAST:CaptureRequest.EDGE_MODE_HIGH_QUALITY;int[] edges=ch.get(CameraCharacteristics.EDGE_AVAILABLE_EDGE_MODES);applyQualityMode(b,CaptureRequest.EDGE_MODE,edges,desiredEdge,CaptureRequest.EDGE_MODE_HIGH_QUALITY,CaptureRequest.EDGE_MODE_FAST);
   int desiredNr=noiseMode==0?CaptureRequest.NOISE_REDUCTION_MODE_OFF:noiseMode==1?CaptureRequest.NOISE_REDUCTION_MODE_FAST:CaptureRequest.NOISE_REDUCTION_MODE_HIGH_QUALITY;
   if(zoomDetailBoost&&zoom>=1.8f&&!thermalSaving&&smartAuto&&noiseMode!=0){
    // Stronger denoising in low light, lighter processing for fine daylight textures.
    desiredNr=currentIso>=1000?CaptureRequest.NOISE_REDUCTION_MODE_HIGH_QUALITY:CaptureRequest.NOISE_REDUCTION_MODE_FAST;
   }int[] nr=ch.get(CameraCharacteristics.NOISE_REDUCTION_AVAILABLE_NOISE_REDUCTION_MODES);applyQualityMode(b,CaptureRequest.NOISE_REDUCTION_MODE,nr,desiredNr,CaptureRequest.NOISE_REDUCTION_MODE_HIGH_QUALITY,CaptureRequest.NOISE_REDUCTION_MODE_FAST);}catch(Exception ignored){}
  boolean useEis=eisAvailable&&(stabilizationMode==0||stabilizationMode==2);
  boolean useOis=oisAvailable&&(stabilizationMode==3||(stabilizationMode==0&&!eisAvailable));
  if(eisAvailable)b.set(CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE,useEis?CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE_ON:CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE_OFF);
  if(oisAvailable)b.set(CaptureRequest.LENS_OPTICAL_STABILIZATION_MODE,useOis?CaptureRequest.LENS_OPTICAL_STABILIZATION_MODE_ON:CaptureRequest.LENS_OPTICAL_STABILIZATION_MODE_OFF);
  try{android.graphics.Rect a=activeCharacteristics.get(CameraCharacteristics.SENSOR_INFO_ACTIVE_ARRAY_SIZE);
   if(!zoomRatioSupported&&a!=null&&zoom>1){int w=(int)(a.width()/zoom),h=(int)(a.height()/zoom);b.set(CaptureRequest.SCALER_CROP_REGION,new android.graphics.Rect(a.centerX()-w/2,a.centerY()-h/2,a.centerX()+w/2,a.centerY()+h/2));}}catch(Exception ignored){}
 }
 void onCameraResult(TotalCaptureResult result){if(Build.VERSION.SDK_INT>=28){try{String physical=result.get(CaptureResult.LOGICAL_MULTI_CAMERA_ACTIVE_PHYSICAL_ID);if(physical!=null&&!physical.isEmpty())activePhysicalLens=physical;}catch(Exception ignored){}}Integer iso=result.get(CaptureResult.SENSOR_SENSITIVITY);if(iso==null)return;currentIso=iso;if(!smartAuto||nightMode||photoBusy||nativePhotoBusy||camera==null||thermalSaving)return;long now=android.os.SystemClock.uptimeMillis();if(now-lastAutoAdjust<3500)return;int nextNoise=iso>=1000?2:1;int nextSharp=iso>=1000?0:1;if(nextNoise!=noiseMode||nextSharp!=sharpnessMode){lastAutoAdjust=now;noiseMode=nextNoise;sharpnessMode=nextSharp;uiHandler.post(()->repeat());}}
 CameraCaptureSession.CaptureCallback sensorMonitor=new CameraCaptureSession.CaptureCallback(){@Override public void onCaptureCompleted(CameraCaptureSession s,CaptureRequest r,TotalCaptureResult result){if(s!=session)return;rememberFocusedDistance(r,result);followReportedFocus(result);onCameraResult(result);}};
 void repeat(){try{if(camera==null||session==null||previewSurface==null)return;CaptureRequest.Builder b=camera.createCaptureRequest(recording?CameraDevice.TEMPLATE_RECORD:CameraDevice.TEMPLATE_PREVIEW);b.addTarget(previewSurface);if(recording&&recordSurface!=null)b.addTarget(recordSurface);apply(b);session.setRepeatingRequest(b.build(),sensorMonitor,uiHandler);}catch(Exception e){if(torchOn){torchOn=false;updateTorchButton();}message("Controle indisponível: "+e.getClass().getSimpleName());}}
 void configure(boolean video){if(camera==null||!preview.isAvailable())return;try{
  if(session!=null){session.close();session=null;}
  SurfaceTexture t=preview.getSurfaceTexture();t.setDefaultBufferSize(size.getWidth(),size.getHeight());
  if(previewSurface!=null)previewSurface.release();previewSurface=new Surface(t);
  ArrayList<Surface> surfaces=new ArrayList<>();surfaces.add(previewSurface);if(video&&recordSurface!=null)surfaces.add(recordSurface);if(!video&&photoSize!=null){try{if(photoReader!=null)photoReader.close();photoReader=ImageReader.newInstance(photoSize.getWidth(),photoSize.getHeight(),ImageFormat.JPEG,2);surfaces.add(photoReader.getSurface());}catch(Exception ignored){photoReader=null;}}
  camera.createCaptureSession(surfaces,new CameraCaptureSession.StateCallback(){public void onConfigured(CameraCaptureSession s){session=s;try{
   CaptureRequest.Builder b=camera.createCaptureRequest(video?CameraDevice.TEMPLATE_RECORD:CameraDevice.TEMPLATE_PREVIEW);b.addTarget(previewSurface);if(video)b.addTarget(recordSurface);apply(b);s.setRepeatingRequest(b.build(),sensorMonitor,uiHandler);
   if(video){recorder.start();recording=true;recordingPaused=false;totalPausedMs=0;recordingStarted=android.os.SystemClock.elapsedRealtime();zoomRecordingStart=recordingStarted;videoZoomTimes.clear();videoZoomValues.clear();captureRecordingZoom();uiHandler.post(zoomRecordingSampler);runOnUiThread(()->{record.setText("■");record.setBackground(makeCircle(0xffa5162a));flip.setEnabled(false);pauseButton.setVisibility(View.VISIBLE);pauseButton.setText("Ⅱ");recordTimer.setTextColor(0xffff5265);updateTimer();message("● GRAVANDO VÍDEO");});}
  }catch(Exception e){message("Falha de gravação: "+e.getMessage());if(video)stop();}}
  public void onConfigureFailed(CameraCaptureSession s){message("Configuração não suportada");if(video)stop();}},null);
 }catch(Exception e){message("Erro: "+e.getMessage());}}
 void start(){if(photoBusy){message("Aguarde o processamento da foto HDR");return;}try{
  File dir=new File(getExternalFilesDir(Environment.DIRECTORY_MOVIES),"Reels");dir.mkdirs();output=new File(dir,"RedmiCam_"+System.currentTimeMillis()+".mp4");
  recorder=new MediaRecorder();recorder.setAudioSource(MediaRecorder.AudioSource.MIC);recorder.setVideoSource(MediaRecorder.VideoSource.SURFACE);
  recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);recorder.setVideoEncoder(MediaRecorder.VideoEncoder.H264);recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
  recorder.setVideoSize(size.getWidth(),size.getHeight());recorder.setVideoFrameRate(fps);// Reserve encoding headroom before recording, including when zoom changes mid-clip.
  boolean reserveZoomDetail = zoomDetailBoost && !thermalSaving && (zoom >= 1.8f || bitrate >= 20000000);
  recorder.setVideoEncodingBitRate(reserveZoomDetail ? Math.max(bitrate, 26000000) : bitrate);
  recorder.setAudioEncodingBitRate(128000);recorder.setAudioSamplingRate(44100);
  int d=new int[]{0,90,180,270}[getWindowManager().getDefaultDisplay().getRotation()];
  recorder.setOrientationHint(front?(orientation+d)%360:(orientation-d+360)%360);
  recorder.setOutputFile(output.getAbsolutePath());recorder.prepare();recordSurface=recorder.getSurface();configure(true);
 }catch(Exception e){message("Não foi possível iniciar: "+e.getMessage());releaseRecorder();configure(false);}}
 void toggleRecordingPause(){if(!recording||recorder==null)return;try{if(recordingPaused){recorder.resume();totalPausedMs+=android.os.SystemClock.elapsedRealtime()-pausedAt;recordingPaused=false;pauseButton.setText("Ⅱ");pauseButton.setContentDescription("Pausar gravação");message("Gravação retomada");}else{recorder.pause();pausedAt=android.os.SystemClock.elapsedRealtime();recordingPaused=true;pauseButton.setText("▶");pauseButton.setContentDescription("Retomar gravação");message("Gravação pausada");}updateTimer();}catch(Exception e){message("Pausa indisponível: "+e.getMessage());}}
 void releaseRecorder(){try{if(recorder!=null){recorder.reset();recorder.release();}}catch(Exception ignored){}recorder=null;recordSurface=null;}
 void stop(){boolean valid=recording;captureRecordingZoom();uiHandler.removeCallbacks(zoomRecordingSampler);recording=false;recordingPaused=false;pauseButton.setVisibility(View.GONE);try{if(session!=null){session.stopRepeating();session.abortCaptures();}}catch(Exception ignored){}
  try{if(recorder!=null&&valid)recorder.stop();}catch(Exception e){valid=false;message("Vídeo inválido");}
  releaseRecorder();if(!valid&&output!=null)output.delete();record.setText("●");record.setBackground(makeCircle(0xffe33b4d));recordTimer.setTextColor(0xffe8edf3);recordTimer.setText("● 00:00  ·  PRONTO");flip.setEnabled(true);
  configure(false);if(valid&&output!=null){final File original=output;
   if(softwareStabilization!=0){
    final int mode=softwareStabilization,strength=softwareStabilizationStrength; final long[] zoomTimes=new long[videoZoomTimes.size()];final float[] zoomLevels=new float[videoZoomValues.size()];for(int i=0;i<zoomTimes.length;i++){zoomTimes[i]=videoZoomTimes.get(i);zoomLevels[i]=videoZoomValues.get(i);}
    Toast.makeText(this,"Estabilizando vídeo em segundo plano. Aguarde...",Toast.LENGTH_LONG).show();
    new Thread(()->{
     File input=original;File portrait=null;File stabilized=new File(original.getParentFile(),original.getName().replace(".mp4","_Estabilizado.mp4"));
     try{
      if(bokehRecord){
       portrait=new File(original.getParentFile(),original.getName().replace(".mp4","_RetratoTemp.mp4"));
       VideoBokehProcessor.process(original,portrait,bokehX,bokehY);input=portrait;
      }
      VideoStabilizer.process(input,stabilized,mode,strength,zoomTimes,zoomLevels);
      saveToGallery(stabilized);
      runOnUiThread(()->Toast.makeText(this,"Vídeo estabilizado salvo · original preservado",Toast.LENGTH_LONG).show());
     }catch(Exception e){if(stabilized.exists())stabilized.delete();runOnUiThread(()->Toast.makeText(this,"Estabilização falhou: original preservado",Toast.LENGTH_LONG).show());}
     finally{if(portrait!=null&&portrait.exists())portrait.delete();saveToGallery(original);}
    }).start();
   }else if(bokehRecord){final float fx=bokehX,fy=bokehY;Toast.makeText(this,"Processando vídeo com desfoque. Aguarde...",Toast.LENGTH_LONG).show();new Thread(()->{File processed=new File(original.getParentFile(),original.getName().replace(".mp4","_Retrato.mp4"));try{VideoBokehProcessor.process(original,processed,fx,fy);saveToGallery(processed);runOnUiThread(()->Toast.makeText(this,"Vídeo Retrato exportado",Toast.LENGTH_LONG).show());}catch(Exception e){if(processed.exists())processed.delete();saveToGallery(original);runOnUiThread(()->Toast.makeText(this,"Falha no efeito: vídeo original preservado",Toast.LENGTH_LONG).show());return;}saveToGallery(original);}).start();}else saveToGallery(original);}

 }
 void saveVideoCover(Bitmap frame,String videoName){
  Uri coverUri=null;boolean complete=false;
  try{
   ContentValues meta=new ContentValues();meta.put(MediaStore.Images.Media.DISPLAY_NAME,videoName.replace(".mp4","")+"_Capa.jpg");meta.put(MediaStore.Images.Media.MIME_TYPE,"image/jpeg");meta.put(MediaStore.Images.Media.RELATIVE_PATH,Environment.DIRECTORY_PICTURES+"/RedmiCamPro/Capas");meta.put(MediaStore.Images.Media.IS_PENDING,1);
   coverUri=getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,meta);
   if(coverUri==null)return;
   try(OutputStream out=getContentResolver().openOutputStream(coverUri)){if(out==null||!frame.compress(Bitmap.CompressFormat.JPEG,88,out))throw new Exception("Capa inválida");}
   meta.clear();meta.put(MediaStore.Images.Media.IS_PENDING,0);getContentResolver().update(coverUri,meta,null,null);complete=true;
  }catch(Exception ignored){}finally{if(!complete&&coverUri!=null)try{getContentResolver().delete(coverUri,null,null);}catch(Exception ignored){}}
 }
 Bitmap chooseVideoCover(android.media.MediaMetadataRetriever probe,long durationMs){
  // Skip the recorder's initial black frames and prefer a well-lit, detailed frame.
  long[] times={1200,2000,3500,5000,800,Math.max(0,durationMs/2)};
  Bitmap best=null;double bestScore=-1;
  for(long time:times){
   if(time>=durationMs&&durationMs>100)continue;
   Bitmap frame=null;
   try{frame=probe.getFrameAtTime(time*1000L,android.media.MediaMetadataRetriever.OPTION_CLOSEST);}catch(Exception ignored){}
   if(frame==null)continue;
   double brightness=0,variation=0;int count=0;
   for(int y=0;y<frame.getHeight();y+=Math.max(1,frame.getHeight()/12))for(int x=0;x<frame.getWidth();x+=Math.max(1,frame.getWidth()/12)){
    int c=frame.getPixel(x,y);double l=(Color.red(c)*.2126+Color.green(c)*.7152+Color.blue(c)*.0722);brightness+=l;variation+=l*l;count++;
   }
   if(count==0){frame.recycle();continue;}
   brightness/=count;variation=Math.max(0,variation/count-brightness*brightness);
   double score=brightness+Math.sqrt(variation)*.7;
   if(score>bestScore){if(best!=null)best.recycle();best=frame;bestScore=score;}else frame.recycle();
   if(score>75)break;
  }
  return best;
 }
 void saveToGallery(File file){
  Uri uri=null;boolean published=false;
  try{
   if(file==null||!file.isFile()||file.length()<1024)throw new Exception("Arquivo vazio");
   android.media.MediaMetadataRetriever probe=new android.media.MediaMetadataRetriever();
   long duration=0;int width=0,height=0;Bitmap cover=null;
   try{probe.setDataSource(file.getAbsolutePath());String durationText=probe.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION);duration=durationText==null?0:Long.parseLong(durationText);String widthText=probe.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH),heightText=probe.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT);width=widthText==null?0:Integer.parseInt(widthText);height=heightText==null?0:Integer.parseInt(heightText);cover=chooseVideoCover(probe,duration);}finally{probe.release();}
   if(duration<=0||width<=0||height<=0||cover==null)throw new Exception("Vídeo sem quadro de prévia válido");
   // Save a real JPEG cover next to the video; gallery apps choose their own MP4 thumbnails.
   saveVideoCover(cover,file.getName());cover.recycle();
   ContentValues values=new ContentValues();values.put(MediaStore.Video.Media.DISPLAY_NAME,file.getName());values.put(MediaStore.Video.Media.MIME_TYPE,"video/mp4");values.put(MediaStore.Video.Media.RELATIVE_PATH,Environment.DIRECTORY_MOVIES+"/RedmiCamPro");values.put(MediaStore.Video.Media.IS_PENDING,1);values.put(MediaStore.Video.Media.DURATION,duration);values.put(MediaStore.Video.Media.WIDTH,width);values.put(MediaStore.Video.Media.HEIGHT,height);values.put(MediaStore.Video.Media.SIZE,file.length());values.put(MediaStore.Video.Media.DATE_TAKEN,System.currentTimeMillis());
   ContentResolver resolver=getContentResolver();uri=resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI,values);if(uri==null)throw new Exception("Galeria indisponível");
   try(FileInputStream input=new FileInputStream(file);OutputStream stream=resolver.openOutputStream(uri)){if(stream==null)throw new Exception("Falha ao abrir galeria");byte[] buffer=new byte[65536];int n;while((n=input.read(buffer))!=-1)stream.write(buffer,0,n);}
   values.clear();values.put(MediaStore.Video.Media.IS_PENDING,0);resolver.update(uri,values,null,null);published=true;
   file.delete();message("Vídeo salvo na Galeria · RedmiCamPro");
  }catch(Exception e){message("Vídeo preservado no app: "+e.getMessage());}
  finally{if(!published&&uri!=null)try{getContentResolver().delete(uri,null,null);}catch(Exception ignored){}}
 }
 @Override protected void onPause(){savePreferences();super.onPause();uiHandler.removeCallbacks(thermalCheck);if(recording)stop();close();}
 @Override protected void onResume(){super.onResume();uiHandler.removeCallbacks(thermalCheck);uiHandler.postDelayed(thermalCheck,5000);if(preview!=null&&preview.isAvailable())permissions();}
}
