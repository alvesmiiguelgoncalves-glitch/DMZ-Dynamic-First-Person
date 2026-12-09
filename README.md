# DMZ: First Person Hair & Antennae

Addon **client-side** para o [DragonMine Z](https://github.com/DragonMineZ/dragonminez) (Forge 1.20.1) que mostra, em **primeira pessoa normal** (a do Minecraft, com as mãos):

- as **4 mechas da frente** do cabelo (face `FRONT` do sistema de cabelo do DMZ), **com a física**;
- as **antenas** dos namekuseijins (osso `antennas1`), com a cor do corpo.

O cabelo é desenhado **preso à câmera**, no mesmo passe em que o jogo desenha as mãos. Não usa o modelo animado de primeira pessoa do DMZ.

Inspirado nos mods de primeira pessoa do *Sparking! Zero*.

## Como ligar/desligar

No jogo: **Menu de configurações do DMZ → Visuais → "Mostrar franja e antenas em 1ª pessoa"** (fica logo abaixo de "Usar modelo animado em primeira pessoa").

> Deixe **desligada** a opção "Usar modelo animado em primeira pessoa" do DMZ. Se ela estiver ligada, o addon não desenha nada (o DMZ assume a primeira pessoa).

## Ajuste fino (opcional)

Para ajustar onde a franja aparece na tela, edite `config/dmzfphair-client.properties`:

```properties
enabled=true
showAntennae=true
# Deslocamento em pixels (1/16 de bloco), relativo à câmera
# X = direita | Y = cima | Z = para trás (negativo = para frente)
offsetX=0.0
offsetY=0.0
offsetZ=0.0
```

Exemplos: franja tampando muito a visão → `offsetY=1.5`; franja aparecendo pouco → `offsetZ=-1.0` ou `offsetY=-1.0`. Reabra o mundo depois de editar.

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

- `CameraHairRenderer` escuta o `RenderHandEvent` do Forge (passe das mãos em 1ª pessoa) e:
  - resolve o penteado atual com o `HairStyleResolver` do DMZ (inclui transformações e cor);
  - roda a **física do próprio DMZ** (`HairEntityState.simulate`) numa instância separada, usando a posição dos olhos e a rotação da câmera, com gravidade e vento reais;
  - desenha com o `HairMeshBuilder` do DMZ, filtrando só as mechas `FRONT`;
  - para namekuseijins, desenha o osso `antennas1` do modelo `raceparts`.
- `ConfigMenuScreenMixin` adiciona o toggle na aba Visuais do menu do DMZ (único mixin).

## Compatibilidade

- Feito com base no DragonMine Z **2.2.1** (Forge 47.x, GeckoLib 4.8.x).
- O addon usa classes internas do DMZ (sistema de cabelo e menu). Uma atualização do DMZ que mude essas classes pode exigir ajuste no addon.

## Licença

GPL-3.0, a mesma do DragonMine Z. Dragon Ball pertence a Akira Toriyama / Shueisha / Toei Animation.
