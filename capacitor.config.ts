// Note: This project is already a native Kotlin + Jetpack Compose Android app
// configured with applicationId "com.otpshield.app" in app/build.gradle.kts,
// so you can build an Android APK/AAB directly via Gradle without a WebView bridge.
// This config file is included for Capacitor tooling compatibility if you also wrap a web build.

const config = {
  appId: 'com.otpshield.app',
  appName: 'OTP Shield',
  webDir: 'dist',
  bundledWebRuntime: false,
  server: {
    androidScheme: 'https',
    cleartext: false,
  },
  android: {
    allowMixedContent: false,
    backgroundColor: '#0A0F14',
  },
};

export default config;
