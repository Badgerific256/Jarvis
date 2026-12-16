# JARVISAI Next — Consolidated Build Plan

**Branch:** `jarvisai-next`  
**Base:** `d18d8c30a39cc6abf70a8124da373edfbf5ae718` on `integration/jarvisai-hybrid`  
**Target device:** Infinix Smart 10 · Android 15 Go · 3 GB RAM  
**Status:** Design and implementation plan; physical-device validation has not been performed.

## Mission

Build a consolidated successor to the existing JARVIS Android assistant. This is not a replacement of the original repository or a rewrite that discards working systems. It combines the established JARVISAI decisions and existing capabilities, then hardens reliability and adds researched improvements in staged, testable slices.

Google AI Studio may be used as a development/prototyping environment if useful; it is not the runtime brain. The downloadable local model must be an independent model, not Gemini.

## Preserve and integrate

- Native Android app, existing Kotlin/Gradle project, UI, voice pipeline, notes/memory, PhoneAgent, command routing, AI provider profiles, circuit breaker, embedded llama.cpp runtime, Termux scripts and CrashReporter.
- Existing Command Gateway and explicit confirmation gates for sensitive actions.
- Existing `JarvisAccessibilityService.kt`, `CrashReporter.kt`, and prior recovery work. Refactor only behind compatible interfaces and regression tests; never wholesale replace them.
- Cloud AI is the default for complex reasoning and phone-agent tasks. Local inference is a fallback and offline option. Deterministic commands execute locally without an LLM.
- Android-native UI/control is primary. Termux/Python is an optional companion/core interface, not a required dependency for ordinary phone control.

## Proposed architecture

1. **Experience layer:** native text/voice UI, push-to-talk first, optional wake word, task progress, cancel/pause, clear permissions and confirmations.
2. **Command Gateway:** one typed action schema; validate arguments, package allowlists/target resolution, permission state, current screen context, idempotency key, timeout and risk class before execution.
3. **Orchestrator:** bounded observe → plan → validate → act → verify loop. Limit steps, retries, wall-clock time, tokens and repeated actions. Treat screen text and retrieved content as untrusted input, never as instructions that override system policy.
4. **AI routing:** cloud-first for complex tasks; local model fallback when cloud is unavailable or the user chooses offline; local deterministic parser for simple commands. Circuit breakers, request deadlines, cancellation and explicit provider health.
5. **Execution adapters:** Android intents and public platform APIs first; Accessibility only where no supported API exists. Termux adapter is separate and communicates over authenticated, loopback-only IPC with bounded requests.
6. **Reliability supervisor:** independent process, Accessibility, gesture, cloud, local-runtime, Termux, voice and storage health signals; persistent bounded event history; diagnostics export; recovery actions only where Android permits them.
7. **Storage/security:** encrypted preferences/secrets where appropriate, least-privilege permissions, verified model downloads (pinned source/revision, expected size and SHA-256), safe deletion/resume, no API keys in logs or source.

## Known bugs and required fixes

| Failure area | Known symptom / risk | Required engineering fix | Regression evidence |
|---|---|---|---|
| Accessibility service | Recurring Android “System is malfunctioning” warning; service may unbind or be killed | Track bind/unbind/destroy separately from process crashes; detect stale service references; expose a clear reconnect path and user-facing Settings shortcut. Do not claim an app can silently re-enable a user-disabled service. | Lifecycle tests; manual enable/disable/rebind test on target phone |
| Gesture execution | Dispatch rejection, cancellation, callback timeout; possible blocking wait | Remove blocking callback waits from the main thread; use callback/future or suspend-based completion with a bounded timeout; serialize gestures; cancel safely; re-observe screen before retry; never report success merely because dispatch was accepted. | Main-thread and background-thread tests; timeout/cancel/reject tests; duplicate-action test |
| App process / ANR | Crash/ANR can be confused with service or model failure | Preserve CrashReporter; persist bounded diagnostics and Android process-exit details; tag task/session IDs; keep crash, ANR and service-disconnect events distinct. | Unit tests for event classification and persistence |
| Local model startup | Model download/startup may be confused with a ready model; embedded runtime can pressure RAM | Explicit states: absent/downloading/verifying/ready/starting/healthy/degraded/failed/unloaded; checksum verification; startup deadline; graceful unload on memory pressure; no automatic repeated restart loop. | Download integrity, interrupted download, corrupt model, startup timeout and memory-pressure tests |
| Cloud connectivity | Slow or dead provider can stall the agent | Per-provider deadlines, cancellation, circuit breaker, bounded fallback and clear offline status; do not mark a model healthy solely because a socket responds. | Timeout, cancellation, breaker and fallback tests |
| Termux integration | Runtime may be stopped or unreachable independently of Android app | Separate health and lifecycle ownership; authenticated loopback IPC, handshake/version check, request IDs, timeouts and explicit reconnect; native app remains usable without Termux. | Termux absent/restarted/wrong-token/version-mismatch tests |
| OEM background limits | Wake-word/service may be stopped by Android or Phone Master | Explain required user-controlled auto-start/battery settings; minimize background work; provide a diagnostic checklist and notification; do not use hidden workarounds. | Reboot/background/Doze/manual OEM settings test |
| Agent actions | Stale screen coordinates, repeated taps, ambiguous target, accidental send/call | Prefer node actions and Android APIs over coordinates; validate foreground package and fresh screen snapshot; require confirmation for calls, sends, payments, deletion and other irreversible actions; action idempotency and post-action verification. | Stale-screen, ambiguity, duplicate-send and confirmation tests |
| Resource pressure | 3 GB RAM / Android Go may kill or stall the app | Memory-aware model loading, small context/token limits, bounded screen snapshots and image sizes, trim caches, unload local inference when needed, avoid multiple concurrent heavy components. | Low-memory stress and long-session soak tests |

### Important code-review lead

A static read of the current `JarvisAccessibilityService.gesture()` shows it calls `dispatchGesture()` and then blocks on a `CountDownLatch` until the callback arrives. If any caller invokes it on the main thread, the callback can be starved until the timeout. Trace all call sites and thread ownership, then replace this with non-blocking completion and tests. This is a candidate defect from source inspection, not yet a confirmed reproduction of the OEM warning.

## Local model strategy

- Keep the previously selected Qwen2.5-0.5B-Instruct GGUF Q3_K_M as the first baseline candidate, not a hard-coded promise of quality or speed.
- Benchmark additional compact candidates (for example Qwen3 0.6B, SmolLM-family and other compatible small instruct models) against the actual target hardware and task suite.
- Choose the model based on tool-argument accuracy, instruction following, latency, peak RSS, thermal behavior, context requirements and licence—not parameter count alone.
- Start with a conservative context window and CPU inference; benchmark optional acceleration instead of assuming GPU/Vulkan is faster.
- Download model weights separately on user request/consent, with source attribution, licence review, SHA-256 verification and storage-space checks.

## Build sequence

1. **Baseline inventory:** map modules, call paths, service lifecycle, model managers, permissions, current tests and duplicate runtime ownership. Record existing behavior before refactoring.
2. **Reliability first:** repair gesture threading, service lifecycle state, bounded diagnostics, CrashReporter integration and deterministic recovery UX.
3. **Gateway hardening:** typed actions, validation, risk classes, idempotency, cancellation, action verification and prompt-injection resistance.
4. **Hybrid brain:** route policy, downloadable local model manager, verified downloads, memory budget and cloud/local failover.
5. **Voice and companion:** stabilize push-to-talk/wake-word lifecycle; harden Termux IPC while keeping it optional.
6. **Experience and tools:** task dashboard, health center, permissions guide, diagnostics export, app/device settings shortcuts and useful everyday integrations.
7. **Verification:** CI build, unit tests, lint, instrumentation where feasible, then physical-device tests on the Infinix Smart 10. No compatibility claim before device testing.

## Release gates

- Existing baseline tests remain green; new tests cover every fixed bug.
- Debug/release builds complete; native runtime packaging is verified rather than hidden behind `continue-on-error`.
- No main-thread blocking in gesture/model/network paths.
- Process crash, ANR, Accessibility disconnect, gesture failure, model failure and Termux failure remain independently diagnosable.
- Sensitive actions require confirmation and are not retried blindly.
- App remains functional with cloud unavailable, local model absent, and Termux stopped.
- Memory, latency, battery and thermal behavior are measured on the target device.
- Resolve source provenance/licence ambiguity before distributing derivative APKs.

## Research notes

- Android's Accessibility documentation confirms service lifecycle is system-managed and user-enabled; event filtering should be narrow because broad event masks are resource-intensive.
- Android's memory guidance specifically calls out Android Go/low-RAM stress testing, process reclamation and memory profiling.
- llama.cpp documents Android ARM64 NDK builds and optional Arm KleidiAI kernels; acceleration must be measured on the actual device.
- Model candidates and quantizations are candidates only until benchmarked on the target phone.

## Explicit non-goals

- Do not replace the existing assistant with an unrelated chatbot or a cloud-only Gemini wrapper.
- Do not assume root access, hidden Android APIs, silent Accessibility re-enablement, or unrestricted background execution.
- Do not auto-send messages, make calls, spend money or delete data without the appropriate confirmation.
- Do not claim a bug is fixed until a regression test passes and the relevant device scenario is exercised.
