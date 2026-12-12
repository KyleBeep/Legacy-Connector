# Port de Legacy Connector a Forge 1.20.1: plan de acción

Port no oficial. Objetivo inicial: cargar mods **1.12.2** en **Forge 1.20.1** (Java 17). Después, otra versión antigua (1.7.10 es la candidata natural: 1.12.2 ya reutiliza parte de su código de renderizado).

Punto de partida: `upstream/master` en `cd6e056a4` (2026-12-11).

## Decisiones

- **Fork** `LyotardCG/Legacy-Connector`, rama de trabajo `port/forge-1.20.1`. `master` queda igual que upstream para poder traer arreglos.
- **Otro mod id y nombre** (p. ej. `legacyconnector_forge`, "Legacy Connector (Forge 1.20.1 port)"), para no chocar con el original ni enviarle reportes ajenos.
- **GitHub Actions desactivadas** en el fork hasta adaptar los workflows (los originales publican en Modrinth/CurseForge).
- **Fuera de alcance al principio:** soporte de mods 1.20.1 (ya corren nativos), 1.6.4, 1.5.2, 1.4.7, 1.2.5, Beta 1.7.3, bridges opcionales (Curios, Jade, Patchouli, CraftTweaker, Thaumaturge, Tinkers). Se desactivan o eliminan del build, no se portan.

## Diferencias que hay que resolver

| Área | NeoForge 1.21.1 (actual) | Forge 1.20.1 (destino) |
|---|---|---|
| Java | 21 | 17 |
| Build | ModDevGradle | ForgeGradle 6 (o ModDevGradle legacy) + mixin refmaps |
| Nombres en ejecución | Mojang | SRG: el bytecode traducido, la reflexión y los access transformers deben resolver a SRG |
| Loader (descubrir/traducir jars) | `IModFileCandidateLocator` de NeoForge FML 4 | `IModLocator`/`IDependencyLocator` de Forge FML 47 |
| Objetos | Data components | NBT |
| Capabilities | `RegisterCapabilitiesEvent`, `Capabilities.*` | `ICapabilityProvider` + `LazyOptional` |
| Red | `CustomPacketPayload` + `StreamCodec` | `SimpleChannel` |
| Registros | `HolderLookup`, `RegistryFriendlyByteBuf` | API anterior |
| Datos | carpetas en singular (`recipe/`, `loot_table/`) | plural (`recipes/`, `loot_tables/`) |
| Mixins (202) | objetivos 1.21.1 | revisar uno a uno contra 1.20.1 |

## Fases

Cada fase termina con algo comprobable; no se pasa a la siguiente sin él.

### Fase 0: preparación
- Instalar JDK 17 (o dejar que Gradle lo provisione).
- Compilar el original sin cambios con JDK 21 (`./gradlew build`) para tener una línea base que funciona.
- Crear la rama `port/forge-1.20.1`.

**Listo cuando:** el original compila y sus tests pasan en esta máquina.

### Fase 1: esqueleto Forge 1.20.1
- Cambiar build a Forge 1.20.1 / Java 17, nuevo mod id, `mods.toml`.
- Excluir del build las versiones y bridges fuera de alcance.
- Arreglar el *loader* (descubrimiento y traducción de jars) contra el SPI de Forge.

**Listo cuando:** el mod vacío + loader arrancan en un servidor Forge 1.20.1 sin errores.

### Fase 2: traducción offline de 1.12.2
- Cambiar el destino de los nombres del remapeo a SRG 1.20.1.
- Adaptar `checkLegacyMod` (comprobación offline de enlaces).

**Listo cuando:** un mod 1.12.2 pequeño enlaza todas sus referencias offline.

**Resultado (2026-12-12):** hecho. `LegacyRemapper` mueve toda clase de Minecraft/Forge 1.12.2 bajo el prefijo del shim
(`legacyconnector/v1_12_2/...`), así que un mod traducido enlaza contra el shim y no contra Minecraft moderno: el destino de los
nombres no cambia con Forge. ElevatorMod 1.12.2-1.4.2 (`./gradlew checkLegacyMod -PlegacyJar=...`): 21 clases, 0 sin resolver, 0
referencias directas a miembros de Minecraft moderno en el jar traducido (285 referencias en total).
`checkLegacyMod` usa por ahora el índice del shim del build NeoForge base (`.port-cache/`), hasta que el shim compile en Forge.

Pendiente para fases siguientes: SRG solo afecta a lo que toca Minecraft moderno directamente. El shim lo reofusca ModDevGradle al
empaquetar; las clases que el loader genera en tiempo de ejecución (synth) y algunos transforms de compat usan nombres Mojang y en
producción necesitarán una pasada Mojang -> SRG (`Forge1201SourceOfficialMappingIndex.findMethodsByOfficialIdentity` ya da la
búsqueda por clase+descriptor). Medirlo con mods más grandes antes de implementarlo.

### Fase 3: shim 1.12.2 en servidor
- Portar `legacyconnector/v1_12_2` y `org/.../v1_12_2` (≈2.500 archivos): registros, bloques, objetos (NBT), tile entities, capabilities, red, recetas como data packs.
- Portar los mixins que hagan falta.

**Listo cuando:** un servidor con 2–3 mods 1.12.2 sencillos registra sus bloques/objetos y entra al mundo.

### Fase 4: cliente
- Portar el renderizado compartido de 1.7.10 que usa 1.12.2 (`RenderContext` y afines), modelos, blockstates, GUIs.

**Listo cuando:** en un cliente real se ven los bloques/objetos con textura y se abre una GUI.

### Fase 5: ampliar y publicar
- Probar mods 1.12.2 más grandes y corregir.
- Adaptar workflows (build y nightly propios), reactivar Actions.
- Documentar en el README que es un port no oficial.

### Fase 6: siguiente versión (1.7.10)
- Reutilizar el renderizado ya portado; portar `v1_7_10`.

## Riesgos

- **Tamaño:** miles de archivos tocados; no es un cambio de versión.
- **Upstream avanza a diario:** traer sus cambios será cada vez más difícil. Fijar el punto de partida y traer solo arreglos concretos.
- **Mods de prueba:** no se suben al repositorio (licencias); se guardan en carpetas ignoradas por git.
- **Licencia:** MIT; conservar `LICENSE` y `THIRD_PARTY_NOTICES.md`.
