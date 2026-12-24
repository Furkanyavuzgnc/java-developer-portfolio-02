// 073-TriageDesk.java
// Author: Furkan Yavuz Genç
// Description: Manages the waiting room. The most urgent patient is always
// next, but long waiting times are also respected.

package triage;

import heap.BinaryHeap;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TriageDesk {

    // Life-threatening cases always come first. All others are sorted by their
    // deadline, so nobody waits forever because of new, more urgent patients.
    private static final Comparator<Patient> ORDER = Comparator
            .comparing((Patient patient) -> patient.severity() != Severity.IMMEDIATE)
            .thenComparingInt(Patient::deadline)
            .thenComparingInt(Patient::ticket);

    private final BinaryHeap<Patient> waiting = new BinaryHeap<>(ORDER);
    private final Map<Integer, Patient> byTicket = new HashMap<>();

    private int nextTicket = 1;
    private int minute;
    private int treated;
    private int treatedLate;

    public Patient register(String name, Severity severity) {

        Patient patient = new Patient(nextTicket++, name, severity, minute);
        waiting.add(patient);
        byTicket.put(patient.ticket(), patient);
        return patient;
    }

    public boolean hasPatients() {
        return !waiting.isEmpty();
    }

    public Patient treatNext() {

        Patient patient = waiting.poll();
        byTicket.remove(patient.ticket());
        treated++;

        if (minute > patient.deadline()) {
            treatedLate++;
        }

        return patient;
    }

    // The condition of a patient became better or worse.
    public Patient reassess(int ticket, Severity severity) {

        Patient patient = find(ticket);
        patient.changeSeverity(severity);
        waiting.update(patient);
        return patient;
    }

    public Patient leave(int ticket) {

        Patient patient = find(ticket);
        waiting.remove(patient);
        byTicket.remove(ticket);
        return patient;
    }

    private Patient find(int ticket) {

        Patient patient = byTicket.get(ticket);

        if (patient == null) {
            throw new IllegalArgumentException("Nobody is waiting with ticket " + ticket + ".");
        }

        return patient;
    }

    public void passTime(int minutes) {
        minute += minutes;
    }

    public int waitingMinutes(Patient patient) {
        return minute - patient.arrivalMinute();
    }

    public boolean isLate(Patient patient) {
        return minute > patient.deadline();
    }

    public List<Patient> queue() {
        return waiting.toSortedList();
    }

    public List<List<Patient>> heapLevels() {
        return waiting.levels();
    }

    public int minute() {
        return minute;
    }

    public int treated() {
        return treated;
    }

    public int treatedLate() {
        return treatedLate;
    }
}
