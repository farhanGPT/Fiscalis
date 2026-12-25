# Fiscalis

Fiscalis is a JavaFX tax management system for a Pakistan-style tax workflow. It brings taxpayer filings, wealth statements, payments, consultant portfolios, and FBR review tools into one focused workspace.

## Highlights

- Role-based experiences for Taxpayers, Tax Consultants, and FBR Officers
- Form 114 tax returns with allowances, deductions, and a clear calculation breakdown
- Form 116 wealth statements and payment/PSID workflows
- Consultant client portfolio and FBR audit/review screens
- Animated Fiscalis visual identity with responsive, keyboard-friendly navigation

## Technology

Java 21 · JavaFX 21 · Maven · MySQL · BCrypt · OpenPDF · JUnit 5

## Run locally

1. Install Java 21, Maven, and MySQL.
2. Create a database, then configure these environment variables (or edit the local properties file):

   `FISCALIS_DB_HOST`, `FISCALIS_DB_PORT`, `FISCALIS_DB_NAME`, `FISCALIS_DB_USER`, `FISCALIS_DB_PASSWORD`

3. Start the app:

   `mvn javafx:run`

4. Run tests:

   `mvn test`

The included demo data is for local presentation only. It is not connected to FBR or a bank, and generated PDFs/receipts should remain local.

## Demo accounts

All sample accounts use the password `Fiscalis@123`.

| Role | Sample CNIC |
| --- | --- |
| Taxpayer | `35202-1111111-1` |
| Tax Consultant | `35201-5555555-5` |
| FBR Officer | `61101-6666666-6` |

Use sample data only in screenshots and recordings; never enter real CNICs, passwords, or financial information into a demo environment.

## Demo media

The `media/` folder contains a short walkthrough video and selected screenshots for portfolio or LinkedIn use.
