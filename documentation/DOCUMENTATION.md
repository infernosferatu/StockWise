# StockWise Documentation

## Overview

StockWise is a Java Swing desktop prototype for managing an online seller's product inventory. The application supports adding, editing, and deleting products; recording sales by product ID; viewing inventory and summary metrics; searching by exact product ID or exact product name; and undoing or redoing the latest action.

The application keeps all data in memory, so product and action data are lost when it closes. The Products page can sort a copied display list with stable Merge Sort. The Reports page presents a live inventory summary rather than detailed sales reports, and persistent storage is not implemented.

## Starting the application

`stockwise.App` is the entry point. It schedules creation of the Swing window on the Swing event-dispatch thread, applies the system look and feel when available, and creates a new `InventoryService` for the session. The main window is `stockwise.ui.StockWiseFrame`.

## Architecture

```mermaid
flowchart LR
  User --> UI[StockWiseFrame - Java Swing]
  UI --> Service[InventoryService - validation and operations]
  Service --> Products[DynamicArray of Product]
  Service --> Undo[ArrayStack of Action]
  Service --> Redo[ArrayStack of Action]
  Service --> IdIndex[HashTable: normalized ID to Product]
  Service --> PositionIndex[HashTable: normalized ID to array index]
  Service --> NameIndex[HashTable: normalized name to matching products]
  Action --> Snapshots[Product before and after snapshots]
```

`StockWiseFrame` collects input, delegates operations to `InventoryService`, displays validation messages, and refreshes the tables and summary labels. The service owns the business rules and data structures. `Product` holds a product record; `Action` stores the snapshots and position needed to reverse a change.

## User interface

The sidebar navigates between seven screens using a Swing `CardLayout`:

| Screen | Implemented behavior |
|---|---|
| Dashboard | Shows product count, low-stock count, total units sold, total available stock, latest undoable action, and Undo/Redo buttons. |
| Products | Adds and deletes by Product ID. An update requires the ID and only the fields to change; blank fields keep their current values. Displays products with price, stock, and status; the Sort by selector orders a copied list by ID, name, category, unit price, or stock quantity. Display order restores the service order. |
| Sales Transactions | Records a sale using Product ID and a positive whole-number quantity. A successful sale reduces available stock. |
| Inventory | Displays product ID, name, category, available stock, and status. |
| Product Search | Searches by exact Product ID or exact product name, ignoring case and surrounding whitespace. |
| Reports | Shows product count, low-stock count, and dynamic-array capacity. Detailed reports and sales analysis are not implemented. |
| Structure Demo | Shows product-array size/capacity, hash-index sizes/capacities and load factor, latest action, and structure explanations. |

Stock status is `Out of Stock` for quantity 0, `Low Stock` for quantities 1 through 5, and `In Stock` above 5. The low-stock metric counts every product with stock less than or equal to 5, including products at zero.

## Data model and validation

| Field / value | Type | Rules implemented in `InventoryService` |
|---|---|---|
| Product ID | `String` | Required; unique after trimming and case-insensitive normalization. The stored ID preserves the user's casing. It cannot be changed by update. |
| Product name | `String` | Required; exact search key is trimmed and case-insensitive. Multiple products may share a name. |
| Category | `String` | Required. |
| Price | `double` | Must parse as a number and be zero or greater. |
| Stock | `int` | Must parse as a whole number and be zero or greater. |
| Sale quantity | `int` | Must be a whole number of at least 1 and cannot exceed available stock. |
| Action type | `Action.Type` | `ADD`, `UPDATE`, `DELETE`, or `SALE`. Before/after product copies and the original index support undo and redo. |

Validation failures are reported as `IllegalArgumentException` messages and shown by the UI. Empty undo/redo operations are rejected by `ArrayStack` with `IllegalStateException`, which the UI also displays as a warning.

## Data structures

### Dynamic array

`DynamicArray<T>` starts at capacity 3 by default and doubles its backing-array capacity when an insertion is made while full. It supports append, indexed insert, get, set, and indexed remove. Inserting and removing shift later elements; remove clears the vacated final slot. It rejects null entries and invalid indices.

The product list preserves insertion order. Undoing a deletion reinserts at the saved position; deleting and restoring products also updates the ID-to-index lookup.

### Hash tables

`HashTable<K,V>` starts with 17 buckets and uses separate chaining. Before a new key would raise the load factor above 0.75, it grows to `2 × capacity + 1` buckets and rehashes all entries. The final-term revision reports the 13th insertion growing the initial table from 17 to 35 buckets, with entries retained through repeated growth. Updating an existing key does not change the size. The service maintains three indexes: normalized ID to product, normalized ID to current array position, and normalized name to a dynamic array of matching products. Normalization trims whitespace and lowercases with `Locale.ENGLISH`.

The table exposes its size, capacity, load factor, and maximum load factor. Rehashing takes O(n); expected lookup and insertion remain O(1) under a well-distributed hash, while a long collision chain takes O(n). Exact-name search returns all products sharing that normalized name. Search results are copies, so callers do not receive the service's mutable product objects.

### Undo and redo stacks

`ArrayStack<T>` is a LIFO stack backed by `DynamicArray<T>`. A successful product add, update, delete, or sale pushes an `Action` onto the undo stack and clears redo history. A rejected operation does not add history or clear the available redo action. Undo applies the action's prior state and pushes the action onto redo; redo reapplies its later state and pushes it back onto undo.

The dashboard's latest-action label describes the top undo action; after undo, it therefore displays the next action available to undo, or `No recorded action`. The total-units-sold dashboard metric is adjusted when a sale is undone or redone. It counts units sold, not transaction count or sales revenue.

## Stable Merge Sort

`stockwise.algorithms.MergeSort` is the recursive, generic Merge Sort used by the Products screen. The screen can order products by Product ID, name, category, unit price, or stock quantity. During merging, equal comparator values take the item from the left half first, so the sort is stable and preserves relative order for equal keys.

The UI sorts the copied product array returned by the service. It does not reorder the service's product collection, so display sorting leaves the stored order and saved undo positions unchanged. Sorting takes O(n log n) time, uses O(n) auxiliary array space, and has O(log n) recursion depth. The supplied revision reports checks for empty and single-item arrays, sorted and reverse input, duplicate-key stability, all five Product fields, and display-copy safety. It reports that the selector choices were visually confirmed; the sorted row order was not visually reviewed with populated GUI data. Merge Sort timing was not measured.

## Operation outlines and complexity

Let `n` be the number of products, `k` the number of exact-name matches, and assume a well-distributed hash table for expected lookup costs.

| Operation | Outline | Expected cost |
|---|---|---|
| Add | Validate fields and duplicate ID, append to the product array, update indexes, and record an ADD snapshot. | O(1) amortized append and expected hash work; O(n) when the array resizes or a hash index rehashes. |
| Update | Find product by ID, validate each nonblank replacement field, preserve blank fields, refresh indexes, and record before/after snapshots. | Expected O(1), excluding name-bucket array work; O(n) worst case for collisions or a large same-name bucket. |
| Delete | Find the product, remove it from the array and indexes, update shifted ID positions, and record its prior value and position. | O(n) due to shifting and position updates. |
| Sale | Validate ID and quantity, check stock, subtract quantity, update units sold, and record snapshots. | Expected O(1). |
| Search | Check normalized ID index first, then exact normalized-name index; return copies. | Expected O(1) for ID; O(k) for a name with k matches and result copies. |
| Sort product display | Copy the products, then stably sort by the selected Product field with Merge Sort. | O(n log n) time; O(n) auxiliary array space plus O(log n) recursion. |
| Undo / redo | Pop an action, restore or reapply its snapshots, update indexes, and transfer the action to the opposite stack. | Stack operations are O(1) amortized; add/delete restoration can take O(n) due to shifting and reindexing. |

The product array, indexes, and history use O(n) or greater space depending on product count, history length, and duplicate-name groups. Undo history is not capped.

## Verification reported in the final-term revision

The supplied final-term revision reports that the in-project `InventoryServiceTest`, `FinalTermFeatureTest`, and `ProductUpdateByIdTest` passed, with 218 feature checks and 12 update-by-ID checks. It also reports 28 extended and 66 regression checks from supplemental workspace-only harnesses. The public repository contains the three in-project test classes but not the supplemental harnesses, so only the in-project checks can be rerun from this repository.

The revision reports compiling against the Java 8 API on OpenJDK 26.0.2. That records the compiler API target and tested JDK environment; it does not mean the application was run on a Java 8 runtime.

The revision includes screenshots of all seven screens and reports visually checking the Products screen and its sort choices. It says populated-data comparisons between the other GUI screens and service results remain outstanding. The screenshots are in the research document, not in this source repository.

### Run the in-project checks

After compiling the source as described in the repository README, run the dependency-free checks with assertions enabled:

```sh
java -ea -cp out stockwise.tests.InventoryServiceTest
java -ea -cp out stockwise.tests.FinalTermFeatureTest
java -ea -cp out stockwise.tests.ProductUpdateByIdTest
```

`InventoryServiceTest` covers basic product and sale operations, undo, array growth, exact-name search, and rejection of an oversale. `FinalTermFeatureTest` covers hash-table thresholds and repeated rehashing, collision preservation, index integrity, undo/redo, stable Merge Sort, all five Product sort fields, and display-copy safety. `ProductUpdateByIdTest` covers partial updates by ID, blank-field preservation, validation, and undo/redo.

### Service-level benchmark reported in the revision

The revision reports a benchmark of Product ID lookup and total-stock summation at three dataset sizes. Each operation used 20,000 warm-up calls followed by 30 trials of 10,000 calls. Data construction was excluded; each call was timed with `System.nanoTime`. The table gives the median per-call time and the minimum-to-maximum range across trial means.

| Operation | Products | Median | Trial-mean range |
|---|---:|---:|---:|
| Product ID lookup | 100 | 0.146 µs | 0.068–0.892 µs |
| Product ID lookup | 500 | 0.166 µs | 0.050–0.417 µs |
| Product ID lookup | 1,500 | 0.167 µs | 0.049–0.686 µs |
| Total-stock scan | 100 | 0.152 µs | 0.063–0.359 µs |
| Total-stock scan | 500 | 0.400 µs | 0.231–0.961 µs |
| Total-stock scan | 1,500 | 1.361 µs | 1.058–4.652 µs |

The reported environment was OpenJDK 26.0.2 on Windows 11 Home with a 13th Gen Intel Core i5-13420H. These are one-machine microbenchmark observations, not production-performance guarantees. The ranges show timing variability; GUI response time, memory use, and Merge Sort execution time were not measured. The revision refers to a CSV of raw trials, but that CSV and the benchmark harness are not included in this public repository, so the measurements cannot be reproduced from the repository alone.

## Scope and limitations

- Data is session-only; there is no file or database persistence, and all data is lost when the application closes.
- The app is designed for one local user and has no login or role-based access.
- The Reports screen is a live inventory summary, not a detailed sales report.
- Sales revenue and individual transaction reports are not implemented. The service tracks aggregate units sold for the current session, not sale records, sale-time prices, or revenue.
- The low-stock count is five or fewer and includes zero; there is no separate out-of-stock count.
- Search is exact by Product ID or complete product name; partial-name matching is not implemented.
- Product IDs are case-insensitive for uniqueness and lookup, but the entered spelling is retained for display.
- Product update and delete use the Product ID field. Updates change only nonblank fields; there is no row-selection workflow.
- The supplied revision reports that populated-data comparisons for most GUI screens remain outstanding. Its screenshots are not included in this repository.
- Java 8 API compatibility was compiled on OpenJDK 26.0.2; running on a Java 8 runtime was not verified in the supplied revision.
