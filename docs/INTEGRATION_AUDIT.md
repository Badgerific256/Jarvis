# JARVISAI Integration Audit

**Repository:** `Badgerific256/Jarvis`  
**Audit date:** 2026-12-16  
**Baseline branch:** `master`  
**Baseline commit:** `4f0a98b3aac2470a7330dd1de6444d1059812205`  
**Integration branch:** `integration/jarvisai-hybrid`  
**Audit type:** Static repository review; no source files modified and no build executed during this audit.

## 1. Executive assessment

This is a substantial native Kotlin Android assistant and a suitable technical base for the JARVISAI hybrid direction. It already has most of the difficult foundations: Accessibility-based screen observation and actions, a multi-step phone agent, cloud/local model routing, an embedded local runtime, Termux scripts, offline voice components, persistent notes, and crash reporting.

The recommended approach is **incremental integration, not a rewrite**. Keep the current Android app, command routing, agent loop, accessibility service, voice pipeline, and Termux path. Add reliability and device-specific adaptations around those systems, then expand capabilities behind existing interfaces.

## 2. Baseline and project structure

- Default branch is `master`; repository is public and the connected GitHub account has push/admin permissions.
- Android application module: `app`; package/application ID: `com.jarvis.assistant`.
- Build configuration: min SDK 26, compile/target SDK 35, Java/Kotlin target 17, ARM64-only native ABI.
- The root includes Android app sources, Gradle wrapper, CI/release workflows, tests, documentation, Termux scripts and a native runtime build script.
- Existing architecture includes:
  - `agent/PhoneAgent.kt`, `agent/Llm.kt`, provider sessions and sensitive-action handling.
  - `accessibility/JarvisAccessibilityService.kt` and `ScreenReader.kt`.
  - `router/FastCommandRouter.kt`, `FastActionExecutor.kt`, command definitions and app matching.
  - `ai/AiRouter.kt`, route policy, connectivity, server health and model gates.
  - `runtime/EmbeddedRuntime.kt`, GGUF downloader and runtime configuration.
  - Voice input, wake word, offline speech/voice and cloud voice providers.
  - Local memory, persona, task UI, `CrashReporter.kt`, and Termux llama-server scripts.

## 3. What is already implemented

### Phone control
The manifest registers an Android Accessibility Service protected by `BIND_ACCESSIBILITY_SERVICE`. The service exposes screen snapshots, element-based taps, long presses, text entry, scrolling, gestures, navigation and screenshot capture. The phone agent follows an observe → model decision → action → observe loop, has a bounded step budget, supports cancellation, and can hand a failed task to a fallback model using an action log.

### Hybrid AI
The existing AI router supports online/offline/automatic modes, saved provider profiles, model ordering, a circuit breaker, local server readiness checks and an optional embedded model. The agent also has a model gate abstraction. This is a strong foundation for cloud-first operation with local fallback; avoid introducing a second unrelated routing layer.

### Local runtime and Termux
The repository contains an embedded runtime implementation and Termux scripts for installing, starting and supervising `llama-server`. Keep these as separate execution backends behind the existing model/session interfaces. Do not make the embedded runtime mandatory on a 3 GB Android Go device.

### Reliability and diagnostics
`CrashReporter.kt` records uncaught Java/Kotlin crashes and can inspect Android historical process exit information for crashes and ANRs on Android 11+. The repository also has tests for crash safety, routing, server health, runtime configuration, memory, voice and UI flows.

## 4. Findings and risks

### High priority — resolve source provenance and licence before distributing derivatives
The repository's `README.md` directs users to clone `https://github.com/judejulius/jarvis.git`, while this repository's `LICENSE` currently says MIT and names a different copyright holder. The referenced upstream repository currently identifies itself as GPL-3.0-only and states that versions through commit `746f3a4` (8 December 2026) remain MIT. This is a material provenance/licensing ambiguity, not a conclusion of infringement. Before publishing or distributing a modified APK, compare this repository's ancestry and copied files with the upstream commit history and establish which licence applies to the exact source snapshot. Preserve all upstream notices; do not change the licence file as part of integration until ownership and provenance are confirmed.

### High priority — real-device Accessibility reliability is not established by CI
The code implements the service and gesture actions, but the CI workflow runs unit tests and lint, not an OEM/device test matrix. The current crash reporter does not by itself distinguish:
1. process crash or ANR;
2. Accessibility Service disconnected, disabled or not rebound;
3. gesture dispatched but rejected/timed out or target UI changed.

These must become separate health signals. Add bounded diagnostics and recovery around service connection state and gesture callback outcomes without replacing the service or silently retrying risky actions.

### High priority — device memory budget
The project supports ARM64 and API 26+, but that does not establish acceptable performance on a 3 GB Android Go device. Documentation in the repository describes roughly 1 GB of RAM while the embedded local model is loaded. Keep cloud as the default for complex phone-control tasks; make local inference opt-in or budget-aware, unload it under memory pressure, and retain fast offline commands.

### Medium priority — overlapping local-server components
There are local-server managers under both `agent/` and `ai/`, alongside `runtime/EmbeddedRuntime.kt` and Termux scripts. They may serve distinct roles, but their ownership and call paths should be mapped before refactoring. Consolidate only after a call-site and lifecycle audit; avoid breaking Termux startup or existing model profiles.

### Medium priority — documentation drift
The README, TODO and limitations/architecture notes contain different generations of implementation notes. Some TODO entries appear to describe work already marked complete elsewhere. Treat source and tests as authoritative, then reconcile documentation in a separate, reviewable change.

### Medium priority — verification gap
The repository has a useful JVM/Robolectric test suite. The CI workflow builds a debug APK, uploads it, then runs unit tests and lint. The optional llama-server cross-compile is marked `continue-on-error`, so a green build does not prove the embedded runtime was packaged. No Android instrumentation test directory appeared in the repository tree. Record this distinction in release checks.

## 5. Protected baseline components

The integration must preserve existing implementations and public behavior unless a change is necessary and separately reviewed:

- `app/src/main/java/com/jarvis/assistant/accessibility/JarvisAccessibilityService.kt`
- `app/src/main/java/com/jarvis/assistant/accessibility/ScreenReader.kt`
- `app/src/main/java/com/jarvis/assistant/CrashReporter.kt`
- `app/src/main/java/com/jarvis/assistant/agent/PhoneAgent.kt`
- `app/src/main/java/com/jarvis/assistant/router/FastCommandRouter.kt`
- `app/src/main/java/com/jarvis/assistant/router/FastActionExecutor.kt`
- `app/src/main/java/com/jarvis/assistant/ai/AiRouter.kt`
- `app/src/main/java/com/jarvis/assistant/runtime/EmbeddedRuntime.kt`
- `termux/` scripts and existing startup scripts.

No files in this protected list were changed in this audit commit.

## 6. Proposed integration sequence

1. **Provenance gate:** verify repository ancestry, licence applicability and third-party notices.
2. **Baseline verification:** build the existing debug APK; run `testDebugUnitTest` and `lintDebug`; capture the exact results and toolchain versions.
3. **Reliability layer:** add structured states for process health, Accessibility service availability, model connectivity and gesture execution. Keep these independent in logs and UI.
4. **Hybrid routing policy:** retain the existing `ModelGate` / `AiRouter`; cloud is the default for complex agent tasks, local inference is a fallback when healthy and within memory limits, and fast deterministic commands remain local/offline.
5. **Android–Termux boundary:** retain the existing Termux command path and embedded runtime as distinct backends; define explicit health checks, timeouts, cancellation and restart ownership.
6. **Safety hardening:** keep confirmation gates for irreversible actions, treat screen content as untrusted data, and add regression tests for duplicate-send prevention, cancellation and ambiguous targets.
7. **Device validation:** test Accessibility enable/rebind, screen-off/background behavior, low-memory recovery, local-server failure and cloud fallback on the target Infinix Android 15 Go device before claiming compatibility.

## 7. Acceptance criteria for integration work

- The baseline build and existing tests pass before and after each integration slice.
- No protected component is wholesale replaced.
- Cloud/local routing and Termux/embedded runtime failures are reported separately.
- Accessibility disconnects, process crashes and gesture failures are distinguishable.
- Sensitive actions still require explicit user confirmation.
- The app remains usable when the local model is unavailable or unloaded.
- Licence/provenance is resolved before distributing derivative binaries.

## 8. Audit limitations

This was a remote static source/configuration review through GitHub. It did not execute Gradle, run the Android app, inspect runtime logs, verify model downloads, or test on physical hardware. The audit branch therefore records findings and a safe integration plan; it does not claim that the project currently builds or passes tests.


## 9. First reliability integration slice (implemented on integration branch)

The first code slice adds `ReliabilityDiagnostics` as a lightweight in-memory registry with independent signals for Accessibility availability, gesture execution, and model readiness/interaction. It logs structured component/state/detail messages under the `JarvisHealth` tag and retains the latest signal for each component.

- Accessibility lifecycle now records service connection, unbind and destruction independently from process crashes.
- Gesture execution distinguishes dispatch rejection, Android cancellation, callback timeout and successful completion. The existing Boolean return behavior is preserved.
- AI routing records local-server readiness and model interaction outcomes without replacing the existing router or circuit breaker.
- Unit tests verify that Accessibility, gesture and model states do not overwrite one another.

This registry is diagnostic state, not a recovery engine or a user-facing health dashboard. It is in-memory and resets with the process. `CrashReporter` remains the persisted process-crash/ANR reporting mechanism. The new tests and Android build still require CI execution; no pass is claimed until the workflow reports results.
