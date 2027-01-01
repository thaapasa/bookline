# Publication Plan

Pre-release checklist for shipping Bookline to Google Play.

> **Not legal advice.** Consult a lawyer before commercial release. The notes below summarize known
> risks.

## Status

Bookline reads and changes the user's own library with the Hardcover API, after the user signs in to
Hardcover. It has no agreement with Hardcover. Personal use only at present, and **not ready for a
public release**: see the open blockers below.

## Blockers (must fix before public release)

### 1. Unaffiliated disclaimer

- App About screen and Play Store listing must state, prominently:
    > Bookline is an unofficial, third-party app. Not affiliated with, endorsed by, or sponsored by
    > Hardcover.
- The About screen shows the disclaimer.
- The Play Store listing shows it in English and Finnish. The texts are in `assets/play-store`.

### 2. Privacy policy

- Required by Google Play for any app collecting/storing user data.
- The policy is at https://pomeranssi.fi/bookline/privacy-policy.html, with the source in the
  pomeranssi.fi site repo. The About screen, the Play Store listing and the Play Console link to it.
- The policy covers the Hardcover sign-in, the changes to the user's library, and how to delete the
  account and the data. Settings and the data safety form link to its `#delete-data` section, so
  keep that ID.

### 3. Login with OAuth

- Done. The API documentation says: "Never ask a user to paste a PAT into your app." A PAT is a
  personal access token. Bookline uses OAuth instead.
- Bookline is registered under **Developer Apps** in the owner's Hardcover account. Deleting the
  registration signs out every user. The registration must allow every permission that the app asks
  for, also `write:library` and `write:lists`.

### 4. Hardcover terms

The [API documentation](https://docs.hardcover.app/api/getting-started/) has these rules:

- A commercial product may not use data that users own, such as libraries, ratings, reading dates
  and lists, unless it acts for a user who has allowed it. Bookline is free, and shows each user
  only their own library. Keep it free.
- The API may not be used to train large language models that are made publicly available or used
  commercially. Bookline doesn't do that.
- A script should describe itself in the `User-Agent` header. Bookline sends `Bookline/<version>`.
- The API is in beta. Hardcover may change it, or reset tokens without notice.

The [policies page](https://hardcover.app/pages/policies) has API rules too, read on 2026-12-28:

- A project is professional if it charges money, has ads, or belongs to a company. It may not use
  other users' reviews, ratings, lists or other content, and may not load images from Hardcover's
  servers.
- A personal project may use all data from the API within its limits, and may load the cover images
  from Hardcover on pages that link to Hardcover. If the traffic becomes a burden, Hardcover may ask
  the project to host the images itself.

Bookline is a personal project under these rules as long as it is free, has no ads, and is not
published by a company. It shows the average rating of a book and loads the covers from Hardcover,
and a professional project might not be allowed to do either.

The [terms of service](https://hardcover.app/pages/terms-of-service), last updated on 2025-12-07,
are written for the website and don't mention the API:

- Taken literally, they forbid automated access, offline readers and collecting data without written
  permission. They also make other policies on the site part of the terms, and the API rules above
  allow personal projects. Bookline relies on those rules and on the registration as a developer
  app.
- They forbid commercial use, and using the site to compete with Hardcover. Bookline needs a
  Hardcover account and shows the user's library there, so it doesn't replace the service.
- Users must be at least 13 years old. The target audience in the Play Console is the same.
- Hardcover may end anyone's access at any time without notice.

## Trademark guidelines (apply consistently)

- Use the name "Hardcover" only as plain text, and only to tell where the books come from. Don't
  imply endorsement.
- Never use the Hardcover logo or anything made from it.
- App icon: a cartoon owl with books on a dark green (#115129) background.
- Leave the Hardcover logo out of the screenshots of the store listing.

## Cover images

- The app loads the covers from the image server of Hardcover with Coil, which caches them. It
  doesn't serve them to anyone else.
- Users upload the images to Hardcover, and the images can have a copyright. The app shows them only
  to the user whose library it is.

## Distribution

- **Google Play only**, free release. Paid app monetizing third-party data strengthens any future
  legal complaint. Requires privacy policy + content rating + data safety form.

## Pre-release checklist

- [x] Replace the token with OAuth.
- [x] Read the policies page of Hardcover.
- [x] Update the privacy policy.
- [x] Add the lists to the privacy policy: the lists that the user makes in the app, the books that
      the user puts on lists or takes off them, and the names of the empty lists on the device.
- [x] Update the Play Store listing (EN + FI) and its screenshots.
- [x] Show the disclaimer, the license, the app version and a link to the privacy policy on the
      About screen.
- [x] Disable backups: `android:allowBackup="false"` plus exclude-all `data_extraction_rules.xml` /
      `backup_rules.xml` (Android 12+ / pre-12). Keeps the privacy policy's "uninstall deletes all
      data" claim true; Keystore-encrypted prefs would not survive a restore anyway.
- [x] Show third-party license attributions in the app — static list in the About screen (all
      shipped libraries are Apache-2.0), link to the license text. List is hand-maintained; see
      CLAUDE.md.
- [x] Bump `versionName` and `versionCode` in `app/build.gradle.kts`.
- [x] Test release build with shrinking/minification on a real device.
- [x] Build an App Bundle (`./gradlew bundleRelease`) — Play requires `.aab`, not APK — and enroll
      in Play App Signing (mandatory); keep a backup of the upload keystore.
- [x] Fill in Play Console data safety form (declared as collected: user IDs, in-app search history
      and other user-generated content; nothing shared) and content rating questionnaire (Everyone;
      all content questions No, online content Yes).
- [x] Target audience declaration: 13+, no child age groups.
- [x] Store listing assets: 512 px hi-res icon, 1024×500 feature graphic, public support email.
