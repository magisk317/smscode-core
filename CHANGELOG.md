# Changelog

## Unreleased

### Added
- Verified the native leg of the `rule` engine: the common suites run green on a macosArm64 host
  (41 tests on the Kotlin/Native unified regex engine, the same engine iosArm64 ships), covering
  the inline (?i keyword group, lookbehind/lookahead and CJK/Eastern-Arabic digit cases.
- Ported the `rule` unit suites to `commonTest` (kotlin.test) so every target runs them: on iOS the
  suite doubles as the acceptance gate proving the Kotlin/Native regex engine accepts the keyword
  vocabulary (inline (?i groups, lookbehind/lookahead, CJK ranges) before code extraction is enabled.
  `jvmTest` keeps the JUnit 5 runner through `kotlin("test-junit5")`.
- Added `rule.notification.NotificationSmsCodeRulesTest`: engine-contract cases (English/Chinese
  keywords, case folding, nearest-token wins, Google Voice rule, quantity-unit rejection) that every
  capture host must satisfy.
- Converted `rule` into a Kotlin Multiplatform module (`jvm` + `iosArm64` + `iosSimulatorArm64`,
  packaged as a static `SmsCodeRules` framework) so the iOS companion embeds the same extraction
  brain as the Android agent; engine, catalog models, rule specs, and the repository contract
  live in `commonMain` while the blacklist surface and test fixtures stay in `jvmMain`. JVM
  behavior is unchanged: the `java.util` regex/locale calls became the common `Regex` API (the
  same JVM engine behind Kotlin `Regex`), and the JVM test suite moved to `jvmTest` verbatim.
- Added `rule.notification.NotificationSmsCodeRules`: the notification-style keyword vocabulary
  and targeted brand rules extracted from the xposed hook entry, so Android analyzers and the
  iOS companion cannot drift recordType/smsCode decisions per platform.
- Added shared-repo governance docs for module boundaries, compatibility expectations, and testing policy.
- Added direct JVM coverage for `domain` parsing, blacklist matching, and dedup helpers.
- Added a neutral runtime preferences foundation with typed specs/snapshots, atomic change sets,
  explicit commit outcomes, and post-success invalidate/publish hooks.

### Changed
- Converted `verification` to a pure Kotlin/JVM value-and-decision module and moved Android verification adapters/tests to `runtime.verification`.
- Moved backup/update/diagnostics/package/record compatibility models directly to their canonical `contract` APIs and removed the old runtime typealiases.
- Moved runtime-provider IPC constants, SMS cursor contracts, backup wire constants, and typed preference specs/change contracts into the pure `contract` module.
- Removed deprecated `SmsMessageUtils`, duplicate auto-input fallback wrappers, and legacy log-size compatibility APIs.
- Renamed Gradle module directories to single-word module names: `domain`, `contract`, `runtime`, `hook`, `verification`, `xposed`, and `rule`.
- Clarified that parent repositories are expected to advance `smscode-core` in lockstep when shared behavior changes.
- Moved pure rule-catalog document models and merge policy from `runtime.common.rules` to the canonical `rule.catalog` package; Android-backed catalog loading remains in `runtime`.
- Switched shared notification hook config reads to `CorePrefs`; parent repositories must install `CorePrefsAccess` instead of relying on `*.pref.provider` fallback.
- Runtime logs now rotate into daily JSONL files, drop legacy text-log compatibility, delete old `runtime*.log` files, and prune by retention days instead of trimming by single-file size.

### Removed
- Removed the structured upgrade-JSON update path (`UpgradeInfo`, `UpgradeApkAsset`, `VersionLog`, `UpgradeCheckResult.Structured`, `parseStructuredUpgradeJson`, `selectBestApkForDevice`) and the in-app download/verify/install stack (`UpdateInstallCore`: `UpgradeDownloader`, `ApkSecurityVerifier`, `UpgradeInstaller`, `UpdateArtifactConfig`) from `runtime.common.update` / `contract.update`. Update checks now only parse GitHub latest-release payloads (`ReleaseLink`); parent repositories drop their structured UI branches in lockstep.
- Removed the legacy GitHub update-check stack (`GithubUpdateChecker`, `UpdateCoordinator`, the `UpdatePolicy` startup/ignored-version guards, and the `contract.update` models `GithubReleaseInfo` / `GithubUpdateConfig` / `UpgradeCheckResult`) now that every parent repository ships updates through the ui-kit `AppUpdateController` sources; `UpdatePolicy.resolveAvailableTarget` remains for Play-store fallback routing.
