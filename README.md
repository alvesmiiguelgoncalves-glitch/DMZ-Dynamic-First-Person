# DMZ: First Person Hair & Antennae

Addon **client-side** para o [DragonMine Z](https://github.com/DragonMineZ/dragonminez) (Forge 1.20.1) que mostra em primeira pessoa:

- as **4 mechas da frente** do cabelo (face `FRONT` do sistema de cabelo do DMZ), **com a física**;
- as **antenas** dos namekuseijins (osso `antennas1`), com a cor do corpo.

O cabelo é desenhado **preso à câmera**. Funciona tanto na primeira pessoa normal do Minecraft quanto no **modelo animado de primeira pessoa** do DMZ.

Inspirado nos mods de primeira pessoa do *Sparking! Zero*.

## Opções no jogo

**Menu de configurações do DMZ → Visuais**, logo abaixo de "Usar modelo animado em primeira pessoa":

- **Mostrar franja e antenas em 1ª pessoa**: liga/desliga o addon.
- **Ajustes da franja (1ª pessoa) → Abrir**: abre a abinha de ajustes (no estilo de "Layout do HUD" e "Câmera sobre o ombro"). Enquanto ela está aberta, a câmera fica em 1ª pessoa para você ver o resultado ao vivo.
- **Mostrar mechas do topo (T-1 a T-4)**: opcional, desligado por padrão.

**Menu de configurações do DMZ → Jogabilidade**, abaixo de "Câmera sobre o ombro" (só aparecem se os mods estiverem instalados):

| Opção | Mod | O que faz |
|---|---|---|
| **Usar câmera livre** | Better Third Person | Ligado: a 3ª pessoa usa a câmera livre do BTP. Desligado: usa a "Câmera sobre o ombro" do DMZ. |
| **Câmera sobre o ombro ao voar** | Better Third Person | No modo BTP, troca para o ombro do DMZ enquanto você voa com o DMZ. |
| **Câmera dinâmica** | Camera Overhaul | Liga/desliga o Camera Overhaul. |
| **Câmera dinâmica ao voar** | Camera Overhaul | Desligado: o Camera Overhaul é pausado enquanto você voa com o DMZ e volta ao pousar. |

Só o voo do DMZ conta (voo do criativo, elytra e outros mods não). No modo BTP, o lock-on do DMZ continua usando o ombro do DMZ.

### Na abinha de ajustes

| Opção | O que faz |
|---|---|
| **Balanço do cabelo** | Só para a franja: 100% = acompanha o balanço do Minecraft, 0% = parada. Não mexe no balanço do mundo nem das mãos. Precisa da opção "Balanço de visão" do Minecraft ligada. |
| **Mecha 1–4 / T-1–T-4** | Escolhe a mecha (as T só aparecem com "Mostrar mechas do topo" ligado). Um `*` indica que ela foi alterada. |
| **Tamanho** | De x0.25 até x2.00. A mecha cresce a partir da raiz. |
| **Posição X / Y / Z** | Em pixels: X = direita, Y = cima, Z = para trás (negativo = para frente). De -8 a +8. |
| **Resetar mecha** | Volta a mecha escolhida para o padrão do addon. |

Tudo fica em `config/dmzfphair-client.properties`.

## Atalhos

Em **Opções → Controles → DMZ: Franja e Câmera**. Todos vêm **sem tecla**:

- Alternar Ombro (DMZ) / Câmera Livre (BTP)
- Ligar/desligar Câmera Dinâmica (Camera Overhaul)
- Ligar/desligar Modelo em 1ª Pessoa (do DMZ)
- Ligar/desligar Franja em 1ª Pessoa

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

- `GameRendererHandPassMixin` chama o `CameraHairRenderer` dentro do passe das mãos do Minecraft (FOV fixo, depth limpo). Funciona na 1ª pessoa normal e no modelo animado do DMZ, e o FOV do jogo não altera a franja.
- `CameraHairRenderer` resolve o penteado com o `HairStyleResolver` do DMZ, roda a física do próprio DMZ numa instância separada e desenha cada mecha com seu tamanho/posição. O balanço do cabelo é calculado ali mesmo, com a porcentagem do addon.
- `FpHairSettingsScreen` é a abinha de ajustes; `ConfigMenuScreenMixin` coloca as opções no menu do DMZ.
- `OverShoulderCameraMixin` (DMZ) e `BtpCameraManagerMixin` (Better Third Person, aplicado só se o mod existir) decidem qual câmera de 3ª pessoa fica ativa.
- `CameraOverhaulCompat` controla o Camera Overhaul por reflexão (sem dependência de compilação).
- `FpHairKeys` registra os atalhos.

## Compatibilidade

- Feito com base no DragonMine Z **2.2.1** (Forge 47.x, GeckoLib 4.8.x).
- Integrações testadas contra Better Third Person **1.9.0** e Camera Overhaul **2.1.2** (ambos opcionais).
- O addon usa classes internas do DMZ (sistema de cabelo e menu). Uma atualização do DMZ que mude essas classes pode exigir ajuste no addon.

## Licença

GPL-3.0, a mesma do DragonMine Z. Dragon Ball pertence a Akira Toriyama / Shueisha / Toei Animation.
