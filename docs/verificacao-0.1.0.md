# Verificação do protótipo Android

Data: 3 de novembro de 2026. Versão: `0.1.0-prototipo`, pacote `br.com.pausa`.

## Resultado executado

| Verificação | Resultado |
|---|---|
| Regras de tempo, renovação e bônus | 7 testes aprovados |
| Seleção e pontuação de questões | 4 testes aprovados |
| Banco Room, persistência e recompensas | 8 testes aprovados |
| Fluxo Compose de quiz e validade da lição | 2 testes aprovados |
| Total | **21 testes, zero falhas, zero testes ignorados** |
| APK principal | Compilado com sucesso |
| APK de testes instrumentados | Compilado com sucesso; não executado em aparelho |
| Android Lint | Zero erros; 9 avisos |
| Assinatura do APK | Verificada com `apksigner`, esquema v2, certificado Android Debug |
| Manifesto final | SDK mínimo 29 e alvo 36; sem permissão de internet, acesso de uso ou sobreposição comum |

O único `uses-permission` do manifesto mesclado é `br.com.pausa.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`, uma permissão de assinatura criada pelo AndroidX para receptores internos. O serviço é protegido por `android.permission.BIND_ACCESSIBILITY_SERVICE` e só é conectado após ativação pelo usuário no Android. `canRetrieveWindowContent` é falso, e a configuração Android 12+ declara `isAccessibilityTool` falso.

Os avisos de lint são oito recomendações de atualização de dependências e um falso positivo do corretor em inglês para a palavra portuguesa “momento”. Não foram desativadas verificações para produzir o resultado. As versões do projeto estão fixadas e foram as utilizadas nesta compilação.

Comando executado:

```bash
./gradlew :core:test :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest :app:lintDebug
```

Ambiente: Linux, JDK 17, Gradle 8.13, Android Gradle Plugin 8.13.2, Kotlin 2.2.21, SDK de compilação 36. Os testes Android locais usam SDK 34 simulado pelo Robolectric, sem emulador Android em execução.

## Cenários comprovados pelos testes locais

- Consumo compartilhado, pausa fora dos aplicativos selecionados e com a tela bloqueada, saldo nunca negativo e consumo limitado ao saldo existente.
- Aprovação com quatro ou cinco acertos; três acertos sem bônus; teto de seis concessões e limite de 90 minutos no perfil normal de 60 minutos.
- Renovação normal sem acumular saldo; demonstração sem renovação automática.
- Sessões de cinco questões distintas e preferência por questões diferentes da lição anterior; rejeição de respostas incompletas ou alternativas inválidas.
- Banco com 60 questões válidas em seis temas.
- Oito submissões concorrentes da última resposta geram apenas um bônus.
- Reprovação seguida de nova tentativa; persistência de saldo e seleção e pausa após reconstruir o repositório.
- Reiniciar a demonstração preserva o perfil normal e remove tentativas antigas da demonstração.
- Prática iniciada com saldo não cria tempo extra.
- Cota normal esgotada renova ao atualizar o monitor; uma tentativa do dia anterior não concede crédito no dia novo.
- Interface: navegar até inglês, responder às cinco perguntas, ler correções, receber um único bônus e visualizar `00:30` no painel.
- Interface: renovar a geração da cota fecha uma lição expirada.

A falha de JNI do SQLite no ambiente Robolectric foi isolada adotando seu backend SQLite LEGACY suportado. As operações Room e suas transações continuam sendo exercitadas; esse teste não equivale ao SQLite e às permissões do Android real. A preparação dos testes de interface esvazia explicitamente a fila principal simulada enquanto aguarda operações assíncronas.

## Homologação pendente

Nenhum celular estava conectado ao ADB. A instalação de uma imagem de emulador foi tentada, mas a extração falhou com `Disk quota exceeded`; as cópias incompletas criadas no projeto foram removidas.

Portanto, não foram verificados no sistema Android real: instalação e consentimento, conexão do serviço, comportamento da janela de restrição sobre Instagram/TikTok, abertura da lição a partir dessa janela, retorno após bloquear/desbloquear a tela, atraso máximo de dois segundos, reinício do aparelho, economia de bateria e dez ciclos completos. A acessibilidade visual e com leitor de tela também precisa de conferência no aparelho.

O APK contém a integração nativa; ela não foi substituída por uma simulação de redes sociais. Entretanto, uma compilação e testes locais aprovados não constituem homologação do bloqueio. Use o [checklist da apresentação](apresentacao.md) antes da exibição técnica.

Também permanecem pendentes a revisão pedagógica independente e qualquer avaliação de eficácia do aprendizado. Não houve publicação em loja ou envio de dados a serviços externos.

## Artefatos

- `artifacts/pausa-prototipo-debug.apk`: APK principal de testes.
- `artifacts/pausa-codigo-fonte.zip`: projeto para abrir no Android Studio, sem SDK, caches ou chaves.
- `artifacts/SHA256SUMS`: hashes dos arquivos de entrega.
- `artifacts/verification/`: relatórios XML dos testes, saída de lint e registro da compilação final.

Os caminhos acima são relativos à raiz do projeto. As fontes compactadas não incluem o APK principal; ele é entregue separadamente.
