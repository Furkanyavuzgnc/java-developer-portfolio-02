// 085-VirtualFileSystemApp.java
// Author: Furkan Yavuz Genç
// Description: Starts the shell. Nothing is written to the real disk.

import shell.Shell;
import vfs.FileSystem;
import vfs.VfsException;

import java.util.Scanner;

public class VirtualFileSystemApp {

    public static void main(String[] args) {

        FileSystem files = new FileSystem();
        Shell shell = new Shell(files);

        // Some example content for the first steps.
        shell.execute("mkdir -p /home/projects/java");
        shell.execute("mkdir /etc");
        shell.execute("echo Buy milk > /home/todo.txt");
        shell.execute("echo \"class Hello { }\" > /home/projects/java/Hello.java");
        shell.execute("cd /home");

        System.out.println("===== VIRTUAL FILE SYSTEM =====");
        System.out.println("Everything exists only in memory. Type help to see all commands.");

        Scanner scanner = new Scanner(System.in);

        while (true) {

            System.out.print(shell.prompt());

            if (!scanner.hasNextLine()) {
                break;
            }

            String line = scanner.nextLine().trim();

            if (line.equals("exit")) {
                break;
            }

            try {
                System.out.print(shell.execute(line));
            } catch (VfsException e) {
                System.out.println("Error: " + e.getMessage());
            }
        }

        System.out.println("Goodbye!");
    }
}
