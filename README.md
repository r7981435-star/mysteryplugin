# MysteryPlugin

A Paper Minecraft plugin being developed through an image-only feature-design challenge.

The intended gameplay and interface are inferred from reference images supplied during development. Features will be documented here as they are implemented.

## Current status

- Project scaffold and Paper plugin entry point are in place.
- No gameplay features have been implemented yet.
- Target server: Paper 26.4.1.
- Build tool: Maven.
- Runtime/build Java: 25.

## Building locally

```bash
mvn clean package
```

The compiled plugin JAR is created in `target/`.

## Automatic releases

Every push to `main` (and manual workflow run) triggers GitHub Actions to:

1. Determine the next patch version, starting at `1.0.0`.
2. Set that version in the Maven project.
3. Build the plugin with Java 25.
4. Create a GitHub Release named with the version tag.
5. Attach the compiled JAR to the release.

Release tags use the format `vMAJOR.MINOR.PATCH`.

## Compatibility

Paper 26.4.1 is the initial target. Compatibility with other server versions is unverified.
