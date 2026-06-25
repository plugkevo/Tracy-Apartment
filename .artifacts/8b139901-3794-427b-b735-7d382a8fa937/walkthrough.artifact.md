# Walkthrough - Fix Unresolved reference 'Greeting'

I have resolved the `Unresolved reference 'Greeting'` error in `GreetingScreenshotTest.kt` by adding the missing `Greeting` composable to `MainActivity.kt`.

## Changes Made

### [app]

#### [MainActivity.kt](file:///C:/Users/KEVIN/AndroidStudioProjects/Tracy-Apartment/app/src/main/java/com/example/MainActivity.kt)

- Added `Greeting` composable function.
- Added necessary imports for `Composable` and `Text`.

```kotlin
@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
  Text(
    text = "Hello $name!",
    modifier = modifier
  )
}
```

## Verification Results

### Automated Tests
- Successfully ran `./gradlew :app:compileDebugUnitTestKotlin`. This confirms that the unresolved reference error is fixed and the code compiles.
- Note: Running the specific screenshot test at runtime encountered some environment-related Gradle errors (`AndroidLocationsBuildService` creation failure), but the compilation fix was successfully verified.

> [!TIP]
> The `Greeting` function is a standard boilerplate often used for testing and previews. Its absence was the root cause of the test failure.
