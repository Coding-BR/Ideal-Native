import com.adriano.traducaonativa.TranslationPolicy;
import java.util.Map;

public final class TranslationPolicyTest {
    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
    public static void main(String[] args) {
        check(TranslationPolicy.eligible("Hello, adventurer!"), "texto comum");
        check(TranslationPolicy.eligible("こんにちは"), "texto japonês");
        check(!TranslationPolicy.eligible("12345"), "números");
        check(!TranslationPolicy.eligible("user@example.org"), "e-mail");
        check(!TranslationPolicy.eligible("https://example.org"), "URL");
        check(!TranslationPolicy.eligible("a".repeat(301)), "limite");
        check(TranslationPolicy.language("auto", true), "origem automática");
        check(!TranslationPolicy.language("auto", false), "destino inválido");
        check(!TranslationPolicy.language("pt&x=1", false), "entrada inválida");
        Map<String, String> dictionary = TranslationPolicy.dictionary(TranslationPolicy.SAMPLE);
        check("Olá, aventureiro!".equals(dictionary.get("Hello, adventurer!")), "dicionário");
        check("Iniciar jogo".equals(dictionary.get("Start game")), "segunda linha");
        Map<String, String> coolapk = TranslationPolicy.dictionary(TranslationPolicy.COOLAPK);
        check("Início".equals(coolapk.get("首页")), "início do Coolapk");
        check("Descobrir".equals(coolapk.get("发现")), "descoberta do Coolapk");
        check("Perfil".equals(coolapk.get("我的")), "perfil do Coolapk");
        check("Eletrônicos".equals(coolapk.get("数码")), "categoria do Coolapk");
        check(TranslationPolicy.dictionary("sem separador\n=sem origem").isEmpty(), "linhas inválidas");
        check(TranslationPolicy.invalidLine(TranslationPolicy.COOLAPK)==0,"exemplo importável");
        check(TranslationPolicy.invalidLine("")==0,"limpar correções");
        check(TranslationPolicy.invalidLine("首页=Início\n首页=Página")==2,"repetição");
        check(TranslationPolicy.invalidLine("首页=Início\n\n我的=Perfil")==2,"linha vazia");
        check(TranslationPolicy.invalidLine("首页=Início\n我的=")==2,"tradução ausente");
        check(TranslationPolicy.invalidLine("首页=Início\n我的=Perfil")==0,"UTF-8");
        System.out.println("Política de tradução verificada.");
    }
}
