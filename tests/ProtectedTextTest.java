import com.adriano.traducaonativa.ProtectedText;
import java.util.BitSet;
public class ProtectedTextTest {
    static void check(boolean ok) { if(!ok)throw new AssertionError(); }
    public static void main(String[] args) {
        for(String token:new String[]{"#手机#","@用户","https://example.com/test","mail@example.org","com.coolapk.market","红魔11S","🤷🏽‍♀️","华为Pura","小米15"}){
            String sample="普通文本 "+token+" 继续阅读";
            int start=sample.indexOf(token);
            BitSet mask=ProtectedText.mask(sample);
            check(mask.nextSetBit(0)==start);
            check(mask.nextClearBit(start)==start+token.length());
        }
        check(ProtectedText.onlyProtectedHan("Texto em português #数码日常# 小米15"));
        check(!ProtectedText.onlyProtectedHan("Texto #数码日常# 标题"));
        check(!ProtectedText.onlyProtectedHan("Texto em português"));
        check(ProtectedText.model("红魔11S Pro"));
        check(!ProtectedText.model("小米手机怎么样"));
        check(ProtectedText.action("查看更多"));
        check(!ProtectedText.action("点击链接"));
        System.out.println("Proteção de nomes, links, identificadores e emojis verificada.");
    }
}
