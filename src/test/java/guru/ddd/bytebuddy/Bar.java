//: guru.ddd.bytebuddy.BAr.java

package guru.ddd.bytebuddy;


import net.bytebuddy.implementation.bind.annotation.BindingPriority;


public class Bar {

    @BindingPriority(1)
    public static String sayHelloBar() {
        return ">>> Hello in Bar!";
    }

    @BindingPriority(2)
    public static String sayBar() {
        return ">>> Bar!";
    }
}