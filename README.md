# DMZ: First Person Hair & Antennae

Addon **client-side** para o [DragonMine Z](https://github.com/DragonMineZ/dragonminez) (Forge 1.20.1) que mostra em primeira pessoa:

- as **4 mechas da frente** do cabelo (face `FRONT` do sistema de cabelo do DMZ), **com a física**;
- as **antenas** dos namekuseijins (osso `antennas1`), com a cor do corpo.

O cabelo é desenhado **preso à câmera**. Funciona tanto na primeira pessoa normal do Minecraft quanto no **modelo animado de primeira pessoa** do DMZ.

Inspirado nos mods de primeira pessoa do *Sparking! Zero*.

## Opções no jogo

**Menu de configurações do DMZ → Visuais**, logo abaixo de "Usar modelo animado em primeira pessoa":

- **Mostrar franja e antenas em 1ª pessoa**: liga/desliga o addon.
- **Ajustes da franja (1ª pessoa) → Abrir**: abre a abinha de ajustes (no mesmo estilo de "Layout do HUD" e "Câmera sobre o ombro"). Enquanto ela está aberta, a câmera fica em 1ª pessoa para você ver o resultado ao vivo.

### Na abinha de ajustes

| Opção | O que faz |
|---|---|
| **Balanço da câmera** | 100% = balanço normal do Minecraft, 0% = sem balanço. Vale só em 1ª pessoa e precisa da opção "Balanço de visão" do Minecraft ligada. |
| **Mecha 1–4** | Escolhe qual das 4 mechas da frente ajustar (um `*` indica que ela foi alterada). |
| **Tamanho** | De x0.25 (pequena) até x2.00 (o dobro). A mecha cresce a partir da raiz. |
| **Posição X / Y / Z** | Em pixels do modelo: X = direita, Y = cima, Z = para trás (negativo = para frente). De -8 a +8. |
| **Resetar mecha** | Volta a mecha escolhida para o padrão. |

Tudo é salvo em `config/dmzfphair-client.properties` ao fechar a abinha. Esse arquivo também tem `offsetX/Y/Z`, que movem a franja e as antenas juntas.

## Compilando

Requisitos: **JDK 17**.

### Opção A — GitHub Actions (recomendado)

1. Suba este projeto num repositório seu.
2. A cada push o workflow `.github/workflows/build.yml` baixa o código do DragonMine Z, compila e gera o `.jar` do addon em **Actions → (execução) → Artifacts**.
3. Para compilar contra outra versão do DMZ, use **Actions → Build → Run workflow** e informe o branch/tag em `dmz_ref`.
4. Criando uma tag `v1.0.0` (por ex.), o workflow publica o `.jar` numa Release.

### Opção B — Local

1. Baixe o jar oficial do DragonMine Z da mesma versão que você joga.
2. Coloque em `libs/` com o nome `dragonminez-<versão>.jar` (ex.: `libs/dragonminez-2.2.1.jar`).
3. Se a versão for outra, ajuste `dmz_version` em `gradle.properties`.
4. Rode:
   ```bash
   ./gradlew build        # Linux/macOS
   gradlew.bat build      # Windows
   ```
5. O addon fica em `build/libs/dmzfphair-1.0.0.jar`. Coloque na pasta `mods` junto com o DragonMine Z.

## Como funciona

- `CameraHairRenderer` desenha a franja presa à câmera:
  - na 1ª pessoa normal, junto com as mãos (`RenderHandEvent`);
  - no modelo animado do DMZ, logo após as entidades (`RenderLevelStageEvent`), já que nesse modo o DMZ não desenha as mãos vanilla.
  - O penteado vem do `HairStyleResolver` do DMZ, a física é a do próprio DMZ (`HairEntityState.simulate`) numa instância separada, e cada mecha é desenhada pelo `HairMeshBuilder` com seu próprio tamanho e posição.
- `FpHairSettingsScreen` é a abinha de ajustes.
- `ConfigMenuScreenMixin` adiciona o toggle e a abinha na aba Visuais do DMZ.
- `BobViewMixin` escala o balanço de câmera do Minecraft em 1ª pessoa.

## Compatibilidade

- Feito com base no DragonMine Z **2.2.1** (Forge 47.x, GeckoLib 4.8.x).
- O addon usa classes internas do DMZ (sistema de cabelo e menu). Uma atualização do DMZ que mude essas classes pode exigir ajuste no addon.

## Licença

GPL-3.0, a mesma do DragonMine Z. Dragon Ball pertence a Akira Toriyama / Shueisha / Toei Animation.
