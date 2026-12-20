package com.adriano.traducaonativa;

import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import java.util.Locale;

final class InterfaceContext {
    private static String id(View v) {
        if (v.getId()==View.NO_ID) return "";
        try {return v.getResources().getResourceEntryName(v.getId()).toLowerCase(Locale.ROOT);}
        catch(android.content.res.Resources.NotFoundException ignored){return "";}
    }

    static boolean preserve(TextView text){
        String name=id(text);
        if(name.equals("text_view") || name.equals("search_text")){
            android.content.Context context=text.getContext();
            for(int i=0;i<10 && context!=null;i++){
                if(context.getClass().getName().equals("com.coolapk.market.view.search.SuperSearchActivity"))return true;
                if(!(context instanceof android.content.ContextWrapper))break;
                context=((android.content.ContextWrapper)context).getBaseContext();
            }
        }
        if (name.endsWith("name_view") || name.endsWith("device_title") || name.equals("user_title"))return true;
        if(name.matches(".*(app_name|appname|apk_name|apkname|product_name|username|user_name|nickname|nick_name|author|account|password|mobile_number|phone_number|developer_name).*"))return true;
        if(!name.isEmpty() && !name.equals("title_view") && !name.equals("title"))return false;
        View child=text;
        for(int depth=0;depth<4 && child.getParent() instanceof ViewGroup;depth++){
            ViewGroup group=(ViewGroup)child.getParent();
            for(int i=0;i<group.getChildCount();i++){
                String sibling=id(group.getChildAt(i));
                if(sibling.equals("logo_view") && name.isEmpty() && depth==2)return true;
                if(!name.isEmpty() && (sibling.equals("apk_info_view") || sibling.equals("apk_subtitle_view")
                        || sibling.equals("market_info_view") || sibling.equals("ranking_text_view")))return true;
            }
            if(id(group).equals("item_view"))break;
            child=group;
        }
        return false;
    }
}
