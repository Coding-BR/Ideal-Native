package com.adriano.traducaonativa;

import java.util.regex.*;

public final class UiPhrases {
    private static final Pattern TABS=Pattern.compile("^(应用|更新|下载|游戏|评论|回复)\\s*[(（](\\d+)[)）]$");
    private static final Pattern UPDATES=Pattern.compile("^(?:共|总计)\\s*(\\d+)\\s*个?应用(?:待)?更新$");
    private static final Pattern REVIEWS=Pattern.compile("^(\\d+)\\s*人(?:参与)?(?:评分|评价|点评)$");
    private static final Pattern STATS=Pattern.compile("^(\\d+(?:\\.\\d+)?)(万|亿)?\\s*下载\\s*[·•|/ ]*\\s*(\\d+(?:\\.\\d+)?)(万|亿)?\\s*评论$");

    private static String number(String value,String scale){
        java.math.BigDecimal n=new java.math.BigDecimal(value);
        if(scale!=null)n=n.movePointRight(scale.equals("万")?4:8);
        return java.text.NumberFormat.getNumberInstance(java.util.Locale.forLanguageTag("pt-BR")).format(n);
    }

    public static String translate(String text){
        if(text.length()>90)return null;
        if(text.matches("[1-5]星"))return text.substring(0,1)+" ★";
        if(text.matches("[0-9]+([.][0-9]+)?[万亿]"))return number(text.substring(0,text.length()-1),text.substring(text.length()-1));
        Matcher m=TABS.matcher(text);
        if(m.matches())return switch(m.group(1)){
            case "应用" -> "Apps"; case "更新" -> "Atualizações"; case "下载" -> "Downloads";
            case "游戏" -> "Jogos"; case "评论" -> "Comentários"; default -> "Respostas";
        }+" ("+m.group(2)+")";
        m=UPDATES.matcher(text);
        if(m.matches())return m.group(1)+(m.group(1).equals("1")?" atualização":" atualizações");
        m=REVIEWS.matcher(text);
        if(m.matches())return m.group(1)+(m.group(1).equals("1")?" avaliação":" avaliações");
        m=STATS.matcher(text);
        if(m.matches())return number(m.group(1),m.group(2))+" ↓ · "+number(m.group(3),m.group(4))+" coment.";
        if(text.startsWith("噫，没找到")||text.startsWith("噫，什么都没找到"))return "Nada encontrado";
        return null;
    }
}
