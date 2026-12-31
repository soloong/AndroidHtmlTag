# Release checks · 1.0.0

Use JDK 17, Android SDK 35, Python 3.9+ and GnuPG. The repository builds a Java JAR and three Android AARs. Java API docs use Javadoc and Kotlin API docs use Dokka. The `stageCentral` task is local.

```sh
./gradlew :core:test :htmltag:lintRelease :htmltag-ktx:lintRelease :htmltag-compose:lintRelease stageCentral
python3 tools/check_api.py
./gradlew -PuseStaging :demo:assembleDebug :demo:assembleDebugAndroidTest :comparison:assembleDebug :comparison:assembleDebugAndroidTest
```

Review any public JVM signature changes, including changes to the legacy Java package. Update the baseline with `python3 tools/check_api.py --update` only after review. This check does not cover source-level Kotlin changes or rendering behavior.

On an isolated emulator, run the [comparison checks](benchmarks.md) and verify the original demo.

```sh
adb install -r demo/build/outputs/apk/debug/demo-debug.apk
adb install -r demo/build/outputs/apk/androidTest/debug/demo-debug-androidTest.apk
adb shell am instrument -w io.github.soloong.androidhtmltag.demo.test/io.github.soloong.androidhtmltag.demo.RenderingSmokeTest
```

Expect the 15-example OK report and the comparison PASS report. Inspect the screenshot, alt text, image loading, both link callbacks and the scroll measurements.

## Central Portal

Verify ownership of `io.github.soloong` and that the public signing key is available to Central. Set `GPG_KEY_ID` to select a key if needed. Unlock it in your own terminal using GnuPG. Never place secrets in the repository.

```sh
export GPG_TTY=$(tty)
python3 tools/central_bundle.py
```

The script verifies the Maven coordinates, artifacts and all four Gradle checksums, creates and verifies detached ASCII signatures and writes `build/central-1.0.0.zip`. It does not upload. Submit the signed archive through [Central Portal](https://central.sonatype.com/publishing/deployments), check validation and the four coordinates before final publication. Confirm dependency resolution without `-PuseStaging` in an independent consumer and update the README availability note only after the artifacts are public. See [Central requirements](https://central.sonatype.org/publish/requirements/).
