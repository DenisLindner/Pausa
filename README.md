# Pausa

Monitor de tempo de tela e bloqueador de apps para Android, **100% local**.
Sem permissão de internet, sem conta, sem anúncios e sem backup em nuvem: seus dados nunca saem do celular.

![Android 10+](https://img.shields.io/badge/Android-10%2B-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.2-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4)
![Licença MIT](https://img.shields.io/badge/licen%C3%A7a-MIT-8B7CFF)

---

## Funcionalidades

| Área | O que faz |
|---|---|
| **Hoje** | Tempo de tela total, anel por app, desbloqueios, aberturas, hora de pico e uso hora a hora. Permite navegar pelos dias anteriores. |
| **Histórico** | Visões de semana, mês, trimestre, semestre e ano. Mostra a variação em relação ao período anterior (no total e por app), o dia mais intenso, o mais leve e a média por dia da semana. |
| **Resumo mensal** | Compara cada mês com os 5 anteriores. Envia uma notificação no início do mês, e cita o trimestre ou o semestre quando eles terminam. |
| **Retrospectiva anual** | Resumo do ano em stories, no estilo Spotify Wrapped: horas totais, app do ano, top 5, mês a mês, dia da semana, desbloqueios e comparação com o ano anterior. Aparece em dezembro e janeiro, e pode ser aberta a qualquer momento pela visão "Ano". |
| **Limites** | Limite diário por app, com aviso 5 minutos antes e tela de bloqueio quando o tempo acaba. |
| **Foco** | Bloqueio imediato (25 min, 1 h, 2 h ou sem prazo) ou por agendamento (dias da semana e horário, inclusive atravessando a meia-noite). |
| **Tela de bloqueio** | Exibe uma citação de um pensador sobre hábito, vício e tempo, como Sêneca, Epicteto, Jung ou Pascal. |
| **Navegadores** | Aparecem só com o tempo total de uso. O Pausa não lê nem guarda os sites visitados. |
| **Detalhe do app** | Gráfico de 7 dias, média diária, limite e inclusão no Foco. |
| **Exportar** | Histórico completo em CSV, salvo onde você escolher. |

## Privacidade

- O app **não declara a permissão `INTERNET`**, então não consegue enviar dados para lugar nenhum. Para conferir no APK:
  ```bash
  aapt2 dump permissions app/build/outputs/apk/release/app-release.apk
  ```
- O backup está desligado (`allowBackup="false"`) e as regras de extração excluem tudo. Nada vai para o backup do Google nem é copiado entre aparelhos.
- O serviço de acessibilidade só recebe **qual app** está em primeiro plano. Ele não lê o conteúdo da tela, textos, URLs nem notificações.
- O app não tem SDKs de terceiros, analytics nem crash reporting.

Os detalhes estão em [docs/PRIVACIDADE.md](docs/PRIVACIDADE.md).

## Requisitos

- Android 10 (API 29) ou mais recente.
- Para compilar: JDK 17+ e Android SDK com a plataforma 36. O Gradle wrapper já vem no repositório.

## Compilar e instalar

```bash
git clone https://github.com/DenisLindner/Pausa.git
cd Pausa
echo "sdk.dir=$HOME/Android/Sdk" > local.properties   # caminho do seu Android SDK

./gradlew assembleRelease
adb install -r app/build/outputs/apk/release/app-release.apk
```

O build de release passa pelo R8 e fica com cerca de 3 MB. Como é um app pessoal instalado por sideload, ele é assinado com a chave de debug local. Para distribuir, configure sua própria `signingConfig` em `app/build.gradle.kts`.

## Primeiro uso no celular

1. Abra o Pausa e toque em **Permitir acesso ao uso**.
2. Em **Ajustes → Serviço de bloqueio**, ative o Pausa em Acessibilidade. Isso é necessário para os limites e o Foco.
   - Se aparecer **"Configuração restrita"** (Android 13+, em apps instalados fora da Play Store), vá em Info do app → ⋮ → **Permitir configurações restritas** e tente de novo.
3. Permita as notificações. Elas são usadas para o aviso de 5 minutos e para os resumos.
4. Em alguns fabricantes (Samsung, Xiaomi etc.), desative a otimização de bateria do Pausa para o sistema não encerrar o serviço.

## Como funciona

- **Tempo de uso**: calculado a partir dos eventos brutos do `UsageStatsManager`, com o mesmo princípio do Bem-estar digital. Launchers e a interface do sistema são ignorados.
- **Histórico ilimitado**: o Android guarda os eventos por cerca de 7 dias. O Pausa salva um resumo diário em SQLite local, sincronizado pelo WorkManager a cada 6 horas e sempre que o app abre. Assim o histórico cresce sem limite.
- **Bloqueio**: quando um app limitado ou bloqueado vem para a frente, o serviço de acessibilidade volta para a tela inicial e abre a tela de bloqueio. Um timer reavalia o app no momento exato em que o limite acaba, mesmo que você continue usando o app.

A arquitetura completa está em [docs/ARQUITETURA.md](docs/ARQUITETURA.md).

## Estrutura

```
app/src/main/java/app/pausa/
├── PausaApp.kt      Application, WorkManager e notificações
├── block/           Serviço de acessibilidade e tela de bloqueio
├── data/            Leitura de uso, SQLite, configurações, análises e citações
└── ui/              Tema, componentes, diálogos e telas (Compose)
    └── screens/
```

## Stack

Kotlin 2.2, Jetpack Compose (Material 3), Navigation Compose, WorkManager, SQLite (`SQLiteOpenHelper`) e Coroutines/Flow.
O app não usa injeção de dependência, Room nem bibliotecas de gráficos. Os gráficos são desenhados com `Canvas`.

## Licença

[MIT](LICENSE) © 2026 Denis Lindner
