package com.adriano.traducaonativa;
import android.text.*;
import android.text.style.*;
import android.widget.*;
import android.os.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.regex.*;
import java.lang.ref.WeakReference;

final class Feed {
 static volatile Map<String,String> labels=CoolLabels.MAP;
 static final Pattern ACTIONS=Pattern.compile("查看更多|展开全文");
 static final WeakHashMap<TextView,String> seen=new WeakHashMap<>();
 static final ExecutorService worker=new ThreadPoolExecutor(2,2,30,TimeUnit.SECONDS,new ArrayBlockingQueue<>(80),new ThreadPoolExecutor.DiscardOldestPolicy());
 static final android.util.LruCache<String,String> cache=new android.util.LruCache<>(600);
 static final Handler main=new Handler(Looper.getMainLooper());
 static void watch(android.app.Activity a){
  watchRoot(a.getWindow().getDecorView(), a.getClass().getSimpleName());
 }
 static final WeakHashMap<android.view.View,Boolean> watching=new WeakHashMap<>();
 static void watchRoot(android.view.View root,String name){
  if(watching.put(root,true)!=null)return;
  ScreenAudit audit=new ScreenAudit(root,name);
  android.view.ViewTreeObserver tree=root.getViewTreeObserver();
  tree.addOnGlobalLayoutListener(audit::request);
  tree.addOnScrollChangedListener(audit::request);
  tree.addOnWindowFocusChangeListener(focused->{if(focused)audit.request();});
  audit.request();
 }
 static void inspect(TextView v){
  if(Looper.myLooper()!=Looper.getMainLooper() || v instanceof EditText || v.getTransformationMethod() instanceof android.text.method.PasswordTransformationMethod || v.onCheckIsTextEditor() || !v.isShown())return;
  CharSequence raw=v.getText();
  if(raw==null || raw.length()<2 || raw.length()>12000)return;
  String full=raw.toString();
  if(ProtectedText.model(full))return;
  if(InterfaceContext.preserve(v))return;
  if(full.equals(seen.put(v,full)) || full.codePoints().noneMatch(c->c>=0x3400 && c<=0x9fff))return;
  BitSet skip=ProtectedText.mask(full);
  List<int[]> ranges=new ArrayList<>();
  if(raw instanceof Spanned){
   Spanned s=(Spanned)raw;
   for(Object o:s.getSpans(0,s.length(),Object.class)){
    if(o instanceof ReplacementSpan || o instanceof ClickableSpan)skip.set(s.getSpanStart(o),s.getSpanEnd(o));
   }
  }
  Matcher actions=ACTIONS.matcher(full);
  while(actions.find()){
   int a=actions.start(),b=actions.end();
   if(b!=full.length() && !full.substring(b).trim().isEmpty())continue;
   if(!skip.get(a) || raw instanceof Spanned && ((Spanned)raw).getSpans(a,b,ClickableSpan.class).length>0){
    ranges.add(new int[]{a,b});
    skip.set(a,b);
   }
  }
  for(int i=0;i<full.length();){
   i=skip.nextClearBit(i);
   if(i>=full.length())break;
   int j=skip.nextSetBit(i);
   if(j<0)j=full.length();
   int end=Math.min(i+280,j);
   if(end<j && Character.isHighSurrogate(full.charAt(end-1)))end--;
   if(LocalTextPolicy.canTranslate(full.substring(i,end)) || UiPhrases.translate(full.substring(i,end))!=null)ranges.add(new int[]{i,end});
   i=end;
  }
  if(ranges.isEmpty())return;
  ranges.sort(Comparator.comparingInt(r->r[0]));
  WeakReference<TextView> ref=new WeakReference<>(v);
  android.content.ContentResolver resolver=v.getContext().getApplicationContext().getContentResolver();
  ScreenAudit.pending.put(v,full);
  ScreenAudit.failed.remove(v);
  boolean button=v instanceof Button;
  worker.execute(()->{
   List<String> results=new ArrayList<>();
   for(int[] r:ranges){
    String src=full.substring(r[0],r[1]);
    String dst=labels.get(src);
    if(dst==null)dst=UiPhrases.translate(src);
    if(dst==null)dst=cache.get(src);
    if(dst==null)try{
     Bundle b=new Bundle();b.putString("text",src);b.putBoolean("button",button);
     Bundle out=resolver.call(android.net.Uri.parse("content://com.adriano.traducaonativa.localtranslate"),"translate",null,b);
     if(out!=null)dst=out.getString("text");
     if(dst!=null)cache.put(src,dst);
    }catch(RuntimeException ignored){}
    results.add(dst);
   }
   main.post(()->{
    TextView view=ref.get();
    if(view!=null && full.equals(ScreenAudit.pending.get(view)))ScreenAudit.pending.remove(view);
    if(view==null || !view.isAttachedToWindow() || !full.contentEquals(view.getText()))return;
    if(results.contains(null)){
     ScreenAudit.failed.put(view,full);
     view.requestLayout();
    }
    SpannableStringBuilder out=new SpannableStringBuilder(view.getText());
    for(int k=ranges.size()-1;k>=0;k--){
     int[] r=ranges.get(k);String dst=results.get(k);
     if(dst==null || dst.isEmpty() || out.getSpans(r[0],r[1],ReplacementSpan.class).length>0)continue;
     ClickableSpan[] links=out.getSpans(r[0],r[1],ClickableSpan.class);
     if(links.length>0){
      if(!ProtectedText.action(full.substring(r[0],r[1])) || links.length!=1 ||
          out.getSpanStart(links[0])!=r[0] || out.getSpanEnd(links[0])!=r[1])continue;
      int flags=out.getSpanFlags(links[0]);
      out.removeSpan(links[0]);
      out.replace(r[0],r[1],dst);
      out.setSpan(links[0],r[0],r[0]+dst.length(),flags);
      continue;
     }
     if(r[0]>0 && skip.get(r[0]-1) && Character.isLetterOrDigit(full.charAt(r[0]-1)) && Character.isLetterOrDigit(dst.charAt(0)))dst=" "+dst;
     if(r[1]<full.length() && skip.get(r[1]) && Character.isLetterOrDigit(full.charAt(r[1])) && Character.isLetterOrDigit(dst.charAt(dst.length()-1)))dst+=" ";
     out.replace(r[0],r[1],dst);
    }
    if(!full.contentEquals(out)){
     seen.put(view,out.toString());
     ScreenAudit.applied.put(view,out.toString());
     NativeModule.applyFeed(view,out);
    }
   });
  });
 }
}
