# StockWise

StockWise is a Java Swing desktop prototype for small online sellers to manage products and monitor inventory. It supports product maintenance, recording sales, exact product lookup, inventory summaries, and undo/redo. Data structures and algorithms are implemented in the project source.

## Features

- Add, update, and delete products by Product ID
- Record sales and reduce available stock
- Search by exact Product ID or product name
- View inventory and dashboard summaries
- Undo and redo the latest product or sales action
- Sort the product display with stable Merge Sort
- Demonstrate a custom dynamic array, separate-chaining hash table, and array-backed stack

## Requirements

- JDK 8 or newer
- No external libraries, database, or internet connection are required
- A graphical desktop environment is needed to use the Swing interface

## Run the application

Run these commands from the repository root.

### Windows PowerShell

```powershell
$javaFiles = Get-ChildItem -Path src -Recurse -Filter *.java | ForEach-Object FullName
New-Item -ItemType Directory -Path out -Force | Out-Null
javac -d out $javaFiles
java -cp out stockwise.App
```

### macOS or Linux

```sh
mkdir -p out
javac -d out $(find src -name '*.java')
java -cp out stockwise.App
```

## Run the checks

The project includes dependency-free, assertion-based checks. Compile the source using the commands above, then run:

```sh
java -ea -cp out stockwise.tests.InventoryServiceTest
java -ea -cp out stockwise.tests.FinalTermFeatureTest
java -ea -cp out stockwise.tests.ProductUpdateByIdTest
```

## Project structure

```text
src/stockwise/
  App.java                         Application entry point
  algorithms/MergeSort.java        Stable merge sort
  model/                           Product and action models
  service/InventoryService.java    Inventory rules and operations
  structures/                      DynamicArray, HashTable, ArrayStack
  tests/                           Dependency-free checks
  ui/StockWiseFrame.java           Swing user interface
documentation/DOCUMENTATION.md     Architecture and behavior notes
```

## Data and limitations

All product and action data stays in memory and is cleared when the application closes. StockWise does not include database persistence, payment or delivery services, marketplace integrations, detailed sales reports, or sales revenue calculations. The Reports screen displays an inventory summary.

## Security and privacy

The application does not require API keys, passwords, or other credentials. Do not commit credentials, personal data, IDE settings, or compiled output to the public repository. The included `.gitignore` excludes common local build and IDE files.

## Publish to GitHub

1. Create a new **public** repository on GitHub. Leave it empty when creating it (do not add a README or license there).
2. From this folder, run:

```sh
git init
git add .
git status --short
git commit -m "Add StockWise source code"
git branch -M main
git remote add origin https://github.com/<owner>/StockWise.git
git push -u origin main
```

Replace `<owner>` with the GitHub username or organization that owns the repository. Review the `git status` output before committing. After pushing, open the repository link in a signed-out browser window to confirm public access, then submit that link through the designated Microsoft Teams submission box.
