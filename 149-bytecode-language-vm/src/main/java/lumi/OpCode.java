// 149-OpCode.java
// Author: Furkan Yavuz Genç
// Description: The instructions of the virtual machine.

package lumi;

/*
 * Nearly all instructions take their operands from the stack and put the
 * result back. "1 + 2 * 3" becomes:
 *
 *   CONSTANT 1     [1]
 *   CONSTANT 2     [1, 2]
 *   CONSTANT 3     [1, 2, 3]
 *   MULTIPLY       [1, 6]
 *   ADD            [7]
 */
enum OpCode {

    CONSTANT(1), POP(0),

    // Variables: local ones have a fixed place on the stack.
    GET_LOCAL(1), SET_LOCAL(1), GET_GLOBAL(1), SET_GLOBAL(1), DEFINE_GLOBAL(1),
    // Variables of an outer function
    GET_CAPTURED(1), SET_CAPTURED(1),
    // Removes the variables of a block.
    END_SCOPE(1),

    ADD(0), SUBTRACT(0), MULTIPLY(0), DIVIDE(0), REMAINDER(0), NEGATE(0), NOT(0),
    EQUAL(0), NOT_EQUAL(0), LESS(0), LESS_EQUAL(0), GREATER(0), GREATER_EQUAL(0),

    // The operand is the new position in the code.
    JUMP(1), JUMP_IF_FALSE(1),
    // For "and" and "or": the value stays if the jump is taken.
    JUMP_OR_POP_IF_FALSE(1), JUMP_OR_POP_IF_TRUE(1),
    // Puts the next item of a list on the stack, or jumps to the end.
    NEXT_ITEM(2),

    CLOSURE(1), CALL(1), RETURN(0),
    LIST(1), GET_INDEX(0), SET_INDEX(0);

    private static final OpCode[] ALL = values();

    private final int operands;

    OpCode(int operands) {
        this.operands = operands;
    }

    int operands() {
        return operands;
    }

    static OpCode of(int number) {
        return ALL[number];
    }
}
