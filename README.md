# Mining Portal

A NeoForge mod for Minecraft 1.21.1 that adds a dirt-framed portal to the
[Mining World](https://modrinth.com/mod/extra-mining-world) dimension.

## Install on an existing server

1. Back up the world and stop the server.
2. Keep the existing Mining World mod in the server's `mods` directory. This
   mod requires Mining World 1.1 or later and NeoForge 21.1.268 or later for
   Minecraft 1.21.1; the tested combination is Mining World 1.1 and NeoForge
   21.1.268.
3. Copy **only** `dist/miningportal-1.0.0.jar` to the server's `mods`
   directory, then restart. Remove any older *Mining Portal* jar to avoid
   duplicate mod IDs; do not remove or replace the Mining World jar.
4. Install matching Mining Portal and Mining World versions on each client.

Mining World is a separate required runtime dependency: its classes, data,
and jar are not bundled in Mining Portal. Setup does not install or modify any
server, client, or world.

## Using the portal

Build a vertical rectangular frame from dirt, grass blocks (including snowy
grass), podzol, mycelium, or moss blocks, in any combination. Dirt can naturally
turn into grass without extinguishing the portal. Its clear interior must be
2–21 blocks wide and 3–21 blocks high; corners are optional. Light the inside
face with flint and steel. Breaking the frame extinguishes the portal.
Travel from any other dimension goes to Mining World; travel from Mining World
goes to the Overworld.

The mod searches for a portal within 16 blocks horizontally at any height.
Otherwise it attempts to create a 2-by-3 portal near the destination surface.
It only builds where there is sufficient air. It fills air below the footprint
and preserves existing frame materials directly under the frame; it will not
clear existing blocks in the portal's space or replace other blocks under its frame.
If no suitable spot exists within that radius or the dimension is unavailable,
the teleport is cancelled and the server logs a warning or error. Portal
searches can load chunks.

## Setup, build, and tests

On macOS or Linux (x64 or ARM64), install `curl`, `tar`, and either `shasum`
or `sha256sum`, then run:

```sh
./setup.sh
```

Setup uses Java 21 from `JAVA_HOME` or `PATH` when available. Otherwise it
downloads a pinned Eclipse Temurin 21 JDK into ignored `.deps/`; it does not
install Java system-wide. It downloads the official Mining World 1.1 jar from
Modrinth into `.deps/`, verifies the SHA-256 hashes, and uses the Gradle wrapper
to download Gradle, NeoForge, Minecraft, and test dependencies. The wrapper
also verifies the Gradle distribution checksum. Internet access to GitHub,
Modrinth, Gradle, NeoForge, Maven Central, and Minecraft/Mojang download hosts
is needed on the first run.

Setup runs the build, unit tests, jar separation check, and dedicated GameTest
server; only after they succeed does it update `dist/miningportal-1.0.0.jar`.
The original build output is `build/libs/miningportal-1.0.0.jar`. No Mining
World jar is copied to `dist/` or a server. On Windows, use WSL or supply Java
21 and run the Gradle wrapper manually.

To run individual commands later, set `JAVA_HOME` to a JDK 21 installation.
When setup downloaded it, the path is `.deps/jdk-21.0.13.1+2/Contents/Home` on
macOS or `.deps/jdk-21.0.13.1+2` on Linux. For example:

```sh
./gradlew test               # frame-shape unit tests
./gradlew runGameTestServer  # in-world integration tests
./gradlew build              # compilation, unit tests, and jar check
./gradlew runClient          # optional interactive client
```

`runGameTestServer` uses the isolated `build/gametest-run/` directory, not the
normal development `run/` directory or an existing server. A visual client
check and multiplayer player round trip are still recommended before deploying.

## Notes for future maintainers and agents

- The reference is **not tracked**. Its official source is Modrinth project
  `ZODdNTs0`, version `OYrK6jaC`; `setup.sh` pins the exact download and
  SHA-256. Do not copy it into source, `dist/`, or the final jar. The original
  repository history may still contain earlier copies.
- The production code uses the dimension key
  `miningworld:digging_dimension`; no Mining World Java classes are compiled
  into this mod. The `runtimeOnly` dependency supplies the existing mod for
  development runs and NeoForge's JUnit launcher, not `jarJar`.
- Initial handoff code used an unsupported `localRuntime` configuration, the
  wrong `Portal` package, and a static `properties()` name that clashes with
  Minecraft's API. The fixes are intentional. Without the runtime dependency,
  NeoForge's JUnit launcher fails before executing tests because Mining World
  is required.
- NeoForge's GameTest server normally creates a flat world without modded
  dimensions. `generateGameTestPreset` reads the real dimension definition from
  the downloaded jar into a **test-only** preset. The separate `gameTest`
  source set and `miningportaltest` mod prevent this preset and the test code
  from affecting normal runs or the distributed jar. `verifyModJar` checks
  this and rejects bundled jars or Mining World contents.
- The GameTests exercise ignition, permission checks, portal collapse, safe
  construction, and an entity round trip through the actual Mining World
  dimension. Unit tests cover frame geometry and both axes. Tests do not replace
  visual or multiplayer checks.
- Keep `dist/`, `mod_version` in `gradle.properties`, the filename in `setup.sh`,
  and these installation instructions consistent when releasing a new version.
  Update the JDK, Gradle, and Mining World checksums when deliberately changing
  their pinned downloads.
