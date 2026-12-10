# Rent Tracker

A Java Swing app for landlords and tenants to track monthly rent, upload receipts, and ask an AI assistant about any unit.

`#UMHackathon2026` `#CodeYourIdea`

| | |
|---|---|
| **Repository (full app)** | https://github.com/Haziw/rent-tracker |
| **Live demo (preview only)** | https://rent-tracker-cyxr.onrender.com/vnc.html |
| **Demo video** | http://xhslink.com/o/5oSbym3hhD8 |

> ## Important: for the full app, download the ZIP
> The browser live demo is only a **quick preview** and some features may not work there (see below).
> To use **every feature, including ASK AI and receipts**, download the app and run it on your own computer. It only takes a minute.
> For **ASK AI** you must also put your ilmu API key in `config.txt` (see below).

---

## Option 1 (recommended): Download ZIP, full features

You need **Java 11 or newer**.

1. Open https://github.com/Haziw/rent-tracker
2. Click the green **Code** button, then **Download ZIP**.
3. Right-click the ZIP and choose **Extract All**. Do not open it from inside the ZIP.
4. Open the extracted `release/` folder.
5. Double-click **`run.bat`** (Windows), or open a terminal inside `release/` and run:

   ```
   java -jar RentTracker.jar
   ```

Keep `run.bat`, `RentTracker.jar`, `rent_data.txt`, `config.txt` and the `receipts/` folder together in `release/`. The app reads and saves its data in the folder it is started from.

### To use ASK AI in the Java app, add your API key

The AI assistant only works if you put your **ilmu API key** in `config.txt`:

1. Get your API key from your ilmu account.
2. Open `release/config.txt` in Notepad.
3. Paste the key after `API_KEY=` on one line, with no quotes:

   ```
   API_KEY=your_ilmu_api_key_here
   ```

4. Save the file, then start (or restart) the app.

If `config.txt` is missing, the key is empty or the AI service cannot be reached, ASK AI shows a safe fallback message with the unit's report instead of an AI answer. Never share your key or upload it to a public repository.

## Option 2: Live browser demo (preview only)

1. Open the live demo link and click **Connect**.
2. Wait for the app window to appear. The free server may need **50 seconds or more** to wake up.
3. If the display is cut off, open the noVNC menu on the left and set **Scaling Mode** to **Local Scaling**.

### What may not work in the live demo

| Feature | Limitation on the live demo | Full version (ZIP) |
|---|---|---|
| **ASK AI** | May show a fallback message instead of an AI answer if the hosted server has no API key or the AI service is unreachable | Works once your ilmu API key is in `config.txt`, and always has a safe fallback |
| **Receipts: upload** | The file picker shows files on the **server**, not on your computer, so you cannot choose your own image | Choose any image from your computer |
| **Receipts: view** | Only receipt images that exist on the server can be opened, and the free plan's temporary storage can lose them when the server restarts | Receipts are saved in `receipts/` next to the app |
| **Saved data** | One shared copy for all visitors; data can reset when the server restarts | Your own `rent_data.txt`, saved on your computer |
| **Speed** | Slow start and some lag on the free plan | Runs normally |

If something does not work in the browser demo, it is a limitation of the free hosting, not of the app. Please use **Option 1** to try the complete app.

## Demo login (tenant)

| Unit number | Password |
|-------------|----------|
| `A-01` | `123` |
| `A-02` | `123` |
| `B-01` | `123` |

The landlord screen needs no login.

## Features

- **Landlord:** add units (House, Shop, Office), see each month as UNPAID, PENDING or VERIFIED, view receipts, verify a payment in one click
- **Tenant:** sign in, see unpaid months and amount due, submit a payment with a receipt image, view payment history
- **ASK AI:** ask about any unit in plain English; a safe fallback answer is shown if AI is unavailable

## Project

- Maven project, package `my.um.wix1002.rentTracker`
- Java only, no Java Collections (plain arrays), `Property` extended by `House`, `Shop`, `Office`
- Data saved in `rent_data.txt`, receipt images in `receipts/`

## Team

- MUHAMMAD HAZIQ BIN ADRI MELDI
- MUHAMMAD AHLAM HAZIM BIN MOHD HANIFF
- MUHAMMAD AAQIL HAZIQ BIN ABU HASSAN
- MUHAMMAD ANAS HILMI BIN MOHD YUSOF
