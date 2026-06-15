# Datadog Compose instrumentation corrupts first-frame rendering on Kotlin 2.3

Minimal reproduction for [DataDog/dd-sdk-android-gradle-plugin#575](https://github.com/DataDog/dd-sdk-android-gradle-plugin/issues/575).

## Summary

With `composeInstrumentation = AUTO` (or `ANNOTATION`) on Kotlin 2.3.20, the plugin routes to the `kotlin22`
Kotlin compiler plugin, which miscompiles instrumented composable calls. A composable that takes a **nullable
`Modifier?` parameter** and consumes it as `param ?: <fallback modifier>` has its **omitted argument
force-injected** with `Modifier.datadog()`, making it non-null. The elvis no longer falls back, the real sizing
modifier is dropped, and the element collapses to zero size on the first composition frame. `DISABLE` is clean.

This reproduces **100% on a physical device**, not only in Paparazzi. See [Run on a device](#run-on-a-device-or-emulator).

This is the same class of failure that broke 63 Paparazzi goldens in the source app (estimate/invoice line
items, line-item detail, pricebook cart, calendar bottom sheet). The collapsed control here is the direct
analogue of that app's `BottomSheetActionRowWithRadioButton`, whose icon uses `iconModifier ?: Modifier.sizeIn(...)`.

## Versions (mirror the affected app)

| Dependency | Version |
|---|---|
| Android Gradle Plugin | 9.2.1 (built-in Kotlin 2.3.20) |
| Kotlin / Compose compiler | 2.3.20 |
| dd-sdk-android-gradle-plugin | 1.26.0 (also reproduced on 1.27.0 in the source app) |
| dd-sdk-android | 3.10.0 |
| Compose BOM | 2026.03.01 |
| Paparazzi | 2.0.0-alpha04 |

## Reproduce

Record the golden with instrumentation off (correct rendering):

```
./gradlew :app:recordPaparazziDebug
```

Verify with instrumentation on (fails):

```
./gradlew :app:verifyPaparazziDebug -Pdatadog.compose=auto
```

The verify fails. The recorded golden shows two 40dp red squares; the AUTO render drops them and the rows
collapse. See [docs/failure-delta.png](docs/failure-delta.png) for the Paparazzi delta (expected | diff | actual).

`composeInstrumentation` is wired to the `-Pdatadog.compose` property (`auto`, `annotation`, or `disable`,
default `disable`) in [app/build.gradle.kts](app/build.gradle.kts).

### Run on a device or emulator

The project is a runnable app, so the same corruption is visible at runtime (not only in Paparazzi):

```
./gradlew :app:installDebug -Pdatadog.compose=auto   # red squares are missing (rows collapsed)
./gradlew :app:installDebug                           # clean: each row shows a 40dp red square
```

The corruption is on the first composition frame and there is no state change to trigger a recomposition, so
the squares stay collapsed at runtime. (Remember to `clean` between mode switches — see Notes.)

**This reproduces 100% on a real device**, not only in Paparazzi. Installed on a physical device, the AUTO build
renders the squares collapsed on every launch: [docs/device-disable.png](docs/device-disable.png) shows the
40dp red squares (clean), [docs/device-auto.png](docs/device-auto.png) shows them gone (instrumented). It is a
real runtime defect, not a LayoutLib/Paparazzi artifact, and it persists because nothing triggers a recomposition.

## What triggers it

[`IconRow`](app/src/main/java/com/example/ddrepro/ReproScreen.kt) takes a nullable `iconModifier: Modifier? = null`
and renders `Box(modifier = (iconModifier ?: Modifier.size(40.dp)).background(Color.Red))`. `ReproScreen` calls it
without passing `iconModifier`, so the argument is absent.

The decompiled bytecode confirms the injected call is the only change: `instrumentedDatadog(Modifier.Companion, ...)`
is placed into the absent `iconModifier` slot, so at runtime `iconModifier` is non-null and the `?: Modifier.size(40.dp)`
fallback never runs. The box loses its size and collapses.

## Root cause

`ComposeTagTransformer.buildIrExpression` (in the `kotlin22` KCP) treats an absent argument as the "overwrite"
case and returns `Modifier.datadog(...)` outright:

```kotlin
val overwriteModifier = expression == null ||
    (expression is IrComposite && expression.type.classFqName == kotlinNothingFqName)
if (overwriteModifier) {
    return datadogTagModifier // replaces an omitted Modifier? argument with a non-null Modifier
}
```

Injecting a non-null `Modifier` into an omitted **nullable** `Modifier?` parameter changes the callee's behavior:
any `param ?: <fallback>` inside the callee silently loses its fallback. `instrumentedDatadog` itself is only a
layout-neutral `Modifier.semantics{}`, so the corruption is the dropped fallback, not the injected tag.

## Notes

- **Verified on Kotlin 2.3.20.** This project has no KSP, so the Kotlin/AGP versions can be bumped to check
  whether the failure is specific to 2.3.x or also affects 2.2.x / 2.4.0 (the source app could not test those
  due to a KSP/AGP-built-in-Kotlin incompatibility).
- **Toggling modes needs a clean build.** `composeInstrumentation` does not appear to be an input of the Kotlin
  compile task, so switching `-Pdatadog.compose` without `clean` leaves stale instrumented classes. The commands
  above include `clean`. This is the secondary issue noted in #575.
