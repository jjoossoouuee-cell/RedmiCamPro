package com.rotapro.entregas;
import androidx.webkit.WebViewAssetLoader;
import android.app.*;
import android.os.*;
import android.Manifest;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import java.io.InputStream;
import android.location.*;
import android.net.Uri;
import android.provider.MediaStore;
import android.content.ContentValues;
import android.webkit.*;
import android.widget.*;
import org.json.JSONObject;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

public class MainActivity extends Activity {
 WebView web;
 LocationManager locationManager;
 Uri captured;
 final com.google.mlkit.vision.text.TextRecognizer recognizer=TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
 static final int CAMERA=8,PICK=9,LOC=7;
 LocationListener listener;
 void js(String code){runOnUiThread(()->web.evaluateJavascript(code,null));}
 void status(String message){js("window.scanStatus("+JSONObject.quote(message)+")");}
 @Override public void onCreate(Bundle b){
  super.onCreate(b);
  getWindow().setStatusBarColor(Color.rgb(9,15,26));
  getWindow().setNavigationBarColor(Color.rgb(9,15,26));
  web=new WebView(this);setContentView(web);
  WebSettings w=web.getSettings();w.setJavaScriptEnabled(true);w.setDomStorageEnabled(true);w.setAllowFileAccess(true);
  web.addJavascriptInterface(new Bridge(),"Native");
  web.setWebChromeClient(new WebChromeClient());
  final WebViewAssetLoader assetLoader=new WebViewAssetLoader.Builder().addPathHandler("/assets/",new WebViewAssetLoader.AssetsPathHandler(this)).build();
  web.setWebViewClient(new WebViewClient(){
   @Override public WebResourceResponse shouldInterceptRequest(WebView view,WebResourceRequest request){return assetLoader.shouldInterceptRequest(request.getUrl());}
   @Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest request){
    Uri uri=request.getUrl();if(!"appassets.androidplatform.net".equals(uri.getHost())){try{startActivity(new Intent(Intent.ACTION_VIEW,uri));}catch(Exception e){status("Não foi possível abrir navegação");}return true;}return false;
   }
  });
  locationManager=(LocationManager)getSystemService(LOCATION_SERVICE);
  web.loadUrl("https://appassets.androidplatform.net/assets/index.html");
 }
 class Bridge {
  @JavascriptInterface public void scan(){runOnUiThread(()->openCamera());}
  @JavascriptInterface public void pick(){runOnUiThread(()->{try{Intent i=new Intent(Intent.ACTION_GET_CONTENT);i.setType("image/*");startActivityForResult(i,PICK);}catch(Exception e){status("Erro ao abrir galeria: "+e.getMessage());}});}
  @JavascriptInterface public void googleMap(String json){runOnUiThread(()->{try{Intent i=new Intent(MainActivity.this,GoogleMapActivity.class);i.putExtra("mapData",json);startActivity(i);}catch(Exception e){status("Google Maps indisponível: "+e.getMessage());}});}
  @JavascriptInterface public void gps(){runOnUiThread(()->requestGps());}
  @JavascriptInterface public void navigate(String address){runOnUiThread(()->{
   try{Intent i=new Intent(Intent.ACTION_VIEW,Uri.parse("google.navigation:q="+Uri.encode(address)));i.setPackage("com.google.android.apps.maps");if(i.resolveActivity(getPackageManager())==null)i=new Intent(Intent.ACTION_VIEW,Uri.parse("https://www.google.com/maps/dir/?api=1&destination="+Uri.encode(address)));startActivity(i);}
   catch(Exception e){status("Navegação indisponível");}
  });}
 }
 void openCamera(){
  try{
   status("Abrindo câmera...");
   ContentValues values=new ContentValues();values.put(MediaStore.Images.Media.DISPLAY_NAME,"RotaPro_"+System.currentTimeMillis()+".jpg");values.put(MediaStore.Images.Media.MIME_TYPE,"image/jpeg");
   captured=getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,values);
   if(captured==null)throw new Exception("Não foi possível preparar foto");
   Intent i=new Intent(MediaStore.ACTION_IMAGE_CAPTURE);i.putExtra(MediaStore.EXTRA_OUTPUT,captured);
   i.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION|Intent.FLAG_GRANT_READ_URI_PERMISSION);
   if(i.resolveActivity(getPackageManager())==null)throw new Exception("Aplicativo de câmera não encontrado");
   startActivityForResult(i,CAMERA);
  }catch(Exception e){status("Câmera: "+e.getMessage());}
 }
 @Override protected void onActivityResult(int req,int result,Intent data){
  super.onActivityResult(req,result,data);
  if(req!=CAMERA&&req!=PICK)return;
  if(result!=RESULT_OK){status("Foto cancelada. Tente novamente.");return;}
  Uri uri=req==CAMERA?captured:data!=null?data.getData():null;
  if(uri==null){status("Foto não recebida");return;}
  status("Lendo texto da comanda... Aguarde.");
  try{
   InputImage image=InputImage.fromFilePath(this,uri);
   recognizer.process(image)
    .addOnSuccessListener(t->{String raw=t.getText();if(raw.trim().isEmpty()||raw.trim().length()<20)retryEnhanced(uri,raw);else js("window.scanResult("+JSONObject.quote(raw)+")");})
    .addOnFailureListener(e->status("Erro no reconhecimento: "+e.getMessage()));
  }catch(Exception e){status("Não consegui processar a foto: "+e.getMessage());}
 }
 void retryEnhanced(Uri uri,String firstPass){
  status("Tentando melhorar contraste da foto...");
  new Thread(()->{
   try{
    Bitmap bmp;
    try(InputStream in=getContentResolver().openInputStream(uri)){bmp=BitmapFactory.decodeStream(in);}
    if(bmp==null)throw new Exception("Imagem inválida");
    int max=1800;
    if(Math.max(bmp.getWidth(),bmp.getHeight())>max){float scale=(float)max/Math.max(bmp.getWidth(),bmp.getHeight());bmp=Bitmap.createScaledBitmap(bmp,Math.max(1,Math.round(bmp.getWidth()*scale)),Math.max(1,Math.round(bmp.getHeight()*scale)),true);}
    Bitmap enhanced=bmp.copy(Bitmap.Config.ARGB_8888,true);
    int w=enhanced.getWidth(),h=enhanced.getHeight();int[] pixels=new int[w*h];enhanced.getPixels(pixels,0,w,0,0,w,h);
    for(int i=0;i<pixels.length;i++){int c=pixels[i],gray=(int)(0.299*Color.red(c)+0.587*Color.green(c)+0.114*Color.blue(c));gray=Math.max(0,Math.min(255,(gray-128)*2+128));pixels[i]=Color.rgb(gray,gray,gray);}
    enhanced.setPixels(pixels,0,w,0,0,w,h);
    recognizer.process(InputImage.fromBitmap(enhanced,0)).addOnSuccessListener(t->{String raw=t.getText();String best=raw.trim().length()>firstPass.trim().length()?raw:firstPass;if(best.trim().isEmpty())status("Não consegui ler a escrita. Fotografe com luz uniforme, câmera paralela ao papel e letras bem enquadradas.");else js("window.scanResult("+JSONObject.quote(best)+")");}).addOnFailureListener(e->status("Falha na segunda leitura: "+e.getMessage()));
   }catch(Exception e){status("Não foi possível melhorar a imagem: "+e.getMessage());}
  }).start();
 }
 void requestGps(){
  if(checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED&&checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION},LOC);return;}
  js("window.gpsStatus("+JSONObject.quote("Buscando posição GPS atual...")+")");
  try{
   if(!locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)&&!locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)){js("window.gpsStatus("+JSONObject.quote("Ative a localização do celular.")+")");return;}
   if(listener!=null)locationManager.removeUpdates(listener);
   listener=new LocationListener(){
    @Override public void onLocationChanged(Location l){if(l.hasAccuracy()&&l.getAccuracy()>150)return;if(System.currentTimeMillis()-l.getTime()>30000)return;js("window.setGps("+l.getLatitude()+","+l.getLongitude()+")");}
    @Override public void onProviderDisabled(String provider){status("GPS desativado");}
   };
   if(locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)&&checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED)locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER,2000,2,listener);
   if(locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER))locationManager.requestLocationUpdates(LocationManager.NETWORK_PROVIDER,2000,2,listener);
   Location last=null;if(locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)&&checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED)last=locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER);
   if(last==null&&locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER))last=locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
   if(last!=null&&System.currentTimeMillis()-last.getTime()<30000)listener.onLocationChanged(last);else js("window.gpsStatus("+JSONObject.quote("Aguardando GPS preciso. Vá para área aberta e verifique a permissão de localização precisa.")+")");
  }catch(Exception e){js("window.gpsStatus("+JSONObject.quote("Erro no GPS: "+e.getMessage())+")");}
 }
 @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);if(r==LOC&&(checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED||checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)==PackageManager.PERMISSION_GRANTED))requestGps();else if(r==LOC)status("Permissão de localização negada");}
 @Override protected void onDestroy(){if(listener!=null)try{locationManager.removeUpdates(listener);}catch(Exception ignored){}recognizer.close();super.onDestroy();}
 @Override public void onBackPressed(){if(web.canGoBack())web.goBack();else super.onBackPressed();}
}