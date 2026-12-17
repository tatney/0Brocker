# Account UI refresh - 15 December 2026

Installed live build 34 (`1.0.0-live.20261215.34`) on Samsung SM-A805F, preserving its session and private profile photo.

- Profile editing shares the signup date selector, offers only Male/Female gender choices and includes an editable username with format validation.
- Deployed `20261215002000_profile_username.sql`: authenticated users can claim/change only their own unique case-insensitive username; personal-detail writes retain the claimed handle. Save-profile gender validation is also Male/Female. Existing stored profiles were not rewritten.
- Menu identity/photo and Settings control open Settings. Profile is an explicit item inside Settings. The duplicate Profile menu shortcut and Settings-inside-Profile row were removed.
- Menu loads the saved username, falling back to full name only for older accounts without one. The requested username was normalized to `tatney`, saved with user authorization and observed in the phone menu.
- Settings uses a plum identity header, lavender background, cream sections and filled account rows. Login/signup use a coordinated lavender canvas, cream forms and plum/gold branding. Dark-theme branches remain supported; the visual acceptance in this release covers the phone's Light preference.

Validation: shared JVM suite and Android compilation/build passed; isolated username tests passed editing and duplicate/case-collision rejection; hosted rollback rehearsal passed owner username changes before deployment. On-phone checks passed Settings-to-Profile navigation, date-dialog open/cancel, username field, exactly two gender radios, menu username, and existing photo retention. Login/signup and Settings screenshots were reviewed. No real birth date, gender, password or photo was changed during visual checks. Landscape/tablet, TalkBack and larger text modes were not re-tested in this release.

Private visual artifacts and contract: `.scratch/account-ui-34/evidence.json` and its local PNGs. The frontend-design-direction evidence checker passed after screenshot review. These screenshots contain personal account information and are excluded from Git.

## Neutral palette refinement - build 36

The lavender and pale-yellow treatment from build 34 was replaced with warm neutral page backgrounds (#F3F0EB), soft white surfaces (#FFFEFC), neutral rows (#EEEAE4) and subtle input fills. Plum remains in brand headers and text; gold is reserved for primary actions and small brand accents. Settings headings are white on plum. Dark neutral surfaces and high-contrast borders are included, with light auth accents for dark readability and consistently plum headers.

Build 36 installed and version verified on Samsung. Settings reviewed in Light and Dark, then original Light preference restored. Login/signup screenshots visually reviewed; no credentials entered or account data changed. Selected normal-text contrast pairs calculate from 4.65:1 through 16.37:1. Android compilation/build and source credential/diff checks passed. This reversible palette-only change did not add tests or repeat the unrelated backend suite. Local visual contract, PNGs and passing evidence check are in `.scratch/account-ui-36/` (excluded from Git). Build 35 was superseded before phone installation.
