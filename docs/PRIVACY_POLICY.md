# HealthManager privacy policy

The published policy lives at <https://davidru85.github.io/privacy/healthmanager/> and is the
authoritative text. This file is the repository copy of the same document, kept so a release can be
checked without network access and so a change to the policy is a reviewable diff rather than an
edit to a page nobody sees.

Source of truth for the URL: `PrivacyPolicyLinkImpl` in `:app`. Both the onboarding rationale and
Settings open that exact value.

---

# HealthManager Privacy Policy

Last updated: 22 December 2026

HealthManager is an Android app developed by David Ruiz ("we", "us"). It shows you a summary of the health and fitness data you keep in Android's Health Connect. This policy explains what the app reads, how it uses and stores that data, and the choices you have.

In short: HealthManager only reads from Health Connect, keeps what it reads on your device, and does not send it to us or to anyone else. The app has no internet permission, no accounts, no advertising and no analytics. It asks Android for one network-related permission, which only reports whether a connection exists (see section 3).

## 1. Data the app reads

With your permission, the app reads the following from Health Connect. You choose which types to share.

- Steps

- Exercise sessions, including their type, times and any title or notes recorded with them

- Sleep, including sessions, sleep stages and any session title

- Weight

- Heart rate and resting heart rate

- Calories burned (total and active)

Along with each record, the app stores its date and time, time zone offset, last modification time and the identifier of the app that wrote it to Health Connect.

Two further permissions are optional:

- Background access, to keep your data up to date while you are not using the app. Without it, data refreshes when you open the app.

- History access, to import data older than the period Health Connect allows by default (30 days before you first grant access). The app imports the last 30 days first, and up to one year of a category by default when you open its list.

## 2. How the data is used

The data is used only to provide the app's features to you: displaying your dashboard, calculating daily summaries, handling data that several sources record in duplicate, and keeping the local copy in step with Health Connect.
The app never writes to, changes or deletes data in Health Connect.

## 3. Storage and security

- Data is stored in a database in the app's private storage on your device, protected by Android's app sandbox and your device's own security features. The app also encrypts that database with SQLCipher, using a random key that Android's Keystore holds; the key does not require you to unlock your device, so background updates keep working.

- The database and the app's settings are excluded from Android cloud backup and device-to-device transfer.

- Health values are not written to application logs.
- The app has no internet permission and makes no network requests. It does declare one network-related permission, `ACCESS_NETWORK_STATE`, which the app inherits from the WorkManager library it uses to schedule background updates; that permission only reports whether a connection exists, and no data is sent or received.

No storage method is completely secure. Keep your device updated and protected with a screen lock.

## 4. Sharing

We do not collect, receive, sell, rent or share your data. It is not transferred off your device by the app, and it is not used for advertising, profiling, credit assessment or any similar purpose. We have no access to it.
HealthManager's use of information received from Health Connect adheres to the [Health Connect Permissions policy](https://support.google.com/googleplay/android-developer/answer/9888170), including the Limited Use requirements.

## 5. Retention

- Data stays on your device until you delete it or uninstall the app.

- Detailed heart rate samples are kept for 30 days. Older samples are condensed into 5-minute summaries. Those summaries and daily summaries are kept until you delete them.

- When a record is deleted in Health Connect, the app removes its copy the next time it synchronises that type of data. For older heart rate data that was already summarised, the app reads that day again and rebuilds the summary when a record is deleted or edited, provided you have granted access to history. Without that access, the previous summary may remain until you delete it in the app.

## 6. Your choices: revoking access and deleting data

- Revoke permissions at any time in Health Connect settings. The app stops reading that data. Data already saved in the app is not deleted automatically: the app asks you whether to keep it or delete it, and keeps it until you answer.

- Unlink from Health Connect in the app's Settings. This removes all of the app's Health Connect permissions. Data already saved in the app is kept until you delete it.

- Delete all local data in the app's Settings. This removes the data saved by the app and does not affect your data in Health Connect.

- Uninstall the app, which removes its stored data from your device.

## 7. Notifications

If you allow notifications, the app may remind you that your data has not synchronised for a while. Notifications never contain health values.

## 8. Your rights

Data protection laws, including the EU General Data Protection Regulation (GDPR), may give you rights to access, correct, delete, restrict or port your personal data, and to object to its processing. Because your data stays on your device and we do not hold a copy, you exercise control over it directly, using the options above. You can contact us with any question, and you have the right to complain to your data protection authority (in Spain, the [Agencia Española de Protección de Datos](https://www.aepd.es)).

## 9. Children

HealthManager is not directed at children under 16, and we do not knowingly collect data from them.

## 10. Changes to this policy

If the app's handling of data changes, we will update this page and the date above. If a future feature would send data off your device, we will ask for your consent first.

## 11. Contact

David Ruiz[david@ruizurraca.com](mailto:david@ruizurraca.com)
