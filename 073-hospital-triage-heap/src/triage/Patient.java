// 073-Patient.java
// Author: Furkan Yavuz Genç
// Description: A waiting patient. The ticket number is unique and the
// severity can change.

package triage;

public class Patient {

    private final int ticket;
    private final String name;
    private final int arrivalMinute;
    private Severity severity;

    Patient(int ticket, String name, Severity severity, int arrivalMinute) {
        this.ticket = ticket;
        this.name = name;
        this.severity = severity;
        this.arrivalMinute = arrivalMinute;
    }

    public int ticket() {
        return ticket;
    }

    public String name() {
        return name;
    }

    public Severity severity() {
        return severity;
    }

    public int arrivalMinute() {
        return arrivalMinute;
    }

    void changeSeverity(Severity newSeverity) {
        severity = newSeverity;
    }

    // The minute at which the patient should be treated at the latest.
    public int deadline() {
        return arrivalMinute + severity.maxWaitMinutes();
    }
}
