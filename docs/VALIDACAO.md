# Validação e limites da versão alfa

## Evidências de desenvolvimento

Aparelho de referência REDMAGIC 11 Pro NX809J, Android 16, KernelSU, LSPosed API 102 e Coolapk 16.7.5. Os testes abaixo foram realizados em revisões de desenvolvimento. Eles não certificam todos os aparelhos nem todas as telas do APK público.

| Área | Evidência | Limite |
| --- | --- | --- |
| Configurações | Após rolagem, foram observados 15 textos distintos na tela principal, 35 em Aparência, 15 em Downloads e instalação, 11 em Imagens, 9 em Alertas, 12 em Privacidade e 13 em Laboratório. | Nenhum caractere Han foi encontrado nessas amostras. A contagem não prova correção linguística nem cobertura total. |
| Feed | Uma publicação traduzida abriu pelo link Ver mais. Uma hashtag abriu a página do tópico. Foram observadas traduções de comentários e nomes preservados. | Podem restar caracteres chineses, termos em inglês, nomes incorretos e textos cortados. |
| Loja | Amostras de listas, detalhes, downloads, avaliações e contadores. | Nenhum download ou atualização de terceiro foi acionado. |
| Dicionário | Exportação e importação de 25 entradas, cancelamento e comparação dos bytes. | Não inclui todos os provedores de arquivos Android. |
| Reversão | Após desativar o perfil e reabrir o destino, a loja voltou ao idioma original. | A troca exige reinício do processo. |
| Offline | Uma variante sem INTERNET no módulo completou uma nova tradução com os modelos instalados. | O Coolapk continuou conectado para carregar conteúdo. |
| Vários aplicativos | O painel exibiu dois perfis ativos. A demonstração genérica não traduziu na primeira tentativa. | A correção posterior de comunicação não foi revalidada com o segundo app. |
| WebView e jogos | Adaptador experimental de páginas e suporte a componentes Android de jogos. | Sem comprovação de tradução completa de páginas web ou de motores gráficos. |

## Desempenho observado

Em Aparência, mediu-se o tempo de CPU do processo principal por cerca de oito segundos em repouso e dez segundos durante quatro pares de rolagens. A CPU em repouso foi 1,24% de um núcleo nas três rodadas. Durante a rolagem, 38,33% e 38,92% com a tradução ativa e 38,19% na rodada desativada. O processo separado do módulo usou aproximadamente 91–92 MiB de memória proporcional adicional com os modelos carregados. As janelas não incluem o custo inicial de tradução do feed.

Em duas medições posteriores, o fechamento do tradutor após inatividade coincidiu com reduções de 13,2 e 21,0 MiB. Uma nova tradução terminou no mesmo processo ao rolar a lista. Esses valores são amostras, não previsões de consumo de bateria.

## Como conferir uma nova versão

1. Anote o modelo, o Android, o framework, o aplicativo e o par de idiomas.
2. Capture uma linha de base sem tradução. Ative o perfil, autorize o escopo e reabra o destino.
3. Confira o topo e o fim das listas. Abra seletores e cancele sem mudar opções pessoais. Verifique o toque em links e o retorno à página anterior.
4. Separe texto original preservado, texto ainda pendente, falhas, imagens e frases traduzidas incorretamente. Conte uma mesma tela em momentos diferentes se ela carregar conteúdo pela rede.
5. Compare com a tradução desativada e confirme que o aplicativo original volta a funcionar.

## Pendências

Validar mais pares e aplicativos simultâneos, conteúdo dinâmico em Compose e WebView, telas dependentes de login, filtros, notificações internas, privacidade em campos personalizados e desempenho em sessões prolongadas. Termos de uso e termos de segurança estão excluídos da tradução de documentos.
