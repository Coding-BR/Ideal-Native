# Privacidade e segurança / Privacy and security

Este módulo executa código dentro dos aplicativos selecionados. Conceda o menor escopo possível. Não habilite no sistema, em gerenciadores de senhas, apps bancários ou telas com informações sensíveis. As verificações de campos editáveis, links e identificadores são heurísticas. O texto original pode participar da lógica do aplicativo.

- **Local.** O texto elegível passa pelo processo do app e pelo provedor Android do Ideal Native. O provedor exportado valida o pacote chamador, o UID e o perfil habilitado. O cache em memória pode conter texto durante a vida do processo. A persistência automática no SQLite é limitada a uma lista de rótulos públicos. Preferências, dicionários manuais e contagens de diagnóstico são mantidos no aparelho.
- **Rede.** O ML Kit baixa modelos de idioma. A tradução pelo modelo local não requer o envio do texto a um serviço de tradução. O SDK pode se comunicar com serviços do Google. O modo online legado é opcional e envia texto elegível a translate.googleapis.com. Não o habilite para conteúdo privado.
- **Arquivos.** Dicionários exportados são texto simples. Guarde-os em local privado. Remover o módulo não apaga arquivos exportados em outras pastas.
- **Recuperação.** Desative o perfil ou retire o escopo pelo LSPosed e encerre o destino. Se necessário, desative todo o módulo. Nenhum APK de destino precisa ser restaurado.

Relate problemas de segurança em privado ao mantenedor pelo GitHub. Não publique dados sensíveis em issues.

**English.** The module runs inside selected apps. Limit scope to non-sensitive apps. Text filtering is best effort. Local processing uses an Android provider and downloaded Google ML Kit models. The optional legacy online mode sends text to Google. Dictionary exports are plain text. Disable the module and restart the target if it behaves unexpectedly. Report security concerns privately to the maintainer.
