package com.adriano.traducaonativa;

import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.text.*;
import android.view.*;
import android.widget.*;
import com.google.mlkit.nl.translate.*;
import io.github.libxposed.service.XposedService;
import java.util.*;
import java.util.concurrent.Executors;

public final class Dashboard extends Activity {
    private final Handler main=new Handler(Looper.getMainLooper());
    private final java.util.concurrent.ExecutorService worker=Executors.newSingleThreadExecutor();
    private LinearLayout page;
    private SharedPreferences prefs;
    private int tries;
    private Locale locale;
    private static final int INK=0xff182734, ACCENT=0xff00685d, MUTED=0xff465e6b;
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private LinearLayout column(int pad){
        LinearLayout l=new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(pad),dp(pad),dp(pad),dp(pad));
        return l;
    }
    private TextView text(LinearLayout l,String s,int size,int color,boolean bold){
        TextView t=new TextView(this);
        t.setText(s); t.setTextColor(color);t.setTextSize(size);
        if(bold)t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setPadding(0,dp(5),0,dp(5));l.addView(t);return t;
    }
    private void style(View v,int color){
        GradientDrawable bg=new GradientDrawable();
        bg.setColor(color);bg.setCornerRadius(dp(16));v.setBackground(bg);
        LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(-1,-2);
        params.setMargins(0,dp(6),0,dp(6));v.setLayoutParams(params);
    }
    private Button button(LinearLayout l,String label,boolean primary,View.OnClickListener action){
        Button b=new Button(this);
        b.setText(label); b.setAllCaps(false);b.setTextSize(16);b.setMinHeight(dp(52));
        b.setTextColor(primary?Color.WHITE:ACCENT);b.setOnClickListener(action);
        l.addView(b);style(b,primary?ACCENT:0xffe0f1ed);b.setElevation(0);return b;
    }
    @Override protected void onCreate(Bundle state){
        super.onCreate(state);
        locale=getResources().getConfiguration().getLocales().get(0);
        ScrollView scroll=new ScrollView(this);
        scroll.setBackgroundColor(0xfff4f7fa);
        scroll.setOnApplyWindowInsetsListener((v,in)->{
            Insets i=in.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
            v.setPadding(i.left,i.top,i.right,i.bottom);return in;
        });
        page=column(20);scroll.addView(page);setContentView(scroll);
        getWindow().getDecorView().getWindowInsetsController().setSystemBarsAppearance(
            WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS|WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS,
            WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS|WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS);
    }
    @Override protected void onResume(){super.onResume();tries=0;draw();}
    @Override protected void onDestroy(){main.removeCallbacksAndMessages(null);worker.shutdown();super.onDestroy();}
    private void toast(int id){Toast.makeText(this,id,Toast.LENGTH_LONG).show();}
    private String language(String tag){
        if(tag.equals("auto"))return getString(R.string.automatic);
        String s=Locale.forLanguageTag(tag).getDisplayLanguage(locale);
        return s.isEmpty()?tag:s.substring(0,1).toUpperCase(locale)+s.substring(1);
    }
    private String title(String pkg){
        if(pkg.equals(Profiles.COOL))return "Coolapk";
        try{return getPackageManager().getApplicationLabel(getPackageManager().getApplicationInfo(pkg,0)).toString();}
        catch(Exception ignored){return pkg;}
    }
    private void draw(){
        if(isFinishing()||isDestroyed())return;
        page.removeAllViews();
        text(page,getString(R.string.app_name),30,INK,true);
        text(page,getString(R.string.info),14,MUTED,false);
        text(page,getString(R.string.apps),21,INK,true);
        XposedService svc=NativeApp.service;
        try{
            if(svc==null)throw new IllegalStateException();
            prefs=svc.getRemotePreferences("settings");
            if(prefs.contains(Profiles.key(Profiles.DEMO))){
                try {getPackageManager().getApplicationInfo(Profiles.DEMO,0);}
                catch(PackageManager.NameNotFoundException removed){
                    String k=Profiles.key(Profiles.DEMO);
                    prefs.edit().remove(k).remove(k+":src").remove(k+":dst").commit();
                    LocalTranslationProvider.settings(this).edit().remove(k).remove(k+":src").remove(k+":dst")
                        .remove(k+":detected").remove("received."+Profiles.DEMO).remove("failure."+Profiles.DEMO).apply();
                }
            }
            String last=prefs.getString("package","");
            Set<String> packages=new TreeSet<>();
            if(!last.isEmpty())packages.add(last);
            for(String k:prefs.getAll().keySet())if(k.startsWith("profile.")&&!k.contains(":"))packages.add(k.substring(8));
            List<String> granted=svc.getScope();
            for(String pkg:packages){
                boolean active=prefs.getBoolean(Profiles.key(pkg),pkg.equals(last)&&prefs.getBoolean("enabled",false));
                String from=Profiles.source(prefs,pkg),to=Profiles.target(prefs,pkg);
                LinearLayout row=column(15);page.addView(row);style(row,Color.WHITE);
                text(row,title(pkg),18,INK,true);
                text(row,language(from)+" → "+language(to),15,MUTED,false);
                if(active && prefs.contains(Profiles.key(pkg))) grantUriPermission(pkg,android.net.Uri.parse("content://com.adriano.traducaonativa.localtranslate/translate"),Intent.FLAG_GRANT_READ_URI_PERMISSION);
                boolean ok=active&&granted.contains(pkg);
                text(row,getString(!active?R.string.off:ok?R.string.active:R.string.pending),14,ok?ACCENT:0xff855316,true);
                row.setOnClickListener(v->configure(pkg,active));
            }
            if(packages.isEmpty())text(page,getString(R.string.empty),15,MUTED,false);
            button(page,getString(R.string.add),true,v->pick());
        }catch(RuntimeException e){
            text(page,getString(tries<10?R.string.loading:R.string.unavailable),15,MUTED,false);
            if(tries++<10)main.postDelayed(this::draw,400);
        }
        text(page,getString(R.string.hint),14,MUTED,false);
        button(page,getString(R.string.interface_label),false,v->languages());
        button(page,getString(R.string.advanced),false,v->startActivity(new Intent(this,SettingsActivity.class)));
    }
    private void languages(){
        String[] tags={"","pt-BR","en","es"};
        String[] labels={getString(R.string.system_lang),"Português (Brasil)","English","Español"};
        new AlertDialog.Builder(this).setTitle(R.string.interface_label).setItems(labels,(d,i)->{
            if(Build.VERSION.SDK_INT>=33)getSystemService(LocaleManager.class).setApplicationLocales(LocaleList.forLanguageTags(tags[i]));
            else {getSharedPreferences("ui",0).edit().putString("lang",tags[i]).apply();recreate();}
        }).show();
    }
    @Override protected void attachBaseContext(Context context){
        String tag=context.getSharedPreferences("ui",0).getString("lang","");
        if(Build.VERSION.SDK_INT<33 && !tag.isEmpty()){
            android.content.res.Configuration c=new android.content.res.Configuration(context.getResources().getConfiguration());
            c.setLocale(Locale.forLanguageTag(tag));context=context.createConfigurationContext(c);
        }
        super.attachBaseContext(context);
    }
    private void pick(){
        LinearLayout box=column(12);
        EditText search=new EditText(this);search.setHint(R.string.search);search.setSingleLine();box.addView(search);
        ListView list=new ListView(this);box.addView(list,new LinearLayout.LayoutParams(-1,dp(340)));
        AlertDialog dialog=new AlertDialog.Builder(this).setView(box).setNegativeButton(R.string.cancel,null).show();
        worker.execute(()->{
            Map<String,String> items=new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
            for(ResolveInfo app:getPackageManager().queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0)){
                String p=app.activityInfo.packageName;
                if(!p.equals(getPackageName())&&!p.startsWith("com.android.")&&!p.equals("android"))
                    items.put(title(p)+"\n"+p,p);
            }
            main.post(()->{
                if(!dialog.isShowing())return;
                ArrayAdapter<String> adapter=new ArrayAdapter<>(this,android.R.layout.simple_list_item_1,new ArrayList<>(items.keySet()));
                list.setAdapter(adapter);
                list.setOnItemClickListener((parent,v,pos,id)->{
                    String pkg=items.get(adapter.getItem(pos));dialog.dismiss();
                    configure(pkg,prefs.getBoolean(Profiles.key(pkg),false));
                });
                search.addTextChangedListener(new TextWatcher(){
                    public void beforeTextChanged(CharSequence s,int a,int b,int c){}
                    public void afterTextChanged(Editable s){}
                    public void onTextChanged(CharSequence s,int a,int b,int c){
                        String q=s.toString().toLowerCase(Locale.ROOT);
                        adapter.clear();
                        for(String label:items.keySet())if(label.toLowerCase(Locale.ROOT).contains(q))adapter.add(label);
                    }
                });
            });
        });
    }
    private Spinner spinner(LinearLayout l,int label,List<String> tags,String value){
        text(l,getString(label),15,MUTED,true);
        List<String> names=new ArrayList<>();
        for(String tag:tags)names.add(language(tag));
        Spinner s=new Spinner(this,Spinner.MODE_DIALOG);
        s.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,names));
        s.setSelection(Math.max(0,tags.indexOf(value)));
        l.addView(s,new LinearLayout.LayoutParams(-1,dp(55)));return s;
    }
    private void configure(String pkg,boolean enabled){
        List<String> targets=new ArrayList<>(TranslateLanguage.getAllLanguages());
        targets.sort(Comparator.comparing(this::language));
        List<String> sources=new ArrayList<>(targets);sources.add(0,"auto");
        LinearLayout form=column(20);
        text(form,pkg,13,MUTED,false);
        Spinner from=spinner(form,R.string.origin,sources,Profiles.source(prefs,pkg));
        Spinner to=spinner(form,R.string.destination,targets,Profiles.target(prefs,pkg));
        text(form,getString(R.string.detect_hint),14,MUTED,false);
        ScrollView sc=new ScrollView(this);sc.addView(form);
        AlertDialog.Builder builder=new AlertDialog.Builder(this).setTitle(title(pkg)).setView(sc)
            .setNegativeButton(R.string.cancel,null).setPositiveButton(R.string.save,null);
        if(enabled)builder.setNeutralButton(R.string.pause,(d,i)->commit(pkg,Profiles.source(prefs,pkg),Profiles.target(prefs,pkg),false));
        AlertDialog dialog=builder.show();
        dialog.getButton(-1).setOnClickListener(v->{
            String a=sources.get(from.getSelectedItemPosition()),b=targets.get(to.getSelectedItemPosition());
            if(a.equals(b)){toast(R.string.different);return;}
            dialog.dismiss();commit(pkg,a,b,true);
        });
    }
    private void commit(String pkg,String a,String b,boolean enabled){
        try{
            XposedService svc=NativeApp.service;
            if(svc==null)throw new IllegalStateException();
            Profiles.write(this,prefs,pkg,a,b,enabled);
            draw();
            if(enabled&&!svc.getScope().contains(pkg)){
                svc.requestScope(Collections.singletonList(pkg),new XposedService.OnScopeEventListener(){
                    public void onScopeRequestApproved(List<String> apps){main.post(Dashboard.this::draw);}
                    public void onScopeRequestFailed(String why){main.post(()->toast(R.string.pending));}
                });
                toast(R.string.pending);
            }else toast(R.string.reopen);
            if(enabled&&!a.equals("auto")){
                Translator model=LocalTranslationProvider.client(a,b);
                model.downloadModelIfNeeded(LocalTranslationProvider.wifi())
                    .addOnFailureListener(e->toast(R.string.failed)).addOnCompleteListener(t->model.close());
            }
        }catch(RuntimeException e){toast(R.string.failed);}
    }
}
