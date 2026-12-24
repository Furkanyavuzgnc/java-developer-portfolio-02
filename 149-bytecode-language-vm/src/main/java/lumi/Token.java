// 149-Token.java
// Author: Furkan Yavuz Genç
// Description: The smallest part of a program.

package lumi;

record Token(Type type, String text, int line) {

    enum Type {
        NUMBER, TEXT, NAME, KEYWORD, SYMBOL, END
    }

    // For keywords and symbols
    boolean is(String expected) {
        return (type == Type.KEYWORD || type == Type.SYMBOL) && text.equals(expected);
    }
}
