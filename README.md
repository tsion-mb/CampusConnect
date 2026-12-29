# CampusConnect
Campus information and assistance app for Shaggar Institute of Technology. OOP (CS 2010), Group 4.

## Run
1. Install **JDK 17 or newer** (check with `java -version`).
2. Extract the whole ZIP first. Do not run from inside it.
3. Windows: double-click `run.bat`. macOS/Linux: `sh run.sh`.

Everything needed is included; no internet is required except to open Google Maps links.

## Updating from an earlier copy
Your data is in `database/campusconnect.db`. Before using this version, copy that file from your old folder over the one here, or your administrator account, history and edits will not appear. On first start the app saves a copy in `database/backups/` and then updates the path network.

## Start screen
Choose **Student Access** or **Administrator Access**. The first time Administrator Access is used you create the one administrator account (8 or more characters; no default password). After that it asks you to sign in. **Sign out** returns to the start screen.

Limit: this protects the application, not the file. Anyone with full access to the computer can alter a local database, and whoever opens a new installation first can create its administrator.

## Campus navigation
Routes start where you say you are. Ask "I'm at Dorm Block 05, how do I get to the library?", or ask for a destination and choose your location when asked. Say "I'm at the gym now" to change it. It is remembered for that conversation only, until the app closes. Routes follow the mapped paths (see `documentation/NAVIGATION.md`).

## What's in this version
- Home: greeting in Ethiopian time, question categories and word search.
- Academics: one searchable department list; each department shows its programs.
- Calendar, meal times, contact cards, settings (light/dark, three colour themes, three font sizes, English/Amharic).
- Admin tabs for information, locations, calendar, meal times, questions, departments, contacts and paths.
- Department pictures are drawn illustrations. To use a photo you have permission for, save it as `database/images/<code>.jpg` (codes: ee, ai, me, bio, space, nuc).
- Amharic text in `resources/i18n/messages_am.properties` was machine drafted and needs review.

## Build and test
`build.bat` (Windows) or `sh build.sh`. Both compile, run the tests and rebuild the jar.
In IntelliJ IDEA: open the folder, mark `src` and `resources` as sources, `tests` as tests, add `lib` as a library, run `campusconnect.app.Main`.

## Folders
`src` code, `resources` schema, `database` SQLite file and schema, `tests`, `lib` dependencies, `documentation`.

To reset the data, close the app and delete `database/campusconnect.db`; it is rebuilt with the starting data.
