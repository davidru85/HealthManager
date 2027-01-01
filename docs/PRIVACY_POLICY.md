# HealthManager privacy policy

The published policy lives at <https://davidru85.github.io/privacy/healthmanager/> and is the
authoritative text. This file is the repository copy of the same document, kept so a release can be
checked without network access and so a change to the policy is a reviewable diff rather than an
edit to a page nobody sees.

> **Not published yet (P19-18).** The text below describes a build with AI analysis. The page at the URL above
> still shows the text of 22 December 2026 until the owner publishes this one, which must happen before any
> such build is distributed (`docs/user_actions.md`, item 17).

Source of truth for the URL: `PrivacyPolicyLinkImpl` in `:app`. Both the onboarding rationale and
Settings open that exact value.

---

# HealthManager Privacy Policy

Last updated: 1 January 2027

HealthManager is an Android app developed by David Ruiz ("we", "us"). It shows you a summary of the health and fitness data you keep in Android's Health Connect. This policy explains what the app reads, how it uses and stores that data, and the choices you have.

In short: HealthManager only reads from Health Connect and keeps what it reads on your device. We have no server, and we never receive your data. Your health data leaves your device only when you choose it: when you allow cloud AI and ask for an AI report, the data for that report is sent to Google (Gemini) or OpenAI (section 3); and when you export a report, the file goes to the app you share it with (section 3). The on-device AI library also sends Google technical diagnostics that contain no health values. The app has no accounts and no advertising.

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

## 3. AI reports

An AI report is written only when you open one with the AI button and tap to generate it. Nothing is sent or generated in the background.

### Who writes it

- **On your phone**, with the Gemini Nano model that some Android devices include, through Google's ML Kit library. Your health data does not leave the device. The app may first ask Android to download the model, only when you tap the download button.
- **In the cloud**, by Google (Gemini API), OpenAI or OpenRouter. This happens only after you allow cloud AI, either when the app asks you or in Settings.

With "Automatic" selected, the app tries your phone first. If the phone cannot write the report, or fails to, and you have allowed cloud AI, the data is sent to Google and, if that also fails, to OpenAI and then to OpenRouter. You can choose one provider instead; then only that one is used. The report names the provider that wrote it.

### What is sent

Only the data for the report you asked for, taken from what the app already holds:

| Report | Data |
| --- | --- |
| Dashboard | The last 30 days of all six types, with averages of the last 7 days and of the 30 before them |
| A category's list | Up to 365 days of that category; older than 90 days as weekly averages |
| A day of steps or heart rate | That day's totals or statistics and hourly values |
| A night of sleep | The night, its stages and heart rate during it |
| An exercise session | Its date, time, type and duration, and heart rate during it |
| A weight entry | That entry and the entries of the 90 days before it |

So that the report can compare, the request also carries figures the app calculates from your previous 30 days of the same kind: averages, highest and lowest values, and your usual times (for example, your usual bedtime).

The request also contains dates and local times, your unit system and the language of the report. It never contains record identifiers, the names of the apps that wrote the data, your time zone name, titles or notes, the app version or your device model. It does not contain your name or email address; the provider receives your network (IP) address, as with any internet request. Health data is nevertheless sensitive, and dates and values may be enough to relate it to you.

The app sends the request directly to the provider, over an encrypted connection (HTTPS). The legal basis is your explicit consent (GDPR article 9(2)(a)).

### What the providers do with it

Each provider handles the request under its own terms, keeps it for as long as those terms allow, and may process it outside your country, including in the United States.

- Google: [Gemini API Additional Terms](https://ai.google.dev/gemini-api/terms). For users in the European Economic Area, Switzerland and the United Kingdom, Google states that it does not use this data to improve its products and logs it for a limited time to detect abuse. Elsewhere this depends on whether the Gemini project used is a paid one; with an unpaid one, Google may use the data to improve its products and people may review it.
- OpenAI: [data controls](https://developers.openai.com/api/docs/guides/your-data). OpenAI states that it does not train on API data by default and keeps abuse monitoring logs for up to 30 days, or longer where the law requires it.
- OpenRouter: [privacy policy](https://openrouter.ai/privacy) and [data collection](https://openrouter.ai/docs/guides/privacy/data-collection). OpenRouter does not run the model: it passes the request to another company that does (for the model the app uses, `deepseek/deepseek-v4.1-flash-1214`, that company may change). Every request tells OpenRouter to use only a company that does not collect the data and keeps none of it. OpenRouter states that it does not store requests or answers unless its user turns that on or content is flagged as illegal, and that it keeps technical figures about each request, such as its size and duration.

### Stopping it

Turn off "Allow cloud AI" in Settings. Nothing more is sent. The app cannot recall or delete what a provider has already received; to exercise your rights over it, contact us or the provider. The app does not store reports: a report is gone when you leave its screen.

### Exporting a report

You can export a report you are reading as a PDF or Markdown file. Android's share sheet then opens and you pick where it goes. The file holds the report's text and the figures shown with it, which are health data. The app does not send it anywhere itself, and the app you choose handles it under its own terms. The app keeps only the last exported file, in its private temporary storage; it is removed when you export another one or delete data in the app. The app cannot remove copies you have already shared.

AI reports are not medical advice and may be wrong. They are intended for people aged 18 or over.

## 4. Diagnostics sent by the on-device AI library

Google's ML Kit library, which the app uses to run the on-device model, sends Google diagnostics and usage data on its own: per-installation identifiers, device and app information, configured languages, performance figures, the size of inputs and outputs, and error codes. Google states that it is used for diagnostics and usage analytics, is encrypted in transit and is not passed to third parties. It contains no health values. The library offers no setting to turn it off. See the [ML Kit data disclosure](https://developers.google.com/ml-kit/android-data-disclosure).

## 5. Storage and security

- Data is stored in a database in the app's private storage on your device, protected by Android's app sandbox and your device's own security features. The app also encrypts that database with SQLCipher, using a random key that Android's Keystore holds; the key does not require you to unlock your device, so background updates keep working.

- The database and the app's settings are excluded from Android cloud backup and device-to-device transfer.

- An exported report is kept in the app's private cache, which Android does not back up. It is not encrypted by the app.

- Health values, AI requests and AI reports are not written to application logs.

- The app has internet permission for the AI features described above. It also declares `ACCESS_NETWORK_STATE`, inherited from the WorkManager library that schedules background updates, which only reports whether a connection exists.

No storage method is completely secure. Keep your device updated and protected with a screen lock.

## 6. Sharing

We do not receive, sell or rent your data, and it is not used for advertising, profiling, credit assessment or any similar purpose. It is transferred off your device only as described in sections 3 and 4, or when you share an exported report yourself.
HealthManager's use of information received from Health Connect adheres to the [Health Connect Permissions policy](https://support.google.com/googleplay/android-developer/answer/9888170), including the Limited Use requirements.

## 7. Retention

- Data stays on your device until you delete it or uninstall the app.

- Detailed heart rate samples are kept for 30 days. Older samples are condensed into 5-minute summaries. Those summaries and daily summaries are kept until you delete them.

- When a record is deleted in Health Connect, the app removes its copy the next time it synchronises that type of data. For older heart rate data that was already summarised, the app reads that day again and rebuilds the summary when a record is deleted or edited, provided you have granted access to history. Without that access, the previous summary may remain until you delete it in the app.

- What a provider received for a report is kept according to its terms (section 3).

## 8. Your choices: revoking access and deleting data

- Revoke permissions at any time in Health Connect settings. The app stops reading that data. Data already saved in the app is not deleted automatically: the app asks you whether to keep it or delete it, and keeps it until you answer.

- Unlink from Health Connect in the app's Settings. This removes all of the app's Health Connect permissions. Data already saved in the app is kept until you delete it.

- Delete all local data in the app's Settings. This removes the data saved by the app, including your cloud AI consent, and does not affect your data in Health Connect.

- Uninstall the app, which removes its stored data from your device.

## 9. Notifications

If you allow notifications, the app may remind you that your data has not synchronised for a while. Notifications never contain health values.

## 10. Your rights

Data protection laws, including the EU General Data Protection Regulation (GDPR), may give you rights to access, correct, delete, restrict or port your personal data, and to object to its processing. We do not hold a copy of your data, so you exercise control over what is on your device directly, using the options above. You can contact us with any question, and you have the right to complain to your data protection authority (in Spain, the [Agencia Española de Protección de Datos](https://www.aepd.es)).

## 11. Children

HealthManager is not directed at children under 16, and we do not knowingly collect data from them.

## 12. Changes to this policy

If the app's handling of data changes, we will update this page and the date above. If a change would send your health data somewhere new, we will ask for your consent again first.

## 13. Contact

David Ruiz[david@ruizurraca.com](mailto:david@ruizurraca.com)
