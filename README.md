# APK Share

Share the APK of any app installed on your Android phone, or save it to a folder. No ads, no accounts, no internet permission.

- Lists your installed apps with their icon, version and size, with search and a toggle for system apps.
- **Share** sends the `.apk` through the Android share sheet (WhatsApp, Telegram, Gmail, Drive, Quick Share…).
- **Save to Downloads** copies it to `Download/APK Share/`.

The person who receives the file installs it like any APK; they don't need APK Share.

Apps that Google Play installs as several files (split APKs) are marked **Split**: only their main APK can be shared, so they may not install on another phone.

## Build

The Android project lives in `android/`.

```sh
cd android
./gradlew assembleRelease   # signed with the debug key, for local testing
```

Store builds run on GitHub Actions with `eas build --local` and the keystore that EAS keeps for the `@vornway/apk-share` project. Push a `vX.Y.Z` tag (or run the **Release** workflow by hand) to build the AAB and publish it on the Play internal track. The workflow needs an `EXPO_TOKEN` secret. It uploads to Play with short-lived credentials from Google Workload Identity Federation (pool `github-actions` in the `vornway` Google Cloud project, which only trusts this repository), so no Google key is stored.

## Privacy

APK Share has no internet permission and collects nothing. See [PRIVACY.md](PRIVACY.md).

## License

[MIT](LICENSE)
