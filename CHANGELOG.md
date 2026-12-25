# Changelog

Todas as mudanças relevantes do Kadra (antes Renova), da mais recente
para a mais antiga.
O formato segue o [Keep a Changelog](https://keepachangelog.com/pt-BR/1.1.0/)
e as versões seguem o [Versionamento Semântico](https://semver.org/lang/pt-BR/).

## [1.19.1] — 2026-12-25

### Corrigido

- O ícone novo do Kadra não tinha ido na 1.19.0: o app já se
  chamava Kadra, mas o ícone no launcher continuava o antigo.
  Agora o K aparece de verdade.

## [1.19.0] — 2026-12-25

### Alterado

- **O Renova agora é Kadra.** O nome mudou para não confundir com
  outros apps que já se chamavam Renova. É o mesmo app: suas
  assinaturas, histórico e backups continuam onde estavam, a
  assinatura do APK é a mesma e a atualização instala por cima,
  sem perder dados. O identificador interno do app foi mantido
  justamente para isso — só o nome e o ícone mudaram.


### Adicionado

- Reserva para cobranças grandes no Resumo: quanto guardar por mês
  para os planos trimestrais, semestrais e anuais não pesarem de
  uma vez, com a lista do que compõe a reserva e um interruptor
  para contar a reserva no orçamento.
- Exportar tudo em Ajustes: um único arquivo .zip com o backup
  (para importar de volta), o CSV de assinaturas e o CSV de
  pagamentos. Bom para trocar de celular ou guardar tudo junto.

### Melhorado

- Reconhecimento de serviços na automação: mais serviços conhecidos
  de streaming, música, nuvem, jogos e apps são identificados pelo
  nome e pela categoria na cobrança detectada, sem afrouxar os
  filtros que ignoram códigos, saldos e propagandas.
- Tour inicial atualizado de 5 para 6 passos, cobrindo o app
  atual: alerta de fim de teste grátis e de duplicada, widget e
  resumo mensal, reajuste programado, divisão de assinatura,
  pausar até uma data, relatório CSV, tema, idioma, biometria e
  atualização pelo próprio app.
- Site com perguntas frequentes sobre conta, internet, permissões,
  Play Protect, atualizações e para onde vão os dados.
- Ajustes reorganizados em grupos (Aparência, Segurança,
  Automação e lembretes, Seus dados e Sobre o app), com entradas
  mais compactas para achar cada opção com menos rolagem.
- Espaçamento consistente entre as abas: Assinaturas e Resumo
  ganharam o mesmo ritmo compacto dos Ajustes, com mais conteúdo
  visível sem rolar e sem encolher fontes ou botões.
- Desfazer ao excluir ou cancelar uma assinatura: depois da
  confirmação, uma barra com "Desfazer" aparece por alguns
  segundos e restaura a assinatura completa, com histórico.
- Estados vazios cuidados: o Resumo sem assinaturas e a busca ou
  filtro sem resultado explicam o que fazer e oferecem a ação
  certa, em vez de mostrar zeros ou uma linha seca.
- Tela Sobre de verdade, com logo, versão, licença MIT, resumo de
  privacidade e links para o site e o código no GitHub.
- Transição curta e discreta ao trocar de aba, na direção da
  troca, respeitando a configuração de reduzir movimento.
- Revisão de textos em português e inglês: horários, plurais e
  descrições de privacidade consistentes nos dois idiomas.

## [1.18.0] — 2026-12-24

### Adicionado

- Reajuste programado: cadastre o novo valor e a data em que ele
  começa a valer. O Renova avisa 3 dias antes e troca o valor
  sozinho na data, sem mexer no histórico.
- Resumo mensal por notificação: no dia 1º, às 9h, quanto você
  pagou em assinaturas no mês anterior e como isso compara com o
  mês retrasado. Dá para desligar em Ajustes → Lembretes.
- Pausar até uma data: ao pausar, escolha uma data de retorno.
  Na data, o Renova pergunta se quer reativar — nunca reativa
  sozinho.
- Dividir assinatura: informe com quantas pessoas o valor é
  dividido e os totais passam a usar só a sua parte.
- Relatório CSV em Ajustes: salve suas assinaturas ou os pagamentos
  do histórico como arquivo CSV para abrir em planilha, com valores
  prontos para somar e datas no formato ano-mês-dia. Suas notas não
  entram no arquivo.
- Widget compacto: uma versão menor do widget, só com a próxima
  cobrança e o total por mês.

### Melhorado

- Acessibilidade: alvos de toque maiores, descrições para leitor
  de tela e textos que acompanham a fonte grande do sistema sem
  cortar.

## [1.17.1] — 2026-12-24

### Adicionado

- Atalhos ao segurar o ícone do Renova na tela inicial:
  "Nova assinatura", "Resumo" e "Próxima cobrança", direto para
  a tela certa, respeitando o bloqueio por biometria.
- Alerta de fim de teste grátis: 2 dias antes de o teste acabar,
  às 9h, o Renova avisa quanto passará a cobrar e quando, para
  dar tempo de cancelar antes da primeira cobrança.
- Aviso de possível duplicada ao cadastrar: se o nome for
  parecido com uma assinatura que você já tem, o app pergunta
  antes de salvar. É só um aviso — quem paga duas da mesma
  confirma em "Cadastrar mesmo assim" e fica com as duas.

## [1.17.0] — 2026-12-24

### Adicionado

- Inglês completo: o Renova agora fala português e inglês,
  incluindo telas, diálogos, tour, notificações, widget e o
  resumo compartilhado. Por padrão ele acompanha o idioma do
  Android (português quando o aparelho está em português, inglês
  nos demais idiomas) e dá para forçar em Ajustes → Idioma.
  Datas, valores e percentuais seguem o formato do idioma, e
  seus dados e backups continuam os mesmos nos dois idiomas.
- Avisos dentro do app antes das permissões mais sensíveis:
  ao ativar a leitura de notificações do banco, ao permitir
  instalar a atualização e ao permitir os avisos de vencimento,
  um diálogo curto explica para que a permissão serve, o que
  ela não faz e que dá para recusar — incluindo o possível
  aviso do Play Protect e as "configurações restritas" no
  Android 13+. O aviso dos lembretes aparece uma única vez.

## [1.16.1] — 2026-12-24

### Adicionado

- Atualização direto pelo app: quando houver versão nova, o aviso
  e Ajustes → Atualizações ganham o botão "Baixar e atualizar",
  que baixa o APK oficial da release no GitHub com progresso e
  abre o instalador do Android para confirmar a instalação por
  cima, mantendo seus dados. Abrir a release no navegador
  continua como alternativa. A permissão de instalar aplicativos
  só é pedida ao tocar em atualizar, e o app só baixa do endereço
  oficial da release — se o arquivo não tiver a assinatura
  oficial, o próprio Android recusa a instalação. O aviso de
  nova versão e Ajustes → Atualizações também mostram as
  novidades da versão, vindas das notas da release, para você
  decidir atualizar sabendo o que muda.

## [1.16.0] — 2026-12-24

### Adicionado

- Tema claro, escuro ou do sistema em Ajustes → Tema, aplicado no
  app inteiro. Quem já usa continua no escuro até trocar.
- Compartilhar resumo em Ajustes: prévia do texto e envio como
  texto ou imagem com total por mês e por ano, assinaturas ativas,
  próxima cobrança e maiores categorias. Notas e formas de
  pagamento não entram no resumo.
- Bloqueio opcional por biometria em Ajustes → Biometria: ao abrir
  o Renova, pede digital, rosto ou a senha do aparelho. Ligar e
  desligar também pedem confirmação.

### Alterado

- A imagem de compartilhamento e o tour inicial agora mostram a
  logo oficial do Renova, a mesma do ícone do app.

## [1.15.0] — 2026-12-24

### Adicionado

- Ações na notificação de vencimento: marcar como paga, adiar por
  3 horas ou lembrar amanhã às 9h, sem abrir o app. Ações de uma
  cobrança já paga ou editada são ignoradas.
- Widget maior com as próximas três cobranças e o total por mês;
  tocar numa cobrança abre direto os detalhes dela.

## [1.14.1] — 2026-12-24

### Alterado

- Tour inicial atualizado de 4 para 5 passos: totais e orçamento,
  cadastro e histórico, lembretes e calendário, gráfico e previsão,
  automação e backup. Ilustrações animadas novas para orçamento,
  histórico, calendário, gráfico/previsão e backup.

## [1.14.0] — 2026-12-24

### Adicionado

- Visão e previsão na aba Resumo: orçamento mensal editável com
  alerta perto ou acima do limite, gráfico dos pagamentos detalhados
  dos últimos 12 meses, previsão de cobranças para 30, 60 e 90 dias,
  calendário de vencimentos com navegação entre meses e toque no dia,
  assinaturas mais caras e total mensal por forma de pagamento.

## [1.13.0] — 2026-12-24

### Adicionado

- Histórico completo de pagamentos por assinatura: registrar
  pagamentos anteriores, editar ou excluir lançamentos, ver todos
  agrupados por ano com total anual e variação de preço desde o
  primeiro lançamento.
- Desfazer o último "marcar como paga", restaurando o lançamento,
  os totais, a próxima data de cobrança e o teste grátis anterior.
- O histórico detalhado passou a guardar até 600 lançamentos e o
  estado do desfazer também vai no backup.

## [1.12.0] — 2026-12-23

### Adicionado

- Histórico de pagamentos por assinatura nos detalhes (últimos 6,
  guardados os 60 mais recentes, incluídos no backup).
- Cobrança detectada com valor diferente avisa o reajuste e, ao
  confirmar, atualiza o valor cadastrado.

## [1.11.0] — 2026-12-23

### Adicionado

- Mais 8 símbolos de ícone (casa, carro, comida, saúde, viagem,
  trabalho, pet e café), totalizando 20.
- Diálogos de detalhes e ações crescem a partir do card tocado.

## [1.10.0] — 2026-12-23

### Adicionado

- Verificador de atualizações automático (1 vez por dia, pode
  desligar em Ajustes → Atualizações): consulta a release mais
  recente no GitHub e avisa se houver versão nova. A permissão de
  internet voltou só para isso; nenhum dado é enviado.

## [1.9.1] — 2026-12-23

### Alterado

- O botão de adicionar assinatura aparece só na aba Assinaturas.

## [1.9.0] — 2026-12-23

### Alterado

- Nova aba Ajustes: Automação, Backup na nuvem, Backup em arquivo,
  Tour inicial e Sobre saíram do Resumo, que ficou só com os
  números (totais, categorias e próximas cobranças).

## [1.8.1] — 2026-12-23

### Alterado

- Backup na nuvem simplificado: ficou só o arquivo na nuvem pelo
  seletor do Android (Drive/OneDrive/Dropbox), com salvamento
  automático e restauração apontando para o arquivo existente.
  O login direto foi retirado da interface e a permissão de
  internet, removida.

## [1.8.0] — 2026-12-23

### Adicionado

- Backup na nuvem: login no Google Drive, OneDrive e Dropbox
  (OAuth com PKCE, escopo só da pasta privada do app, tokens cifrados
  no Android Keystore), salvamento automático ao alterar assinaturas
  e restauração ao trocar de aparelho. O login direto precisa do ID
  de cliente de cada serviço em `CloudConfig.java` (registro gratuito
  do desenvolvedor, passo a passo no arquivo).
- Arquivo na nuvem pelo seletor do Android (Drive/OneDrive/Dropbox),
  sem login no app: o Renova mantém o backup atualizado no local
  escolhido e restaura dele.

### Alterado

- O app passou a ter permissão de internet, usada só para o backup na
  nuvem opcional. Sem conectar nada, continua tudo no aparelho.

## [1.7.0] — 2026-12-23

### Adicionado

- Tour inicial animado em 4 passos para quem abre o app pela primeira
  vez: o app pergunta antes se a pessoa quer fazer o tour, dá para
  pular, voltar, arrastar entre os passos e rever depois na aba Resumo.
  No fim, o tour já abre o cadastro da primeira assinatura.

## [1.6.0] — 2026-12-21

Primeira versão publicada nas
[Releases](https://github.com/Bmsaoh/kadra/releases/tag/v1.6.0), com APK
para baixar e instalar (Android 8.0+).

### Adicionado

- Háptica de confirmação ao marcar como paga, salvar e excluir.
- Respeito à configuração "remover animações" do Android.
- Workflow de release no GitHub Actions: testes + compilação + publicação do
  APK com um clique.

### Alterado

- Animações refinadas: a entrada em cascata e a contagem do total acontecem
  só na abertura (ou quando o valor muda); trocar de aba usa um fade rápido;
  diálogos fecham encolhendo suavemente.

## Versões anteriores — dezembro de 2026

- **1.5.x** — Animações fluidas em todo o app (cascata, contagem do total,
  diálogos com pop, resposta ao toque, formulário deslizando), remoção do
  cabeçalho superior e correções de uma auditoria de segurança/ANR (backup
  automático desligado, leitura de arquivos em segundo plano).
- **1.4.x** — Ícones personalizáveis por assinatura: letra inicial, 12
  símbolos desenhados ou foto da galeria, com correção de rotação EXIF e
  preservação do formulário ao voltar do seletor de foto.
- **1.3.x** — Automação gratuita de cobranças: leitor de notificações
  bancárias (incluindo Google Play e Pix Automático) e importação de extrato
  OFX/CSV com detecção de recorrência. Diálogos refeitos no visual do app.
- **1.2.0** — Redesign da interface na identidade violeta/menta do ícone:
  total mensal em destaque, próxima cobrança em card próprio, busca e
  filtros em pílulas, resumo em grade com barras por categoria.
- **1.1.x** — Widget de tela inicial com próxima cobrança e total do mês;
  ícone oficial (R facetado violeta/menta sobre branco).
- **1.0.x** — Lançamento: cadastro completo de assinaturas com ciclos,
  lembretes de vencimento, aba de resumo, backup JSON e funcionamento
  totalmente offline, sem internet e sem servidor.

[1.6.0]: https://github.com/Bmsaoh/kadra/releases/tag/v1.6.0
