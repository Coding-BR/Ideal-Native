package com.adriano.traducaonativa;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ResolveInfo;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import io.github.libxposed.service.XposedService;
import com.google.mlkit.common.model.DownloadConditions;
import com.google.mlkit.nl.translate.Translator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class SettingsActivity extends Activity {

    private final Handler handler = new Handler(Looper.getMainLooper());
    private LinearLayout page;
    private TextView status, modelStatus;
    private EditText packageName, source, target, dictionary;
    private CheckBox enabled, online, compose, localModel;
    private boolean loaded;
    private XposedService lastService;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        ScrollView scroll = new ScrollView(this);
        page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(20), dp(24), dp(20), dp(32));
        scroll.addView(page);
        setContentView(scroll);

        TextView title = label(getString(R.string.app_name), 30);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        label("Tradução de componentes Android dentro do aplicativo.", 16);
        status = label("Aguardando LSPosed.", 15);
        button("Diagnóstico de telas do Coolapk",v -> showAudit());
        label("Aplicativo de destino", 18);
        packageName = field("Nome do pacote", Profiles.COOL, false);
        button("Escolher aplicativo", v -> chooseApp());
        enabled = new CheckBox(this);
        enabled.setText("Ativar para o aplicativo escolhido");
        enabled.setChecked(true);
        page.addView(enabled);
        button("Carregar exemplo Coolapk", v -> loadCoolapk());
        label("Idiomas", 18);
        source = field("Origem", "auto", false);
        target = field("Destino", "pt", false);
        label("Dicionário local", 18);
        label("Uma tradução exata por linha, no formato original=tradução.", 14);
        dictionary = field("Dicionário", TranslationPolicy.COOLAPK, true);
        button("Importar dicionário", v -> startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT)
                .addCategory(Intent.CATEGORY_OPENABLE).setType("text/plain"),71));
        button("Exportar dicionário", v -> exportDictionary());
        button("Limpar dicionário em edição", v -> new AlertDialog.Builder(this)
                .setMessage("Esvaziar o campo? A mudança só vale após salvar.")
                .setNegativeButton("Cancelar",null).setPositiveButton("Limpar",(dialog,which)->dictionary.setText("")).show());
        button("Limpar cache local", v -> new AlertDialog.Builder(this)
                .setMessage("Excluir traduções em cache? Os dicionários salvos serão mantidos.")
                .setNegativeButton("Cancelar",null).setPositiveButton("Limpar",(dialog,which)->DISK.execute(()->{
                    int n=LabelStore.get(this).clear();
                    runOnUiThread(()->toast("Registros removidos · "+n));
                })).show());
        compose = new CheckBox(this);
        compose.setText("Ativar Compose experimental com o dicionário local");
        page.addView(compose);
        label("Tradução local de textos variáveis", 18);
        label("O ML Kit do Google baixa modelos de idioma. A tradução acontece no dispositivo.", 14);
        localModel = new CheckBox(this);
        localModel.setText("Traduzir chinês para português no Coolapk (Google ML Kit)");
        page.addView(localModel);
        button("Baixar modelos locais chinês e português", v -> downloadModels());
        modelStatus = label(LocalTranslationProvider.settings(this).getBoolean("ready", false)
                ? "Modelos locais prontos." : "Modelos locais ainda não preparados.", 14);
        label("Tradução online", 18);
        online = new CheckBox(this);
        online.setText("Permitir envio de textos ao Google Translate");
        online.setChecked(false);
        page.addView(online);
        label("O texto exibido pode conter informações privadas. A tradução online envia o texto selecionado ao Google.", 14);
        button("Salvar configuração", v -> save(false));
        button("Salvar e solicitar escopo no LSPosed", v -> save(true));

        label("Após alterar a configuração, feche e abra novamente o aplicativo de destino.", 14);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private TextView label(String value, int size) {
        TextView text = new TextView(this);
        text.setText(value);
        text.setTextSize(size);
        text.setPadding(0, dp(7), 0, dp(3));
        page.addView(text);
        return text;
    }

    private EditText field(String hint, String value, boolean multiline) {
        EditText text = new EditText(this);
        text.setHint(hint);
        text.setText(value);
        text.setSingleLine(!multiline);
        if (multiline) {
            text.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
            text.setMinLines(4);
            text.setGravity(android.view.Gravity.TOP);
        }
        page.addView(text);
        return text;
    }

    private void button(String title, View.OnClickListener listener) {
        Button button = new Button(this);
        button.setText(title);
        button.setAllCaps(false);
        button.setOnClickListener(listener);
        page.addView(button);
    }

    @Override protected void onStart() {
        super.onStart();
        handler.post(refresh);
    }

    @Override protected void onStop() {
        handler.removeCallbacks(refresh);
        super.onStop();
    }

    private final Runnable refresh = new Runnable() {
        @Override public void run() {
            XposedService service = NativeApp.service;
            if (service != lastService) {
                lastService = service;
                loaded = false;
            }
            if (service == null) {
                status.setText("LSPosed indisponível. Ative Ideal Native no gerenciador de módulos.");
            } else {
                try {
                    status.setText("Conectado a " + service.getFrameworkName() + " · API " + service.getApiVersion());
                    if (!loaded) {
                        SharedPreferences prefs = service.getRemotePreferences("settings");
                        packageName.setText(prefs.getString("package", Profiles.COOL));
                        source.setText(prefs.getString("source", "auto"));
                        target.setText(prefs.getString("target", "pt"));
                        dictionary.setText(prefs.getString("dictionary", TranslationPolicy.COOLAPK));
                        enabled.setChecked(prefs.getBoolean("enabled", true));
                        online.setChecked(prefs.getBoolean("online", false));
                        compose.setChecked(prefs.getBoolean("compose", false));
                        localModel.setChecked(prefs.getBoolean("localModel", false));
                        String selected=value(packageName);
                        if(prefs.contains(Profiles.key(selected))){
                            String src=Profiles.source(prefs,selected),dst=Profiles.target(prefs,selected);
                            source.setText(src);target.setText(dst);
                            enabled.setChecked(prefs.getBoolean(Profiles.key(selected),false));
                            String old=sourceFor(prefs,selected,src,dst);
                            dictionary.setText(prefs.getString(Profiles.key(selected)+":dict:"+src+"-"+dst,old));
                        }
                        loaded = true;
                    }
                } catch (RuntimeException e) {
                    status.setText("O framework não disponibilizou preferências remotas.");
                }
            }
            handler.postDelayed(this, 1500);
        }
    };

    private String sourceFor(SharedPreferences p,String pkg,String src,String dst){
        if(pkg.equals(p.getString("package","")) && src.equals(p.getString("source","").split("-")[0])
            && dst.equals(p.getString("target","")))return p.getString("dictionary","");
        return "";
    }

    private String value(EditText field) {
        return field.getText().toString().trim();
    }

    private void loadCoolapk() {
        packageName.setText("com.coolapk.market");
        source.setText("zh-CN");
        target.setText("pt");
        dictionary.setText(TranslationPolicy.COOLAPK);
        enabled.setChecked(true);
        compose.setChecked(true);
        online.setChecked(false);
        localModel.setChecked(LocalTranslationProvider.settings(this).getBoolean("ready", false));
        toast("Exemplo carregado. Salve e solicite o escopo.");
    }

    private void downloadModels() {
        new AlertDialog.Builder(this).setTitle("Baixar modelos locais")
                .setMessage("O ML Kit pode baixar cerca de 60 MB por Wi-Fi. A tradução é feita no dispositivo.")
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Baixar", (dialog, which) -> {
                    Translator translator = LocalTranslationProvider.newTranslator();
                    modelStatus.setText("Preparando modelos por Wi-Fi…");
                    toast("Aguardando download por Wi-Fi.");
                    translator.downloadModelIfNeeded(new DownloadConditions.Builder().requireWifi().build())
                            .addOnSuccessListener(unused -> {
                                LocalTranslationProvider.settings(this).edit().putBoolean("ready", true).apply();
                                localModel.setChecked(true);
                                compose.setChecked(true);
                                modelStatus.setText("Modelos locais prontos.");
                                toast("Modelos locais prontos. Salve a configuração.");
                            }).addOnFailureListener(error -> {
                                modelStatus.setText("Falha no download · " + error.getClass().getSimpleName()
                                        + " · " + String.valueOf(error.getMessage()));
                                toast("Falha no download dos modelos locais.");
                            })
                            .addOnCompleteListener(task -> translator.close());
                }).show();
    }

    private void save(boolean requestScope) {
        XposedService service = NativeApp.service;
        if (service == null) {
            toast("Ative o módulo no LSPosed primeiro.");
            return;
        }
        String pkg = value(packageName), from = value(source), to = value(target);
        String entries = value(dictionary);
        if (!validateDictionary(entries)) return;
        if (!pkg.matches("[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z][A-Za-z0-9_]*)+")
                || pkg.equals(getPackageName()) || pkg.equals("android") || pkg.startsWith("com.android.")) {
            toast("Escolha um aplicativo de usuário válido.");
            return;
        }
        if (!TranslationPolicy.language(from, true) || !TranslationPolicy.language(to, false)
                || entries.length() > TranslationPolicy.MAX_DICTIONARY) {
            toast("Confira os idiomas e o tamanho do dicionário.");
            return;
        }
        if (localModel.isChecked() && !LocalTranslationProvider.settings(this).getBoolean("ready", false)) {
            toast("Baixe os modelos locais antes de ativar a tradução local.");
            return;
        }
        try {
            SharedPreferences remote=service.getRemotePreferences("settings");
            String old=remote.getString("package","");
            if(!old.isEmpty() && !old.equals(pkg) && !remote.contains(Profiles.key(old)) && remote.getBoolean("localModel",false)){
                Profiles.write(this,remote,old,remote.getString("source","zh").split("-")[0],remote.getString("target","pt"),remote.getBoolean("enabled",false));
            }
            if(remote.contains(Profiles.key(pkg))){
                String src=from.split("-")[0],dst=to.split("-")[0];
                if(src.equals(dst)||(!src.equals("auto")&&!com.google.mlkit.nl.translate.TranslateLanguage.getAllLanguages().contains(src))||
                    !com.google.mlkit.nl.translate.TranslateLanguage.getAllLanguages().contains(dst)){
                    toast("Confira os idiomas do perfil.");return;
                }
                Profiles.write(this,remote,pkg,src,dst,enabled.isChecked());
                remote.edit().putString(Profiles.key(pkg)+":dict:"+src+"-"+dst,entries).commit();
            }
            boolean saved = remote.edit()
                    .putString("package", pkg).putString("source", from).putString("target", to)
                    .putString("dictionary", entries).putBoolean("enabled", enabled.isChecked())
                    .putBoolean("online", online.isChecked()).putBoolean("compose", compose.isChecked())
                    .putBoolean("localModel", localModel.isChecked()).commit();
            if (!saved) {
                toast("Falha ao salvar a configuração.");
                return;
            }
            LocalTranslationProvider.settings(this).edit()
                    .putString("package", pkg)
                    .putBoolean("enabled", enabled.isChecked() && localModel.isChecked() && compose.isChecked())
                    .commit();
            if (pkg.equals("com.coolapk.market")) syncLabels(pkg,entries);
            toast("Configuração salva.");
            if (requestScope) {
                service.requestScope(Collections.singletonList(pkg), new XposedService.OnScopeEventListener() {
                    @Override public void onScopeRequestApproved(List<String> approved) {
                        runOnUiThread(() -> toast(approved.contains(pkg)
                                ? "Escopo aprovado. Reabra o aplicativo." : "Escopo não aprovado."));
                    }
                    @Override public void onScopeRequestFailed(String message) {
                        runOnUiThread(() -> toast("Solicitação recusada: " + message));
                    }
                });
            }
        } catch (RuntimeException e) {
            toast("Falha na comunicação com LSPosed.");
        }
    }

    private void chooseApp() {
        Intent intent = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> apps = new ArrayList<>(getPackageManager().queryIntentActivities(intent, 0));
        apps.removeIf(a -> a.activityInfo.packageName.equals(getPackageName())
                || a.activityInfo.packageName.equals("android")
                || a.activityInfo.packageName.startsWith("com.android."));
        apps.sort((a, b) -> a.loadLabel(getPackageManager()).toString()
                .compareToIgnoreCase(b.loadLabel(getPackageManager()).toString()));
        String[] labels = new String[apps.size()];
        for (int i = 0; i < apps.size(); i++) {
            ResolveInfo app = apps.get(i);
            labels[i] = app.loadLabel(getPackageManager()) + "\n" + app.activityInfo.packageName;
        }
        new AlertDialog.Builder(this).setTitle("Aplicativo de destino")
                .setItems(labels, (dialog, index) -> packageName.setText(apps.get(index).activityInfo.packageName))
                .setNegativeButton("Cancelar", null).show();
    }

    private void toast(String text) {
        Toast.makeText(this, text, Toast.LENGTH_LONG).show();
    }
    private static final java.util.concurrent.ExecutorService DISK = java.util.concurrent.Executors.newSingleThreadExecutor();
    private String exportText;

    private boolean validateDictionary(String entries) {
        if (entries.length() > TranslationPolicy.MAX_DICTIONARY) {
            toast("O dicionário ultrapassou o limite de 12.000 caracteres.");
            return false;
        }
        int line = TranslationPolicy.invalidLine(entries);
        if (line == 0) return true;
        toast("Confira a linha " + line + ". Use original=tradução e evite repetições.");
        return false;
    }

    private void exportDictionary() {
        exportText = value(dictionary);
        if (exportText.isEmpty()) { toast("Dicionário vazio."); return; }
        if (!validateDictionary(exportText)) return;
        startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                .setType("text/plain").putExtra(Intent.EXTRA_TITLE,"ideal-native.txt"), 72);
    }

    @Override protected void onActivityResult(int code, int result, Intent data) {
        super.onActivityResult(code,result,data);
        if (result!=RESULT_OK || data==null || data.getData()==null || (code!=71 && code!=72)) return;
        android.net.Uri uri=data.getData();
        String snapshot=exportText;
        if(code==72)exportText=null;
        DISK.execute(() -> {
            try {
                if(code==72) {
                    if(snapshot==null)throw new java.io.IOException();
                    try(java.io.OutputStream out=getContentResolver().openOutputStream(uri,"wt")){
                        out.write(snapshot.getBytes(java.nio.charset.StandardCharsets.UTF_8));
                    }
                    runOnUiThread(()->toast("Dicionário exportado."));
                    return;
                }
                StringBuilder buf=new StringBuilder();
                try(java.io.Reader in=new java.io.InputStreamReader(getContentResolver().openInputStream(uri),
                        java.nio.charset.StandardCharsets.UTF_8.newDecoder())){
                    char[] chunk=new char[1024];
                    for(int n;(n=in.read(chunk))!=-1;){
                        if(buf.length()+n>TranslationPolicy.MAX_DICTIONARY)throw new java.io.IOException();
                        buf.append(chunk,0,n);
                    }
                }
                String entries=buf.toString().replace("\r\n","\n").trim();
                if(entries.isEmpty() || TranslationPolicy.invalidLine(entries)!=0)
                    throw new java.io.IOException();
                runOnUiThread(()->{
                    if(isFinishing()||isDestroyed())return;
                    new AlertDialog.Builder(this).setTitle("Substituir o dicionário em edição?")
                        .setMessage("Revise as traduções antes de salvar.")
                        .setNegativeButton("Cancelar",null)
                        .setPositiveButton("Importar",(dialog,which)->dictionary.setText(entries)).show();
                });
            } catch(Exception e){runOnUiThread(()->toast("Confira o arquivo UTF-8 e as linhas original=tradução."));}
        });
    }

    private void syncLabels(String pkg,String entries){
        DISK.execute(()->{
            try {
                String version=Long.toString(getPackageManager().getPackageInfo(pkg,0).getLongVersionCode());
                LabelStore store=LabelStore.get(this);
                android.database.sqlite.SQLiteDatabase db=store.getWritableDatabase();
                db.beginTransaction();
                try {
                    db.delete("labels","pkg=? AND version=? AND manual=1",new String[]{pkg,version});
                    TranslationPolicy.dictionary(entries).forEach((src,dst)->{
                        for(String kind:new String[]{"Compose","Button","TextView"})
                            store.put(pkg,version,kind,src,dst,true);
                    });
                    db.setTransactionSuccessful();
                } finally { db.endTransaction(); }
            } catch(Exception e){runOnUiThread(()->toast("Dicionário salvo. Cache indisponível."));}
        });
    }

    private void showAudit() {
        DISK.execute(() -> {
            StringBuilder report=new StringBuilder("Última amostra por atividade. Uma atividade pode conter várias páginas. Os números de texto cobrem TextView. Compose, WebView e imagens são contados como componentes.\n");
            String[] names={"Campos ignorados","Com chinês simples","Com chinês formatado","Traduzidos sem chinês","Outros sem chinês","Com reticências","WebViews","Raízes Compose","Imagens","Preservados","Falhas de tradução","Em processamento","Erros de inspeção"};
            java.util.Map<String,?> samples=getSharedPreferences("screen_audit_v2",0).getAll();
            for(String name:new java.util.TreeSet<>(samples.keySet())){
                try {
                    org.json.JSONArray counts=new org.json.JSONArray(String.valueOf(samples.get(name)));
                    report.append("\n").append(name).append("\n");
                    for(int i=0;i<names.length;i++)report.append(names[i]).append(" · ").append(counts.getInt(i)).append("\n");
                } catch(org.json.JSONException ignored){}
            }
            if(samples.isEmpty())report.append("\nAbra o Coolapk para coletar uma amostra.");
            runOnUiThread(()->{
                if(!isFinishing()&&!isDestroyed())new AlertDialog.Builder(this).setTitle("Diagnóstico local")
                    .setMessage(report.toString()).setPositiveButton("Fechar",null).show();
            });
        });
    }
}
