# Build and test

- Android builds use JDK 17 and the Android SDK configured in `local.properties`.
- Build release variants with `./gradlew assembleDomesticRelease assemblePlayRelease`.
- Run app unit tests with `./gradlew testDomesticReleaseUnitTest testPlayReleaseUnitTest`.
- Verify generated legal pages with `python3 tools/build_legal.py --check`.
- Release builds require the signing properties and keystore described by the local release environment; never commit signing files.
