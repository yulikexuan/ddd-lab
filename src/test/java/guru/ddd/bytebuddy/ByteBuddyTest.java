//: guru.ddd.bytebuddy.ByteBuddyTest.java

package guru.ddd.bytebuddy;


import static net.bytebuddy.matcher.ElementMatchers.isDeclaredBy;
import static net.bytebuddy.matcher.ElementMatchers.named;
import static net.bytebuddy.matcher.ElementMatchers.returns;
import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

import net.bytebuddy.ByteBuddy;
import net.bytebuddy.agent.ByteBuddyAgent;
import net.bytebuddy.dynamic.DynamicType;
import net.bytebuddy.dynamic.loading.ClassLoadingStrategy;
import net.bytebuddy.dynamic.loading.ClassReloadingStrategy;
import net.bytebuddy.implementation.FixedValue;
import net.bytebuddy.implementation.MethodDelegation;
import net.bytebuddy.matcher.ElementMatchers;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;


// https://www.baeldung.com/byte-buddy
class ByteBuddyTest {

    private DynamicType.Unloaded unloadedType;

    @Nested
    class WorkingWithDynamicallyCreatedClasses {

        // Override a method in the super class of our dynamic type
        // and return fixed value of our own
        @Test
        void able_To_Create_A_Dynamic_Unloaded_New_Class() throws Exception {

            // Given
            unloadedType = new ByteBuddy().subclass(Object.class)
                    .method(ElementMatchers.isToString())
                    .intercept(FixedValue.value(">>> Hello ByteBuddy!"))
                    .make();

            // When
            final Class<?> dynamicType = unloadedType.load(getClass().getClassLoader())
                    .getLoaded();

            // Then
            assertThat(dynamicType.newInstance().toString())
                    .isEqualTo(">>> Hello ByteBuddy!");

        }

        // One effective way of facilitating and provisioning custom logic
        // to dynamic types is the delegation of method calls
        @Test
        void method_Delegation_And_Custom_Logic() throws Exception {

            // Given

            // When
            String r = new ByteBuddy().subclass(Foo.class)
                    .method(named("sayHelloFoo")
                            .and(isDeclaredBy(Foo.class).and(returns(String.class))))
                    .intercept(MethodDelegation.to(Bar.class))
                    .make()
                    .load(getClass().getClassLoader())
                    .getLoaded()
                    .newInstance()
                    .sayHelloFoo();

            // Then
            assertThat(r).isEqualTo(Bar.sayBar());
        }

        @Test
        void adding_New_Method_And_Field() throws Exception {

            // Given
            Class<?> type = new ByteBuddy().subclass(Object.class)
                    .name("MyClassName")
                    .defineMethod("custom", String.class, Modifier.PUBLIC)
                    .intercept(MethodDelegation.to(Bar.class))
                    .defineField("x", String.class, Modifier.PUBLIC)
                    .make()
                    .load(getClass().getClassLoader(), ClassLoadingStrategy.Default.WRAPPER)
                    .getLoaded();

            // When
            Method m = type.getDeclaredMethod("custom", null);

            // Then
            assertThat(m.invoke(type.newInstance())).isEqualTo(Bar.sayBar());
            assertThat(type.getDeclaredField("x")).isNotNull();
        }
    }

    @Nested
    class WorkingWithLoadedClasses {

        @BeforeAll
        static void init() {
            ByteBuddyAgent.install();
        }

        @Test
        void rebasing_Existing_Classes_And_Reloading_With_ByteBuddy_Agent() {

            // Given
            new ByteBuddy()
                    .redefine(Foo.class)
                    .method(named("sayHelloFoo"))
                    .intercept(FixedValue.value(">>> Hello Foo Redefined!"))
                    .make()
                    .load(Foo.class.getClassLoader(),
                            ClassReloadingStrategy.fromInstalledAgent());

            // When
            Foo f = new Foo();

            // Then
            assertThat(f.sayHelloFoo()).isEqualTo(">>> Hello Foo Redefined!");
        }

    }

}