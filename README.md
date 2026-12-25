<div align="center">

<img src="docs/banner.svg" alt="Kadra — suas assinaturas sob controle, sem conectar conta bancária" width="100%">

[![Build](https://github.com/Bmsaoh/kadra/actions/workflows/build.yml/badge.svg)](https://github.com/Bmsaoh/kadra/actions/workflows/build.yml)
[![Release](https://img.shields.io/github/v/release/Bmsaoh/kadra?label=release&color=8B5CF6)](https://github.com/Bmsaoh/kadra/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/Bmsaoh/kadra/total?label=downloads&color=34E6AA&cacheSeconds=3600)](https://github.com/Bmsaoh/kadra/releases)
[![Licença](https://img.shields.io/github/license/Bmsaoh/kadra?color=151A24&cacheSeconds=3600)](LICENSE)
![Android 8.0+](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white)

**[Português](README.md) · [English](README.en.md)**

[![Baixar APK](https://img.shields.io/badge/Baixar%20APK-Android%208.0%2B-8B5CF6?style=for-the-badge&logo=android&logoColor=white)](https://github.com/Bmsaoh/kadra/releases/latest)

[Site](https://bmsaoh.github.io/kadra/) · [Funcionalidades](#funcionalidades) ·
[Automação](#como-a-automação-funciona) · [Privacidade](#privacidade) ·
[Instalação](#instalação) · [Compilar](#compilar)

</div>

---

App Android de gerenciamento de assinaturas: saiba quanto você paga por mês,
quando cada cobrança vence e seja avisado antes — com detecção automática
gratuita de cobranças, sem conta, sem servidor e com backup opcional no
Google Drive, OneDrive ou Dropbox. APK de ~185 KB, Java puro, sem bibliotecas
de terceiros e sem código nativo: um único APK para todas as arquiteturas.

> [!NOTE]
> O Kadra antes se chamava Renova. É o mesmo app, com nome novo para não
> confundir com outros apps: seus dados, a assinatura do APK e a
> atualização por cima continuam funcionando.

<div align="center">
<img src="docs/screenshots/pt-1.png" alt="Tela Assinaturas do Kadra" width="31%">
<img src="docs/screenshots/pt-2.png" alt="Tela Resumo do Kadra" width="31%">
<img src="docs/screenshots/pt-3.png" alt="Tela Ajustes do Kadra" width="31%">
<br>
<sub>Capturas da interface com dados fictícios de exemplo.</sub>
</div>

## Funcionalidades

| Área | O que faz |
| --- | --- |
| **Cadastro** | Nome, valor, ciclo (semanal a anual), próxima cobrança, categoria, forma de pagamento, status, teste grátis, divisão com outras pessoas (totais usam sua parte), reajuste programado com aviso 3 dias antes, pausa até uma data, cor, notas e ícone — letra inicial, 20 símbolos desenhados ou foto da galeria |
| **Resumo** | Total por mês e por ano, próximas cobranças, orçamento mensal com alerta, reserva mensal para cobranças trimestrais/semestrais/anuais, gráfico dos últimos 12 meses, previsão de 30/60/90 dias, calendário de vencimentos, assinaturas mais caras, gasto por categoria e por forma de pagamento |
| **Histórico** | Marcar como paga avança um ciclo mantendo o dia âncora (31/jan → 28/fev → 31/mar) e pode ser desfeito; registre, edite ou exclua pagamentos anteriores, agrupados por ano, com variação de preço |
| **Lembretes e widget** | Notificação às 9h, no dia ou 1, 3 ou 7 dias antes, com botões para marcar como paga, adiar 3 horas ou lembrar amanhã, alerta 2 dias antes do fim do teste grátis, resumo mensal no dia 1º (desligável em Ajustes → Lembretes); widgets com as próximas três cobranças ou compacto só com a próxima, e o total do mês; atalhos ao segurar o ícone (nova assinatura, resumo, próxima cobrança) e aviso de possível duplicada ao cadastrar |
| **Automação** | Leitor de notificações bancárias + importação de extrato OFX/CSV com detecção de recorrência e reconhecimento de serviços conhecidos pelo nome/categoria, sem conectar conta bancária |
| **Backup** | Exportar e importar em JSON (juntar ou substituir), ou arquivo de backup na sua nuvem pelo seletor do Android, com salvamento automático e restauração ao trocar de aparelho; relatório CSV de assinaturas e pagamentos para planilha e "Exportar tudo" (.zip com backup + CSVs) |
| **Atualizações** | Verificador de novas versões nas releases do GitHub (desligável), mostrando as novidades e baixando/instalando direto pelo app ou pelo navegador |
| **Aparência e idioma** | Tema claro, escuro ou do sistema; português e inglês no app inteiro, seguindo o idioma do Android ou o escolhido em Ajustes |
| **Extras** | Compartilhar resumo como texto ou imagem, bloqueio opcional por biometria, tour inicial animado de 6 passos e animações com háptica |

## Como a automação funciona

Sem conectar conta bancária e sem pagar nada, de dois jeitos:

1. **Notificações do banco** — com a sua autorização, o Kadra lê apenas
   notificações de apps bancários conhecidos (Nubank, Inter, Itaú, Mercado
   Pago, Google Play e outros) e sugere confirmar o pagamento da assinatura
   correspondente, avisando se o valor mudou, ou adicionar uma nova. Códigos
   de verificação, saldos e propagandas são ignorados.
2. **Extrato OFX/CSV** — importe o extrato do seu banco e o app encontra
   cobranças recorrentes, sugerindo o cadastro com valor, ciclo e próxima
   data estimados.

> [!NOTE]
> Em aparelhos com Android 13+, apps instalados fora da Play Store podem
> precisar liberar "configurações restritas" para o acesso a notificações:
> Configurações → Apps → Kadra → ⋮ → Permitir configurações restritas.

## Privacidade

- Suas assinaturas, extrato importado e cobranças detectadas ficam **no
  aparelho**; não há conta nem servidor do Kadra, e o backup automático do
  Android fica desligado.
- A internet só é usada pelo **verificador de atualizações** (desligável em
  Ajustes), que consulta a release mais recente no GitHub e, se você tocar em
  "Baixar e atualizar", baixa o APK oficial de lá, sem enviar dado nenhum.
- A leitura de notificações é opcional e restrita a apps bancários conhecidos
  — o filtro por pacote acontece antes de qualquer texto ser lido.
- Antes das permissões mais sensíveis (ler notificações do banco, instalar a
  atualização e avisos de vencimento), o app mostra um aviso curto explicando
  para que cada uma serve e que dá para recusar. A permissão de instalar só é
  pedida ao tocar em "Baixar e atualizar", sempre com a sua confirmação na
  tela do Android.

## Instalação

1. Baixe o APK na página da
   [**release mais recente**](https://github.com/Bmsaoh/kadra/releases/latest).
2. Abra o arquivo e permita a instalação de apps desconhecidos, se o Android
   pedir.
3. Pronto — não precisa criar conta nem conectar nada. Nas próximas versões,
   o próprio app avisa mostrando as novidades e oferece atualizar direto por
   ele, mantendo seus dados.

> [!NOTE]
> O **Play Protect** pode avisar ou tentar bloquear a instalação: ele trata o
> acesso a notificações (usado pela automação) como permissão sensível em apps
> fora da Play Store. Isso não significa que o Kadra seja vírus — o código é
> aberto e o APK oficial vem das releases deste repositório, sempre com a
> mesma assinatura. Se o aviso aparecer, confira se o arquivo veio da release
> oficial e use "instalar mesmo assim", quando oferecido; se o bloqueio
> persistir, pause a verificação do Play Protect só durante a instalação
> (Play Store → perfil → Play Protect → engrenagem) e ligue de volta em
> seguida.

Requer **Android 8.0 (API 26) ou superior**.

## Compilar

Sem Gradle: o build é `aapt2 + javac + d8 + zipalign + apksigner`, direto do
Android SDK. Pré-requisitos: JDK 17 e Android SDK com `platforms;android-34`
e `build-tools;34.0.0`.

```bash
export JAVA_HOME=/caminho/do/jdk17
export ANDROID_SDK_ROOT=/caminho/do/android-sdk
bash build.sh
```

Gera `Kadra.apk` assinado com chave de debug (`.debug.keystore`, criada na
primeira compilação e fora do repositório). A lógica pura é testada direto na
JVM — 516 testes, rodados também no
[CI](https://github.com/Bmsaoh/kadra/actions/workflows/build.yml) a cada push.

Histórico de versões em [CHANGELOG.md](CHANGELOG.md). Quer ajudar? Veja
[CONTRIBUTING.md](CONTRIBUTING.md).

## Licença

[MIT](LICENSE) — use, modifique e distribua livremente, mantendo o aviso de
copyright.

---

<div align="center">

Feito por **Bmsao**

</div>
