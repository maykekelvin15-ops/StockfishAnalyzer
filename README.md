# Analisador de Xadrez — Android (MVP)

Aplicativo independente para analisar uma posição FEN localmente com Stockfish. Não se conecta a sites ou partidas online.

## Estado desta entrega

- Projeto Android em Kotlin.
- Interface escura e campo para colar FEN.
- Integração UCI com Stockfish, profundidade 14, 2 threads e 64 MB de hash.
- Preparação automática do mecanismo ARM64 pelo script e pelo workflow do GitHub Actions.
- **Ainda não é um APK compilado.** Este ambiente não tem Android SDK/Gradle instalados; por isso não afirmo que o APK foi compilado ou testado.

## Gerar o APK

Requisitos: Android Studio/Android SDK, JDK 17 e Gradle 8.9.

1. Execute `bash scripts/prepare-engine.sh` para baixar o executável Android ARM64 da versão oficial Stockfish 19.
2. Abra a pasta do projeto no Android Studio.
3. Aguarde a sincronização do Gradle.
4. Selecione `Build > Build Bundle(s) / APK(s) > Build APK(s)`.
5. O APK de debug será gerado em `app/build/outputs/apk/debug/app-debug.apk`.

Também há um workflow em `.github/workflows/build-apk.yml` para compilar o APK no GitHub Actions. Depois de enviar o projeto para um repositório GitHub, execute o workflow `Build APK` e baixe o artefato `analisador-stockfish-debug-apk`.

## Uso

Cole uma posição FEN no campo e toque em **ANALISAR POSIÇÃO**. A versão inicial usa a posição inicial como exemplo. O resultado apresenta o melhor lance UCI, a avaliação, a profundidade e a principal variação.

## Limitações do MVP

Esta primeira versão ainda não tem tabuleiro visual, movimentação por toque nem importação PGN. Ela analisa posições FEN. Essas funções podem ser adicionadas numa próxima versão.

## Licença do Stockfish

Stockfish é distribuído sob GNU GPL v3. Ao distribuir um aplicativo com o binário Stockfish, inclua a licença e disponibilize o código-fonte correspondente. Fontes oficiais: https://github.com/official-stockfish/Stockfish e https://www.gnu.org/licenses/gpl-3.0.html
