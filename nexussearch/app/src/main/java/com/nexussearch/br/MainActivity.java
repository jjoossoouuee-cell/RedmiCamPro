package com.nexussearch.br;
import android.app.Activity;
import android.os.Bundle;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import java.io.IOException;
public class MainActivity extends Activity {
 private WebView web;
 @Override public void onCreate(Bundle state){
  super.onCreate(state);
  getWindow().setStatusBarColor(0xff060d19);
  getWindow().setNavigationBarColor(0xff060d19);
  web=new WebView(this);
  web.setBackgroundColor(0xff060d19);
  web.getSettings().setJavaScriptEnabled(true);
  web.getSettings().setDomStorageEnabled(true);
  web.setWebViewClient(new WebViewClient(){
   @Override public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request){
    if("appassets.androidplatform.net".equals(request.getUrl().getHost()) && "/index.html".equals(request.getUrl().getPath())){
     try{return new WebResourceResponse("text/html","UTF-8",getAssets().open("index.html"));}
     catch(IOException e){return null;}
    }
    return null;
   }
  });
  web.setWebChromeClient(new WebChromeClient());
  setContentView(web);
  web.loadUrl("https://appassets.androidplatform.net/index.html");
 }
 @Override public void onBackPressed(){if(web!=null&&web.canGoBack())web.goBack();else super.onBackPressed();}
}
