# Arquitetura do Ideal Native

O identificador Android continua sendo `com.adriano.traducaonativa` para manter a identidade de instalação. O código está em [native/src/main/java/com/adriano/traducaonativa](../native/src/main/java/com/adriano/traducaonativa). A unidade de isolamento é o processo do aplicativo selecionado.

```mermaid
flowchart TD
    A[Dashboard e SettingsActivity] --> B[Preferências remotas do LSPosed]
    A --> C[Preferências privadas e modelos]
    B --> D[NativeModule no processo do app]
    D --> E[TextView]
    D --> F[ComposeAdapter]
    D --> G[WebText experimental]
    E --> H[Regras de contexto e dicionário]
    F --> H
    G --> H
    H --> I[Resposta conhecida]
    H --> J[Pedido local via ContentResolver]
    J --> K[LocalTranslationProvider no processo do módulo]
    C --> K
    K --> L[SQLite para rótulos permitidos]
    K --> M[ML Kit]
    L --> N[Resultado]
    M --> N
    N --> O[Atualização do componente]
    I --> O
    E -. modo online avançado .-> P[Serviço externo]
    P --> O
```

## Inicialização e seleção

- [AndroidManifest.xml](../native/src/main/AndroidManifest.xml) registra Dashboard, a atividade avançada e o provedor local. A lista de aplicativos usa a consulta de atividades com ícone de inicialização.
- [META-INF/xposed](../native/src/main/resources/META-INF/xposed) declara a entrada Java, API 101 e escopo dinâmico. O Coolapk é o escopo sugerido. O usuário escolhe a autorização efetiva no framework.
- NativeApp recebe o serviço libxposed. Dashboard e Profiles gravam a seleção por pacote e os idiomas. SettingsActivity mantém as funções avançadas da configuração anterior. As preferências remotas indicam ao módulo o que ativar. As preferências privadas alimentam o provedor.
- NativeModule lê a configuração em onPackageReady, ignora o próprio pacote, android e com.android.* e verifica a ativação antes de instalar interceptadores. Mudanças exigem reabrir o processo de destino.

## Caminhos de tradução

| Caminho | Implementação | Limites |
| --- | --- | --- |
| TextView | NativeModule intercepta setText. Pode substituir uma cadeia simples pelo dicionário e agendar tradução assíncrona. | Campos editáveis e textos transformados têm filtros. Subclasses que desenham diretamente podem escapar. |
| Feed do Coolapk | Feed e ScreenAudit acompanham layout, rolagem, foco e diálogos. Procuram TextViews visíveis e dividem o conteúdo em trechos de até 280 unidades UTF-16. | A análise de identificadores depende da versão. Spans clicáveis e objetos gráficos são preservados quando reconhecidos. |
| Jetpack Compose | ComposeAdapter tenta localizar BasicText por reflexão e usa estado para solicitar recomposição. | Nomes removidos ou alterados pelo compilador, estilos e anotações podem impedir a substituição. |
| WebView | WebText tenta processar nós textuais visíveis de páginas elegíveis do Coolapk via JavaScript, com controle para consultar o original. | Experimental. Exclui termos de uso e segurança, páginas com formulários e outros domínios. Não há suporte geral a sites. |
| Jogos | Os caminhos acima podem alcançar menus Android usados por jogos. | Canvas, OpenGL, Unity e Unreal com texto próprio não têm adaptador dedicado. |

### Exemplo de decisão

No perfil chinês → português do Coolapk, uma correção manual pode prevalecer sobre CoolLabels. UiPhrases formata contagens conhecidas. InterfaceContext e ProtectedText tentam identificar nomes, marcas, URLs, hashtags, emojis e partes clicáveis. Os trechos desconhecidos elegíveis passam pela fila. Um resultado tardio só deve ser aplicado se o componente ainda exibir o texto esperado. Feed reconstrói as substituições do fim para o começo para conservar os índices.

Os caminhos têm capacidades diferentes. A adaptação do feed, o vocabulário brasileiro e os padrões de interface do Coolapk não são um mecanismo universal para todos os pares de idiomas. No modo avançado legado, OnlineTranslator pode usar o endpoint externo quando autorizado. Não existe garantia de fallback online em todos os perfis.

## Processamento local

LocalTranslationProvider compara o pacote chamador e o UID com o perfil autorizado. O provedor usa duas vagas simultâneas. Em modo automático, o identificador do ML Kit tenta reconhecer a origem. A detecção pode ignorar fragmentos curtos e mantém uma origem por aplicativo. O par explícito é preferível em aplicativos multilíngues.

LabelStore usa SQLite com chave composta por pacote, versão, origem, destino, tipo de componente e texto original. Só uma lista restrita de rótulos públicos é elegível para persistência automática. O armazenamento atual é especializado em chinês → português do Coolapk. Outros resultados podem permanecer nos caches em memória. Os modelos são preparados por Wi-Fi. O fechamento é agendado após 45 segundos sem traduções ativas. A próxima solicitação pode recriar o tradutor.

ScreenAudit conserva uma amostra de contagens por classe de atividade. A mesma atividade pode hospedar várias telas. A detecção de caracteres Han não mede qualidade linguística. Imagens e raízes Compose são contadas como componentes, sem leitura de pixels.

## Extensão

1. Para traduzir o painel, copie [dashboard.xml](../native/src/main/res/values/dashboard.xml) para uma pasta values do idioma. Registre a localidade em locales_config.xml e no seletor de Dashboard. Teste os textos longos.
2. Para tradução de conteúdo, o painel lista os idiomas oferecidos pelo ML Kit. Um idioma ausente exige outro mecanismo de tradução ou suporte do provedor.
3. Para um novo adaptador, restrinja-o por pacote e componente. Proteja campos sensíveis, valide a identidade do texto ao retornar da fila e preserve a ação de toque. Adicione testes com dados fictícios.
4. Para outro cache persistente, delimite os rótulos públicos e inclua o contexto na chave. Evite registrar conteúdo de usuários.
