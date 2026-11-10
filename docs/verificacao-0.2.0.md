# Verificação da segunda etapa — Pausa 0.2.0

Data: 3 de novembro de 2026. Pacote `br.com.pausa`, `versionCode = 2`, Room versão 2. O [relatório do protótipo anterior](verificacao-0.1.0.md) foi preservado.

## Testes automatizados locais

| Conjunto | Testes | Cobertura principal |
|---|---:|---|
| TimeRulesTest | 7 | Saldo, consumo, bônus e renovação diária originais |
| QuizTest | 4 | Banco, seleção e pontuação originais |
| FocusReviewTest | 5 | Limites de foco, meia-noite, prioridade de acesso, revisões 1/3/7 e seleção 3+2 |
| StudyRepositoryTest | 17 | Crédito e progresso idempotentes, retorno único, falha/prática/teto/expiração/foco/seleção, isolamento e persistência |
| MigrationTest | 1 | Banco real no esquema v1 → v2, histórico completo, backfill único e preservação de dados/bonificações |
| MonitorFlowTest | 3 | Activity privada com origem, confirmação de abertura, fallback HOME e foco com saldo positivo |
| PausaUiTest | 5 | Quiz original, expiração, ajuda do Android, salvar foco e rejeitar origem fornecida ao launcher exportado |
| RestrictionUiTest | 2 | Restrição → cinco questões → última explicação → Concluir → origem; recriação, histórico e aplicativo removido |
| **Total** | **44** | **Zero falhas e zero testes ignorados** |

Os 21 testes existentes foram mantidos; há 23 novos. O teste de migração usa o JSON exportado da versão 1 para criar o banco antigo e abre esse arquivo com Room 2 e `MIGRATION_1_2`. Confere saldo, consumo, geração, seleção, consentimento, eventos e 31 lições antigas (155 respostas), inclusive além do antigo limite de 30 lições da consulta de tela. Uma segunda abertura mantém as mesmas estatísticas e bônus.

A reconstrução de progresso e seu marcador ficam na mesma transação. Respostas novas atualizam progresso, tentativa e eventual crédito atomicamente. Operações repetidas não contam duas vezes. O horário individual das respostas antigas não existia; as revisões antigas usam a data local de criação da lição, como previsto.

O teste de retorno inclui uma recriação de Activity no Robolectric e reabertura pelo histórico, verificando que nenhum segundo Intent de retorno foi emitido. O retorno é reclamado persistentemente uma única vez antes da tentativa de abrir o aplicativo. Se a abertura falhar, não há repetição automática, e o resultado fica acessível.

## Compilação, lint e APK

Comando de verificação:

```bash
./gradlew :core:test :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest :app:lintDebug
```

Ambiente: Linux, JDK 17, Gradle 8.13, AGP 8.13.2, Kotlin 2.2.21, SDK de compilação/alvo 36, mínimo 29. Os testes Android locais executam sobre SDK 34 simulado pelo Robolectric 4.16 e SQLite LEGACY. Não substituem o sistema Android real.

- Compilação do aplicativo e do APK de testes instrumentados: concluída.
- Lint: zero erros e nove avisos. Oito são sugestões de atualização de dependências; um é o falso positivo de ortografia inglesa para a palavra portuguesa “momento”. Não foram alteradas dependências nesta etapa.
- Assinatura dos APKs antigo e novo verificada por `apksigner`. Certificado SHA-256 idêntico: `efe1e98aff120a3c31f8beab838534c7fb5520c4e479d9e5c1162471680c1516`.
- Metadados do APK: `br.com.pausa`, versão `0.2.0`, código `2`, mínimo Android 10/API 29, alvo API 36.
- Manifesto final: nenhuma nova permissão. O único `uses-permission` é `br.com.pausa.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`, de assinatura, criado pelo AndroidX. Sem internet, notificações, volume, acesso de uso ou sobreposição comum.
- `RestrictionActivity` não é exportada. O launcher exportado ignora origens fornecidas por Intent; o repositório ainda valida seleção, perfil e geração.
- O serviço continua protegido por `BIND_ACCESSIBILITY_SERVICE`, não solicita conteúdo das janelas e depende de habilitação manual pelo usuário.

Os XMLs dos testes, log final, lint, metadados, permissões e certificados ficam em `artifacts/verification/0.2.0/`. Os checksums da entrega estão em `artifacts/SHA256SUMS-0.2.0`.

## Revisão de implementação

Conferidos: centralização da decisão em `AccessDecision`; foco inicialmente desativado e isolado por perfil; decisão de consumo durante foco; restrição normal sem overlay; fallback mediante ausência de confirmação de retomada da Activity; retorno apenas por ação de concluir, com marca persistida; origem em componente privado; migração sem fallback destrutivo; banco e conteúdo locais; ausência de comandos de mídia e permissões adicionais. O histórico permite consultar lições concluídas de gerações anteriores, enquanto respostas e retorno de tentativas expiradas continuam impedidos.

## Validação no celular: pendente nesta entrega

`adb devices` não encontrou aparelhos conectados. O APK anterior foi testado pelo usuário e o acesso restrito do Android foi resolvido, mas esse relato não homologa a versão 0.2.0. Não foi executado teste instrumentado em Android real ou emulador nesta etapa; o APK desses testes foi compilado.

Permanecem para conferência no aparelho: atualização real sobre o APK anterior; acessibilidade e fontes ampliadas; saída da rede do primeiro plano; comportamento de áudio/vídeo de cada rede; rotação real; falhas impostas pelo fabricante, economia de bateria e latência medida; passagem real da janela de foco e dez ciclos completos. O [guia de atualização](atualizacao-0.2.0.md) e o [roteiro](apresentacao.md) incluem formulário e checklist, sem marcar esses pontos como aprovados.

A Activity pode ser impedida pelo Android; o serviço detecta falta de confirmação em aproximadamente 1,2 segundo e tenta HOME. Esse prazo e a abertura no aparelho precisam de medição. Uma rede pode manter áudio em serviço de mídia independente mesmo após sair do primeiro plano. Não há tentativa de encerrar processos, controlar volume ou pausar outros reprodutores. [Limitação documentada pelo Android](https://developer.android.com/media/media3/session/background-playback).

O conteúdo de inglês conserva as 60 questões e precisa de revisão pedagógica independente antes de um piloto educacional. Alterações manuais de data, múltiplas janelas, PiP, clones e resistência à desinstalação seguem fora do escopo do protótipo.
