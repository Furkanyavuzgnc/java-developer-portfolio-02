// 147-CommandException.java
// Author: Furkan Yavuz Genç
// Description: A command cannot be executed. The client gets the text as an
// error.

package command;

public class CommandException extends RuntimeException {

    public CommandException(String message) {
        super(message, null, false, false);
    }

    static CommandException syntax() {
        return new CommandException("ERR syntax error");
    }
}
