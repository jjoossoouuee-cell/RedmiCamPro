package com.sammottos.oficina;

import android.app.Activity;
import android.Manifest;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.Geocoder;
import android.location.Address;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Looper;
import android.os.Bundle;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.JavascriptInterface;
import android.view.View;
import android.widget.Toast;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.util.Base64;
import android.util.Log;
import org.json.JSONArray;
import java.io.ByteArrayOutputStream;

/** Unified twelve-screen interface with native Android services. */
public final class ShowroomActivity extends Activity {
 private WebView web;
 private SharedPreferences prefs;
 private static final String PHONE = "5544998140508";

 @Override public void onCreate(Bundle state) {
  super.onCreate(state);
  prefs=getSharedPreferences("sam_mottos",MODE_PRIVATE);
  migrateLegacyShowroomData();
  getWindow().setStatusBarColor(0xff07080a);
  getWindow().setNavigationBarColor(0xff07080a);
  getWindow().getDecorView().setSystemUiVisibility(0);
  web=new WebView(this);
  web.setBackgroundColor(0xff07080a);
  web.getSettings().setJavaScriptEnabled(true);
  web.getSettings().setDomStorageEnabled(true);
  web.getSettings().setAllowFileAccess(true);
  web.addJavascriptInterface(new Bridge(),"Sam");
  web.setWebViewClient(new WebViewClient());
  web.setWebChromeClient(new android.webkit.WebChromeClient(){@Override public boolean onConsoleMessage(android.webkit.ConsoleMessage msg){Log.i("SAM_UI_CONSOLE",msg.message());return true;}});
  setContentView(web);
  String start=getIntent().getStringExtra("page");
  if(start==null||!start.matches("[a-z]{2,20}"))start="home";
  web.loadUrl("file:///android_asset/showroom.html?page="+start);
 }
 private void migrateLegacyShowroomData(){
  if(prefs.getBoolean("samui_legacy_migrated",false))return;
  SharedPreferences previous=getSharedPreferences("sam_showroom",MODE_PRIVATE);
  try {
   JSONArray existing=new JSONArray(prefs.getString("garage","[]"));
   JSONArray old=new JSONArray(previous.getString("bikes","[]"));
   for(int i=0;i<old.length();i++){
    org.json.JSONObject bike=old.optJSONObject(i);
    if(bike==null)continue;
    String brand=bike.optString("brand","").trim(),model=bike.optString("model","").trim(),year=bike.optString("year","").trim();
    if(brand.isEmpty()||model.isEmpty()||year.isEmpty())continue;
    String label=brand+" • "+model+" • "+year;
    boolean present=false;for(int j=0;j<existing.length();j++)if(label.equals(existing.optString(j)))present=true;
    if(!present)existing.put(label);
   }
   prefs.edit().putString("garage",existing.toString()).apply();
  }catch(Exception ignored){}
  String[] fields={"history","reminders","profile","addresses","preferences"};
  for(String key:fields){
   String old=previous.getString(key,null);
   if(old!=null&&!old.isEmpty()&&!prefs.contains("samui_"+key))
    prefs.edit().putString("samui_"+key,old).apply();
  }
  prefs.edit().putBoolean("samui_legacy_migrated",true).apply();
 }
 private void open(String url) {
  try { startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url))); }
  catch(Exception ex) { runOnUiThread(()->Toast.makeText(this,"Não foi possível abrir o aplicativo externo",Toast.LENGTH_LONG).show()); }
 }
 private void evaluate(String js){runOnUiThread(()->web.evaluateJavascript(js,null));}
 private LocationManager gpsManager;
 private LocationListener gpsListener;
 private final android.os.Handler gpsHandler=new android.os.Handler(Looper.getMainLooper());
 private final Runnable gpsTimeout=()->{if(gpsListener!=null){stopGps();gpsError("GPS demorou para responder. Informe o endereço manualmente.");}};
 private void gpsError(String message){
  Toast.makeText(this,message,Toast.LENGTH_LONG).show();
  evaluate("rescueGpsError("+org.json.JSONObject.quote(message)+")");
 }
 private void stopGps(){
  gpsHandler.removeCallbacks(gpsTimeout);
  if(gpsManager!=null&&gpsListener!=null){
   try{gpsManager.removeUpdates(gpsListener);}catch(Exception ignored){}
  }
  gpsListener=null;
 }
 private void requestGps(){
  if(android.os.Build.VERSION.SDK_INT>=23 &&
    checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED &&
    checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)!=PackageManager.PERMISSION_GRANTED){
   requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION},2401);
   return;
  }
  try{
   stopGps();
   gpsManager=(LocationManager)getSystemService(LOCATION_SERVICE);
   if(gpsManager==null){gpsError("Serviço de GPS indisponível. Digite o endereço.");return;}
   boolean fine=android.os.Build.VERSION.SDK_INT<23||checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED;
   boolean coarse=android.os.Build.VERSION.SDK_INT<23||checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)==PackageManager.PERMISSION_GRANTED;
   String provider=fine&&gpsManager.isProviderEnabled(LocationManager.GPS_PROVIDER)?LocationManager.GPS_PROVIDER:
       (coarse&&gpsManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)?LocationManager.NETWORK_PROVIDER:null);
   if(provider==null){gpsError("Ative a localização do celular ou informe o endereço manualmente.");return;}
   Location last=gpsManager.getLastKnownLocation(provider);
   if(last!=null&&System.currentTimeMillis()-last.getTime()<120000){applyGps(last);return;}
   gpsListener=new LocationListener(){
    @Override public void onLocationChanged(Location location){stopGps();applyGps(location);}
    @Override public void onProviderDisabled(String p){stopGps();gpsError("Localização desativada. Informe o endereço manualmente.");}
    @Override public void onStatusChanged(String p,int status,Bundle extras){}
    @Override public void onProviderEnabled(String p){}
   };
   gpsManager.requestLocationUpdates(provider,0,0,gpsListener,Looper.getMainLooper());
   gpsHandler.postDelayed(gpsTimeout,20000);
  }catch(SecurityException e){stopGps();gpsError("Permissão de GPS necessária. Informe o endereço manualmente.");}
   catch(Exception e){stopGps();gpsError("Não foi possível obter o GPS. Informe o endereço manualmente.");}
 }
 private void applyGps(Location location){
  if(location==null){gpsError("Localização indisponível. Informe o endereço manualmente.");return;}
  String lat=String.format(java.util.Locale.US,"%.6f",location.getLatitude());
  String lng=String.format(java.util.Locale.US,"%.6f",location.getLongitude());
  // Keep GPS coordinates even if address lookup is unavailable or slow.
  evaluate("fillGps("+lat+","+lng+",'')");
  new Thread(()->{
   try{
    Geocoder geocoder=new Geocoder(this,new java.util.Locale("pt","BR"));
    java.util.List<Address> results=geocoder.getFromLocation(location.getLatitude(),location.getLongitude(),1);
    if(results==null||results.isEmpty())return;
    Address a=results.get(0);
    java.util.ArrayList<String> parts=new java.util.ArrayList<>();
    if(a.getThoroughfare()!=null&&!a.getThoroughfare().isEmpty())parts.add(a.getThoroughfare());
    if(a.getSubThoroughfare()!=null&&!a.getSubThoroughfare().isEmpty())parts.add(a.getSubThoroughfare());
    if(a.getSubLocality()!=null&&!a.getSubLocality().isEmpty())parts.add(a.getSubLocality());
    if(a.getLocality()!=null&&!a.getLocality().isEmpty())parts.add(a.getLocality());
    if(a.getAdminArea()!=null&&!a.getAdminArea().isEmpty())parts.add(a.getAdminArea());
    if(parts.isEmpty())return;
    String address=android.text.TextUtils.join(", ",parts);
    evaluate("fillGps("+lat+","+lng+","+org.json.JSONObject.quote(address)+")");
   }catch(Exception ignored){}
  },"sam-gps-address").start();
 }
 @Override public void onRequestPermissionsResult(int code,String[] permissions,int[] grants){
  super.onRequestPermissionsResult(code,permissions,grants);
  if(code==2401){boolean ok=false;for(int g:grants)if(g==PackageManager.PERMISSION_GRANTED)ok=true;
   if(ok)requestGps();else gpsError("GPS não autorizado. Digite seu endereço manualmente.");
  }
 }
 public final class Bridge {
  @JavascriptInterface public void close(){runOnUiThread(()->finish());}
  @JavascriptInterface public void ready(String name){Log.i("SAM_UI_READY","page="+name);}
  @JavascriptInterface public boolean setting(String key,boolean defaultValue){
   if(!"revision_reminders".equals(key)&&!"reduce_motion".equals(key))return defaultValue;
   return prefs.getBoolean(key,defaultValue);
  }
  @JavascriptInterface public void setSetting(String key,boolean value){
   if("revision_reminders".equals(key)||"reduce_motion".equals(key))prefs.edit().putBoolean(key,value).apply();
  }
  @JavascriptInterface public String load(String key){return prefs.getString("samui_"+key,"");}
  @JavascriptInterface public void save(String key,String value){prefs.edit().putString("samui_"+key,value).apply();}
  @JavascriptInterface public String garage(){return prefs.getString("garage","[]");}
  @JavascriptInterface public boolean addGarage(String label) {
   try {JSONArray old=new JSONArray(prefs.getString("garage","[]"));for(int i=0;i<old.length();i++)if(label.equals(old.optString(i)))return false;old.put(label);prefs.edit().putString("garage",old.toString()).apply();return true;}
   catch(Exception e){return false;}
  }
  @JavascriptInterface public void removeGarage(String label) {
   try{JSONArray old=new JSONArray(prefs.getString("garage","[]")),next=new JSONArray();for(int i=0;i<old.length();i++)if(!label.equals(old.optString(i)))next.put(old.optString(i));prefs.edit().putString("garage",next.toString()).apply();}catch(Exception ignored){}
  }
  @JavascriptInterface public void whatsapp(String msg){runOnUiThread(()->open("https://wa.me/"+PHONE+"?text="+Uri.encode(msg)));}
  @JavascriptInterface public void whatsappSimple(){runOnUiThread(()->open("https://wa.me/"+PHONE));}
  @JavascriptInterface public void map(){runOnUiThread(()->open("https://www.google.com/maps/search/?api=1&query="+Uri.encode("Rua Universo, Jardim Universo, Maringá, Paraná, Brasil")));}
  @JavascriptInterface public void call(){runOnUiThread(()->open("tel:+"+PHONE));}
  @JavascriptInterface public void instagram(){runOnUiThread(()->open("https://www.instagram.com/sammottos_/"));}
  @JavascriptInterface public void gps(){runOnUiThread(()->requestGps());}
  @JavascriptInterface public String logo(){
   try{
    Drawable drawable=getDrawable(R.drawable.sam_mottos_mark);
    Bitmap bitmap=Bitmap.createBitmap(320,240,Bitmap.Config.ARGB_8888);
    Canvas canvas=new Canvas(bitmap);drawable.setBounds(0,0,320,240);drawable.draw(canvas);
    ByteArrayOutputStream os=new ByteArrayOutputStream();
    bitmap.compress(Bitmap.CompressFormat.PNG,100,os);
    String value=Base64.encodeToString(os.toByteArray(),Base64.NO_WRAP);
    os.close();bitmap.recycle();return value;
   }catch(Exception e){return "";}
  }
  @JavascriptInterface public void toast(String message){runOnUiThread(()->Toast.makeText(ShowroomActivity.this,message,Toast.LENGTH_SHORT).show());}
 }
 @Override public void onBackPressed(){
  evaluate("window.samBack ? window.samBack() : history.back();");
 }
 @Override protected void onDestroy(){stopGps();if(web!=null){web.destroy();web=null;}super.onDestroy();}
}
