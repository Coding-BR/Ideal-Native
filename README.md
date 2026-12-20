# Ideal Native

[English guide](docs/ENGLISH.md) · [Baixar APK](https://github.com/Coding-BR/Ideal-Native/releases) · [Arquitetura](docs/ARQUITETURA.md) · [Testes](docs/VALIDACAO.md)

**Tradutor experimental de interfaces Android para aparelhos com root e LSPosed.** O Ideal Native substitui o texto exibido por componentes compatíveis enquanto o aplicativo está em execução. O APK original permanece intacto. O módulo não usa captura de tela, OCR nem uma janela flutuante para exibir traduções.

O primeiro caso de uso é ler o Coolapk em português brasileiro. Por exemplo, ao abrir o menu de configurações, 界面显示 vira **Aparência**. Ao abrir uma publicação, os trechos sem tradução cadastrada podem ser processados pelo modelo local. A tradução automática pode errar o sentido de frases e nomes.

> **Versão alfa.** A compatibilidade varia por aplicativo e versão. Imagens, vídeos e texto renderizado diretamente por motores gráficos de jogos ficam fora da cobertura normal. O projeto não fornece root nem instala o LSPosed.

## Instalação

1. Use Android 11 ou superior com um framework compatível com a API moderna 101 do libxposed. O ambiente de referência usa Android 16, KernelSU e LSPosed API 102.
2. Baixe o APK e o arquivo de somas na [página de versões](https://github.com/Coding-BR/Ideal-Native/releases). No Linux, execute `sha256sum -c SHA256SUMS` na pasta dos dois arquivos.
3. Instale o APK, ative **Ideal Native** no LSPosed e abra o painel. Autorize apenas os aplicativos que deseja traduzir. Evite o sistema, bancos, gerenciadores de senhas e apps com dados confidenciais.
4. Toque em **Adicionar app ou jogo**, procure pelo nome ou pacote, selecione o idioma original e o destino e toque em **Salvar e ativar**. Aprove o escopo no LSPosed. Se ficar pendente, selecione manualmente o aplicativo no gerenciador.
5. Mantenha o Wi-Fi disponível para baixar os modelos necessários. Encerre o aplicativo de destino e abra-o novamente. Após o download, a tradução local pode funcionar sem internet. O aplicativo de destino pode continuar precisando de rede.

Se já utiliza uma compilação de desenvolvimento com outra assinatura, o Android pode recusar a atualização. Exporte o dicionário antes de considerar uma reinstalação. Desinstalar remove dados locais e pode exigir uma nova autorização.

## Uso

| Tarefa | Caminho |
| --- | --- |
| Configurar o Coolapk | Selecione Coolapk, chinês → português. Esse par ativa as regras específicas do feed. |
| Configurar vários apps | Adicione cada um separadamente. Cada perfil tem seu par de idiomas e sua ativação. |
| Alterar o idioma do painel | **Idioma da interface** → sistema, português, inglês ou espanhol. A tela avançada está em português. |
| Corrigir a detecção | Escolha manualmente a origem. O modo automático tenta identificar um idioma por app e pode falhar com rótulos curtos. |
| Ajustar vocabulário | Em **Opções avançadas**, confira o pacote e o par de idiomas antes de editar e salvar. |
| Conferir cobertura | **Opções avançadas** → **Diagnóstico de telas do Coolapk**. Veja as limitações das contagens no [relatório](docs/VALIDACAO.md). |
| Desativar | Toque no perfil, desative e reinicie o destino. Para remover o acesso, retire o aplicativo do escopo no LSPosed. |

O exemplo Coolapk substitui o conteúdo em edição. Exporte suas correções antes de carregá-lo. A importação usa texto UTF-8, uma entrada por linha, sem chaves repetidas. O limite é 12.000 caracteres. Revise antes de salvar.

```text
首页=Início
发现=Descobrir
我的=Perfil
```

## Diagnóstico rápido

- **LSPosed indisponível** — confira a ativação e a API do framework. Reabra o painel.
- **O app continua no idioma original** — confira o escopo e o idioma, aguarde os modelos e reinicie o destino. O perfil ativo indica configuração e escopo, sem garantir cobertura da tela.
- **Só algumas palavras mudaram** — o dicionário pode funcionar antes do modelo. Links, nomes e outros elementos protegidos podem permanecer no idioma original.
- **Travamento ou botão alterado** — retire o app do escopo, encerre-o e reabra. Informe versões e passos em uma [issue](https://github.com/Coding-BR/Ideal-Native/issues), sem conteúdo privado.

## Desenvolvimento e licença

Consulte [como compilar e contribuir](CONTRIBUTING.md), [arquitetura e fluxo de dados](docs/ARQUITETURA.md), [privacidade](SECURITY.md), [histórico](CHANGELOG.md) e [créditos](NOTICE.md).

Código do projeto sob [GPL-3.0](LICENSE). Projeto independente com uma adaptação do [PlayTranslate](https://github.com/dominostars/playtranslate). A tradução automática usa o Google ML Kit e há uma opção online experimental. Bibliotecas e modelos de terceiros têm termos próprios.
