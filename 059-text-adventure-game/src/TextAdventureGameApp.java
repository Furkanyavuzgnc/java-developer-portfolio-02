// 059-TextAdventureGameApp.java
// Author: Furkan Yavuz Genç
// Description: Starts the text adventure and sends the input of the player
// to the game.

import adventure.Game;

import java.util.Scanner;

public class TextAdventureGameApp {

    public static void main(String[] args) {

        Scanner scanner = new Scanner(System.in);
        Game game = new Game();

        System.out.println("===== THE LOST CROWN =====");
        System.out.println(game.intro());

        // All rules are in the Game class. This loop only handles text.
        while (!game.isFinished()) {

            System.out.print("\n> ");

            if (!scanner.hasNextLine()) {
                break;
            }

            System.out.println(game.play(scanner.nextLine()));
        }
    }
}
