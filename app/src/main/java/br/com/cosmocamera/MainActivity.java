package br.com.cosmocamera;

import android.Manifest;
import android.app.Activity;
import android.content.ContentValues;
import android.content.ContentResolver;
import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.ImageFormat;
import android.graphics.Matrix;
import android.graphics.Rect;
import android.graphics.SurfaceTexture;
import android.hardware.camera2.*;
import android.hardware.camera2.params.StreamConfigurationMap;
import android.media.Image;
import android.media.ImageReader;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.provider.MediaStore;
import android.util.Range;
import android.util.Size;
import android.view.*;
import android.widget.*;
import java.io.OutputStream;
import java.nio.ByteBuffer;

public final class MainActivity extends Activity implements TextureView.SurfaceTextureListener {
    private static final long[] EXPOSURES = {500_000_000L,1_000_000_000L,2_000_000_000L,
            4_000_000_000L,8_000_000_000L,15_000_000_000L,30_000_000_000L};
    private static final int BACKGROUND=0xff080e1c, PANEL=0xff17243a, ACCENT=0xffc7eaff;
    private TextureView preview;
    private ImageView resultView;
    private Button capture, saveButton, gallery, modesButton, settingsButton;
    private ProgressBar progress;
    private SeekBar zoomSlider;
    private Button zoomValue;
    private LinearLayout zoomControls;
    private volatile int zoomSteps;
    private int maxZoomSteps;
    private TextView status;
    private HandlerThread thread;
    private Handler worker;
    private CameraDevice device;
    private CameraCaptureSession session;
    private volatile CameraCharacteristics characteristics;
    private ImageReader reader;
    private Surface previewSurface;
    private Bitmap combined;
    private volatile boolean skyFocus;
    private boolean pendingSave, cameraReady;
    private long selectedExposure;
    private int frameCount=12;
    private boolean shooting;
    private volatile boolean resumed, destroyed;
    private int sequence, captured, orientation;
    private SkyStack stack;
    private static final int[] TIME_LAPSE_STACKS={1,2,4,8,12,16};
    private static final int[] TIME_LAPSE_MINUTES={5,10,20,30};
    private static final int[] TIME_LAPSE_PLAYBACK={8,12,24,3};
    private int timeLapseStack=4;
    private int timeLapsePlayback=8;
    private int timeLapsePlaybackIndex;
    private int timeLapseDurationIndex;
    private volatile boolean timeLapseActive;
    private boolean stopTimeLapse;
    private long timeLapseStart, timeLapseEnd;
    private TimeLapseVideo videoEncoder;
    private java.io.File videoFile;

    @Override public void onCreate(Bundle saved) {
        super.onCreate(saved);
        thread = new HandlerThread("CosmoCam capture");
        thread.start();
        worker = new Handler(thread.getLooper());

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setBackground(new CosmicBackground(getResources().getDisplayMetrics().density));
        layout.setOnApplyWindowInsetsListener((view,insets) -> {
            android.graphics.Insets bars=insets.getInsets(android.view.WindowInsets.Type.systemBars());
            view.setPadding(dp(16)+bars.left,dp(10)+bars.top,dp(12)+bars.right,dp(10)+bars.bottom);
            return insets;
        });
        LinearLayout header=new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        ImageView brandIcon=new ImageView(this);
        brandIcon.setImageResource(R.drawable.cosmocam_icon);
        brandIcon.setScaleType(ImageView.ScaleType.FIT_CENTER);
        brandIcon.setBackground(card(BACKGROUND,12));
        brandIcon.setClipToOutline(true);
        brandIcon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        LinearLayout.LayoutParams brandParams=new LinearLayout.LayoutParams(dp(42),dp(42));
        brandParams.rightMargin=dp(10);
        header.addView(brandIcon,brandParams);
        TextView title=label("CosmoCam",26);
        title.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        header.addView(title,new LinearLayout.LayoutParams(0,dp(54),1));
        gallery=button("Galeria",false);
        gallery.setPadding(dp(12),0,dp(12),0);
        addButtonIcon(gallery,R.drawable.ic_gallery);
        gallery.setOnClickListener(v -> openGallery());
        header.addView(gallery,new LinearLayout.LayoutParams(-2,dp(44)));
        layout.addView(header);
        FrameLayout frame=new FrameLayout(this);
        frame.setBackground(card(Color.BLACK,23));
        frame.setClipToOutline(true);
        preview=new TextureView(this);
        preview.setSurfaceTextureListener(this);
        frame.addView(preview,new FrameLayout.LayoutParams(-1,-1));
        resultView=new ImageView(this);
        resultView.setBackgroundColor(Color.BLACK);
        resultView.setScaleType(ImageView.ScaleType.FIT_CENTER);
        resultView.setVisibility(View.GONE);
        frame.addView(resultView,new FrameLayout.LayoutParams(-1,-1));
        zoomControls=new LinearLayout(this);
        zoomControls.setGravity(Gravity.CENTER_VERTICAL);
        zoomControls.setPadding(dp(6),0,dp(6),0);
        zoomControls.setBackground(outlinedCard(0xe5121c2f,18,0x555c729b));
        zoomValue=button("1×",false);
        zoomValue.setContentDescription("Voltar para zoom de uma vez");
        zoomValue.setOnClickListener(v->changeZoom(0));
        zoomControls.addView(zoomValue,new LinearLayout.LayoutParams(dp(58),dp(42)));
        zoomSlider=new SeekBar(this);
        zoomSlider.setContentDescription("Zoom da câmera");
        zoomSlider.setMax(0);
        zoomSlider.setProgressTintList(android.content.res.ColorStateList.valueOf(ACCENT));
        zoomSlider.setThumbTintList(android.content.res.ColorStateList.valueOf(ACCENT));
        zoomSlider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            @Override public void onProgressChanged(SeekBar slider,int steps,boolean fromUser){
                if(fromUser)changeZoom(steps);
            }
            @Override public void onStartTrackingTouch(SeekBar slider){}
            @Override public void onStopTrackingTouch(SeekBar slider){}
        });
        zoomControls.addView(zoomSlider,new LinearLayout.LayoutParams(0,dp(42),1));
        FrameLayout.LayoutParams zoomParams=new FrameLayout.LayoutParams(-1,dp(46),Gravity.BOTTOM);
        zoomParams.setMargins(dp(10),0,dp(10),dp(10));
        frame.addView(zoomControls,zoomParams);
        LinearLayout.LayoutParams frameParams=new LinearLayout.LayoutParams(-1,0,1);
        frameParams.setMargins(0,dp(6),0,dp(8));
        layout.addView(frame,frameParams);
        status=label("Aponte a câmera e mantenha o celular firme.",14);
        status.setTextColor(0xffcbd9ef);
        status.setPadding(dp(3),dp(7),dp(3),dp(7));
        layout.addView(status);
        progress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
        progress.setProgressTintList(android.content.res.ColorStateList.valueOf(ACCENT));
        progress.setVisibility(View.GONE);
        layout.addView(progress,new LinearLayout.LayoutParams(-1,dp(5)));
        LinearLayout controls=new LinearLayout(this);
        modesButton=button("Modos",false);
        modesButton.setOnClickListener(v->showCaptureModes());
        settingsButton=button("Ajustes",false);
        settingsButton.setOnClickListener(v->showCaptureSettings());
        for(Button control:new Button[]{modesButton,settingsButton}){
            LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(0,dp(44),1);
            params.setMargins(dp(2),dp(3),dp(2),dp(3));
            controls.addView(control,params);
        }
        layout.addView(controls);
        LinearLayout actions=new LinearLayout(this);
        capture=button("Capturar",true);
        addButtonIcon(capture,R.drawable.ic_capture);
        capture.setEnabled(false);
        capture.setOnClickListener(v -> {
            if(timeLapseActive){
                capture.setEnabled(false);
                status.setText("Finalizando o time-lapse…");
                worker.post(()->stopTimeLapse=true);
                return;
            }
            if(resultView.getVisibility()==View.VISIBLE) {
                if(pendingSave) {
                    new android.app.AlertDialog.Builder(this).setMessage("Descartar o resultado sem salvar?")
                        .setPositiveButton("Descartar",(dialog,which)->resetResult())
                        .setNegativeButton("Voltar",null).show();
                } else resetResult();
                return;
            }
            setControlsEnabled(false);
            capture.setEnabled(false);
            worker.post(this::startSequence);
        });
        LinearLayout.LayoutParams captureParams=new LinearLayout.LayoutParams(0,dp(54),1);
        captureParams.topMargin=dp(5);
        actions.addView(capture,captureParams);
        saveButton=button("Salvar foto",true);
        addButtonIcon(saveButton,R.drawable.ic_save_photo);
        saveButton.setVisibility(View.GONE);
        saveButton.setOnClickListener(v -> saveResult());
        LinearLayout.LayoutParams saveParams=new LinearLayout.LayoutParams(0,dp(54),1);
        saveParams.topMargin=dp(5);
        saveParams.leftMargin=dp(8);
        actions.addView(saveButton,saveParams);
        layout.addView(actions);
        setControlsEnabled(false);
        setContentView(layout);
        if (checkSelfPermission(Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.CAMERA},1);
        }
    }

    private int dp(int value) { return Math.round(value*getResources().getDisplayMetrics().density); }

    private TextView label(String text, int size) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextSize(size);
        view.setTextColor(Color.WHITE);
        view.setPadding(0,dp(8),0,dp(8));
        return view;
    }

    private GradientDrawable card(int color,int radius) {
        GradientDrawable shape=new GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadius(dp(radius));
        return shape;
    }

    private GradientDrawable outlinedCard(int color,int radius,int stroke) {
        GradientDrawable shape=card(color,radius);
        shape.setStroke(dp(1),stroke);
        return shape;
    }

    private Button button(String title,boolean primary) {
        Button button=new Button(this);
        button.setAllCaps(false);
        button.setText(title);
        button.setTextSize(TypedValue.COMPLEX_UNIT_SP,primary?15:13);
        button.setTypeface(android.graphics.Typeface.create("sans-serif-medium",0));
        button.setGravity(Gravity.CENTER);
        button.setMinWidth(0);
        button.setMinimumWidth(0);
        button.setMinHeight(0);
        button.setMinimumHeight(0);
        button.setPadding(dp(8),0,dp(8),0);
        button.setElevation(0);
        button.setStateListAnimator(null);
        int color=primary?BACKGROUND:0xffdbefff;
        button.setTextColor(new android.content.res.ColorStateList(
                new int[][]{new int[]{-android.R.attr.state_enabled},new int[]{}},
                new int[]{primary?0xff454f68:0xff8d9cb5,color}));
        GradientDrawable surface=outlinedCard(0xd91b263a,16,0x485c729b);
        if(primary) {
            surface.setOrientation(GradientDrawable.Orientation.LEFT_RIGHT);
            surface.setColors(new int[]{0xffc6edff,0xffd6c9ff});
            surface.setStroke(dp(1),0x99edf6ff);
        }
        android.graphics.drawable.StateListDrawable states=new android.graphics.drawable.StateListDrawable();
        states.addState(new int[]{-android.R.attr.state_enabled},
                outlinedCard(primary?0xff98a3bc:0xc3172033,16,0x315c729b));
        states.addState(new int[]{},surface);
        button.setBackground(new android.graphics.drawable.RippleDrawable(
                android.content.res.ColorStateList.valueOf(0x477296b5),states,null));
        return button;
    }

    private void addButtonIcon(Button button,int icon) {
        button.setCompoundDrawablesRelativeWithIntrinsicBounds(icon,0,0,0);
        button.setCompoundDrawablePadding(dp(6));
    }

    private void showCaptureModes(){
        new android.app.AlertDialog.Builder(this).setTitle("Modos de captura")
            .setItems(new String[]{"Céu rápido","Time-lapse do céu"},(dialog,choice)->{
                if(choice==0) prepareQuickSky();
                else showTimeLapseOptions();
            }).setNegativeButton("Fechar",null).show();
    }

    private void showCaptureSettings(){
        String focus=skyFocus?"Céu":"Automático";
        String[] choices={"Foco · "+focus,"Exposição · "+exposureLabel(selectedExposure),
                "Quadros da foto · "+frameCount};
        new android.app.AlertDialog.Builder(this).setTitle("Ajustes da câmera")
            .setItems(choices,(dialog,choice)->{
                if(choice==0) showFocusOptions();
                else if(choice==1) showExposureOptions();
                else showFrameOptions();
            }).setNegativeButton("Fechar",null).show();
    }

    private void setControlsEnabled(boolean enabled) {
        for(Button control:new Button[]{modesButton,settingsButton}) control.setEnabled(enabled);
        zoomSlider.setEnabled(enabled&&maxZoomSteps>0);
        zoomValue.setEnabled(enabled&&maxZoomSteps>0);
    }

    private void prepareQuickSky(){
        if(!cameraReady||!capture.isEnabled()||resultView.getVisibility()==View.VISIBLE) return;
        skyFocus=true;
        selectedExposure=0;
        frameCount=12;
        zoomSteps=0;
        updateZoomLabel();
        status.setText(supportsInfinityFocus()?"1× · 12 fotos · espera de 2 s"
                :"1× · 12 fotos · 2 s · foco fixo indisponível");
        worker.removeCallbacks(refreshZoom);
        worker.post(refreshZoom);
    }

    private void showTimeLapseOptions(){
        if(!cameraReady||!capture.isEnabled()||resultView.getVisibility()==View.VISIBLE) return;
        LinearLayout options=new LinearLayout(this);
        options.setOrientation(LinearLayout.VERTICAL);
        options.setPadding(dp(24),dp(8),dp(24),dp(12));
        Spinner duration=timeLapseField(options,"Tempo de captura",
                "Mais tempo registra uma parte maior do movimento do céu.",
                timeLapseLabels(TIME_LAPSE_MINUTES," min"),timeLapseDurationIndex);
        int selected=0;
        for(int i=0;i<TIME_LAPSE_STACKS.length;i++) if(TIME_LAPSE_STACKS[i]==timeLapseStack) selected=i;
        Spinner stackSize=timeLapseField(options,"Fotos por quadro",
                "Mais fotos podem reduzir o ruído. Cada quadro demora mais para ficar pronto.",
                timeLapseLabels(TIME_LAPSE_STACKS," fotos"),selected);
        Spinner speed=timeLapseField(options,"Velocidade do vídeo",
                "FPS mais alto acelera o vídeo e reduz a duração com os mesmos quadros.",
                new String[]{"8 fps · mais longo","12 fps · rápido","24 fps · bem acelerado",
                        "3 fps · Paisagem lenta"},timeLapsePlaybackIndex);
        int initialSpeed=timeLapsePlaybackIndex;
        speed.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){
            private int previous=initialSpeed;
            @Override public void onItemSelected(AdapterView<?> parent,View view,int position,long id){
                if(position!=previous&&TIME_LAPSE_PLAYBACK[position]==3) stackSize.setSelection(0);
                previous=position;
            }
            @Override public void onNothingSelected(AdapterView<?> parent){}
        });
        ScrollView scroll=new ScrollView(this);
        scroll.setFillViewport(false);
        scroll.setClipToPadding(false);
        scroll.addView(options,new ScrollView.LayoutParams(-1,-2));
        new android.app.AlertDialog.Builder(this).setTitle("Time-lapse do céu")
            .setView(scroll)
            .setNegativeButton("Voltar",null)
            .setPositiveButton("Iniciar",(dialog,choice)->{
                if(!cameraReady||!capture.isEnabled()||resultView.getVisibility()==View.VISIBLE) return;
                timeLapseDurationIndex=duration.getSelectedItemPosition();
                int minutes=TIME_LAPSE_MINUTES[timeLapseDurationIndex];
                timeLapseStack=TIME_LAPSE_STACKS[stackSize.getSelectedItemPosition()];
                timeLapsePlaybackIndex=speed.getSelectedItemPosition();
                timeLapsePlayback=TIME_LAPSE_PLAYBACK[timeLapsePlaybackIndex];
                skyFocus=timeLapsePlayback!=3;
                zoomSteps=0;
                updateZoomLabel();
                setControlsEnabled(false);
                getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                capture.setEnabled(true);
                capture.setText("Parar time-lapse");
                capture.setCompoundDrawablesRelativeWithIntrinsicBounds(0,0,0,0);
                timeLapseActive=true;
                status.setText("Apoie o celular · "+timeLapseStack+" fotos por quadro");
                worker.post(()->beginTimeLapse(minutes));
            }).show();
    }

    private String[] timeLapseLabels(int[] values,String suffix){
        String[] labels=new String[values.length];
        for(int i=0;i<labels.length;i++) labels[i]=values[i]==1&&suffix.equals(" fotos")?"1 foto":values[i]+suffix;
        return labels;
    }

    private Spinner timeLapseField(LinearLayout parent,String title,String hint,String[] choices,int selected){
        LinearLayout field=new LinearLayout(this);
        field.setOrientation(LinearLayout.VERTICAL);
        field.setPadding(dp(12),dp(8),dp(12),dp(8));
        field.setBackground(outlinedCard(0x75202b46,15,0x515a739d));
        LinearLayout.LayoutParams fieldParams=new LinearLayout.LayoutParams(-1,-2);
        fieldParams.bottomMargin=dp(8);
        parent.addView(field,fieldParams);

        TextView titleView=label(title,13);
        titleView.setTypeface(android.graphics.Typeface.create("sans-serif-medium",0));
        titleView.setTextColor(0xffdce6ff);
        titleView.setPadding(0,0,0,0);
        field.addView(titleView);
        Spinner picker=new Spinner(this,Spinner.MODE_DROPDOWN);
        picker.setId(View.generateViewId());
        titleView.setLabelFor(picker.getId());
        picker.setBackground(null);
        picker.setPopupBackgroundDrawable(outlinedCard(0xff212b44,14,0xff60739a));
        ArrayAdapter<String> adapter=new ArrayAdapter<String>(this,android.R.layout.simple_spinner_item,choices){
            @Override public View getView(int position,View view,ViewGroup container){
                TextView row=(TextView)super.getView(position,view,container);
                row.setTextColor(0xfff1f5ff);
                row.setTextSize(16);
                row.setTypeface(android.graphics.Typeface.create("sans-serif-medium",0));
                row.setPadding(0,0,0,0);
                row.setCompoundDrawablesRelativeWithIntrinsicBounds(0,0,R.drawable.ic_expand,0);
                row.setGravity(Gravity.CENTER_VERTICAL);
                return row;
            }
            @Override public View getDropDownView(int position,View view,ViewGroup container){
                TextView row=(TextView)super.getDropDownView(position,view,container);
                row.setTextColor(0xffedf2ff);
                return row;
            }
        };
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        picker.setAdapter(adapter);
        picker.setSelection(selected);
        field.addView(picker,new LinearLayout.LayoutParams(-1,dp(42)));

        TextView explanation=label(hint,12);
        explanation.setTextColor(0xffbac8e3);
        explanation.setPadding(0,0,0,0);
        field.addView(explanation);
        return picker;
    }

    private void beginTimeLapse(int minutes){
        if(session==null||!resumed){
            finishTimeLapse("Câmera indisponível.");
            return;
        }
        stopTimeLapse=false;
        timeLapseStart=android.os.SystemClock.elapsedRealtime();
        timeLapseEnd=timeLapseStart+minutes*60_000L;
        startPreview();
        startSequence();
    }

    private void lockTimeLapseMetering(CaptureRequest.Builder request){
        if(!timeLapseActive) return;
        if(Boolean.TRUE.equals(characteristics.get(CameraCharacteristics.CONTROL_AE_LOCK_AVAILABLE)))
            request.set(CaptureRequest.CONTROL_AE_LOCK,true);
        if(Boolean.TRUE.equals(characteristics.get(CameraCharacteristics.CONTROL_AWB_LOCK_AVAILABLE)))
            request.set(CaptureRequest.CONTROL_AWB_LOCK,true);
    }

    private boolean canAdjustZoom(){
        return resumed&&cameraReady&&!timeLapseActive&&capture.isEnabled()&&resultView.getVisibility()!=View.VISIBLE&&maxZoomSteps>0;
    }

    private void changeZoom(int steps){
        if(!canAdjustZoom()) return;
        int next=Math.max(0,Math.min(maxZoomSteps,steps));
        if(next==zoomSteps) return;
        zoomSteps=next;
        updateZoomLabel();
        worker.removeCallbacks(refreshZoom);
        worker.postDelayed(refreshZoom,45);
    }

    private final Runnable refreshZoom=this::startPreview;

    private void updateZoomLabel(){
        zoomSlider.setProgress(zoomSteps);
        zoomValue.setText(zoomSteps==0?"1×":String.format(java.util.Locale.forLanguageTag("pt-BR"),"%.1f×",1f+zoomSteps/10f));
    }

    @Override public boolean dispatchKeyEvent(KeyEvent event){
        int key=event.getKeyCode();
        if((key==KeyEvent.KEYCODE_VOLUME_UP||key==KeyEvent.KEYCODE_VOLUME_DOWN)
                &&canAdjustZoom()){
            if(event.getAction()==KeyEvent.ACTION_DOWN)
                changeZoom(zoomSteps+(key==KeyEvent.KEYCODE_VOLUME_UP?2:-2));
            return true;
        }
        return super.dispatchKeyEvent(event);
    }

    private void applyZoom(CaptureRequest.Builder request){
        float ratio=1f+zoomSteps/10f;
        Range<Float> nativeRange=characteristics.get(CameraCharacteristics.CONTROL_ZOOM_RATIO_RANGE);
        if(nativeRange!=null&&nativeRange.contains(1f)){
            request.set(CaptureRequest.CONTROL_ZOOM_RATIO,nativeRange.clamp(ratio));
            return;
        }
        if(zoomSteps==0) return;
        Rect sensor=characteristics.get(CameraCharacteristics.SENSOR_INFO_ACTIVE_ARRAY_SIZE);
        if(sensor==null) return;
        int halfWidth=Math.max(1,Math.round(sensor.width()/(2*ratio)));
        int halfHeight=Math.max(1,Math.round(sensor.height()/(2*ratio)));
        request.set(CaptureRequest.SCALER_CROP_REGION,new Rect(sensor.centerX()-halfWidth,
                sensor.centerY()-halfHeight,sensor.centerX()+halfWidth,sensor.centerY()+halfHeight));
    }

    private void showFocusOptions() {
        new android.app.AlertDialog.Builder(this).setTitle("Foco")
            .setSingleChoiceItems(new String[]{"Automático · objetos próximos e paisagens","Céu · foco no infinito"},skyFocus?1:0,
                (dialog,choice)->{
                    skyFocus=choice==1;
                    worker.post(this::startPreview);
                    dialog.dismiss();
                }).setNegativeButton("Fechar",null).show();
    }

    private Range<Long> manualExposureRange() {
        CameraCharacteristics camera=characteristics;
        if(camera==null) return null;
        int[] caps=camera.get(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES);
        if(caps!=null) for(int cap:caps) {
            if(cap==CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_MANUAL_SENSOR
                    &&camera.get(CameraCharacteristics.SENSOR_INFO_SENSITIVITY_RANGE)!=null)
                return camera.get(CameraCharacteristics.SENSOR_INFO_EXPOSURE_TIME_RANGE);
        }
        return null;
    }

    private String exposureLabel(long ns) {
        if(ns==0) return "Auto";
        return ns==500_000_000L?"½ s":(ns/1_000_000_000L)+" s";
    }

    private void showExposureOptions() {
        Range<Long> range=manualExposureRange();
        java.util.ArrayList<Long> times=new java.util.ArrayList<>();
        times.add(0L);
        if(range!=null) for(long time:EXPOSURES) if(range.contains(time)) times.add(time);
        if(times.size()==1) {
            new android.app.AlertDialog.Builder(this).setTitle("Exposição automática")
                .setMessage("Esta câmera não libera exposições manuais de ½ s ou mais para o app. Aumente a quantidade de fotos para combinar mais quadros.")
                .setPositiveButton("OK",null).show();
            return;
        }
        String[] names=new String[times.size()];
        for(int i=0;i<names.length;i++) names[i]=exposureLabel(times.get(i));
        new android.app.AlertDialog.Builder(this).setTitle("Exposição por foto")
            .setSingleChoiceItems(names,Math.max(0,times.indexOf(selectedExposure)),(dialog,choice)->{
                selectedExposure=times.get(choice);
                dialog.dismiss();
            }).setNegativeButton("Fechar",null).show();
    }

    private void showFrameOptions() {
        int[] counts={6,12,24,36};
        String[] labels={"6 fotos","12 fotos","24 fotos","36 fotos"};
        int selected=0;
        for(int i=0;i<counts.length;i++) if(counts[i]==frameCount) selected=i;
        new android.app.AlertDialog.Builder(this).setTitle("Fotos por captura")
            .setSingleChoiceItems(labels,selected,(dialog,choice)->{
                frameCount=counts[choice];
                dialog.dismiss();
            }).setNegativeButton("Fechar",null).show();
    }

    private boolean supportsInfinityFocus(){
        CameraCharacteristics camera=characteristics;
        if(camera==null) return false;
        Float distance=camera.get(CameraCharacteristics.LENS_INFO_MINIMUM_FOCUS_DISTANCE);
        int[] modes=camera.get(CameraCharacteristics.CONTROL_AF_AVAILABLE_MODES);
        if(distance==null||distance<=0||modes==null) return false;
        for(int mode:modes) if(mode==CaptureRequest.CONTROL_AF_MODE_OFF) return true;
        return false;
    }

    private void applyFocus(CaptureRequest.Builder request) {
        int[] modes=characteristics.get(CameraCharacteristics.CONTROL_AF_AVAILABLE_MODES);
        if(modes==null) return;
        if(skyFocus&&supportsInfinityFocus()) {
            request.set(CaptureRequest.CONTROL_AF_MODE,CaptureRequest.CONTROL_AF_MODE_OFF);
            request.set(CaptureRequest.LENS_FOCUS_DISTANCE,0f);
            return;
        }
        for(int mode:modes) if(mode==CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE) {
            request.set(CaptureRequest.CONTROL_AF_MODE,mode);
            return;
        }
    }

    private void startPreview() {
        if(session==null||device==null||shooting) return;
        try {
            CaptureRequest.Builder request=device.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW);
            request.addTarget(previewSurface);
            applyFocus(request);
            applyZoom(request);
            lockTimeLapseMetering(request);
            session.setRepeatingRequest(request.build(),null,worker);
        } catch(CameraAccessException|IllegalStateException failure) {
            note("Falha na prévia.",false);
        }
    }

    @Override protected void onResume() {
        super.onResume();
        resumed = true;
        if (preview.isAvailable()) scheduleOpen(preview.getSurfaceTexture());
    }

    @Override protected void onPause() {
        resumed = false;
        cameraReady=false;
        worker.post(this::closeCamera);
        super.onPause();
    }

    @Override protected void onDestroy() {
        destroyed = true;
        thread.quitSafely();
        super.onDestroy();
    }

    @Override public void onRequestPermissionsResult(int request, String[] permissions, int[] grants) {
        super.onRequestPermissionsResult(request,permissions,grants);
        if (grants.length>0&&grants[0]==PackageManager.PERMISSION_GRANTED&&preview.isAvailable()) {
            scheduleOpen(preview.getSurfaceTexture());
        } else if (grants.length>0&&grants[0]!=PackageManager.PERMISSION_GRANTED) {
            status.setText("Permita o acesso à câmera nas configurações do Android.");
        }
    }

    private void scheduleOpen(SurfaceTexture texture) {
        if (resumed&&checkSelfPermission(Manifest.permission.CAMERA)==PackageManager.PERMISSION_GRANTED) {
            worker.post(() -> openCamera(texture));
        }
    }

    @Override public void onSurfaceTextureAvailable(SurfaceTexture texture,int width,int height) {
        scheduleOpen(texture);
    }
    @Override public void onSurfaceTextureSizeChanged(SurfaceTexture texture,int width,int height) {}
    @Override public void onSurfaceTextureUpdated(SurfaceTexture texture) {}
    @Override public boolean onSurfaceTextureDestroyed(SurfaceTexture texture) {
        if (!worker.post(() -> { closeCamera(); texture.release(); })) texture.release();
        return false;
    }

    @SuppressWarnings("MissingPermission")
    private void openCamera(SurfaceTexture texture) {
        if (!resumed||device!=null||previewSurface!=null) return;
        try {
            CameraManager manager = getSystemService(CameraManager.class);
            String selected = null;
            long largest = 0;
            for (String id : manager.getCameraIdList()) {
                CameraCharacteristics candidate = manager.getCameraCharacteristics(id);
                Integer facing = candidate.get(CameraCharacteristics.LENS_FACING);
                Size sensor = candidate.get(CameraCharacteristics.SENSOR_INFO_PIXEL_ARRAY_SIZE);
                if (facing==null||facing!=CameraCharacteristics.LENS_FACING_BACK||sensor==null) continue;
                long area = (long)sensor.getWidth()*sensor.getHeight();
                if (area>largest) { selected=id; largest=area; characteristics=candidate; }
            }
            if (selected==null) throw new IllegalStateException("Câmera traseira indisponível.");
            Float maxDigital=characteristics.get(CameraCharacteristics.SCALER_AVAILABLE_MAX_DIGITAL_ZOOM);
            Range<Float> zoomRange=characteristics.get(CameraCharacteristics.CONTROL_ZOOM_RATIO_RANGE);
            float limit=zoomRange!=null&&zoomRange.contains(1f)?zoomRange.getUpper():maxDigital==null?1f:maxDigital;
            int supportedSteps=Math.max(0,(int)Math.floor((Math.min(10f,limit)-1f)*10f+0.0001f));
            zoomSteps=Math.min(zoomSteps,supportedSteps);
            runOnUiThread(()->{
                maxZoomSteps=supportedSteps;
                zoomSlider.setMax(supportedSteps);
                updateZoomLabel();
            });
            StreamConfigurationMap streams = characteristics.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP);
            if (streams==null) throw new IllegalStateException("Sem formatos de captura.");
            Size jpeg = null;
            for (Size size : streams.getOutputSizes(ImageFormat.JPEG)) {
                long area = (long)size.getWidth()*size.getHeight();
                if (jpeg==null || area<=12_500_000 && (area>(long)jpeg.getWidth()*jpeg.getHeight()
                        || (long)jpeg.getWidth()*jpeg.getHeight()>12_500_000)) jpeg=size;
            }
            Size[] sizes = streams.getOutputSizes(SurfaceTexture.class);
            Size live = sizes[0];
            for (Size size : sizes) if (size.getWidth()==1280 && size.getHeight()==720) live=size;
            texture.setDefaultBufferSize(live.getWidth(),live.getHeight());
            previewSurface = new Surface(texture);
            Integer angle = characteristics.get(CameraCharacteristics.SENSOR_ORIENTATION);
            orientation = angle==null?90:angle;
            reader = ImageReader.newInstance(jpeg.getWidth(),jpeg.getHeight(),ImageFormat.JPEG,2);
            reader.setOnImageAvailableListener(this::receiveFrame,worker);
            int opening = sequence;
            manager.openCamera(selected,new CameraDevice.StateCallback() {
                @Override public void onOpened(CameraDevice camera) {
                    if (!resumed||opening!=sequence) { camera.close(); return; }
                    device=camera;
                    configureSession();
                }
                @Override public void onDisconnected(CameraDevice camera) {
                    camera.close();
                    if (device==camera || opening==sequence) { closeCamera(); note("Câmera desconectada.",false); }
                }
                @Override public void onError(CameraDevice camera,int error) {
                    camera.close();
                    if (device==camera || opening==sequence) { closeCamera(); note("Falha ao abrir a câmera.",false); }
                }
            },worker);
        } catch(Exception failure) {
            closeCamera();
            note("Câmera indisponível: "+failure.getMessage(),false);
        }
    }

    private void configureSession() {
        try {
            CameraDevice current=device;
            device.createCaptureSession(java.util.Arrays.asList(previewSurface,reader.getSurface()),
                    new CameraCaptureSession.StateCallback() {
                @Override public void onConfigured(CameraCaptureSession configured) {
                    if (device!=current||!resumed) { configured.close(); return; }
                    session=configured;
                    startPreview();
                    note("Aponte a câmera e mantenha o celular firme.",true);
                }
                @Override public void onConfigureFailed(CameraCaptureSession failed) {
                    if (device==current) { closeCamera(); note("Formato de câmera indisponível.",false); }
                }
            },worker);
        } catch(CameraAccessException failure) {
            closeCamera();
            note("Falha na prévia.",false);
        }
    }

    private void startSequence() {
        if (session==null||shooting||!resumed) return;
        // Discard any late JPEG from a previously timed-out sequence.
        try(Image stale=reader.acquireLatestImage()) { /* close if present */ }
        shooting=true;
        captured=0;
        stack=null;
        int token=++sequence;
        if(!timeLapseActive) note("Segure firme · preparando captura",false);
        worker.postDelayed(() -> { if (token==sequence&&shooting) requestFrame(); },skyFocus||timeLapseActive?2000:600);
    }

    private void requestFrame() {
        if (!resumed||session==null||!shooting) return;
        int token=sequence, frame=captured;
        try {
            CaptureRequest.Builder request=device.createCaptureRequest(CameraDevice.TEMPLATE_STILL_CAPTURE);
            request.addTarget(reader.getSurface());
            request.set(CaptureRequest.JPEG_QUALITY,(byte)95);
            applyFocus(request);
            applyZoom(request);
            Range<Long> exposure=manualExposureRange();
            Range<Integer> iso=characteristics.get(CameraCharacteristics.SENSOR_INFO_SENSITIVITY_RANGE);
            long requested=selectedExposure>0&&exposure!=null?exposure.clamp(selectedExposure):0;
            if(requested>0&&iso!=null) {
                request.set(CaptureRequest.CONTROL_AE_MODE,CaptureRequest.CONTROL_AE_MODE_OFF);
                request.set(CaptureRequest.SENSOR_EXPOSURE_TIME,requested);
                request.set(CaptureRequest.SENSOR_SENSITIVITY,iso.clamp(800));
            } else if (Boolean.TRUE.equals(characteristics.get(CameraCharacteristics.CONTROL_AE_LOCK_AVAILABLE))) {
                request.set(CaptureRequest.CONTROL_AE_LOCK,true);
            }
            lockTimeLapseMetering(request);
            if(timeLapseActive&&requested>0) request.set(CaptureRequest.CONTROL_AE_LOCK,false);
            if(timeLapseActive){
                int elapsed=(int)((android.os.SystemClock.elapsedRealtime()-timeLapseStart)/1000);
                int total=(int)((timeLapseEnd-timeLapseStart)/1000);
                int clips=videoEncoder==null?0:videoEncoder.frameCount();
                runOnUiThread(()->{
                    if(!timeLapseActive||!capture.isEnabled()) return;
                    progress.setVisibility(View.VISIBLE);
                    progress.setMax(total);
                    progress.setProgress(Math.min(elapsed,total));
                    status.setText(String.format(java.util.Locale.ROOT,
                            "%02d:%02d · vídeo %.1f s",elapsed/60,elapsed%60,clips/(float)timeLapsePlayback));
                });
            } else runOnUiThread(()->{
                progress.setVisibility(View.VISIBLE);
                progress.setMax(frameCount);
                progress.setProgress(frame);
            });
            if(!timeLapseActive) note("Foto "+(frame+1)+"/"+frameCount+" · mantenha o celular parado",false);
            session.capture(request.build(),new CameraCaptureSession.CaptureCallback() {
                @Override public void onCaptureFailed(CameraCaptureSession source,CaptureRequest failed,CaptureFailure reason) {
                    if (shooting&&sequence==token&&captured==frame) finishSequence();
                }
            },worker);
            worker.postDelayed(() -> {
                if (shooting&&sequence==token&&captured==frame) finishSequence();
            },Math.max(10000,requested/1_000_000L+8000));
        } catch(Exception failure) {
            finishSequence();
        }
    }

    private void receiveFrame(ImageReader source) {
        byte[] jpeg;
        try(Image image=source.acquireNextImage()) {
            if (image==null||!shooting||!resumed) return;
            ByteBuffer data=image.getPlanes()[0].getBuffer();
            jpeg=new byte[data.remaining()];
            data.get(jpeg);
        }
        BitmapFactory.Options options=new BitmapFactory.Options();
        options.inJustDecodeBounds=true;
        BitmapFactory.decodeByteArray(jpeg,0,jpeg.length,options);
        options.inSampleSize=1;
        while (Math.max(options.outWidth,options.outHeight)/options.inSampleSize>(timeLapseActive?1500:3200)) options.inSampleSize*=2;
        options.inJustDecodeBounds=false;
        Bitmap frame=BitmapFactory.decodeByteArray(jpeg,0,jpeg.length,options);
        if (frame!=null) {
            int w=frame.getWidth(), h=frame.getHeight();
            int[] pixels=new int[w*h];
            frame.getPixels(pixels,0,w,0,0,w,h);
            frame.recycle();
            if (stack==null) stack=new SkyStack(pixels,w,h);
            else if (w==stack.width&&h==stack.height) stack.add(pixels);
        }
        if (++captured<(timeLapseActive?timeLapseStack:frameCount)&&(!timeLapseActive||!stopTimeLapse)) requestFrame();
        else finishSequence();
    }

    private Bitmap render(int[] pixels,SkyStack source) {
        Bitmap raw=Bitmap.createBitmap(pixels,source.width,source.height,Bitmap.Config.ARGB_8888);
        Matrix rotation=new Matrix();
        rotation.postRotate(orientation);
        Bitmap rotated=Bitmap.createBitmap(raw,0,0,raw.getWidth(),raw.getHeight(),rotation,false);
        if (raw!=rotated) raw.recycle();
        return rotated;
    }

    private void finishSequence() {
        shooting=false;
        SkyStack completed=stack;
        stack=null;
        if(timeLapseActive){
            finishVideoGroup(completed);
            return;
        }
        if(completed==null) {
            runOnUiThread(()->{progress.setVisibility(View.GONE);setControlsEnabled(true);});
            note("Nenhuma foto recebida. Tente novamente.",session!=null);
            return;
        }
        note("Processando a foto final…",false);
        Bitmap finalPhoto=render(completed.accepted>1?completed.finish(skyFocus):completed.reference,completed);
        int accepted=completed.accepted;
        runOnUiThread(()->{
            if(destroyed) { finalPhoto.recycle(); return; }
            if(combined!=null) combined.recycle();
            combined=finalPhoto;
            pendingSave=true;
            resultView.setImageBitmap(combined);
            resultView.setVisibility(View.VISIBLE);
            zoomControls.setVisibility(View.GONE);
            progress.setVisibility(View.GONE);
            saveButton.setVisibility(View.VISIBLE);
            saveButton.setEnabled(true);
            status.setText(accepted>1?accepted+" fotos combinadas · resultado pronto":"1 foto aproveitada · resultado pronto");
            capture.setText("Nova captura");
            capture.setCompoundDrawablesRelativeWithIntrinsicBounds(0,0,0,0);
            capture.setEnabled(true);
        });
    }

    private void finishVideoGroup(SkyStack completed){
        if(completed==null){
            finishTimeLapse("Nenhuma foto recebida.");
            return;
        }
        Bitmap frame=render(completed.accepted>1?completed.finish(true):completed.reference,completed);
        try {
            if(videoEncoder==null){
                videoFile=java.io.File.createTempFile("cosmocam-lapse-",".mp4",getCacheDir());
                boolean portrait=frame.getHeight()>=frame.getWidth();
                videoEncoder=new TimeLapseVideo(videoFile,portrait?720:960,portrait?960:720,timeLapsePlayback);
            }
            videoEncoder.add(frame);
        } catch(Exception failure){
            finishTimeLapse("Falha no codificador do time-lapse.");
            return;
        } finally { frame.recycle(); }
        if(stopTimeLapse||!resumed||android.os.SystemClock.elapsedRealtime()>=timeLapseEnd){
            finishTimeLapse("Time-lapse encerrado.");
            return;
        }
        captured=0;
        shooting=true;
        int token=++sequence;
        worker.postDelayed(()->{
            if(!timeLapseActive||token!=sequence) return;
            if(stopTimeLapse||android.os.SystemClock.elapsedRealtime()>=timeLapseEnd)
                finishTimeLapse("Time-lapse encerrado.");
            else requestFrame();
        },800);
    }

    private void finishTimeLapse(String fallback){
        if(!timeLapseActive) return;
        timeLapseActive=false;
        stopTimeLapse=false;
        shooting=false;
        stack=null;
        sequence++;
        String message=fallback;
        try {
            if(videoEncoder!=null&&videoEncoder.frameCount()>0){
                int count=videoEncoder.frameCount();
                publishVideo(videoEncoder.finish());
                message=String.format(java.util.Locale.forLanguageTag("pt-BR"),"MP4 salvo na Galeria · %.1f s",count/(float)timeLapsePlayback);
            }
        } catch(Exception failure){
            message="Não foi possível finalizar o MP4.";
        } finally {
            if(videoEncoder!=null){
                try { videoEncoder.close(); } catch(RuntimeException ignored) {}
                videoEncoder=null;
            }
            if(videoFile!=null){ videoFile.delete(); videoFile=null; }
        }
        if(resumed&&session!=null) startPreview();
        final String result=message;
        runOnUiThread(()->{
            if(destroyed) return;
            getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            progress.setVisibility(View.GONE);
            capture.setText("Capturar");
            addButtonIcon(capture,R.drawable.ic_capture);
            capture.setEnabled(cameraReady);
            setControlsEnabled(cameraReady);
            status.setText(result);
        });
    }

    private void publishVideo(java.io.File file) throws Exception{
        ContentValues values=new ContentValues();
        values.put(MediaStore.Video.Media.DISPLAY_NAME,"CosmoCam_TimeLapse_"+System.currentTimeMillis()+".mp4");
        values.put(MediaStore.Video.Media.MIME_TYPE,"video/mp4");
        values.put(MediaStore.Video.Media.RELATIVE_PATH,"Movies/CosmoCam");
        values.put(MediaStore.Video.Media.IS_PENDING,1);
        ContentResolver resolver=getContentResolver();
        Uri uri=resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI,values);
        if(uri==null) throw new java.io.IOException("Galeria indisponível");
        try {
            try(OutputStream output=resolver.openOutputStream(uri)){
                if(output==null) throw new java.io.IOException("Arquivo indisponível");
                java.nio.file.Files.copy(file.toPath(),output);
            }
            values.clear();
            values.put(MediaStore.Video.Media.IS_PENDING,0);
            if(resolver.update(uri,values,null,null)==0) throw new java.io.IOException("Publicação falhou");
        } catch(Exception failure){
            resolver.delete(uri,null,null);
            throw failure;
        }
    }

    private void resetResult() {
        resultView.setImageDrawable(null);
        resultView.setVisibility(View.GONE);
        zoomControls.setVisibility(View.VISIBLE);
        if(combined!=null) { combined.recycle(); combined=null; }
        pendingSave=false;
        saveButton.setVisibility(View.GONE);
        capture.setText("Capturar");
        addButtonIcon(capture,R.drawable.ic_capture);
        capture.setEnabled(cameraReady);
        setControlsEnabled(true);
        status.setText("Aponte a câmera e mantenha o celular firme.");
    }

    private void saveResult(){
        if(combined==null||!pendingSave) return;
        Bitmap image=combined;
        capture.setEnabled(false);
        saveButton.setEnabled(false);
        worker.post(()->{
            boolean saved=false;
            try { save(image); saved=true; } catch(Exception failure) { /* allow retry */ }
            boolean success=saved;
            runOnUiThread(()->{
                if(destroyed) return;
                pendingSave=!success;
                status.setText(success?"Foto salva em Galeria → CosmoCam.":"Falha ao salvar. Toque em Salvar foto para tentar novamente.");
                saveButton.setVisibility(success?View.GONE:View.VISIBLE);
                saveButton.setEnabled(!success);
                capture.setEnabled(true);
            });
        });
    }

    private void openGallery(){
        Intent xiaomiGallery=getPackageManager().getLaunchIntentForPackage("com.miui.gallery");
        Intent gallery=Intent.makeMainSelectorActivity(Intent.ACTION_MAIN,Intent.CATEGORY_APP_GALLERY);
        Intent photoPicker=new Intent(Intent.ACTION_GET_CONTENT).setType("image/*");
        for(Intent intent:new Intent[]{xiaomiGallery,gallery,photoPicker}){
            if(intent==null) continue;
            try { startActivity(intent); return; }
            catch(android.content.ActivityNotFoundException|SecurityException unavailable) {
                // Try the next installed gallery entry point.
            }
        }
        Toast.makeText(this,"Nenhum aplicativo de galeria disponível.",Toast.LENGTH_SHORT).show();
    }

    private void save(Bitmap bitmap) throws Exception {
        ContentValues values=new ContentValues();
        values.put(MediaStore.Images.Media.DISPLAY_NAME,"CosmoCam_"+System.currentTimeMillis()+".jpg");
        values.put(MediaStore.Images.Media.MIME_TYPE,"image/jpeg");
        values.put(MediaStore.Images.Media.RELATIVE_PATH,"Pictures/CosmoCam");
        values.put(MediaStore.Images.Media.IS_PENDING,1);
        ContentResolver resolver=getContentResolver();
        Uri uri=resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,values);
        if(uri==null) throw new IllegalStateException("Galeria indisponível");
        try {
            try(OutputStream out=resolver.openOutputStream(uri)){
                if(out==null||!bitmap.compress(Bitmap.CompressFormat.JPEG,96,out)) {
                    throw new IllegalStateException("Não foi possível gravar o JPEG");
                }
            }
            values.clear();
            values.put(MediaStore.Images.Media.IS_PENDING,0);
            resolver.update(uri,values,null,null);
        } catch(Exception failure) {
            resolver.delete(uri,null,null);
            throw failure;
        }
    }

    private void note(String message,boolean ready) {
        runOnUiThread(() -> {
            if (destroyed||!resumed) return;
            if (resultView.getVisibility()!=View.VISIBLE) status.setText(message);
            if (ready) cameraReady=true;
            if (ready&&resultView.getVisibility()!=View.VISIBLE) setControlsEnabled(true);
            if (resultView.getVisibility()!=View.VISIBLE) capture.setEnabled(ready);
        });
    }

    private void closeCamera() {
        if(timeLapseActive) finishTimeLapse("Captura interrompida.");
        sequence++;
        shooting=false;
        stack=null;
        if(session!=null){ session.close(); session=null; }
        if(device!=null){ device.close(); device=null; }
        if(reader!=null){ reader.close(); reader=null; }
        if(previewSurface!=null){ previewSurface.release(); previewSurface=null; }
    }
}
