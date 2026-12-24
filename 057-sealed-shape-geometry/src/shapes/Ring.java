// 057-Ring.java
// Author: Furkan Yavuz Genç
// Description: The area between two circles with the same center. It is
// built from two Circle records.

package shapes;

public record Ring(Circle outer, Circle inner) implements Shape {

    public Ring {

        if (inner.radius() >= outer.radius()) {
            throw new IllegalArgumentException("The inner circle must be smaller than the outer one.");
        }
    }
}
