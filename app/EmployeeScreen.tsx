import React, { useState } from "react";
import {
    View,
    Text,
    TextInput,
    TouchableOpacity,
    StyleSheet,
    ScrollView,
    Alert,
} from "react-native";

const MIN_FLOOR = 0;
const MAX_FLOOR = 9;
const TOTAL_ELEVATORS = 3;

const ELEVATOR_IDS = ["A", "B", "C"];
const ELEVATOR_FLOORS = [0, 4, 9];

const API_URL = "http://localhost:8080/api/ride-requests";


export default function EmployeeScreen() {
    
    /*
    AI-Tool: ChatGpt
     AI-Model: gpt-4o
     AI-Task: State definition and array mapping for floors in EmployeeScreen
     AI-Prompt-1: Πώς να ορίσω τα states και τα array.from για τους ορόφους
     AI-Tokens: ~400
     AI-Role: Developer Assistant
    */
    
    const [floors] = useState(
        Array.from({ length: MAX_FLOOR - MIN_FLOOR + 1 }, (_, index) => ({
            id: index,
            name: index === 0 ? "ΙΣΟΓΕΙΟ (Ground)" : `ΟΡΟΦΟΣ ${index}`,
            isRestricted: index >= 7 && index <= 9, // Όροφοι 7, 8, 9 είναι περιορισμένοι
        }))
    );
    
    const [elevators] = useState(
        Array.from({ length: TOTAL_ELEVATORS }, (_, index) => ({
            id: ELEVATOR_IDS[index],
            capacity: 8,
            currentFloor: ELEVATOR_FLOORS[index],
            status: "idle",
        }))
    );
    
    const [employeeId, setEmployeeId] = useState("");
    const [password, setPassword] = useState("");
    const [originFloor, setOriginFloor] = useState(null);
    const [destinationFloor, setDestinationFloor] = useState(null);
    const [priority, setPriority] = useState("3");
    const [meetingCode, setMeetingCode] = useState("");
    const [loading, setLoading] = useState(false);

    const isRestrictedFloor = (floor) => {
        return floor >= 7 && floor <= 9;
    };


    const chooseElevator = (origin) => {
        let bestId = ELEVATOR_IDS[0];
        let minDistance = Math.abs(ELEVATOR_FLOORS[0] - origin);

        for (let i = 1; i < TOTAL_ELEVATORS; i++) {
            const distance = Math.abs(ELEVATOR_FLOORS[i] - origin);
            if (distance < minDistance) {
                minDistance = distance;
                bestId = ELEVATOR_IDS[i];
            }
        }
        return bestId;
    };


    const calculateFallbackWait = (origin, elevatorId) => {
        const idx = ELEVATOR_IDS.indexOf(elevatorId);
        if (idx === -1) return 0;
        return Math.abs(ELEVATOR_FLOORS[idx] - origin) * 2;
    };


     /*
     AI-Tool: Gemini
     AI-Model: Gemini
     AI-Task: Update EmployeeScreen to send meetingCode to API, display result.elevatorId and estimatedWaitSeconds, and show fallback assignment message
     AI-Prompt-1: Ενημέρωση EmployeeScreen ώστε να στέλνει meetingCode στο API, να εμφανίζει result.elevatorId και estimatedWaitSeconds και μήνυμα εφεδρικής ανάθεσης όταν το API δεν απαντά
     AI-Tokens: ~800
     AI-Role: Developer Assistant
     */


    const requestElevatorFromApi = async (origin, destination, priorityLevel, code) => {
        try {
            const response = await fetch(API_URL, {
                method: "POST",
                headers: {
                    "Content-Type": "application/json; charset=UTF-8",
                },
                body: JSON.stringify({
                    origin,
                    destination,
                    priority: priorityLevel,
                    meetingCode: code,
                })
            });

            if (response.ok) {
                const data = await response.json();
                if (
                    data &&
                    typeof data.elevatorId === "string" &&
                    data.elevatorId.trim() !== ""
                ) {
                    const waitSeconds =
                        typeof data.estimatedWaitSeconds === "number"
                            ? data.estimatedWaitSeconds
                            : calculateFallbackWait(origin, data.elevatorId.trim());

                    return {
                        elevatorId: data.elevatorId.trim(),
                        estimatedWaitSeconds: waitSeconds,
                        isFallback: false,
                    };
                }
            }
        } catch {
            const fallbackId = chooseElevator(origin);
            return {
                elevatorId: fallbackId,
                estimatedWaitSeconds: calculateFallbackWait(origin, fallbackId),
                isFallback: true,
            };
        }

        const fallbackId = chooseElevator(origin);
        return {
            elevatorId: fallbackId,
            estimatedWaitSeconds: calculateFallbackWait(origin, fallbackId),
            isFallback: true,
        };
    };
    
    const handleSubmitting = async () => {

        const employee = employeeId.trim();
        const meeting = meetingCode.trim();
        password.trim();
        
        if (originFloor === null || destinationFloor === null || priority === "") {
            Alert.alert("Παρακαλώ συμπληρώστε τους ορόφους και την προτεραιότητα!");
            return;
        }
        
        
        if (originFloor === destinationFloor) {
            Alert.alert("Η διαδρομή ΔΕΝ είναι έγκυρη.", `\n\n Ο όροφος αφετηρίας πρέπει να διαφέρει από τον όροφο προορισμού.`);
            return;
        }

        if (!["1", "2", "3"].includes(priority.trim())) {
            Alert.alert("Η προτεραιότητα ΔΕΝ είναι έγκυρη.", "\n\n Επιλέξτε 1 για Emergency, 2 για Meeting ή 3 για Normal.");
            return;
        }

        const priorityLevel = Number(priority.trim());
        const restrictedFloor = isRestrictedFloor(originFloor) || isRestrictedFloor(destinationFloor);
        const employeeRestricted = priorityLevel !== 2 || restrictedFloor;

        if (employeeRestricted && employee === "") {
            Alert.alert("Υποχρεωτικό ID Εργαζομένου", restrictedFloor ? "Η διαδρομή περιλαμβάνει περιορισμένο όροφο. Παρακαλώ εισάγετε το ID Εργαζομένου." : "Για αίτημα Emergency και Normal απαιτείται ID Εργαζομένου.");
            return;
        }

        if (priorityLevel === 2 && meeting === "") {
            Alert.alert("Υποχρεωτικός Κωδικός Meeting", "Για αίτημα Meeting συμπληρώστε τον Κωδικό Meeting.");
            return;
        }

        setLoading(true);

        try {

            const result = await requestElevatorFromApi(originFloor, destinationFloor, priorityLevel, meeting);
            const requestType = priorityLevel === 1 ? "Emergency" : priorityLevel === 2 ? "Meeting" : "Normal";
            const alertTitle = result.isFallback ? "Εφεδρική Ανάθεση Ανελκυστήρα" : "Το αίτημα υποβλήθηκε επιτυχώς!"


            let resultMessage = result.isFallback ? "Προσοχή! Το API δεν απάντησε. Έγινε ΕΦΕΔΡΙΚΗ ΑΝΑΘΕΣΗ ανελκυστήρα!\n\n" : "";
            
            resultMessage +=
                              `Διαδρομή: Όροφος ${originFloor} -> Όροφος ${destinationFloor}\n` +
                              `Τύπος Αιτήματος: ${requestType}\n` +
                              `Προτεραιότητα: ${priorityLevel}\n` +
                              `Ανελκυστήρας: ${result.elevatorId}\n` +
                              `Εκτίμηση αναμονής: ${result.estimatedWaitSeconds} seconds`;

            if (employee !== "") {
                resultMessage += `\nID Εργαζομένου: ${employee}`;
            }

            if (priorityLevel === 2) {
             resultMessage += `\nΚωδικός Meeting: ${meeting}`;
            }


            if (restrictedFloor) {
                resultMessage += `\nΠΡΟΣΟΧΗ: Η διαδρομή περιλαμβάνει όροφο περιορισμένης πρόσβασης!`;
            }

            Alert.alert(alertTitle, resultMessage);

            setEmployeeId("");
            setPassword("");
            setOriginFloor(null);
            setDestinationFloor(null);
            setPriority("3");
            setMeetingCode("");
           

        } finally {
            setLoading(false);
        }

    };

        
    
    
    
     /*
     AI-Tool: ChatGpt / VS Code Corilot
     AI-Model: gpt-4o
     AI-Task: Creation and formatting of ScrollingView with floor
     AI-Prompt-1: Δημιούργησε ένα ScrollView σε React Native για την εμφάνιση ορόφων
     AI-Tokens: ~500
     AI-Role: Developer Assistant
     */

    
    return (
    <ScrollView contentContainerStyle={styles.container}>
        <Text style={styles.title}>ELEVATE</Text>
        <Text style={styles.subtitle}>Employee Screen (0-9 Όροφοι / 3 Ανελκυστήρες)</Text>
        <Text style={styles.heading}>Διαθέσιμοι Όροφοι</Text>
        {floors.map((floor) => (
            <View key={floor.id} style={styles.card}>
                <Text style={styles.cardTitle}>{floor.name} (ID: {floor.id})</Text>
                <Text style={styles.text}>
                Πρόσβαση:{" "}
                    <Text style={floor.isRestricted ? styles.restricted : styles.normal}>
                        {floor.isRestricted ? "Περιορισμένη" : "Κανονική"}
                        </Text>
                        </Text>
                        </View>
                    ))} 
                    
                    <Text style={styles.heading}>Ανελκυστήρες (A, B, C)</Text>
                    {elevators.map((elevator) => (
                        <View key={elevator.id} style={styles.card}>
                            <Text style={styles.cardTitle}>Ανελκυστήρας {elevator.id}</Text>
                            <Text style={styles.text}>Χωρητικότητα: {elevator.capacity} άτομα</Text>
                            <Text style={styles.text}>Τρέχων Όροφος: {elevator.currentFloor}</Text>
                            <Text style={styles.text}>
                                Κατάσταση:{" "}
                                <Text style={styles.statusText}>{elevator.status}</Text>
                                </Text>
                            </View>
                        ))} 
                        
                        <Text style={styles.heading}>Νέο Αίτημα Μετακίνησης</Text>


                        <Text style={styles.label}>Επίπεδο Προτεραιότητας</Text>
                        <Text style={styles.text}>1 = Emergency | 2 = Meeting | 3 = Normal</Text>
                        <TextInput
                        style={styles.input}
                        value={priority}
                        onChangeText={setPriority}
                        keyboardType="numeric"
                        maxLength={1}
                        placeholder="1, 2 ή 3"
                        placeholderTextColor="#666"
                        />

                         {/*
                        AI-Tool: ChatGpt
                        AI-Model: GPT-4o
                        AI-Task: Implement origin floor button grid in EmployeeScreen
                        AI-Prompt-1: "Δημιούργησε ένα grid με κουμπιά για την επιλογή ορόφων αφετηρίας (0-9) σε React Native."
                        AI-Tokens: ~410
                        AI-Role: Developer
                        */}

                        {/* ΚΟΥΜΠΙΑ ΟΡΟΦΩΝ ΑΦΕΤΗΡΙΑΣ (0-9)*/}
                        <Text style={styles.label}>Όροφος Αφετηρίας (0-9)</Text>
                        <View style={styles.floorGrid}>
                            {Array.from({ length: MAX_FLOOR - MIN_FLOOR + 1 }, (_, i) => MIN_FLOOR + i).map((floor) => (
                                <TouchableOpacity
                                    key={`origin-${floor}`}
                                    style={[
                                        styles.floorButton,
                                        originFloor === floor && styles.selectedFloorButton,
                                    ]}
                                    onPress={() => setOriginFloor(floor)}
                                    >
                                    <Text
                                        style={[
                                            styles.floorButtonText,
                                            originFloor === floor && styles.selectedFloorButtonText,
                                        ]}
                                        >
                                        {floor}
                                    </Text>
                                </TouchableOpacity>
                            ))}
                        </View>
                        
                        {/* ΚΟΥΜΠΙΑ ΟΡΟΦΩΝ ΠΡΟΟΡΙΣΜΟΥ (0-9)*/}
                        <Text style={styles.label}>Όροφος Προορισμού (0-9)</Text>
                        <View style={styles.floorGrid}>
                            {Array.from({ length: MAX_FLOOR - MIN_FLOOR + 1 }, (_, i) => MIN_FLOOR + i).map((floor) => (
                                <TouchableOpacity
                                    key={`destination-${floor}`}
                                    style={[
                                        styles.floorButton,
                                        destinationFloor === floor && styles.selectedFloorButton,
                                    ]}
                                    onPress={() => setDestinationFloor(floor)}
                                    >
                                    <Text
                                        style={[
                                            styles.floorButtonText,
                                            destinationFloor === floor && styles.selectedFloorButtonText,
                                        ]}
                                        >
                                        {floor}
                                    </Text>
                                </TouchableOpacity>
                            ))}
                        </View>

                        {priority.trim() === "2" && (
                            <>
                            <Text style={styles.label}>Κωδικός Meeting (Υποχρεωτικό)
                            </Text>
                            <TextInput
                            style={styles.input}
                            value={meetingCode}
                            onChangeText={setMeetingCode}
                            placeholder="πχ CODE-123"
                            placeholderTextColor="#666"
                            
                            />
                            </>
                        )}

                        <Text style={styles.label}>Password (Προαιρετικό)</Text>
                        <TextInput
                        style={styles.input}
                        value={password}
                        onChangeText={setPassword}
                        placeholder="Κωδικός Χρήστη"
                        placeholderTextColor="#666"
                        autoCapitalize="none"
                        />

                        <Text style={styles.label}>ID Εργαζομένου</Text>
                        <TextInput 
                        style={styles.input}
                        value={employeeId}
                        onChangeText={setEmployeeId}
                        keyboardType="numeric"
                        placeholder="πχ 101"
                        placeholderTextColor="#666"
                        />
                        
                        <Text style={styles.label}>
                        Υποχρεωτικό για Emergency και Normal διαδρομές, καθώς και για διαδρομές που περιλαμβάνουν όροφο περιορισμένης πρόσβασης. Προαιρετικό για άλλους τύπους αιτημάτων.
                        </Text>

                
                        <TouchableOpacity style={[styles.button, loading && { opacity: 0.7 }]}
                        onPress={handleSubmitting}
                        disabled={loading}
                        >
                            <Text style={styles.buttonText}>{"Υποβολή Αιτήματος"}</Text>
                        </TouchableOpacity>
                        </ScrollView>
    );
}

                        const styles = StyleSheet.create({
                            container: {
                                padding: 20,
                                paddingTop: 50,
                                backgroundColor: "#121212",
                                flexGrow: 1,
                            },
                            title: {
                                fontSize: 39,
                                fontWeight: "bold",
                                textAlign: "center",
                                color: "#1f82ac",
                                marginTop: 1,
                            },
                            subtitle: {
                                fontSize: 14,
                                textAlign: "center",
                                marginBottom: 25,
                                color: "#94a3b8",
                            },
                            heading: {
                                fontSize: 18,
                                fontWeight: "bold",
                                marginTop: 25,
                                marginBottom: 12,
                                color: "#1f82ac",
                            },
                            card: {
                                backgroundColor: "#1e1e1e",
                                padding: 16,
                                borderRadius: 10,
                                marginBottom: 12,
                                borderWidth: 1,
                                borderColor: "#334155",  
                            },
                            cardTitle: {
                                fontSize: 16,
                                fontWeight: "bold",
                                marginBottom: 6,
                                color: "#ffffff",
                            },
                            text: { 
                                fontSize: 15,
                                color: "#cbd5e0",
                                marginTop: 0,
                                lineHeight: 24,
                            },
                            restricted: {
                                color: "#cf6868",
                                fontWeight: "bold",
                            },
                            normal: {
                                color: "#88a0bb",
                                fontWeight: "bold",
                            },
                            statusText: {
                                color: "#38bdf8",
                                fontStyle: "italic",
                            },
                            label: {
                                fontSize: 16,
                                fontWeight: "bold",
                                marginTop: 14,
                                marginBottom: 6,
                                color: "#94a3b8",
                            },
                            helperText: {
                                fontSize: 16,
                                color: "#666",
                                marginBottom: 10,
                            },
                            input: {
                                backgroundColor: "#1e1e1e",
                                borderColor: "#334155",
                                borderWidth: 1,
                                padding: 10,
                                marginBottom: 20,
                                borderRadius: 5,
                                fontSize: 16,
                                color: "#666",
                            },
                            floorGrid: {
                                flexDirection: "row",
                                flexWrap: "wrap",
                                gap: 10,
                                marginBottom: 10,
                            },
                            floorButton: {
                                width: "18%",
                                paddingVertical: 10,
                                backgroundColor: "#e0e0e0",
                                borderRadius: 5,
                                borderWidth: 1,
                                borderColor: "#334155",
                                alignItems: "center",
                                marginBottom: 10,
                            },
                            selectedFloorButton: {
                                backgroundColor: "#2387b9",
                                borderColor: "#1a5d7a",
                            },
                            button: {
                                backgroundColor: "#1f82ac",
                                padding: 16,
                                borderRadius: 8,
                                alignItems: "center",
                                marginTop: 30,
                                marginBottom: 40,
                                shadowColor: "#1f82ac",
                                shadowOpacity: 0.4,
                                shadowRadius: 8,
                                elevation: 4,
                            },
                            buttonText: {
                                color: "#e6dcdc",
                                fontSize: 16,
                                fontWeight: "bold",
                            },
                        });