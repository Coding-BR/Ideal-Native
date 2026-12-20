# Compilação e contribuições

## Compilar no Linux

Use Git, JDK 17, Bash e Android SDK com plataforma 36 e Build Tools 35.0.0. A primeira compilação requer rede para baixar Gradle e dependências. Não é preciso ter root no computador.

```bash
git clone https://github.com/Coding-BR/Ideal-Native.git
cd Ideal-Native
export ANDROID_HOME="$HOME/Android/Sdk"
./test-policy.sh
./gradlew :native:assembleDebug :native:lintRelease
```

Ajuste ANDROID_HOME ao SDK instalado. Como alternativa no Linux x86-64, execute `./tools-bootstrap-sdk.sh` com curl, unzip e sha1sum e defina `ANDROID_HOME="$PWD/.tools/android-sdk"`. O script baixa a plataforma e as ferramentas de compilação do Google. O adb é instalado separadamente.

| Comando | Resultado |
| --- | --- |
| `./test-policy.sh` | Testes Java de dicionário, proteção de trechos, contadores e vocabulário |
| `./gradlew :native:assembleDebug` | APK de desenvolvimento em native/build/outputs/apk/debug |
| `./gradlew :native:assembleOfflineCheck` | Variante de teste sem permissão INTERNET no módulo |
| `./gradlew :native:assembleRelease` | APK sem assinatura em native/build/outputs/apk/release |
| `./gradlew :native:lintRelease` | Relatório em native/build/reports |

Para instalar sua compilação de desenvolvimento em um dispositivo de teste com depuração USB autorizada, use `adb install -r native/build/outputs/apk/debug/native-debug.apk`. Uma troca de certificado impede a atualização sobre uma instalação existente.

## Distribuição

Use uma chave privada de distribuição fora do repositório. Com o Android SDK configurado e a variável KEYSTORE apontando para o seu arquivo de chaves, execute os comandos abaixo. O apksigner solicita a senha interativamente.

```bash
tools="$ANDROID_HOME/build-tools/35.0.0"
"$tools/zipalign" -P 16 -f 4 native/build/outputs/apk/release/native-release-unsigned.apk aligned.apk
"$tools/apksigner" sign --ks "$KEYSTORE" --out Ideal-Native.apk aligned.apk
"$tools/apksigner" verify --verbose --print-certs Ideal-Native.apk
sha256sum Ideal-Native.apk > SHA256SUMS
```

A chave do mantenedor não é distribuída. Um build local não tem a mesma assinatura do APK público.

## Antes de enviar alterações

- Use um branch separado. Descreva o componente, o caso de uso e o comportamento antes e depois.
- Para um novo rótulo, inclua exemplos sem dados pessoais. Para uma mudança em links ou formatação, teste o toque, a rolagem e a reciclagem da tela.
- Verifique em aparelho de teste que campos editáveis e senhas não são modificados. Confirme a reversão ao desativar e reiniciar o destino.
- Informe versões do Android, framework, aplicativo de destino e idiomas. Remova identificadores, mensagens, credenciais, capturas privadas e dados de diagnóstico pessoais.
- Não envie binários de terceiros, chaves, SDK, modelos baixados ou arquivos de configuração locais.
