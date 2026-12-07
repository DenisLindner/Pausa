# Arquitetura

O Pausa é um app de um único módulo, pensado para ser pequeno e fácil de ler. Cerca de 3.600 linhas de Kotlin, sem DI, sem Room e sem bibliotecas de gráficos.

```
┌──────────────────────────── UI (Compose) ────────────────────────────┐
│ Hoje · Histórico · Limites · Foco · Detalhe do app · Ajustes          │
│ Retrospectiva · Onboarding                                            │
└──────────────┬──────────────────────────────┬─────────────────────────┘
               │                              │
        Insights / History               Store (StateFlow<Config>)
               │                              │
   UsageReader ◄── UsageStatsManager      Db (SQLite) ◄── SharedPreferences
               │                              ▲
               └────────── Db (day_app) ──────┘
                                              │
   BlockerService (acessibilidade) ───────────┘──► BlockActivity
   SyncWorker (WorkManager, 6 h) ──► History.sync ──► Notifier.digests
```

## Pacotes

### `data/`

| Arquivo | Responsabilidade |
|---|---|
| `UsageReader.kt` | Converte os eventos do `UsageStatsManager` em sessões e gera o `DayUsage` (tempo e aberturas por app, desbloqueios e uso por hora). |
| `Db.kt` | `SQLiteOpenHelper` com as tabelas de configuração e os agregados diários. |
| `History.kt` | Junta os dados vivos do sistema com os salvos no banco, mantém um cache dos dias passados e sincroniza os últimos 7 dias. |
| `Insights.kt` | Períodos (semana, mês, trimestre, semestre, ano), resumos com comparação e a retrospectiva anual. |
| `Store.kt` | Estado de configuração observável: limites, apps do Foco, agendamentos e prazo do Foco manual. |
| `Apps.kt` | Nomes e ícones dos apps, com cache LRU de bitmaps de 144 px. Também lista apps abríveis e launchers. |
| `Perms.kt` | Consulta e abre as telas das três permissões (uso, acessibilidade e notificações). |
| `Quotes.kt` | Citações exibidas na tela de bloqueio. |

### `block/`

| Arquivo | Responsabilidade |
|---|---|
| `BlockerService.kt` | Serviço de acessibilidade. Decide se o app em primeiro plano deve ser bloqueado, avisa 5 min antes do limite e agenda a reavaliação. |
| `BlockActivity.kt` | Tela de bloqueio em tela cheia, fora dos recentes, com a citação. |

### `ui/`

`Theme.kt` (paleta escura e tipografia), `Components.kt` (cards, linhas de app, gráficos em `Canvas`: rosca, barras por hora e barras por dia), `Dialogs.kt` (seletor de apps, limite e agendamento), `PeriodText.kt` (formatação em pt-BR) e `MainActivity.kt` (navegação, barra inferior flutuante e deep links). As telas ficam em `ui/screens/`.

## Cálculo do tempo de uso

`UsageReader.read(ctx, date, now)` lê os eventos a partir de 3 horas antes da meia-noite. Assim, uma sessão que começou no dia anterior é cortada corretamente na meia-noite.

- `ACTIVITY_RESUMED` abre uma sessão. `ACTIVITY_PAUSED`/`STOPPED` a fecham.
- `SCREEN_NON_INTERACTIVE` e `DEVICE_SHUTDOWN` fecham todas as sessões abertas.
- `KEYGUARD_HIDDEN` conta um desbloqueio.
- Uma reabertura do mesmo app em menos de 2 segundos não conta como nova abertura. Isso evita contagem dupla em trocas de activity.
- Launchers e `com.android.systemui` são ignorados.

O resultado é o tempo em primeiro plano, a mesma métrica do Bem-estar digital. O sistema não expõe as URLs dos navegadores, e o Pausa também não tenta obtê-las.

## Persistência

O Android mantém os eventos detalhados por cerca de 7 dias. Para ter histórico de meses e anos, o Pausa guarda um agregado por dia:

```sql
limits(pkg TEXT PRIMARY KEY, minutes INTEGER)
focus_apps(pkg TEXT PRIMARY KEY)
schedules(id INTEGER PRIMARY KEY, days INTEGER, start_min INTEGER, end_min INTEGER, enabled INTEGER)
day_app(day INTEGER, pkg TEXT, ms INTEGER, opens INTEGER, PRIMARY KEY(day, pkg))
day_stats(day INTEGER PRIMARY KEY, unlocks INTEGER)
```

- `day` é o epoch day (`LocalDate.toEpochDay()`).
- `schedules.days` é uma máscara de bits: segunda é o bit 0 e domingo é o bit 6.
- Na fusão entre o dado vivo e o salvo, vence o que tem o **maior total**. Assim, um dia que já saiu da janela do sistema não é sobrescrito por dados incompletos.
- O prazo do Foco manual fica em `SharedPreferences` (`focus_until`), junto com as marcas de qual resumo já foi notificado.

## Análises

`Period(type, start)` representa uma janela de datas e sabe calcular `end`, `prev`, `next` e `current()`. A semana é uma janela móvel dos últimos 7 dias, até hoje.

`Insights.summary(period)` gera um `Summary` com os totais diários, o total por app e os desbloqueios, além de métricas derivadas: média, dia mais intenso, dia mais leve (sem contar hoje, que ainda está em andamento) e média por dia da semana. As comparações usam o mesmo cálculo para `period.prev`.

`Insights.wrapped(year)` monta a retrospectiva. A comparação com o ano anterior só aparece quando existem pelo menos 30 dias registrados nele.

## Bloqueio

1. O serviço recebe `TYPE_WINDOW_STATE_CHANGED` com o pacote em primeiro plano. Ele ignora o próprio Pausa, a interface do sistema e os teclados.
2. Se o Foco estiver ativo (manual ou por agendamento) e o app fizer parte da lista, o app é bloqueado na hora.
3. Se o app tiver um limite, o serviço calcula o uso de hoje. O valor fica em cache por 15 s e é recalculado em segundo plano.
   - Se faltarem 5 minutos ou menos, envia uma notificação de aviso, uma vez por dia por app.
   - Agenda uma reavaliação para o momento exato em que o limite acaba.
4. Para bloquear, executa `GLOBAL_ACTION_HOME` e abre a `BlockActivity`, que tem `taskAffinity` própria e fica fora dos recentes.

## Tarefas em segundo plano

`SyncWorker` é um trabalho periódico de 6 horas, registrado com `KEEP`. Ele:

1. Executa `History.sync()` para gravar os últimos 7 dias no banco.
2. Executa `Notifier.digests()`:
   - Nos 7 primeiros dias de cada mês, envia o resumo do mês anterior, com deep link `month:AAAA-MM`.
   - Em dezembro, avisa que a retrospectiva está pronta, com deep link `wrapped:AAAA`.

Os deep links chegam pela extra `dest` da `MainActivity` e são tratados em `onCreate` e `onNewIntent`.
