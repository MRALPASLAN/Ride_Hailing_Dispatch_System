# Mini Ride-Hailing and Delivery Dispatch System

Pure Java (JDK 17+) modular command-line dispatch system built from scratch with **zero `java.util` collection imports**, aligned directly with the Data Structures course curriculum (Lectures 2–11).

## Modular Project Structure (19 files, 2,826 lines total)
```text
src/
├── ds/                        # Custom data structures from Lectures 3, 4, 5, 6, 11
│   ├── MyArrayList.java       # Lecture 4: Dynamic array (Object[], 2x doubling)
│   ├── MyLinkedList.java      # Lecture 5: Doubly linked list (O(1) addFirst/addLast/removeNode)
│   ├── ArrayQueue.java        # Lecture 6: Circular array queue / ring buffer (Bonus window)
│   ├── MyPriorityQueue.java   # Lecture 3 & 6: Binary Min-Heap via Composition (has-a MyArrayList)
│   ├── MyHashMap.java         # Lecture 11: Separate Chaining, supplementalHash, 0.75 rehash
│   └── TextUtil.java          # Locale-safe ASCII case & 2-decimal formatter
├── model/                     # Clean single-responsibility domain models
│   ├── Location.java, Road.java, Route.java, Driver.java, Request.java, Trip.java
├── core/                      # Graph, bonus surge manager, persistence & dispatch engine
│   ├── CityGraph.java         # Lecture 10: Adjacency List + Reverse List + Forward/Reverse Dijkstra
│   ├── DemandZoneManager.java # Bonus: 15-min sliding-window aging, surge & hot_zones
│   ├── StateStorage.java      # load_map, save_state, load_state
│   └── DispatchSystem.java    # Core matching, rerouting, histories & stats
├── cli/
│   └── CommandProcessor.java  # CLI command dispatcher & input error handling
├── benchmark/
│   └── BenchmarkRunner.java   # 1,000 / 10,000 / 100,000 scale benchmarks
└── Main.java                  # Entry point (CLI, script mode, --benchmark)
```

## Compile & Run

**Windows (PowerShell):**
```powershell
mkdir out -Force
$files = Get-ChildItem -Path src -Recurse -Filter *.java | ForEach-Object { $_.FullName }
javac -d out $files

java -cp out Main                        # Interactive CLI
java -cp out Main data/demo_commands.txt # Demo script
java -cp out Main --benchmark            # 1k / 10k / 100k benchmarks
```

**Linux / macOS (Bash):**
```bash
mkdir -p out
javac -d out $(find src -name "*.java")
java -cp out Main
```
