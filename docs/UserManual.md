# User Manual — Mini Ride-Hailing and Delivery Dispatch System

## 1. Overview
A pure Java command-line dispatch system for ride-hailing and delivery services. It manages a city road network, drivers, incoming ride requests, shortest-path routing with mid-trip road-closure rerouting, trip lifecycles, reverse-chronological histories, operational statistics, state persistence, and **Demand Zones & Surge Pricing (Bonus)**—implemented entirely from scratch without `java.util` collection classes.

## 2. Compilation & Running (JDK 11+, tested on JDK 17.0.12)
```powershell
# Compile (Windows PowerShell)
mkdir out -Force
$files = Get-ChildItem -Path src -Recurse -Filter *.java | ForEach-Object { $_.FullName }
javac -d out $files

# Interactive CLI
java -cp out Main

# Run command script
java -cp out Main data/demo_commands.txt

# Run empirical benchmarks (1,000 / 10,000 / 100,000 records)
java -cp out Main --benchmark
```

## 3. Map File Format (`load_map`)
Plain text format (`#` comments and blank lines are ignored):
```text
LOCATION <id> <name> [regionId]
ROAD <fromId> <toId> <cost> [TWOWAY|ONEWAY] [CLOSED]
```

## 4. Command Reference
| Command | Usage | Description |
|---|---|---|
| `load_map` | `load_map <filepath>` | Loads city locations and roads from a text file. |
| `add_location` | `add_location <id> <name> [regionId]` | Adds a new location (and registers its demand region). |
| `remove_location` | `remove_location <id>` | Removes a location and incident roads (rejected if a driver is there). |
| `add_road` | `add_road <from> <to> <cost> [oneway\|twoway]` | Adds a positive-cost directed or bidirectional road. |
| `remove_road` | `remove_road <from> <to>` | Permanently removes a road and reroutes affected active trips. |
| `close_road` / `open_road` | `close_road <from> <to>` / `open_road <from> <to>` | Temporarily closes or reopens a road; automatically recomputes remaining routes for active trips affected by closure. |
| `add_driver` | `add_driver <id> <name> <locId> <vehicleType> [rating]` | Registers a new driver (status starts `AVAILABLE`, rating `0.0–5.0`). |
| `remove_driver` | `remove_driver <id>` | Removes a driver (rejected while `ON_TRIP`). |
| `update_driver_location` | `update_driver_location <id> <locId>` | Updates driver location and region counts. |
| `set_driver_status` | `set_driver_status <id> <available\|on_trip\|on trip\|offline>` | Changes a driver's status. |
| `driver_info` / `list_drivers` | `driver_info <id>` / `list_drivers <vehicleType>` | Shows driver record in $O(1)$ or lists all available drivers of a type. |
| `request_ride` | `request_ride <reqId> <pax> <pickup> <dest> <type> <normal\|premium> [time]` | Queues a request and records demand in the pickup zone's 15-min sliding window. |
| `cancel_request` | `cancel_request <reqId>` | Cancels a waiting (`REQUESTED`) or pre-pickup (`ASSIGNED`) request. |
| `dispatch` | `dispatch` | Matches waiting requests (`PREMIUM` > `NORMAL`, longest waiting first) to the closest available driver over real road costs (ties broken by higher rating). |
| `start_trip` | `start_trip <tripId>` | Transitions an `ASSIGNED` trip to `IN_PROGRESS`. |
| `show_route` | `show_route <tripId>` | Displays location sequence, total travel cost, and ETA. |
| `complete_trip` | `complete_trip <tripId>` | Completes trip, computes `(Base + Cost * 2.0) * Surge`, updates earnings/location/status, logs history. |
| `driver_history` / `passenger_history` | `driver_history <id>` / `passenger_history <id>` | Displays past trips in reverse chronological order (newest first). |
| `stats` | `stats [driverId]` | Shows system stats (avg wait time, cancelled count, driver daily earnings) or one driver's stats. |
| `hot_zones` | `hot_zones` | **(Bonus)** Ages 15-min demand windows, ranks high-demand zones with surge multipliers, and recommends the nearest hot zone to every idle driver. |
| `advance_time` | `advance_time <minutes>` | Advances simulation clock (to test sliding-window aging). |
| `save_state` / `load_state` | `save_state <file>` / `load_state <file>` | Saves or restores the complete system state reproducibly. |
| `help` / `exit` | `help` / `exit` | Prints command list or exits CLI. |

## 5. Error Handling
Invalid commands, missing/non-numeric arguments, duplicate IDs, unknown identifiers, unreachable destinations, and illegal trip state transitions (`REQUESTED → ASSIGNED|CANCELLED`, `ASSIGNED → IN_PROGRESS|CANCELLED`, `IN_PROGRESS → COMPLETED`) never crash the program and always output clear readable messages.
