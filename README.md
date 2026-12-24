<div align="center">

<img src="docs/banner.svg" alt="Renova — suas assinaturas sob controle, sem conectar conta bancária" width="100%">

[![Build](https://github.com/Bmsaoh/renova/actions/workflows/build.yml/badge.svg)](https://github.com/Bmsaoh/renova/actions/workflows/build.yml)
[![Release](https://img.shields.io/github/v/release/Bmsaoh/renova?label=release&color=8B5CF6)](https://github.com/Bmsaoh/renova/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/Bmsaoh/renova/total?label=downloads&color=34E6AA&cacheSeconds=3600)](https://github.com/Bmsaoh/renova/releases)
[![Licença](https://img.shields.io/github/license/Bmsaoh/renova?color=151A24&cacheSeconds=3600)](LICENSE)

![Android 8.0+](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white)
![Java](https://img.shields.io/badge/Java-sem%20Gradle-ED8B00?logo=openjdk&logoColor=white)
![Nuvem opcional](https://img.shields.io/badge/nuvem-opcional-8B5CF6)
![Testes](https://img.shields.io/badge/testes-310%20passando-34E6AA)
![Tamanho](https://img.shields.io/badge/APK-~153%20KB-151A24)

**[Português](README.md) · [English](README.en.md)**

[![Baixar APK](https://img.shields.io/badge/Baixar%20APK-Android%208.0%2B-8B5CF6?style=for-the-badge&logo=android&logoColor=white)](https://github.com/Bmsaoh/renova/releases/latest)

[Funcionalidades](#funcionalidades) · [Automação](#como-a-automação-funciona) ·
[Privacidade](#privacidade) · [Instalação](#instalação) ·
[Compilar](#compilar) · [FAQ](#perguntas-frequentes) · [Roadmap](#roadmap)

</div>

---

App Android de gerenciamento de assinaturas: saiba quanto você paga por mês,
quando cada cobrança vence e seja avisado antes — com detecção automática
gratuita de cobranças, sem servidor próprio e com backup opcional
no Google Drive, OneDrive ou Dropbox.

<div align="center">
<img src="docs/screenshots/pt-1.png" alt="Tela Assinaturas do Renova" width="31%">
<img src="docs/screenshots/pt-2.png" alt="Tela Resumo do Renova" width="31%">
<img src="docs/screenshots/pt-3.png" alt="Tela Ajustes do Renova" width="31%">
<br>
<sub>Capturas da interface com dados fictícios de exemplo.</sub>
<br>
<sub>Prévia ilustrativa da interface, com dados de exemplo.</sub>
</div>

## Por que o Renova?

Apps de assinatura costumam pedir login no seu banco e guardar seus dados
num servidor. O Renova faz o caminho inverso:

| | |
| --- | --- |
| **Você manda nos dados** | Sem servidor próprio e sem conta obrigatória. Suas assinaturas ficam no celular — e, se você quiser, uma cópia na sua nuvem. |
| **Automação gratuita** | Detecta cobranças lendo as notificações dos apps do seu banco (com a sua autorização) e importando extratos OFX/CSV. |
| **Leve de verdade** | APK de ~153 KB, Java puro, sem bibliotecas de terceiros e sem código nativo — um único APK para todas as arquiteturas. |

## Funcionalidades

| Área | O que faz |
| --- | --- |
| **Cadastro** | Nome, valor, ciclo (semanal a anual), próxima cobrança, categoria, forma de pagamento, status, teste grátis, cor, ícone e notas |
| **Ícones** | Letra inicial, 20 símbolos desenhados (play, música, jogo, filme, nuvem, casa, carro, pet...) ou foto personalizada da galeria |
| **Visão geral** | Total por mês e por ano, cobranças dos próximos 30 dias e a próxima cobrança em destaque |
| **Marcar como paga** | Registra o pagamento no histórico, avança um ciclo mantendo o dia âncora (31/jan → 28/fev → 31/mar) e pode ser desfeito |
| **Histórico completo** | Registre pagamentos anteriores, edite ou exclua lançamentos, veja todos agrupados por ano com total anual e variação de preço desde o primeiro lançamento |
| **Lembretes** | Notificação às 9h, no dia ou 1, 3 ou 7 dias antes, com botões para marcar como paga, adiar 3 horas ou lembrar amanhã às 9h; reagendados ao ligar o celular |
| **Automação** | Leitor de notificações bancárias + importação de extrato OFX/CSV com detecção de recorrência; antes de ativar, um aviso explica a permissão |
| **Visão e previsão** | Orçamento mensal com alerta, gráfico dos pagamentos dos últimos 12 meses, previsão de 30/60/90 dias, calendário de vencimentos, assinaturas mais caras e total por forma de pagamento |
| **Resumo** | Totais, total já pago, economia com canceladas, gasto por categoria e próximas cobranças |
| **Backup** | Exportar e importar em JSON (juntar ou substituir), incluindo os ícones |
| **Backup na nuvem** | Arquivo de backup na sua nuvem (Drive, OneDrive ou Dropbox) pelo seletor do Android, sem login no app; salvamento automático e restauração ao trocar de aparelho |
| **Widget** | Próximas três cobranças e total por mês na tela inicial; tocar numa cobrança abre os detalhes |
| **Tour inicial** | Na primeira abertura o app pergunta se você quer um tour animado de 5 passos; dá para pular e rever em Ajustes |
| **Atualizações** | Verificador automático de novas versões nas releases do GitHub (desligável em Ajustes), com download e instalação direto pelo app ou pelo navegador |
| **Tema** | Claro, escuro ou do sistema em Ajustes, no app inteiro |
| **Idioma** | Português e inglês no app inteiro (telas, notificações, widget e resumo compartilhado); segue o idioma do Android ou o escolhido em Ajustes → Idioma |
| **Compartilhar resumo** | Prévia e envio como texto ou imagem com totais, próxima cobrança e maiores categorias, sem notas nem formas de pagamento |
| **Biometria** | Bloqueio opcional ao abrir o app, com digital, rosto ou senha do aparelho |
| **Interface** | Identidade violeta/menta, animações fluidas com háptica e respeito ao "remover animações" do Android |

## Como a automação funciona

Sem conectar conta bancária e sem pagar nada, de dois jeitos que se
complementam:

```mermaid
flowchart LR
    A["Notificação do app do banco"] --> C{"Detecta a cobrança"}
    B["Extrato OFX/CSV importado"] --> C
    C --> D{"Casa com uma assinatura existente?"}
    D -- "Sim" --> E["Sugere confirmar o pagamento"]
    D -- "Não" --> F["Sugere adicionar a assinatura"]
    E --> G["Você confirma no app"]
    F --> G
    classDef entrada fill:#151A24,stroke:#8B5CF6,color:#F2F5FA
    classDef decisao fill:#0E2A20,stroke:#34E6AA,color:#F2F5FA
    classDef acao fill:#8B5CF6,stroke:#8B5CF6,color:#FFFFFF
    class A,B entrada
    class C,D decisao
    class E,F,G acao
```

1. **Notificações do banco** — com a sua autorização nas configurações do
   Android, o Renova lê apenas notificações de apps bancários conhecidos
   (Nubank, Inter, Itaú, Mercado Pago, Google Play e outros). Ao detectar uma
   cobrança, ele sugere confirmar o pagamento da assinatura correspondente (avisando se o valor mudou) ou
   adicionar uma nova. Códigos de verificação, saldos e propagandas são
   ignorados.
2. **Extrato OFX/CSV** — exporte o extrato do seu banco e importe no app. Ele
   encontra cobranças recorrentes no histórico (valor parecido, intervalo
   regular) e sugere o cadastro com valor, ciclo e próxima data estimados.

> [!NOTE]
> Em aparelhos com Android 13+, apps instalados fora da Play Store podem
> precisar liberar "configurações restritas" para o acesso a notificações:
> Configurações → Apps → Renova → ⋮ → Permitir configurações restritas.

## Privacidade

- A internet só é usada pelo **verificador de atualizações**
  (consulta a release mais recente no GitHub e, se você tocar em
  "Baixar e atualizar", baixa o APK oficial de lá; sem enviar dado
  nenhum e pode desligar em Ajustes). O app só baixa do endereço
  oficial da release, e se o arquivo não tiver a assinatura
  oficial o próprio Android recusa instalar por cima. O backup na nuvem opcional é
  um arquivo guardado pelo seu app de nuvem (Drive, OneDrive ou
  Dropbox), escolhido pelo seletor do Android.
- Assinaturas, extrato importado e cobranças detectadas ficam no
  aparelho, e o backup automático do Android fica desligado.
- A leitura de notificações é opcional, autorizada por você, e restrita a
  apps bancários conhecidos — o filtro por pacote acontece antes de qualquer
  texto ser lido.
- Antes das permissões mais sensíveis (ler notificações do banco,
  instalar a atualização e avisos de vencimento), o app mostra um
  aviso curto explicando para que cada uma serve e que dá para
  recusar.
- Permissões: notificações (lembretes), boot (reagendar lembretes),
  internet (verificador de atualizações), biometria (bloqueio
  opcional ao abrir) e instalar aplicativos — esta última só é
  pedida quando você toca em "Baixar e atualizar", para o Android
  instalar a atualização baixada pelo próprio app, sempre com a
  sua confirmação na tela do sistema. Quem preferir pode continuar
  baixando pelo navegador.

## Instalação

1. Baixe o APK na página da
   [**release mais recente**](https://github.com/Bmsaoh/renova/releases/latest).
2. Abra o arquivo e permita a instalação de apps desconhecidos, se o Android
   pedir.
3. Pronto — não precisa criar conta nem conectar nada. Nas próximas
   versões, o próprio app avisa mostrando as novidades da versão
   e oferece baixar e atualizar direto por ele (o Android confirma
   a instalação por cima, mantendo seus dados) ou abrir a release
   no navegador.

> [!NOTE]
> O **Play Protect** pode avisar ou tentar bloquear a instalação: ele trata o
> acesso a notificações (usado pela automação para detectar cobranças) como
> permissão sensível em apps instalados fora da Play Store. Isso não significa
> que o Renova seja vírus — o código é aberto e o APK oficial vem das
> releases deste repositório, sempre com a mesma assinatura. Se o aviso
> aparecer, confira se o arquivo veio da release oficial e use a opção de
> instalar mesmo assim, quando ela for oferecida; se o bloqueio persistir,
> pause a verificação do Play Protect só durante a instalação (Play Store →
> perfil → Play Protect → engrenagem) e ligue de volta em seguida.

Requer **Android 8.0 (API 26) ou superior**. Como o app é Java puro, sem
código nativo, o mesmo APK funciona em ARM, ARM64, x86 e x86_64.

> [!IMPORTANT]
> Antes de atualizar para uma versão nova, exporte um backup em
> **Ajustes → Backup em arquivo**. Se uma versão não instalar por cima da anterior,
> desinstale, instale a nova e importe o backup — seus dados voltam inteiros.

## Compilar

Sem Gradle: o build é `aapt2 + javac + d8 + zipalign + apksigner`, direto do
Android SDK.

Pré-requisitos: JDK 17 e Android SDK com `platforms;android-34` e
`build-tools;34.0.0`.

```bash
export JAVA_HOME=/caminho/do/jdk17
export ANDROID_SDK_ROOT=/caminho/do/android-sdk
bash build.sh
```

Gera `Renova.apk` assinado com chave de debug (`.debug.keystore`, criada na
primeira compilação e reaproveitada para atualizar por cima — ela fica fora do
repositório, veja o `.gitignore`).

## Testes

A lógica pura fica em `Sub.java` (datas, ciclos, totais, filtros, backup) e
`Detect.java` (extrato OFX/CSV, recorrência, notificações), sem depender do
Android, e é testada direto na JVM — 310 testes, rodados também no
[CI](https://github.com/Bmsaoh/renova/actions/workflows/build.yml) a cada push:

```bash
javac -encoding UTF-8 -d /tmp/renova-test \
  src/com/bmsao/renova/I18n.java src/com/bmsao/renova/Sub.java \
  src/com/bmsao/renova/Detect.java \
  src/com/bmsao/renova/Tour.java \
  src/com/bmsao/renova/Cloud.java src/com/bmsao/renova/Update.java \
  tests/SubTest.java tests/DetectTest.java tests/TourTest.java \
  tests/CloudTest.java tests/UpdateTest.java tests/I18nTest.java
java -cp /tmp/renova-test SubTest
java -cp /tmp/renova-test DetectTest
java -cp /tmp/renova-test TourTest
java -cp /tmp/renova-test CloudTest
java -cp /tmp/renova-test UpdateTest
java -cp /tmp/renova-test I18nTest
```

## Estrutura do projeto

```
renova/
├── AndroidManifest.xml      # permissões e componentes
├── build.sh                 # build sem Gradle
├── docs/                    # banner e prévia do README (SVG)
├── res/                     # ícone adaptativo, widget, tema
├── src/com/bmsao/renova/
│   ├── MainActivity.java    # telas, animações e diálogos
│   ├── I18n.java            # idioma português/inglês
│   ├── Sub.java             # modelo + lógica pura + backup JSON
│   ├── Detect.java          # extrato, recorrência e notificações
│   ├── BankListener.java    # leitor de notificações bancárias
│   ├── IconView.java        # ícones desenhados e foto personalizada
│   ├── Reminders.java       # lembretes de vencimento
│   ├── Cloud.java           # envelope do backup na nuvem
│   ├── Update.java          # verificador de atualizações
│   ├── UpdateProvider.java  # serve o APK baixado ao instalador
│   ├── Store.java           # persistência local
│   ├── Tour.java            # tour inicial
│   ├── TourArtView.java     # ilustrações animadas do tour
│   └── RenovaWidget.java    # widget de tela inicial
└── tests/                   # testes JVM da lógica pura
```

## Perguntas frequentes

<details>
<summary><strong>Preciso conectar minha conta bancária?</strong></summary>

Não. A automação usa as notificações que os apps do seu banco já mostram no
celular (com a sua autorização) e/ou o extrato OFX/CSV que você exporta e
importa manualmente. Nenhuma credencial bancária é pedida.

</details>

<details>
<summary><strong>O app funciona sem internet?</strong></summary>

Sim. Cadastro, lembretes, detecção e backup em arquivo funcionam
offline. A rede só entra no verificador de atualizações
(desligável) e o backup na nuvem opcional é um arquivo guardado
pelo seu app de nuvem.

</details>

<details>
<summary><strong>Funciona em quais arquiteturas?</strong></summary>

Todas: ARM, ARM64, x86 e x86_64. O Renova é Java puro, sem bibliotecas
nativas, então um único APK serve para qualquer aparelho com Android 8.0+.

</details>

<details>
<summary><strong>Como levo meus dados para outro celular?</strong></summary>

Em **Ajustes → Backup em arquivo**, exporte o JSON e importe no aparelho novo (dá para
juntar com o que já existe lá ou substituir tudo). Os ícones personalizados
vão junto.

</details>

<details>
<summary><strong>Uma cobrança não foi detectada. E agora?</strong></summary>

Abra uma [issue](https://github.com/Bmsaoh/renova/issues/new/choose) com o
nome do app do banco e o texto da notificação (sem valores que você não
queira expor, se preferir). O reconhecimento é ajustado a partir de exemplos
reais.

</details>

## Roadmap

- [x] Publicar APK nas Releases
- [x] Chave de assinatura fixa nas releases (atualizar por cima sem reinstalar)
- [x] Mais símbolos pré-definidos de ícone
- [x] Diálogo crescendo a partir do card tocado
- [x] Histórico completo de pagamentos
- [x] Visão e previsão no Resumo

Histórico de versões em [CHANGELOG.md](CHANGELOG.md). Quer ajudar? Veja
[CONTRIBUTING.md](CONTRIBUTING.md).

## Licença

[MIT](LICENSE) — use, modifique e distribua livremente, mantendo o aviso de
copyright.

---

<div align="center">

Feito por **Bmsao** · Pacote `com.bmsao.renova`

</div>
