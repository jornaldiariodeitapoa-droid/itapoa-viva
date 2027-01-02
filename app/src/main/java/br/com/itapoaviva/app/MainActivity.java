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
    private LinearLayout root, newsBox, updateBox; private TextView weather, status, lastUpdate;
    private final Handler refreshHandler=new Handler(Looper.getMainLooper());
    private boolean firstResume=true, refreshingNews=false;
    private final Runnable autoRefresh=new Runnable(){public void run(){refreshAll();refreshHandler.postDelayed(this,5*60*1000L);}};
    private final ExecutorService ex = Executors.newFixedThreadPool(3);
    private SharedPreferences prefs;
    static final int AZUL=Color.rgb(3,55,84), VERDE=Color.rgb(0,168,150), AREIA=Color.rgb(255,248,225), LARANJA=Color.rgb(255,122,26);

    protected void onCreate(Bundle b){ super.onCreate(b); prefs=getSharedPreferences("cache",MODE_PRIVATE);
        ScrollView sv=new ScrollView(this); root=new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16),dp(16),dp(16),dp(28)); root.setBackgroundColor(Color.rgb(238,248,250)); sv.addView(root); setContentView(sv);
        sv.setOnApplyWindowInsetsListener((v,in)->{root.setPadding(dp(16),dp(16)+in.getSystemWindowInsetTop(),dp(16),dp(28)+in.getSystemWindowInsetBottom()); return in;});

        // HERO capa logo grande Diário de Itapoá (v4.6)
        FrameLayout hero=new FrameLayout(this);
        ImageView banner=new ImageView(this); byte[] capaBytes=android.util.Base64.decode(CapaLogo.b64(),android.util.Base64.DEFAULT); banner.setImageBitmap(BitmapFactory.decodeByteArray(capaBytes,0,capaBytes.length)); banner.setBackgroundColor(Color.rgb(8,35,76));
        banner.setScaleType(ImageView.ScaleType.FIT_CENTER);
        hero.addView(banner,new FrameLayout.LayoutParams(-1,dp(280)));
        LinearLayout ht=new LinearLayout(this); ht.setOrientation(LinearLayout.VERTICAL);
        ht.setPadding(dp(18),dp(14),dp(18),dp(14));
        GradientDrawable shade=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{Color.TRANSPARENT,Color.argb(200,2,40,55)}); ht.setBackground(shade);
        TextView t1=new TextView(this); t1.setText("🌊 Itapoá Viva"); t1.setTextSize(36);
        t1.setTypeface(null,Typeface.BOLD); t1.setTextColor(Color.WHITE);
        t1.setShadowLayer(6,0,2,Color.BLACK); ht.addView(t1);
        TextView t2=new TextView(this); t2.setText("INFORMAÇÃO QUE APROXIMA\nPraia, notícias, empregos e serviços de Itapoá/SC");
        t2.setTextSize(16); t2.setTextColor(Color.WHITE); t2.setShadowLayer(4,0,1,Color.BLACK); ht.addView(t2);
        FrameLayout.LayoutParams hlp=new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM); hero.addView(ht,hlp);
        LinearLayout.LayoutParams heroLp=new LinearLayout.LayoutParams(-1,dp(280)); heroLp.bottomMargin=dp(14);
        root.addView(hero,heroLp);
        caption("Diário de Itapoá — Informação que aproxima");
        HorizontalScrollView navScroll=new HorizontalScrollView(this); navScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout nav=new LinearLayout(this); nav.setOrientation(LinearLayout.HORIZONTAL); navScroll.addView(nav);
        String[][] chips={{"📰 Notícias","https://www.diariodeitapoa.com.br/"},{"💼 Empregos","https://www.diariodeitapoa.com.br/noticia/3793/itapoa/empregos/comece-2027-trabalhando-temos-vagas-de-emprego-em-itapoa-e-regiao.html"},{"🏖️ Praias","https://balneabilidade.ima.sc.gov.br/"},{"📺 TV Diário","https://www.youtube.com/channel/UCVdZ1RyfdBMah6_zABzCg_A"},{"📸 Instagram","https://www.instagram.com/diariodeitapoa/"}};
        for(String[] c:chips){Button chip=new Button(this);chip.setText(c[0]);chip.setAllCaps(false);chip.setTextColor(Color.WHITE);chip.setTypeface(null,Typeface.BOLD);chip.setBackground(round(LARANJA,24));chip.setPadding(dp(18),dp(8),dp(18),dp(8));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,-2);lp.rightMargin=dp(8);chip.setOnClickListener(v->open(c[1]));nav.addView(chip,lp);}
        LinearLayout.LayoutParams nlp=new LinearLayout.LayoutParams(-1,-2);nlp.bottomMargin=dp(14);root.addView(navScroll,nlp);

        weather=card("☀️ Tempo em Itapoá\nCarregando…");
        lastUpdate=card("🕒 Última atualização: aguardando…\nAtualiza sozinho ao voltar ao app e a cada 5 minutos, sem baixar o app de novo.");
        button("🔄 Atualizar agora (tempo e matérias)",VERDE,v->refreshAll());
        updateBox=new LinearLayout(this);updateBox.setOrientation(LinearLayout.VERTICAL);root.addView(updateBox);

        section("💧 Balneabilidade das praias de Itapoá");
        photoCard(R.drawable.guardavidas,"Balneabilidade Itapoá — coleta 28/12/2026",
            "IMA, coleta 28/12/2026: IMPRÓPRIOS o ponto 01 (Av. Brasília) e o ponto 05 (rio da Barra do Saí/Av. Dom Henrique II). Pontal Norte próprio para banho. Confira sempre o relatório mais novo do IMA antes de entrar no mar.",
            v->open("https://balneabilidade.ima.sc.gov.br/"));
        button("💧 Conferir balneabilidade atual no IMA",VERDE,v->open("https://balneabilidade.ima.sc.gov.br/"));

        section("🚒 CBMSC Cidadão — Bombeiros de SC");
        photoCard(R.drawable.guardavidas,"Ocorrências e praias em tempo real no app oficial",
            "O CBMSC Cidadão é o aplicativo oficial do Corpo de Bombeiros Militar de Santa Catarina. Nele você acompanha as ocorrências atendidas em tempo real na cidade escolhida e as condições das praias: bandeiras dos postos de guarda-vidas, águas-vivas, ressaca, balneabilidade e cadeiras anfíbias. Os dados em tempo real ficam no app oficial (não há API pública para exibir aqui dentro); o Itapoá Viva abre o app direto para você. Ao abrir, selecione Itapoá e toque em Ocorrências ou Praias.",
            v->openCbmsc(""));
        button("🚨 Emergência 193 — ligar agora",Color.rgb(198,40,40),v->call("193"));
        button("🔥 Ocorrências em tempo real — CBMSC",Color.rgb(198,40,40),v->openCbmsc("Ocorrências"));
        button("🏖️ Praias, bandeiras e guarda-vidas — CBMSC",VERDE,v->openCbmsc("Praias"));
        button("📲 Abrir / baixar CBMSC Cidadão (Android)",AZUL,v->openCbmsc(""));
        button("🍎 CBMSC Cidadão no iPhone (App Store)",Color.rgb(55,71,79),v->open("https://apps.apple.com/br/app/cbmsc-cidad%C3%A3o/id1590183474"));
        button("🌐 Página oficial do CBMSC — aplicativos",AZUL,v->open("https://www.cbm.sc.gov.br/index.php/cidadao/aplicativos"));
        card("Sem sinal de telefonia? No app oficial CBMSC Cidadão dá para chamar o 193 pela internet (VoIP), escolhendo o município da ocorrência. Aqui no Itapoá Viva, o botão 193 liga direto pelo telefone.");

        section("💼 Empregos — Itapoá e região");
        card("Comece 2027 trabalhando (atualizado 01/01/2027):\n• Itapoá Saúde: médico ESF R$ 16.757,77 + R$ 700 e fonoaudiólogo R$ 8.152,37 + R$ 700 — inscrições até 03/01/2027, prova 10/01\n• Concurso Prefeitura Itapoá: 120 vagas previstas, banca ISET, inscrições ainda não abertas\n• Porto Itapoá: auxiliar de operação portuária, operador de equipamentos, técnico de refrigeração, analistas de planejamento/frota/fiscal\n• Joinville SINE: entrevista 13/01/2027, 13h–16h, Rua do Príncipe 330, 11º andar — obras, pedreiro, eletricista, soldador e mais\n• São Francisco do Sul: auxiliar de navegação, analista fiscal e técnico de manutenção mecânica\n• Balneário Camboriú: concurso Guarda Municipal, 90 vagas, inscrições 05/01 a 03/02/2027");
        button("💼 Matéria completa: vagas Itapoá e região",LARANJA,v->open("https://www.diariodeitapoa.com.br/noticia/3793/itapoa/empregos/comece-2027-trabalhando-temos-vagas-de-emprego-em-itapoa-e-regiao.html"));
        button("🏥 Inscrição Prefeitura de Itapoá (até 03/01)",VERDE,v->open("https://itapoa.atende.net/cidadao"));
        button("⚓ Vagas Porto Itapoá e região (LinkedIn)",AZUL,v->open("https://www.linkedin.com/jobs/view/auxiliar-de-opera%C3%A7%C3%A3o-portu%C3%A1ria-at-porto-itapoa-4502897794"));
        button("🛡️ Guarda BC: 90 vagas — matéria e edital",AZUL,v->open("https://www.diariodeitapoa.com.br/noticia/3821/itapoa/empregos/balneario-camboriu-abre-concurso-com-90-vagas-para-a-guarda-municipal.html"));
        button("💼 Todas as vagas só de Itapoá/SC",AZUL,v->open("https://contratadoaki.com.br/vagas-de-emprego/itapoa-sc/"));

        section("📰 Notícias do Diário de Itapoá");
        newsBox=new LinearLayout(this); newsBox.setOrientation(LinearLayout.VERTICAL); root.addView(newsBox);
        renderCachedNews(); refreshAll();
        button("🌐 Abrir diariodeitapoa.com.br",AZUL,v->open("https://www.diariodeitapoa.com.br/"));
        button("📺 TV Diário de Itapoá no YouTube",Color.rgb(198,40,40),v->open("https://www.youtube.com/channel/UCVdZ1RyfdBMah6_zABzCg_A"));

        section("🏖️ Cidade e praia");
        photoCard(R.drawable.guardavidas,"Guarda-vidas e segurança na praia",
            "Postos de guarda-vidas, balneabilidade e cuidados no mar de Itapoá.",
            v->open("https://balneabilidade.ima.sc.gov.br/"));
        button("📷 Câmeras ao vivo de Itapoá",AZUL,v->open("https://www.diariodeitapoa.com.br/pg/cameras-ao-vivo-de-itapoa.html"));
        photoCard(R.drawable.miradouro,"Miradouro da Barra",
            "Um dos cartões-postais de Itapoá, decorado para o Natal. Foto: Prefeitura de Itapoá.",
            v->open("https://www.instagram.com/diariodeitapoa/"));
        button("📸 Instagram @diariodeitapoa",Color.rgb(193,53,132),v->open("https://www.instagram.com/diariodeitapoa/"));

        section("📌 Dados úteis de Itapoá");
        card("• Prefeitura em recesso até 03/01/2027; Câmara até 06/01/2027\n• Show hoje 01/01: Brenno & Matheus, 22h, Beira-Mar III — previsão de chuva à noite, leve capa\n• Fogos com barulho proibidos em Itapoá (Lei 1.525/2026), multa pode dobrar\n• Água: Itapoá Saneamento 0800 643 2750\n• Meio ambiente/denúncias: SEMAI (47) 3443-8847\n• Emergências: Bombeiros 193 • PM 190 • Defesa Civil 199");
        button("☎️ Ligar Itapoá Saneamento 0800 643 2750",VERDE,v->call("08006432750"));
        section("📍 Minha localização"); status=card("Toque para ver suas coordenadas em Itapoá e região.");
        button("🧭 Mostrar minha localização (GPS)",VERDE,v->location());
        section("🚨 Emergências");
        button("🚒 Bombeiros — 193",Color.rgb(198,40,40),v->call("193"));
        button("👮 Polícia Militar — 190",Color.rgb(21,101,192),v->call("190"));
        button("🛟 Defesa Civil — 199",Color.rgb(239,108,0),v->call("199"));
        sub("INFORMAÇÃO QUE APROXIMA  •  Itapoá Viva v4.7 • Diário de Itapoá");
    }
    int dp(int x){return (int)(x*getResources().getDisplayMetrics().density);}
    void caption(String s){TextView t=new TextView(this);t.setText(s);t.setTextSize(11);t.setTextColor(Color.GRAY);
        t.setPadding(dp(2),0,dp(2),dp(10));root.addView(t);}
    void sub(String s){TextView t=new TextView(this);t.setText(s);t.setTextSize(14);t.setTextColor(Color.DKGRAY);
        t.setPadding(0,dp(14),0,0);root.addView(t);}
    void section(String s){TextView t=new TextView(this);t.setText(s);t.setTextSize(22);t.setTypeface(null,Typeface.BOLD);
        t.setTextColor(AZUL);t.setPadding(0,dp(20),0,dp(8));root.addView(t);}
    GradientDrawable round(int color,int r){GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(r));return g;}
    TextView card(String s){return cardIn(root,s);}
    TextView cardIn(LinearLayout parent,String s){TextView t=new TextView(this);t.setText(s);t.setTextSize(17);
        t.setTextColor(Color.rgb(20,40,50));t.setPadding(dp(16),dp(14),dp(16),dp(14));t.setBackground(round(Color.WHITE,16));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(10);parent.addView(t,lp);return t;}
    void button(String s,int color,View.OnClickListener c){Button btn=new Button(this);btn.setText(s);btn.setAllCaps(false);
        btn.setTextSize(17);btn.setTextColor(Color.WHITE);btn.setTypeface(null,Typeface.BOLD);
        btn.setBackground(round(color,14));btn.setPadding(dp(12),dp(12),dp(12),dp(12));btn.setOnClickListener(c);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(8);root.addView(btn,lp);}
    void photoCard(int res,String title,String desc,View.OnClickListener c){
        LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(round(Color.WHITE,16));box.setPadding(dp(8),dp(8),dp(8),dp(12));box.setOnClickListener(c);
        ImageView iv=new ImageView(this);iv.setImageResource(res);iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        box.addView(iv,new LinearLayout.LayoutParams(-1,dp(190)));
        TextView tt=new TextView(this);tt.setText(title);tt.setTextSize(19);tt.setTypeface(null,Typeface.BOLD);
        tt.setTextColor(AZUL);tt.setPadding(dp(8),dp(10),dp(8),dp(2));box.addView(tt);
        TextView dd=new TextView(this);dd.setText(desc);dd.setTextSize(15);dd.setTextColor(Color.DKGRAY);
        dd.setPadding(dp(8),0,dp(8),0);box.addView(dd);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(12);root.addView(box,lp);}
    void newsCard(Bitmap bmp,String title,String url){
        LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(round(Color.WHITE,16));box.setPadding(dp(8),dp(8),dp(8),dp(12));
        box.setOnClickListener(v->open(url));
        if(bmp!=null){ImageView iv=new ImageView(this);iv.setImageBitmap(bmp);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            box.addView(iv,new LinearLayout.LayoutParams(-1,dp(200)));}
        TextView tt=new TextView(this);tt.setText(title);tt.setTextSize(17);tt.setTypeface(null,Typeface.BOLD);
        tt.setTextColor(Color.rgb(20,40,50));tt.setPadding(dp(8),dp(10),dp(8),dp(2));box.addView(tt);
        TextView dd=new TextView(this);dd.setText("Toque para ler no Diário de Itapoá →");
        dd.setTextSize(13);dd.setTextColor(VERDE);dd.setPadding(dp(8),0,dp(8),0);box.addView(dd);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(12);newsBox.addView(box,lp);}
    static final String CBMSC_PKG="cbm.sc.gov.br.cbmsccidadao";
    void openCbmsc(String tab){
        try{
            Intent launch=getPackageManager().getLaunchIntentForPackage(CBMSC_PKG);
            if(launch!=null){
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(launch);
                if(tab!=null&&!tab.isEmpty())toast("No CBMSC Cidadão, selecione Itapoá e toque em "+tab);
                return;
            }
        }catch(Exception ignored){}
        toast("Instale o CBMSC Cidadão oficial para ver em tempo real");
        open("https://play.google.com/store/apps/details?id="+CBMSC_PKG);
    }
    void open(String u){try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(u)));}catch(Exception e){toast("Não foi possível abrir o link");}}
    void call(String n){startActivity(new Intent(Intent.ACTION_DIAL,Uri.parse("tel:"+n)));}
    void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
    String fetch(String u)throws Exception{HttpURLConnection c=(HttpURLConnection)new URL(u).openConnection();
        c.setConnectTimeout(10000);c.setReadTimeout(15000);c.setRequestProperty("User-Agent","ItapoaViva/4.7 Android");
        BufferedReader r=new BufferedReader(new InputStreamReader(c.getInputStream(),"UTF-8"));
        StringBuilder sb=new StringBuilder();String l;while((l=r.readLine())!=null)sb.append(l).append('\n');r.close();return sb.toString();}
    Bitmap fetchBitmap(String u){try{HttpURLConnection c=(HttpURLConnection)new URL(u).openConnection();
        c.setConnectTimeout(10000);c.setReadTimeout(15000);c.setRequestProperty("User-Agent","ItapoaViva/4.7 Android");
        InputStream in=c.getInputStream();Bitmap bmp=BitmapFactory.decodeStream(in);in.close();return bmp;
        }catch(Exception e){return null;}}
    void loadWeather(){String cached=prefs.getString("weather",null);if(cached!=null)weather.setText(cached+"\n(cache offline)");
        ex.execute(()->{try{String j=fetch("https://api.open-meteo.com/v1/forecast?latitude=-26.123&longitude=-48.614&current=temperature_2m,relative_humidity_2m,apparent_temperature,weather_code,wind_speed_10m&timezone=America%2FSao_Paulo");
            JSONObject cur=new JSONObject(j).getJSONObject("current");
            String s=String.format(Locale.forLanguageTag("pt-BR"),"☀️ Tempo em Itapoá\n%.1f °C  •  sensação %.1f °C\nUmidade %.0f%%  •  vento %.1f km/h",
              cur.getDouble("temperature_2m"),cur.getDouble("apparent_temperature"),cur.getDouble("relative_humidity_2m"),cur.getDouble("wind_speed_10m"));
            prefs.edit().putString("weather",s).apply();runOnUiThread(()->weather.setText(s));markUpdated();
        }catch(Exception e){runOnUiThread(()->{if(cached==null)weather.setText("☀️ Tempo em Itapoá\nSem conexão no momento.");});}});}
    static long newsId(String u){Matcher mm=Pattern.compile("/noticia/(\\d+)").matcher(u);return mm.find()?Long.parseLong(mm.group(1)):0;}
    void loadNews(){
        synchronized(this){if(refreshingNews)return;refreshingNews=true;}
        ex.execute(()->{try{String h=fetch("https://www.diariodeitapoa.com.br/");
            Matcher m=Pattern.compile("href=[\"']([^\"']*/noticia/\\d+[^\"']*)[\"']").matcher(h);
            LinkedHashSet<String> seen=new LinkedHashSet<>();List<String[]> items=new ArrayList<>();
            while(m.find()&&items.size()<40){String u=m.group(1);
                if(u.startsWith("/"))u="https://www.diariodeitapoa.com.br"+u;
                u=u.replace("&amp;","&");
                if(!seen.add(u))continue;
                String slug=u.substring(u.lastIndexOf('/')+1).replace(".html","").replaceAll("[?#].*","").replace('-',' '); if(slug.matches("\\d+")) slug="Matéria do Diário de Itapoá";
                if(slug.length()>0)slug=Character.toUpperCase(slug.charAt(0))+slug.substring(1);
                items.add(new String[]{slug,u});}
            if(items.isEmpty())return;
            // materia nova entra sozinha: mais nova primeiro (maior ID /noticia/<id>/), sem duplicar
            items.sort((a,b)->Long.compare(newsId(b[1]),newsId(a[1])));
            if(items.size()>6)items=new ArrayList<>(items.subList(0,6));
            org.json.JSONArray cache=new org.json.JSONArray();
            for(String[] it:items){org.json.JSONObject o=new org.json.JSONObject();o.put("t",it[0]);o.put("u",it[1]);cache.put(o);}
            prefs.edit().putString("newsCache",cache.toString()).apply();
            List<Object[]> ready=new ArrayList<>();
            for(String[] it:items){
                Bitmap bmp=null;
                try{String page=fetch(it[1]);
                    Matcher og=Pattern.compile("property=[\"']og:image[\"'][^>]*content=[\"']([^\"']+)[\"']").matcher(page);
                    if(!og.find()){og=Pattern.compile("content=[\"']([^\"']+)[\"'][^>]*property=[\"']og:image[\"']").matcher(page);}
                    if(og.find()){String img=og.group(1).replace("&amp;","&");
                        if(img.startsWith("/"))img="https://www.diariodeitapoa.com.br"+img;
                        bmp=fetchBitmap(img);}
                }catch(Exception ignored){}
                ready.add(new Object[]{bmp,it[0],it[1]});
            }
            runOnUiThread(()->{newsBox.removeAllViews();for(Object[] r:ready)newsCard((Bitmap)r[0],(String)r[1],(String)r[2]);});
            markUpdated();
        }catch(Exception e){/* offline: mantem cards/cache atuais, sem duplicar */}
        finally{synchronized(this){refreshingNews=false;}}});}
    static int[] verParts(String v){v=v.replaceAll("[^0-9.]","");String[] a=v.split("\\.");int[] r=new int[Math.max(2,a.length)];for(int i=0;i<a.length;i++)try{r[i]=Integer.parseInt(a[i]);}catch(Exception e){}return r;}
    static boolean newer(String latest,String current){int[] a=verParts(latest),b=verParts(current);for(int i=0;i<Math.max(a.length,b.length);i++){int x=i<a.length?a[i]:0,y=i<b.length?b[i]:0;if(x!=y)return x>y;}return false;}
    void checkUpdate(){ex.execute(()->{try{
        String j=fetch("https://api.github.com/repos/jornaldiariodeitapoa-droid/itapoa-viva/releases/latest");
        JSONObject rel=new JSONObject(j);String tag=rel.optString("tag_name","");
        if(!newer(tag,"4.7")){runOnUiThread(()->{if(updateBox!=null)updateBox.removeAllViews();});return;}
        String apk=null;org.json.JSONArray assets=rel.optJSONArray("assets");
        if(assets!=null)for(int i=0;i<assets.length();i++){JSONObject a=assets.getJSONObject(i);String u=a.optString("browser_download_url","");if(u.endsWith(".apk")){apk=u;break;}}
        final String link=apk!=null?apk:rel.optString("html_url","");
        runOnUiThread(()->{if(updateBox==null)return;updateBox.removeAllViews();
            TextView t=new TextView(this);t.setText("🆕 Nova versão disponível: "+tag+"\nToque para baixar e instalar por cima desta (4.7). O Android vai pedir sua confirmação; nada baixa sem você tocar.");
            t.setTextSize(17);t.setTypeface(null,Typeface.BOLD);t.setTextColor(Color.rgb(20,40,50));
            t.setPadding(dp(16),dp(14),dp(16),dp(14));t.setBackground(round(Color.rgb(255,243,205),16));
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(8);updateBox.addView(t,lp);
            Button btn=new Button(this);btn.setText("⬇️ Baixar e instalar "+tag);btn.setAllCaps(false);btn.setTextSize(17);
            btn.setTextColor(Color.WHITE);btn.setTypeface(null,Typeface.BOLD);btn.setBackground(round(LARANJA,14));
            btn.setPadding(dp(12),dp(12),dp(12),dp(12));btn.setOnClickListener(v->open(link));
            LinearLayout.LayoutParams bl=new LinearLayout.LayoutParams(-1,-2);bl.bottomMargin=dp(10);updateBox.addView(btn,bl);});
    }catch(Exception e){/* sem conexao: sem card, sem travar */}});}
    protected void onResume(){super.onResume();
        refreshHandler.removeCallbacks(autoRefresh);
        refreshHandler.postDelayed(autoRefresh,5*60*1000L);
        if(firstResume){firstResume=false;}
        else if(newsBox!=null&&weather!=null){refreshAll();}}
    protected void onPause(){refreshHandler.removeCallbacks(autoRefresh);super.onPause();}
    void refreshAll(){if(weather==null||newsBox==null)return;loadWeather();loadNews();checkUpdate();}
    void markUpdated(){String hora=new java.text.SimpleDateFormat("HH:mm:ss",Locale.forLanguageTag("pt-BR")).format(new Date());
        prefs.edit().putString("lastUpdate",hora).apply();
        runOnUiThread(()->{if(lastUpdate!=null)lastUpdate.setText("🕒 Última atualização: "+hora+"\nAtualiza sozinho ao voltar ao app e a cada 5 minutos, sem baixar o app de novo.");});}
    void renderCachedNews(){String cached=prefs.getString("newsCache",null);
        String hora=prefs.getString("lastUpdate",null);
        if(hora!=null&&lastUpdate!=null)lastUpdate.setText("🕒 Última atualização: "+hora+" (cache offline)\nAtualiza sozinho ao voltar ao app e a cada 5 minutos, sem baixar o app de novo.");
        if(cached==null){cardIn(newsBox,"Carregando notícias com foto…");return;}
        try{org.json.JSONArray arr=new org.json.JSONArray(cached);
            for(int i=0;i<arr.length();i++){org.json.JSONObject o=arr.getJSONObject(i);newsCard(null,o.getString("t"),o.getString("u"));}
            if(arr.length()==0)cardIn(newsBox,"Carregando notícias com foto…");
        }catch(Exception e){cardIn(newsBox,"Carregando notícias com foto…");}}
    void location(){if(checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED){
            requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION},1);return;}
        LocationManager lm=(LocationManager)getSystemService(LOCATION_SERVICE);Location best=null;
        for(String p:lm.getProviders(true)){try{Location l=lm.getLastKnownLocation(p);
            if(l!=null&&(best==null||l.getTime()>best.getTime()))best=l;}catch(Exception ignored){}}
        if(best!=null)status.setText(String.format(Locale.US,"📍 Você está em:\n%.7f, %.7f",best.getLatitude(),best.getLongitude()));
        else status.setText("Localização ainda não disponível. Ative o GPS e tente de novo.");}
    public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);
        if(r==1&&g.length>0&&g[0]==PackageManager.PERMISSION_GRANTED)location();}
}
