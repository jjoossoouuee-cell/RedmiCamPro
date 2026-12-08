package com.sammottos.oficina;

import android.app.Activity;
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

/** Visual shell. Original quote/rescue/garage implementation remains in MainActivity. */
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
 private void legacy(String route) {
  runOnUiThread(()->{Intent i=new Intent(this,MainActivity.class);i.putExtra("route",route);startActivity(i);});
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
  @JavascriptInterface public void original(String route) {
   if(route!=null && route.matches("quote|rescue|garage|revision|services|parts|location|contact|notifications|settings|about"))legacy(route);
  }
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
 @Override protected void onDestroy(){if(web!=null){web.destroy();web=null;}super.onDestroy();}
}
