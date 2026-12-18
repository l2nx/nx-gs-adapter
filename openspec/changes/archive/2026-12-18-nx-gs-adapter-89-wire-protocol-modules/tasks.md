## 1. Build

- [x] 1.1 Version catalog: `netty-buffer` 4.2.20.Final, `lombok` 1.18.48, JUnit 6.1.3 under its own aliases
- [x] 1.2 Shared build script of the protocol modules: JDK 25 toolchain, `--release 21`, sources and javadoc jars, one version, POM with the licenses found in the sources, signing
- [x] 1.3 `settings.gradle.kts`: four projects named by artifact id, each with its `projectDir`

## 2. Modules

- [x] 2.1 `protocols/codec`: sources, tests and test fixtures; package `app.l2nx.protocol.codec`, test resources and `META-INF/services` files included; fixtures published
- [x] 2.2 `protocols/login/c621/packet`: sources and tests
- [x] 2.3 `protocols/game/p267/packet`: sources and tests
- [x] 2.4 `protocols/game/p557/packet`: sources, tests and `golden-packets.csv`
- [x] 2.5 `LICENSES/MIT.txt`

## 3. Release pipeline

- [x] 3.1 `publish.yml`: the tag prefix `protocols` checks all four modules, then publishes them at one version; JDK 25 for this prefix; the fallback version check covers it
- [x] 3.2 Release notes and docs jobs accept the `protocols` prefix

## 4. Verification

- [x] 4.1 The number of tests per module equals the number in `nx-l2` at `78e35cf20`, all green
- [x] 4.2 Full build of the repository; the adapter modules resolve no protocol artifact and the protocol modules resolve no `nx-gs-*` one
- [x] 4.3 A locally published build loads on Java 23 and round-trips a `p557` packet

## 5. Docs

- [x] 5.1 `CLAUDE.md`: module table, the Java 8 rule and its exceptions, tag prefixes
- [x] 5.2 `README.md`: the protocol artifacts
- [x] 5.3 `docs/TODO.md`: nx-l2#259, nx-pulse#49
