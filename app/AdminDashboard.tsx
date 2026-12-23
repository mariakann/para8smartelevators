import React, { useEffect, useState } from "react";
import { Pressable, ScrollView, StyleSheet, Text, View } from "react-native";

// Admin screen: the floor map and a card for every elevator, read from the api.
// If the api does not answer, the screen keeps the data it had and says so.

// RestApiServer, the same server EmployeeScreen calls
const API_URL = "http://localhost:8080/api";
const ELEVATORS_PATH = "/elevators";
const ALARM_PATH = "/emergency/alarm";
const RESET_PATH = "/emergency/reset";
const TIMEOUT_MS = 3000;

// fields of the Elevator class in db, express is false unless setExpress(true)
// status is IDLE, EMERGENCY after an alarm, or another text such as MOVING
interface Elevator {
    id: string;
    capacity: number;
    currentFloor: number;
    status: string;
    express: boolean;
}

// same floors as the floors table, 0 is the ground floor
const minFloor = 0;
const maxFloor = 9;

// from this floor and up is_restricted is true in the floors table
const firstRestrictedFloor = 7;

// the map shows the top floor first
const floors = Array.from({ length: maxFloor - minFloor + 1 }, (_, index) => ({
    id: index,
    name: index === 0 ? "Ισόγειο" : `Όροφος ${index}`,
    isRestricted: index >= firstRestrictedFloor,
})).reverse();

// fixed data, shown until the api answers: A at 0, B at 4, C at 9, as in MvpDemo and EmergencyModal
// C is the express elevator, as in DispatchAlgorithmTest
const startElevators: Elevator[] = [
    { id: "A", capacity: 8, currentFloor: 0, status: "IDLE", express: false },
    { id: "B", capacity: 8, currentFloor: 4, status: "IDLE", express: false },
    { id: "C", capacity: 8, currentFloor: 9, status: "IDLE", express: true },
];

// fixed line, the api has no events yet: the MEET9 call of the demo
const meetingEvent = "Meeting στον όροφο 9, κωδικός δεκτός, καμπίνα C";

// like triggerEmergency(): no elevator stays IDLE
export function afterAlarm(list: Elevator[]): Elevator[] {
    return list.map((elevator) => ({ ...elevator, status: "EMERGENCY" }));
}

// like resetSystem(): every elevator is IDLE again
export function afterReset(list: Elevator[]): Elevator[] {
    return list.map((elevator) => ({ ...elevator, status: "IDLE" }));
}

// returns the text of the answer, a server that takes too long counts as no answer
async function callApi(method: "GET" | "POST", path: string): Promise<string> {
    const controller = new AbortController();
    const timer = setTimeout(() => controller.abort(), TIMEOUT_MS);

    try {
        const response = await fetch(API_URL + path, { method, signal: controller.signal });
        if (!response.ok) {
            throw new Error(`${method} ${path} returned ${response.status}`);
        }
        return await response.text();
    } finally {
        clearTimeout(timer);
    }
}

function isElevator(item: any): item is Elevator {
    return (
        typeof item?.id === "string" &&
        Number.isInteger(item.currentFloor) &&
        typeof item.status === "string"
    );
}

async function fetchFleetStatus(): Promise<Elevator[]> {
    const list = JSON.parse(await callApi("GET", ELEVATORS_PATH));

    if (!Array.isArray(list) || list.length === 0 || !list.every(isElevator)) {
        throw new Error("The api did not return a list of elevators");
    }
    return list;
}

const rowHeight = 22;

export default function AdminDashboard({ role }: { role: string }) {
    const [elevators, setElevators] = useState(startElevators);
    // fromApi: the elevators on the screen came from the api at least once
    const [fromApi, setFromApi] = useState(false);
    const [apiAnswers, setApiAnswers] = useState(false);
    const [busy, setBusy] = useState(true);
    const [commandNote, setCommandNote] = useState("");
    const alarm = elevators.some((elevator) => elevator.status === "EMERGENCY");

    useEffect(() => {
        if (role === "ADMIN") {
            refresh();
        }
    }, [role]);

    // returns false when the api does not answer, the elevators stay as they were
    async function loadElevators(): Promise<boolean> {
        try {
            setElevators(await fetchFleetStatus());
            setFromApi(true);
            setApiAnswers(true);
            return true;
        } catch {
            setApiAnswers(false);
            return false;
        }
    }

    async function refresh() {
        setBusy(true);
        if (await loadElevators()) {
            setCommandNote("");
        }
        setBusy(false);
    }

    // sends the command and reads the elevators again, without the api only the screen changes
    async function sendCommand(path: string, localChange: (list: Elevator[]) => Elevator[]) {
        setBusy(true);
        setCommandNote("");
        let sent = true;
        try {
            await callApi("POST", path);
        } catch {
            sent = false;
        }

        const loaded = await loadElevators();
        if (!loaded) {
            setElevators(localChange);
        }

        if (sent) {
            setCommandNote("Το API δέχτηκε την εντολή.");
        } else if (loaded) {
            setCommandNote("Το API δεν επιβεβαίωσε την εντολή.");
        } else {
            setCommandNote("Το API δεν απάντησε. Η αλλαγή έγινε μόνο στην οθόνη.");
        }
        setBusy(false);
    }

    const onEmergencyTrigger = () => sendCommand(ALARM_PATH, afterAlarm);
    const onSystemReset = () => sendCommand(RESET_PATH, afterReset);

    if (role !== "ADMIN") {
        return (
            <View style={styles.container}>
                <Text style={styles.title}>ELEVATE</Text>
                <Text style={styles.subtitle}>Η οθόνη είναι μόνο για τον διαχειριστή.</Text>
            </View>
        );
    }

    return (
        <ScrollView contentContainerStyle={styles.container}>
            <Text style={styles.title}>ELEVATE</Text>
            <Text style={styles.subtitle}>
                Admin Screen ({minFloor}-{maxFloor} Όροφοι / {elevators.length} Ανελκυστήρες)
            </Text>

            {alarm && (
                <View style={styles.alarmBanner}>
                    <Text style={styles.alarmTitle}>Συναγερμός</Text>
                    <Text style={styles.alarmText}>Κανένας ανελκυστήρας δεν είναι διαθέσιμος.</Text>
                </View>
            )}

            <Text style={styles.heading}>Χάρτης Ορόφων</Text>
            <Text style={[styles.note, !busy && !apiAnswers && styles.noteWarning]}>
                {sourceText(busy, apiAnswers, fromApi)}
            </Text>

            <View style={styles.card}>
                <View style={styles.row}>
                    <Text style={[styles.floorColumn, styles.headerText]}>Όροφος</Text>
                    {elevators.map((elevator) => (
                        <Text key={elevator.id} style={[styles.cell, styles.headerText]}>
                            {elevator.id}
                        </Text>
                    ))}
                </View>

                {floors.map((floor) => (
                    <View key={floor.id} style={[styles.row, floor.id % 2 === 0 && styles.evenRow]}>
                        <View style={styles.floorColumn}>
                            <Text style={styles.floorNumber}>{floor.id}</Text>
                            <Text
                                style={[styles.floorName, floor.isRestricted && styles.restricted]}
                                numberOfLines={1}
                            >
                                {floor.name}
                            </Text>
                        </View>
                        {elevators.map((elevator) => (
                            <MapCell key={elevator.id} elevator={elevator} floor={floor.id} />
                        ))}
                    </View>
                ))}
            </View>

            <Text style={styles.heading}>Ανελκυστήρες</Text>
            {elevators.map((elevator) => (
                <View key={elevator.id} style={styles.card}>
                    <View style={styles.titleRow}>
                        <Text style={styles.cardTitle}>Ανελκυστήρας {elevator.id}</Text>
                        {elevator.express && (
                            <View style={styles.expressBadge}>
                                <Text style={styles.expressText}>Express</Text>
                            </View>
                        )}
                    </View>
                    <Text style={styles.text}>Τρέχων Όροφος: {elevator.currentFloor}</Text>
                    <Text style={styles.text}>
                        Κατάσταση:{" "}
                        <Text style={elevator.status === "EMERGENCY" ? styles.statusAlarm : styles.statusText}>
                            {statusLabel(elevator.status)}
                        </Text>
                        <Text style={styles.statusCode}> ({elevator.status})</Text>
                    </Text>
                </View>
            ))}

            <Pressable style={styles.refreshButton} onPress={refresh} disabled={busy}>
                <Text style={styles.buttonText}>Ανανέωση</Text>
            </Pressable>

            <Text style={styles.heading}>Συμβάντα (δεδομένα παραδείγματος)</Text>
            <View style={styles.card}>
                <Text style={styles.text}>{meetingEvent}</Text>
            </View>

            <Text style={styles.heading}>Έκτακτη ανάγκη</Text>
            {commandNote !== "" && <Text style={styles.note}>{commandNote}</Text>}
            {alarm ? (
                <Pressable style={styles.resetButton} onPress={onSystemReset} disabled={busy}>
                    <Text style={styles.buttonText}>Επαναφορά συστήματος</Text>
                </Pressable>
            ) : (
                <Pressable style={styles.alarmButton} onPress={onEmergencyTrigger} disabled={busy}>
                    <Text style={styles.buttonText}>Συναγερμός</Text>
                </Pressable>
            )}
        </ScrollView>
    );
}

function MapCell({ elevator, floor }: { elevator: Elevator; floor: number }) {
    if (elevator.currentFloor !== floor) {
        return <View style={styles.cell} />;
    }

    return (
        <View style={styles.cell}>
            <View style={[styles.car, elevator.status === "EMERGENCY" && styles.carAlarm]}>
                <Text style={styles.carText}>{elevator.id}</Text>
            </View>
        </View>
    );
}

function statusLabel(status: string): string {
    if (status === "EMERGENCY") {
        return "Έκτακτη ανάγκη";
    }
    if (status === "MOVING") {
        return "Σε κίνηση";
    }
    return status === "IDLE" ? "Σε αναμονή" : "Μη διαθέσιμος";
}

// tells the admin where the elevators on the screen come from
function sourceText(busy: boolean, apiAnswers: boolean, fromApi: boolean): string {
    if (busy) {
        return "Γίνεται σύνδεση με το API...";
    }
    if (apiAnswers) {
        return "Τα δεδομένα έρχονται από το API.";
    }
    return fromApi
        ? "Το API δεν απάντησε. Τα δεδομένα μπορεί να μην ισχύουν πια."
        : "Το API δεν απάντησε. Η οθόνη δείχνει σταθερά δεδομένα.";
}

const styles = StyleSheet.create({
    container: {
        padding: 20,
        paddingTop: 50,
        backgroundColor: "#121212",
        flexGrow: 1,
    },
    title: {
        fontSize: 32,
        fontWeight: "bold",
        textAlign: "center",
        color: "#2387b9",
        letterSpacing: 1,
    },
    subtitle: {
        fontSize: 14,
        textAlign: "center",
        marginBottom: 25,
        color: "#94a3b8",
    },
    heading: {
        fontSize: 20,
        fontWeight: "bold",
        marginTop: 25,
        marginBottom: 12,
        color: "#2996c4",
    },
    card: {
        backgroundColor: "#1e1e1e",
        padding: 16,
        borderRadius: 10,
        marginBottom: 12,
        borderWidth: 1,
        borderColor: "#2c2c2c",
    },
    titleRow: {
        flexDirection: "row",
        alignItems: "center",
        marginBottom: 6,
    },
    cardTitle: {
        fontSize: 16,
        fontWeight: "bold",
        color: "#ffffff",
    },
    expressBadge: {
        marginLeft: 8,
        paddingHorizontal: 8,
        paddingVertical: 2,
        borderRadius: 10,
        backgroundColor: "#0c4a6e",
    },
    expressText: {
        fontSize: 12,
        fontWeight: "bold",
        color: "#7dd3fc",
    },
    text: {
        fontSize: 15,
        color: "#cbd5e0",
        lineHeight: 24,
    },
    statusText: {
        color: "#38bdf8",
        fontStyle: "italic",
    },
    statusAlarm: {
        color: "#f87171",
        fontWeight: "bold",
    },
    statusCode: {
        fontSize: 12,
        color: "#94a3b8",
    },
    alarmBanner: {
        backgroundColor: "#991b1b",
        padding: 16,
        borderRadius: 10,
        marginBottom: 4,
    },
    alarmTitle: {
        fontSize: 18,
        fontWeight: "bold",
        color: "#ffffff",
    },
    alarmText: {
        fontSize: 15,
        color: "#fee2e2",
        marginTop: 4,
    },
    note: {
        fontSize: 14,
        color: "#94a3b8",
        marginBottom: 12,
    },
    noteWarning: {
        color: "#fbbf24",
    },
    refreshButton: {
        backgroundColor: "#0c4a6e",
        padding: 14,
        borderRadius: 8,
        alignItems: "center",
    },
    alarmButton: {
        backgroundColor: "#991b1b",
        padding: 14,
        borderRadius: 8,
        alignItems: "center",
        marginBottom: 40,
    },
    resetButton: {
        backgroundColor: "#166534",
        padding: 14,
        borderRadius: 8,
        alignItems: "center",
        marginBottom: 40,
    },
    buttonText: {
        color: "#ffffff",
        fontSize: 16,
        fontWeight: "bold",
    },
    row: {
        flexDirection: "row",
        alignItems: "center",
        height: rowHeight,
    },
    evenRow: {
        backgroundColor: "#2c2c2c",
    },
    headerText: {
        fontSize: 12,
        fontWeight: "bold",
        color: "#94a3b8",
    },
    floorColumn: {
        flex: 1,
        flexDirection: "row",
        alignItems: "center",
    },
    floorNumber: {
        width: 24,
        textAlign: "right",
        marginRight: 6,
        fontWeight: "bold",
        color: "#ffffff",
    },
    floorName: {
        flex: 1,
        fontSize: 12,
        color: "#cbd5e1",
    },
    restricted: {
        color: "rgb(225, 207, 204)",
        fontWeight: "bold",
    },
    cell: {
        width: 38,
        height: rowHeight,
        alignItems: "center",
        justifyContent: "center",
        textAlign: "center",
        borderLeftWidth: 1,
        borderLeftColor: "#2c2c2c",
    },
    car: {
        width: 32,
        height: rowHeight - 4,
        borderRadius: 4,
        alignItems: "center",
        justifyContent: "center",
        backgroundColor: "#2563eb",
    },
    carAlarm: {
        backgroundColor: "#991b1b",
    },
    carText: {
        color: "#ffffff",
        fontSize: 11,
        fontWeight: "bold",
    },
});
