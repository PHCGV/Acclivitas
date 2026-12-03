# Acclivitas para iPhone

Projeto nativo em Swift e SwiftUI. A beta **0.0.01** inclui os cinco cursos A1–B2, revisão local e controle voluntário de Tempo de Uso. Os cinco JSONs usados no Android entram no bundle pelo Xcode. Alterações de conteúdo devem ser feitas nas fontes existentes.

## Compilar e testar

Use macOS com Xcode e SDK de iOS 26.5 ou mais recente. O alvo mínimo do app é **iOS 17.4**. Abra [Acclivitas.xcodeproj](Acclivitas.xcodeproj) no Xcode. No simulador, o estudo funciona com um banco local e mostra o Tempo de Uso como indisponível.

```sh
node tools/build-android-courses.cjs --check
swift test --package-path legacy/ios
xcodebuild -project legacy/ios/Acclivitas.xcodeproj -scheme Acclivitas -showdestinations
xcodebuild -project legacy/ios/Acclivitas.xcodeproj -scheme Acclivitas \
  -destination "platform=iOS Simulator,id=$IOS_SIMULATOR_UDID" \
  CODE_SIGNING_ALLOWED=NO test
```

`IOS_SIMULATOR_UDID` é o identificador de um simulador instalado, listado por `-showdestinations`. Para testar o núcleo em Linux, instale o Swift e os cabeçalhos do SQLite da distribuição.

## Assinatura e TestFlight

1. Na equipe Apple Developer do projeto, registre o identificador do app, os sufixos `.monitor`, `.shieldconfiguration` e `.shieldaction`, e o App Group. O arquivo `Configuration/Build.xcconfig` traz os identificadores padrão. O titular solicita [Family Controls para distribuição](https://developer.apple.com/documentation/familycontrols/requesting-the-family-controls-entitlement) em cada um dos quatro App IDs. Vincule o App Group ao app e à extensão de monitoramento.
2. No Mac, crie `Configuration/Signing.local.xcconfig` com `DEVELOPMENT_TEAM = <ID da equipe>`. Se necessário, configure também `ACCLIVITAS_BUNDLE_ID` e `ACCLIVITAS_APP_GROUP`. O Xcode usa assinatura automática. Mantenha os valores locais e as credenciais fora do repositório.
3. Arquive com a configuração Release e envie pelo Xcode Organizer ao TestFlight interno após a aprovação da Apple. Use o primeiro build para a prova em iPhone antes de ampliar o teste. A beta exibe **0.0.01** e usa `0.0.1` no bundle. Incremente `CURRENT_PROJECT_VERSION` a cada upload. Para a versão pública **1.0**, use `MARKETING_VERSION = 1.0.0` e `ACCLIVITAS_DISPLAY_VERSION = 1.0`.

## Aceite em iPhone

- Autorize o Tempo de Uso para a própria pessoa, selecione dois apps e inicie uma cota de 30 minutos. Alterne entre eles até ultrapassar a cota. Registre se, e quando, o iOS apresenta a tela de bloqueio com o Acclivitas fechado.
- Abra o Acclivitas a partir do bloqueio no iOS 26.5 ou posterior. Em versões anteriores, siga a orientação para abrir pela Tela de Início. Complete uma sessão com 3/5 e outra elegível com 4/5. Confira a liberação única de 5 minutos, o acesso ao retornar ao app selecionado e o novo bloqueio ao consumir o bônus.
- Repita com janela de foco ativa e atravessando meia-noite. Confira reinício, mudança do relógio ou fuso, pausa, revogação e reativação. Confirme que o app pode ser aberto durante o bloqueio e que as restrições se limitam à seleção.
- Em modo avião, passe pelos cinco formatos. Teste voz disponível, alternativa escrita, retomada de rascunho após encerrar o app, VoiceOver e texto ampliado. Confira progresso separado por idioma e a exclusão de dados locais.

A liberação pelo iOS, o comportamento em segundo plano e a instalação via TestFlight precisam de confirmação em aparelho. Antes da versão pública, conclua a revisão humana do conteúdo, trate os defeitos críticos da beta e prepare a publicação da [política de privacidade](PRIVACIDADE.md).
