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

`HashTable<K,V>` starts with 17 buckets and uses separate chaining. Before a new key would raise the load factor above 0.75, it grows to `2 × capacity + 1` buckets and rehashes all entries. Updating an existing key does not change the size. The service maintains three indexes: normalized ID to product, normalized ID to current array position, and normalized name to a dynamic array of matching products. Normalization trims whitespace and lowercases with `Locale.ENGLISH`.

The table exposes its size, capacity, load factor, and maximum load factor. Rehashing takes O(n); expected lookup and insertion remain O(1) under a well-distributed hash, while a long collision chain takes O(n). Exact-name search returns all products sharing that normalized name. Search results are copies, so callers do not receive the service's mutable product objects.

### Undo and redo stacks

`ArrayStack<T>` is a LIFO stack backed by `DynamicArray<T>`. A successful product add, update, delete, or sale pushes an `Action` onto the undo stack and clears redo history. Undo applies the action's prior state and pushes the action onto redo; redo reapplies its later state and pushes it back onto undo.

The dashboard's latest-action label describes the top undo action; after undo, it therefore displays the next action available to undo, or `No recorded action`. The total-units-sold dashboard metric is adjusted when a sale is undone or redone. It counts units sold, not transaction count or sales revenue.

## Operation outlines and complexity

Let `n` be the number of products, `k` the number of exact-name matches, and assume a well-distributed hash table for expected lookup costs.

| Operation | Outline | Expected cost |
|---|---|---|
| Add | Validate fields and duplicate ID, append to the product array, update indexes, and record an ADD snapshot. | O(1) amortized append and expected hash work; O(n) when the array resizes or a hash index rehashes. |
| Update | Find product by ID, validate each nonblank replacement field, preserve blank fields, refresh indexes, and record before/after snapshots. | Expected O(1), excluding name-bucket array work; O(n) worst case for collisions or a large same-name bucket. |
| Delete | Find the product, remove it from the array and indexes, update shifted ID positions, and record its prior value and position. | O(n) due to shifting and position updates. |
| Sale | Validate ID and quantity, check stock, subtract quantity, update units sold, and record snapshots. | Expected O(1). |
| Search | Check normalized ID index first, then exact normalized-name index; return copies. | Expected O(1) for ID; O(k) for a name with k matches and result copies. |
| Undo / redo | Pop an action, restore or reapply its snapshots, update indexes, and transfer the action to the opposite stack. | Stack operations are O(1) amortized; add/delete restoration can take O(n) due to shifting and reindexing. |

The product array, indexes, and history use O(n) or greater space depending on product count, history length, and duplicate-name groups. Undo history is not capped.

## Source-level smoke checks

`stockwise.tests.InventoryServiceTest` is a plain Java assertion-based smoke test (no JUnit dependency). It exercises product addition, recording a sale, undoing a sale, array growth from capacity 3 to 6 after four products, exact-name search, and rejection of a sale exceeding stock. Run with Java assertions enabled after compiling the source files:

```text
java -ea -cp <compiled-classes-directory> stockwise.tests.InventoryServiceTest
```

The smoke test prints `StockWise smoke tests passed.` when its assertions complete. The final-term feature test prints `Final-term feature checks passed: 218` and covers hash-table thresholds, repeated rehashing, collisions, index integrity, undo/redo, stable sorting, all five product fields, and display-copy safety. `ProductUpdateByIdTest` covers partial edits by ID, blank-field preservation, index changes, undo/redo, and invalid updates. The Products page and sort selector were also opened in the desktop app; other screens and screenshot placement still need manual review.

## Scope and limitations

- Data is session-only; there is no file or database persistence.
- The Reports screen is a summary, not a detailed report generator.
- Sales revenue calculations and individual transaction reports are not implemented.
- Search is exact by ID or full product name; partial matching is not implemented.
- Product IDs are case-insensitive for uniqueness and lookup, but the entered spelling is retained for display.
- There is no separate sales-transaction ledger. The service tracks only the current total units sold and action snapshots needed for undo/redo.
- Product update and delete use the Product ID field; for updates, enter only fields to change and leave the rest blank. There is no row-selection workflow.
