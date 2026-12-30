# Rollit: contexto do projeto

> Leia este arquivo antes de explorar o código. Ele diz o que existe, onde fica e o que não é óbvio.
> **Retrato de:** 27/12/2026, branch `main`, commit `04dfc11` (dado 3D e modo RPG já incluídos, ainda com a versão 1.0.330 no Gradle).
> **Base:** leitura do código. Depois do retrato, a branch `bugfix/problems` corrigiu os pontos da antiga seção 9 (som, chacoalhar, voltar, textos).

## 1. Como usar este arquivo

1. Vá direto ao arquivo indicado na seção 4 (mapa) ou na seção 10 (onde mexer).
2. Abra o arquivo antes de editar: este documento orienta, mas quem vale é o código.
3. Se `git log` mostrar commits depois do retrato acima, desconfie das seções ligadas ao que mudou.
4. Mudou arquitetura, dependência, fluxo ou pendência? Atualize a seção correspondente e o retrato.

**Não abrir nem copiar:** `local.properties`, keystores e qualquer credencial. O repositório é público.
**Ignorar (gerado):** `app/release/` (mais de 1.000 arquivos), `build/`, `.gradle/`, `.idea/`.

## 2. Resumo

- App Android de rolar dados. Rola por toque, por arrasto ou chacoalhando o aparelho.
- Kotlin, Jetpack Compose, Material 3, MVVM com `StateFlow`. Um módulo (`:app`), uma Activity.
- Dados em 3D real com SceneView/Filament e modelos GLB.
- Pacote `com.chavesdev.rollit`, publicado na Play Store. Versão no Gradle: `1.0.5` (`versionCode 100000500`).
- `minSdk 24`, `targetSdk` e `compileSdk 37`, bytecode Java 11.
- Idiomas: inglês (padrão) e português (`values-pt`).
- **Anúncios ocultos** (AdMob: banner e nativo). O código continua no app e volta com `SHOW_ADS = true` em `MainRollScreen.kt`. Com `false`, a `MainActivity` também não inicia o SDK.

## 3. Localização

Código em `app/src/main/java/com/chavesdev/rollit/`. Os caminhos da seção 4 partem daí.

## 4. Mapa do código

| Arquivo | Papel |
|---|---|
| `MainActivity.kt` | Inicializa o AdMob (só com `SHOW_ADS = true`), cria o `RollViewModel` com seu `FeedbackManager` (factory manual), checa atualização in-app |
| `model/DiceType.kt` | Enum D4, D6, D8, D10, D12, D20, D100; `roll`, `rollMultiple`, `fromSides` |
| `model/RollResult.kt` | Resultado: `rolls`, `modifier`, `total`, `isCriticalHit`, `isCriticalFail`, `formula` |
| `model/DiceRollHistoryItem.kt` | Item de histórico (ver seção 8) |
| `viewmodel/RollViewModel.kt` | Toda a lógica de rolagem e configurações |
| `viewmodel/RollUiState.kt` | Estado único da tela |
| `viewmodel/RollTrigger.kt` | `GESTURE_SWIPE`, `DEVICE_SHAKE` |
| `hardware/ShakeDetector.kt` | Acelerômetro; padrão 2,5 g e intervalo mínimo de 500 ms |
| `hardware/SoundHapticsManager.kt` | Sons sintetizados em PCM (`AudioTrack`, sem arquivos de áudio) e vibração |
| `hardware/DiceFeedback.kt` | Interface de som e vibração que o ViewModel usa; permite testes sem Android |
| `hardware/FeedbackManager.kt` | Implementa `DiceFeedback` sobre o `SoundHapticsManager` |
| `ui/screens/MainRollScreen.kt` | Tela principal, carga do anúncio nativo; `MainRollScreenContent` é a parte sem estado |
| `ui/screens/VolunteerSupportScreen.kt` | Tela "apoie o app" com o anúncio nativo |
| `ui/components/3DAnimatedDiceView.kt` | **Dado em uso.** Composable `AnimatedDiceView3D` |
| `ui/components/AnimatedDiceView.kt` | Dado 2D antigo. Só `SingleDieView` ainda serve, nas previews do 3D |
| `ui/components/RpgDicePanel.kt` | Seletor de dado do modo RPG |
| `ui/components/SettingsSheet.kt` | Chacoalhar, sensibilidade (1,2 a 4,5 g), som, vibração |
| `ui/components/ShakeSensorEffect.kt` | Liga e desliga o `ShakeDetector` pelo ciclo de vida do Compose |
| `ui/components/UpdateAvailableSheet.kt` | Aviso de atualização |
| `ui/components/BannerAdView.kt` | Banner no rodapé |
| `ui/components/DiceConfigPanel.kt` | Seletor de quantidade, **não usado** |
| `ui/ads/NativeComposeUtility.kt` | Wrappers Compose para o anúncio nativo |
| `ui/theme/` | Cores, tema e tipografia |

Modelos: `app/src/main/assets/models/{d4,d6,d8,d10,d12,d20,d100}.glb`, 1,25 MB no total.

## 5. Fluxo de uma rolagem

1. Toque ou arrasto chama `triggerRoll`; chacoalhar chama `rollDice(DEVICE_SHAKE)`. O arrasto vale na horizontal ou para baixo.
2. Se `isRolling` ou `isSettling` for verdadeiro, o ViewModel ignora o pedido.
3. São 6 passos em 600 ms, com clique sonoro e vibração em cada um.
4. O resultado final é sorteado **no ViewModel**. O 3D só o exibe; não há física decidindo o número.
5. O ViewModel publica `currentResult` com `isSettling = true`, e a UI desacelera o dado por 700 ms (`RollViewModel.SETTLE_DURATION_MS`).
6. O ViewModel desliga `isSettling` e toca o som final (normal, acerto ou falha crítica); a UI mostra o total.

O `FeedbackManager` pertence ao ViewModel e só é liberado em `onCleared`, por isso sobrevive à rotação da tela.

Crítico: todos os dados no valor máximo (acerto) ou todos em 1 (falha).

**Modo RPG:** o botão na barra superior mostra o `RpgDicePanel`. Ao sair do modo, volta para D6. Trocar de dado cancela a rolagem e limpa o resultado.

**Navegação:** não há biblioteca em uso. `uiState.showVolunteerScreen` alterna entre as duas telas. O voltar do sistema sempre fecha a tela de apoio, mesmo com o X ainda bloqueado.

## 6. Dado 3D: regras a preservar

- `DieModel` (no fim de `3DAnimatedDiceView.kt`) guarda, por dado, o GLB, a escala (`units`) e `poses`, a rotação em graus que traz cada face para a câmera. **Trocar um GLB exige refazer as poses.**
- O material do corpo no GLB precisa se chamar `Body`. Qualquer outro recebe a cor dos números.
- `setBaseColor` converte a cor para RGB linear antes de enviar ao Filament.
- D10 mostra 10 como `0`. D100 são dois dados: dezenas (`d100.glb`, enum `TENS`) e unidades (`d10.glb`); `00` + `0` vale 100.
- A cena usa `TextureSurface` e `isOpaque = false` para o gradiente aparecer atrás.
- Uma `Box` transparente fica acima da cena para receber os toques, que a view do Android engoliria.
- Filament não roda nas previews do Android Studio, por isso o desvio com `LocalInspectionMode`.
- Só o primeiro valor de `rolls` é desenhado, mesmo com `quantity` maior que 1.
- Sem resultado compatível com o dado e a quantidade atuais, aparece a face de maior valor.

## 7. Build, dependências e entrega

- Versões em `gradle/libs.versions.toml`: AGP 9.3.3, Gradle 9.5.0, Kotlin 2.2.10, KSP 2.3.5, Compose BOM 2024.09.00, SceneView 4.18.0, Ads Mobile SDK 1.7.0.
- **SceneView está fixado em 4.18.0**: um comentário no catálogo diz que 4.19.0+ exige Kotlin 2.3 ou mais novo.
- O daemon do Gradle pede JDK 25 (`gradle-daemon-jvm.properties`); os workflows instalam JDK 17.
- Debug: sufixo `.debug`, nome `DD-Rollit`, IDs de teste do AdMob. Release: R8 e redução de recursos, IDs reais em `app/src/release/res/values/strings.xml`.
- `proguard-rules.pro` mantém todas as classes de `model`, `viewmodel`, `ui` e `hardware`.

Comandos, na raiz do repositório:

```bash
./gradlew ktlintCheck        # etapa 1 do CI
./gradlew assembleDebug      # etapa 2
./gradlew testDebugUnitTest  # etapa 3
./gradlew ktlintFormat       # corrige a formatação
```

- **CI** (`android-ci.yml`): roda em PR para `main`, nessa ordem.
- **CD** (`android-cd.yml`): **push em `release/*` publica direto em produção**, para 80% dos usuários. A versão é alterada à mão em `app/build.gradle.kts`.
- **README** (`update-readme.yml`): em push na `main`, se um `build.gradle` mudou ou se veio de uma branch `release/*`, o Claude Code refaz a lista de recursos e abre um PR em `docs/update-readme`. Também roda à mão. As regras do texto ficam em `.claude/skills/update-readme/SKILL.md`; não edite à mão o bloco entre os marcadores `features`.
- Padrão de branches: `feat/...` e `release/1_0_330`.

**Declaradas, mas sem uso no código:** Room, DataStore, Retrofit, Moshi, OkHttp, CameraX, Location, Coil, Accompanist, Navigation 3 e Material Adaptive.

## 8. Incompleto ou legado

- **Histórico:** modelo, estado, `toggleFavorite`, `repeatRoll` e textos existem, mas `rollDice` nunca adiciona itens e não há tela.
- **Quantidade (1 a 10) e modificador (-10 a +10):** funcionam no ViewModel, sem controle na UI.
- **Configurações não são salvas:** voltam ao padrão quando o ViewModel é recriado.
- `rollingDisplayValues` é atualizado, mas o dado 3D não o usa.
- `.agent/plan.md` é o plano original e está desatualizado (cita `RollHistoryList`, Navigation 3 e `SoundPool`).
- O comentário em `DiceType` que diz usar só o D6 está velho.

## 9. Pontos de atenção (vistos na leitura, não testados)

1. **X da tela de apoio pode não liberar:** com anúncio em vídeo, ele só é habilitado 3 s depois de o vídeo começar. Se o vídeo não começar, resta o voltar do sistema.
2. O anúncio nativo é pedido sem preferência de proporção. Para preferir retrato, use `setMediaAspectRatio` no `NativeAdRequest.Builder`.

## 10. Onde mexer

| Quero... | Arquivos |
|---|---|
| Mudar regra ou duração da rolagem | `RollViewModel.kt` (`ANIMATION_*`, `SETTLE_DURATION_MS`) |
| Mudar visual, câmera ou cor do dado | `3DAnimatedDiceView.kt` |
| Adicionar um tipo de dado | `DiceType`, `DieModel`, `diceFor`, novo GLB, `DiceTypeTest` |
| Mostrar vários dados | `AnimatedDiceView3D` e `diceFor`; ligar `DiceConfigPanel` à tela |
| Ativar o histórico | `rollDice` (gravar), nova UI, persistência |
| Salvar configurações | `RollViewModel` e DataStore (já declarado) |
| Mudar sons ou vibração | `SoundHapticsManager.kt` |
| Mudar anúncios | `SHOW_ADS` em `MainRollScreen`, `BannerAdView`, `VolunteerSupportScreen` |
| Mudar textos | `values/strings.xml` **e** `values-pt/strings.xml` |
| Mudar cores | `ui/theme/Color.kt`, `Theme.kt` (o app usa sempre o tema escuro) |

## 11. Convenções e testes

- ktlint bloqueia o CI: vírgula final permitida, `@Composable` pode começar com maiúscula.
- Telas separam a versão ligada ao ViewModel da versão sem estado, com `@Preview`.
- Código e KDoc em inglês; todo texto novo de UI vai para os dois `strings.xml`. `app_name` não é traduzido, para o debug aparecer como `DD-Rollit` em qualquer idioma.
- `RollViewModel` recebe `Random` e `DiceFeedback?` no construtor, o que permite testes determinísticos sem Android.
- Há testes unitários de `RollViewModel`, `DiceType`, `RollResult`, `DiceRollHistoryItem` e `ShakeDetector` (este só confere constantes e a conta). Não há testes da UI nem do 3D.

## 12. O que não foi lido

`local.properties`, `app/release/`, o conteúdo dos GLB, os XML de backup e drawables, e os dois testes de exemplo.
