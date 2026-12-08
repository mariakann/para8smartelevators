import React, { useState } from "react";
import { Pressable, ScrollView, StyleSheet, Text, View } from "react-native";

// Admin screen: the floor map and a card for every elevator, with fixed data.
// TODO: read the elevators from getElevators() of DatabaseRepository through the api

// the statuses EmergencyRestController uses: EMERGENCY after an alarm, IDLE after the reset
type ElevatorStatus = "IDLE" | "EMERGENCY";

// fields of the Elevator class in db, express is false unless setExpress(true)
interface Elevator {
    id: string;
    capacity: number;
    currentFloor: number;
    status: ElevatorStatus;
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

// example data until the api is ready: A at 0, B at 4, C at 9, as in MvpDemo and EmergencyModal
// C is the express elevator, as in DispatchAlgorithmTest
const startElevators: Elevator[] = [
    { id: "A", capacity: 8, currentFloor: 0, status: "IDLE", express: false },
    { id: "B", capacity: 8, currentFloor: 4, status: "IDLE", express: false },
    { id: "C", capacity: 8, currentFloor: 9, status: "IDLE", express: true },
];

// like triggerEmergency(): no elevator stays IDLE
export function afterAlarm(list: Elevator[]): Elevator[] {
    return list.map((elevator) => ({ ...elevator, status: "EMERGENCY" }));
}

// like resetSystem(): every elevator is IDLE again
export function afterReset(list: Elevator[]): Elevator[] {
    return list.map((elevator) => ({ ...elevator, status: "IDLE" }));
}

const rowHeight = 22;

export default function AdminDashboard({ role }: { role: string }) {
    const [elevators, setElevators] = useState(startElevators);
    const alarm = elevators.some((elevator) => elevator.status !== "IDLE");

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

            <Text style={styles.heading}>Χάρτης Ορόφων (δεδομένα παραδείγματος)</Text>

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
                        <Text style={elevator.status === "IDLE" ? styles.statusText : styles.statusAlarm}>
                            {statusLabel(elevator.status)}
                        </Text>
                        <Text style={styles.statusCode}> ({elevator.status})</Text>
                    </Text>
                </View>
            ))}

            <Text style={styles.heading}>Δοκιμή συναγερμού</Text>
            <Text style={styles.note}>
                Μέχρι να συνδεθεί το api, οι καταστάσεις αλλάζουν εδώ όπως στο EmergencyRestController.
            </Text>
            {alarm ? (
                <Pressable style={styles.resetButton} onPress={() => setElevators(afterReset(elevators))}>
                    <Text style={styles.buttonText}>Επαναφορά συστήματος</Text>
                </Pressable>
            ) : (
                <Pressable style={styles.alarmButton} onPress={() => setElevators(afterAlarm(elevators))}>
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
            <View style={[styles.car, elevator.status !== "IDLE" && styles.carAlarm]}>
                <Text style={styles.carText}>{elevator.id}</Text>
            </View>
        </View>
    );
}

function statusLabel(status: ElevatorStatus): string {
    if (status === "EMERGENCY") {
        return "Έκτακτη ανάγκη";
    }
    return "Σε αναμονή";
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
