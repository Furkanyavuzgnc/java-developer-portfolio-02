// 072-PriceObserver.java
// Author: Furkan Yavuz Genç
// Description: The Observer interface. Everything that wants to hear about
// price changes implements it.

package market;

@FunctionalInterface
public interface PriceObserver {

    void onPriceChange(PriceChange change);
}
