# Pausa

**Limites de tempo por app, uma tela de pausa que faz você querer parar e um relatório mensal do seu uso do celular.** Tudo no aparelho, sem internet e sem conta.

![Android 9+](https://img.shields.io/badge/Android-9%2B-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.2-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4)
![Licença MIT](https://img.shields.io/badge/licen%C3%A7a-MIT-C8A96A)

<p align="center">
  <img src="docs/screenshots/hoje.png" width="270" alt="Tela Hoje: anel com o tempo de tela do dia">
  <img src="docs/screenshots/limites.png" width="270" alt="Tela Limites: blocos de tempo por app">
  <img src="docs/screenshots/pausa.png" width="270" alt="Tela de pausa com respiração guiada e citação">
</p>
<p align="center">
  <img src="docs/screenshots/semana.png" width="270" alt="Últimos 7 dias e apps de hoje">
  <img src="docs/screenshots/editor.png" width="270" alt="Editor de limite com régua">
  <img src="docs/screenshots/relatorio.png" width="270" alt="Relatório mensal">
</p>

---

## Funcionalidades

| Área | O que faz |
|---|---|
| **Hoje** | Anel com o tempo de tela do dia em relação à sua meta, desbloqueios, quantas vezes um limite te segurou e o app mais usado. Gráfico dos últimos 7 dias (toque numa barra para ver o valor) e a lista dos apps de hoje com o progresso de cada limite. |
| **Limites** | Blocos de tempo diários por app, como *Instagram: 15 min por dia*. A régua vai de 5 min a 4 h, com atalhos prontos, sugestões de redes sociais e streaming instaladas, e a lista de apps ordenada pelo uso de hoje. O contador zera à meia-noite. |
| **Tela de pausa** | Aparece quando o tempo acaba. Traz uma respiração guiada, uma de 25 citações (Sêneca, Marco Aurélio e outros), o seu "porquê" escrito por você e quanto aquele ritmo representa num ano: *"121 horas por ano no Instagram, 5 dias inteiros da sua vida"*. |
| **Mais 5 minutos** | Segure o botão por 3 segundos para ganhar 5 minutos, uma vez por dia por app. O **modo rígido** tira essa opção. |
| **Relatório mensal** | Total e média do mês, uma comparação em perspectiva ("você passou 1,9 dias inteiros com o celular na mão"), gráfico dia a dia, dias na meta, fim de semana contra dias úteis, o dia mais leve e o mais intenso, e o ranking dos apps. No início de cada mês chega uma notificação com o resumo do mês anterior. |
| **Ajustes** | Meta diária de tela, modo rígido, o seu "porquê" e o estado de cada permissão, com atalho direto para ativar. |

## Como funciona o bloqueio

O Pausa **não depende da Acessibilidade nem das opções de desenvolvedor**. Ele usa um vigia próprio:

```
serviço em primeiro plano (notificação discreta "Seus limites estão ativos")
  └─ com a tela ligada, a cada ~1 s lê os eventos do UsageStatsManager
       └─ app limitado em primeiro plano?
            ├─ tempo usado = uso do dia (recalculado a cada 30 s) + tempo desde que abriu
            ├─ falta 1 min  ─► aviso rápido na tela
            └─ acabou       ─► abre a tela de pausa por cima do app
```

- A tela de pausa abre por cima de qualquer app graças à permissão **Aparecer sobre outros apps**.
- Com a tela desligada, o vigia para de consultar e não gasta bateria.
- Ele volta sozinho depois de reiniciar o celular ou atualizar o app.
- A **Acessibilidade** continua disponível como acelerador opcional, que detecta a troca de app na hora. Não é obrigatória.

O tempo de uso vem dos eventos brutos do `UsageStatsManager`, pelo mesmo princípio do Bem-estar digital. Launchers e a interface do sistema não contam. O Android guarda esses eventos por poucos dias, então o Pausa salva um resumo diário num banco local (Room) a cada 4 horas e sempre que o app abre. Assim os relatórios mensais não se perdem.

## Privacidade

- O app **não declara a permissão `INTERNET`**, então não consegue enviar nada para lugar nenhum. Para conferir no APK:
  ```bash
  aapt2 dump permissions app/build/outputs/apk/release/app-release.apk
  ```
- Sem conta, anúncios, analytics nem SDKs de terceiros.
- O backup está desligado (`allowBackup="false"`): os dados não vão para a nuvem.
- O Pausa só sabe **qual app** está aberto e por quanto tempo. Ele não lê o conteúdo da tela, mensagens nem notificações.

## Requisitos

- Celular com Android 9 (API 28) ou mais novo.
- Para compilar: JDK 17+ e o Android SDK com a plataforma 36. O Gradle wrapper já vem no repositório.

## Compilar e instalar

```bash
git clone https://github.com/DenisLindner/Pausa.git
cd Pausa
echo "sdk.dir=$HOME/Android/Sdk" > local.properties   # caminho do seu Android SDK

./gradlew assembleRelease
adb install -r app/build/outputs/apk/release/app-release.apk
```

Também dá para copiar o APK para o celular e abrir. É preciso permitir "instalar apps desconhecidos".

Rodar os testes:

```bash
./gradlew testDebugUnitTest
```

> O build de release passa pelo R8 e fica com cerca de 3 MB. Como é um app pessoal instalado por sideload, ele é assinado com a chave de debug local. Para distribuir, configure sua própria `signingConfig` em `app/build.gradle.kts`.

## Primeiro uso

Na primeira abertura, o Pausa pede, uma de cada vez:

1. **Acesso ao uso:** para medir o tempo em cada app.
2. **Aparecer sobre outros apps:** para a tela de pausa abrir por cima do app bloqueado.
3. **Bateria sem restrições:** para o sistema não encerrar o vigia. É importante na Samsung, Xiaomi e outros fabricantes que fecham apps em segundo plano.
4. **Notificações:** para o aviso do relatório mensal.

Nenhuma delas exige as opções de desenvolvedor ou o computador. Se alguma for desligada depois, a tela de Limites mostra um aviso com atalho para reativar.

## Estrutura

```
app/src/main/java/com/denlide/pausa/
├── PausaApp.kt      Application, canais de notificação e agendamento
├── block/           Vigia em primeiro plano, tela de pausa, religar no boot
│                    e acessibilidade opcional
├── data/            Room (limites, uso diário, pausas), leitura do UsageStats,
│                    preferências, lista de apps e citações
├── work/            SnapshotWorker: resumo diário e notificação do relatório
└── ui/              Activity, ViewModel, tema, componentes e telas (Compose)
    ├── components/
    ├── screens/     Hoje, Limites, Relatórios e Ajustes
    └── theme/
```

## Stack

Kotlin 2.2, Jetpack Compose (Material 3), Room, WorkManager e Coroutines/Flow. Os gráficos, o anel e a régua são desenhados com `Canvas`, sem bibliotecas de gráficos. A tipografia usa [Instrument Serif](https://github.com/Instrument/instrument-serif) nos títulos e números e [Inter](https://github.com/rsms/inter) no texto.

## Licença

Código sob a [licença MIT](LICENSE) © 2026 Denis Lindner.

As fontes Instrument Serif e Inter são distribuídas sob a SIL Open Font License 1.1. Os textos das licenças estão em [`docs/fontes/`](docs/fontes).
