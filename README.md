# DMZ: First Person Hair & Antennae

Addon **client-side** para o [DragonMine Z](https://github.com/DragonMineZ/dragonminez) (Forge 1.20.1) que mostra, no modo de **primeira pessoa animado** do DMZ:

- as **4 mechas da frente** do cabelo (face `FRONT` do sistema de cabelo do DMZ), **com a física**;
- as **antenas** dos namekuseijins (osso `antennas1`), com a cor do corpo e o tint de aura/transformação.

Inspirado nos mods de primeira pessoa do *Sparking! Zero*.

## Como ligar/desligar

No jogo: **Menu de configurações do DMZ → Visuais → "Mostrar franja e antenas em 1ª pessoa"** (fica logo abaixo de "Usar modelo animado em primeira pessoa").

> A opção **"Usar modelo animado em primeira pessoa"** do DMZ precisa estar ligada, porque é esse modo que desenha o corpo do jogador em primeira pessoa.

## Ajuste fino (opcional)

Se a franja ficar "cortada" pela câmera ou tampar demais a visão, edite `config/dmzfphair-client.properties`:

```properties
enabled=true
showAntennae=true
# Deslocamento em pixels do modelo (1/16 de bloco), no espaço da cabeça
offsetX=0.0
offsetY=0.0
offsetZ=0.0
```

Teste valores pequenos (ex.: `offsetZ=1.0` ou `-1.0`) e reabra o mundo.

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

Tudo é feito com Mixins nas classes do DMZ (nada do DMZ é alterado em disco):

| Mixin | O que faz |
|---|---|
| `DMZHairLayerMixin` | Libera o cabelo em 1ª pessoa e filtra para mostrar só as mechas `FRONT` |
| `DMZRacePartsLayerMixin` | Renderiza só o osso `antennas1` dos namekuseijins em 1ª pessoa |
| `ConfigMenuScreenMixin` | Adiciona o toggle na aba Visuais do menu do DMZ |

## Compatibilidade

- Feito com base no DragonMine Z **2.2.1** (Forge 47.x, GeckoLib 4.8.x).
- Como usa Mixins em classes internas do DMZ, uma atualização do DMZ que renomeie esses métodos pode quebrar o addon. Nesse caso o jogo avisa no crash qual injeção falhou — é só ajustar o mixin correspondente.

## Licença

GPL-3.0, a mesma do DragonMine Z. Dragon Ball pertence a Akira Toriyama / Shueisha / Toei Animation.
