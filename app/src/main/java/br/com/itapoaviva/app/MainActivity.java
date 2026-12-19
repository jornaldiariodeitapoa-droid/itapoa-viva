package br.com.itapoaviva.app;
import android.Manifest; import android.app.Activity; import android.content.pm.PackageManager; import android.os.Bundle; import android.webkit.*;
public class MainActivity extends Activity {
  private WebView web;
  @Override protected void onCreate(Bundle b){ super.onCreate(b); web=new WebView(this); setContentView(web);
    WebSettings s=web.getSettings(); s.setJavaScriptEnabled(true); s.setDomStorageEnabled(true); s.setGeolocationEnabled(true); s.setDatabaseEnabled(true);
    web.setWebViewClient(new WebViewClient()); web.setWebChromeClient(new WebChromeClient(){
      @Override public void onGeolocationPermissionsShowPrompt(String o, GeolocationPermissions.Callback c){ c.invoke(o,true,false); }});
    if(checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED) requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION},1);
    if(b==null) web.loadUrl("file:///android_asset/index.html"); else web.restoreState(b); }
  @Override protected void onSaveInstanceState(Bundle b){ super.onSaveInstanceState(b); web.saveState(b); }
  @Override public void onBackPressed(){ if(web.canGoBack()) web.goBack(); else super.onBackPressed(); }
}
