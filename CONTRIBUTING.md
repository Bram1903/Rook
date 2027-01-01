# Contributing to Rook

Bug reports, fixes and new checks are all welcome. For anything larger than a small fix, open an
[issue](https://github.com/Bram1903/Rook/issues) first and wait for an answer, so you do not spend time on something that
will not be merged.

Rook is source available, not open source. Your change becomes part of Rook under the
[Contributor License Agreement](CLA.md), which gives the rights to it to Rook's author.

## Reporting a bug or a false flag

Search the [issues](https://github.com/Bram1903/Rook/issues) first. A good report has:

- a recording, or the versions of Rook and the server if no player is involved
- what happened, and what you expected
- the steps that cause it, if you know them

A false flag is a flag for something a vanilla client can do. To report one, you need to reproduce it without any mods and
have a recording of it, which `/rook record export <player>` makes. The
[wiki](https://github.com/Bram1903/Rook/wiki/Reporting-a-False-Flag) explains how. If it only happens with a popular mod,
you can still report it, but a fix is not promised, because it may open a bypass.

Put the recording in a `.zip` and add it to your issue. Everyone can download it there. It has no chat, passwords or
IP addresses of players, but it does have the names and versions of your plugins, Rook's settings, the server address the
player joined with, and the names of the player and those near them. To keep that private, record it on a test server or
send it in a **False** ticket on [Discord](https://discord.rook.ac).

Bypasses and exploits never go in an issue. [SECURITY.md](SECURITY.md) says where they do go.

## What gets merged

A check only flags what a vanilla client cannot do, on every supported version and at any latency. If a legitimate
player can trigger it, however rarely, it is not merged. Heuristics are not accepted. The checks for backtrack and fake
lag are the only exception.

Fix a false flag at its cause. Find out what vanilla does and make Rook follow it, because a higher threshold only hides
the problem. Name the class and method in Mojang's code that you followed, and the version you read.

Never copy code from another anticheat, a cheat client, or a project whose license does not allow it.

## Making a change

You need Java 17 or newer to run Gradle, which downloads the Java 25 that Rook is built with.

```bash
./gradlew spotlessApply build
```

This formats the code, adds the license headers and runs the tests. Try your change on a real server too, which
`./gradlew :rook-plugin:runServer` starts for you.

Follow the code around you. Use Mojang's names where Mojang has one, and keep classes small. Only write a comment for a
reason that the code cannot show, such as a quirk of vanilla. Code that runs for every packet or tick should not
allocate without need, and a change made for speed comes with measurements.

Commits have a [Conventional Commits](https://www.conventionalcommits.org) title in lowercase, such as
`fix(engine): keep consumed knockback through a relative teleport`. Server owners read these titles in the changelog.

## Opening a pull request

Keep it to one subject, and leave unrelated formatting out. Describe what changes and why, and how you tested it. Add a
test where the mistake could come back unnoticed.

On your first pull request, a bot asks you to sign the [Contributor License Agreement](CLA.md). You sign it once,
and you can do it ahead of time on [cla-assistant.io](https://cla-assistant.io/Bram1903/Rook).

Reviews happen in spare time, so they can take a while. A change that works can still be declined when it costs more to
maintain than it brings.

## Using AI

You can use AI tools, but the work is yours. Understand every line, run the build, and try the change on a server. Look
up what a tool tells you about Minecraft in Mojang's code, since it is often wrong there and never sounds like it. If a
tool wrote a large part of the change, say so.

Write issues, descriptions and answers to a review yourself. Generated pull requests that nobody checked are closed
without a review, and whoever keeps sending them is blocked.

## Your fork

You can keep a private fork for your own servers. A public fork is only for preparing changes to this repository, and
may not publish builds. [LICENSE-ADDITIONAL.md](LICENSE-ADDITIONAL.md#public-forks) has the exact terms.

## Changing the API

`rook-api` is what other plugins build against, so what it has is hard to take back.

- A type Rook implements is an interface marked `@ApiStatus.NonExtendable` and may gain methods. A type a plugin
  implements has one method and only ever gains default ones.
- No public record and nothing sealed, since neither can grow. A value a plugin builds is such an interface too, with its
  factories on it. What implements it is not public, or lies in an `internal` package, which may change at any time.
- An enum says in its Javadoc that it may gain constants. None is renamed or removed inside a major version.
- A signature has types of the JDK, Paper and Rook alone. Text is MiniMessage in a `String`.
- A lookup returns an `Optional`, a list is an immutable snapshot, and time is a `Duration` or an `Instant`.
- Every method is safe from any thread and says so. One that changes a player returns at once and runs on the player's
  connection thread.
- What is new or may still change is `@ApiStatus.Experimental`, and so is every member that uses such a type. The build
  fails otherwise. The annotation is removed once the design is settled, and never added back.
- What leaves is `@Deprecated(since = "…")`, names its replacement, and is removed in the next major version at the
  earliest.
- An event sits in `event` below its subject, and is a `RookUserEvent` unless it is about no player, as
  `RookReloadEvent` is. None is made where nobody listens. A listener changes one only through its setters, which throw
  once its outcome is final.
- No secret is in an event or a return value: a changed setting is given by its key.
- Every public member has Javadoc in the style of the JDK. The build fails without it.

Every build compares the API with the version in `apiReleased` of `gradle.properties`. It fails on a change that stops a
plugin from running or compiling, unless the part is experimental or the major version is a new one. Raise `apiVersion`
with the first change after a release: the minor version for something new, the patch version for a fix.

## Releasing

This part is for maintainers.

`version` in `gradle.properties` is the line, such as `1.0`. The build adds the number of commits since it changed, so
nobody raises a number. Raise the line when an owner has to do something after an update.

- **Every push to `main`** that changes more than documents is published as an alpha, with its commits as the changelog. So
  the header of a commit is what an owner reads.
- **The Release workflow** makes an alpha the release, the newest one or the one you name. It is the same jar.
- **The Withdraw workflow** makes a release an alpha again. Servers with RookLoader go back to the release before it at
  their next start.
- **Modrinth and GitHub** get the same builds. Modrinth is left out where `MODRINTH_TOKEN` is not set. On GitHub every build
  is a release, an alpha is a pre-release, and the `builds` release has the list that servers read.
- **RookLoader** is released on GitHub by the push that raises `loaderVersion`, unless that is a `-SNAPSHOT`. Change the
  link in `README.md` in the same commit.
- **History on `main` is never rewritten** once a build is published, since the numbers are counted from it.

### The API

`rook-api` goes to Maven Central from a maintainer's machine only. No workflow publishes it, and a version there can
never be changed or deleted.

1. Commit and push `apiVersion` with the version to release, such as `1.1.0`.
2. Run `./gradlew :rook-api:publishToMavenCentral`. It runs every check and test of the API and the plugin, signs with
   the gpg key your commits are signed with, and uploads. It refuses a snapshot, a version that is not newer, uncommitted
   or unpushed changes, a workflow, and an `apiReleased` that is not the newest version on Maven Central.
3. Look at the upload on [central.sonatype.com](https://central.sonatype.com/publishing/deployments) and publish it there.
4. Once it is on Maven Central, set `apiReleased` to it and push. Then change the version on the
   [API page](https://github.com/Bram1903/Rook/wiki/API) of the wiki.

The Gradle properties `mavenCentralUsername` and `mavenCentralPassword` are a token of your account there. They belong in
`~/.gradle/gradle.properties`, never in this repository. `signing.gnupg.keyName` names another key than that of your
commits. `./gradlew :rook-api:publishToMavenLocal` needs neither.

### Trying it out

`./gradlew -PdryRun publishBuild publishLoader` prints what would be sent, and so do `releaseBuild` and `withdrawBuild`
with `-Pbuild=1.0.412`.

A new Minecraft version goes into `MinecraftReleases` in `build-logic`. When an older RookLoader can no longer start a new
Rook, raise `Rook-Contract` in `rook-plugin/build.gradle.kts` and `CONTRACT` in the loader's `RuntimeJar`.
