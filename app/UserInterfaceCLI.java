
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

public class UserInterfaceCLI {

    //Σταθερές βασισμένες στη βάση δεδομένων (10 όροφοι/ 5->3 ανελκυστήρες)
    private static final int MIN_FLOOR = 0;
    private static final int MAX_FLOOR = 9;
    private static final int TOTAL_ELEVATORS = 3;


    private static final String[] ELEVATOR_IDS = {"A", "B", "C"};
    private static final int[] ELEVATOR_FLOORS = {0, 4, 9};

    private static final String API_URL = "http://localhost:8080/api/ride-requests";
    private static final Scanner scanner = new Scanner(System.in);

    private static class AssignmentResult {
        final String elevatorId;
        final boolean isFallback;

        AssignmentResult(String elevatorId, boolean isFallback) {
            this.elevatorId = elevatorId;
            this.isFallback = isFallback;
        }
    }
   

    public static void main(String[] args) {
        boolean running = true;

        while (running) {
            System.out.println("--------------------------");
            System.out.println("----- SMART-ELEVATORS ----");
            System.out.println("--------------------------");

            System.out.println("1. Probolh Orofwn (" + MIN_FLOOR + "-" + MAX_FLOOR + ")");
            System.out.println("2. Probolh Anelkusthrwn (1-" + TOTAL_ELEVATORS + ")");
            System.out.println("3. Aitima Metakinhshs");
            System.out.println("0. Exodos");
            System.out.println("Parakalw epilexte energeia: ");

            String option = scanner.nextLine().trim();

            switch (option) {
                case "1":
                    showFloors();
                    break;

                case "2":
                    showElevators();
                    break;

                case "3":
                    createRideRequest();
                    break;
                
                case "0":
                    running = false;
                    System.out.println("Exodos apo to ELEVATE. Euxaristoume!");
                    break;

                default:
                    System.out.println("Kati egine la8os. Parakaloume dokimaste jana.");
            }
        }
        
        scanner.close();
    }


    public static boolean isRestrictedFloor(int floor) {
        return floor >= 7 && floor <= 9;
    }

    private static void showFloors() {
        System.out.println("\n Lista Orofwn (" + MIN_FLOOR + "-" + MAX_FLOOR + ")");
        for (int i = MIN_FLOOR; i <= MAX_FLOOR; i++) {

            //Όροφος 0 => ΙΣΟΓΕΙΟ
            String floorName = (i == 0) ? "ISOGEIO (Ground)" : "Orofos " + i;
            String status = isRestrictedFloor(i) ? "PERIORISMENH PROSBASH" : "KANONIKH PROSBASH";
            System.out.println("Floor ID: " + i + " | Onoma: "  + floorName + " | " + status);
        }


    }


    public static void showElevators() {
        System.out.println("\n Lista Anelkusthrwn (A, B, C)");
        //String[] ids = {"A", "B", "C", "D", "E"};
        //int[] floors = {0, 2, 4, 6, 8};
        for (int i = 0; i < TOTAL_ELEVATORS; i++) {
            System.out.println("Elevator ID: " + ELEVATOR_IDS[i] + " | Trexwn Orofos:" + ELEVATOR_FLOORS[i] + " | Katastash: IDLE");
        }
    }

    public static String chooseElevator(int origin) {
        String bestId = ELEVATOR_IDS[0];
        int minDistance = Math.abs(ELEVATOR_FLOORS[0] - origin);

        for (int i = 1; i < TOTAL_ELEVATORS; i++) {
            int distance = Math.abs(ELEVATOR_FLOORS[i] - origin);
            if (distance < minDistance) {
                minDistance = distance;
                bestId = ELEVATOR_IDS[i];
            }
        }
        return bestId;
    }

     /*
     AI-Tool: Gemini
     AI-Model: N/A
     AI-Task: Unified POST /api/ride-requests call with fallback to chooseElevator and dedicated fallback message instead of success message
     AI-Prompt-1: Unified path to the API with fallback to chooseElevator and a fallback assignment message when the API does not respond
     AI-Tokens: ~500 (estimate)
     AI-Role: Developer Assistant
     */

    public static AssignmentResult requestElevatorFromApi(int origin, int destination, int priority) {


        //Για τις υπόλοιπες διαδρομές χρησιμοποιείται το API

        try {
            HttpClient client = HttpClient.newHttpClient();
            String jsonBody = String.format(
        "{\"origin\":%d,\"destination\":%d,\"priority\":%d}",
                origin, destination, priority
            );

            HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(API_URL))
                .header("Content-Type", "application/json; charset=UTF-8")
                .POST(HttpRequest.BodyPublishers.ofString(jsonBody, StandardCharsets.UTF_8))
                .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() == 200) {
                String body = response.body().trim();
                String key = "\"elevatorId\":\"";
                int start = body.indexOf(key);
                if (start != -1) {
                    start += key.length();
                    int end = body.indexOf("\"", start);
                    if (end != -1) {
                        return new AssignmentResult(body.substring(start,end), false);
                    }
                }
            }
        } catch (Exception e) {
            return new AssignmentResult(chooseElevator(origin), true);
        }
        return new AssignmentResult(chooseElevator(origin), true);
    }

    /*
    AI-Tool: ChatGpt
     AI-Model: gpt-4o
     AI-Task: CLI UserUnterface implementation for creating ride requests
     AI-Prompt-1: Δημιούργησε μέθοδο createRideRequest για CLI σε java
     AI-Tokens: ~450
     AI-Role: Developer Assistant
    */
    
    public static void createRideRequest() {
        System.out.println("\n Neo Aithma Metakinhshs");

        int priority = readPriority();

        int originFloor = readFloor("Origin floor ID (0-9): ");
        int destinationFloor = readFloor("Destination floor ID (0-9): ");

        while (destinationFloor == originFloor) {
            System.out.println("SFALMA: O orofos proorismou prepei na diaferei apo ton orofo afethrias.");
            destinationFloor = readFloor("Destination floor ID (0-9): ");
        }

        //Νέο πεδίο κωδικού
        System.out.print("Password (proairetiko): ");
        scanner.nextLine().trim();

        //int priority = readPriority();
        boolean restrictedFloor = isRestrictedFloor(originFloor) || isRestrictedFloor(destinationFloor);
        boolean employeeIdRequired = priority != 2 || restrictedFloor;

        String employeeId = "";
        
        while (true) {
            if (employeeIdRequired) {
                System.out.print("Employee ID (ypoxrewtiko): ");
            } else {
                System.out.print("Employee ID (proairetiko, ENTER gia Skip): ");
            }

            employeeId = scanner.nextLine().trim();

            if (!employeeId.isEmpty() || !employeeIdRequired) {
                break;
            }

            System.out.println("SFALMA: To Employee ID einai ypoxrewtiko gia ayto to aithma.");
        }

        String meetingId = "";

        if (priority == 2) {
            while (meetingId.isEmpty()) {
                System.out.print("Meeting ID (ypoxrewtiko): ");
                meetingId = scanner.nextLine().trim();

                if (meetingId.isEmpty()) {
                    System.out.println("SFALMA: To Meeting ID einai ypoxrewtiko.");
                }
            }
        }
        
        //Επιλογή ανελκυστήρα
        AssignmentResult result = requestElevatorFromApi(originFloor, destinationFloor, priority);

        if (result.isFallback) {
            System.out.println("\n Prosoxh! To API den apanthse. Egine EFEDRIKH ANATHESH anelkusthra!");
        } else {
            System.out.println("\n To aithma elegxthke epityxws!");
        }

        //Εμφάνιση Αποτελέσματος
        System.out.println("ID ergazomenou: " + (employeeId.isEmpty() ? "DEN DOTHKE" : employeeId));
        System.out.println("Diadromh: Orofos " + originFloor + "-> Orofos " + destinationFloor);
        System.out.println("Proteraiothta: " + priority);
        System.out.println("Anelkusthras: " + result.elevatorId + (result.isFallback ? " (Efadrikh Anathesh)" : ""));

        switch (priority) {
            case 1:
                System.out.println("Tupos Aithmatos: Emergency");
                break;
            case 2:
                System.out.println("Tupos Aithmatos: Meeting");
                System.out.println("Kwdikos Synanthshs: " + meetingId);
                break;
            case 3:
                System.out.println("Tupos Aithmatos: Normal");
                break;
        }

        if (restrictedFloor) {
            System.out.println("Prosoxh: To aithma periexe orofo me periorismenh prosbash.");
        }

        System.out.println("Sas euxaristoume!");
    }

    
    private static int readPriority() {
        while (true) {
            System.out.println("\n Proteraiothta:");
            System.out.println("1. Emergency (Ektakth anagkh)");
            System.out.println("2. Meeting (Synanthsh)");
            System.out.println("3. Normal (Kanonikh xrhsh)");

            System.out.print("Parakalw epilexte proteraiothta (1-3): ");

            String input = scanner.nextLine().trim();

            if (input.isEmpty()) {
                return 3;
            }

            try{
                int priority = Integer.parseInt(input);
                if (priority >= 1 && priority <= 3) {
                    return priority;
                }

                System.out.println("Parakalw epilexte proteraiothta metaksy 1 kai 3.");
            } catch (NumberFormatException e) {
                System.out.println("Mh egkurh eisodos! Parakalw dwste akeraio ari8mo.");
            }
        }
    }

    /*
    AI-Tool: ChatGpt
     AI-Model: gpt-4o
     AI-Task: Implementation of CLI user Interface, ride requests, and floor input validation
     AI-Prompt-1: Πως να υλοποιήσω τη μέθοδο readFloor με έλεγχο ορίων και try-catsh σε java
     AI-Tokens: ~600
     AI-Role: Developer Assistant
    */
   
    
   
    public static int readFloor(String prompt) {
        while (true) {
            System.out.print(prompt);
            String input = scanner.nextLine().trim();

            

            try {
                int floor = Integer.parseInt(input);
                if (floor >= MIN_FLOOR && floor <= MAX_FLOOR) {
                    return floor;
                }
                System.out.println("Parakalw epilexte orofos metaksy " + MIN_FLOOR + " kai " + MAX_FLOOR + ".");
                //System.out.println("Parakalw epilexte orofos metaksy " + minFloor + " kai " + maxFloor + ".");
            } catch (NumberFormatException e) {
                System.out.println("Mh egkurh eisodos! Parakalw dwste akeraio ari8mo.");
            }
       }
    }

}

