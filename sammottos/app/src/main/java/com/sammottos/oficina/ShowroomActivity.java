package com.sammottos.oficina;
import android.app.*;
import android.os.Bundle;
import android.content.*;
import android.net.Uri;
import android.webkit.*;
import android.view.*;
import android.widget.*;
import org.json.*;
public class ShowroomActivity extends Activity {
 WebView web;
 android.content.SharedPreferences prefs;
 final String phone="5544998140508";
 @Override public void onCreate(Bundle b){super.onCreate(b);prefs=getSharedPreferences("sam_showroom",MODE_PRIVATE);getWindow().setStatusBarColor(0xff050505);getWindow().setNavigationBarColor(0xff050505);web=new WebView(this);web.setBackgroundColor(0xff050505);web.getSettings().setJavaScriptEnabled(true);web.getSettings().setDomStorageEnabled(true);web.getSettings().setAllowFileAccess(true);web.addJavascriptInterface(new Bridge(),"Sam");web.setWebViewClient(new WebViewClient());setContentView(web);web.loadUrl("file:///android_asset/showroom.html");}
 void run(String js){runOnUiThread(()->web.evaluateJavascript(js,null));}
 void open(String url){try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)));}catch(Exception e){run("alert('Não foi possível abrir o aplicativo.');");}}
 void whatsapp(String msg){open("https://wa.me/"+phone+"?text="+Uri.encode(msg));}
 class Bridge{
  @JavascriptInterface public String load(String key){return prefs.getString(key,"");}
  @JavascriptInterface public void save(String key,String val){prefs.edit().putString(key,val).apply();}
  @JavascriptInterface public void whatsapp(String msg){runOnUiThread(()->ShowroomActivity.this.whatsapp(msg));}
  @JavascriptInterface public void map(){runOnUiThread(()->open("https://www.google.com/maps/search/?api=1&query="+Uri.encode("Rua Universo, Jardim Universo, Maringá PR")));}
  @JavascriptInterface public void call(){runOnUiThread(()->open("tel:+"+phone));}
  @JavascriptInterface public void nativeRescue(){runOnUiThread(()->{Intent i=new Intent(ShowroomActivity.this,MainActivity.class);i.putExtra("open_rescue",true);startActivity(i);});}
  @JavascriptInterface public void notifyUser(String msg){runOnUiThread(()->Toast.makeText(ShowroomActivity.this,msg,Toast.LENGTH_SHORT).show());}
 }
 @Override public void onBackPressed(){web.evaluateJavascript("backPage()",null);}
}
