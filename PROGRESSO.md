# msave — Progresso do Projeto

**Última atualização:** 2026-05-24
**Alvo:** Minecraft **26.1.2** · Fabric · client-side · Cloud Save via Google Drive (escopo `drive.appdata`)

> Especificação completa e roadmap original em [`contexto.md`](contexto.md).
> Atenção: o `contexto.md` cita "1.21"; o alvo real é **26.1.2** (esquema de versão novo, base-ano).

---

## 1. Resumo do estado

| Camada | Status |
|--------|--------|
| Core — lógica de sync (zip, checksum, manifesto, decisões A/B) | ✅ testado (19 testes) |
| Core — Google Drive (auth, upload, download, dedup) | ✅ verificado no Drive real |
| Fabric — mod carrega no jogo (26.1.2) | ✅ provado in-game |
| **Fluxo B — upload ao fechar o mundo** | ✅ **provado in-game (upload real)** |
| Fluxo A — download ao abrir o menu de mundos | ⬜ a fazer |
| Jar-in-Jar — `.jar` distribuível | ⬜ a fazer |
| Fase 6 — UI (login, avisos, indicador) | ⬜ a fazer |

---

## 2. Feito hoje (2026-05-24)

### 2.1 Camada de orquestração no `core`
Construída a camada que junta os blocos existentes (zip/checksum/manifesto/auth) em fluxos de sync:

- `core/.../drive/CloudStorage.java` — interface de armazenamento na nuvem (permite testar sem Drive real).
- `core/.../drive/DriveStorageService.java` — implementação sobre a AppFolder do Drive (`<id>.zip` + `<id>_manifest.json`).
- `core/.../drive/GoogleDriveFactory.java` — fábrica que monta um `SyncService` autenticado; **encapsula os tipos do Google no core** (o módulo Fabric nunca toca em `Drive`).
- `core/.../sync/SyncService.java` — orquestra **Fluxo A (`pull`)** e **Fluxo B (`push`)**.
- `core/.../sync/SyncContext.java` — identidade + caminhos de um mundo.
- `core/.../sync/PushResult.java` — `UPLOADED`, `SKIPPED_UNCHANGED`.
- `core/.../sync/PullResult.java` — `NO_REMOTE`, `BLOCKED_DOWNGRADE`, `UP_TO_DATE`, `DOWNLOADED`, `LOCAL_AHEAD`, `CONFLICT`.
- `core/.../version/MinecraftVersion.java` — compara versões pontilhadas (regra de bloqueio de downgrade).

**Correção importante:** `ZipService` agora gera bytes **determinísticos** (ordem estável + tempo de entrada fixo). Antes o zip carimbava o horário atual, então o SHA-256 mudava a cada execução e o `SKIPPED_UNCHANGED` (dedup) nunca dispararia.

**Testes:** `SyncServiceTest` (7, com nuvem fake em memória) + `MinecraftVersionTest` (4) + os existentes (zip/checksum/manifesto) = **19 testes, todos passando**.

### 2.2 Verificação contra o Drive real
- `core/.../cli/VerifySync.java` (task `:core:verifySync`) — roda push/pull/dedup/downgrade contra o Drive real, com worldId `verify-<uuid>` e limpeza ao final. **7 checks, todos OK.**
- `core/.../cli/ListCloud.java` (task `:core:listCloud`) — lista (só leitura) os arquivos na AppFolder oculta.

### 2.3 Fase 5 — Integração Fabric (submódulo `fabric-26.1`)
- Submódulo criado e compilando; mod **carrega in-game** (`msave 0.1.0` na lista, loga "[msave] cliente carregado").
- **Fluxo B implementado e provado:** ao fechar o mundo, zipa e sobe pro Drive.
  - Gatilho via evento **`ServerLifecycleEvents.SERVER_STOPPED`** do fabric-api (não Mixin — mais estável que injetar em método interno).
  - `fabric/WorldSync.java` — monta o `SyncContext` a partir do `MinecraftServer` vivo.
  - `fabric/CloudSync.java` — autentica preguiçosamente e roda o `push` numa thread daemon (nunca trava o jogo nem propaga exceção).
- Verificado: fechar mundo → `UPLOADED` no log → arquivos confirmados no Drive via `listCloud` (`<uuid>.zip` 11,8 MB + `<uuid>_manifest.json`).

### 2.4 Ajustes de build
- `gradle-wrapper.properties` → **Gradle 9.4.1** (combo oficial com Loom 1.16).
- `build.gradle` raiz reestruturado: não força mais Java 21 globalmente — cada módulo define o seu (**core = 21, fabric = 25**; MC 26.1 exige Java 25).
- `settings.gradle` → `pluginManagement` (Fabric maven) + `include 'fabric-26.1'`.
- `gradle.properties` novo → heap pro Loom + config-cache off.

---

## 3. Matriz de versões (verificada na fonte — MC 26.1.2)

| Componente | Valor |
|-----------|-------|
| Minecraft | `26.1.2` |
| Java | **25** (mínimo exigido pelo MC 26.1) |
| Gradle (wrapper) | `9.4.1` |
| Fabric Loom (plugin) | `net.fabricmc.fabric-loom` `1.16-SNAPSHOT` (resolve p/ 1.16.2) |
| Fabric Loader | `0.19.2` |
| Fabric API | `0.149.1+26.1.2` |
| Mappings | **Mojang oficiais** (Yarn descontinuado no 26.1 — sem linha `mappings`) |

---

## 4. Mapa de arquivos relevante

```
build.gradle              # config por-módulo (java 21/25)
settings.gradle           # pluginManagement + módulos
gradle.properties         # heap Loom, config-cache off
credentials.json          # OAuth client (raiz, usado pelos CLIs do core)
tokens/                   # token OAuth em cache (raiz)

core/
  build.gradle            # tasks: run, verifySync, listCloud
  src/main/java/com/msave/core/
    checksum/ChecksumService.java
    zip/ZipService.java               # determinístico
    manifest/{Manifest,ManifestService}.java
    drive/{DriveAuthService,CloudStorage,DriveStorageService,GoogleDriveFactory}.java
    sync/{SyncService,SyncContext,PushResult,PullResult}.java
    version/MinecraftVersion.java
    cli/{Main,VerifySync,ListCloud}.java
  src/test/java/...        # 19 testes

fabric-26.1/
  build.gradle
  src/main/resources/fabric.mod.json
  src/main/java/com/msave/fabric/
    client/MsaveClient.java # entrypoint client + gatilho SERVER_STOPPED
    WorldSync.java          # MinecraftServer -> SyncContext
    CloudSync.java          # push assíncrono + auth preguiçosa
  run/config/msave/         # (dev) credentials.json + tokens/ do mod in-game
```

---

## 5. Comandos úteis

```powershell
# Testes unitários do core (19)
.\gradlew.bat :core:test

# Teste end-to-end contra o Drive real (cria e limpa arquivos de teste)
.\gradlew.bat :core:verifySync --console=plain

# Listar o que está na AppFolder oculta do Drive (só leitura)
.\gradlew.bat :core:listCloud --console=plain -q

# Compilar o mod
.\gradlew.bat :fabric-26.1:build

# Abrir o Minecraft 26.1.2 com o mod (testar Fluxo B: fechar um mundo)
.\gradlew.bat :fabric-26.1:runClient --console=plain

# Descompilar o Minecraft (nomes Mojmap) — JOGO PRECISA ESTAR FECHADO
.\gradlew.bat :fabric-26.1:genSources
```

---

## 6. O que falta fazer

### 6.1 Fluxo A — download ao abrir o menu (próximo passo natural)
A lógica de decisão (`SyncService.pull`) **já está pronta e testada** no core. Falta o gancho de jogo:
- Hook na tela `SelectWorldScreen` (Mojmap: `net.minecraft.client.gui.screens.worldselection.SelectWorldScreen`) — provavelmente via Mixin ou evento de tela do fabric-api — disparando `pull` numa thread de fundo.
- **Mapear mundos ↔ worldId:** mundos locais já sincronizados têm `msave-world-id.txt`. Para mundos que existem só na nuvem (máquina nova), precisa descobrir via listagem da AppFolder e materializar.
- Tratar os resultados na UI (ver 6.3): `BLOCKED_DOWNGRADE` (aviso) e `CONFLICT` (escolha do jogador).

### 6.2 Jar-in-Jar — `.jar` distribuível
Hoje o build usa `implementation project(':core')`, que funciona no `runClient` (dev) mas **não embute** o `core` nem as libs do Google no jar final. Para gerar um mod que rode no `.minecraft` de outras pessoas:
- Usar `include(...)` do Loom (Jar-in-Jar) para o `core` e as dependências do Google (`google-api-client`, `google-oauth-client-jetty`, `google-api-services-drive`, `gson`).
- Validar que carrega num `.minecraft` real, fora do ambiente de dev.

### 6.3 Fase 6 — Interface (UI)
- Botão "Conectar Nuvem" no menu principal (login OAuth quando não autenticado).
- Telas de aviso de **downgrade** e de **conflito** (local vs nuvem).
- Indicador de "Sincronizando..." enquanto a thread de fundo trabalha.

### 6.4 Itens menores / dívidas técnicas
- Auth in-game: hoje só funciona porque copiamos `credentials.json` + token pra `run/config/msave/`. Falta o fluxo de primeiro login pelo botão da UI.
- Excluir `session.lock` do zip (atualmente zipa após `SERVER_STOPPED`, com o lock já liberado; o arquivo pode acabar no zip — inofensivo, mas vale limpar).
- Thread daemon de upload: ao fechar o mundo, o jogo precisa ficar alguns segundos no menu pra o upload terminar. Considerar feedback/await na saída do jogo.
- Suporte multi-versão (mais submódulos `fabric-xx`) conforme o roadmap, se desejado.

---

## 7. Notas e armadilhas

- **`genSources` falha se o jogo estiver aberto** (o `.jar` do Minecraft fica travado). Feche o `runClient` antes.
- **worldId** fica em `msave-world-id.txt` **dentro da pasta do mundo** → viaja no zip → mesmo id em outra máquina.
- Os arquivos na nuvem são nomeados pelo **UUID** (`<id>.zip`), não pelo nome do mundo; o nome visível fica dentro do `_manifest.json`.
- A AppFolder é **invisível** no Drive web; veja o tamanho em *Configurações → Gerenciar apps*, ou use `:core:listCloud`.
- O dedup depende do zip determinístico — não reintroduzir horário/ordem variável no `ZipService`.
