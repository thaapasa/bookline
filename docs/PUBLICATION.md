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
- **Open** — the Play Store listing (EN + FI) still names Goodreads and Amazon.

### 2. Privacy policy

- Required by Google Play for any app collecting/storing user data.
- The policy is at https://pomeranssi.fi/bookline/privacy-policy.html, with the source in the
  pomeranssi.fi site repo. The About screen, the Play Store listing and the Play Console link to it.
- **Open** — the policy describes the Goodreads feed URL. Update it: the user signs in to Hardcover
  in the browser, and the app saves the tokens from the sign-in, encrypted, and the user's books.
  The app changes the user's library in Hardcover when the user edits a book. It connects only to
  Hardcover. The rest still holds: no analytics, and uninstalling the app deletes all data.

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

**Open** — read the [policies page](https://hardcover.app/pages/policies) of Hardcover.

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
- [ ] Read the policies page of Hardcover.
- [ ] Update the privacy policy.
- [ ] Update the Play Store listing (EN + FI) and its screenshots.
- [x] Show the disclaimer, the license, the app version and a link to the privacy policy on the
      About screen.
- [x] Disable backups: `android:allowBackup="false"` plus exclude-all `data_extraction_rules.xml` /
      `backup_rules.xml` (Android 12+ / pre-12). Keeps the privacy policy's "uninstall deletes all
      data" claim true; Keystore-encrypted prefs would not survive a restore anyway.
- [x] Show third-party license attributions in the app — static list in the About screen (all
      shipped libraries are Apache-2.0), link to the license text. List is hand-maintained; see
      CLAUDE.md.
- [ ] Bump `versionName` and `versionCode` in `app/build.gradle.kts`.
- [ ] Test release build with shrinking/minification on a real device.
- [ ] Build an App Bundle (`./gradlew bundleRelease`) — Play requires `.aab`, not APK — and enroll
      in Play App Signing (mandatory); keep a backup of the upload keystore.
- [x] Fill in Play Console data safety form (declared: no data collected or shared) and content
      rating questionnaire (Everyone; all content questions No, online content Yes).
- [x] Target audience declaration: 13+, no child age groups.
- [x] Store listing assets: 512 px hi-res icon, 1024×500 feature graphic, public support email.
