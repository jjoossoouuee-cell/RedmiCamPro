package br.com.cosmocamera;

import android.Manifest;
import android.app.Activity;
import android.content.ContentValues;
import android.content.ContentResolver;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.ImageFormat;
import android.graphics.Matrix;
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
    private static final int FRAMES = 12;
    private TextureView preview;
    private ImageView resultView;
    private Button capture, compare;
    private TextView status;
    private HandlerThread thread;
    private Handler worker;
    private CameraDevice device;
    private CameraCaptureSession session;
    private CameraCharacteristics characteristics;
    private ImageReader reader;
    private Surface previewSurface;
    private Bitmap original, combined;
    private boolean showingOriginal, shooting;
    private volatile boolean resumed, destroyed;
    private int sequence, captured, orientation;
    private SkyStack stack;

    @Override public void onCreate(Bundle saved) {
        super.onCreate(saved);
        thread = new HandlerThread("CosmoCam capture");
        thread.start();
        worker = new Handler(thread.getLooper());

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setBackgroundColor(Color.rgb(13, 18, 33));
        layout.setPadding(dp(16), dp(12), dp(16), dp(12));
        layout.setOnApplyWindowInsetsListener((view, insets) -> {
            android.graphics.Insets bars = insets.getInsets(android.view.WindowInsets.Type.systemBars());
            view.setPadding(dp(16)+bars.left, dp(12)+bars.top, dp(16)+bars.right, dp(12)+bars.bottom);
            return insets;
        });
        TextView title = label("CosmoCam", 27);
        layout.addView(title);
        FrameLayout frame = new FrameLayout(this);
        preview = new TextureView(this);
        preview.setSurfaceTextureListener(this);
        frame.addView(preview, new FrameLayout.LayoutParams(-1,-1));
        resultView = new ImageView(this);
        resultView.setBackgroundColor(Color.BLACK);
        resultView.setScaleType(ImageView.ScaleType.FIT_CENTER);
        resultView.setVisibility(View.GONE);
        frame.addView(resultView, new FrameLayout.LayoutParams(-1,-1));
        layout.addView(frame, new LinearLayout.LayoutParams(-1,0,1));
        status = label("Apoie o celular e aponte para o céu.", 15);
        layout.addView(status);
        compare = new Button(this);
        compare.setText("Ver foto original");
        compare.setVisibility(View.GONE);
        compare.setOnClickListener(v -> {
            showingOriginal = !showingOriginal;
            resultView.setImageBitmap(showingOriginal ? original : combined);
            compare.setText(showingOriginal ? "Ver foto empilhada" : "Ver foto original");
        });
        layout.addView(compare);
        capture = new Button(this);
        capture.setText("Capturar céu");
        capture.setEnabled(false);
        capture.setOnClickListener(v -> {
            if (resultView.getVisibility()==View.VISIBLE) {
                resultView.setVisibility(View.GONE);
                compare.setVisibility(View.GONE);
                capture.setText("Capturar céu");
                status.setText("Apoie o celular e aponte para o céu.");
                return;
            }
            capture.setEnabled(false);
            worker.post(this::startSequence);
        });
        layout.addView(capture);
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

    @Override protected void onResume() {
        super.onResume();
        resumed = true;
        if (preview.isAvailable()) scheduleOpen(preview.getSurfaceTexture());
    }

    @Override protected void onPause() {
        resumed = false;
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
                    try {
                        CaptureRequest.Builder request=device.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW);
                        request.addTarget(previewSurface);
                        session.setRepeatingRequest(request.build(),null,worker);
                        note("Apoie o celular e toque em Capturar céu.",true);
                    } catch(CameraAccessException failure) {
                        closeCamera();
                        note("Falha na prévia.",false);
                    }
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
        note("Segure firme · preparando captura",false);
        worker.postDelayed(() -> { if (token==sequence&&shooting) requestFrame(); },600);
    }

    private void requestFrame() {
        if (!resumed||session==null||!shooting) return;
        int token=sequence, frame=captured;
        try {
            CaptureRequest.Builder request=device.createCaptureRequest(CameraDevice.TEMPLATE_STILL_CAPTURE);
            request.addTarget(reader.getSurface());
            request.set(CaptureRequest.JPEG_QUALITY,(byte)95);
            Float focus=characteristics.get(CameraCharacteristics.LENS_INFO_MINIMUM_FOCUS_DISTANCE);
            if (focus!=null&&focus>0) {
                request.set(CaptureRequest.CONTROL_AF_MODE,CaptureRequest.CONTROL_AF_MODE_OFF);
                request.set(CaptureRequest.LENS_FOCUS_DISTANCE,0f);
            }
            Range<Long> exposure=characteristics.get(CameraCharacteristics.SENSOR_INFO_EXPOSURE_TIME_RANGE);
            Range<Integer> iso=characteristics.get(CameraCharacteristics.SENSOR_INFO_SENSITIVITY_RANGE);
            int[] caps=characteristics.get(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES);
            boolean manual=false;
            if (caps!=null) for (int cap:caps) manual|=cap==CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_MANUAL_SENSOR;
            if (manual&&exposure!=null&&iso!=null) {
                long time=exposure.clamp(2_000_000_000L);
                request.set(CaptureRequest.CONTROL_AE_MODE,CaptureRequest.CONTROL_AE_MODE_OFF);
                request.set(CaptureRequest.SENSOR_EXPOSURE_TIME,time);
                request.set(CaptureRequest.SENSOR_SENSITIVITY,iso.clamp(1000));
            } else if (Boolean.TRUE.equals(characteristics.get(CameraCharacteristics.CONTROL_AE_LOCK_AVAILABLE))) {
                request.set(CaptureRequest.CONTROL_AE_LOCK,true);
            }
            note("Capturando "+(frame+1)+"/"+FRAMES+" · mantenha o celular parado",false);
            session.capture(request.build(),new CameraCaptureSession.CaptureCallback() {
                @Override public void onCaptureFailed(CameraCaptureSession source,CaptureRequest failed,CaptureFailure reason) {
                    if (shooting&&sequence==token&&captured==frame) finishSequence();
                }
            },worker);
            worker.postDelayed(() -> {
                if (shooting&&sequence==token&&captured==frame) finishSequence();
            },10000);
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
        while (Math.max(options.outWidth,options.outHeight)/options.inSampleSize>3200) options.inSampleSize*=2;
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
        if (++captured<FRAMES) requestFrame();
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
        if (completed==null) { note("Nenhuma foto recebida. Tente novamente.",session!=null); return; }
        note("Preparando foto para a galeria…",false);
        Bitmap single=render(completed.reference,completed);
        Bitmap finalPhoto=completed.accepted>1?render(completed.finish(),completed):single;
        String feedback;
        try {
            save(finalPhoto);
            feedback=completed.accepted>1 ? completed.accepted+" quadros combinados · foto salva na galeria"
                    : "Uma foto salva · quadros insuficientes para empilhar";
        } catch(Exception failure) {
            feedback="A foto ficou disponível na prévia. Falha ao salvar na galeria.";
        }
        final String message=feedback;
        runOnUiThread(() -> {
            if (destroyed) { if(single!=finalPhoto) single.recycle(); finalPhoto.recycle(); return; }
            resultView.setImageDrawable(null);
            if (original!=null&&original!=combined) original.recycle();
            if (combined!=null) combined.recycle();
            original=single;
            combined=finalPhoto;
            showingOriginal=false;
            resultView.setImageBitmap(combined);
            resultView.setVisibility(View.VISIBLE);
            compare.setText("Ver foto original");
            compare.setVisibility(completed.accepted>1?View.VISIBLE:View.GONE);
            status.setText(message);
            capture.setText("Nova captura");
            capture.setEnabled(true);
        });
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
            if (resultView.getVisibility()!=View.VISIBLE) capture.setEnabled(ready);
        });
    }

    private void closeCamera() {
        sequence++;
        shooting=false;
        stack=null;
        if(session!=null){ session.close(); session=null; }
        if(device!=null){ device.close(); device=null; }
        if(reader!=null){ reader.close(); reader=null; }
        if(previewSurface!=null){ previewSurface.release(); previewSurface=null; }
    }
}
