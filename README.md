# Oghma

An e-reader app for Android. Import your own books and read them on your phone, with your library and reading data stored locally.

Built as a BCA minor project by Adeeb and Laksh. The name comes from Oghma, the D&D god of knowledge and keeper of the great library.

## Features

### Library
- Import EPUB, PDF and TXT files from your phone.
- Extracts covers from EPUBs and uses the first page of a PDF as its cover. TXT files do not have covers.
- Grid or list view.
- Search by title, author or format.
- Sort by title, author, date added or format, in ascending or descending order.
- View book details, reading progress, and open or remove a book.
- Shows reading progress for each book.

### Reading
- EPUBs are rendered with Readium, with adjustable font size.
- PDFs are rendered with PDF.js inside a WebView. PDF.js provides a text layer for text selection and highlighting.
- Remembers where you stopped and resumes from that position.
- EPUB and PDF support text selection, highlighting, dictionary lookup and translation.

### Highlights, notes and bookmarks
- Highlight selected text in several colours and optionally attach a note.
- Remembers the last highlight colour for quicker repeated highlighting.
- The Notes tab collects highlights and notes. Select an entry to return to its location in the book.
- Save bookmarks and return to saved reading locations.

### Read aloud
- Reads EPUB text aloud using Android text-to-speech.
- Choose the voice and speech rate.
- Highlights the sentence being spoken and follows along through the book.
- Start reading aloud from selected text.
- Requires a text-to-speech engine on the device.
- Not available for PDFs.

### Dictionary
- Select a word to see definitions, examples, synonyms and related words.
- Uses dictionaryapi.dev first and falls back to Datamuse if the first service is unavailable.
- No account or API key is required.
- Dictionary lookup is English-focused and requires internet access.

### Translation
- Select text and translate it into languages configured in Settings.
- Uses Google ML Kit for on-device translation and language detection.
- Download a language pack once to use that language offline.
- The app asks before downloading a missing language pack.
- If language detection cannot identify a short selection, it uses the configured language of your books.
- Language packs can be removed in Settings to free storage.

### Find More

Find More combines online catalogues with books and editions included in the app.

Online sources:
- Internet Archive: searches items and their metadata for downloadable editions.
- Gutendex: searches Project Gutenberg books and accepts entries marked as not copyrighted with an EPUB download.
- Project Gutenberg's official OPDS catalogue: accepts entries with an explicit public-domain-in-the-US statement and an EPUB acquisition link.
- Google Books: used for book discovery, covers, metadata and previews. Google Books results are not directly downloadable from Oghma. When a matching Gutenberg edition is found, Google Books metadata can be added to that result.

Local and curated sources:
- A starter shelf of bundled EPUBs is available without an internet connection.
- Additional bundled EPUB editions can be found by searching their titles.
- A curated selection of Wikisource editions can be exported as EPUBs.
- A curated selection of Wikimedia Commons scans is available as PDFs.

Search results appear progressively as sources respond. If one source is slow or unavailable, results from other sources may still appear.

When downloading an edition, Oghma can try matching alternative sources for the same title, author, format and language if the first source fails. Downloaded EPUBs are checked for basic EPUB structure before being added to the library. PDF covers are generated from the first page.

The available catalogue is limited. Not every book has a downloadable edition, and a source's general availability does not guarantee that a particular file will download successfully.

### Source status
- Checks the status of supported catalogue and download endpoints.
- Shows whether a source is responding, under maintenance, unavailable or unreachable.
- Lets you open a source endpoint in a browser and check again.

### Accounts and settings
- Sign up and log in with email and password or Google Sign-In using Firebase Authentication.
- Forgot-password flow.
- Account and log-out controls in Settings.
- Translation language and language-pack settings.
- Follows the system light or dark theme.

## Local storage and privacy

Your imported books, reading progress, highlights, notes, bookmarks and library data are stored on the device. Oghma does not provide cloud library sync.

The Room database uses SQLite and is currently at schema version 8. It includes entities for books, reading progress, bookmarks, tags, book-tag links, tag suppression and page markers. Database migrations are included for schema updates.

The catalogue records source and edition identifiers to help prevent importing the same catalogue edition more than once.

PDF.js and the PDF viewer are bundled in the app. The PDF viewer loads the local PDF and viewer assets, and its WebView is restricted from making unrelated network requests.

Some features use the internet, including:
- Firebase account authentication and Google Sign-In.
- Dictionary lookups.
- Searching online catalogues and downloading books.
- Downloading translation language packs.

After a translation language pack is installed, translation can run offline.

## Built with

- Java and Kotlin
- Android, minimum SDK 24 (Android 7.0), target SDK 37
- Readium Kotlin Toolkit 3.3.0 for EPUB reading and read aloud
- PDF.js for PDF rendering, bundled in the app
- Room for the local SQLite database
- Firebase Authentication and Google Sign-In
- Retrofit for API communication
- Google Books API, Gutendex, Project Gutenberg OPDS and Internet Archive catalogue services
- Google ML Kit for translation and language detection
- Glide for cover images
- Material 3 components

## Project layout

The main application code is organized into packages for:
- api: catalogue clients, API models and metadata
- data: Room database, entities, DAOs and repositories
- library: library UI, book importing and sorting
- reader: EPUB/PDF readers, highlights, dictionary, translation and read aloud
- search: Find More results and catalogue handling
- settings: account and app settings

PDF.js and bundled book assets are stored under the app's assets directory.

## Known limitations

- Android only.
- Supported import formats are EPUB, PDF and TXT. MOBI, AZW and other formats are not supported.
- Tags and series-related data are not fully exposed through dedicated UI.
- Read aloud is available for EPUBs, not PDFs.
- Dictionary lookup is English-focused.
- Find More is limited to available catalogue records and downloadable or curated editions. Google Books may provide previews only.
- Public-domain checks from Project Gutenberg are based on its US rights information. Copyright status can differ by country and source.
- No cloud sync. Your library stays on the device.

## Ideas for later

- More complete tag and series management.
- Read aloud for PDFs.
- Reader themes, custom fonts and margins.
- Backup and restore for the library and reading progress.
- More dictionary languages.

## Credits

Made by Adeeb and Laksh for BCA / DBIT as a minor project (S.T.R. project).
