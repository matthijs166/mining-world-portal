# Mining Portal

Mining Portal is a NeoForge mod for Minecraft 1.21.1. It adds a blue portal
that connects the Overworld with the Mining World dimension.

## Requirements

- Minecraft 1.21.1
- NeoForge 21.1.268 or newer
- Mining World 1.1 or newer

Install Mining Portal, NeoForge, and Mining World on both the client and server.
The Mining World mod is a required dependency.

## Using the portal

Build a rectangular frame from dirt, at least 2 blocks wide by 3 blocks high
inside. The interior must be clear. Corners are optional, and the frame can be
up to 21 blocks wide and high. Use flint and steel on the interior to ignite it.
Portals lead to the Mining World dimension; using one there returns to the
Overworld.

## Building and testing

The project targets Java 21. The `refrence/miningworld-1.21.1-1.1.jar` file is
used as the Mining World dependency for the development runtime and tests.

Run the unit tests:

```sh
./gradlew test
```

Build the mod:

```sh
./gradlew build
```

The distributable mod jar is written to `build/libs/`. A built copy is also
included at `dist/miningportal-1.0.0.jar`. For development, use
`./gradlew runClient` or `./gradlew runServer`; these tasks include the
repository's local Mining World jar.
