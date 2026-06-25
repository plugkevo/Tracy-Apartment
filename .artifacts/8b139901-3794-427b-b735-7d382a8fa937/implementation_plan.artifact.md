# Fix Unresolved reference 'Greeting'

The project is failing to build because `GreetingScreenshotTest.kt` references a `Greeting` composable that does not exist in the project. This is likely due to the boilerplate `Greeting` function being removed during development while the corresponding test was kept.

## Proposed Changes

### [app]

#### [MODIFY] [MainActivity.kt](file:///C:/Users/KEVIN/AndroidStudioProjects/Tracy-Apartment/app/src/main/java/com/example/MainActivity.kt)

Add the missing `Greeting` composable to `MainActivity.kt`. This will resolve the reference in the unit test.

```kotlin
@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
  Text(
    text = "Hello $name!",
    modifier = modifier
  )
}
```

And add the necessary import for `Text` and `Composable` if they are not already there.

## Verification Plan

### Automated Tests
- Run the failing test: `./gradlew :app:compileDebugUnitTestKotlin`
- Run the screenshot test to ensure it passes: `./gradlew :app:testDebugUnitTest --tests "com.example.GreetingScreenshotTest"`
