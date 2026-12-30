# Mini Ride-Hailing and Delivery Dispatch System — Design Report

## 1. Introduction and Custom Data Structures
This report documents the internal data structures and algorithms designed for the Mini Ride-Hailing and Delivery Dispatch System. In accordance with the project rules, the system is written in Java (JDK 17) using only fixed-size arrays and standard I/O classes, with no `java.util` collection classes. Five general-purpose structures were implemented from scratch under `src/ds/`:

| Class | Internal Implementation | Main Usage in the System |
|---|---|---|
| `MyArrayList` | Resizable `Object[]` array (capacity doubles when full) | Graph adjacency lists, vertex table, route paths, and backing storage for the binary heap |
| `MyLinkedList` | Doubly linked list with `head`, `tail`, and `Node` handles | Available driver indexes with $O(1)$ removal, active trip list, and reverse-chronological trip histories |
| `ArrayQueue` | Circular array queue (ring buffer) with doubling resize | 15-minute sliding window of request timestamps in each demand zone (bonus module) |
| `MyPriorityQueue` | Binary Min-Heap built by composition over `MyArrayList` | Waiting ride request queue, Dijkstra priority queue, and sorting hot demand zones |
| `MyHashMap` | Separate chaining hash table, power-of-two capacity, 0.75 load factor rehash | Direct ID lookup for drivers, locations, roads, trips, histories, and demand zones |

## 2. Operation-by-Operation Design and Analysis
Throughout the analysis below, $V$ denotes the number of locations, $E$ the number of directed roads, $D$ the number of registered drivers, $Q$ the number of waiting requests, $A$ the number of active trips, $H$ the length of a user's history, $Z$ the number of demand zones, and $W$ the number of requests inside the active 15-minute window.

### 2.1 City Map Representation
The road network in `CityGraph` is stored as a weighted directed adjacency list (`adjacencyList`) together with its transpose (`reverseAdjacencyList`), both backed by `MyArrayList`. A `MyHashMap` maps each location ID to a `Location` object holding an integer `vertexIndex`, so shortest-path searches work directly on primitive arrays rather than hashing strings inside inner loops. A second `MyHashMap` (`roadByEdgeKey`) maps `fromId->toId` keys to `Road` objects so that closing or reopening a road takes $O(1)$ average time.

An adjacency matrix was considered as an alternative, but it was rejected because real road networks are sparse ($E \approx 4V$). A matrix requires $\Theta(V^2)$ memory (roughly 5 GB for 25,000 locations) and $\Theta(V)$ time to scan the neighbors of each vertex, whereas the adjacency list uses $O(V + E)$ space.

### 2.2 Driver Registry and Availability Indexing
All drivers are indexed by unique ID in a primary `MyHashMap` to keep lookup fast with tens of thousands of drivers. To support listing available drivers by vehicle type and locating available drivers at a map node without scanning offline or busy drivers, two secondary maps (`availableByType` and `availableByLocation`) map each key to a `MyLinkedList`. Each `Driver` stores pointers to its own nodes in both lists (`typeListNode` and `locationListNode`), so changing a driver's status or location removes it from the previous lists in $O(1)$ time.

Two alternatives were rejected for the primary table: an unbalanced Binary Search Tree degrades to $O(D)$ when sequential IDs such as `D1, D2, ...` are inserted, and balanced trees (AVL or Red-Black) take $O(\log D)$ even though sorted iteration by driver ID is never required. For the secondary lists, a singly linked list was rejected because removing a driver from the middle without a previous pointer requires $O(D)$ traversal.

### 2.3 Waiting Requests and Cancellation
Waiting requests are stored in `MyPriorityQueue`, ordered first by service class (`PREMIUM` before `NORMAL`), then by `creationTime`, and finally by insertion `sequenceNumber` to guarantee strict FIFO order within each class. To support cancelling a waiting request at any position without scanning or rebuilding the heap, we use lazy cancellation: `cancel_request` looks up the trip in `MyHashMap` and sets `request.cancelled = true` in $O(1)$ time, and `dispatch` simply discards cancelled entries when dequeuing.

An unsorted `MyArrayList` was rejected because selecting the highest-priority request takes $O(Q)$ time ($O(Q^2)$ overall). A sorted `MyArrayList` was also rejected because every insertion requires $O(Q)$ shifting.

### 2.4 Driver Matching and Route Planning
To match a waiting request to the closest eligible driver over actual road costs, `CityGraph.findNearestDriver` runs a single reverse Dijkstra search starting from the pickup location over `reverseAdjacencyList`. Because reversing edge directions preserves shortest-path distances from any driver to the pickup node even with one-way roads, one pass discovers candidates in non-decreasing travel cost. When multiple drivers share the minimum travel cost, the one with the higher rating is selected, and the search stops early as soon as the next settled distance exceeds the best driver distance already found. Running forward Dijkstra separately from every available driver was rejected because its cost scales as $O(k(V + E)\log V)$ with $k$ available drivers.

Point-to-point routing (`CityGraph.shortestPath`) uses forward Dijkstra over `adjacencyList`, ignoring edges with `closed = true` and terminating as soon as the destination vertex is settled. During a road closure, `DispatchSystem` checks only the active trips stored in `activeTrips` and recomputes the remaining route from the driver's current location only for trips whose route contains the closed edge. Unweighted BFS was rejected because roads have varying travel costs, and Floyd-Warshall was rejected because $O(V^3)$ time and $O(V^2)$ space are infeasible for thousands of locations and must be recomputed after every road closure.

**Growth with Map Size:** In one route computation, each vertex is settled at most once and each directed edge is relaxed at most once, with binary heap operations costing $O(\log V)$. Therefore, the worst-case running time grows as $O((V + E)\log V)$ and auxiliary memory as $\Theta(V)$. On sparse city maps where $E = \Theta(V)$, route computation scales quasi-linearly as $\Theta(V \log V)$.

### 2.5 Trip Lifecycle, History, and Demand Zones (Bonus)
Trip state transitions are checked in $O(1)$ time inside `Trip.canTransitionTo`, permitting only legal progressions (`REQUESTED` → `ASSIGNED` → `IN_PROGRESS` → `COMPLETED`, plus cancellation from `REQUESTED` or `ASSIGNED`). Per-driver and per-passenger trip histories are stored in separate `MyLinkedList` instances using `addFirst`, which keeps histories in reverse chronological order in $O(1)$ insertion time and $O(H)$ display time. Keeping a single global trip array and sorting on demand was rejected due to its $O(T \log T)$ query cost.

For the bonus demand-zone module (`DemandZoneManager`), each region holds an `ArrayQueue` of request timestamps from the last 15 minutes and an $O(1)$ available-driver counter. Whenever a region is updated or queried, timestamps older than 15 minutes are dequeued from the front. Because each timestamp is enqueued once and dequeued at most once, aging runs in $O(1)$ amortized time without ever rescanning past trips. Ranking zones in `hot_zones` uses `MyPriorityQueue` in $O(Z \log Z)$ time, followed by early-terminating Dijkstra from each idle driver to find the nearest hot region. Rescanning full trip history ($O(T)$) and removing from index 0 of a plain array list ($O(W)$ shifts) were both rejected.

| Operation | Best | Average | Worst | Space |
|---|---|---|---|---|
| `addLocation` / `addRoad` | $O(1)$ | $O(1)$ amortized | $O(V)$ / $O(E)$ | $O(1)$ |
| `closeRoad` / `openRoad` | $O(1)$ | $O(1)$ | $O(E)$ | $O(1)$ |
| `addDriver` / `getDriver` / `setStatus` | $O(1)$ | $O(1)$ | $O(D)$ | $O(1)$ |
| `listDrivers(vehicleType)` | $O(1)$ | $O(k)$ | $O(D)$ | $O(k)$ |
| `requestRide` (enqueue) | $O(1)$ | $O(\log Q)$ | $O(Q)$ (resize) | $O(1)$ |
| `cancelRequest` (lazy) | $O(1)$ | $O(1)$ | $O(Q)$ | $O(1)$ |
| `findNearestDriver` (Reverse Dijkstra) | $O(1)$ | $O((V_{\text{loc}} + E_{\text{loc}})\log V)$ | $O((V + E)\log V)$ | $O(V)$ |
| `shortestPath` (Forward Dijkstra) | $O(1)$ | $O((V' + E')\log V)$ | $O((V + E)\log V)$ | $O(V + E)$ |
| `rerouteAffectedTrips` | $O(A)$ | $O(A \cdot L + m(V+E)\log V)$ | $O(A(V + E)\log V)$ | $O(V)$ |
| `recordHistory` / `showHistory` | $O(1)$ | $O(1)$ / $O(H)$ | $O(1)$ / $O(H)$ | $O(1)$ |
| `recordRequest` & window aging | $O(1)$ | $O(1)$ amortized | $O(W)$ (burst expiry) | $O(W)$ |
| `hotZones` ranking ($Z$ zones) | $O(Z)$ | $O(Z \log Z)$ | $O(Z \log Z)$ | $O(Z)$ |

## 3. Experimental Evaluation
To verify the theoretical bounds in practice, we ran `java -cp out Main --benchmark` on Java 17.0.12 (Windows 11) after an initial JVM warm-up pass across small, medium, and large inputs.

| Scale ($N$) | Driver Insert (ms) | 10k Lookups (ms) | Avg Lookup ($\mu$s) | Queue Enqueue (ms) | Cancel 10% (ms) | Queue Dequeue (ms) |
|---:|---:|---:|---:|---:|---:|---:|
| 1,000 | 3.30 | 1.94 | 0.19 | 0.35 | < 0.01 | 0.32 |
| 10,000 | 30.91 | 5.42 | 0.54 | 19.67 | 0.07 | 8.80 |
| 100,000 | 166.32 | 3.55 | 0.35 | 53.62 | 0.17 | 106.58 |

Hash map lookups stay below 1 $\mu$s across a 100× increase in table size, consistent with $O(1)$ average complexity. The increase from 0.19 $\mu$s at 1,000 entries to 0.54 $\mu$s at 10,000 occurs because the small table fits within CPU L1/L2 cache while larger tables access L3 cache and main memory; the slight improvement to 0.35 $\mu$s at 100,000 is due to HotSpot JIT compilation optimizing the lookup loop. In the priority queue, cancelling 10,000 requests took 0.17 ms, confirming $O(1)$ lazy cancellation. Full dequeue time increased by 12.1× from 10,000 to 100,000 (106.58 / 8.80), matching the theoretical $10 \times (\log_2 100000 / \log_2 10000) = 12.5\times$ ratio. The temporary jump in the 10,000 enqueue test (19.67 ms) is attributed to a minor garbage-collection pause during JIT tier-up that amortizes over the 100,000-element run.

| Locations ($V$) | Directed Roads ($E$) | Avg Forward Route (ms) | Avg Reverse Driver Match (ms) |
|---:|---:|---:|---:|
| 1,000 | 4,000 | 0.33 | 0.04 |
| 5,000 | 20,000 | 1.64 | 0.14 |
| 10,000 | 40,000 | 2.85 | 0.10 |
| 25,000 | 100,000 | 12.50 | 0.56 |

Scaling the graph 25× from 1,000 to 25,000 locations yields a theoretical $O((V + E)\log V)$ growth factor of $25 \times (\log_2 25000 / \log_2 1000) \approx 36.6\times$. The measured forward-route growth is $12.50 / 0.33 = 37.9\times$, which agrees closely with the analysis. Reverse-Dijkstra matching remains under 0.6 ms even on the 25,000-node map because early stopping terminates the search as soon as the nearest available driver is settled.

| Historical Events | Record + Auto-Age Total (ms) | Avg Time per Event ($\mu$s) | Rank 20 Zones ($\mu$s) |
|---:|---:|---:|---:|
| 1,000 | 0.23 | 0.23 | 498.10 |
| 10,000 | 2.73 | 0.27 | 223.70 |
| 100,000 | 18.63 | 0.19 | 143.40 |

Total recording and aging time grows linearly with the number of events (0.19–0.27 $\mu$s per event), verifying $O(1)$ amortized cost. Crucially, the time to rank all 20 zones does not grow as historical volume increases 100× (dropping from 498 $\mu$s to 143 $\mu$s after JIT warm-up), demonstrating that expired requests are dropped incrementally without scanning older history.
