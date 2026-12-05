Smart Expense Tracker

An Android expense-tracking application built with Kotlin. It helps users manage their personal finances by recording expenses, scanning receipts,
automatically categorizing transactions, and monitoring monthly budgets.

Features

1. Expense Management

Add expenses manually.

Edit and delete existing expenses.

View transaction history.

Organize expenses into categories:

Food

Travel

Bills

Shopping

Entertainment

Health

Other

Select payment methods such as Cash, Card, and Bank Transfer.

2. Receipt Scanning

Capture receipts using the device camera.

Select receipt images from the gallery.

Extract text from receipts using Google ML Kit Text Recognition.

Parse receipt information, including merchant name, total amount, date, and individual item lines.

Review and edit extracted information before saving an expense.

3. Automatic Expense Categorization

Uses a TF-IDF text vectorization approach and Logistic Regression.

Predicts an expense category based on transaction descriptions.

Displays the predicted category and confidence.

4. Statistics and Reports

View total spending for the current month.

Visualize spending by category using a pie chart.

Compare monthly spending using a bar chart.

Review spending trends over the last six months.

5. Monthly Budget Management

Set a monthly spending limit.

Track current spending and remaining budget.

Receive a notification when spending reaches 80% of the budget.

Receive another notification when the budget is reached.

Technologies Used

Technology - Purpose

Kotlin - Main application language

Android Studio - Development environment

Room Database - Local expense storage

Google ML Kit = Receipt text recognition (OCR)

TF-IDF - Text feature extraction

Logistic Regression = Automatic expense categorization

WorkManager - Background budget monitoring

MPAndroidChart - Spending charts and visualizations

Material Components - User interface components

Project Structure

app/
└── src/
    └── main/
        ├── java/com/example/smartexpensetracker/
        │   ├── data/
        │   │   ├── Expense.kt
        │   │   ├── ExpenseDao.kt
        │   │   ├── ExpenseDatabase.kt
        │   │   └── ExpenseRepository.kt
        │   ├── BudgetActivity.kt
        │   ├── BudgetAlertScheduler.kt
        │   ├── BudgetAlertWorker.kt
        │   ├── BudgetManager.kt
        │   ├── ExpenseHistoryActivity.kt
        │   ├── MainActivity.kt
        │   ├── ReceiptParser.kt
        │   ├── ReceiptScannerActivity.kt
        │   ├── StatsActivity.kt
        │   └── ExpenseClassifier.kt
        ├── assets/
        │   └── expense_classifier.json
        └── res/
            └── layout/



Installation and Setup

Clone or download this repository.

Open the project in Android Studio.

Allow Android Studio to synchronize the Gradle dependencies.

Connect an Android device or start an emulator.

Build and run the application.



Requirements

Android Studio

Android SDK 37

Minimum Android version: Android 7.0 (API 24)

Internet connection for the initial dependency download

Data Storage and Privacy

Expense records are stored locally using Room.

Receipt text recognition is performed on-device using Google ML Kit.

The application does not require a cloud database for its core functionality.



Machine Learning

The expense classification component uses TF-IDF to convert transaction descriptions into numerical features and Logistic Regression to predict an expense category.

The classifier loads its vocabulary, IDF values, coefficients, and intercepts from a JSON asset included in the application.



Future Improvements

Improve receipt parsing across different receipt formats.

Expand and improve the machine learning training dataset.

Add data export to CSV or PDF.

Add recurring expenses.

Add more detailed financial reports.

Smart Expense Tracker — a personal finance management application developed as an Android project.
