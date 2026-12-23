---
name: repo-bootstrap-and-wrapper
description: Use when a clone of fitness-system has to build on a machine that has never built it, when README's ./gradlew command is the promise being tested, or when CI and local Gradle versions disagree. Adds and proves the Gradle wrapper and the ignore rules a fresh clone needs.
---

# Repo bootstrap: wrapper, JDK, first green build

## When to use
- A new machine, container or agent workspace has to build this repo from a fresh clone.
- Someone (a person or an agent) is about to write "the build works" or "run ./gradlew".
- .github/workflows/*.yml and a local build disagree about the Gradle version.
- Before any release work: release-apk.yml builds what a developer can reproduce.

**Not for**: changing application code, changing SDK levels (see dependency-and-sdk-policy), or CI step ordering (see ci-gate-fail-closed).

## The state this skill exists to fix
On main the repo has settings.gradle.kts, build.gradle.kts, gradle.properties and app/build.gradle.kts, and **no wrapper**: there is no gradlew, no gradlew.bat and no gradle/wrapper/ directory. README.md still documents:

    ./gradlew :app:testDebugUnitTest
    ./gradlew :app:assembleDebug

So the documented first command fails on a clean clone, and every workflow works around it by installing Gradle itself (gradle/actions/setup-gradle@v4 with gradle-version '8.9', then bare gradle ...). Two consequences: the README is false for anyone outside CI, and local/CI versions can drift without anything failing.

## The rule
The build entry point is the wrapper in the repo, pinned to the same Gradle version CI uses. If the wrapper is missing, adding it is the first task, not a nice-to-have, and the README command is only correct after git ls-files gradlew prints a path.

## Steps
1. Confirm the gap before touching anything:
       git ls-files | grep -E '^(gradlew|gradle/wrapper/)' ; echo "exit=$?"   # no output = no wrapper
       grep -rn "gradle-version" .github/workflows/
   Read the version CI pins. As of this writing it is 8.9 in android.yml, apk-proof.yml and screen-tour.yml.
2. Generate the wrapper with a Gradle that can run (locally: any 8.x on PATH):
       gradle wrapper --gradle-version 8.9 --distribution-type bin
   This writes gradlew, gradlew.bat, gradle/wrapper/gradle-wrapper.jar and gradle/wrapper/gradle-wrapper.properties.
3. Pin and verify the distribution. In gradle/wrapper/gradle-wrapper.properties keep distributionUrl=https\://services.gradle.org/distributions/gradle-8.9-bin.zip and add distributionSha256Sum=<the published sha256 for that zip>. A wrapper without a checksum is a supply-chain hole, not a convenience.
4. Prove the wrapper works from a clean clone, not from your dirty tree:
       git stash -u || true
       ./gradlew --version                      # expect Gradle 8.9, JVM 17
       ./gradlew :app:testDebugUnitTest --no-daemon --stacktrace
       ./gradlew :app:assembleDebug --no-daemon --stacktrace
   The JDK must be 17 (app/build.gradle.kts sets sourceCompatibility = VERSION_17). If java -version is not 17, fix the JDK before blaming the build.
5. Point CI at the wrapper so the pinned version is the only one in play: replace gradle ... invocations with ./gradlew ... in the step that runs the build, and keep setup-gradle only for its cache. Do this in one PR, after the wrapper is on main.
6. Update the docs that promise the command: README.md ("البناء والاختبار"), and any docs/work/* page that says ./gradlew.
7. .gitignore must not exclude the wrapper. gradle/wrapper/gradle-wrapper.jar is committed on purpose; ignore gradle/ only if you also un-ignore the wrapper jar.

## Failure modes this prevents
- The README's first command failing on a clean clone, so the only place the app builds is CI.
- Local Gradle 8.7 and CI Gradle 8.9 producing different Kotlin/KSP behaviour, and the difference surfacing as "works for me".
- A contributor installing an unpinned Gradle and silently changing the build.
- A wrapper jar pulled from an unverified URL.

## Evidence required before done
- git ls-files gradlew gradlew.bat gradle/wrapper/gradle-wrapper.properties gradle/wrapper/gradle-wrapper.jar prints all four paths.
- ./gradlew --version output showing Gradle 8.9 and JVM 17.
- A CI run id for :app:testDebugUnitTest and one for :app:assembleDebug executed through ./gradlew, green on the merge result.
- The README hunk in the same PR, so the documented command and the repo agree.

## Relation to the existing library
- Extends .github/skills/build-release/android-gradle-build-logic and .github/skills/build-release/android-gradle-expert: they cover build logic, version catalogs and plugin wiring; **this skill wins** on the wrapper, the pinned distribution and the first-green-build procedure for this repo. Use theirs for module and build-logic design.
- Extends team/skills/gradle-kotlin-dsl-doctor (Spring-oriented, general Gradle repair): this skill wins for this repo's wrapper and bootstrap question.
