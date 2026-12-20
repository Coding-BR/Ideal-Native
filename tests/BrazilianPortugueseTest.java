import com.adriano.traducaonativa.BrazilianPortuguese;
public class BrazilianPortugueseTest {
    static void verify(String source,String target){
        if(!target.equals(BrazilianPortuguese.normalize(source)))throw new AssertionError(source+" -> "+BrazilianPortuguese.normalize(source));
    }
    public static void main(String[] args){
        verify("O ecrã do telemóvel","A tela do celular");
        verify("Ficheiros do utilizador","Arquivos do usuário");
        verify("Fotografia de telemóvel","Fotografia com celular");
        verify("Definições do sistema","Configurações do sistema");
        verify("https://site/ficheiro","https://site/ficheiro");
        verify("ficheiro_assinado","ficheiro_assinado");
        System.out.println("Vocabulário brasileiro verificado.");
    }
}
