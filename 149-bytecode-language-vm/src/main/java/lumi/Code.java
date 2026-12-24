// 149-Code.java
// Author: Furkan Yavuz Genç
// Description: The compiled form of one function.

package lumi;

import java.util.List;

/*
 * instructions: the number of an OpCode, followed by its operands
 * lines:        the line in the source code for every position
 * captures:     which variables of the outer function are needed
 */
record Code(String name, int parameters, int[] instructions, int[] lines, Object[] constants,
            List<Capture> captures) {

    // local: a variable of the directly surrounding function. Otherwise that
    // function has captured the variable itself.
    record Capture(boolean local, int index) {
    }

    // Shows the instructions for people, including all inner functions.
    String disassemble(Globals globals) {

        StringBuilder text = new StringBuilder("== " + name + " ==\n");
        int line = -1;

        for (int i = 0; i < instructions.length; ) {

            OpCode code = OpCode.of(instructions[i]);
            text.append(String.format("%04d %4s  %s", i, lines[i] == line ? "|" : String.valueOf(lines[i]), code));
            line = lines[i];

            for (int k = 1; k <= code.operands(); k++) {
                text.append(' ').append(instructions[i + k]);
            }
            switch (code) {
                case CONSTANT -> text.append("  (").append(Values.toText(constants[instructions[i + 1]])).append(')');
                case CLOSURE -> text.append("  (").append(((Code) constants[instructions[i + 1]]).name).append(')');
                case GET_GLOBAL, SET_GLOBAL, DEFINE_GLOBAL ->
                        text.append("  (").append(globals.name(instructions[i + 1])).append(')');
                default -> {
                    // The numbers are enough.
                }
            }

            text.append('\n');
            i += 1 + code.operands();
        }

        for (Object constant : constants) {
            if (constant instanceof Code inner) {
                text.append('\n').append(inner.disassemble(globals));
            }
        }

        return text.toString();
    }
}
