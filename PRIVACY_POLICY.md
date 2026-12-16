# Privacy Policy — Expressive Island

**Effective date:** 17 December 2026  
**App:** Expressive Island for Android  
**Developer:** hustlewithvikram  
**Source code:** https://github.com/hustlewithvikram/expressive-island

Expressive Island is an Android application that displays notifications, media controls, phone-call information, timers and system events in a dynamic island-style interface. This policy explains what information the app accesses, how it is used, and when information may be sent to a third party.

## 1. Information the app accesses

Depending on the features and permissions you enable, Expressive Island may access:

- **Notifications:** Notification titles, text, icons, app identifiers and supported notification actions, so notifications can be shown and interacted with in the island.
- **Accessibility information:** The accessibility service hosts the overlay and handles interactions. If you enable automatic assistant detection, it inspects visible text in supported assistant apps to identify relevant activity and display related text.
- **Phone and contact information:** If the relevant Android permissions are granted, the app may access call-state information and contact names or photos to show caller information and call controls.
- **Microphone input:** The microphone is accessed only when you start voice input for the AI Assistant. Speech recognition uses Android's on-device speech recognizer on supported devices, subject to device availability.
- **Device and connection state:** The app reads supported system states such as battery, Wi-Fi, Bluetooth, charging and other device events to display corresponding indicators. Location permissions are declared for compatibility with older Wi-Fi APIs; the app does not use them to track or record your location.
- **Information you enter:** App settings, customisation choices, AI prompts, configured provider details and conversation history.

The app does not require an account to use its core features.

## 2. How information is used

Information accessed by the app is used to:

- Display notifications and provide supported notification actions.
- Display caller details and call-related controls when permissions are granted.
- Operate and customise the island overlay.
- Display system, connectivity, battery and media events.
- Provide AI Assistant responses when you choose to configure and use an AI provider.
- Check for and download app updates when you use the in-app updater.
- Save your preferences and, where enabled, your assistant conversation history locally.

## 3. On-device processing and data sharing

**Notification content is processed on your device.** Expressive Island does not send notification content to its developer or to the app updater. The app does not include advertising SDKs, analytics, or usage-tracking services.

Some information leaves your device only when you choose to use a feature that requires it:

### AI Assistant

If you configure and use an online AI provider, the prompts you submit and relevant conversation context are sent directly to the provider endpoint you configured so that it can generate a response. This may include text you choose to include in your prompts. The provider processes that information under its own privacy policy and terms.

You are responsible for reviewing the privacy practices of your selected provider and for the information you choose to submit. Do not submit sensitive personal information unless you understand and accept the provider's handling of it.

Your configured provider settings and API key are stored locally. The API key is protected using Android Keystore encryption. Expressive Island does not operate its own AI server and does not receive your provider's API key through a developer-operated backend.

### App updater

When you check for or download an update, the app contacts GitHub-hosted release resources to check for available versions and download the selected release. GitHub may receive standard network information, such as your IP address, under GitHub's own privacy policy.

### Android speech recognition

When you start voice input, the app uses Android's speech-recognition service. On supported devices it requests an on-device recognizer. Availability and processing behavior depend on the Android device and its installed recognition service. Expressive Island does not operate a speech-recognition server.

## 4. Storage, retention and deletion

App preferences, customisation settings, configured AI provider details, API key material and assistant history are stored locally in the app's private storage, as applicable to the features you use. The app does not maintain a developer-operated account database or cloud profile for this information.

You can remove locally stored app data by clearing Expressive Island's storage or uninstalling the app. This removes the app's local data from the device, subject to Android system behavior and any device-level backups you have enabled.

If you use an AI provider or GitHub, information sent to those services is subject to their respective retention and deletion policies. Removing the app does not delete information already sent to a third-party provider.

Android's backup facilities may back up eligible app data according to your device and Android backup settings.

## 5. Permissions and your choices

Expressive Island requests permissions only for features that need them. Depending on your Android version and selected features, these can include:

- Notification access, to display notifications and support notification actions.
- Accessibility access, to display and operate the overlay and, if enabled, detect relevant text in supported assistant apps.
- Contacts and phone-state access, to show caller information and support call-related features.
- Microphone access, when you start Assistant voice input.
- Nearby Wi-Fi, Bluetooth and network-state access, to display connectivity events.
- Optional battery-optimisation exemption, to help the background service remain active.
- Internet access, to retrieve app updates and communicate with the AI provider you configure.

You can revoke permissions at any time in Android Settings. Some app features will not work without their required permissions.

## 6. Children's privacy

Expressive Island is a general-purpose utility app and is not designed to collect personal information from children. The app does not knowingly collect personal information from children through a developer-operated service.

## 7. Security

The app uses Android's application sandbox and Android Keystore to protect locally stored API key material. No method of local storage or internet transmission is completely secure. You should protect your device and keep your AI provider credentials private.

## 8. Third-party services

The app may interact with services selected or used by you, including:

- **Your configured AI provider** — receives prompts and relevant conversation context when you use the AI Assistant.
- **GitHub** — hosts the app's source code and release files used by the updater.
- **Android speech-recognition services** — process voice input when you invoke speech recognition.

Those services have their own privacy policies and data practices. Expressive Island does not control them.

## 9. Changes to this policy

This policy may be updated when app features, permissions or data practices change. The latest version will be published at this URL. The effective date at the top indicates when the policy was last updated.

## 10. Contact

For privacy questions or requests, contact the developer through the Expressive Island GitHub repository:

https://github.com/hustlewithvikram/expressive-island/issues

Please do not include passwords, API keys, or other sensitive information in public issue reports.
