// 144-Token.java
// Author: Furkan Yavuz Genç
// Description: The smallest part of a formula.

package formula;

record Token(Type type, String text, int start) {

    enum Type {
        NUMBER, TEXT, REFERENCE, NAME, SYMBOL, BROKEN_REFERENCE, END
    }

    boolean is(String symbol) {
        return type == Type.SYMBOL && text.equals(symbol);
    }
}
