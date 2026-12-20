package com.adriano.traducaonativa;

import android.content.SharedPreferences;
import android.content.Context;
import java.util.*;

final class Profiles {
    static final String COOL="com.coolapk.market", DEMO="com.adriano.traducaonativademo";
    static String key(String pkg){return "profile."+pkg;}
    static boolean cool(String pkg,String src,String dst){
        return pkg.equals(COOL) && src.startsWith("zh") && dst.startsWith("pt");
    }
    static String source(SharedPreferences p,String pkg){
        return p.getString(key(pkg)+":src",pkg.equals(COOL)?"zh":pkg.equals(DEMO)?"en":"auto");
    }
    static String target(SharedPreferences p,String pkg){
        return p.getString(key(pkg)+":dst","pt");
    }
    static void write(Context context,SharedPreferences p,String pkg,String src,String dst,boolean enabled){
        String k=key(pkg);
        android.net.Uri uri=android.net.Uri.parse("content://com.adriano.traducaonativa.localtranslate/translate");
        if(enabled)context.grantUriPermission(pkg,uri,android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION);
        else context.revokeUriPermission(pkg,uri,android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION);
        if(!p.edit().putBoolean(k,enabled).putString(k+":src",src).putString(k+":dst",dst)
            .putBoolean("enabled",pkg.equals(p.getString("package",""))?enabled:p.getBoolean("enabled",false)).commit())
            throw new IllegalStateException();
        SharedPreferences local=LocalTranslationProvider.settings(context);
        SharedPreferences.Editor edit=local.edit().remove(k+":detected").putBoolean(k,enabled).putString(k+":src",src).putString(k+":dst",dst);
        if(pkg.equals(local.getString("package","")))edit.putBoolean("enabled",enabled);
        if(!edit.commit())throw new IllegalStateException();
    }
}
