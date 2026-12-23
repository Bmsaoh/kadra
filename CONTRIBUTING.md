# Contribuindo com o Renova

Obrigado pelo interesse! O Renova é um projeto pequeno e direto — dá para
entender o código inteiro numa tarde. Este guia resume como ele funciona e o
que observar ao propor mudanças.

## Antes de começar

- **Bug ou cobrança não detectada?** Abra uma
  [issue](https://github.com/Bmsaoh/renova/issues/new/choose). Para detecção,
  o texto da notificação do banco (ou um trecho do extrato) ajuda muito —
  remova valores ou dados que você não queira expor.
- **Ideia nova?** Abra uma issue contando o problema que ela resolve antes de
  codar, para alinharmos o caminho.

## Compilar e testar

Sem Gradle e sem bibliotecas de terceiros: Java puro com Views, compilado
direto com o Android SDK (`aapt2 + javac + d8 + zipalign + apksigner`).

Pré-requisitos: JDK 17 e Android SDK com `platforms;android-34` e
`build-tools;34.0.0`.

```bash
export JAVA_HOME=/caminho/do/jdk17
export ANDROID_SDK_ROOT=/caminho/do/android-sdk
bash build.sh        # gera o Renova.apk
```

A lógica pura (`Sub.java` e `Detect.java`) não depende do Android e tem 99
testes rodando direto na JVM. Rode antes de enviar qualquer mudança:

```bash
javac -encoding UTF-8 -d /tmp/renova-test \
  src/com/bmsao/renova/Sub.java src/com/bmsao/renova/Detect.java \
  src/com/bmsao/renova/Tour.java \
  src/com/bmsao/renova/Cloud.java \
  tests/SubTest.java tests/DetectTest.java tests/TourTest.java tests/CloudTest.java
java -cp /tmp/renova-test SubTest
java -cp /tmp/renova-test DetectTest
java -cp /tmp/renova-test TourTest
java -cp /tmp/renova-test CloudTest
```

Mudou a lógica? Adicione ou ajuste os testes correspondentes. O CI roda os
testes e compila o APK a cada push.

## Princípios do projeto

Mudanças que quebram estes pontos provavelmente não serão aceitas:

1. **Offline de verdade.** Nada de permissão de internet, servidor, conta ou
   telemetria. Os dados ficam só no aparelho.
2. **Sem dependências.** Nada de Gradle nem bibliotecas de terceiros — Java
   puro e APIs do Android. O APK tem ~80 KB e queremos continuar assim.
3. **Privacidade primeiro.** O leitor de notificações filtra pelo pacote do
   app bancário antes de ler qualquer texto, e continua opcional.
4. **Interface limpa.** Tema escuro violeta/menta, conteúdo como protagonista,
   sem emojis ou símbolos pictográficos na interface — rótulos de texto e
   ícones desenhados.
5. **Automação gratuita.** Detecção de cobranças sem conectar conta bancária
   e sem serviços pagos.

## Pull requests

- Um assunto por PR, com descrição curta do que mudou e por quê.
- Testes passando localmente (comando acima) e CI verde.
- Mudanças visuais: inclua uma captura ou prévia da tela alterada.

Ao contribuir, você concorda que sua contribuição seja licenciada sob a
[licença MIT](LICENSE) do projeto.
