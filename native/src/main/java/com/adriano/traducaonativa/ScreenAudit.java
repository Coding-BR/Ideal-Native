package com.adriano.traducaonativa;

import android.view.*;
import android.widget.*;
import android.os.Bundle;
import android.text.Spanned;
import java.util.*;

final class ScreenAudit {
    static final WeakHashMap<TextView,String> applied = new WeakHashMap<>();
    static final WeakHashMap<TextView,String> failed = new WeakHashMap<>();
    static final WeakHashMap<TextView,String> pending = new WeakHashMap<>();
    private final View root;
    private final String screen;
    private final android.graphics.Rect rect = new android.graphics.Rect();
    private int[] counts, last;
    private boolean queued;

    ScreenAudit(View root, String screen) {
        this.root = root;
        this.screen = screen;
    }

    void request() {
        if (queued) return;
        queued = true;
        root.postDelayed(() -> {
            queued = false;
            if (!root.isAttachedToWindow() || !root.hasWindowFocus()) return;
            counts = new int[13];
            visit(root);
            if (Arrays.equals(counts,last)) return;
            int[] snapshot = last = counts;
            android.content.ContentResolver resolver = root.getContext().getApplicationContext().getContentResolver();
            String name = screen;
            Feed.worker.execute(() -> {
                Bundle b = new Bundle();
                b.putIntArray("counts",snapshot);
                try {
                    resolver.call(android.net.Uri.parse("content://com.adriano.traducaonativa.localtranslate"),"audit",name,b);
                } catch (RuntimeException ignored) {}
            });
        },300);
    }

    private void visit(View view) {
        if (view == null || !view.getGlobalVisibleRect(rect) || view.getVisibility()!=View.VISIBLE) return;
        try {
            if (view instanceof TextView) {
                TextView t = (TextView)view;
                if (t instanceof EditText || t.onCheckIsTextEditor() ||
                    t.getTransformationMethod() instanceof android.text.method.PasswordTransformationMethod) {
                    counts[0]++;
                    return;
                }
                CharSequence text=t.getText();
                if (text==null || text.length()==0) return;
                String value=text.toString();
                boolean han=value.codePoints().anyMatch(c->c>=0x3400 && c<=0x9fff);
                if (han) {
                    if (InterfaceContext.preserve(t) || ProtectedText.model(value) || value.length()<2 || value.length()>12000 || ProtectedText.onlyProtectedHan(value)) {
                        counts[9]++;
                        return;
                    }
                    counts[text instanceof Spanned ? 2 : 1]++;
                    Feed.inspect(t);
                    if(value.equals(failed.get(t))) counts[10]++;
                    if(value.equals(pending.get(t))) counts[11]++;
                } else if(value.equals(applied.get(t))) counts[3]++;
                else counts[4]++;
                android.text.Layout layout=t.getLayout();
                if(layout!=null && layout.getLineCount()>0 && layout.getEllipsisCount(layout.getLineCount()-1)>0) counts[5]++;
            } else if (view instanceof android.webkit.WebView) { counts[6]++; WebText.observe((android.webkit.WebView)view); }
            else if (view.getClass().getName().equals("androidx.compose.ui.platform.AndroidComposeView")) counts[7]++;
            else if (view instanceof ImageView) counts[8]++;
            if(view instanceof ViewGroup){
                ViewGroup g=(ViewGroup)view;
                for(int i=0;i<g.getChildCount();i++)visit(g.getChildAt(i));
            }
        } catch(RuntimeException ignored) {counts[12]++;}
    }
}
