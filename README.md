# Rent Tracker

A Java Swing app for landlords and tenants to track monthly rent, upload receipts, and ask an AI assistant about any unit.

`#UMHackathon2026` `#CodeYourIdea`

| | |
|---|---|
| **Live demo** | https://rent-tracker-cyxr.onrender.com/vnc.html |
| **Demo video** | http://xhslink.com/o/5oSbym3hhD8 |
| **Repository** | https://github.com/Haziw/rent-tracker |

## Try it in your browser

1. Open the live demo link and click **Connect**.
2. Wait for the app window to appear. The free server may need **50 seconds or more** to wake up.
3. If the display is cut off, open the noVNC menu on the left and set **Scaling Mode** to **Local Scaling**.

Tenant login: `A-01`, `A-02` or `B-01`, password `123`. The landlord screen needs no login.

## Features

- **Landlord:** add units (House, Shop, Office), see each month as UNPAID, PENDING or VERIFIED, view receipts, verify a payment in one click
- **Tenant:** sign in, see unpaid months and amount due, submit a payment with a receipt image, view payment history
- **ASK AI:** ask about any unit in plain English; a safe fallback answer is shown if AI is unavailable

## Run locally

Needs **Java 11+**. Download the repository, extract it, open `release/` and double-click `run.bat` (or run `java -jar RentTracker.jar` inside `release/`).

To use AI locally, put your key in `release/config.txt` as `API_KEY=...`.

## Project

- Maven project, package `my.um.wix1002.rentTracker`
- Java only, no Java Collections (plain arrays), `Property` extended by `House`, `Shop`, `Office`
- Data saved in `rent_data.txt`, receipt images in `receipts/`

## Team

- MUHAMMAD HAZIQ BIN ADRI MELDI
- MUHAMMAD AHLAM HAZIM BIN MOHD HANIFF
- MUHAMMAD AAQIL HAZIQ BIN ABU HASSAN
- MUHAMMAD ANAS HILMI BIN MOHD YUSOF
- MUHAMMAD AHLAM HAZIM BIN MOHD HANIFF
- MUHAMMAD AAQIL HAZIQ BIN ABU HASSAN
- `<4th member name>`
