package cli;

import core.DispatchSystem;
import ds.TextUtil;
import model.Driver;

public class CommandProcessor {
    private final DispatchSystem system;

    public CommandProcessor(DispatchSystem system) {
        this.system = system;
    }

    public boolean execute(String rawLine) {
        String line = rawLine.trim();
        if (line.isEmpty() || line.startsWith("#")) {
            return true;
        }

        String[] args = line.split("\\s+");
        String command = TextUtil.toUpperAscii(args[0]);

        try {
            switch (command) {
                case "EXIT":
                case "QUIT":
                    System.out.println("Goodbye.");
                    return false;

                case "HELP":
                    printHelp();
                    return true;

                case "LOAD_MAP":
                    if (args.length < 2) {
                        System.out.println("Usage: load_map <file>");
                    } else {
                        System.out.println(system.loadMap(joinArgs(args, 1)));
                    }
                    return true;

                case "ADD_LOCATION":
                    if (args.length < 3) {
                        System.out.println("Usage: add_location <id> <name> [zone]");
                    } else {
                        String zone = (args.length >= 4) ? args[3] : "DEFAULT";
                        System.out.println(system.addLocation(args[1], args[2], zone));
                    }
                    return true;

                case "REMOVE_LOCATION":
                    if (args.length < 2) {
                        System.out.println("Usage: remove_location <id>");
                    } else {
                        System.out.println(system.removeLocation(args[1]));
                    }
                    return true;

                case "ADD_ROAD":
                    if (args.length < 4) {
                        System.out.println("Usage: add_road <from> <to> <cost> [oneway|twoway]");
                    } else {
                        double cost = Double.parseDouble(args[3]);
                        boolean oneWay = false;
                        if (args.length >= 5 && TextUtil.toUpperAscii(args[4]).startsWith("ONE")) {
                            oneWay = true;
                        }
                        System.out.println(system.addRoad(args[1], args[2], cost, oneWay));
                    }
                    return true;

                case "REMOVE_ROAD":
                    if (args.length < 3) {
                        System.out.println("Usage: remove_road <from> <to>");
                    } else {
                        System.out.println(system.removeRoad(args[1], args[2]));
                    }
                    return true;

                case "CLOSE_ROAD":
                    if (args.length < 3) {
                        System.out.println("Usage: close_road <from> <to>");
                    } else {
                        System.out.println(system.closeRoad(args[1], args[2]));
                    }
                    return true;

                case "OPEN_ROAD":
                    if (args.length < 3) {
                        System.out.println("Usage: open_road <from> <to>");
                    } else {
                        System.out.println(system.openRoad(args[1], args[2]));
                    }
                    return true;

                case "ADD_DRIVER":
                    if (args.length < 5) {
                        System.out.println("Usage: add_driver <id> <name> <loc> <type> [rating]");
                    } else {
                        double rating = (args.length >= 6) ? Double.parseDouble(args[5]) : 5.0;
                        System.out.println(system.addDriver(args[1], args[2], args[3], args[4], rating));
                    }
                    return true;

                case "REMOVE_DRIVER":
                    if (args.length < 2) {
                        System.out.println("Usage: remove_driver <id>");
                    } else {
                        System.out.println(system.removeDriver(args[1]));
                    }
                    return true;

                case "UPDATE_DRIVER_LOCATION":
                    if (args.length < 3) {
                        System.out.println("Usage: update_driver_location <id> <loc>");
                    } else {
                        System.out.println(system.updateDriverLocation(args[1], args[2]));
                    }
                    return true;

                case "SET_DRIVER_STATUS":
                    if (args.length < 3) {
                        System.out.println("Usage: set_driver_status <id> <available|on_trip|offline>");
                    } else {
                        String statusArg = (args.length >= 4) ? (args[2] + "_" + args[3]) : args[2];
                        System.out.println(system.setDriverStatus(args[1], statusArg));
                    }
                    return true;

                case "DRIVER_INFO":
                    if (args.length < 2) {
                        System.out.println("Usage: driver_info <id>");
                    } else {
                        Driver driver = system.drivers.get(args[1]);
                        if (driver == null) {
                            System.out.println("ERROR: Driver not found.");
                        } else {
                            System.out.println(driver);
                        }
                    }
                    return true;

                case "LIST_DRIVERS":
                    if (args.length < 2) {
                        System.out.println("Usage: list_drivers <type>");
                    } else {
                        System.out.println(system.listDrivers(args[1]));
                    }
                    return true;

                case "REQUEST_RIDE":
                    if (args.length < 7) {
                        System.out.println("Usage: request_ride <reqId> <pax> <pickup> <dest> <type> <normal|premium> [time]");
                    } else {
                        Long explicitTime = (args.length >= 8) ? Long.parseLong(args[7]) : null;
                        System.out.println(system.requestRide(
                            args[1], args[2], args[3], args[4], args[5], args[6], explicitTime
                        ));
                    }
                    return true;

                case "CANCEL_REQUEST":
                    if (args.length < 2) {
                        System.out.println("Usage: cancel_request <reqId>");
                    } else {
                        System.out.println(system.cancelRequest(args[1]));
                    }
                    return true;

                case "DISPATCH":
                    System.out.println(system.dispatch());
                    return true;

                case "START_TRIP":
                    if (args.length < 2) {
                        System.out.println("Usage: start_trip <tripId>");
                    } else {
                        System.out.println(system.startTrip(args[1]));
                    }
                    return true;

                case "SHOW_ROUTE":
                    if (args.length < 2) {
                        System.out.println("Usage: show_route <tripId>");
                    } else {
                        System.out.println(system.showRoute(args[1]));
                    }
                    return true;

                case "COMPLETE_TRIP":
                    if (args.length < 2) {
                        System.out.println("Usage: complete_trip <tripId>");
                    } else {
                        System.out.println(system.completeTrip(args[1]));
                    }
                    return true;

                case "DRIVER_HISTORY":
                    if (args.length < 2) {
                        System.out.println("Usage: driver_history <id>");
                    } else {
                        System.out.println(system.history(true, args[1]));
                    }
                    return true;

                case "PASSENGER_HISTORY":
                    if (args.length < 2) {
                        System.out.println("Usage: passenger_history <id>");
                    } else {
                        System.out.println(system.history(false, args[1]));
                    }
                    return true;

                case "STATS":
                    String driverFilter = (args.length >= 2) ? args[1] : null;
                    System.out.println(system.stats(driverFilter));
                    return true;

                case "HOT_ZONES":
                    System.out.println(system.hotZones());
                    return true;

                case "ADVANCE_TIME":
                    if (args.length < 2) {
                        System.out.println("Usage: advance_time <minutes>");
                    } else {
                        system.currentTime += Long.parseLong(args[1]);
                        System.out.println("OK: t=" + system.currentTime);
                    }
                    return true;

                case "SAVE_STATE":
                    if (args.length < 2) {
                        System.out.println("Usage: save_state <file>");
                    } else {
                        System.out.println(system.saveState(joinArgs(args, 1)));
                    }
                    return true;

                case "LOAD_STATE":
                    if (args.length < 2) {
                        System.out.println("Usage: load_state <file>");
                    } else {
                        System.out.println(system.loadState(joinArgs(args, 1)));
                    }
                    return true;

                default:
                    System.out.println("ERROR: Unknown command '" + args[0] + "'. Type 'help'.");
                    return true;
            }
        } catch (Exception e) {
            System.out.println("ERROR: " + e.getMessage());
            return true;
        }
    }

    private void printHelp() {
        System.out.println("Available commands:");
        System.out.println("  Map:      load_map, add_location, remove_location, add_road, remove_road, close_road, open_road");
        System.out.println("  Drivers:  add_driver, remove_driver, update_driver_location, set_driver_status, driver_info, list_drivers");
        System.out.println("  Trips:    request_ride, cancel_request, dispatch, start_trip, show_route, complete_trip");
        System.out.println("  Reports:  driver_history, passenger_history, stats, hot_zones");
        System.out.println("  System:   advance_time, save_state, load_state, help, exit");
    }

    private String joinArgs(String[] args, int startIndex) {
        StringBuilder sb = new StringBuilder();
        for (int i = startIndex; i < args.length; i++) {
            if (i > startIndex) {
                sb.append(' ');
            }
            sb.append(args[i]);
        }
        return sb.toString();
    }
}
