# Rent Tracker

A desktop app that helps landlords and tenants track monthly rent, upload payment receipts, and ask an AI assistant about any unit.

Demo video: http://xhslink.com/o/5oSbym3hhD8

## Features

- **Landlord**
  - Add units (House, Shop or Office) with rent and a tenant password
  - See every unit and its status for any month: UNPAID, PENDING or VERIFIED
  - View uploaded receipts and verify a payment in one click
  - Delete a unit
- **Tenant**
  - Sign in with unit number and password
  - Payment reminder card: unpaid months and the amount due, "Waiting for approval", or "All paid up"
  - Submit a payment for a month (YYYY-MM) with a receipt image
  - Payment history with receipt preview
- **ASK AI**
  - Pick a unit and ask questions in plain English
  - If the API key, config file or AI service is missing or fails, the app shows a safe fallback with the unit's report instead of crashing

## How to run

You need **Java 11 or newer**.

1. Open the `release/` folder.
2. Double-click `run.bat` (Windows)

Run the app from inside `release/`. It reads `rent_data.txt`, `receipts/` and `config.txt` from the folder it is started in.

### Demo login

| Unit number | Password |
|-------------|----------|
|    `A-01`   |  `123`   |
|    `A-02`   |  `123`   |
|    `B-01`   |  `123`   |

### Enable the AI assistant (optional)

1. Open `config.txt` in `release/`.
2. Put your key after `API_KEY=`.

The model and endpoint are fixed in the code. Without a key, ASK AI still works in fallback mode.

## Project structure
```
RentTracker/
├── src/my/um/wix1002/rentTracker/
│   ├── MainApp.java        Swing GUI (HOME, LANDLORD, TENANT, ASK_AI screens)
│   ├── UiComponents.java   Rounded buttons, cards, badges and colors
│   ├── RentalManager.java  Units, login, payments, unpaid and pending months
│   ├── FileStorage.java    Saves/loads rent_data.txt and copies receipts
│   ├── AIHelper.java       Calls the AI service and handles the fallback
│   ├── Property.java       Abstract base class for all units
│   ├── House.java, Shop.java, Office.java   Unit types
│   ├── PaymentRecord.java  One monthly payment
│   └── *Exception.java     Custom exceptions
├── pom.xml
└── release/                Ready-to-run copy for judges
    ├── RentTracker.jar
    ├── run.bat
    ├── config.txt
    ├── rent_data.txt
    └── receipts/
```

## Technical notes

- Java only: all business logic, file handling and exceptions are in Java classes
- No Java Collections Framework: data is kept in plain arrays with counters
- Inheritance and polymorphism: `Property` is extended by `House`, `Shop` and `Office`
- Custom exceptions: `DuplicateUnitException`, `InvalidPaymentException`, `StorageFullException`, `AIServiceException`
- Data is saved in plain text (`rent_data.txt`) and reloaded when the app starts
- Receipt images are copied into the `receipts/` folder
- The AI request is built and read with plain `String` methods, with no external libraries
- The API key is read from `config.txt` and is never stored in the source code

## Team

- MUHAMMAD HAZIQ BIN ADRI MELDI
- MUHAMMAD AHLAM HAZIM BIN MOHD HANIFF
- MUHAMMAD AAQIL HAZIQ BIN ABU HASSAN
- MUHAMMAD AHLAM HAZIM BIN MOHD HANIFF
