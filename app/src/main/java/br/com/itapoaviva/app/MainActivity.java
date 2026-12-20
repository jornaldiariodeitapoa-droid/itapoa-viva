
package br.com.itapoaviva.app;
import android.Manifest;
import android.app.Activity;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.location.*;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.widget.*;
import org.json.JSONObject;
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.regex.*;

public class MainActivity extends Activity {
    private LinearLayout root; private TextView weather, news, status;
    private final ExecutorService ex = Executors.newFixedThreadPool(2);
    private SharedPreferences prefs;

    protected void onCreate(Bundle b){ super.onCreate(b); prefs=getSharedPreferences("cache",MODE_PRIVATE);
        ScrollView sv=new ScrollView(this); root=new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18),dp(22),dp(18),dp(28)); root.setBackgroundColor(Color.rgb(232,244,248)); sv.addView(root); setContentView(sv);
        title("Itapoá Viva"); sub("Praia, tempo, notícias e serviços de Itapoá/SC — app nativo");
        weather=card("Tempo em Itapoá\nCarregando…"); loadWeather();
        button("Atualizar tempo",v->loadWeather());
        section("Notícias do Diário de Itapoá"); news=card("Carregando notícias…"); loadNews();
        button("Abrir diariodeitapoa.com.br",v->open("https://www.diariodeitapoa.com.br/"));
        section("Cidade e praia");
        button("Câmeras ao vivo",v->open("https://www.diariodeitapoa.com.br/pg/cameras-ao-vivo-de-itapoa.html"));
        button("Balneabilidade das praias (IMA)",v->open("https://balneabilidade.ima.sc.gov.br/"));
        button("Vagas de emprego",v->open("https://www.diariodeitapoa.com.br/"));
        button("Instagram @diariodeitapoa",v->open("https://www.instagram.com/diariodeitapoa/"));
        section("Minha localização"); status=card("Toque para ver suas coordenadas em Itapoá e região.");
        button("Mostrar minha localização (GPS)",v->location());
        section("Emergências");
        button("Bombeiros — 193",v->call("193")); button("Polícia Militar — 190",v->call("190")); button("Defesa Civil — 199",v->call("199"));
        sub("Informação com responsabilidade e compromisso com a nossa cidade!");
    }
    int dp(int x){return (int)(x*getResources().getDisplayMetrics().density);}
    void title(String s){TextView t=new TextView(this);t.setText(s);t.setTextSize(34);t.setTypeface(null,Typeface.BOLD);t.setTextColor(Color.rgb(4,71,94));root.addView(t);}
    void sub(String s){TextView t=new TextView(this);t.setText(s);t.setTextSize(16);t.setTextColor(Color.DKGRAY);t.setPadding(0,dp(6),0,dp(14));root.addView(t);}
    void section(String s){TextView t=new TextView(this);t.setText(s);t.setTextSize(22);t.setTypeface(null,Typeface.BOLD);t.setTextColor(Color.rgb(4,71,94));t.setPadding(0,dp(20),0,dp(8));root.addView(t);}
    TextView card(String s){TextView t=new TextView(this);t.setText(s);t.setTextSize(17);t.setTextColor(Color.rgb(20,40,50));t.setPadding(dp(16),dp(14),dp(16),dp(14));
        GradientDrawable g=new GradientDrawable();g.setColor(Color.WHITE);g.setCornerRadius(dp(16));t.setBackground(g);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(10);root.addView(t,lp);return t;}
    void button(String s,View.OnClickListener c){Button btn=new Button(this);btn.setText(s);btn.setAllCaps(false);btn.setTextSize(17);btn.setOnClickListener(c);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(8);root.addView(btn,lp);}
    void open(String u){try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(u)));}catch(Exception e){toast("Não foi possível abrir o link");}}
    void call(String n){startActivity(new Intent(Intent.ACTION_DIAL,Uri.parse("tel:"+n)));}
    void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
    String fetch(String u)throws Exception{HttpURLConnection c=(HttpURLConnection)new URL(u).openConnection();c.setConnectTimeout(10000);c.setReadTimeout(15000);
        c.setRequestProperty("User-Agent","ItapoaViva/4.0 Android");BufferedReader r=new BufferedReader(new InputStreamReader(c.getInputStream(),"UTF-8"));
        StringBuilder sb=new StringBuilder();String l;while((l=r.readLine())!=null)sb.append(l).append('\n');r.close();return sb.toString();}
    void loadWeather(){String cached=prefs.getString("weather",null);if(cached!=null)weather.setText(cached+"\n(cache offline)");
        ex.execute(()->{try{String j=fetch("https://api.open-meteo.com/v1/forecast?latitude=-26.123&longitude=-48.614&current=temperature_2m,relative_humidity_2m,apparent_temperature,weather_code,wind_speed_10m&timezone=America%2FSao_Paulo");
            JSONObject cur=new JSONObject(j).getJSONObject("current");
            String s=String.format(Locale.forLanguageTag("pt-BR"),"Tempo em Itapoá\n%.1f °C  •  sensação %.1f °C\nUmidade %.0f%%  •  vento %.1f km/h",
              cur.getDouble("temperature_2m"),cur.getDouble("apparent_temperature"),cur.getDouble("relative_humidity_2m"),cur.getDouble("wind_speed_10m"));
            prefs.edit().putString("weather",s).apply();runOnUiThread(()->weather.setText(s));
        }catch(Exception e){runOnUiThread(()->{if(cached==null)weather.setText("Tempo em Itapoá\nSem conexão no momento.");});}});}
    void loadNews(){String cached=prefs.getString("news",null);if(cached!=null)news.setText(cached+"\n(cache offline)");
        ex.execute(()->{try{String h=fetch("https://www.diariodeitapoa.com.br/");
            Matcher m=Pattern.compile("href=[\"']([^\"']*/noticia/\\d+/[^\"']+\\.html)[\"']").matcher(h);
            LinkedHashSet<String> seen=new LinkedHashSet<>();StringBuilder sb=new StringBuilder();
            while(m.find()&&seen.size()<8){String u=m.group(1);if(u.startsWith("/"))u="https://www.diariodeitapoa.com.br"+u;if(!seen.add(u))continue;
                String slug=u.substring(u.lastIndexOf('/')+1).replace(".html","").replace('-',' ');
                if(slug.length()>0)slug=Character.toUpperCase(slug.charAt(0))+slug.substring(1);
                sb.append("• ").append(slug).append("\n");}
            String s=sb.length()>0?sb.toString().trim():"Abra o site para as últimas notícias.";
            prefs.edit().putString("news",s).apply();runOnUiThread(()->news.setText(s));
        }catch(Exception e){runOnUiThread(()->{if(cached==null)news.setText("Sem conexão. Abra o site do Diário.");});}});}
    void location(){if(checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED){
            requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION},1);return;}
        LocationManager lm=(LocationManager)getSystemService(LOCATION_SERVICE);Location best=null;
        for(String p:lm.getProviders(true)){try{Location l=lm.getLastKnownLocation(p);if(l!=null&&(best==null||l.getTime()>best.getTime()))best=l;}catch(Exception ignored){}}
        if(best!=null)status.setText(String.format(Locale.US,"Você está em:\n%.7f, %.7f",best.getLatitude(),best.getLongitude()));
        else status.setText("Localização ainda não disponível. Ative o GPS e tente de novo.");}
    public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);if(r==1&&g.length>0&&g[0]==PackageManager.PERMISSION_GRANTED)location();}
}
