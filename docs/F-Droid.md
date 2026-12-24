# Putting LocalWallet on F-Droid

F-Droid builds the app itself from the tagged source, compares the result with the APK on the GitHub
release, and then publishes that APK with our signature. People can move between GitHub and F-Droid
without reinstalling.

## When

F-Droid asks for at least six months of public development, unless the app already has users or its
author maintains other apps there. This repository has been public since 25 December 2026, so plan
for late June 2027, or sooner if people are using it and you can show it.

## Already in place

- GPL-3.0 licence, own name, icon and application id, no proprietary libraries or network access
- Name, description, icon, screenshots and changelog in `fastlane/metadata/android/en-US`
- Builds without the signing key, and two clean builds of the same commit are identical

## Submitting

1. Create an account on [gitlab.com](https://gitlab.com) and fork
   [fdroiddata](https://gitlab.com/fdroid/fdroiddata). Keep the fork public.
2. In the fork, create a branch named `io.github.abhaykabdwal.localwallet`.
3. Add `metadata/io.github.abhaykabdwal.localwallet.yml` with the recipe below. Use the newest release:
   change the version name, the version code and the full commit hash (`git rev-parse v1.7.0`).
4. Commit it as `New App: io.github.abhaykabdwal.localwallet`. GitLab builds it for you. If a check
   fails, its log says why; fix the file and commit again. If GitLab asks for a phone number or a card,
   don't enter one. Mention it in the merge request instead.
5. Open a merge request to `fdroid/fdroiddata` titled `New app: LocalWallet`. Fill in the checklist,
   say what sets the app apart, and add screenshots.
6. Answer the reviewers' questions. Once it is merged, the app appears after F-Droid's next build,
   usually within a few days.

## Recipe

```yaml
Categories:
  - Finance Manager
License: GPL-3.0-only
AuthorName: Abhay Kabdwal
SourceCode: https://github.com/AbhayKabdwal/LocalWallet
IssueTracker: https://github.com/AbhayKabdwal/LocalWallet/issues
Changelog: https://github.com/AbhayKabdwal/LocalWallet/releases

AutoName: LocalWallet

RepoType: git
Repo: https://github.com/AbhayKabdwal/LocalWallet.git
Binaries: https://github.com/AbhayKabdwal/LocalWallet/releases/download/v%v/LocalWallet-v%v.apk

Builds:
  - versionName: 1.7.0
    versionCode: 18
    commit: ef6f6739109b6686233fe89b5eabf190133a9f4a
    subdir: app
    gradle:
      - yes

AllowedAPKSigningKeys: 9f45c9672e9d9a644189b9a7a983e2687365819e9dbfdb52929302ecec2bc5a7

AutoUpdateMode: Version
UpdateCheckMode: Tags ^v[0-9.]+$
UpdateCheckData: gradle/libs.versions.toml|version-code = "(\d+)"|.|version-name = "(.+)"
CurrentVersion: 1.7.0
CurrentVersionCode: 18
```

The app builds with JDK 21. If F-Droid's server uses another version, the build log will show it, and
the reviewers can say which setup line to add.

## Every release after that

1. Raise `version-name` and `version-code` in `gradle/libs.versions.toml`.
2. Add `fastlane/metadata/android/en-US/changelogs/<version code>.txt`, at most 500 characters.
3. Commit first, then build the APK from that commit in a fresh clone. Building before committing puts
   the wrong commit id inside the APK, and F-Droid's comparison fails.
4. Tag it `vX.Y.Z` and attach the APK as `LocalWallet-vX.Y.Z.apk`. F-Droid finds it by itself.
