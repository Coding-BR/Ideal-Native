package com.adriano.traducaonativa;

import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.text.Spanned;
import android.util.Log;
import android.widget.EditText;
import android.widget.TextView;
import io.github.libxposed.api.XposedModule;
import java.lang.ref.WeakReference;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/** Hooks only the selected app's Android TextViews. No overlay is created. */
public final class NativeModule extends XposedModule {
    private static final String TAG = "TextoNativo";
    private static final String SELF = "com.adriano.traducaonativa";
    private static final ThreadLocal<Boolean> APPLYING = ThreadLocal.withInitial(() -> false);
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final ThreadPoolExecutor WORKER = new ThreadPoolExecutor(
            1, 1, 30, TimeUnit.SECONDS, new ArrayBlockingQueue<>(32),
            runnable -> new Thread(runnable, "TextoNativo"), new ThreadPoolExecutor.DiscardPolicy());
    private static final Map<String, String> CACHE = Collections.synchronizedMap(
            new LinkedHashMap<String, String>(256, 0.75f, true) {
                @Override protected boolean removeEldestEntry(Map.Entry<String, String> eldest) {
                    return size() > 256;
                }
            });

    @Override public void onPackageReady(PackageReadyParam param) {
        String name = param.getPackageName();
        if (!param.isFirstPackage() || name.equals(SELF) || name.equals("android")
                || name.startsWith("com.android.")) return;
        try {
            SharedPreferences prefs = getRemotePreferences("settings");
            boolean legacy=name.equals(prefs.getString("package",""));
            boolean profile=prefs.contains(Profiles.key(name));
            if (!prefs.getBoolean(Profiles.key(name),legacy && prefs.getBoolean("enabled",false))) return;
            String source = profile ? Profiles.source(prefs,name) : prefs.getString("source","auto");
            String target = profile ? Profiles.target(prefs,name) : prefs.getString("target","pt");
            if (!TranslationPolicy.language(source,true)||!TranslationPolicy.language(target,false)) return;
            boolean online=legacy && !profile && prefs.getBoolean("online",false);
            boolean local=Profiles.cool(name,source,target) && (profile || prefs.getBoolean("localModel",false));
            boolean generic=profile && !local;
            String pair=source+"-"+target;
            String custom=prefs.getString(Profiles.key(name)+":dict:"+pair,null);
            if(custom==null && legacy && source.split("-")[0].equals(prefs.getString("source","auto").split("-")[0])
                && target.equals(prefs.getString("target","pt")))custom=prefs.getString("dictionary","");
            Map<String,String> dictionary=TranslationPolicy.dictionary(custom);
            if (local) {
                CoolLabels.MAP.forEach(dictionary::putIfAbsent);
                Feed.labels = java.util.Collections.unmodifiableMap(dictionary);
            }
            if (profile || prefs.getBoolean("compose", false)) {
                ComposeAdapter compose = new ComposeAdapter(this,dictionary,local || generic,generic);
                compose.install(param.getClassLoader());
                compose.watchContentViews();
            }
            if (local) hook(android.app.Activity.class.getDeclaredMethod("onPostCreate", android.os.Bundle.class)).intercept(chain -> {
                Object result = chain.proceed();
                try { Feed.watch((android.app.Activity)chain.getThisObject()); } catch(RuntimeException ignored) {}
                return result;
            });
            if (local) hook(android.app.Dialog.class.getDeclaredMethod("show")).intercept(chain -> {
                Object result = chain.proceed();
                android.app.Dialog dialog = (android.app.Dialog)chain.getThisObject();
                if (dialog.getWindow()!=null) Feed.watchRoot(dialog.getWindow().getDecorView(), "Dialog");
                return result;
            });
            if (local) hook(android.webkit.WebView.class.getDeclaredMethod("onAttachedToWindow")).intercept(chain -> {
                Object result=chain.proceed();
                try { WebText.observe((android.webkit.WebView)chain.getThisObject()); } catch(RuntimeException ignored) {}
                return result;
            });
            Method setter = TextView.class.getDeclaredMethod("setText", CharSequence.class, TextView.BufferType.class);
            hook(setter).intercept(chain -> {
                Object object = chain.getThisObject();
                Object value = chain.getArg(0);
                if (APPLYING.get() || !(object instanceof TextView) || !(value instanceof CharSequence)
                        || (!(value instanceof String) && !local)) return chain.proceed();
                TextView view = (TextView) object;
                String text = value.toString();
                if ((local || generic) && (view instanceof EditText || InterfaceContext.preserve(view))) return chain.proceed();
                if (!safeView(view) || (!TranslationPolicy.eligible(text) && !(local && UiPhrases.translate(text)!=null))) return chain.proceed();
                String fixed = dictionary.get(text);
                if (local && fixed==null) fixed=UiPhrases.translate(text);
                if (value instanceof Spanned && ((Spanned)value).getSpans(0,text.length(),Object.class).length > 0)
                    fixed = null;
                if (fixed != null && !fixed.equals(text)) {
                    Object changed=chain.proceed(new Object[]{fixed, chain.getArg(1)});
                    if (local && Looper.myLooper()==Looper.getMainLooper()) ScreenAudit.applied.put(view,fixed);
                    return changed;
                }
                Object result = chain.proceed();
                if ((generic || online) && value instanceof String) schedule(view,text,source,target,generic,text);
                return result;
            });
            // The one-argument overload can be inlined on ART.
            try {
                deoptimize(TextView.class.getDeclaredMethod("setText", CharSequence.class));
            } catch (Throwable ignored) { }
            log(Log.INFO, TAG, "TextView hook ativo no aplicativo selecionado.");
        } catch (Throwable error) {
            log(Log.WARN, TAG, "Não foi possível ativar o hook de TextView.", error);
        }
    }

    private static boolean safeView(TextView view) {
        return !(view instanceof EditText) && view.getInputType() == 0
                && view.getTransformationMethod() == null && !view.isInEditMode();
    }

    private static void schedule(TextView view, String original, String source, String target, boolean local, String full) {
        String key = source + ":" + target + ":" + original;
        WeakReference<TextView> reference = new WeakReference<>(view);
        String cached = CACHE.get(key);
        if (cached != null) {
            postTranslation(reference, full, original, cached);
            return;
        }
        android.content.Context app = view.getContext().getApplicationContext();
        WORKER.execute(() -> {
            try {
                String translation = CACHE.get(key);
                if (translation == null) {
                    if (local) {
                        android.os.Bundle input = new android.os.Bundle();
                        input.putString("text", original);
                        android.os.Bundle response = app.getContentResolver().call(
                                android.net.Uri.parse("content://com.adriano.traducaonativa.localtranslate"),
                                "translate", null, input);
                        translation = response == null ? null : response.getString("text");
                    } else translation = OnlineTranslator.translate(original, source, target);
                    if (translation != null) CACHE.put(key, translation);
                }
                if (translation != null) postTranslation(reference, full, original, translation);
            } catch (Exception ignored) {
                // Leave the original text intact when network access fails.
            }
        });
    }

    private static void postTranslation(WeakReference<TextView> reference, String full, String original, String translated) {
        if (translated.equals(original)) return;
        MAIN.post(() -> {
            TextView view = reference.get();
            if (view == null || !view.isAttachedToWindow() || !safeView(view)
                    || !full.contentEquals(view.getText())) return;
            APPLYING.set(true);
            try {
                int offset = full.indexOf(original);
                android.text.SpannableStringBuilder out = new android.text.SpannableStringBuilder(view.getText());
                for (Object span : out.getSpans(offset,offset+original.length(),Object.class)) {
                    if (!(span instanceof android.text.style.CharacterStyle) || span instanceof android.text.style.ClickableSpan || span instanceof android.text.style.ReplacementSpan || out.getSpanStart(span) != 0 || out.getSpanEnd(span) != full.length()) return;
                }
                out.replace(offset,offset+original.length(),translated);
                view.setText(out);
            } finally {
                APPLYING.remove();
            }
        });
    }
    static void applyFeed(TextView view, CharSequence text) {
        APPLYING.set(true);
        try { view.setText(text); } catch(RuntimeException ignored) {}
        finally { APPLYING.remove(); }
    }
}
