// 053-TwinPrime.java
// Author: Furkan Yavuz Genç
// Description: Two prime numbers with a difference of exactly 2.

public record TwinPrime(int smaller, int larger) {

    @Override
    public String toString() {
        return "(" + smaller + ", " + larger + ")";
    }
}
