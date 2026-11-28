FIX BUILD FAILED v2.6.2
Penyebab: Compose Compiler 1.3.2 vs Kotlin 1.9.20 tidak cocok (log line 57)
Fix: composeOptions { kotlinCompilerExtensionVersion = "1.5.3" } di app/build.gradle.kts
