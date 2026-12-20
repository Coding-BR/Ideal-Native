#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
mkdir -p .tools/policy-test
javac -encoding UTF-8 -d .tools/policy-test native/src/main/java/com/adriano/traducaonativa/TranslationPolicy.java tests/TranslationPolicyTest.java
java -cp .tools/policy-test TranslationPolicyTest
javac -encoding UTF-8 -d .tools/policy-test native/src/main/java/com/adriano/traducaonativa/UiPhrases.java tests/UiPhrasesTest.java
java -cp .tools/policy-test UiPhrasesTest
javac -encoding UTF-8 -d .tools/policy-test native/src/main/java/com/adriano/traducaonativa/ProtectedText.java tests/ProtectedTextTest.java
java -cp .tools/policy-test ProtectedTextTest
javac -encoding UTF-8 -d .tools/policy-test native/src/main/java/com/adriano/traducaonativa/BrazilianPortuguese.java tests/BrazilianPortugueseTest.java
java -cp .tools/policy-test BrazilianPortugueseTest
