# PaperlessUploadCompanion

Android app (Kotlin + Jetpack Compose) for uploading documents to Paperless-ngx.

## Jetpack Compose conventions

### TextFields: use state-based API
Always use the state-based `TextField`/`OutlinedTextField` API (Compose 1.7+), not the value-based one.

```kotlin
// Correct
val fieldState = rememberTextFieldState()
OutlinedTextField(state = fieldState, ...)

// Wrong — do not use
var text by remember { mutableStateOf("") }
OutlinedTextField(value = text, onValueChange = { text = it }, ...)
```

Mapping of old → new parameters:
- `value` + `onValueChange` → `state = rememberTextFieldState()`
- `singleLine = true` → `lineLimits = TextFieldLineLimits.SingleLine`
- `VisualTransformation` → `OutputTransformation`
- `PasswordVisualTransformation()` → `OutputTransformation { replace(0, length, "\u2022".repeat(length)) }`

To react to text changes (e.g. clear an error), use `snapshotFlow` inside a `LaunchedEffect`:
```kotlin
LaunchedEffect(Unit) {
    snapshotFlow { fieldState.text.toString() }
        .collect { error = null }
}
```

Read the current text value with `fieldState.text.toString()`.