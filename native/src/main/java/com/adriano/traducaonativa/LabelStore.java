package com.adriano.traducaonativa;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.*;
import java.util.Set;

final class LabelStore extends SQLiteOpenHelper {
    private static final Set<String> PUBLIC = Set.of(
        "应用管理","应用更新","下载管理","热门话题","历史记录","最近浏览","个人主页","我的应用",
        "系统应用","更多设置","全部评论","查看全部","继续阅读","最新回复","全部回复","排行榜",
        "分类","软件","精选","编辑推荐","查看详情","相关应用","相关推荐","检查更新","更新日志",
        "全部更新","已安装","未安装","卸载","版本历史","应用详情","用户评价","评分","热门搜索",
        "搜索历史","我的下载","本地应用","应用市场","应用列表","消息中心","系统通知","热门评论",
        "开发者","权限说明","发布时间","发布时间排序","全部分类","查看原图","刷新","复制链接",
        "不感兴趣","举报","加入收藏","取消收藏","我的动态","我的粉丝","我的主页","更多选项");
    private static LabelStore instance;
    static synchronized LabelStore get(Context context) {
        if(instance==null) instance=new LabelStore(context.getApplicationContext());
        return instance;
    }
    private LabelStore(Context context){super(context,"labels.db",null,1);}
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE labels(pkg TEXT,version TEXT,src TEXT,dst TEXT,kind TEXT,original TEXT,translation TEXT NOT NULL,manual INTEGER NOT NULL DEFAULT 0,PRIMARY KEY(pkg,version,src,dst,kind,original))");
    }
    public void onUpgrade(SQLiteDatabase db,int from,int to){throw new IllegalStateException("Migração necessária");}
    static boolean accepts(String text){return PUBLIC.contains(text);}
    private static String[] key(String pkg,String version,String kind,String text){
        return new String[]{pkg,version,"zh-CN","pt-BR",kind,text};
    }
    String lookup(String pkg,String version,String kind,String text){
        if(!accepts(text))return null;
        try(Cursor c=getReadableDatabase().rawQuery("SELECT translation FROM labels WHERE pkg=? AND version=? AND src=? AND dst=? AND kind=? AND original=?",key(pkg,version,kind,text))){
            return c.moveToFirst()?c.getString(0):null;
        }
    }
    void put(String pkg,String version,String kind,String text,String result,boolean manual){
        if(!accepts(text)||result==null||result.trim().isEmpty()||text.equals(result))return;
        getWritableDatabase().execSQL("INSERT OR "+(manual?"REPLACE":"IGNORE")+" INTO labels VALUES(?,?,?,?,?,?,?,?)",
            new Object[]{pkg,version,"zh-CN","pt-BR",kind,text,result,manual?1:0});
    }
    int clear(){return getWritableDatabase().delete("labels",null,null);}
}
