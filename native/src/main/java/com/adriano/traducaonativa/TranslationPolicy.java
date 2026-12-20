package com.adriano.traducaonativa;

import java.util.LinkedHashMap;
import java.util.Map;

public final class TranslationPolicy {
    public static final String SAMPLE = "Hello, adventurer!=Olá, aventureiro!\nStart game=Iniciar jogo";
    public static final String COOLAPK = "首页=Início\n发现=Descobrir\n我的=Perfil\n"
            + "关注=Seguindo\n搜索=Pesquisar\n热门=Popular\n最新=Mais recentes\n"
            + "设置=Configurações\n下载=Baixar\n管理=Gerenciar\n推荐=Recomendados\n"
            + "安装=Instalar\n打开=Abrir\n更新=Atualizar\n评论=Comentários\n"
            + "收藏=Favoritos\n分享=Compartilhar\n取消=Cancelar\n确定=Confirmar\n"
            + "登录=Entrar\n注册=Cadastrar\n更多=Mais\n通知=Notificações\n话题=Tópicos\n游戏=Jogos\n"
            + "头条=Manchetes\n热榜=Em alta\n快讯=Notícias rápidas\n值得看=Vale a pena ver\n"
            + "热闻=Notícias populares\n活动=Eventos\n人像摄影=Retratos\n数码=Eletrônicos\n"
            + "今日热点=Assuntos do dia\n酷安手机资讯=Notícias Coolapk\n去更新=Atualizar agora";
    public static final int MAX_TEXT = 300;
    public static final int MAX_DICTIONARY = 12000;

    private TranslationPolicy() {}

    public static boolean eligible(String text) {
        if (text == null || text.length() > MAX_TEXT || text.trim().isEmpty()) return false;
        String lower = text.toLowerCase(java.util.Locale.ROOT);
        if (lower.contains("://") || lower.contains("www.") || text.contains("@")) return false;
        int letters = 0;
        for (int i = 0; i < text.length();) {
            int cp = text.codePointAt(i);
            if (Character.isLetter(cp)) letters++;
            if (Character.isISOControl(cp) && cp != '\n' && cp != '\t') return false;
            i += Character.charCount(cp);
        }
        return letters >= 2;
    }

    public static boolean language(String value, boolean allowAuto) {
        return value != null && ((allowAuto && value.equals("auto"))
                || value.matches("[a-zA-Z]{2,3}(-[a-zA-Z]{2,4})?"));
    }

    /** One-based first invalid or duplicate entry. An empty editor clears overrides. */
    public static int invalidLine(String value) {
        if (value == null || value.length() > MAX_DICTIONARY) return 1;
        if (value.isEmpty()) return 0;
        java.util.Set<String> keys = new java.util.HashSet<>();
        int index = 0;
        for (String line : value.split("\n", -1)) {
            index++;
            Map<String,String> entry = dictionary(line);
            if (entry.size() != 1 || line.indexOf('\r') >= 0 || line.indexOf('\0') >= 0
                    || !keys.add(entry.keySet().iterator().next())) return index;
        }
        return 0;
    }

    public static Map<String, String> dictionary(String value) {
        Map<String, String> result = new LinkedHashMap<>();
        if (value == null || value.length() > MAX_DICTIONARY) return result;
        for (String line : value.split("\\n")) {
            int split = line.indexOf('=');
            if (split < 1) continue;
            String from = line.substring(0, split).trim();
            String to = line.substring(split + 1).trim();
            if (eligible(from) && !to.isEmpty() && to.length() <= MAX_TEXT) result.put(from, to);
        }
        return result;
    }
}
