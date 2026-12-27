# Liquid Glass Keyboard

Teclado Android (`v0.2.0`) inspirado no **Samsung Keyboard** com visual **Liquid Glass** (painel squircle esfumado translúcido, aura e borda iridescente, pílula brilhante centralizada com 5 ícones vetoriais e teclas arredondadas escuras).

## Visual & Temas
- **Slate Glass (padrão)**: cinza-azulado esfumado com glow violeta/rosa/ciano, pílula iridescente centralizada e teclas escuras limpas.
- **Obsidian**, **Frost** e **Aurora**: temas alternativos com 3 níveis de transparência/blur (*Suave*, *Padrão*, *Cristal*).
- **Ícones vetoriais** desenhados em `Canvas` (IA, área de transferência, emoji/sticker, engrenagens, mais opções, Shift/Caps Lock, Backspace, Enter contextual).
- **Ícone do app** vetorial (`ic_launcher.xml`) no mesmo estilo vidro esfumado + borda iridescente.

## Recursos estilo Samsung Keyboard + IA
- **Assistente de IA (`✨`)**: Corrigir ortografia/gramática, tons (*Profissional*, *Casual*, *Educado*, *Social*, *Conciso*), *Expandir*, *Resumir*, *Sugerir resposta* e *Traduzir* (`EN`, `ES`, `IT`, `FR`), com **Substituir**, **Inserir**, **Copiar** e **Desfazer**.
  - Funciona **offline** com motor local em PT-BR imediatamente.
  - Suporta **Gemini API** real configurando sua chave nas configurações do app.
- **Área de transferência**: histórico persistente (até 30 itens), fixar/desafixar, apagar e limpar não fixados.
- **Emojis & Kaomoji**: categorias organizadas + aba de recentes persistente.
- **Ferramentas (`⋮`)**: Edição de texto (pad `← ↑ ↓ →`, Seleção, Tudo, Copiar, Recortar, Colar), Teclado numérico, Modo uma mão (esquerda/direita), Desfazer/Refazer, Linha de números `1–0`, Troca rápida de tema e idioma.
- **Digitação PT-BR**: sugestões de palavras + próxima palavra, autocorreção com acentos e abreviações, aprendizado local, popup de acentos ao segurar teclas (`a/e/i/o/u/c/n/pontuação`), sub-legendas numéricas `1–0`, páginas de símbolos (`!#1` `1/2` `2/2`).
- **Gestos**: deslizar na barra de espaço move o cursor; duplo espaço insere `. `; duplo toque no Shift ativa Caps Lock; segurar ou arrastar `⌫` apaga continuamente ou a palavra inteira.

## Requisitos & Build
- Android 8.0 (API 26) ou superior (`compileSdk`/`targetSdk` 35).
- O blur real de fundo (`FLAG_BLUR_BEHIND` / `setBackgroundBlurRadius`) é aplicado no Android 12+ (API 31+) e depende do suporte do aparelho/One UI.
- Gradle `8.9+`, Java `17`.

```bash
gradle --no-daemon clean testDebugUnitTest assembleDebug lintDebug
```
