package com.adriano.traducaonativa;

import java.util.BitSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class ProtectedText {
    private ProtectedText() {}
    private static final Pattern TOKENS=Pattern.compile(
        "https?://[^\\s，。！？]+|[\\w.+-]+@[\\w.-]+\\.[a-zA-Z]{2,}|#[^#\\n]+#|@[^\\s，。！？：、]+"
        +"|\u0060[^\u0060]+\u0060|[a-zA-Z][\\w]*(?:\\.[a-zA-Z][\\w]*){2,}"
        +"|(?:红魔|小米|华为|荣耀|三星|一加|苹果|魅族|努比亚|联想|酷安)(?:[ ]?[a-zA-Z0-9]+[+]?)?"
        +"|[\\x{1F000}-\\x{1FAFF}\\x{2600}-\\x{27BF}\\x{FE0F}\\x{200D}]+|\\n+|\\uFFFC");
    public static BitSet mask(String text){
        BitSet protectedBits=new BitSet();
        Matcher m=TOKENS.matcher(text);
        while(m.find())protectedBits.set(m.start(),m.end());
        return protectedBits;
    }
    public static boolean onlyProtectedHan(String text){
        BitSet bits=mask(text);
        boolean found=false;
        for(int i=0;i<text.length();i++){
            if(text.charAt(i)>=0x3400 && text.charAt(i)<=0x9fff){
                if(!bits.get(i))return false;
                found=true;
            }
        }
        return found;
    }
    public static boolean model(String value){
        return value.length()<45 && value.matches("(?:红魔|小米|华为|荣耀|三星|一加|苹果|魅族|努比亚|联想)[ a-zA-Z0-9+.\\-]*");
    }
    public static boolean action(String value){
        return "查看更多".equals(value)||"展开全文".equals(value);
    }
}
