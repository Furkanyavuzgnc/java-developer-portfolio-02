// 051-ConversionStep.java
// Author: Furkan Yavuz Genç
// Description: One step of a number to Roman numeral conversion:
// the chosen symbol, its value and what is left to convert.

public record ConversionStep(String symbol, int value, int remaining) {
}
