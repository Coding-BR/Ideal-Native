package com.adriano.traducaonativa;

import java.util.Map;
import java.util.regex.Pattern;

/** Applies only to machine output, before the original spans are reassembled. */
public final class BrazilianPortuguese {
    private BrazilianPortuguese() {}
    private static final Map<String,String> WORDS = Map.ofEntries(
        Map.entry("telemóvel","celular"), Map.entry("telemóveis","celulares"),
        Map.entry("ecrã","tela"), Map.entry("ecrãs","telas"),
        Map.entry("ficheiro","arquivo"), Map.entry("ficheiros","arquivos"),
        Map.entry("utilizador","usuário"), Map.entry("utilizadores","usuários"),
        Map.entry("palavra-passe","senha"), Map.entry("palavras-passe","senhas"),
        Map.entry("actualização","atualização"), Map.entry("actualizações","atualizações"),
        Map.entry("selecção","seleção"), Map.entry("definições do sistema","configurações do sistema"),
        Map.entry("fotografia de telemóvel","fotografia com celular"));
    private static final Pattern WORD = Pattern.compile("(?iu)(?<![\\p{L}\\p{N}_])(?:"+
            String.join("|",WORDS.keySet())+")(?![\\p{L}\\p{N}_])");
    public static String normalize(String text) {
        if(text==null||text.contains("://")||text.contains("@"))return text;
        String value=text.replaceAll("(?iu)\\b([dDnN])o ecrã(?![\\p{L}\\p{N}_])","$1a tela")
                .replaceAll("(?iu)\\b([dDnN])os ecrãs(?![\\p{L}\\p{N}_])","$1as telas")
                .replaceAll("\\bo ecrã(?![\\p{L}\\p{N}_])","a tela").replaceAll("\\bO ecrã(?![\\p{L}\\p{N}_])","A tela");
        java.util.regex.Matcher matcher=WORD.matcher(value);
        StringBuffer out=new StringBuffer();
        while(matcher.find()){
            String word=matcher.group();
            String replacement=WORDS.get(word.toLowerCase(java.util.Locale.ROOT));
            if(replacement==null)continue;
            if(Character.isUpperCase(word.charAt(0)))replacement=Character.toUpperCase(replacement.charAt(0))+replacement.substring(1);
            matcher.appendReplacement(out,replacement);
        }
        return matcher.appendTail(out).toString();
    }
}
