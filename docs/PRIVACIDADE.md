# Privacidade

O Pausa foi feito para funcionar inteiramente no aparelho. Este documento lista o que ele acessa, o que guarda e como conferir isso.

## Permissões

| Permissão | Para quê | Obrigatória |
|---|---|---|
| `PACKAGE_USAGE_STATS` (Acesso ao uso) | Ler quanto tempo cada app ficou em primeiro plano. | Sim |
| Serviço de acessibilidade | Saber qual app abriu, para aplicar limites e Foco. | Só para o bloqueio |
| `POST_NOTIFICATIONS` | Aviso de 5 minutos e resumos mensal e anual. | Não |

O app **não** pede `INTERNET`, localização, contatos, armazenamento, câmera nem microfone.

## O que o serviço de acessibilidade vê

A configuração (`res/xml/accessibility_config.xml`) limita o serviço ao mínimo:

- `accessibilityEventTypes="typeWindowStateChanged"`: só o evento de troca de janela.
- `canRetrieveWindowContent="false"`: o serviço não consegue ler textos, campos, URLs nem qualquer elemento da tela.
- Do evento, o código usa apenas o `packageName`.

## O que fica guardado

Tudo fica no armazenamento privado do app (`/data/data/app.pausa/`), e só ele tem acesso:

- **SQLite**: tempo e aberturas por app por dia, desbloqueios por dia, limites, apps do Foco e agendamentos.
- **SharedPreferences**: prazo do Foco manual e marcas de quais resumos já foram notificados.

Nenhum site, título de janela, conteúdo de notificação ou texto digitado é registrado.

## Backup e transferência

- `android:allowBackup="false"`.
- `dataExtractionRules` exclui todos os domínios, tanto no backup em nuvem quanto na transferência entre aparelhos.

Desinstalar o app apaga todos os dados. A única forma de tirar os dados do aparelho é a exportação manual em CSV, em Ajustes, que salva o arquivo onde você escolher.

## Como verificar

```bash
# Permissões declaradas no APK (não deve aparecer android.permission.INTERNET)
aapt2 dump permissions app/build/outputs/apk/release/app-release.apk

# Procurar qualquer uso de rede no código
grep -rniE "http|socket|url\(" app/src/main/java
```
