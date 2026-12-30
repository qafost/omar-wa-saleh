# Omar wa Saleh

An offline-first Arabic Android app for tracking shop customers, purchases, payments, products, and account balances.

## Install

Download the APK from the `v1.0` release and install it on an Android device. The app may require allowing installation from the selected download source.

- Minimum Android version: 5.0 (API 21)
- Application ID: `com.omaran.saleh`
- Language and layout: Arabic, right-to-left

## Features

- Add, edit, search, and remove products.
- Create customer accounts and view balances and transactions.
- Add product quantities to customer purchases and record payments.
- Use customer and product lists without an internet connection.

## Build from source

The project uses the Android SDK command-line build tools rather than Gradle. It requires JDK 17, Android platform 34, and build-tools 34.0.0. The build script reads the SDK path from `ANDROID_HOME` and signing settings from environment variables. It does not include signing credentials.

Set `SIGNING_STORE_PATH` to the local keystore file path and `SIGNING_STORE_PASSWORD` to the keystore password in your build environment, then run:

```sh
./build.sh 1 1.0
```

The generated APK is written under `app/build/`. Keep signing credentials out of source control and do not place them in shell history or logs.
