import com.adriano.traducaonativa.UiPhrases;
public class UiPhrasesTest {
    static void check(String expected,String input) {
        if(!java.util.Objects.equals(expected,UiPhrases.translate(input)))throw new AssertionError(input);
    }
    public static void main(String[] args){
        check("Apps (70)","应用(70)");
        check("1 atualização","共1个应用更新");
        check("905 avaliações","905人点评");
        check("3.430.000","343万");
        check("5.110.000 ↓ · 2.657 coment.","511万下载 2657评论");
        check("1.200.000.000","12亿");
        check(null,"红魔11 Pro");
        check(null,"@用户343万");
        check(null,"https://example.org/应用(70)");
        System.out.println("Contadores e unidades verificados.");
    }
}
