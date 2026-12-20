package com.adriano.traducaonativa;

import android.webkit.WebView;
import android.os.Bundle;
import android.net.Uri;
import org.json.*;
import java.util.*;

final class WebText {
    private static final WeakHashMap<WebView,WebText> sessions = new WeakHashMap<>();
    private static final String GUARD = """
        if(location.protocol!=='https:' || !/(^|[.])coolapk[.](com|net)$/i.test(location.hostname)
          || !document.body || document.querySelector('form,input,textarea,[contenteditable]'))return [];
        if(/安全条款|用户服务协议|用户协议|使用条款|服务条款/.test(document.title+document.body.innerText.slice(0,100)))return [];
        if(!/酷安隐私政策|酷安帮助中心/.test(document.body.innerText.slice(0,160)))return [];
        """;
    private static final String READ = """
        const walker=document.createTreeWalker(document.body,NodeFilter.SHOW_TEXT);
        let n,items=[],i=0;
        while((n=walker.nextNode()) && ++i<4000 && items.length<10){
          const p=n.parentElement;
          if(!p||p.closest('script,style,pre,code,button,a,select,svg,details,[hidden],[data-tn]')||p.isContentEditable)continue;
          let s=n.data.trim();
          if(s.length<2||s.length>2400||!/[一-鿿]/.test(s)||/https?:|@/.test(s))continue;
          let r=p.getBoundingClientRect();
          if(r.bottom<0||r.top>innerHeight*1.3||!r.height)continue;
          items.push([i,s]);
        }
        return items;
        """;
    private boolean busy;
    private int attempts;
    static void observe(WebView w) {
        if(sessions.containsKey(w))return;
        WebText session=new WebText();
        sessions.put(w,session);
        w.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->session.schedule(w));
        w.getViewTreeObserver().addOnScrollChangedListener(()->session.schedule(w));
        session.schedule(w);
    }
    private void schedule(WebView w){
        if(busy)return;
        busy=true;
        w.postDelayed(()->{
            busy=false;
            if(!w.isAttachedToWindow()||!w.isShown())return;
            try{
                String url=w.getUrl();
                if(url==null||!url.matches("https://([a-zA-Z0-9-]+[.])*coolapk[.](com|net)/.*")||w.getProgress()<100){
                    if(++attempts<12)schedule(w);
                    return;
                }
                busy=true;
                w.evaluateJavascript("(()=>{"+GUARD+READ+"})()",json->{
                    busy=false;
                    if(json==null||json.length()>120000||json.equals("[]")||json.equals("null"))return;
                    busy=true;
                    android.content.ContentResolver resolver=w.getContext().getApplicationContext().getContentResolver();
                    Feed.worker.execute(()->{
                        JSONArray results=new JSONArray();
                        try{
                            JSONArray rows=new JSONArray(json);
                            for(int i=0;i<Math.min(rows.length(),10);i++){
                                JSONArray row=rows.getJSONArray(i);
                                String text=row.getString(1);
                                if(text.length()>2400)continue;
                                StringBuilder output=new StringBuilder();
                                for(int a=0;a<text.length();){
                                    int b=Math.min(a+280,text.length());
                                    if(b<text.length()){
                                        int stop=text.lastIndexOf('。',b-1);
                                        if(stop>a)b=stop+1;
                                        if(Character.isHighSurrogate(text.charAt(b-1)))b--;
                                    }
                                    String part=text.substring(a,b);
                                    String translated=CoolLabels.MAP.get(part);
                                    if(translated==null && LocalTextPolicy.canTranslate(part)){
                                        Bundle in=new Bundle();in.putString("text",part);
                                        Bundle out=resolver.call(Uri.parse("content://com.adriano.traducaonativa.localtranslate"),"translate",null,in);
                                        if(out!=null)translated=out.getString("text");
                                    }
                                    output.append(translated==null?part:translated).append(' ');
                                    a=b;
                                }
                                if(!text.equals(output.toString().trim()))results.put(row.put(output.toString().trim()));
                            }
                        }catch(Exception ignored){}
                        Feed.main.post(()->{
                            busy=false;
                            if(!w.isAttachedToWindow()||!url.equals(w.getUrl())||results.length()==0)return;
                            String script="(()=>{"+GUARD+"const rows="+results+";"+APPLY+"})()";
                            w.evaluateJavascript(script,null);
                        });
                    });
                });
            }catch(RuntimeException e){busy=false;}
        },600);
    }
    private static final String APPLY="""
        const walker=document.createTreeWalker(document.body,NodeFilter.SHOW_TEXT);
        let n,i=0,targets=[];
        while((n=walker.nextNode())&&++i<4000){
          const row=rows.find(x=>x[0]===i);
          if(row && row[1]===n.data.trim() && !n.parentElement.closest('a,button,details,[data-tn]'))targets.push([n,row]);
        }
        for(const [node,row] of targets){
          const box=document.createElement('span');
          box.dataset.tn='1';
          box.lang='pt-BR';
          box.textContent=row[2];
          const toggle=document.createElement('button');
          toggle.type='button';
          toggle.textContent='Tradução automática · Google Translate · Ver original';
          toggle.style.cssText='display:block;font:12px sans-serif;color:inherit;background:transparent;border:0;padding:6px 0;white-space:normal';
          toggle.onclick=()=>{const pt=box.lang==='pt-BR';box.lang=pt?'zh-CN':'pt-BR';box.firstChild.data=pt?row[1]:row[2];toggle.textContent=pt?'Ver tradução automática · Google Translate':'Tradução automática · Google Translate · Ver original';};
          box.appendChild(toggle);
          node.replaceWith(box);
        }
        """;
}
