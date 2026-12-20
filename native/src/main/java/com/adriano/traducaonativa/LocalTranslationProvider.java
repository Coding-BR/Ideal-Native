package com.adriano.traducaonativa;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.net.Uri;
import android.os.Binder;
import android.os.Bundle;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.ScheduledFuture;
import com.google.mlkit.nl.translate.Translation;
import com.google.mlkit.nl.translate.Translator;
import com.google.mlkit.nl.translate.TranslatorOptions;
import com.google.mlkit.nl.translate.TranslateLanguage;
import java.util.Arrays;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import android.util.Log;

/** Local IPC for the optional Chinese-to-Portuguese model. No text leaves the device. */
public final class LocalTranslationProvider extends ContentProvider {
    static final String AUTHORITY = "com.adriano.traducaonativa.localtranslate";
    static final Uri URI = Uri.parse("content://" + AUTHORITY);
    static final String PREFS = "local_model";
    private final Semaphore slots = new Semaphore(2);
    private final AtomicBoolean reported = new AtomicBoolean(false);
    private final java.util.Map<String,Translator> translators=new java.util.HashMap<>();
    private final java.util.Set<String> readyPairs=new java.util.HashSet<>();
    private com.google.mlkit.nl.languageid.LanguageIdentifier identifier;
    private synchronized com.google.mlkit.nl.languageid.LanguageIdentifier detector(){
        if(identifier==null)identifier=com.google.mlkit.nl.languageid.LanguageIdentification.getClient();
        return identifier;
    }
    static Translator client(String from,String to){
        return Translation.getClient(new TranslatorOptions.Builder().setSourceLanguage(from).setTargetLanguage(to).build());
    }
    static com.google.mlkit.common.model.DownloadConditions wifi(){
        return new com.google.mlkit.common.model.DownloadConditions.Builder().requireWifi().build();
    }

    static Translator newTranslator() {
        return Translation.getClient(new TranslatorOptions.Builder()
                .setSourceLanguage(TranslateLanguage.CHINESE)
                .setTargetLanguage(TranslateLanguage.PORTUGUESE).build());
    }

    static SharedPreferences settings(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    @Override public boolean onCreate() { cleanup.setRemoveOnCancelPolicy(true); return true; }

    // Keep the model warm during scroll bursts. A timeout in the IPC caller
    // does not imply ML Kit has finished using the translator.
    private final ScheduledThreadPoolExecutor cleanup = new ScheduledThreadPoolExecutor(1,
            r -> new Thread(r,"TextoNativo-Modelo"));
    private ScheduledFuture<?> idle;
    private int active;
    private long generation;
    private boolean firstSuccess;

    private synchronized Task<String> start(String text,String from,String to) {
        String pair=from+"-"+to;
        Translator translator=translators.get(pair);
        if (translator == null) {
            translator=client(from,to);
            translators.put(pair,translator);
            firstSuccess = true;
        }
        if (idle != null) idle.cancel(false);
        generation++;
        active++;
        try {
            Translator model=translator;
            Task<String> task;
            if(readyPairs.contains(pair))task=model.translate(text);
            else task=model.downloadModelIfNeeded(wifi()).onSuccessTask(Runnable::run,unused->{
                synchronized(LocalTranslationProvider.this){readyPairs.add(pair);}
                return model.translate(text);
            });
            task.addOnCompleteListener(Runnable::run, done -> finished(done.isSuccessful()));
            return task;
        } catch (RuntimeException e) {
            finished(false);
            throw e;
        }
    }

    private synchronized void finished(boolean success) {
        if (success && firstSuccess) {
            firstSuccess = false;
            settings(getContext()).edit().putLong("lastTranslation",System.currentTimeMillis()).apply();
        }
        if (--active == 0) {
            long ticket = generation;
            idle = cleanup.schedule(() -> release(ticket), 45, TimeUnit.SECONDS);
        }
    }

    private synchronized void release(long ticket) {
        if (active != 0 || translators.isEmpty() || ticket != generation) return;
        for(Translator model:translators.values())model.close();
        translators.clear();
        readyPairs.clear();
        idle = null;
        settings(getContext()).edit().putLong("lastRelease",System.currentTimeMillis()).apply();
    }

    @Override public Bundle call(String method, String arg, Bundle extras) {
        Bundle result = new Bundle();
        Context context = getContext();
        if (context == null || (!"translate".equals(method) && !"audit".equals(method)) || extras == null) return result;
        SharedPreferences prefs = settings(context);
        String allowed=getCallingPackage();
        if(allowed==null)return result;
        boolean profile=prefs.contains(Profiles.key(allowed));
        boolean enabled=profile ? prefs.getBoolean(Profiles.key(allowed),false) :
            allowed.equals(prefs.getString("package","")) && prefs.getBoolean("enabled",false) && prefs.getBoolean("ready",false);
        String[] packages = context.getPackageManager().getPackagesForUid(Binder.getCallingUid());
        if (!enabled
                || allowed.isEmpty() || packages == null || !Arrays.asList(packages).contains(allowed)
                || !allowed.equals(getCallingPackage())) {
            if (reported.compareAndSet(false, true)) Log.w("TextoNativo", "Solicitação local não autorizada.");
            return result;
        }
        if ("audit".equals(method)) {
            int[] counts = extras.getIntArray("counts");
            if (counts != null && counts.length == 13 && arg != null && arg.matches("[A-Za-z0-9_$]{1,100}")) {
                context.getSharedPreferences("screen_audit_v2",0).edit()
                    .putString(arg, Arrays.toString(counts)).apply();
            }
            return result;
        }
        String text = extras.getString("text");
        if(profile) prefs.edit().putBoolean("received."+allowed,true).apply();
        String from=profile?Profiles.source(prefs,allowed):"zh";
        String to=profile?Profiles.target(prefs,allowed):"pt";
        boolean cool=Profiles.cool(allowed,from,to);
        if(!(cool?LocalTextPolicy.canTranslate(text):TranslationPolicy.eligible(text)) || !slots.tryAcquire()) return result;
        try {
            if(from.equals("auto")){
                String code=Tasks.await(detector().identifyLanguage(text),3,TimeUnit.SECONDS);
                from=TranslateLanguage.fromLanguageTag(code);
                if(from==null||from.equals(to))return result;
                String key=Profiles.key(allowed)+":detected";
                String detected=prefs.getString(key,"");
                if(detected.isEmpty()){
                    if(text.codePointCount(0,text.length())<4)return result;
                    prefs.edit().putString(key,from).apply();
                } else if(!detected.equals(from))return result;
            }
            if(from.equals(to))return result;
            String kind = extras.getBoolean("compose",false) ? "Compose" :
                    extras.getBoolean("button",false) ? "Button" : "TextView";
            String version = null;
            LabelStore store = LabelStore.get(context);
            if (cool && LabelStore.accepts(text)) {
                try {
                    version = Long.toString(context.getPackageManager().getPackageInfo(allowed,0).getLongVersionCode());
                    String hit = store.lookup(allowed,version,kind,text);
                    if (hit != null) {
                        prefs.edit().putLong("lastCacheHit",System.currentTimeMillis()).apply();
                        result.putString("text",BrazilianPortuguese.normalize(hit));
                        return result;
                    }
                } catch (Exception ignored) { version = null; }
            }
            String translated = Tasks.await(start(text,from,to), 12, TimeUnit.SECONDS);
            if(to.equals("pt"))translated=BrazilianPortuguese.normalize(translated);
            if (version != null) {
                try { store.put(allowed,version,kind,text,translated,false); } catch (RuntimeException ignored) {}
            }
            if (translated != null && translated.length() <= 1000) result.putString("text", translated);
        } catch (Exception error) {
            if (profile) prefs.edit().putString("failure."+allowed,error.getClass().getSimpleName()).apply();
            if (reported.compareAndSet(false, true)) {
                Log.w("TextoNativo", "Falha no modelo local: " + error.getClass().getSimpleName());
            }
            // Keep the original text on any local model failure.
        } finally {
            slots.release();
        }
        return result;
    }

    @Override public Cursor query(Uri uri, String[] projection, String selection, String[] args, String sort) { return null; }
    @Override public String getType(Uri uri) { return null; }
    @Override public Uri insert(Uri uri, ContentValues values) { throw new UnsupportedOperationException(); }
    @Override public int delete(Uri uri, String selection, String[] args) { throw new UnsupportedOperationException(); }
    @Override public int update(Uri uri, ContentValues values, String selection, String[] args) { throw new UnsupportedOperationException(); }
}
