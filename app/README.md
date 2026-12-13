#  Φάκελος app (Η Βιτρίνα)
Εδώ φτιάχνουμε την εικόνα του συστήματος, δηλαδή αυτό που βλέπει και αγγίζει ο χρήστης:
- Σχεδιασμός της οθόνης.
- Φτιάχνουμε τα κουμπιά όπου ο υπάλληλος θα πατάει τον όροφο που θέλει να πάει.
- Φτιάχνουμε την οθόνη του διαχειριστή που θα βλέπει πού βρίσκεται το κάθε ασανσέρ εκείνη τη στιγμή.

## Πώς ανοίγει η οθόνη
1. Φτιάχνουμε ένα έργο Expo με `npx create-expo-app elevate-app --template blank-typescript` και μέσα στο `elevate-app` τρέχουμε `npx expo install react-dom react-native-web @expo/metro-runtime`.
2. Βάζουμε τα αρχεία `.tsx` του φακέλου μέσα στο `elevate-app` και στο `App.tsx` γράφουμε `<AdminDashboard role="ADMIN" />` (ή `<EmployeeScreen />`).
3. Με `npx expo start --web` η οθόνη ανοίγει στον browser (`http://localhost:8081`), ενώ με `npx expo start` ανοίγει στο κινητό από το Expo Go.
