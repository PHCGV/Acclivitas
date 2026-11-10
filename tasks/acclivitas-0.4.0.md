# Acclivitas 0.4.0 — execução

Escopo aprovado: APK nativo funcional, Android 10+, perfil completo local; login, amigos e ranking fora do APK. Referência: `design/acclivitas/DESIGN.md` (v1.2).

- [x] Identidade, recursos locais, navegação Hoje/Inglês/Baralhos/Perfil e dashboard real.
- [x] Curso, exercícios, correção e nove gestos sem faixa, com redução de movimento.
- [x] Onboarding, acessibilidade opcional, restrição e retorno único preservados.
- [x] Biblioteca, importação, download e estudo Anki.
- [x] Perfil persistente, objetivos, preferências e migração Room 3→4.
- [x] Testes, lint, APK assinado, capturas, fontes, checksums e guia de atualização.

Compatibilidade: manter `br.com.pausa`, banco `pausa.db`, assinatura anterior e regras de tempo/aprovação. Nova versão 0.4.0, código 4. Nenhuma limpeza de dados para atualizar.

Verificação: testes locais e Compose/Robolectric; lint release; APK release e instrumentação. Celular Android 12+ prioritário, Android 10/11 com digitação. Não declarar validação física sem aparelho.

Situação inicial: ferramentas em `/tmp` da sessão anterior não persistiram; reconstruir SDK/Gradle com JDK 17. Certificado da chave local confere com SHA-256 documentado do APK 0.3.0.

## Entrega verificada

91 testes locais aprovados, sem falhas/ignorados; lint 0 erros/14 avisos; release e instrumentação compilados. Assinatura idêntica ao APK 0.3.0, pacote preservado, release não depurável e alinhamento de 16 KiB conferido. Capturas nativas e guia em `docs/evidencias-0.4.0` e `docs/atualizacao-0.4.0.md`. Testes físicos permanecem pendentes: ADB sem aparelho conectado.
