package com.adriano.traducaonativa;

import android.app.Activity;
import android.content.Context;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/** Experimental, local-dictionary-only adapter for unstyled Compose BasicText. */
final class ComposeAdapter {
    private static final String BASIC_TEXT = "androidx.compose.foundation.text.BasicTextKt";
    private final NativeModule module;
    private final Map<String, String> dictionary;
    private final boolean localModel, generic;
    private final Map<String, String> cache = Collections.synchronizedMap(
            new LinkedHashMap<String, String>(256, 0.75f, true) {
                @Override protected boolean removeEldestEntry(Map.Entry<String, String> e) { return size() > 512; }
            });
    private final Set<String> pending = new HashSet<>();
    private final ThreadPoolExecutor worker = new ThreadPoolExecutor(1, 1, 30, TimeUnit.SECONDS,
            new ArrayBlockingQueue<>(32), r -> new Thread(r, "TextoNativo-Local"));
    private final Handler main = new Handler(Looper.getMainLooper());
    private final AtomicBoolean refreshPending = new AtomicBoolean(false);
    private final AtomicBoolean reportedRequest = new AtomicBoolean(false);
    private volatile Context context;
    private volatile Object state;
    private volatile Method stateGet, stateSet;
    private final Set<Class<?>> installed = new HashSet<>();
    private final AtomicBoolean translated = new AtomicBoolean(false);
    private final AtomicBoolean reportedMissing = new AtomicBoolean(false);

    ComposeAdapter(NativeModule module, Map<String, String> dictionary, boolean localModel, boolean generic) {
        this.module = module;
        this.dictionary = dictionary;
        this.localModel = localModel; this.generic=generic;
    }

    void install(ClassLoader loader) {
        if (loader == null) return;
        try {
            Class<?> type = Class.forName(BASIC_TEXT, false, loader);
            if (localModel) prepareState(loader);
            synchronized (installed) {
                if (!installed.add(type)) return;
                int count = 0;
                for (Method method : type.getDeclaredMethods()) {
                    Class<?>[] args = method.getParameterTypes();
                    if (!Modifier.isStatic(method.getModifiers()) || !method.getName().startsWith("BasicText")
                            || args.length < 2) continue;
                    boolean composer = false;
                    for (Class<?> arg : args) {
                        if (arg.getName().equals("androidx.compose.runtime.Composer")) composer = true;
                    }
                    if (!composer || !(args[0] == String.class
                            || args[0].getName().equals("androidx.compose.ui.text.AnnotatedString"))) continue;
                    try {
                        module.hook(method).intercept(chain -> {
                            Object replacement = replace(chain.getArg(0));
                            if (replacement == null) return chain.proceed();
                            Object[] argsCopy = chain.getArgs().toArray();
                            argsCopy[0] = replacement;
                            return chain.proceed(argsCopy);
                        });
                        count++;
                    } catch (Throwable ignored) { }
                }
                Log.i("TextoNativo", "Métodos Compose encontrados para tradução: " + count);
            }
        } catch (ClassNotFoundException ignored) {
            // Some apps use another class loader. Try again when a Compose view appears.
        } catch (Throwable error) {
            Log.w("TextoNativo", "Não foi possível preparar o adaptador Compose.", error);
        }
    }

    private Object replace(Object value) {
        try {
            if (!(value instanceof CharSequence)) return null;
            String original = value.toString();
            String result = dictionary.get(original);
            if (result == null && localModel && !generic) result=UiPhrases.translate(original);
            if (result == null && original.matches("当前夜间时间为 *[0-9: ~～]+"))
                result = "Horário atual " + original.substring("当前夜间时间为".length()).trim();
            if (!(value instanceof String)) {
                Class<?> type = value.getClass();
                if (!type.getName().equals("androidx.compose.ui.text.AnnotatedString")) return null;
                for (String name : new String[]{"annotations", "spanStyles", "paragraphStyles"}) {
                    Field field = type.getDeclaredField(name);
                    field.setAccessible(true);
                    Object ranges = field.get(value);
                    if (ranges != null && (!(ranges instanceof List) || !((List<?>) ranges).isEmpty())) return null;
                }
            }
            if (result == null && localModel && (generic ? TranslationPolicy.eligible(original) : LocalTextPolicy.canTranslate(original))) {
                // Reading this Compose state registers the current composition for a refresh.
                if (state == null || stateGet == null) return null;
                stateGet.invoke(state);
                result = cache.get(original);
                if (result == null) {
                    request(original);
                    return null;
                }
            }
            if (result == null || result.isEmpty() || result.equals(original)) return null;
            Object replacement;
            if (value instanceof String) {
                replacement = result;
            } else {
                Class<?> type = value.getClass();
                if (!type.getName().equals("androidx.compose.ui.text.AnnotatedString")) return null;
                // Do not remove links, spans, or other annotations.
                try {
                    Constructor<?> constructor = type.getConstructor(String.class, List.class, List.class);
                    replacement = constructor.newInstance(result, Collections.emptyList(), Collections.emptyList());
                } catch (NoSuchMethodException e) {
                    Constructor<?> constructor = type.getConstructor(String.class, List.class);
                    replacement = constructor.newInstance(result, Collections.emptyList());
                }
            }
            if (translated.compareAndSet(false, true)) Log.i("TextoNativo", "Tradução Compose aplicada.");
            return replacement;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private void prepareState(ClassLoader loader) {
        if (state != null) return;
        synchronized (this) {
            if (state != null) return;
            try {
                Class<?> factory = Class.forName("androidx.compose.runtime.SnapshotIntStateKt", false, loader);
                Class<?> mutable = Class.forName("androidx.compose.runtime.MutableIntState", false, loader);
                Object newState = factory.getMethod("mutableIntStateOf", int.class).invoke(null, 0);
                stateGet = mutable.getMethod("getIntValue");
                stateSet = mutable.getMethod("setIntValue", int.class);
                state = newState;
                Log.w("TextoNativo", "Estado Compose preparado.");
            } catch (Throwable error) {
                Log.w("TextoNativo", "Estado Compose local indisponível.", error);
            }
        }
    }

    private void request(String original) {
        Context app = context;
        if (app == null) return;
        synchronized (pending) {
            if (!pending.add(original)) return;
        }
        try {
            worker.execute(() -> {
                String translated = "";
                try {
                    Bundle input = new Bundle();
                    input.putString("text", original); input.putBoolean("compose",true);
                    Bundle response = app.getContentResolver().call(
                            android.net.Uri.parse("content://com.adriano.traducaonativa.localtranslate"), "translate", null, input);
                    if (response != null && response.getString("text") != null) {
                        translated = response.getString("text");
                    }
                } catch (Throwable error) {
                    if (reportedRequest.compareAndSet(false, true)) {
                        Log.w("TextoNativo", "Falha na tradução local via IPC: " + error.getClass().getSimpleName());
                    }
                }
                if (!translated.isEmpty() && reportedRequest.compareAndSet(false, true)) {
                    Log.w("TextoNativo", "Tradução local recebida.");
                }
                cache.put(original, translated);
                synchronized (pending) { pending.remove(original); }
                if (!translated.isEmpty()) refreshComposition();
            });
        } catch (RuntimeException rejected) {
            synchronized (pending) { pending.remove(original); }
        }
    }

    private void refreshComposition() {
        if (!refreshPending.compareAndSet(false, true)) return;
        main.postDelayed(() -> {
            refreshPending.set(false);
            try {
                Object current = state;
                if (current != null && stateGet != null && stateSet != null) {
                    int value = (Integer) stateGet.invoke(current);
                    stateSet.invoke(current, value + 1);
                }
            } catch (Throwable ignored) { }
        }, 250);
    }

    void watchContentViews() {
        for (Class<?>[] signature : new Class<?>[][] {
                {View.class}, {int.class}, {View.class, ViewGroup.LayoutParams.class}}) {
            try {
                Method method = Activity.class.getDeclaredMethod("setContentView", signature);
                module.hook(method).intercept(chain -> {
                    Object result = chain.proceed();
                    if (chain.getThisObject() instanceof Activity) scan((Activity) chain.getThisObject());
                    return result;
                });
            } catch (Throwable ignored) { }
        }
        try {
            Method method = Activity.class.getDeclaredMethod("onPostResume");
            module.hook(method).intercept(chain -> {
                Object result = chain.proceed();
                if (chain.getThisObject() instanceof Activity) scan((Activity) chain.getThisObject());
                return result;
            });
        } catch (Throwable ignored) { }
    }

    private void scan(Activity activity) {
        try {
            context = activity.getApplicationContext();
            if (activity.getWindow() == null) return;
            View root = activity.getWindow().getDecorView();
            scanView(root, 0, new int[]{0});
        } catch (Throwable ignored) { }
    }

    private void scanView(View view, int depth, int[] seen) {
        if (view == null || depth > 50 || ++seen[0] > 1500) return;
        String name = view.getClass().getName();
        if (name.equals("androidx.compose.ui.platform.ComposeView")
                || name.equals("androidx.compose.ui.platform.AndroidComposeView")) {
            install(view.getClass().getClassLoader());
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) scanView(group.getChildAt(i), depth + 1, seen);
        }
    }
}
