// 065-ToolkitDemo.java
// Author: Furkan Yavuz Genç
// Description: Shows every method of the string toolkit with an example or
// with text that is given as arguments.

package toolkit;

public class ToolkitDemo {

    public static void main(String[] args) {

        String text = args.length > 0 ? String.join(" ", args)
                : "Learning Java step by step: write the test first!";

        System.out.println("===== TDD STRING TOOLKIT =====");
        System.out.println("Text        : " + text);
        System.out.println("slugify     : " + StringToolkit.slugify(text));
        System.out.println("toCamelCase : " + StringToolkit.toCamelCase(text));
        System.out.println("toSnakeCase : " + StringToolkit.toSnakeCase(text));
        System.out.println("truncate 20 : " + StringToolkit.truncate(text, 20));
        System.out.println("palindrome  : " + StringToolkit.isPalindrome(text));
        System.out.println("brackets ok : " + StringToolkit.hasBalancedBrackets(text));
        System.out.println("mask        : " + StringToolkit.mask(text, 6));
        System.out.println("wrap 20     :");
        StringToolkit.wrap(text, 20).forEach(line -> System.out.println("  |" + line));
    }
}
