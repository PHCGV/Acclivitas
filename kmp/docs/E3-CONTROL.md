# Controle real · E3 Android/Host (E3-01..E3-06) e pendências Apple/Físicas

## Aceite adicional E3 Android no host · 01/12/2026

O ciclo E3 Android foi revisto no host nesta rodada. Foram acrescentados aceites para permissão de retorno emitida antes do início de foco, retorno emitido no dia anterior e consumo após a virada de calendário, além de uma janela de foco que termina à meia-noite. A decisão de foreground usa um relógio local injetável, permitindo reproduzir a mudança de dia sem depender do relógio real. As verificações de autorização/revogação, interrupção, bloqueio, lacuna e ciclo de vida já existentes continuam na suíte. Resultado integrado e limites estão em [TEST_REPORT.md](TEST_REPORT.md) e no repasse da rodada.

**Estado:** E3 Android validado no host e compilado em `debug`/`nativeDebug`; ainda não validado em aparelho. E3 Apple e a aceitação física conjunta seguem pendentes. A falta desses gates não bloqueia o desenvolvimento e a validação de E4 no host, conforme a decisão vigente em `tasks/kmp-proximas-etapas-gpt.md`.

Estado conferido em 28/11/2026 conforme `tasks/kmp-e3-e4.md` e `tasks/kmp-migration.md`. Os contratos comuns (`E3-01`), o isolamento do modo nativo (`E3-02`), o gateway e seletor Android (`E3-03`), o livro-razão durável em Room v3 (`E3-04`), o serviço de acessibilidade sem conteúdo de tela (`E3-05`) e a tela de restrição com `VerifyLaunch` e retorno único (`E3-06`) foram implementados e verificados no host (JVM + Robolectric). Controle físico em aparelho Android real, alvos/extensões Apple (`E3-07..E3-09`) e a aceitação física conjunta (`E3-10`) permanecem pendentes.

## Implementado e verificado no host (`E3-01` .. `E3-06`)

1. **Contratos compartilhados (`E3-01`):**
   - `core/monitor`: `AppleThresholdRules` (limiar cumulativo em `App Group`, idempotência por `eventId`, proteção contra mudança de geração/revisão/decisão) e `ReturnPermitRules` (permissão efêmera de retorno único ligada a `backend`, `budgetGeneration` e `policyRevision`).
   - `shared/monitor`: `ScreenTimeGateway` com `backend: MonitorBackendKind`, `SelectableApp`, `NativeSelectionState`, `ScreenTimePolicySnapshot`, `listSelectableApps()`, `syncPolicy()` e `launchAuthorizedApp()`; além de `SimulatedScreenTimeGateway` e `AppleAppGroupCodec` / contratos JSON leves para `App Group`.
2. **Isolamento real vs simulado (`E3-02`):**
   - Variantes Android separadas em `:androidApp/build.gradle.kts`: `debug` (`br.com.acclivitas.prototype`, `DEFAULT_NATIVE_MONITOR = false`, banco `acclivitas-prototype.db`) e `nativeDebug` (`br.com.acclivitas.prototype.native`, `DEFAULT_NATIVE_MONITOR = true`, banco `acclivitas-native-prototype.db`).
   - Zero transferência de saldo, concessão, seleção ou autorização entre o banco simulado e o banco nativo.
3. **Gateway e seleção Android (`E3-03`):**
   - `AndroidScreenTimeGateway`: lê estado real via `AccessibilityManager` + `AndroidMonitorRuntime.connected` (`DISABLED`, `ENABLED_DISCONNECTED`, `CONNECTED`, `UNAVAILABLE`), abre configurações reais do sistema (`Settings.ACTION_ACCESSIBILITY_SETTINGS`) tratando `ActivityNotFoundException` / `SecurityException`, lista apps iniciáveis (`ACTION_MAIN`/`CATEGORY_LAUNCHER` com `<queries>` no manifesto) filtrando o próprio protótipo, `com.android.systemui`, `com.android.settings`, launcher, dialer e IMEs ativos, e lança retorno externo somente quando `CONNECTED`.
4. **Livro-razão Room v3 (`E3-04`):**
   - `AcclivitasDatabase` versão 3 (`ACCLIVITAS_MIGRATION_2_3`, esquemas exportados `1.json`–`3.json`, sem fallback destrutivo) adiciona `native_policies`, `observer_cursors`, `apple_threshold_cursors` e `return_permits`.
   - `RoomStudyRepository` executa alocação monotônica persistente (`allocateObserverEpoch`), desconto atômico orçamento + cursor (`consumeObservedInterval`), reconciliação idempotente de limiares Apple (`reconcileAppleThresholds`) e ciclo completo de retorno único (`issueReturnPermit` -> `consumeReturnPermit` gravado no banco antes de abrir o app -> `recordReturnLaunchResult` sem re-conceder bônus).
5. **Serviço Android sem Activity e sem leitura de tela (`E3-05`):**
   - `AcclivitasAccessibilityService` declarado com `accessibilityEventTypes="typeWindowStateChanged"`, `canRetrieveWindowContent="false"`, `settingsActivity="br.com.acclivitas.prototype.MainActivity"`.
   - Fila serial via `Channel` usando `ForegroundUsageTracker`, `SystemClock.elapsedRealtime()`, `PowerManager.isInteractive`, `!KeyguardManager.isKeyguardLocked` e `BroadcastReceiver` (`ACTION_SCREEN_OFF`, `ACTION_SCREEN_ON`, `ACTION_USER_PRESENT` com `RECEIVER_NOT_EXPORTED`). Ignora pacotes de IME ativos (`InputMethodManager.enabledInputMethodList`), nunca coleta texto/notificações, nunca altera `nativePolicy.active` em `onInterrupt`/`onDestroy`, e não consome no modo `SIMULATED`.
6. **`RestrictionActivity`, `VerifyLaunch` e retorno único (`E3-06`):**
   - Ao detectar aplicativo selecionado com `active == true` e `AccessDecision != ALLOWED`, lança `RestrictionActivity` (`exported="false"`, `excludeFromRecents="true"`) com `EXTRA_ORIGIN_PACKAGE` e `EXTRA_REQUEST_ID`, validando `onResume()` via `VerifyLaunch`. Caso não seja confirmado dentro de `DEFAULT_VERIFY_TIMEOUT_MS` (`600 ms`, cobertura inicial para bloqueio de BAL / OEM), aciona fallback `performGlobalAction(GLOBAL_ACTION_HOME)` + `Toast`.
   - UI compartilhada exibe cartão nativo de permissão e aplicativos reais quando `!isSimulatedMonitor`, mantendo rótulos simulados inalterados em `debug`.

> **Nota de diagnóstico herdada (P0):** o timeout anterior observado apenas no `ui-release.log` no teste de falha de `saveDraft` segue registrado em `output/kmp-html-parity-2026-11-28/draft-diagnosis.json` como limite conhecido sem mudança de produto para hipótese não reproduzida.

## Gates físicos e Apple pendentes

- **Android físico:** nenhum aparelho conectado (`adb devices -l` vazio). Restam validação física em aparelho Android (bloqueio com BAL real, serviço após remoção das tarefas recentes, Doze, TalkBack e reconciliação em dia seguinte).
- **Apple / iOS (`E3-07..E3-09` e `E3-10`):** sem Mac/Xcode disponível nesta máquina. Build Swift/Xcode, targets `.monitor` / `.shieldconfiguration` / `.shieldaction`, entitlement `FamilyControls` e execução em iPhone físico permanecem pendentes.
- **E4 (`E4-02..E4-12`):** desenvolvimento e aceites no host podem avançar antes dos gates físicos; consulte o plano vigente e o estado incremental em `TEST_REPORT.md`.
