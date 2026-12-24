// 148-UnknownCityException.java
// Author: Furkan Yavuz Genç
// Description: The weather service works, but does not know the city.

package trips;

class UnknownCityException extends RuntimeException {

    UnknownCityException(String city) {
        super("Unknown city: " + city);
    }
}
